package com.examcontest.qpc.utils;

import com.examcontest.qpc.entity.AuditDetails;

import java.time.LocalDateTime;

public final class AuditUtil {

    private AuditUtil() {}

    /**
     * Applies audit for both INSERT and UPDATE.
     * Detects insert automatically by checking createdAt.
     * Returns updated AuditDetails object.
     */
    public static AuditDetails apply(AuditDetails audit, String userId) {

        // Optional: auto-create if null (safer)
        if (audit == null) {
            audit = new AuditDetails();
        }

        LocalDateTime now = LocalDateTime.now();

        // INSERT case
        if (audit.getCreatedAt() == null) {
            audit.setCreatedBy(userId);
            audit.setCreatedAt(now);
            audit.setRevId(0);
        } else {
            // UPDATE case
            Integer currentRev = audit.getRevId();
            audit.setRevId(currentRev == null ? 1 : currentRev + 1);
        }

        // Always update
        audit.setUpdatedBy(userId);
        audit.setUpdatedAt(now);

        return audit;
    }
}
