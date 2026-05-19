package com.examcontest.qpc.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Lightweight snapshot of an in-progress export or import job, written to Redis
 * by ProgressTracker and returned by the /progress endpoints. The frontend
 * polls one of these endpoints every ~1s to drive a progress bar.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProgressDto {

    /**
     * Current phase. One of:
     * preparing, streaming, finalizing, done, failed,
     * importing-metadata, uploading-files, upserting-tables.
     */
    private String stage;

    /** 0–100 progress estimate, computed from byte ratios where possible. */
    private int percent;

    /** Bytes processed so far (export: bytes streamed; import: bytes consumed from upload). */
    private Long processedBytes;

    /** Total bytes expected (may be null if unknown ahead of time). */
    private Long totalBytes;

    /** Free-form human message: "Streaming bucket files (file 12 of 1000)". */
    private String message;

    /** Epoch millis at first write — used by the UI to show elapsed time. */
    private Long startedAt;

    /** Epoch millis at most recent write. */
    private Long updatedAt;
}
