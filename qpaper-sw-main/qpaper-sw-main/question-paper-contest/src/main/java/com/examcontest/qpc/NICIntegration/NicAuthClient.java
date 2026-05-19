package com.examcontest.qpc.NICIntegration;

import com.examcontest.qpc.dto.response.DatashareResponse;
import com.examcontest.qpc.dto.response.EncryptedEnvelope;
import com.examcontest.qpc.dto.response.ExamResult;
import com.examcontest.qpc.dto.response.NICTokenResponse;
import com.examcontest.qpc.security.CandidateUserClaims;
import com.examcontest.qpc.exception.InvalidNonceException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

@Slf4j
@Component
public class NicAuthClient {

    @Value("${nic.server.token.url}")
    private String nicServerTokenUrl;

    @Value("${nic.datashare.url}")
    private String nicDatashareUrl;

    @Value("${nic.datashare.private.key}")
    private String nicDatasharePrivateKey;

    // Old second NIC call fields (commented out):
    // @Value("${nic.server.candidate-details.url}")
    // private String nicCandidateDetailsUrl;
    // @Value("${nic.candidate-details.mock.enabled:true}")
    // private Boolean nicCandidateDetailsMockEnabled;

    @Value("${app.testing.jwt-token:}")
    private String mockFullJwtToken;

    @Value("${nic.integration.canary.testing.enabled}")
    private Boolean nicIntegrationCanaryTestingEnabled;

    @Value("${bel.client.id}")
    private String belClientId;

    @Value("${bel.client.secret}")
    private String belClientSecret;

    @Value("${bel.portal.frontend.url}")
    private String belPortalFrontendUrl;

    @Value("${pf.portala.host}")
    private String portalaHost;

    @Value("${pf.portala.validate-token}")
    private String portalValidate;

    @Value("${redis.key.prefix.nonce}")
    private String noncePrefix;

    @Value("${redis.key.prefix.user}")
    private String userPrefix;

    @Value("${redis.ttl.nonce.seconds}")
    private int nonceTtlSeconds;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final RedisTemplate<String, String> redisTemplate;

    public NicAuthClient(RestTemplate restTemplate, ObjectMapper objectMapper, RedisTemplate<String, String> redisTemplate) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    //Function to exchange code for token with NIC
//    public String exchangeCodeForJwtToken(String code) {
        // Prepare request parameters
//        HttpHeaders headers = new HttpHeaders();
//        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
//
//        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
//        params.add("grant_type", "token");
//        params.add("accessToken", code); // The short-lived code from NIC
//        params.add("client_id", belClientId);
//        params.add("client_secret", belClientSecret);
//
//        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(params, headers);
//
//        // Call NIC server token endpoint
//        try {
//            ResponseEntity<NICTokenResponse> response = restTemplate.exchange(
//                    nicServerTokenUrl,
//                    HttpMethod.POST,
//                    request,
//                    NICTokenResponse.class
//            );
//
//            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
//                return response.getBody().getJwtToken();
//            } else {
//                throw new RuntimeException("Failed to get JWT token from NIC server");
//            }
//        } catch (Exception e) {
//            throw new RuntimeException("Error calling NIC server: " + e.getMessage(), e);
//        }
        //For now just return hard token
//        return
//    }

    public String exchangeCodeForJwtToken(String code, String accessTok) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("accept", "application/json");
        headers.set("Authorization", "Bearer " + accessTok);
        if (Boolean.TRUE.equals(nicIntegrationCanaryTestingEnabled)) {
            headers.set("canary", "upsc-canary");
        }

        String url = UriComponentsBuilder.fromHttpUrl(nicServerTokenUrl)
                .queryParam("code", code)
                .queryParam("client_id", belClientId)
                .queryParam("client_secret", belClientSecret)
                .toUriString();

        HttpEntity<Void> request = new HttpEntity<>(headers);

        log.info("[NIC-TOKEN-EXCHANGE] >>> URL: {}, params - code: {}, client_id: {}", url, code, belClientId);

        try {
            ResponseEntity<NICTokenResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    request,
                    NICTokenResponse.class
            );

