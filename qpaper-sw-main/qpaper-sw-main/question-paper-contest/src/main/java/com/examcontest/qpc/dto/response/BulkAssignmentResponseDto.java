package com.examcontest.qpc.dto.response;

import lombok.*;

import java.util.List;

/**
 * Result of a bulk expert/approver assignment. Each per-question outcome is
 * tracked separately so the caller can show which ones succeeded and which
 * ones failed (e.g. because an approver had already finalized that question).
 */
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class BulkAssignmentResponseDto {

    private int totalRequested;
    private int successCount;
    private int failureCount;
    private List<String> succeeded;
    private List<FailureDetail> failures;

    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @Getter
    @Setter
    public static class FailureDetail {
        private String masterQnCode;
        private String errorCode;
        private String message;
    }
}
