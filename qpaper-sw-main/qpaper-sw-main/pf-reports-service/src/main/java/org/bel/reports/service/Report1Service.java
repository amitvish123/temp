package org.bel.reports.service;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.apache.commons.io.IOUtils;
import org.bel.interceptor.model.CustomException;
import org.bel.reports.entity.*;
import org.bel.reports.helper.AttachmentImageHelper;
import org.bel.reports.helper.AttachmentPdfHelper;
import org.bel.reports.repo.ExamDataRepository;
import org.bel.reports.repo.ExamObjectionRepository;
import org.bel.reports.repo.FileStoreDetailsRepo;
import org.bel.reports.repo.SubjectRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class Report1Service {

    // =========================================================
    // INJECTED DEPENDENCIES
    // =========================================================

    private final ExamObjectionRepository repository;
    private final RestTemplate            restTemplate;
    private final AttachmentImageHelper   imageHelper;  // image bytes → JasperPrint
    private final AttachmentPdfHelper     pdfHelper;    // PDF bytes  → JasperPrint list + export + merge

    @Value("${minio.bucket.name}")
    String defaultBucketName;

    @Value("${filestore.download.thread-pool-size}")
    private int downloadThreadPoolSize;

    // Records per processing window — keeps heap bounded for large N
    @Value("${report.chunk.size}")
    private int chunkSize;

    @Autowired
    private FileStoreDetailsRepo fileStoreDetailsRepo;

    @Autowired
    private MinioClient minioClient;

    @Autowired
    private ExamDataRepository examDataRepository;

    // =========================================================
    // COMPILED JASPER REPORTS — cached at startup, never recompiled per request
    // =========================================================

    private JasperReport mainJasperReport;    // exam_objections_report_studio.jrxml
    private JasperReport imageWrapperReport;  // image_wrapper.jrxml

    @Autowired
    private SubjectRepository subjectRepository;

    public Report1Service(ExamObjectionRepository repository,
                          RestTemplate restTemplate,
                          AttachmentImageHelper imageHelper,
                          AttachmentPdfHelper pdfHelper) {
        this.repository   = repository;
        this.restTemplate = restTemplate;
        this.imageHelper  = imageHelper;
        this.pdfHelper    = pdfHelper;
    }

    @PostConstruct
    public void init() throws JRException {
        log.info("Pre-compiling Jasper reports at startup...");

        try (InputStream s = getClass().getResourceAsStream(
                "/reports/exam_objections_report_studio.jrxml")) {
            if (s == null) throw new RuntimeException("exam_objections_report_studio.jrxml not found");
            mainJasperReport = JasperCompileManager.compileReport(s);
        } catch (IOException e) {
            throw new RuntimeException("Failed to compile main report", e);
        }

        try (InputStream s = getClass().getResourceAsStream("/reports/image_wrapper.jrxml")) {
            if (s == null) throw new RuntimeException("image_wrapper.jrxml not found");
            imageWrapperReport = JasperCompileManager.compileReport(s);
        } catch (IOException e) {
            throw new RuntimeException("Failed to compile image wrapper report", e);
        }

        log.info("Jasper reports compiled and cached.");
    }

    // =========================================================
    // PUBLIC ENTRY POINT  (called from controller — unchanged API)
    // =========================================================

    public byte[] generateObjectionsReport(
            LocalDateTime startDate,
            LocalDateTime endDate,
            String examIdentifier,
            String subject,
            String selectionType,
            Integer singleQuestionNum,
            List<Integer> questionNums) throws Exception {

        Timestamp start = Timestamp.valueOf(startDate);
        Timestamp end   = Timestamp.valueOf(endDate);

        List<String> finalQuestionNums =
                resolveQuestionNums(examIdentifier,subject,selectionType, singleQuestionNum, questionNums);
        // Phase 2: fetch records (N is fully dynamic)
        List<ExamObjection> records =
                repository.findObjectionsWithFilter2(start, end, examIdentifier, subject, finalQuestionNums);

        log.info("Records fetched: {}", records);

        Map<String, Object> params = buildReportParams(
                start, end, examIdentifier, subject, selectionType, singleQuestionNum, questionNums);

        if (records.isEmpty()) {
            // Jasper handles no-data via whenNoDataType="AllSectionsNoDetail" already in jrxml
            JasperPrint noData = JasperFillManager.fillReport(
                    mainJasperReport, params, new JREmptyDataSource());
            return pdfHelper.exportToBytes(noData);
        }

        return records.size() <= chunkSize
                ? generateInMemory(records, params)
                : generateChunked(records, params);
    }

    // =========================================================
    // PATH A — In-memory  (N <= chunkSize, default 200)
    // =========================================================

    private byte[] generateInMemory(
            List<ExamObjection> records,
            Map<String, Object> params) throws Exception {

        Map<String, byte[]> fileCache = prefetchAllFiles(records);     // Phase 3
//        Map<String, byte[]> fileCache = prefetchAllFilesForTest(TEST_FOLDER, records);
        JasperPrint master            = buildMaster(records, params, fileCache); // Phase 4
        return pdfHelper.exportToBytes(master);                        // Phase 5
    }

    // =========================================================
    // PATH B — Chunked  (N > chunkSize)
    // =========================================================

    private byte[] generateChunked(
            List<ExamObjection> records,
            Map<String, Object> params) throws Exception {

        List<File> chunkFiles = new ArrayList<>();

        try {
            List<List<ExamObjection>> chunks = partition(records, chunkSize);
            log.info("Chunked path: {} chunks of <= {} records each", chunks.size(), chunkSize);

            for (int i = 0; i < chunks.size(); i++) {
                List<ExamObjection> chunk = chunks.get(i);
                log.info("Processing chunk {}/{} ({} records)", i + 1, chunks.size(), chunk.size());

                Map<String, byte[]> fileCache = prefetchAllFiles(chunk);
//                Map<String, byte[]> fileCache = prefetchAllFilesForTest(TEST_FOLDER, records); // only this chunk
                JasperPrint chunkPrint        = buildMaster(chunk, params, fileCache);

                // pdfHelper owns the exporter config — exports chunk to temp file
                File tmpFile = pdfHelper.exportChunkToTempFile(chunkPrint, i);
                chunkFiles.add(tmpFile);

                fileCache.clear(); // hint GC before next chunk
            }

            return pdfHelper.mergeChunkFiles(chunkFiles);

        } finally {
            for (File f : chunkFiles) {
                if (f != null && f.exists()) {
                    boolean deleted = f.delete();
                    if (!deleted) log.warn("Could not delete temp chunk: {}", f.getAbsolutePath());
                }
            }
        }
    }

    // =========================================================
    // PHASE 3 — Parallel file prefetch (all files for one batch/chunk)
    // =========================================================

    private Map<String, byte[]> prefetchAllFiles(List<ExamObjection> records) {

        List<String> allFileIds = records.stream()
                .filter(r -> r.getContestFiles() != null)
                .flatMap(r -> r.getContestFiles().stream())
                .map(ContestFile::getFileStoreId)
                .filter(Objects::nonNull)
                .distinct()                          // avoid duplicate downloads
                .collect(Collectors.toList());

        if (allFileIds.isEmpty()) {
            log.debug("No attachments to prefetch for this batch.");
            return Collections.emptyMap();
        }

        log.info("Prefetching {} unique files (pool={})", allFileIds.size(), downloadThreadPoolSize);
        Map<String, byte[]> fileCache = new ConcurrentHashMap<>();
        ExecutorService pool = Executors.newFixedThreadPool(downloadThreadPoolSize);

        try {
            List<CompletableFuture<Void>> futures = allFileIds.stream()
                    .map(id -> CompletableFuture.runAsync(() -> {
                        try {
                            byte[] bytes = downloadFile(id);
                            if (bytes != null && bytes.length > 0) {
                                fileCache.put(id, bytes);
                            } else {
                                log.warn("Empty response for fileStoreId={}", id);
                            }
                        } catch (Exception ex) {
                            // Log and skip — one failed download must not abort the whole report
                            log.error("Download failed for fileStoreId={}: {}", id, ex.getMessage());
                        }
                    }, pool))
                    .collect(Collectors.toList());

            // Single barrier: all downloads done before any Jasper work begins
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        } finally {
            pool.shutdown();
        }

        log.info("Prefetch done: {}/{} files cached.", fileCache.size(), allFileIds.size());
        return fileCache;
    }
    private static final String TEST_FOLDER = "C:/test-files"; // change path as needed

    private Map<String, byte[]> prefetchAllFilesForTest(
            String folderPath,
            List<ExamObjection> records) {

        Map<String, byte[]> fileCache = new HashMap<>();
        List<ContestFile> testStubs   = new ArrayList<>();

        // Step 1: load files from disk into cache + build stubs
        try {
            List<Path> files = Files.list(Paths.get(folderPath))
                    .filter(Files::isRegularFile)
                    .sorted()
                    .collect(Collectors.toList());

            if (files.isEmpty()) {
                log.warn("[TEST] No files found in: {}", folderPath);
                return fileCache;
            }

            int pageNum = 1;
            for (Path filePath : files) {
                String uuid     = UUID.randomUUID().toString();
                byte[] bytes    = Files.readAllBytes(filePath);
                String fileName = filePath.getFileName().toString();
                String fileType = fileName.contains(".")
                        ? fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase()
                        : "unknown";

                fileCache.put(uuid, bytes);

                ContestFile stub = new ContestFile();
                stub.setFileStoreId(uuid);
                stub.setFileName(fileName);
                stub.setFileType(fileType);
                testStubs.add(stub);

                log.info("[TEST] Loaded '{}' → uuid={} type={} size={}B",
                        fileName, uuid, fileType, bytes.length);
            }

        } catch (Exception e) {
            log.error("[TEST] Failed to read folder {}: {}", folderPath, e.getMessage());
            return fileCache;
        }

        // Step 2: inject stubs into records (round-robin)
        // This is the KEY missing piece — without this, buildMaster() never
        // enters the attachment loop because contestFiles is empty
        int totalFiles = testStubs.size();
        // Step 2: assign all 3 stubs to each record with matching contestId
        for (ExamObjection record : records) {

            List<ContestFile> recordFiles = new ArrayList<>();

            for (ContestFile src : testStubs) {
                ContestFile stub = new ContestFile();
                stub.setFileStoreId(src.getFileStoreId());
                stub.setFileName(src.getFileName());
                stub.setFileType(src.getFileType());
                stub.setContestId(record.getId());
                recordFiles.add(stub);
            }
            record.setContestFiles(recordFiles);
        }

        log.info("[TEST] Injected stubs into {} records from {} files (round-robin)",
                records.size(), totalFiles);
        return fileCache;
    }
    // =========================================================
    // PHASE 4 — Assemble master JasperPrint
    // Resulting page order per record:
    //   [Jasper page] [Att1] [Att2] [Att3] ... [Jasper page] [Att1] ...
    // =========================================================

    private JasperPrint buildMaster(
            List<ExamObjection> records,
            Map<String, Object> params,
            Map<String, byte[]> fileCache) throws JRException {

        JasperPrint master = new JasperPrint();
        master.setName("ExamObjectionsReport");
        master.setPageWidth(842);
        master.setPageHeight(595);
        Map<String, Long> countMap = records.stream()
                .collect(Collectors.groupingBy(
                        ExamObjection::getMasterQnCode,
                        Collectors.counting()
                ));

        // Pre-compute how many objections exist per masterQnCode
        Map<String, Long> countByQnCode = records.stream()
                .collect(Collectors.groupingBy(
                        ExamObjection::getMasterQnCode,
                        Collectors.counting()
                ));
        params.put("QN_COUNT_MAP", countMap);
        for (ExamObjection record : records) {

            // Inject the correct group count for this record's question
            Map<String, Object> recordParams = new HashMap<>(params);
            int groupCount = countByQnCode
                    .getOrDefault(record.getMasterQnCode(), 1L)
                    .intValue();
            recordParams.put("QN_GROUP_COUNT_OVERRIDE", groupCount);

            JRBeanCollectionDataSource ds = new JRBeanCollectionDataSource(List.of(record));
            log.info(">>> Filling masterQnCode={} with QN_GROUP_COUNT_OVERRIDE={}",
                    record.getMasterQnCode(), groupCount);
            log.info(">>> recordParams keys: {}", recordParams.keySet());
            log.info(">>> QN_GROUP_COUNT_OVERRIDE value in map: {}", recordParams.get("QN_GROUP_COUNT_OVERRIDE"));
            JasperPrint filled = JasperFillManager.fillReport(mainJasperReport, recordParams, ds);
            appendPages(master, filled);

            // Attachments block — unchanged
            List<ContestFile> attachments = record.getContestFiles();
            if (attachments == null || attachments.isEmpty()) continue;

            Set<String> renderedFileStoreIds = new HashSet<>();
            attachments.stream()
                    .filter(Objects::nonNull)
                    .filter(attachment -> {
                        String fsId = attachment.getFileStoreId();
                        if (fsId == null) return true;
                        if (renderedFileStoreIds.contains(fsId)) return false;
                        renderedFileStoreIds.add(fsId);
                        return true;
                    })
                    .forEach(attachment -> {
                        try {
                            processAttachment(master, attachment, fileCache);
                        } catch (Exception ex) {
                            log.error("Attachment failed [id={} contest_id={}]: {}",
                                    attachment.getId(), attachment.getContestId(), ex.getMessage());
                            try {
                                appendPages(master, imageHelper.toPlaceholderPrint(
                                        "Attachment unavailable: " + attachment.getFileName(),
                                        imageWrapperReport));
                            } catch (JRException jrEx) {
                                log.error("Placeholder render failed: {}", jrEx.getMessage());
                            }
                        }
                    });
        }

        return master;
    }
    // =========================================================
    // ATTACHMENT ROUTING — delegates to imageHelper or pdfHelper
    // =========================================================

    private void processAttachment(
            JasperPrint master,
            ContestFile attachment,
            Map<String, byte[]> fileCache) throws Exception {

        byte[] rawBytes = fileCache.get(attachment.getFileStoreId());

        if (rawBytes == null || rawBytes.length == 0) {
            log.warn("No bytes for fileStoreId={} ({}), inserting placeholder.",
                    attachment.getFileStoreId(), attachment.getFileName());
            appendPages(master, imageHelper.toPlaceholderPrint(
                    "File not available: " + attachment.getFileName(), imageWrapperReport));
            return;
        }

        // imageHelper.resolveFileType: prefers fileType field, falls back to fileName extension
        String resolvedType = imageHelper.resolveFileType(
                attachment.getFileType(), attachment.getFileName());

        log.debug("Attachment id={} resolved type='{}' size={}B",
                attachment.getId(), resolvedType, rawBytes.length);

        if ("pdf".equals(resolvedType)) {
            // PDF: each page of the PDF → one JasperPrint page
            List<JasperPrint> pdfPages = pdfHelper.toJasperPrintPages(rawBytes, imageWrapperReport);
            pdfPages.forEach(p -> appendPages(master, p));

        } else if (imageHelper.isImageExtension(resolvedType)) {
            // Image (jpg/png/gif/bmp/tiff): single page
            appendPages(master, imageHelper.toJasperPrint(rawBytes, imageWrapperReport));

        } else {
            log.warn("Unsupported type '{}' for attachment id={}, inserting placeholder.",
                    resolvedType, attachment.getId());
            appendPages(master, imageHelper.toPlaceholderPrint(
                    "Unsupported type (" + resolvedType + "): " + attachment.getFileName(),
                    imageWrapperReport));
        }
    }

    // =========================================================
    // FILE DOWNLOAD
    // =========================================================

    private byte[] downloadFile(String fileStoreId) throws Exception {
        FileStoreDetails dtls = getfileStoreDetails(fileStoreId);
        return getFileByte(dtls.getUuid().toString(), dtls.getFilePath(), dtls.getBucketName());
    }

    // =========================================================
    // UTILITIES
    // =========================================================

    private void appendPages(JasperPrint master, JasperPrint source) {
        if (source != null) source.getPages().forEach(master::addPage);
    }

    private <T> List<List<T>> partition(List<T> list, int maxSize) {
        List<List<T>> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i += maxSize) {
            result.add(list.subList(i, Math.min(i + maxSize, list.size())));
        }
        return result;
    }

    private List<String> resolveQuestionNums(
            String examIdentifier, String subject,
            String selectionType, Integer singleQuestionNum, List<Integer> multipleNums) {

        ExamData examData = examDataRepository.findByExamIdentifier(examIdentifier)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No exam found for identifier: " + examIdentifier));
        Subject subjectTable = subjectRepository.findByExamDataIdAndName(examData.getId(), subject)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No subject found: " + subject));

        if ("SINGLE".equalsIgnoreCase(selectionType)) {

            if (singleQuestionNum == null) {
                throw new IllegalArgumentException("Question number required for SINGLE selection");
            }

            String masterCode = repository.findMasterQnCodeFromSetA(
                    examIdentifier,
                    subjectTable.getId(),
                    singleQuestionNum
            );

            if (masterCode == null) {
                throw new IllegalArgumentException("Invalid Question Number (Set A): " + singleQuestionNum);
            }

            // Store master code instead of question number
            List<String> masterCodes = List.of(masterCode);
            return  masterCodes;

        } else if ("MULTIPLE".equalsIgnoreCase(selectionType)) {

            if ( multipleNums == null ||  multipleNums.isEmpty()) {
                throw new IllegalArgumentException("Question numbers required for MULTIPLE selection");
            }
            List<String> masterCodes =  multipleNums.stream()
                    .map(qn -> {
                        String masterCode = repository.findMasterQnCodeFromSetA(
                                examIdentifier,
                                subjectTable.getId(),
                                qn
                        );

                        if (masterCode == null) {
                            throw new IllegalArgumentException("Invalid Question Number (Set A): " + qn);
                        }

                        return masterCode;
                    })
                    .toList();

            return masterCodes;
        }
        return null; // ALL — repository treats null as no question filter
    }

    private Map<String, Object> buildReportParams(
            Timestamp start, Timestamp end,
            String examIdentifier, String subject,
            String selectionType, Integer singleNum, List<Integer> multipleNums) {

        Map<String, Object> p = new HashMap<>();
        p.put("START_DATE", start);
        p.put("END_DATE",   end);
        p.put("EXAM_NAME",  examIdentifier);
        p.put("SUBJECT",    subject);

        if ("SINGLE".equalsIgnoreCase(selectionType)) {
            p.put("REPORT_TITLE",    "Exam Objections Report - Question " + singleNum);
            p.put("QUESTION_FILTER", "Question Number: " + singleNum);
            p.put("NO_DATA_MESSAGE", "No objections submitted for Question Number: " + singleNum);
        } else if ("MULTIPLE".equalsIgnoreCase(selectionType)) {
            p.put("REPORT_TITLE",    "Exam Objections Report - Selected Questions");
            p.put("QUESTION_FILTER", "Questions: " + multipleNums);
            p.put("NO_DATA_MESSAGE", "No objections submitted for Questions: " + multipleNums);
        } else {
            p.put("REPORT_TITLE",    "Exam Objections Report - All Questions");
            p.put("QUESTION_FILTER", "All Questions");
            p.put("NO_DATA_MESSAGE", "No objections found for the selected criteria.");
        }
        return p;
    }

    public FileStoreDetails getfileStoreDetails(String filestoreId) throws Exception {
        try {
            FileStoreDetails fileStoreDetailsOpt = fileStoreDetailsRepo.findByFilestoreId(UUID.fromString(filestoreId));
            return fileStoreDetailsOpt;
        }catch (Exception e) {
            e.printStackTrace();
            throw new Exception("illegal argument");
        }
    }

    public byte[] getFileByte(String filename,String filepath, String bucketName) {
        try {
            InputStream obj = null;
            if (null == bucketName) {
                GetObjectArgs getObj = GetObjectArgs.builder().bucket(defaultBucketName).object(filepath+ "/" +filename).build();
                //obj = minioClient.getObject(defaultBucketName, defaultBaseFolder + "/" + key);
                obj = minioClient.getObject(getObj);
            } else {
                GetObjectArgs getObj = GetObjectArgs.builder().bucket(bucketName).object(filepath+ "/" +filename).build();
                obj = minioClient.getObject(getObj);
            }

            byte[] content = IOUtils.toByteArray(obj);
            obj.close();
            return content;
        } catch (Exception e) {
            e.printStackTrace();
            throw new CustomException("INVALID_INPUT", "Resource not found.");
        }
    }




    // =========================================================
