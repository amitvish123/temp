package org.bel.userservice.util;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Utility for hashing and masking sensitive data (Aadhaar, PAN).
 * Uses HMAC-SHA256 with a secret key for secure one-way hashing.
 */
@Component
public class SensitiveDataUtil {

    private static String hmacSecret;

    @Value("${sensitive.data.hmac.secret}")
    public void setHmacSecret(String secret) {
        SensitiveDataUtil.hmacSecret = secret;
    }

    /**
     * Hash a value using HMAC-SHA256 and return Base64-encoded string.
     * Returns null if input is null or blank.
     */
    public static String hash(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(
                    hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] hashBytes = mac.doFinal(value.trim().getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashBytes);
        } catch (Exception e) {
            throw new RuntimeException("HMAC-SHA256 hashing failed", e);
        }
    }

    /**
     * Mask Aadhaar number: show last 4 digits only.
     * e.g., "888888888889" → "XXXX-XXXX-8889"
     */
    public static String maskAadhaar(String aadhaar) {
        if (aadhaar == null || aadhaar.length() < 4) return "XXXX-XXXX-XXXX";
        String last4 = aadhaar.substring(aadhaar.length() - 4);
        return "XXXX-XXXX-" + last4;
    }

    /**
     * Mask PAN number: show first 2 and last 2 characters only.
     * e.g., "PQRSX9999Z" → "PQ******9Z"
     */
    public static String maskPan(String pan) {
        if (pan == null || pan.length() < 4) return "**********";
        return pan.substring(0, 2) + "******" + pan.substring(pan.length() - 2);
    }
}
