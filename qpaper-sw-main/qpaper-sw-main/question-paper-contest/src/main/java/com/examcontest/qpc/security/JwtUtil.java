//package com.examcontest.qpc.security;
//
//import io.jsonwebtoken.Claims;
//import io.jsonwebtoken.Jwts;
//import jakarta.servlet.http.Cookie;
//import jakarta.servlet.http.HttpServletRequest;
//import lombok.RequiredArgsConstructor;
//import org.springframework.stereotype.Component;
//
//import java.security.PublicKey;
//
//@Component
//@RequiredArgsConstructor
//public class JwtUtil {
//
//    private final PublicKey portalAPublicKey;
//
//    public String extractJwtFromRequest(HttpServletRequest request) {
//        // Check Authorization header
//        String authHeader = request.getHeader("Authorization");
//        if (authHeader != null && authHeader.startsWith("Bearer ")) {
//            return authHeader.substring(7);
//        }
//
//        // Check query parameter
//        String tokenParam = request.getParameter("token");
//        if (tokenParam != null && !tokenParam.isEmpty()) {
//            return tokenParam;
//        }
//
//        // Check cookies
//        Cookie[] cookies = request.getCookies();
//        if (cookies != null) {
//            for (Cookie cookie : cookies) {
//                if ("PORTAL_A_JWT".equals(cookie.getName())) {
//                    return cookie.getValue();
//                }
//            }
//        }
//
//        return null;
//    }
//
//    public UserClaims validateAndExtractClaims(String token) {
//        Claims claims = Jwts.parser()
//                .verifyWith(portalAPublicKey)
//                .build()
//                .parseSignedClaims(token)
//                .getPayload();
//
//        // Validate issuer and audience
//        if (!"NIC".equals(claims.getIssuer())) {
//            throw new SecurityException("Invalid issuer");
//        }
//
//        if (!claims.getAudience().contains("upsc-qn-contest-portal")) {
//            throw new SecurityException("Invalid audience");
//        }
//
//        // Extract user claims
//        UserClaims userClaims = new UserClaims();
//        userClaims.setName(claims.get("name", String.class));
//        userClaims.setEmail(claims.get("email", String.class));
//        userClaims.setUrn(claims.get("urn", String.class));
//        userClaims.setExam(claims.get("exam", String.class));
//        userClaims.setExamYear(claims.get("exam_year", Integer.class));
//        userClaims.setExamStage(claims.get("exam_stage", String.class));
//        userClaims.setIsRegistered(claims.get("is_registered", Boolean.class));
//        userClaims.setContestEligible(claims.get("contest_eligible", Boolean.class));
//
//        return userClaims;
//    }
//}


package com.examcontest.qpc.security;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;