// NEW: Attachments-only download (returns merged PDF of all attachments)
// =========================================================

    public byte[] generateAttachmentsOnly(
            LocalDateTime startDate,
            LocalDateTime endDate,
            String examIdentifier,
            String subject,
            String selectionType,
            Integer singleQuestionNum,
            List<Integer> questionNums) throws Exception {

        Timestamp start = Timestamp.valueOf(startDate);
        Timestamp end   = Timestamp.valueOf(endDate);

        List<String> finalQuestionNums =
                resolveQuestionNums(examIdentifier,subject,selectionType, singleQuestionNum, questionNums);

        List<ExamObjection> records =
                repository.findObjectionsWithFilter2(start, end, examIdentifier, subject, finalQuestionNums);

        log.info("Attachments-only request: {} records found", records.size());

        if (records.isEmpty()) {
            throw new IllegalStateException("No records found for attachments download.");
        }

        // Prefetch files
//        Map<String, byte[]> fileCache = prefetchAllFilesForTest(TEST_FOLDER, records);
        // → swap to prefetchAllFiles(records) in production
        Map<String, byte[]> fileCache = prefetchAllFiles(records);

        // Build a JasperPrint containing ONLY attachment pages (no Jasper report pages)
        JasperPrint master = new JasperPrint();
        master.setName("AttachmentsOnly");
        master.setPageWidth(842);
        master.setPageHeight(595);

        for (ExamObjection record : records) {
            List<ContestFile> attachments = record.getContestFiles();
            if (attachments == null || attachments.isEmpty()) {
                log.debug("No attachments for record id={}", record.getId());
                continue;
            }
            Set<String> renderedFileStoreIds = new HashSet<>();
            for (ContestFile attachment : attachments) {
                if (attachment == null) continue;
                String fsId = attachment.getFileStoreId();
                if (fsId != null && !renderedFileStoreIds.add(fsId)) {
                    log.debug("Skipping duplicate fileStoreId={} for record id={}", fsId, record.getId());
                    continue;
                }
                try {
                    processAttachment(master, attachment, fileCache);
                } catch (Exception ex) {
                    log.error("Attachment failed [id={} contest_id={}]: {}",
                            attachment.getId(), attachment.getContestId(), ex.getMessage());
                    appendPages(master, imageHelper.toPlaceholderPrint(
                            "Attachment unavailable: " + attachment.getFileName(),
                            imageWrapperReport));
                }
            }
        }

        if (master.getPages().isEmpty()) {
            throw new IllegalStateException("No attachments found for the given criteria.");
        }

        return pdfHelper.exportToBytes(master);
    }
}