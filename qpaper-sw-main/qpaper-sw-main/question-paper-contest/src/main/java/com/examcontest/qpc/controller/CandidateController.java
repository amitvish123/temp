package com.examcontest.qpc.controller;

import com.examcontest.qpc.dto.request.*;
import com.examcontest.qpc.dto.response.*;
import com.examcontest.qpc.entity.ExamData;
import com.examcontest.qpc.exception.CustomException;
import com.examcontest.qpc.exception.ExamNotInWindowException;
import com.examcontest.qpc.repository.ExamDataRepository;
import com.examcontest.qpc.repository.MasterQuestionRepository;
import com.examcontest.qpc.security.CandidateUserClaims;
import com.examcontest.qpc.security.UserClaims;
import com.examcontest.qpc.service.CandidateService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import org.apache.commons.io.FilenameUtils;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.IntStream;

@Slf4j
@RestController
@RequestMapping("/candidate")
@RequiredArgsConstructor
public class CandidateController {

    private static final long MAX_FILE_SIZE = 1_048_576L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");
    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of(
            "sh", "exe", "bat", "cmd", "ps1", "js", "php", "py", "rb", "pl", "vbs", "jar", "class", "msi");

    @Value("${pf.filestore.host}")
    private String filestoreHost;

    @Value("${pf.filestore.ctx}")
    private String filestoreCtx;

    @Value("${pf.filestore.url.download}")
    private String filestoreDownloadPath;

    @Value("${pf.filestore.url.upload}")
    private String filestoreUploadPath;

    @Value("${max.file.count.candidate}")
    private int maxFileCountCandidate;

    @Value("${pf.filestore.url.updateCount}")
    private String fileCountUpdatePath;

    @Value("${candidate.logout.api-key}")
    private String logoutApiKey;

    @Value("${bel.portal.frontend.url}")
    private String belPortalFrontendUrl;

    private final CandidateService candidateService;
    private final ExamDataRepository examDataRepository;
    private final ObjectMapper objectMapper;
    private final MasterQuestionRepository  masterQuestionRepository;

