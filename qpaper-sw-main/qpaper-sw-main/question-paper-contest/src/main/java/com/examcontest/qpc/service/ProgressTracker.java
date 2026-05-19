package com.examcontest.qpc.service;

import com.examcontest.qpc.dto.response.ProgressDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Redis-backed progress counter for long-running export/import jobs.
 * Writes a {@link ProgressDto} JSON snapshot to a per-job key with a TTL,
 * letting the corresponding /progress endpoint return current state to a
 * polling frontend without coupling the streaming controller path to the
 * frontend's update cadence.
 *
 * Writes are throttled (see {@link #reportBytes}) so a fast streaming loop
 * doesn't spam Redis on every buffer flush.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProgressTracker {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${redis.key.prefix.export.progress:contest_portal:export:progress:}")
    private String exportPrefix;

    @Value("${redis.key.prefix.import.progress:contest_portal:import:progress:}")
    private String importPrefix;

    @Value("${progress.ttl.seconds:3600}")
    private long progressTtlSeconds;

    /** Minimum byte delta between two consecutive Redis writes during streaming. */
    private static final long REPORT_BYTE_INTERVAL = 10L * 1024 * 1024;  // 10 MB

    /** Minimum elapsed time between two consecutive Redis writes during streaming. */
    private static final long REPORT_TIME_INTERVAL_MS = 750L;

    /** Finer thresholds for the export file-streaming phase (filestore → ZIP). */
    private static final long EXPORT_STREAM_BYTE_INTERVAL = 256L * 1024;  // 256 KB
    private static final long EXPORT_STREAM_TIME_INTERVAL_MS = 200L;

    public String exportKey(String examIdentifier, Object examYear) {
        return exportPrefix + examIdentifier + ":" + examYear;
    }

    public String importKey(String examIdentifier, Object examYear) {
        return importPrefix + examIdentifier + ":" + examYear;
    }

    public void start(String key, long totalBytes, String stage, String message) {
        long now = System.currentTimeMillis();
        write(key, ProgressDto.builder()
                .stage(stage)
                .percent(0)
                .processedBytes(0L)
                .totalBytes(totalBytes > 0 ? totalBytes : null)
                .message(message)
                .startedAt(now)
                .updatedAt(now)
                .build());
    }

    public void setStage(String key, String stage, int percent, String message) {
        ProgressDto current = get(key);
        ProgressDto.ProgressDtoBuilder b = ProgressDto.builder()
                .stage(stage)
                .percent(clamp(percent))
                .message(message)
                .updatedAt(System.currentTimeMillis());
        if (current != null) {
            b.processedBytes(current.getProcessedBytes());
            b.totalBytes(current.getTotalBytes());
            b.startedAt(current.getStartedAt());
        }
        write(key, b.build());
    }

    /**
     * Throttled byte-progress update. Safe to call every buffer flush — the tracker
     * decides whether to actually persist based on time/byte deltas.
     */
    public void reportBytes(String key, long processedBytes, String stage, String message) {
        ProgressDto current = get(key);
        long now = System.currentTimeMillis();
        if (current != null) {
            long lastBytes = current.getProcessedBytes() != null ? current.getProcessedBytes() : 0L;
            long lastTime = current.getUpdatedAt() != null ? current.getUpdatedAt() : 0L;
            if (processedBytes - lastBytes < REPORT_BYTE_INTERVAL && now - lastTime < REPORT_TIME_INTERVAL_MS) {
                return;
            }
        }

        Long total = current != null ? current.getTotalBytes() : null;
        int percent = computePercent(processedBytes, total);

        ProgressDto.ProgressDtoBuilder b = ProgressDto.builder()
                .stage(stage)
                .percent(percent)
                .processedBytes(processedBytes)
                .totalBytes(total)
                .message(message)
                .updatedAt(now);
        if (current != null && current.getStartedAt() != null) {
            b.startedAt(current.getStartedAt());
        } else {
            b.startedAt(now);
        }
        write(key, b.build());
    }

    /**
     * Progress update for the export file-streaming phase (filestore → ZIP → client/disk).
     *
     * Uses caller-provided throttle state ({@code long[2]: {lastBytes, lastTime}}) so the
     * check is done entirely in memory — no Redis GET per buffer flush, unlike
     * {@link #reportBytes}. Maps 0–bucketTotal raw bytes → 10–95 % of the overall export bar
     * (JSON phase occupies 0–10 %, finalizing takes 95–100 %).
     *
     * @param key          Redis progress key
     * @param bytesRead    cumulative raw bytes received from filestore so far
     * @param bucketTotal  total raw bytes expected (from getBucketSize); 0 → indeterminate
     * @param startedAt    epoch-ms when the export started (preserved across updates)
     * @param throttle     caller-owned long[2] = {lastBytes, lastTime}; must be initialised to {0,0}
     */
    public void reportExportFileStream(String key, long bytesRead, long bucketTotal,
                                        long startedAt, long[] throttle) {
        long now = System.currentTimeMillis();
        if (bytesRead - throttle[0] < EXPORT_STREAM_BYTE_INTERVAL
                && now - throttle[1] < EXPORT_STREAM_TIME_INTERVAL_MS) return;
        throttle[0] = bytesRead;
        throttle[1] = now;

        int filePct = bucketTotal > 0 ? clamp((int) ((bytesRead * 100L) / bucketTotal)) : 0;
        // Map 0-100 % of raw download bytes → 10-95 % of overall export bar.
        int mainPct = 10 + (filePct * 85 / 100);

        String msg = bucketTotal > 0
                ? String.format("Streaming files: %d / %d MB", bytesRead >> 20, bucketTotal >> 20)
                : String.format("Streaming files: %d MB downloaded", bytesRead >> 20);

        write(key, ProgressDto.builder()
                .stage("streaming-files")
                .percent(mainPct)
                .processedBytes(bytesRead)
                .totalBytes(bucketTotal > 0 ? bucketTotal : null)
                .message(msg)
                .startedAt(startedAt)
                .updatedAt(now)
                .build());
    }

    /**
     * Dedicated update path for the file-upload phase (qpc → filestore).
     * Throttled at 256 KB / 100 ms — much finer than {@link #reportBytes} so
     * the bar visibly climbs even for medium-sized uploads.
     *
     * Maps 0–100 % of file-upload bytes onto the 50–90 % band of the overall
     * import bar (uploading-files starts at 50 %, upserting-tables takes over
     * at 90 %). The bar can never regress; if the natural ratio comes in
     * lower than the current percent, the current percent is preserved.
     *
     * Stores {@code sent} and {@code total} in {@code processedBytes} /
     * {@code totalBytes} so the existing UI byte counter shows the file-upload
     * numerator/denominator during this phase.
     */
    public void reportFileUpload(String key, long sent, long total) {
        ProgressDto current = get(key);
        long now = System.currentTimeMillis();
        long lastSent = current != null && current.getProcessedBytes() != null
                ? current.getProcessedBytes() : 0L;
        long lastTime = current != null && current.getUpdatedAt() != null
                ? current.getUpdatedAt() : 0L;

        boolean byteThreshold = (sent - lastSent) >= 256L * 1024;   // 256 KB
        boolean timeThreshold = (now - lastTime) >= 100L;            // 100 ms
        if (!byteThreshold && !timeThreshold) return;

        // Scale: 0-100 % of file upload → 50-90 % of overall bar.
        int filePct = total > 0 ? clamp((int) ((sent * 100L) / total)) : 0;
        int mainPct = 50 + (filePct * 40 / 100);
        int currentPct = current != null ? current.getPercent() : 50;
        if (mainPct < currentPct) mainPct = currentPct;

        ProgressDto.ProgressDtoBuilder b = ProgressDto.builder()
                .stage("uploading-files")
                .percent(mainPct)
                .processedBytes(sent)
                .totalBytes(total > 0 ? total : null)
                .message("Streaming files to filestore")
                .updatedAt(now);
        if (current != null && current.getStartedAt() != null) {
            b.startedAt(current.getStartedAt());
        } else {
            b.startedAt(now);
        }
        write(key, b.build());
    }

    public void complete(String key, String message) {
        ProgressDto current = get(key);
        long now = System.currentTimeMillis();
        ProgressDto.ProgressDtoBuilder b = ProgressDto.builder()
                .stage("done")
                .percent(100)
                .message(message)
                .updatedAt(now);
        if (current != null) {
            b.processedBytes(current.getProcessedBytes());
            b.totalBytes(current.getTotalBytes());
            b.startedAt(current.getStartedAt());
        }
        write(key, b.build());
    }

    public void fail(String key, String message) {
        ProgressDto current = get(key);
        long now = System.currentTimeMillis();
        ProgressDto.ProgressDtoBuilder b = ProgressDto.builder()
                .stage("failed")
                .percent(current != null ? current.getPercent() : 0)
                .message(message)
                .updatedAt(now);
        if (current != null) {
            b.processedBytes(current.getProcessedBytes());
            b.totalBytes(current.getTotalBytes());
            b.startedAt(current.getStartedAt());
        }
        write(key, b.build());
    }

    public void clear(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Failed to clear progress key {}: {}", key, e.getMessage());
        }
    }

    public ProgressDto get(String key) {
        try {
            String json = redisTemplate.opsForValue().get(key);
            if (json == null) return null;
            return objectMapper.readValue(json, ProgressDto.class);
        } catch (Exception e) {
            log.warn("Failed to read progress for key {}: {}", key, e.getMessage());
            return null;
        }
    }

    private void write(String key, ProgressDto p) {
        try {
            String json = objectMapper.writeValueAsString(p);
            redisTemplate.opsForValue().set(key, json, progressTtlSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Failed to write progress for key {}: {}", key, e.getMessage());
        }
    }

    private int computePercent(long processed, Long total) {
        if (total == null || total <= 0) return 0;
        long pct = (processed * 100L) / total;
        return clamp((int) pct);
    }

    private int clamp(int p) {
        if (p < 0) return 0;
        if (p > 100) return 100;
        return p;
    }
}
