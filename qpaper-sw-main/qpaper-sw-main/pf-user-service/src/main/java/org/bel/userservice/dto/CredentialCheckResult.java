package org.bel.userservice.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CredentialCheckResult {
    private boolean authenticated;
    private boolean locked;
    private String messageCode;
    private String message;
    private int failedAttemptsBefore;   // failed attempts prior to this login
    private int remainingAttempts;      // how many tries left before lockout
}