            log.info("[NIC-TOKEN-EXCHANGE] <<< Response: {}", response);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody().getAccess_token();
            } else {
                throw new RuntimeException("Failed to get JWT token from NIC server");
            }
        } catch (Exception e) {
            log.error("[NIC-TOKEN-EXCHANGE] <<< Error calling NIC server: {}", e.getMessage(), e);
            throw new RuntimeException("Error calling NIC server: " + e.getMessage(), e);
        }

        // Old POST approach (commented out):
        // HttpHeaders headers = new HttpHeaders();
        // headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        // headers.set("accept", "application/json");
        // headers.set("Authorization", "Bearer " + access_tok);
        // MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        // params.add("code", code);
        // params.add("client_id", belClientId);
        // params.add("client_secret", belClientSecret);
        // HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(params, headers);
        // restTemplate.exchange(nicServerTokenUrl, HttpMethod.POST, request, NICTokenResponse.class);
    }

    /**
     * Step 2: Call NIC datashare GET API with code + urn + exam codes,
     * decrypt all found envelopes and return CandidateUserClaims with exam list.
     */
    public CandidateUserClaims fetchAndDecryptDatashare(String code, String urn, List<String> examCodes, String accessToken) {
        log.info("[NIC-DATASHARE] >>> URN={}, examCodes={}", urn, examCodes);

        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(nicDatashareUrl)
                .queryParam("code", code)
                .queryParam("client_id", belClientId)
                .queryParam("client_secret", belClientSecret)
                .queryParam("urn", urn);
        examCodes.forEach(ec -> builder.queryParam("exam_code", ec));

        String url = builder.toUriString();

        HttpHeaders headers = new HttpHeaders();
        headers.set("accept", "application/json");
        headers.set("Authorization", "Bearer " + accessToken);
        if (Boolean.TRUE.equals(nicIntegrationCanaryTestingEnabled)) {
            headers.set("canary", "upsc-canary");
        }

        HttpEntity<Void> request = new HttpEntity<>(headers);
        log.info("[NIC-DATASHARE] >>> URL={}", url);

        try {
            ResponseEntity<DatashareResponse> response = restTemplate.exchange(
                    url, HttpMethod.GET, request, DatashareResponse.class);

            log.info("[NIC-DATASHARE] <<< Response status={}", response.getStatusCode());

            if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null
                    || response.getBody().getResultsByExam() == null) {
                throw new RuntimeException("Empty or error response from NIC datashare");
            }

            List<ExamResult> foundResults = response.getBody().getResultsByExam().stream()
                    .filter(r -> "found".equalsIgnoreCase(r.getStatus()))
                    .toList();

            log.info("[NIC-DATASHARE] Total results={}, found={}",
                    response.getBody().getResultsByExam().size(), foundResults.size());

            if (foundResults.isEmpty()) {
                throw new RuntimeException("No matching exam data found in NIC datashare response for URN=" + urn);
            }

            // Decrypt all found results and build CandidateUserClaims
            String candidateName = null;
            String applicationNumber = null;
            String rollNumber = null;
            String phoneNumber = null;
            String email = null;
            List<CandidateUserClaims.ExamDetail> examDetails = new java.util.ArrayList<>();

            for (int i = 0; i < foundResults.size(); i++) {
                ExamResult result = foundResults.get(i);
                log.info("[NIC-DATASHARE] Decrypting envelope for exam_code={}", result.getExamCode());
                Map<String, Object> data = decryptEnvelope(result.getData());
                log.info("[NIC-DATASHARE] Decrypted data for exam_code={}: {}", result.getExamCode(), data);

                // Common fields — extract from first result only (same across all exams)
                if (i == 0) {
                    candidateName     = data.get("NAME")      != null ? data.get("NAME").toString().trim()      : null;
                    applicationNumber = data.get("FORM_NO")   != null ? data.get("FORM_NO").toString().trim()   : null;
                    rollNumber        = data.get("ROLL_NO")   != null ? data.get("ROLL_NO").toString().trim()   : null;
                    phoneNumber       = data.get("MOBILE") != null ? data.get("MOBILE").toString().trim() : null;
                    email             = data.get("EMAIL")  != null ? data.get("EMAIL").toString().trim()  : null;
                    log.info("[NIC-DATASHARE] Common fields — name={}, applicationNumber={}, rollNumber={}, phoneNumber={}, email={}",
                            candidateName, applicationNumber, rollNumber, phoneNumber, email);

                    if (email == null || email.isBlank()) {
                        throw new RuntimeException("Email not found in NIC datashare response for URN=" + urn);
                    }
                }

                String examCode       = result.getExamCode();
                String examYear       = data.get("YEAR")            != null ? data.get("YEAR").toString().trim()            : null;
                String examIdentifier = data.get("EXAM_IDENTIFIER") != null ? data.get("EXAM_IDENTIFIER").toString().trim() : null;

                if (examIdentifier == null || examIdentifier.isBlank()) {
                    throw new RuntimeException("EXAM_IDENTIFIER not found in NIC datashare response for exam_code=" + examCode + ", URN=" + urn);
                }

                log.info("[NIC-DATASHARE] ExamDetail — examCode={}, examYear={}, examIdentifier={}", examCode, examYear, examIdentifier);

                CandidateUserClaims.ExamDetail detail = CandidateUserClaims.ExamDetail.builder()
                        .examCode(examCode)
                        .examYear(examYear)
                        .examIdentifier(examIdentifier)
                        .build();

                examDetails.add(detail);
                log.info("[NIC-DATASHARE] ExamDetail built: {}", detail);
            }

            CandidateUserClaims claims = CandidateUserClaims.builder()
                    .urn(urn)
                    .name(candidateName)
                    .applicationNumber(applicationNumber)
                    .rollNumber(rollNumber)
                    .email(email)
                    .phoneNumber(phoneNumber)
                    .examDetails(examDetails)
                    .build();

            log.info("[NIC-DATASHARE] CandidateUserClaims built successfully: {}", claims);
            return claims;

        } catch (Exception e) {
            log.error("[NIC-DATASHARE] <<< Error: {}", e.getMessage(), e);
            throw new RuntimeException("Error calling NIC datashare: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> decryptEnvelope(EncryptedEnvelope envelope) {
        if (!"RSA-OAEP-SHA256_AES-256-GCM".equals(envelope.getScheme())) {
            throw new RuntimeException("Unsupported encryption scheme: " + envelope.getScheme());
        }

        try {
            byte[] wrappedKey = Base64.getDecoder().decode(envelope.getWrappedKey());
            byte[] nonce = Base64.getDecoder().decode(envelope.getNonce());
            byte[] ciphertext = Base64.getDecoder().decode(envelope.getCiphertext());

            // Step 1: RSA-OAEP-SHA256 — decrypt wrapped AES key
            byte[] aesKey = rsaDecryptOaepSha256(wrappedKey);
            if (aesKey.length != 32) {
                throw new RuntimeException("Invalid AES key length after RSA decrypt: " + aesKey.length);
            }

            // Step 2: AES-256-GCM — decrypt ciphertext (last 16 bytes = GCM tag)
            byte[] plaintext = aesGcmDecrypt(aesKey, nonce, ciphertext);

            // Step 3: Parse UTF-8 JSON
            String json = new String(plaintext, StandardCharsets.UTF_8);
            log.info("[NIC-DATASHARE] Decrypted payload: {}", json);
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to decrypt NIC datashare envelope", e);
        }
    }

    private byte[] rsaDecryptOaepSha256(byte[] encryptedKey) throws Exception {
        PrivateKey privateKey = loadNicDatasharePrivateKey();
        OAEPParameterSpec oaepParams = new OAEPParameterSpec(
                "SHA-256", "MGF1", new MGF1ParameterSpec("SHA-256"), PSource.PSpecified.DEFAULT);
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        cipher.init(Cipher.DECRYPT_MODE, privateKey, oaepParams);
        return cipher.doFinal(encryptedKey);
    }

    private byte[] aesGcmDecrypt(byte[] key, byte[] nonce, byte[] ciphertextWithTag) throws Exception {
        SecretKeySpec secretKey = new SecretKeySpec(key, "AES");
        GCMParameterSpec gcmSpec = new GCMParameterSpec(128, nonce);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec);
        return cipher.doFinal(ciphertextWithTag);
    }

    private PrivateKey loadNicDatasharePrivateKey() throws Exception {
        // Strip any non-base64 characters (dots, spaces, newlines) just in case
        String cleanKey = nicDatasharePrivateKey.replaceAll("[^A-Za-z0-9+/=]", "");
        byte[] pkcs1Bytes = Base64.getDecoder().decode(cleanKey);
        // Convert PKCS#1 to PKCS#8 using BouncyCastle
        org.bouncycastle.asn1.pkcs.RSAPrivateKey pkcs1Key =
                org.bouncycastle.asn1.pkcs.RSAPrivateKey.getInstance(pkcs1Bytes);
        PrivateKeyInfo pkcs8Info = new PrivateKeyInfo(
                new AlgorithmIdentifier(PKCSObjectIdentifiers.rsaEncryption),
                pkcs1Key);
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(pkcs8Info.getEncoded());
        return KeyFactory.getInstance("RSA").generatePrivate(spec);
    }

    // Old getFullCandidateToken (commented out — replaced by fetchAndDecryptDatashare):
    // public String getFullCandidateToken(String urn, List<String> activeExamIdentifiers) {
    //     if (Boolean.TRUE.equals(nicCandidateDetailsMockEnabled)) { return mockFullJwtToken; }
    //     ... POST to nicCandidateDetailsUrl with urn + activeExams + client creds ...
    //     return response.getBody().getAccess_token();
    // }

    //Function to validate JWT Token using Portala where argument is token
