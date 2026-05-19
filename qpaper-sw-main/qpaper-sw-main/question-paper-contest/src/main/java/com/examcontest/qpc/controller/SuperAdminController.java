package com.examcontest.qpc.controller;

import com.examcontest.qpc.dto.gatewayDto.AuthResponseDto;
import com.examcontest.qpc.dto.request.*;
import com.examcontest.qpc.dto.response.*;
import com.examcontest.qpc.dto.export.ExamExportPayload;
import com.examcontest.qpc.dto.request.ExamExportRequest;
import com.examcontest.qpc.dto.response.ExamImportResult;
import com.examcontest.qpc.entity.ExamData;
import com.examcontest.qpc.exception.CustomException;
import com.examcontest.qpc.exception.ResourceNotFoundException;
import com.examcontest.qpc.repository.ExamDataRepository;
import com.examcontest.qpc.service.AuthClientService;
import com.examcontest.qpc.service.ExpertService;
import com.examcontest.qpc.service.SuperAdminService;
import com.examcontest.qpc.service.ExamExportService;
import com.examcontest.qpc.service.ExamImportService;
import com.examcontest.qpc.service.ProgressTracker;
import com.examcontest.qpc.dto.response.ProgressDto;
import com.examcontest.qpc.utils.CountingInputStream;
import com.examcontest.qpc.utils.ExcelValidation;
import com.examcontest.qpc.utils.FilestoreClient;
import com.examcontest.qpc.utils.NonClosingInputStream;
import com.examcontest.qpc.utils.NonClosingOutputStream;
import com.examcontest.qpc.utils.RsaKeyUtil;
import com.examcontest.qpc.utils.TeeOutputStream;
import com.examcontest.qpc.utils.ZipExportUtil;
import net.lingala.zip4j.io.inputstream.ZipInputStream;
import net.lingala.zip4j.model.LocalFileHeader;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.TimeUnit;


@Slf4j
@RestController
@RequestMapping("/super-admin")
@RequiredArgsConstructor
public class SuperAdminController {

    private final SuperAdminService service;
    private final ExpertService expertService;
    private  final ExamDataRepository examDataRepository;
    private final AuthClientService authClientService;
    private final ExamExportService exportService;
    private final ZipExportUtil zipExportUtil;
    private final ObjectMapper objectMapper;
    private final FilestoreClient filestoreClient;
    private final ExamImportService importService;
    private final RsaKeyUtil rsaKeyUtil;
    private final RedisTemplate<String, String> redisTemplate;
    private final ProgressTracker progressTracker;

    @Value("${zip_password}")
    private String zipPassword;

    @Value("${exam.export.storage.path}")
    private String exportStoragePath;

    @Value("${redis.key.prefix.export.lock:contest_portal:export:lock:}")
    private String exportLockPrefix;

    @Value("${export.lock.ttl.seconds:1800}")
    private long exportLockTtlSeconds;

