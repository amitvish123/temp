package com.examcontest.qpc.NICIntegration;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Nonce data structure stored in Redis
 * Key: contest_portal:nonce:{nonce}
 * Expiry: 30 seconds
 */
@Data
public class NonceData {
    /**
     * Unique nonce identifier (UUID)
     */
    private String nonce;

    /**
     * Status: UNUSED or USED
     */
    private String status;

    /**
     * Expiry time (now + 30 seconds)
     */
    private LocalDateTime expiryTime;

    /**
     * Candidate URN from JWT
     */
    private String candidateUrn;

    /**
     * Full candidate data from JWT for later session creation
     * This contains all the claims extracted from NIC's JWT
     */
    private Map<String, Object> candidateData;

    private String jwtToken;
}