//    public Map<String, Object> validateJwtWithPortalA(String token) {
//
//        // - Check claims (expiry, issuer, audience, etc.) --> Not provided by portal
//        // This will:
//        // - Verify JWT signature
//        // - Extract user information
//        // - Extract all candidate data from JWT payload
//        // - Used Portala API
//        String url = portalaHost + portalValidate;
//
//        // Headers
//        HttpHeaders headers = new HttpHeaders();
//        headers.setContentType(MediaType.APPLICATION_JSON);
//
//        // Body
//        Map<String, String> body = new HashMap<>();
//        body.put("token", token);
//
//        HttpEntity<Map<String, String>> requestEntity = new HttpEntity<>(body, headers);
//
//        try {
//            ResponseEntity<Map> response = restTemplate.exchange(
//                    url,
//                    HttpMethod.POST,
//                    requestEntity,
//                    Map.class
//            );
//
//            if (response.getStatusCode().is2xxSuccessful()) {
//                //if validation is successful set the jwtToken i want to set jwt token here only so i can access in part abcd
//
//                return response.getBody(); // contains claims or validation response
//            } else {
//                throw new RuntimeException("Token validation failed");
//            }
//
//        } catch (Exception e) {
//            throw new RuntimeException("Error calling Portal A validate-token API: " + e.getMessage(), e);
//        }
//    }

    /**
     * Generate nonce and store CandidateUserClaims JSON in Redis.
     *
     * NONCE_STORE structure:
     * - nonce: unique identifier
     * - status: UNUSED
     * - expiryTime: now + TTL seconds
     * - candidateUrn: urn
     * - jwtToken: serialized CandidateUserClaims JSON
     */
    public String generateBELNonce(String candidateClaimsJson, String urn) {
        String nonce = UUID.randomUUID().toString();
        log.info("[NONCE] Generating nonce for URN={}", urn);

        NonceData nonceData = new NonceData();
        nonceData.setNonce(nonce);
        nonceData.setStatus("UNUSED");
        nonceData.setExpiryTime(LocalDateTime.now().plusSeconds(nonceTtlSeconds));
        nonceData.setCandidateUrn(urn);
        nonceData.setJwtToken(candidateClaimsJson);

        try {
            String redisKey = noncePrefix + nonce;
            String nonceJson = objectMapper.writeValueAsString(nonceData);
            redisTemplate.opsForValue().set(redisKey, nonceJson, nonceTtlSeconds, TimeUnit.SECONDS);
            log.info("[NONCE] Stored nonce={} in Redis for URN={}, TTL={}s", nonce, urn, nonceTtlSeconds);
            return nonce;
        } catch (Exception e) {
            log.error("[NONCE] Failed to generate nonce for URN={}: {}", urn, e.getMessage(), e);
            throw new RuntimeException("Failed to generate nonce", e);
        }
    }

    // Old generateBELNonce (commented out — replaced above):
    // public String generateBELNonce(Map<String, Object> candidateData, String jwtToken, String urn) { ... }


    public NonceData validateAndConsumeNonceInternal(String nonce) {

        String redisKey = noncePrefix + nonce;
        String nonceJson = redisTemplate.opsForValue().get(redisKey);
        if (nonceJson == null) {
            throw new InvalidNonceException("Invalid or expired nonce");
        }

        NonceData nonceData;
        try {
            nonceData = objectMapper.readValue(nonceJson, NonceData.class);
        } catch (Exception e) {
            log.error("Failed to parse nonce data", e);
            throw new InvalidNonceException("Invalid nonce format");
        }

        // Check UNUSED
        if (!"UNUSED".equals(nonceData.getStatus())) {
            throw new InvalidNonceException("Nonce has already been used");
        }

        // Double expiry check
        if (nonceData.getExpiryTime().isBefore(LocalDateTime.now())) {
            throw new InvalidNonceException("Nonce has expired");
        }

        // Mark as USED
        nonceData.setStatus("USED");

        try {
            String updatedNonceJson = objectMapper.writeValueAsString(nonceData);
            Long ttl = redisTemplate.getExpire(redisKey, TimeUnit.SECONDS);

            if (ttl != null && ttl > 0) {
                redisTemplate.opsForValue().set(redisKey, updatedNonceJson, ttl, TimeUnit.SECONDS);
            }
        } catch (Exception e) {
            log.error("Failed to mark nonce as used", e);
            throw new RuntimeException("Failed to update nonce status");
        }

        return nonceData;
    }

}