import java.security.PublicKey;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtUtil {

    private final PublicKey portalAPublicKey;
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String REDIS_USER_PREFIX = "contest_portal:user:";
    private static final int CACHE_TTL_MINUTES = 480; // 8 hours

    /**
     * Extracts JWT from request (Authorization header, query param, or cookie)
     */
    public String extractJwtFromRequest(HttpServletRequest request) {
        // Check Authorization header
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }

        // Check query parameter
        String tokenParam = request.getParameter("token");
        if (tokenParam != null && !tokenParam.isEmpty()) {
            return tokenParam;
        }

        // Check cookies
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("PORTAL_A_JWT".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }

        return null;
    }

    /**
     * Verifies the RS256 signature of the URN-only JWT from NIC's first SSO call
     * and returns the {@code urn} claim.
     */
    public String extractUrnOnly(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(portalAPublicKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if (!"NIC".equals(claims.getIssuer())) {
            throw new SecurityException("Invalid issuer in URN token");
        }

        Object urn = claims.get("urn");
        return urn == null ? null : urn.toString();

        // Old approach — no signature verification (commented out):
        // String[] parts = token.split("\\.");
        // if (parts.length != 3) throw new IllegalArgumentException("Invalid JWT format: expected 3 parts");
        // String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        // Map<String, Object> claims = objectMapper.readValue(payloadJson, new TypeReference<Map<String, Object>>() {});
        // Object urn = claims.get("urn");
        // return urn == null ? null : urn.toString();
    }

    /**
     * Parses a plain JSON string (not a JWT) directly into UserClaims.
     * Used when candidate data comes from the datashare decryption flow.
     */
    public UserClaims extractClaimsFromPlainJson(String json) throws JsonProcessingException {
        Map<String, Object> claims = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        return mapToUserClaims(claims);
    }

    /**
     * Decodes JWT payload without signature verification and extracts user claims.
     * Use only when validation is intentionally skipped (e.g. /candidate/profile).
     */
    public UserClaims decodeOnlyAndExtractClaims(String token) throws JsonProcessingException {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid JWT format: expected 3 parts");
        }
        String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        Map<String, Object> claims = objectMapper.readValue(payloadJson, new TypeReference<Map<String, Object>>() {});
        return mapToUserClaims(claims);
    }

    private UserClaims mapToUserClaims(Map<String, Object> claims) {
        UserClaims uc = new UserClaims();
        uc.setName(getString(claims, "name"));
        uc.setEmail(getString(claims, "email"));
        uc.setUrn(getStringOrNumber(claims, "urn"));
        uc.setPhNum(getString(claims, "phone_number"));
        uc.setApplnNum(getStringOrNumber(claims, "application_number"));
        uc.setRollNum(getString(claims, "roll_number"));
        uc.setSubject(getString(claims, "sub"));
        uc.setPaperDetails(extractPaperDetails(claims.get("paper_details")));
        uc.setExamIdentifier(getString(claims, "exam_identifier"));
        uc.setExam(getString(claims, "exam"));
        uc.setExamYear(getInteger(claims, "exam_year"));
        uc.setExamStage(getString(claims, "exam_stage"));
        uc.setIsRegistered(getBoolean(claims, "is_registered"));
        uc.setContestEligible(getBoolean(claims, "contest_eligible"));
        Object examDate = claims.get("exam_date");
        if (examDate instanceof Number) {
            uc.setExamDate(Date.from(Instant.ofEpochMilli(((Number) examDate).longValue())));
        } else if (examDate instanceof String && !((String) examDate).isEmpty()) {
            try {
                uc.setExamDate(Date.from(Instant.ofEpochMilli(Long.parseLong((String) examDate))));
            } catch (NumberFormatException ignored) { }
        }
        log.info("User claims (decode only): {}", uc);
        return uc;
    }

    private static String getString(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? null : v.toString();
    }

    private static String getStringOrNumber(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v == null) return null;
        return v instanceof Number ? String.valueOf(v) : v.toString();
    }

    private static Integer getInteger(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v == null) return null;
        if (v instanceof Number) return ((Number) v).intValue();
        if (v instanceof String) {
            try { return Integer.parseInt((String) v); } catch (NumberFormatException e) { return null; }
        }
        return null;
    }

    private static Boolean getBoolean(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v == null) return null;
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof String) return Boolean.parseBoolean((String) v);
        return null;
    }

    private java.util.List<UserClaims.PaperDetail> extractPaperDetails(Object raw) {
        if (raw == null) return null;
        return objectMapper.convertValue(raw, new TypeReference<java.util.List<UserClaims.PaperDetail>>() {});
    }

    /**
     * Validates JWT signature and basic claims only
     * Does NOT check Redis - that's done separately
     */
    public UserClaims validateAndExtractClaims(String token) throws JsonProcessingException {
        // Validate JWT signature and extract claims
        Claims claims = Jwts.parser()
                .verifyWith(portalAPublicKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        // Validate issuer and audience
        log.debug("Claims  in 147 : {}", claims);
        if (!"NIC".equals(claims.getIssuer())) {
            throw new SecurityException("Invalid issuer");
        }

        if (!claims.getAudience().contains("upsc-qn-contest-portal")) {
            throw new SecurityException("Invalid audience");
        }

        // Extract and return user claims
        return extractUserClaims(claims);
    }

    /**
     * Validates JWT AND checks if user exists in OUR Redis cache
     * Used by all protected endpoints (except /get-candidate)
     */
    public UserClaims validateWithRedisCheck(String token) throws JsonProcessingException {
        // First validate JWT
//        UserClaims userClaims = validateAndExtractClaims(token);

        //Skipping the jwt signature validation but redis check enabled.
        //TODO: Enable validateAndExtractClaims once hardcoded dev tokens are removed and real NIC tokens are in use
        UserClaims userClaims = decodeOnlyAndExtractClaims(token);
        log.info("User claims in line 166 in service: {}", userClaims);
        String urn = userClaims.getUrn();
        if (urn == null || urn.isEmpty()) {
            throw new SecurityException("URN not found in token");
        }

        // Check if user exists in OUR Redis cache
        String redisKey = REDIS_USER_PREFIX + urn;

        try {
            String cachedUserJson = redisTemplate.opsForValue().get(redisKey);
            log.info("Cached user json: {}", cachedUserJson);
            if (cachedUserJson == null) {
                log.warn("User not found in Redis cache: {}", urn);
                throw new SecurityException("Session not initialized. Please call /candidate/profile first.");
            }

            // User exists in cache, return the cached claims
            UserClaims cachedClaims = objectMapper.readValue(cachedUserJson, UserClaims.class);
            log.info("User claims: {}", objectMapper.writeValueAsString(cachedClaims));
            log.debug("User validated from Redis cache: {}", urn);
            return cachedClaims;

        } catch (SecurityException e) {
            throw e;
        } catch (Exception e) {
            log.error("Redis error while checking user: {}", urn, e);
            throw new SecurityException("Unable to verify session. Please try again.", e);
        }
    }

    /**
     * Stores user claims in OUR Redis cache
     * Called by /get-candidate endpoint after validating JWT
     */
    public void cacheUserClaims(UserClaims userClaims) {
        String urn = userClaims.getUrn();
        String redisKey = REDIS_USER_PREFIX + urn;

        try {
            String userJson = objectMapper.writeValueAsString(userClaims);
            redisTemplate.opsForValue().set(redisKey, userJson, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
            log.info("Cached user claims in Redis: {}", urn);
        } catch (Exception e) {
            log.error("Failed to cache user claims for URN: {}", urn, e);
            throw new RuntimeException("Failed to cache user session", e);
        }
    }

    /**
     * Checks if user exists in OUR Redis cache
     */
    public boolean isUserCached(String urn) {
        try {
            String redisKey = REDIS_USER_PREFIX + urn;
            return Boolean.TRUE.equals(redisTemplate.hasKey(redisKey));
        } catch (Exception e) {
            log.error("Error checking cache for URN: {}", urn, e);
            return false;
        }
    }

    /**
     * Removes user from OUR Redis cache (for logout)
     */
    public void removeUserFromCache(String urn) {
        try {
            String redisKey = REDIS_USER_PREFIX + urn;
            redisTemplate.delete(redisKey);
            log.info("Removed user from Redis cache: {}", urn);
        } catch (Exception e) {
            log.error("Failed to remove user from cache: {}", urn, e);
        }
    }

    /**
     * Extracts user claims from JWT
     */
    private UserClaims extractUserClaims(Claims claims) throws JsonProcessingException {
        UserClaims userClaims = new UserClaims();
        userClaims.setName(claims.get("name", String.class));
        userClaims.setEmail(claims.get("email", String.class));
        userClaims.setUrn(claims.get("urn", String.class));

        userClaims.setPhNum(claims.get("phone_number", String.class));
        userClaims.setApplnNum(claims.get("application_number", String.class));
        userClaims.setRollNum(claims.get("roll_number", String.class));
        userClaims.setSubject(claims.get("sub", String.class));
        userClaims.setPaperDetails(extractPaperDetails(claims.get("paper_details")));
        userClaims.setExamIdentifier(claims.get("exam_identifier", String.class));
        userClaims.setExam(claims.get("exam", String.class));
        userClaims.setExamYear(claims.get("exam_year", Integer.class));
        userClaims.setExamStage(claims.get("exam_stage", String.class));
        userClaims.setIsRegistered(claims.get("is_registered", Boolean.class));
        userClaims.setContestEligible(claims.get("contest_eligible", Boolean.class));
        Long examDateMillis = claims.get("exam_date", Long.class);
        if (examDateMillis != null) {
            userClaims.setExamDate(Date.from(Instant.ofEpochMilli(examDateMillis)));
        }

        log.info("User claims in 259: {}", objectMapper.writeValueAsString(userClaims));

        return userClaims;
    }
}



//-----BEGIN PUBLIC KEY-----
//MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEApqifACfuWoWioVPAaiZ5xPuM6ndlQqnoH2WIGTOQcEolof1MK18tWbp76I6RipChICmwnt29Aw6ykHm6uBFva4oinm6uveboSgG1ZSQDRlH7Fj6ot1+ERuLixxAwKyOMegFkbO0W4BnCTjpeG5KlyKXhaJppzMIyn9NE7ieMiVCJMBrAr/L0ioOckaxDw3pQI2DE3wVfFTzeh3iDkon4Ndqyb35iRMho1vHN4hoIMl9b6RMEUffmp5V0y3hC0uj63UMW0kR9PDR5N6OdZ8bq
//M/QaUvers9ipGCVCcT4IEPski4epJGSvOGXhGH4XRqU+UVwtr0fkfKxIqmF/zYJXxQIDAQAB
//-----END PUBLIC KEY-----




//{
//        "candidate": {
//        "name": "Neha Verma",
//        "email": "neha.verma@nic.in",
//        "urn": "URN:2024NEET10202341",
//        "exam": "UPSC",
//        "examYear": 2024,
//        "examStage": "QUALIFICATION",
//        "isRegistered": true,
//        "contestEligible": true
//        },
//        "message": "JWT generated successfully",
//        "status": "success",
//        "usage":{
//        "header":"Authorization: Bearer eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJOSUMiLCJhdWQiOlsidXBzYy1xbi1jb250ZXN0LXBvcnRhbCJdLCJuYW1lIjoiTmVoYSBWZXJtYSIsImVtYWlsIjoibmVoYS52ZXJtYUBuaWMuaW4iLCJ1cm4iOiJVUk46MjAyNE5FRVQxMDIwMjM0MSIsImV4YW0iOiJVUFNDIiwiZXhhbV95ZWFyIjoyMDI0LCJleGFtX3N0YWdlIjoiUVVBTElGSUNBVElPTiIsImlzX3JlZ2lzdGVyZWQiOnRydWUsImNvbnRlc3RfZWxpZ2libGUiOnRydWUsImlhdCI6MTc2OTA1NjIxOSwiZXhwIjoxNzcxNjQ4MjE5LCJqdGkiOiI4MzYwZTY4MC05MTJlLTRlNmUtOGU0OS04NTk3NTk5M2E3ODUifQ.C_ITGxheFT5Gt9Du3EH-J8FY7fkrMMoZ9ndZkBX3jzTVP4iBbdimyQhlcXqY8VVfsRNxJRy48BHLkWO23Yu3vcmpQ3-Smb--T864CKG8hoEZj4NxX_Rc7QKSjTHOFxXDl-1k667NPkQi6ken5zu-wn8bNNdZi6FLrTtN_iPHRI5WcXPJz4wFeXPfRxf_iMJw-HIPFVkcfD1Ty-jJKEXiWWUMi0SDgV2jAZhlEAYhvA9SaxlB45TMk__JflEmHOyoyPiLCvCJVRL_-KOwv4vopeQsVKt1RLxSPbSEBwsvBCr38PeOjCAYFdcsEl7xHmbFnWS5KCN5eTtkN94bodb9kA",
//        "updated" "header": "Authorization: Bearer eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJOSUMiLCJhdWQiOlsidXBzYy1xbi1jb250ZXN0LXBvcnRhbCJdLCJuYW1lIjoiTmVoYSBWZXJtYSIsImVtYWlsIjoibmVoYS52ZXJtYUBuaWMuaW4iLCJ1cm4iOiJVUk46MjAyNE5FRVQxMDIwMjM0MSIsImV4YW0iOiJVUFNDIiwiZXhhbV95ZWFyIjoyMDI0LCJleGFtX3N0YWdlIjoiUVVBTElGSUNBVElPTiIsImV4YW1faWRlbnRpZmllciI6IlVQU0MtMjAyNCIsImV4YW1fZGF0ZSI6MTc2OTIyODMyNDc3NCwiYXBwbGljYXRpb25fbnVtYmVyIjoiQVBQTi1VUFNDLTIwMjQtMDA0Iiwicm9sbF9udW1iZXIiOiJST0xMLTEwMDQiLCJwaG9uZV9udW1iZXIiOiI5ODc2NTQzMjEzIiwiaXNfcmVnaXN0ZXJlZCI6dHJ1ZSwiY29udGVzdF9lbGlnaWJsZSI6dHJ1ZSwiaWF0IjoxNzY5MjI5MDg4LCJleHAiOjE3NzE4MjEwODgsImp0aSI6IjA0OTlhMWZkLTdiNTQtNDQ0NS04YTBhLWUzYmU3ZTQ5ODY5NyJ9.EZPGSk5L888hSMr73PppZBRafJbo7NgIy5RXPE2wXA5A28cap-Pdy3gEATbbLR63s-rT0RCD_qbKOCNC4XJ61q7Aq85ejqs2-LbHYlVtd6cbAsotOLkANnqdj41dPZHfhdlpbwfS5AwfcX8jM6VPb5P2OcWsrNvvryJF_hjBBklDtAjFZeL0AdmT02aT5haCAuErXdT_h1Owi3ds0sMI-rLPH5SldwqY_xiHyA_Q7S-xWJcTT9mvQWYRXiuT_edSxUIZyT0qsZqqlg8l8zAzhsfTrVO7sc2857eck4BZ0ISJKAcAMwq6si631vys9DDR_uIvHIQK-XayIoizH-VH-A"
//        }



//{
//        "candidate": {
//        "name": "Rahul Kumar",
//        "email": "rahul.kumar@nic.in",
//        "urn": "URN:2024UPSC10102238",
//        "exam": "UPSC",
//        "examYear": 2024,
//        "examStage": "PRELIMS",
//        "isRegistered": true,
//        "contestEligible": true
//        },
//        "message": "JWT generated successfully",
//        "status": "success",
//        "usage": {
//        "header": "Authorization: Bearer eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJOSUMiLCJhdWQiOlsidXBzYy1xbi1jb250ZXN0LXBvcnRhbCJdLCJuYW1lIjoiUmFodWwgS3VtYXIiLCJlbWFpbCI6InJhaHVsLmt1bWFyQG5pYy5pbiIsInVybiI6IlVSTjoyMDI0VVBTQzEwMTAyMjM4IiwiZXhhbSI6IlVQU0MiLCJleGFtX3llYXIiOjIwMjQsImV4YW1fc3RhZ2UiOiJQUkVMSU1TIiwiaXNfcmVnaXN0ZXJlZCI6dHJ1ZSwiY29udGVzdF9lbGlnaWJsZSI6dHJ1ZSwiaWF0IjoxNzY5MDU2MzA0LCJleHAiOjE3NzE2NDgzMDQsImp0aSI6ImQ2NTkwNzdjLTc1YzItNGY0OC04Yzg3LTdiYzFkMThjZDU0NSJ9.JZp71emtqso_RfhSzqCpVWHwVcr_yR_a4gTJbbwzTxCtFNBgZgheAn_Rl69XBR24edFCpNXTvv_wG4TUPnr8ODkAiwyvslXyB6xN0kQCAj0s8WErCGWDwApnnVC-uFOd3__wR0QRd74_Urqp9ST5NFqenl0z1oqGhgSnt8aMKrhZtnfjgXWf4YI9ssRwuMWufTWf5CGSnOeyWZrPy9OAusjX-5P_fPmwi79yOdyXND6g_lAMzuQ74Pb0SlVdFHCbytM5WNihXpKk1rxJmr1MP6a49LnkWu2zgJBagZ7aY6x1H-SreBLoZ-fzKgEUB5hvN5CKs4_xlng2SWH9PCayDw"}
//       updated Authorization: Bearer eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJOSUMiLCJhdWQiOlsidXBzYy1xbi1jb250ZXN0LXBvcnRhbCJdLCJuYW1lIjoiUmFodWwgS3VtYXIiLCJlbWFpbCI6InJhaHVsLmt1bWFyQG5pYy5pbiIsInVybiI6IlVSTjoyMDI0VVBTQzEwMTAyMjM4IiwiZXhhbSI6IlVQU0MiLCJleGFtX3llYXIiOjIwMjQsImV4YW1fc3RhZ2UiOiJQUkVMSU1TIiwiZXhhbV9pZGVudGlmaWVyIjoiVVBTQy0yMDI0IiwiZXhhbV9kYXRlIjoxNzY5MjI4MzI0Nzc0LCJhcHBsaWNhdGlvbl9udW1iZXIiOiJBUFBOLVVQU0MtMjAyNC0wMDEiLCJyb2xsX251bWJlciI6IlJPTEwtMTAwMSIsInBob25lX251bWJlciI6Ijk4NzY1NDMyMTAiLCJpc19yZWdpc3RlcmVkIjp0cnVlLCJjb250ZXN0X2VsaWdpYmxlIjp0cnVlLCJpYXQiOjE3NjkyMjkyNTAsImV4cCI6MTc3MTgyMTI1MCwianRpIjoiMGIyMDdmNTMtNDJiNS00NmZlLWEyMzEtNjFjOWZiMTU5NzRlIn0.ZO5JBZ3p_jtJqy2wG_Y5xdca2aojl78aeiIGtwqcl2KCb4DVmLEnzAkpd1_7leFvBLZVvwQQES1tO4mIOtYGWe9EZc6N42ezWfGRRowU5AeVx5U_j4q2I-eJztiC3x4yDPHco6330b4kGLNTMQhzISxioVQMdV6IffrgPvMrKlQy32V02i7nv9OsGiXgod3K6MQ3GtppGV0oEXEyQHr3QtFASfqlNgpm_HP_nYGThxd4XgAb7a76exhZphEr9-4cdnupAl8R4O4maJDFcdwoRROl2nuxOjH0TPl8NgWvq3oZ77aWL_zRpwHUSmeGRw52oEkxDK1FhXXV3jAhw_z2ng



//{
//        "candidate": {
//        "name": "Amit Patel",
//        "email": "amit.patel@nic.in",
//        "urn": "URN:2024UPSC10102240",
//        "exam": "UPSC",
//        "examYear": 2024,
//        "examStage": "MAINS",
//        "isRegistered": true,
//        "contestEligible": true
//        },
//        "message": "JWT generated successfully",
//        "status": "success",
//        "usage":{
//        "header":"Authorization: Bearer eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJOSUMiLCJhdWQiOlsidXBzYy1xbi1jb250ZXN0LXBvcnRhbCJdLCJuYW1lIjoiQW1pdCBQYXRlbCIsImVtYWlsIjoiYW1pdC5wYXRlbEBuaWMuaW4iLCJ1cm4iOiJVUk46MjAyNFVQU0MxMDEwMjI0MCIsImV4YW0iOiJVUFNDIiwiZXhhbV95ZWFyIjoyMDI0LCJleGFtX3N0YWdlIjoiTUFJTlMiLCJpc19yZWdpc3RlcmVkIjp0cnVlLCJjb250ZXN0X2VsaWdpYmxlIjp0cnVlLCJpYXQiOjE3NjkwNTYzNTAsImV4cCI6MTc3MTY0ODM1MCwianRpIjoiMmY1NDI5ZDktYTdlMi00MTQzLWJmNGEtZDNiNTg0YzA3ZTZiIn0.ddZlG_bAQ1b8VsIN8fga3BawnBr4p9GdvorziM0ehtn-QqxOeA3lNT_VDTf_Bp1sukXze9PD0M_Lj6aeB1wQrlAOJIsI91ZxFR--CbSmdCwkHfVbg244Z1Rgp1iEhU-xlBImSx4mEe_sOAqAhQwQaPLI5tP-e8Sz723oQ1YGptbDn3vuR_4Es0YHn5742RMUZ1IWlg-AxLPa4WykwMdMd5whbBma_1A1GdXOg0WP8XH_gYBflACgJi0bIbcbfJSNSuoJkGjaLdJRAlbweqE_zh73MDHzLd5oJ5oOAGKua5_9cbB3aGju7SSuN3MHTaMpFTEoU3_iNjEvKDm5QeS8sQ"
//        updated "header": "Authorization: Bearer eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJOSUMiLCJhdWQiOlsidXBzYy1xbi1jb250ZXN0LXBvcnRhbCJdLCJuYW1lIjoiQW1pdCBQYXRlbCIsImVtYWlsIjoiYW1pdC5wYXRlbEBuaWMuaW4iLCJ1cm4iOiJVUk46MjAyNFVQU0MxMDEwMjI0MCIsImV4YW0iOiJVUFNDIiwiZXhhbV95ZWFyIjoyMDI0LCJleGFtX3N0YWdlIjoiTUFJTlMiLCJleGFtX2lkZW50aWZpZXIiOiJVUFNDLTIwMjQiLCJleGFtX2RhdGUiOjE3NjkyMjgzMjQ3NzQsImFwcGxpY2F0aW9uX251bWJlciI6IkFQUE4tVVBTQy0yMDI0LTAwMyIsInJvbGxfbnVtYmVyIjoiUk9MTC0xMDAzIiwicGhvbmVfbnVtYmVyIjoiOTg3NjU0MzIxMiIsImlzX3JlZ2lzdGVyZWQiOnRydWUsImNvbnRlc3RfZWxpZ2libGUiOmZhbHNlLCJpYXQiOjE3NjkyMjkzNDksImV4cCI6MTc3MTgyMTM0OSwianRpIjoiMzMwMjQ3ZGMtNWUyZC00MDY3LWI5OTktYmYyYTJkMDhhNDAwIn0.dHrodLAVQu7mDSl90JG571TaIrgOfbia21VeuCm1uIis3-WTvJKb8sAm6i-_Fj1IWR1aZhN2ENAXyjSqRWwf6vJOaO3bFjgr6u8LC5FDeiHss2wEkvC_-IGlIxGvP6sGbbkvefUXZod2tF3LwBtFuDg2is09OdPreuc5RBvbCwY5zymiCVRDFg_nFGi4C_qsSHX71Weyx_i28x5rCuE9FfABIIpp78x3yf3yqu1rK8ClqhopacjGfa3ZzGQqG9KScQ8UwaXsYREo7tIFqJ42ubqC7KQhBLwi8e_7LjKUCP9WxZR2-mxcGRiHxBb1zQVoh8EcgRJPqzsFu882NLmkVQ"
//        }



//{
//        "candidate": {
//        "name": "Priya Singh",
//        "email": "priya.singh@nic.in",
//        "urn": "URN:2024UPSC10102239",
//        "exam": "UPSC",
//        "examYear": 2024,
//        "examStage": "PRELIMS",
//        "isRegistered": true,
//        "contestEligible": true
//        },
//        "message": "JWT generated successfully",
//        "status": "success",
//        "usage":{
//        "header":"Authorization: Bearer eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJOSUMiLCJhdWQiOlsidXBzYy1xbi1jb250ZXN0LXBvcnRhbCJdLCJuYW1lIjoiUHJpeWEgU2luZ2giLCJlbWFpbCI6InByaXlhLnNpbmdoQG5pYy5pbiIsInVybiI6IlVSTjoyMDI0VVBTQzEwMTAyMjM5IiwiZXhhbSI6IlVQU0MiLCJleGFtX3llYXIiOjIwMjQsImV4YW1fc3RhZ2UiOiJQUkVMSU1TIiwiaXNfcmVnaXN0ZXJlZCI6dHJ1ZSwiY29udGVzdF9lbGlnaWJsZSI6dHJ1ZSwiaWF0IjoxNzY5MDU2Mzk4LCJleHAiOjE3NzE2NDgzOTgsImp0aSI6IjQ0OTFhNDQzLWViNmUtNDRiOS05YjdjLThhMjBhM2U3MDE1YSJ9.XFWSP_mA00yrqQtEM8rAo-HqqUO4AgrqsOMU4l65EBmg6H46wAXfzdRw3BqWGDPRk4-QXrOqZ7CpueCyBG1_ul199TdmBJ6nsVnD5NE0YebqLRVaBTqSoPmO8nrF-nJcExlzidJSqoWg1u1N0GF--cGoZRg4rTDvJ-SSNHGTwusKyTRmTgDb6jLzSohP9EK4Px-kr_OzXcso3DWK1FnITfMXOdYAvN9U9fQiWC7lhd6TfMuHEEbIbtHDoI8vTIu5BUmqIPIDadQI9wFwh7gz9QM8tXznVOZlJldMjz65agIS19rldbBQr_mOZOE8BY3xZkSJtQlyCAawhyPfjtugUw"
//        updated "header": "Authorization: Bearer eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJOSUMiLCJhdWQiOlsidXBzYy1xbi1jb250ZXN0LXBvcnRhbCJdLCJuYW1lIjoiUHJpeWEgU2luZ2giLCJlbWFpbCI6InByaXlhLnNpbmdoQG5pYy5pbiIsInVybiI6IlVSTjoyMDI0VVBTQzEwMTAyMjM5IiwiZXhhbSI6IlVQU0MiLCJleGFtX3llYXIiOjIwMjQsImV4YW1fc3RhZ2UiOiJQUkVMSU1TIiwiZXhhbV9pZGVudGlmaWVyIjoiVVBTQy0yMDI0IiwiZXhhbV9kYXRlIjoxNzY5MjI4MzI0Nzc0LCJhcHBsaWNhdGlvbl9udW1iZXIiOiJBUFBOLVVQU0MtMjAyNC0wMDIiLCJyb2xsX251bWJlciI6IlJPTEwtMTAwMiIsInBob25lX251bWJlciI6Ijk4NzY1NDMyMTEiLCJpc19yZWdpc3RlcmVkIjp0cnVlLCJjb250ZXN0X2VsaWdpYmxlIjp0cnVlLCJpYXQiOjE3NjkyMjg3MjQsImV4cCI6MTc3MTgyMDcyNCwianRpIjoiYTE3OWViODUtOTQ2NC00YzQ5LWI0NmQtZmQ4MDIzNTAxMmRjIn0.DDNtexZRDN4m6oHTYXo79gHb8An7n-Vtp4RluIcX37T9je7jviLzbeqyYgCWeO6_k-9JnzOG5vobqmi8pGJPaAjzr2DqlYJwKK-3fsV-spnRv0gOq60VR9I3-tXaWZ7TRbMiLBJmW3nKRM8Qyet13v2vOqBFjRdQeQmfM0T7KRrHDcMF1FrTit4Z1Htbjcd76ZlajpIQF6_uQa21u30czlAnzkSNMe9zGwqWa1qS6jGGl2biBshj-J_zpxCK7BcJQmdn0a_hIbbDCYWj34SYNZolqND94IbneSRk-n7Or3q840SRfuQYKb2ZqZjifxCnAQkhGpUKbu-xxjNFvZxcTQ"
//        }