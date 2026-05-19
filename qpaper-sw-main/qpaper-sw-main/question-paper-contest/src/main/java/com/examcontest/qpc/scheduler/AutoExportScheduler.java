package com.examcontest.qpc.scheduler;

import com.examcontest.qpc.entity.ExamData;
import com.examcontest.qpc.repository.ExamDataRepository;
import com.examcontest.qpc.service.ExamExportService;
import com.examcontest.qpc.utils.FilestoreClient;
import com.examcontest.qpc.utils.NonClosingOutputStream;
import com.examcontest.qpc.utils.ZipExportUtil;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AutoExportScheduler {

    private final ExamDataRepository examDataRepository;
    private final ExamExportService exportService;
    private final FilestoreClient filestoreClient;
    private final ZipExportUtil zipExportUtil;
    private final ObjectMapper objectMapper;

    @Value("${exam.export.storage.path}")
    private String exportStoragePath;

    @Value("${zip_password}")
    private String zipPassword;

    @Value("${exam.auto.export.enabled:true}")
    private boolean autoExportEnabled;

    @Scheduled(cron = "${exam.auto.export.cron:0 0 3 * * *}")
    public void autoExportConfiguredExams() {
        if (!autoExportEnabled) {
            log.info("Auto-export is disabled — skipping.");
            return;
        }

        LocalDate yesterday = LocalDate.now().minusDays(1);
        LocalDateTime startOfYesterday = yesterday.atStartOfDay();
        LocalDateTime endOfYesterday   = yesterday.atTime(23, 59, 59);
        String yesterdayStr = yesterday.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

        List<ExamData> activeExams = examDataRepository.findExamsActiveOnDate(startOfYesterday, endOfYesterday);

        if (activeExams.isEmpty()) {
            log.info("Auto-export: no exams had an active contest window on {} — skipping.", yesterdayStr);
            return;
        }

        log.info("Auto-export started — {} exam(s) active on {}: {}",
                activeExams.size(), yesterdayStr,
                activeExams.stream().map(ExamData::getExamIdentifier).toList());

        for (ExamData exam : activeExams) {
            try {
                exportExamToDisk(exam, yesterdayStr);
            } catch (Exception e) {
                log.error("Auto-export failed for '{}': {}", exam.getExamIdentifier(), e.getMessage(), e);
            }
        }

        log.info("Auto-export run complete.");
    }

    private void exportExamToDisk(ExamData exam, String dateStr) throws Exception {
        String examIdentifier = exam.getExamIdentifier();
        int    examYear       = Integer.parseInt(exam.getExamYear());
        String bucketName     = examIdentifier.toLowerCase();

        log.info("Auto-export: starting export for '{}' ({}) — date: {}.", examIdentifier, examYear, dateStr);

        // 1. Build metadata payload with yesterday as both fromDate and toDate
        var payload = exportService.exportExam(examYear, examIdentifier, "auto-scheduler",
                dateStr, dateStr, null);

        // 2. Fetch filestore table data filtered to yesterday
        var filestoreData = filestoreClient.getExportData(bucketName, dateStr, dateStr);
        if (filestoreData != null) {
            payload.setFileStoreDetails(filestoreData.getFileStoreDetails());
            payload.setFileStoreAccessTenantUserRoles(filestoreData.getFileStoreAccessTenantUserRoles());
        }

        // 3. Build filenames using same convention as the controller
        //    e.g. UPSC-2026-10-05-2026-00-00-AM-10-05-2026-00-00-AM.zip
        String datePart     = dateStr + "-00-00-AM";
        String dateRange    = datePart + "-" + datePart;
        String jsonFileName = String.format("%s-%d-%s.json", examIdentifier, examYear, dateRange);
        String zipFileName  = String.format("%s-%d-%s.zip",  examIdentifier, examYear, dateRange);
        String filesEntry   = bucketName + "-files.zip";

        // 4. Write to .tmp then atomically rename on success — same pattern as controller
        Path storageDir = Paths.get(exportStoragePath);
        Files.createDirectories(storageDir);
        Path destination = storageDir.resolve(zipFileName);
        Path tmpFile     = storageDir.resolve(zipFileName + ".tmp");
        Files.deleteIfExists(tmpFile);

        boolean success = false;
        try (OutputStream tmpOut = Files.newOutputStream(tmpFile)) {
            zipExportUtil.writeStreamingZip(tmpOut, zipPassword, zos -> {
                // Entry 1: JSON metadata
                zos.putNextEntry(zipExportUtil.encryptedParams(jsonFileName));
                JsonGenerator gen = objectMapper.getFactory()
                        .createGenerator(new NonClosingOutputStream(zos))
                        .useDefaultPrettyPrinter();
                gen.disable(JsonGenerator.Feature.AUTO_CLOSE_TARGET);
                objectMapper.writeValue(gen, payload);
                gen.flush();
                zos.closeEntry();

                // Entry 2: filestore bucket files
                zos.putNextEntry(zipExportUtil.encryptedParams(filesEntry));
                boolean wrote = filestoreClient.streamBucketDownload(
                        bucketName, dateStr, dateStr, new NonClosingOutputStream(zos));
                zos.closeEntry();
                log.info("Auto-export '{}': filestore files {}.",
                        examIdentifier, wrote ? "included" : "not found — metadata only");
            });
            success = true;
        } finally {
            if (success) {
                Files.move(tmpFile, destination, StandardCopyOption.REPLACE_EXISTING);
                log.info("Auto-export '{}': saved to {}.", examIdentifier, destination.toAbsolutePath());
            } else {
                Files.deleteIfExists(tmpFile);
                log.warn("Auto-export '{}': export failed, tmp file cleaned up.", examIdentifier);
            }
        }
    }
}