    private static final DefaultRedisScript<Long> RELEASE_LOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    /**
     * Strict create endpoint: fails if examIdentifier already exists.
     */
    @PostMapping("/exams/create")
    public ResponseEntity<ApiResponse<ExamData>> createExam(
            @Valid @RequestBody ExamDataCreateDTO dto) {
        try {
            ExamData saved = service.createExamWithSubjectsStrict(dto);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success("Exam created successfully", saved));
        }
        catch (CustomException e) {
            log.error("Error while creating Exam: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/exams")
    public ResponseEntity<ApiResponse<ExamData>> saveExam(
            @Valid @RequestBody ExamDataCreateDTO dto) {
        try {

           //validate the duplicate of subject code
            List<String> subjectCodes = dto.getSubjects().stream()
                    .map(SubjectCreateDTO::getSubjectCode)
                    .toList();

            List<String> subjectNames = dto.getSubjects().stream()
                    .map(SubjectCreateDTO::getName)
                    .toList();

            long distinctCountCode = subjectCodes.stream().distinct().count();
            long distinctCountName = subjectNames.stream().distinct().count();
            if (distinctCountCode != subjectCodes.size()) {
                throw new CustomException(
                        "DUPLICATE_SUBJECT_CODE",
                        "Duplicate subject codes: " + subjectCodes
                );
            }
            if (distinctCountName != subjectNames.size()) {
                throw new CustomException(
                        "DUPLICATE_SUBJECT_NAME",
                        "Duplicate subject names: " + subjectNames);
            }

            ExamData saved = service.createOrUpdateExamWithSubjects(dto);

            HttpStatus status = saved.getId() != null && examDataRepository.existsById(saved.getId())
                    ? HttpStatus.OK
                    : HttpStatus.CREATED;

            String message = status == HttpStatus.CREATED
                    ? "Exam created successfully"
                    : "Exam processed successfully";

            return ResponseEntity.status(status)
                    .body(ApiResponse.success(message, saved));
        }
        catch (CustomException e) {
            log.error("Error while creating exams: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/exams/bulk")
    public ResponseEntity<ApiResponse<List<ExamData>>> saveExamsBulk(
            @Valid @RequestBody List<ExamDataCreateDTO> dtos) {
        try {
            List<ExamData> savedExams = service.createOrUpdateExamsWithSubjects(dtos);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success("Exams processed successfully", savedExams));
        }catch (CustomException e) {
            log.error("Error while saving bulk exam: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }



    @PostMapping("/exams/delete")
    public ResponseEntity<ApiResponse<Void>> deleteExam(
            @Valid @RequestBody ExamIdentifier identifier) {
        try {
            service.deleteExam(identifier.getExamIdentifier());
            return ResponseEntity.ok(
                    ApiResponse.success("Exam deleted successfully", null));
        }
        catch (CustomException e) {
            log.error("Error while deleting exam: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

//    @PostMapping("/exams/list")
//    public ResponseEntity<ApiResponse<List<ExamData>>> getAllExams() {
//        return ResponseEntity.ok(
//                ApiResponse.success("Exams fetched successfully", service.getAllExams()));
//    }

    @PostMapping("/exams/list")
    public ResponseEntity<ApiResponse<List<ExamDataResponse>>> getAllExams(
            @RequestBody ExamListRequest request) {
        try{
            List<ExamDataResponse> exams = service.getAllExamswithAdmin(request.getRequestInfo());

            return ResponseEntity.ok(
                    ApiResponse.success("Exams fetched successfully", exams)
            );
        }catch (CustomException e) {
            log.error("Error while fetching all exams: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/export")
    public ResponseEntity<StreamingResponseBody> exportExam(
            @Valid @RequestBody ExamExportRequest request) throws IOException {
        final String exportLockKey = exportLockPrefix + request.getExamIdentifier() + ":" + request.getExamYear();
        final String lockToken = UUID.randomUUID().toString();
        final String progressKey = progressTracker.exportKey(request.getExamIdentifier(), request.getExamYear());
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(exportLockKey, lockToken, exportLockTtlSeconds, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(acquired)) {
            log.warn("Export already in progress for {}, rejecting concurrent request", exportLockKey);
            throw new CustomException("EXPORT_IN_PROGRESS",
                    "An export is already in progress for this exam. Please wait for it to finish.");
        }

        // Initialise progress at 0% so a frontend that polls before streaming begins
        // sees "preparing" rather than a missing key.
        progressTracker.start(progressKey, 0L, "preparing", "Building exam metadata");

        // Build the metadata payload and prepare the disk target BEFORE streaming starts,
        // so that any setup failure can return a clean error response with the lock released.
        final ExamExportPayload payload;
        final String bucketName;
        final String jsonFileName;
        final String zipFileName;
        final String filesEntryName;
        final Path destination;
        final Path tmpFile;
        final long bucketTotalBytes;
        final long exportStartedAt;
        try {
            String exportedBy = "superadmin";

            // 1. Build exam metadata payload
            payload = exportService.exportExam(
                    request.getExamYear(),
                    request.getExamIdentifier(),
                    exportedBy,
                    request.getFromDate(),
                    request.getToDate(),
                    request.getSubject());

            // 1b. Fetch filestore table data (pf_filestore_dtls, pf_filestore_acs_tenant_user_roles) for this bucket
            bucketName = request.getExamIdentifier().toLowerCase();
            var filestoreData = filestoreClient.getExportData(bucketName, request.getFromDate(), request.getToDate());
            if (filestoreData != null) {
                payload.setFileStoreDetails(filestoreData.getFileStoreDetails());
                payload.setFileStoreAccessTenantUserRoles(filestoreData.getFileStoreAccessTenantUserRoles());
                if (payload.getSummary() != null) {
                    payload.getSummary().setTotalFileStoreDetails(
                            payload.getFileStoreDetails() != null ? payload.getFileStoreDetails().size() : 0);
                    payload.getSummary().setTotalFileStoreAccessTenantUserRoles(
                            payload.getFileStoreAccessTenantUserRoles() != null ? payload.getFileStoreAccessTenantUserRoles().size() : 0);
                }
            }

            // 1c. Pre-fetch total bucket size so progress percent has a denominator.
            //     Filestore tolerates missing buckets and returns 0, in which case
            //     the progress bar stays indeterminate (stage labels still update).
            long[] sizeInfo = filestoreClient.getBucketSize(
                    bucketName, request.getFromDate(), request.getToDate());
            bucketTotalBytes = sizeInfo[0];
            log.info("Export size estimate: {} bytes across {} object(s) in bucket '{}'",
                    bucketTotalBytes, sizeInfo[1], bucketName);

            // Stash the bucket byte total in the export summary so the import
            // side can use it as the denominator for the file-upload progress bar.
            if (payload.getSummary() != null && bucketTotalBytes > 0) {
                payload.getSummary().setTotalBucketBytes(bucketTotalBytes);
            }

            String _from = request.getFromDate();
            String _to   = request.getToDate();
            String dateRange;
            if ((_from == null || _from.isBlank()) && (_to == null || _to.isBlank())) {
                dateRange = "FULL";
            } else {
                String fromPart = (_from != null && !_from.isBlank()) ? _from + "-00-00-AM" : "00-00-0000-00-00-AM";
                String toPart   = (_to   != null && !_to.isBlank())   ? _to   + "-00-00-AM" : "00-00-0000-00-00-AM";
                dateRange = fromPart + "-" + toPart;
            }
            jsonFileName = String.format("%s-%d-%s.json",
                    request.getExamIdentifier(), request.getExamYear(), dateRange);
            zipFileName  = String.format("%s-%d-%s.zip",
                    request.getExamIdentifier(), request.getExamYear(), dateRange);
            filesEntryName = bucketName + "-files.zip";

            // Prepare the local-disk destination (tee target). Final file is written
            // to a .tmp sibling and renamed atomically on success so that interrupted
            // exports never leave a half-written ZIP at the published path.
            Path storageDir = Paths.get(exportStoragePath);
            Files.createDirectories(storageDir);
            destination = storageDir.resolve(zipFileName);
            tmpFile = storageDir.resolve(zipFileName + ".tmp");
            Files.deleteIfExists(tmpFile);

            // Reset progress with the now-known totalBytes denominator.
            progressTracker.start(progressKey, bucketTotalBytes,
                    "streaming", "Starting export stream");
            exportStartedAt = System.currentTimeMillis();
        } catch (CustomException e) {
            progressTracker.fail(progressKey, e.getMessage());
            releaseExportLock(exportLockKey, lockToken);
            log.error("Export failed: {}", e.getMessage());
            throw e;
        } catch (ResourceNotFoundException e) {
            progressTracker.fail(progressKey, e.getMessage());
            releaseExportLock(exportLockKey, lockToken);
            log.error("Export failed - resource not found: {}", e.getMessage());
            throw e;
        } catch (Throwable t) {
            progressTracker.fail(progressKey, "Setup failed: " + t.getMessage());
            releaseExportLock(exportLockKey, lockToken);
            log.error("Unexpected error during exam export setup: {}", t.getMessage(), t);
            throw new CustomException("EXPORT_FAILED", "Failed to export exam data. Please try again.");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(zipFileName).build());
        // Content-Length is unknown — Spring will use Transfer-Encoding: chunked.

        StreamingResponseBody body = responseStream -> {
            boolean success = false;
            try (OutputStream tmpOut = Files.newOutputStream(tmpFile)) {
                OutputStream tee = new TeeOutputStream(responseStream, tmpOut);

                zipExportUtil.writeStreamingZip(tee, zipPassword, zos -> {
                    // Entry 1: JSON metadata, streamed via Jackson directly into the ZIP.
                    progressTracker.setStage(progressKey, "streaming-metadata", 5,
                            "Writing exam metadata JSON");
                    zos.putNextEntry(zipExportUtil.encryptedParams(jsonFileName));
                    JsonGenerator gen = objectMapper.getFactory()
                            .createGenerator(new NonClosingOutputStream(zos))
                            .useDefaultPrettyPrinter();
                    gen.disable(JsonGenerator.Feature.AUTO_CLOSE_TARGET);
                    objectMapper.writeValue(gen, payload);
                    gen.flush();
                    zos.closeEntry();

                    // Entry 2: bucket files ZIP, streamed straight from filestore.
                    // effectiveTotal starts as getBucketSize() raw bytes but is corrected
                    // to the actual Content-Length of the /downloadAll ZIP response as soon
                    // as the response headers arrive — this fixes the denominator mismatch
                    // that caused the bar to stall at ~75% (filestore's ZIP is smaller than
                    // raw MinIO bytes because files are stored compressed in MinIO).
                    progressTracker.setStage(progressKey, "streaming-files", 10,
                            "Starting file stream");
                    log.info("streamBucketDownload — bucket='{}', fromDate='{}', toDate='{}'",
                            bucketName, request.getFromDate(), request.getToDate());
                    zos.putNextEntry(zipExportUtil.encryptedParams(filesEntryName));
                    final long[] throttle = { 0L, 0L };
                    final java.util.concurrent.atomic.AtomicLong effectiveTotal =
                            new java.util.concurrent.atomic.AtomicLong(bucketTotalBytes);
                    boolean wrote = filestoreClient.streamBucketDownload(
                            bucketName,
                            request.getFromDate(),
                            request.getToDate(),
                            new NonClosingOutputStream(zos),
                            bytesRead -> progressTracker.reportExportFileStream(
                                    progressKey, bytesRead, effectiveTotal.get(),
                                    exportStartedAt, throttle),
                            effectiveTotal::set);
                    // Download complete — force 95% regardless of whether Content-Length was
                    // available. Without this, a chunked response with no Content-Length would
                    // leave the bar stuck at ~75% until complete() fires milliseconds later.
                    progressTracker.setStage(progressKey, "streaming-files", 95,
                            "Files streamed to archive");
                    zos.closeEntry();
                    if (wrote) {
                        log.info("Including filestore bucket '{}' in export ZIP", bucketName);
                    } else {
                        log.info("No files found in filestore bucket '{}', export contains metadata only", bucketName);
                    }
                });

                progressTracker.setStage(progressKey, "finalizing", 95,
                        "Finalizing export archive");
                success = true;
            } catch (IOException e) {
                progressTracker.fail(progressKey, "Stream failed: " + e.getMessage());
                log.warn("Export stream failed for '{}': {}", zipFileName, e.getMessage());
                throw e;
            } finally {
                try {
                    if (success) {
                        Files.move(tmpFile, destination, StandardCopyOption.REPLACE_EXISTING);
                        log.info("Export ZIP saved to: {}", destination.toAbsolutePath());
                        // Hold at 95% for one poll cycle so the frontend can see the
                        // "finalizing" state before we write 100%. Without this pause,
                        // setStage(95%) and complete(100%) both fire within ~10ms —
                        // far shorter than the 200ms frontend poll interval.
                        try { Thread.sleep(600); } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }
                        progressTracker.complete(progressKey, "Export complete");
                    } else {
                        Files.deleteIfExists(tmpFile);
                    }
                } catch (Exception cleanupEx) {
                    log.warn("Cleanup of export tmp file '{}' failed: {}", tmpFile, cleanupEx.getMessage());
                }
                releaseExportLock(exportLockKey, lockToken);
            }
        };

        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.parseMediaType("application/zip"))
                .body(body);
    }

    private void releaseExportLock(String key, String token) {
        try {
            redisTemplate.execute(RELEASE_LOCK_SCRIPT,
                    Collections.singletonList(key),
                    token);
        } catch (Exception releaseEx) {
            log.warn("Failed to release export lock {}: {}", key, releaseEx.getMessage());
        }
    }

    /**
     * Returns the current progress snapshot for an export. Frontend polls this
     * (typically every 1–2s) while a download is in flight to drive a progress
     * bar. Responds with stage="not_started" + percent=0 when no progress key
     * exists yet (rather than 404, so the UI can keep polling without
     * special-casing the gap between request submission and tracker init).
     */
    @GetMapping("/export/download")
    public ResponseEntity<org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody> downloadExportFile(
            @RequestParam String fileName) throws java.io.IOException {
        Path file = Paths.get(exportStoragePath).resolve(fileName);
        if (!Files.exists(file)) {
            throw new CustomException("FILE_NOT_FOUND", "Export file not found: " + fileName);
        }
        long fileSize = Files.size(file);
        org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody body = out -> Files.copy(file, out);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"" + fileName + "\"")
                .header("Content-Length", String.valueOf(fileSize))
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(body);
    }

    @GetMapping("/export/file-exists")
    public ResponseEntity<Map<String, Boolean>> exportFileExists(@RequestParam String fileName) {
        Path file = Paths.get(exportStoragePath).resolve(fileName);
        return ResponseEntity.ok(Map.of("exists", Files.exists(file)));
    }

    @GetMapping("/export/files")
    public ResponseEntity<List<String>> listExportFiles() {
        List<String> files = new ArrayList<>();
        Path storageDir = Paths.get(exportStoragePath);
        if (Files.exists(storageDir)) {
            try (java.nio.file.DirectoryStream<Path> ds = Files.newDirectoryStream(storageDir, "*.zip")) {
                for (Path p : ds) files.add(p.getFileName().toString());
            } catch (Exception e) {
                log.warn("Failed to list export files: {}", e.getMessage());
            }
        }
        files.sort(String::compareTo);
        return ResponseEntity.ok(files);
    }

    @GetMapping("/export/progress")
    public ResponseEntity<ProgressDto> getExportProgress(
            @RequestParam("examIdentifier") String examIdentifier,
            @RequestParam("examYear") Integer examYear) {
        ProgressDto progress = progressTracker.get(progressTracker.exportKey(examIdentifier, examYear));
        if (progress == null) {
            progress = ProgressDto.builder().stage("not_started").percent(0).build();
        }
        return ResponseEntity.ok(progress);
    }

    /**
     * Clears any stale import progress key so the next import starts fresh.
     * Must be called by the frontend BEFORE starting the XHR upload, because
     * Spring's multipart controller does not run until the full file is received
     * (which can take 10–30 s for large files). Without this, the first poll
     * fires while the file is still uploading and reads the old "done" state.
     */
    @DeleteMapping("/import/progress")
    public ResponseEntity<Void> resetImportProgress(
            @RequestParam(required = false, defaultValue = "pending") String examIdentifier,
            @RequestParam(required = false, defaultValue = "pending") String examYear) {
        progressTracker.clear(progressTracker.importKey(examIdentifier, examYear));
        return ResponseEntity.ok().build();
    }

    /**
     * Returns the current progress snapshot for an import. Same polling pattern
     * as /export/progress; queryable by either the placeholder key written
     * before the metadata is parsed (examIdentifier/examYear hints supplied at
     * upload time) or the canonical key the controller migrates to once the
     * payload is parsed.
     */
    @GetMapping("/import/progress")
    public ResponseEntity<ProgressDto> getImportProgress(
            @RequestParam("examIdentifier") String examIdentifier,
            @RequestParam("examYear") String examYear) {
        ProgressDto progress = progressTracker.get(progressTracker.importKey(examIdentifier, examYear));
        if (progress == null) {
            progress = ProgressDto.builder().stage("not_started").percent(0).build();
        }
        return ResponseEntity.ok(progress);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ExamImportResult> importExam(
            @RequestPart(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "examIdentifier", required = false) String examIdentifier,
            @RequestParam(value = "examYear", required = false) String examYear,
            @RequestParam(value = "fileName", required = false) String fileName) throws Exception {

        // Progress key is keyed by examIdentifier+year so the frontend can poll using the
        // same identifiers it already passes. When a file is uploaded we don't yet know
        // those values; resolve from the parsed payload once the JSON entry is read, and
        // until then write progress under a placeholder key based on the request-supplied
        // hints (or "pending" if neither is set).
        String earlyKey = progressTracker.importKey(
                examIdentifier != null ? examIdentifier : "pending",
                examYear != null ? examYear : "pending");
        long uploadTotal = file != null ? file.getSize() : 0L;
        progressTracker.start(earlyKey, uploadTotal, "preparing", "Receiving import archive");

        final String[] progressKeyHolder = { earlyKey };

        // Open the source as a streaming InputStream — either the multipart upload (Spring
        // spools above the configured threshold so heap is bounded) or, when no file was
        // uploaded, the locally-stored export ZIP for the given exam/year.
        InputStream source;
        try {
            if (file != null && !file.isEmpty()) {
                source = file.getInputStream();
            } else {
                if (fileName == null || fileName.isBlank()) {
                    throw new CustomException("VALIDATION_ERROR", "fileName is required when no file is uploaded.");
                }
                Path storedFile = Paths.get(exportStoragePath).resolve(fileName.trim());
                if (!Files.exists(storedFile)) {
                    log.warn("No file uploaded and no stored export found at: {}", storedFile.toAbsolutePath());
                    throw new CustomException("FILE_NOT_FOUND",
                            "Export file not found on server: " + fileName);
                }
                log.info("No file uploaded — reading export from local storage: {}", storedFile.toAbsolutePath());
                source = Files.newInputStream(storedFile);
                uploadTotal = Files.size(storedFile);
                progressTracker.start(earlyKey, uploadTotal, "preparing",
                        "Reading export from local storage");
            }
        } catch (CustomException e) {
            progressTracker.fail(progressKeyHolder[0], e.getMessage());
            log.error("Import failed: {}", e.getMessage());
            throw e;
        }

        // CountingInputStream lets the tracker tick as the upload (or local file) is
        // consumed by the ZipInputStream. The denominator was set above via
        // ProgressTracker.start, so percent is meaningful from the first byte.
        final long totalForProgress = uploadTotal;
        InputStream counted = new CountingInputStream(source, read ->
                progressTracker.reportBytes(progressKeyHolder[0], read,
                        "streaming-import", "Reading import archive"));

        try (InputStream zipBody = counted;
             ZipInputStream zis = new ZipInputStream(zipBody, zipPassword.toCharArray())) {

            ExamExportPayload payload = null;
            ExamImportResult result = null;
            boolean filesEntryHandled = false;

            // Read entries sequentially. The /export endpoint writes JSON first then the
            // bucket files ZIP, which is the order this loop expects; if the order is
            // reversed in some future archive layout, the explicit null-check on
            // `payload` below produces a clear error rather than a silent NPE.
            LocalFileHeader entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;

                String name = entry.getFileName();
                if (name.endsWith(".json")) {
                    progressTracker.setStage(progressKeyHolder[0], "importing-metadata", 5,
                            "Parsing metadata JSON");
                    payload = objectMapper.readValue(new NonClosingInputStream(zis), ExamExportPayload.class);
                    if (payload == null || payload.getExamData() == null
                            || payload.getExamData().getExamIdentifier() == null) {
                        throw new CustomException("INVALID_ARCHIVE",
                                "Metadata entry '" + name + "' is missing examData/examIdentifier.");
                    }
                    // Do NOT migrate the progress key. The frontend already holds the
                    // key it set up (pending:pending in browser-mode, examId:year in
                    // data-diode mode). Migrating to the canonical key causes the
                    // frontend to keep polling the old key and miss all phase updates.
                    final String dbKey = progressKeyHolder[0];
                    result = importService.importExam(payload, dbPhase -> {
                        String[] parts = dbPhase.split(":", 2);
                        String count = parts.length > 1 ? " (" + parts[1] + ")" : "";
                        int pct = switch (parts[0]) {
                            case "examData"         ->  8;
                            case "subjects"         -> 12;
                            case "masterQuestions"  -> 18;
                            case "contests"         -> 23;
                            case "finalSubmissions" -> 25;
                            default -> 0;
                        };
                        String msg = switch (parts[0]) {
                            case "examData"         -> "Exam data upserted";
                            case "subjects"         -> "Subjects upserted" + count;
                            case "masterQuestions"  -> "Master questions upserted" + count;
                            case "contests"         -> "Contests upserted" + count;
                            case "finalSubmissions" -> "Final submissions upserted" + count;
                            default -> parts[0];
                        };
                        if (pct > 0) progressTracker.setStage(dbKey, "importing-metadata", pct, msg);
                    });
                    log.info("Imported metadata from entry '{}'", name);
                } else if (name.endsWith("-files.zip")) {
                    if (payload == null) {
                        throw new CustomException("INVALID_ARCHIVE",
                                "Files entry '" + name + "' encountered before metadata; archive is malformed.");
                    }
                    progressTracker.setStage(progressKeyHolder[0], "uploading-files", 50,
                            "Streaming files to filestore");
                    String bucketName = payload.getExamData().getExamIdentifier().toLowerCase();
                    long filestoreTotal = payload.getSummary() != null
                            ? payload.getSummary().getTotalBucketBytes() : 0L;
                    final String fileUploadKey = progressKeyHolder[0];
                    int filesRestored = filestoreClient.streamUploadZip(
                            new NonClosingInputStream(zis),
                            bucketName,
                            bytesSent -> progressTracker.reportFileUpload(fileUploadKey, bytesSent, filestoreTotal),
                            // All bytes are now in the socket buffer but filestore hasn't responded yet.
                            // Set 90% HERE so it sits in Redis for the entire filestore processing
                            // duration (seconds for real data) — not just the milliseconds between
                            // streamUploadZip returning and complete() firing.
                            // This is why the bar was jumping 76% → 100%: the denominator mismatch
                            // caps byte-ratio progress at ~76%, and the post-return setStage/complete
                            // sequence was too fast for the 500ms poll to catch.
                            () -> progressTracker.setStage(progressKeyHolder[0], "uploading-files", 90,
                                    "Files uploaded — awaiting filestore"));
                    if (result != null) result.setFilesRestored(filesRestored);
                    filesEntryHandled = true;
                    log.info("Streamed {} file(s) to filestore bucket '{}'", filesRestored, bucketName);
                } else {
                    log.warn("Skipping unrecognised entry '{}'", name);
                }
            }

            if (payload == null) {
                throw new CustomException("INVALID_ARCHIVE",
                        "No JSON metadata file found in the uploaded ZIP. Please upload the ZIP produced by the /export endpoint.");
            }
            if (!filesEntryHandled) {
                log.info("No files ZIP found in the uploaded archive — filestore restore skipped");
            }

            // Upsert filestore table data (small JSON payload, safe to load fully)
            if ((payload.getFileStoreDetails() != null && !payload.getFileStoreDetails().isEmpty())
                    || (payload.getFileStoreAccessTenantUserRoles() != null && !payload.getFileStoreAccessTenantUserRoles().isEmpty())) {
                progressTracker.setStage(progressKeyHolder[0], "upserting-tables", 90,
                        "Upserting filestore table rows");
                filestoreClient.importData(payload.getFileStoreDetails(), payload.getFileStoreAccessTenantUserRoles());
                log.info("Filestore table data upserted (fileStoreDetails, fileStoreAccessTenantUserRoles)");
            }

            progressTracker.complete(progressKeyHolder[0], "Import complete");
            return ResponseEntity.ok(result);
        }
        catch (CustomException e) {
            progressTracker.fail(progressKeyHolder[0], e.getMessage());
            log.error("Import failed: {}", e.getMessage());
            throw e;
        } catch (ResourceNotFoundException e) {
            progressTracker.fail(progressKeyHolder[0], e.getMessage());
            log.error("Import failed - resource not found: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            progressTracker.fail(progressKeyHolder[0], "Import failed: " + e.getMessage());
            log.error("Unexpected error during exam import: {}", e.getMessage(), e);
            throw new CustomException("IMPORT_FAILED", "Failed to import exam data. Please try again.");
        }
    }

    @PostMapping("/exams/detail")
    public ResponseEntity<ApiResponse<ExamData>> getExam(
            @Valid @RequestBody ExamIdentifier identifier) {
        try {
            ExamData exam = service.getExamById(identifier.getExamIdentifier());
            return ResponseEntity.ok(
                    ApiResponse.success("Exam fetched successfully", exam));
        }
        catch (CustomException e) {
            log.error("Error while fetching exam details: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }


    @PostMapping("/exams/assign-admin")
    public ResponseEntity<ApiResponse<Void>> assignAdminToExam(
            @Valid @RequestBody AssignAdminToExamRequest request) {
        try{
            service.assignAdminToExam(
                    request.getExamIdentifier(),
                    request.getSubjectName(),
                    request.getAdminUuid(),
                    request.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString());

            return ResponseEntity.ok(
                    ApiResponse.success("Admin assigned to subject successfully", null));
        }
        catch (CustomException e) {
            log.error("Error while assigning admin to subject: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/exams/remove-admin")
    public ResponseEntity<ApiResponse<Void>> removeAdminFromExam(
            @Valid @RequestBody AssignAdminToExamRequest request) {
        try {
            service.removeAdminFromExam(
                    request.getExamIdentifier(),
                    request.getSubjectName(),
                    request.getAdminUuid(),
                    request.getRequestInfo().getUserInfo().getUserDetails().getUuid());

            return ResponseEntity.ok(
                    ApiResponse.success("Admin removed from subject successfully", null));
        }
        catch (CustomException e) {
            log.error("Error while removing admin from subject: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }



    @PostMapping(value = "/bulkCreateAdmin", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> adminBulkCreateUsers(
            @RequestHeader(name = "Authorization") String token,
            @RequestPart("file") MultipartFile file,
            @RequestParam("actionType") String actionType,
            @RequestParam("delete_test_users") String deleteTestUsers
    ) {
        try {
            AuthResponseDto authResponse = authClientService.validateToken(token);

            if (authResponse == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Invalid or Expired Token.");
            }
            ExcelValidation.validateExcelFile(file,List.of());
            return service.bulkCreateAdminUsers(file, actionType, deleteTestUsers);
        }
        catch (CustomException e) {
            log.error("Error while creating Admin: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @GetMapping("/_getPublicKey")
    public ResponseEntity<Map<String, String>> getPublicKey() {
        return ResponseEntity.ok(Map.of("publicKey", rsaKeyUtil.getPublicKeyPem()));
    }

    @PostMapping("/flush-export-data")
    public ResponseEntity<Map<String, Object>> flushExportData(
            @RequestBody Map<String, Object> request) {
        String examIdentifier = (String) request.getOrDefault("examIdentifier", "all");
        Object examYear = request.get("examYear");

        log.info("FLUSH EXPORT DATA requested — examIdentifier: {}, examYear: {}", examIdentifier, examYear);
        try {
            Map<String, Object> result;
            if ("all".equalsIgnoreCase(examIdentifier)) {
                result = service.flushAllExportFiles(exportStoragePath);
            } else {
                result = service.flushExportFile(exportStoragePath, examIdentifier, examYear != null ? examYear : "");
            }
            return ResponseEntity.ok(result);
        } catch (CustomException e) {
            log.error("Flush export failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "message", e.getMessage()));
        } catch (Exception e) {
            log.error("Failed to flush export data: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Failed to flush export data: " + e.getMessage()
                    ));
        }
    }

    @PostMapping("/contest-summary")
    public ResponseEntity<ApiResponse<ContestSummaryResponse>> getContestSummary(
            @Valid @RequestBody ContestSummaryRequest request) {
        try {
            ContestSummaryResponse summary = service.getContestSummary(
                    request.getExamIdentifier(), request.getSubject());
            return ResponseEntity.ok(
                    ApiResponse.success("Contest summary fetched successfully", summary));
        } catch (CustomException e) {
            log.error("Error fetching contest summary: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/flushData")
    public ResponseEntity<Map<String, Object>> flushAllData(
            @RequestBody @Valid ExamFlushDto examFlushDto,
            @RequestHeader(value = "X-Flush-Secret", required = true) String encryptedFlushSecret
    ) {
        // Decrypt the RSA-encrypted flush secret
        String flushSecret;
        try {
            flushSecret = rsaKeyUtil.decrypt(encryptedFlushSecret);
        } catch (Exception e) {
            log.error("Failed to decrypt flush secret for examIdentifier: {}", examFlushDto.getExamIdentifier());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "message", "Invalid encrypted flush secret."));
        }

        // Secret validation
        if (!service.isValidFlushSecret(flushSecret)) {
            log.error("Unauthorized flush attempt for examIdentifier: {}", examFlushDto.getExamIdentifier());
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "success", false,
                            "message", "Unauthorized. Invalid flush secret."
                    ));
        }

        //Confirmation phrase check — prevents accidental single-call wipe
        String expectedPhrase = "CONFIRM-DELETE-" + examFlushDto.getExamIdentifier();
        if (!expectedPhrase.equals(examFlushDto.getConfirmationPhrase())) {
            log.error("Flush rejected — invalid confirmation phrase for: {}", examFlushDto.getExamIdentifier());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "success", false,
                            "message", "Invalid confirmation phrase. Expected: " + expectedPhrase
                    ));
        }

        log.warn("DATABASE FLUSH INITIATED for examIdentifier: {}", examFlushDto.getExamIdentifier());
        long startTime = System.currentTimeMillis();

        try {
            Map<String, Object> result = service.flushExamData(examFlushDto.getExamIdentifier());
            long duration = System.currentTimeMillis() - startTime;
            log.warn("DATABASE FLUSH COMPLETED in {}ms for examIdentifier: {}",
                    duration, examFlushDto.getExamIdentifier());

            result.put("durationMs", duration);
            return ResponseEntity.ok(result);

        } catch (CustomException e) {
            log.error("FLUSH REJECTED: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "message", e.getMessage()));

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("DATABASE FLUSH FAILED after {}ms: {}", duration, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Database flush failed: " + e.getMessage(),
                            "durationMs", duration
                    ));
        }
    }

    // ─── Contest viewing endpoints (reuse ExpertService, bypass assignment check) ───

    private List<String> getSuperAdminRoles() {
        return List.of("BOARD.SUPER_ADMIN");
    }

    @PostMapping("/contests/grouped-by-all-sources-no-dup")
    public ResponseEntity<SimpleGroupedResponse> getGroupedContestsAllSourcesNoDup(
            @Valid @RequestBody GroupedContestsRequest req) {
        try {
            return ResponseEntity.ok(
                    expertService.getSimpleGroupedContestsAllSourcesNoDup(
                            "", req.getMasterQnCode(), req.getOption().toUpperCase(), getSuperAdminRoles()
                    )
            );
        } catch (CustomException e) {
            log.error("Error fetching grouped contests: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw new CustomException("FETCH_FAILED", "Failed to fetch grouped contests.");
        }
    }

    @PostMapping("/contests/group/details-by-all-sources-no-dup")
    public ResponseEntity<List<ContestResponse>> getGroupDetailsAllSourcesNoDup(
            @Valid @RequestBody GroupContestsRequest request) {
        try {
            return ResponseEntity.ok(
                    expertService.getContestsForGroupAllSourcesNoDup(
                            "", request.getGroupId(), request.getMasterQnCode(), request.getOption(), getSuperAdminRoles()
                    )
            );
        } catch (CustomException e) {
            log.error("Error fetching group details: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw new CustomException("FETCH_FAILED", "Failed to fetch group details.");
        }
    }

    @PostMapping("/contests/grouped-by-reason")
    public ResponseEntity<SimpleGroupedResponse> getGroupedContestsByReason(
            @Valid @RequestBody GroupedContestsRequest req) {
        try {
            return ResponseEntity.ok(
                    expertService.getSimpleGroupedContestsByReason(
                            "", req.getMasterQnCode(), req.getOption().toUpperCase(), getSuperAdminRoles()
                    )
            );
        } catch (CustomException e) {
            log.error("Error fetching grouped by reason: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw new CustomException("FETCH_FAILED", "Failed to fetch grouped contests by reason.");
        }
    }

    @PostMapping("/contests/reason-group/details")
    public ResponseEntity<List<ContestResponse>> getReasonGroupContests(
            @Valid @RequestBody ReasonGroupContestsRequest request) {
        try {
            return ResponseEntity.ok(
                    expertService.getContestsForReasonGroup(
                            "", request.getGroupId(), request.getMasterQnCode(), request.getOption().toUpperCase(), getSuperAdminRoles()
                    )
            );
        } catch (CustomException e) {
            log.error("Error fetching reason group details: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw new CustomException("FETCH_FAILED", "Failed to fetch reason group details.");
        }
    }
}