    @GetMapping("/profile")
    public ResponseEntity<CandidateProfileResponse> getCandidateProfile(
            HttpServletRequest httpRequest) {
        try {
            CandidateUserClaims candidateClaims = extractUserClaimsFromHeader(httpRequest);
            log.info("[PROFILE] Request for URN={}", candidateClaims.getUrn());
            CandidateProfileResponse profile = candidateService.getCandidateProfile(candidateClaims);
            return ResponseEntity.ok(profile);
        } catch (CustomException e) {
            log.error("[PROFILE] Error fetching candidate profile: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/key-answers")
    public ResponseEntity<List<KeyAnswerResponse>> getKeyAnswers(
            @Valid @RequestBody GetKeyAnswersRequest request,
            HttpServletRequest httpRequest) throws JsonProcessingException {
        try {
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            validateExamWindow(request.getExamIdentifier());
            List<KeyAnswerResponse> answers = candidateService.getKeyAnswers(
                    request.getSet(),
                    request.getSubject(),
                    request.getExamIdentifier(),
                    request.getExamYear(),
                    userClaims
            );
            return ResponseEntity.ok(answers);
        }
        catch (CustomException e) {
            log.error("Error while fetching question - answers: {}", e.getMessage());
            throw e;
        }catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/contests/draft")
    public ResponseEntity<String> createDraftContest(
            @Valid @RequestBody ContestRequest request,
            HttpServletRequest httpRequest) throws JsonProcessingException {
        try {
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            log.info("question number{}", request.getQnNum());
            String result = candidateService.createDraftContest(request, userClaims);
            return ResponseEntity.ok(result);
        }
        catch (CustomException e) {
            log.error("Error while fetching draft contests list: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/contests/delete")
    public ResponseEntity<String> deleteDraftContest(@RequestBody @Valid ContestDeleteDto request, HttpServletRequest httpRequest) throws JsonProcessingException {
        try {
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            candidateService.deleteDraftContest(request, userClaims);
        return new ResponseEntity<>("Contest deleted successfully.", HttpStatus.OK);
        }catch (CustomException e) {
            log.error("Error while Deleting drafted contests: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }

    }

    @PostMapping("/contests/detail")
    public ResponseEntity<ContestResponse> getDraftContest(
            @Valid @RequestBody GetContestDetailDto request,
            HttpServletRequest httpRequest) throws JsonProcessingException {

        try {
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            validateExamWindow(request.getExamIdentifier());

            boolean isExist = masterQuestionRepository.existsByMasterQnCode(request.getMasterQnCode());
            if (!isExist) {
                throw new CustomException("INVALID_INPUT", "Question does not exist.");
            }

            ContestResponse contestResponse =
                    candidateService.getDraftContestDetail(request, userClaims);

            // no contest found — fetch file details from filestore
            if (contestResponse == null || contestResponse.getId() == null) {
                List<FilestoreResponse> filestoreResponses =
                        candidateService.getFileDetailsFromFilestore(request, userClaims);

                if (filestoreResponses != null && !filestoreResponses.isEmpty()) {
                    List<ContestResponse.FileInfo> fileInfos =
                            IntStream.range(0, filestoreResponses.size())
                                    .mapToObj(i -> {
                                        FilestoreResponse f = filestoreResponses.get(i);

                                        ContestResponse.FileInfo fi = new ContestResponse.FileInfo();
                                        fi.setId((long) (i + 1));
                                        fi.setFileName(f.getFilename());
                                        fi.setFileStoreId(f.getFilestore_id());
                                        return fi;
                                    })
                                    .toList();
                    contestResponse.setFiles(fileInfos);
                }
            }

            return ResponseEntity.ok(contestResponse);

        } catch (CustomException e) {
            log.error("Error while fetching drafted contest detail: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            log.error("Unexpected error: {}", e.getMessage(), e);
            throw e;
        }
    }

    @PostMapping("/contests/list")
    public ResponseEntity<List<ContestResponse>> getDraftContests( @Valid @RequestBody GetDraftContests request,
            HttpServletRequest httpRequest) throws JsonProcessingException {
        try {
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            log.info("[DRAFT-LIST] subject={}", request.getSubject());
            List<ContestResponse> contests = candidateService.getDraftContests(userClaims, request.getSubject());
            return ResponseEntity.ok(contests);
        }
        catch (CustomException e) {
            log.error("Error while fetching contests list: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/contests/submit")
    public ResponseEntity<FinalSubmissionResponse> submitContests(
            @Valid @RequestBody ContestSubmitRequest request,
            HttpServletRequest httpRequest) throws JsonProcessingException {
        try {
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            FinalSubmissionResponse response = candidateService.finalSubmitContests(
                    request, userClaims);
            return ResponseEntity.ok(response);
        }
        catch (CustomException e) {
            log.error("Error while submitting contests: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

//    @PostMapping("/ack-details")
//    public ResponseEntity<MyFinalSubmissionResponse> getMyFinalSubmission(
//            HttpServletRequest httpRequest) {
//
//        UserClaims userClaims = extractAndValidateUserWithRedis(httpRequest);
//
//        MyFinalSubmissionResponse response = candidateService.getMyFinalSubmission(userClaims);
//
//        return ResponseEntity.ok(response);
//    }

    @PostMapping("/ack-details")
    public ResponseEntity<MyFinalSubmissionResponse> getMyFinalSubmission(
            @Valid @RequestBody AckDetailsRequest request,
            HttpServletRequest httpRequest) throws JsonProcessingException {
        try {
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            MyFinalSubmissionResponse response = candidateService.getMyFinalSubmission(
                    userClaims,
                    request.getSubject(),
                    request.getExamIdentifier(),
                    request.getExamYear()
            );

            return ResponseEntity.ok(response);
        }
        catch (CustomException e) {
            log.error("Error while fetching acknowledgement details: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/qpr/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest httpRequest) {

        String sessionId = httpRequest.getHeader("X-Candidate-Session-Id");
        if (sessionId == null || sessionId.isBlank()) {
            throw new SecurityException("No session token provided");
        }

        CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
        String urn = userClaims.getUrn();
        // Attempt to invalidate JWT token on NIC server, but don't block logout on failure
        boolean nicLogoutSuccess = false;
        try {
            Map<String, Object> nicResponse = candidateService.logoutByUrnNicServerCall(urn);
            nicLogoutSuccess = nicResponse != null && Boolean.TRUE.equals(nicResponse.get("success"));
            if (!nicLogoutSuccess) {
                log.warn("NIC server logout failed for URN: {}. Proceeding with local session cleanup.", urn);
            }
        } catch (Exception e) {
            log.error("Exception during NIC server logout for URN: {}. Proceeding with local session cleanup. Error: {}", urn, e.getMessage());
        }
        candidateService.removeSession(sessionId, urn);
        log.info("User logged out, session cleared for URN: {}", urn);

        return ResponseEntity.ok(Map.of(
                "message", "Logged out successfully",
                "urn", urn != null ? urn : ""
        ));
    }

    /**
     * Open API: Logout a candidate by URN.
     * Requires X-API-KEY header for authorization.
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logoutByUrn(
            @RequestBody Map<String, String> request,
            @RequestHeader(value = "X-API-KEY", required = true) String apiKey) {

        if (!logoutApiKey.equals(apiKey)) {
            throw new CustomException("UNAUTHORIZED", "Invalid API key.");
        }

        String candidateUrn = request.get("candidateUrn");
        if (candidateUrn == null || candidateUrn.isBlank()) {
            throw new CustomException("INVALID_INPUT", "candidateUrn is required.");
        }
        boolean loggedOut = candidateService.logoutByUrn(candidateUrn);
        if (!loggedOut) {
            throw new CustomException("NOT_FOUND", "No active session found for URN: " + candidateUrn);
        }

        log.info("Candidate logged out via API for URN: {}", candidateUrn);

        return ResponseEntity.ok(Map.of(
                "message", "Candidate logged out successfully",
                "candidateUrn", candidateUrn
        ));
    }

    private CandidateUserClaims extractUserClaimsFromHeader(HttpServletRequest request) {
        String userClaimsJson = request.getHeader("X-Candidate-UserClaims");
        if (userClaimsJson == null || userClaimsJson.isBlank()) {
            throw new SecurityException("No session token provided");
        }
        try {
            return objectMapper.readValue(userClaimsJson, CandidateUserClaims.class);
        } catch (Exception e) {
            throw new SecurityException("Invalid session data");
        }
    }

    @PostMapping(value = "/uploadFile", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FilestoreResponse> uploadFile(
            @RequestPart("file") MultipartFile file,
            @RequestPart("examIdentifier") String examIdentifier,
            @RequestPart("masterQnCode") String masterQnCode,
            @RequestPart("fileCount") String fileCount,
            HttpServletRequest httpRequest
    ) throws IOException {

        validateUploadedFile(file);

        try {
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            String urn = userClaims.getUrn();

            boolean isExist = masterQuestionRepository.existsByMasterQnCode(masterQnCode);
            if (!isExist) {
                throw new CustomException("INVALID_INPUT", "MasterQnCode does not exist.");
            }

            try {
                int count = Integer.parseInt(fileCount);
                if (count <= 0) {
                    throw new CustomException("INVALID_INPUT", "FileCount must be greater than 0.");
                }
                if (count > maxFileCountCandidate) {
                    throw new CustomException("INVALID_INPUT", "FileCount must not exceed " + maxFileCountCandidate + ".");
                }
            } catch (NumberFormatException e) {
                throw new CustomException("INVALID_INPUT", "fileCount must be a number.");
            }

            String requestJson = String.format("""
                {
                    "fileStoreDetailsDto": {
                        "accessType": "RESTRICTED",
                        "masterQnCode": "%s",
                        "fileCount": %s,
                        "accessToTenantUserRoles": [
                            { "tenantId": "UPSC", "roleId": "BOARD.ADMIN" },
                            { "tenantId": "UPSC", "roleId": "BOARD.APPROVER" },
                            { "tenantId": "UPSC", "roleId": "BOARD.EXPERT" },
                            { "tenantId": "UPSC", "roleId": "BOARD.SUPER_ADMIN" },
                            { "tenantId": "UPSC", "roleId": "BOARD.VIEWER" }
                        ]
                    }
                }
                """, masterQnCode, fileCount);

            ByteArrayResource fileResource = new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", fileResource);
            body.add("request", requestJson);
            body.add("urn", urn);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);

            String url = filestoreHost + filestoreCtx + filestoreUploadPath
                    + "/" + examIdentifier.trim() + "/_create";

            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<FilestoreResponse> response = restTemplate.postForEntity(
                    url, entity, FilestoreResponse.class);

            return ResponseEntity.ok(response.getBody());

        } catch (CustomException e) {
            throw e;

        } catch (HttpClientErrorException e) {
            // extract message from downstream service error response
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode errorBody = mapper.readTree(e.getResponseBodyAsString());
                String code    = errorBody.path("code").asText("INVALID_INPUT");
                String message = errorBody.path("message").asText("File upload failed.");
                throw new CustomException(code, message);
            } catch (CustomException ce) {
                throw ce;
            } catch (Exception parseEx) {
                throw new CustomException("INVALID_INPUT", e.getResponseBodyAsString());
            }

        } catch (Exception e) {
            log.error("File upload failed: {}", e.getMessage(), e);
            throw new CustomException("UPLOAD_FAILED", "File upload failed. Please try again.");
        }
    }

    private void validateUploadedFile(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new CustomException("INVALID_FILE_NAME", "File name must not be empty.");
        }
        String cleanedFilename = FilenameUtils.getName(originalFilename);
        if (cleanedFilename.length() > 50) {
            throw new CustomException("INVALID_FILE_NAME", "File name is too long. Maximum allowed length is 50 characters.");
        }
        if (!cleanedFilename.matches("^[a-zA-Z0-9 \\-_\\(\\)\\.]+$")) {
            throw new CustomException("INVALID_FILE_NAME",
                    "File name contains invalid characters. Only letters, numbers, spaces, hyphens, underscores, parentheses, and dots are allowed.");
        }
        String extension = FilenameUtils.getExtension(cleanedFilename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new CustomException("INVALID_FILE_TYPE",
                    "Invalid file type. Allowed formats: " + ALLOWED_EXTENSIONS);
        }
        // Reject any double extensions (e.g., "file.pdf.png", "file.exe.jpg")
        String[] nameParts = cleanedFilename.split("\\.");
        if (nameParts.length > 2) {
            throw new CustomException("INVALID_FILE_NAME",
                    "File name contains multiple extensions. Only a single file extension is allowed.");
        }
        // Validate Content-Type matches the file extension
        String contentType = file.getContentType();
        Map<String, Set<String>> allowedMimeTypes = Map.of(
                "pdf", Set.of("application/pdf"),
                "jpg", Set.of("image/jpeg", "image/jpg"),
                "jpeg", Set.of("image/jpeg", "image/jpg"),
                "png", Set.of("image/png")
        );
        Set<String> expectedMimes = allowedMimeTypes.get(extension);
        if (expectedMimes != null && (contentType == null || !expectedMimes.contains(contentType.toLowerCase()))) {
            throw new CustomException("INVALID_CONTENT_TYPE",
                    "Content-Type '" + contentType + "' does not match the file extension '." + extension + "'.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new CustomException("FILE_TOO_LARGE", "File size exceeds the 1MB limit.");
        }
    }

    @PostMapping("/download")
    public ResponseEntity<byte[]> downloadFile(
            @RequestBody DownloadRequestDto requestDto,
            HttpServletRequest httpRequest
    ) throws JsonProcessingException {

        try {
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            String urn = userClaims.getUrn();

            String fileStoreId = requestDto.getFileStoreId();

            String url =
                    filestoreHost
                            + filestoreCtx
                            + filestoreDownloadPath
                            + "?urn=" + urn
                            + "&fileStoreId=" + fileStoreId;

            RestTemplate restTemplate = new RestTemplate();

            ResponseEntity<byte[]> response =
                    restTemplate.postForEntity(
                            url,
                            null,
                            byte[].class
                    );


            HttpHeaders headers = new HttpHeaders();
            headers.putAll(response.getHeaders());

            return new ResponseEntity<>(
                    response.getBody(),
                    headers,
                    response.getStatusCode()
            );

        } catch (HttpClientErrorException | HttpServerErrorException ex) {
            return ResponseEntity
                    .status(ex.getStatusCode())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(ex.getResponseBodyAsByteArray());

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("""
                  {"code":"INTERNAL_ERROR","message":"Unexpected server error","errors":null}
                  """.getBytes());
        }
    }

    @PostMapping("/updateCount")
    public ResponseEntity<?> updateCount(
            @Valid @RequestBody FileCountUpdateDto dto,
            HttpServletRequest httpRequest) {

        try {
//            log.info("hello");
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            String urn = userClaims.getUrn();

            String userIdMasterQnCode = urn + "_" + dto.getMasterQnCode();

            String url = filestoreHost + filestoreCtx + fileCountUpdatePath;
//            log.info("url: {}", url);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = new HashMap<>();
            body.put("fileStoreId", dto.getFileStoreId().toString());
            body.put("fileCount", dto.getFileCount());
            body.put("userIdMasterQnCode", userIdMasterQnCode);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<String> response =
                    restTemplate.exchange(url, HttpMethod.POST, request, String.class);

            //send only "message" field from success response
            ObjectMapper mapper = new ObjectMapper();
            JsonNode successBody = mapper.readTree(response.getBody());
            String message = successBody.path("message").asText();

            return ResponseEntity.ok(message);

        } catch (CustomException e) {
            throw e;

        } catch (HttpClientErrorException e) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode errorBody = mapper.readTree(e.getResponseBodyAsString());
                String code    = errorBody.path("code").asText("INVALID_INPUT");
                String message = errorBody.path("message").asText("Request failed.");
                throw new CustomException(code, message);
            } catch (CustomException ce) {
                throw ce;
            } catch (Exception parseEx) {
                throw new CustomException("INVALID_INPUT", e.getResponseBodyAsString());
            }

        } catch (Exception e) {
            log.error("Update count API failed", e);
            throw new CustomException("INTERNAL_SERVER_ERROR", "Failed to update file count.");
        }
    }

    @PostMapping("/delete")
    public ResponseEntity<String> deleteFile(
            @RequestBody DownloadRequestDto requestDto,
            HttpServletRequest httpRequest
    ) throws JsonProcessingException {

        try {
            CandidateUserClaims userClaims = extractUserClaimsFromHeader(httpRequest);
            return candidateService.deleteFile(requestDto, userClaims.getUrn());

        } catch (HttpClientErrorException | HttpServerErrorException ex) {
            return ResponseEntity
                    .status(ex.getStatusCode())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(ex.getResponseBodyAsString());

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("""
            {"code":"INTERNAL_ERROR","message":"Unexpected server error","errors":null}
            """);
        }
    }

    @GetMapping("/callback")
    public  void handleNICCallback(
            @RequestParam String code,
            @RequestParam String state,
            @RequestParam String access_tok,
            HttpServletResponse response) throws IOException {

        log.info("[NIC-CALLBACK] >>> Incoming callback request from NIC");
        log.info("[NIC-CALLBACK] >>> Request params - code: {}, state: {}, access_tok: {}",
                code, state, access_tok);

        try {
            FormSubmitResponse formResponse = candidateService.processNICCallback(code, state, access_tok);
            log.info("[NIC-CALLBACK] <<< Response: {}", formResponse);

            String redirectUrl = String.format("%s?nonce=%s&status=%s",
                    formResponse.getRedirectUrl(), formResponse.getNonce(), formResponse.getStatus());
            log.info("[NIC-CALLBACK] <<< Redirecting to: {}", redirectUrl);
            response.sendRedirect(redirectUrl);

        } catch (Exception e) {
            log.error("[NIC-CALLBACK] <<< Error: {}", e.getMessage(), e);
            String errorRedirectUrl = String.format("%s?status=failed&message=%s",
                    belPortalFrontendUrl,
                    java.net.URLEncoder.encode(
                            e.getMessage() != null ? e.getMessage() : "Authentication failed", "UTF-8"));
            log.info("[NIC-CALLBACK] <<< Redirecting to frontend with failure: {}", errorRedirectUrl);
            response.sendRedirect(errorRedirectUrl);
        }
    }


    @PostMapping("/validate-nonce")
    public ResponseEntity<Map<String, String>> validateNonce(
            @Valid @RequestBody NonceValidationRequest request,
            HttpServletResponse response) {

        log.info("[VALIDATE-NONCE] >>> Incoming nonce validation request");
        log.info("[VALIDATE-NONCE] >>> Request body - nonce: {}", request.getNonce());

        try {
            String token = candidateService.validateAndConsumeNonce(
                    request.getNonce(),
                    response
            );

            log.info("[VALIDATE-NONCE] <<< Response - token: {}", token);
            return ResponseEntity.ok(Map.of("token", token));

        } catch (Exception e) {
            log.error("[VALIDATE-NONCE] <<< Error validating nonce", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Validation failed"));
        }
    }

    private void validateExamWindow(String examIdentifier) {
        ExamData examData = examDataRepository.findByExamIdentifier(examIdentifier)
                .orElseThrow(() -> new ExamNotInWindowException(
                        "No exam found for identifier: " + examIdentifier));

        LocalDateTime now = LocalDateTime.now();

        if (now.isBefore(examData.getExamContestStartTime())) {
            throw new ExamNotInWindowException(String.format(
                    "Contest has not started yet. It opens at %s.", examData.getExamContestStartTime()));
        }

        if (now.isAfter(examData.getExamContestEndTime())) {
            throw new ExamNotInWindowException(String.format(
                    "Contest has already closed. It ended at %s.", examData.getExamContestEndTime()));
        }
    }



}


