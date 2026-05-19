package com.examcontest.qpc.scheduler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class ExportFileCleanupScheduler {

    @Value("${exam.export.storage.path}")
    private String exportStoragePath;

    @Value("${exam.export.cleanup.retention.days:30}")
    private int retentionDays;

    @Value("${exam.export.cleanup.enabled:true}")
    private boolean cleanupEnabled;

    @Scheduled(cron = "${exam.export.cleanup.cron:0 0 2 1 * *}")
    public void cleanupOldExportFiles() {
        if (!cleanupEnabled) {
            log.info("Export file cleanup is disabled — skipping.");
            return;
        }
        log.info("Export file cleanup started — deleting ZIPs older than {} days from '{}'",
                retentionDays, exportStoragePath);

        Path storageDir = Paths.get(exportStoragePath);
        if (!Files.exists(storageDir) || !Files.isDirectory(storageDir)) {
            log.warn("Export storage path does not exist or is not a directory: {}", exportStoragePath);
            return;
        }

        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        List<String> deleted = new ArrayList<>();
        List<String> failed = new ArrayList<>();

        try (var stream = Files.newDirectoryStream(storageDir, "*.zip")) {
            for (Path file : stream) {
                try {
                    BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
                    if (attrs.creationTime().toInstant().isBefore(cutoff)) {
                        Files.delete(file);
                        deleted.add(file.getFileName().toString());
                        log.info("Deleted old export file: {}", file.getFileName());
                    }
                } catch (IOException e) {
                    failed.add(file.getFileName().toString());
                    log.warn("Failed to delete export file {}: {}", file.getFileName(), e.getMessage());
                }
            }
        } catch (IOException e) {
            log.error("Export file cleanup failed — could not read storage directory: {}", e.getMessage());
            return;
        }

        log.info("Export file cleanup complete — deleted: {}, failed: {}", deleted.size(), failed.size());
        if (!deleted.isEmpty()) log.info("Deleted files: {}", deleted);
        if (!failed.isEmpty()) log.warn("Failed to delete: {}", failed);
    }
}
