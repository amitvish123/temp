package com.examcontest.qpc.controller;

import com.examcontest.qpc.dto.request.*;
import com.examcontest.qpc.dto.response.ContestDetailResponse;
import com.examcontest.qpc.dto.response.ContestResponse;
import com.examcontest.qpc.dto.response.ExpertQuestionResponse;
import com.examcontest.qpc.dto.response.FilestoreResponse;
import com.examcontest.qpc.dto.response.SimpleGroupedResponse;
import com.examcontest.qpc.exception.CustomException;
import com.examcontest.qpc.repository.MasterQuestionRepository;
import com.examcontest.qpc.service.ExpertService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.AccessDeniedException;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/expert")
@RequiredArgsConstructor
@Slf4j
public class ExpertController {

    private final ExpertService expertService;

    @Value("${pf.filestore.host}")
    private String filestoreHost;

    @Value("${pf.filestore.ctx}")
    private String filestoreCtx;

    @Value("${max.file.count}")
    private int maxFileCount;

    private static final long MAX_FILE_SIZE = 1_048_576L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");
    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of(
            "sh", "exe", "bat", "cmd", "ps1", "js", "php", "py", "rb", "pl", "vbs", "jar", "class", "msi");

    @Autowired
    private MasterQuestionRepository masterQuestionRepository;

    @PostMapping(value = "/uploadFile", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FilestoreResponse> uploadFile(
            @RequestPart("file") MultipartFile file,
            @RequestPart("masterQnCode") String masterQnCode,
            @RequestPart("fileCount") String fileCount,
            HttpServletRequest httpRequest) {

        validateUploadedFile(file);
        boolean isExist = masterQuestionRepository.existsByMasterQnCode(masterQnCode);
        if (!isExist) {
            throw new CustomException("INVALID_INPUT", "MasterQnCode does not exist.");
        }

        try {
            int count = Integer.parseInt(fileCount);
            if (count <= 0) {
                throw new CustomException("INVALID_INPUT", "FileCount must be greater than 0.");
            }
            if (count > maxFileCount) {
                throw new CustomException("INVALID_INPUT", "FileCount must not exceed " + maxFileCount + ".");
            }
        } catch (NumberFormatException e) {
            throw new CustomException("INVALID_INPUT", "fileCount must be a number.");
        }

        String token = httpRequest.getHeader(HttpHeaders.AUTHORIZATION);
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        try {
            String uploadFileDtoStr = String.format("""
                {
                    "requestInfo": {
                        "authToken": "%s"
                    },
                    "fileStoreDetailsDto": {
                        "accessType": "RESTRICTED",
                        "masterQnCode": "%s",
                        "fileCount": %s,
                        "accessToTenantUserRoles": [
                            { "tenantId": "UPSC", "roleId": "BOARD.ADMIN" },
                            { "tenantId": "UPSC", "roleId": "BOARD.APPROVER" },
                            { "tenantId": "UPSC", "roleId": "BOARD.EXPERT" }
                        ]
                    }
                }
                """, token, masterQnCode, fileCount);

            ByteArrayResource fileResource = new ByteArrayResource(file.getBytes()) {
                @Override public String getFilename() { return file.getOriginalFilename(); }
            };

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", fileResource);
            body.add("uploadFileDtoStr", uploadFileDtoStr);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + token);

            String url = filestoreHost + filestoreCtx + "filestore/_create";

            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<FilestoreResponse> response = restTemplate
                    .postForEntity(url, new HttpEntity<>(body, headers), FilestoreResponse.class);

            return ResponseEntity.ok(response.getBody());

        } catch (CustomException e) {
            throw e;
        } catch (HttpClientErrorException e) {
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

    /**
     * Update attachment (fileStoreId/fileName) on an expert review immediately,
     * without requiring a full decision submit.
     */
    @PostMapping("/updateAttachment")
    public ResponseEntity<String> updateAttachment(
            @RequestBody ExpertReviewRequest request) {
        try {
            String expertIdentifier = String.valueOf(
                    request.getRequestInfo().getUserInfo().getUserDetails().getUuid());
            String result = expertService.updateAttachment(
                    expertIdentifier,
                    request.getMasterQnCode(),
                    request.getFileStoreId(),
                    request.getFileName());
            return ResponseEntity.ok(result);
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Update attachment failed: {}", e.getMessage(), e);
            throw new CustomException("UPDATE_FAILED", "Failed to update attachment. Please try again.");
        }
    }

    @PostMapping("/questions/list")
    public ResponseEntity<List<ExpertQuestionResponse>> getExpertQuestions(
            @Valid @RequestBody GetExpertQuestionsRequest request) {
        try{
            List<ExpertQuestionResponse> questions = expertService.getExpertQuestions(
                    request.getRequestInfo().getUserInfo().getUserDetails().getEmailId(),
                    String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid())
            );
            return ResponseEntity.ok(questions);
        }
        catch (CustomException e) {
            log.error("Error while fetching questions: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }

    }

    @PostMapping("/contests/details")
    public ResponseEntity<ContestDetailResponse> getContestDetails(
            @Valid @RequestBody GetContestDetailsRequest request) throws AccessDeniedException {
        try {
            log.info("reached controller getContestDetails no error yet ");
            ContestDetailResponse details = expertService.getContestDetails(String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()), request.getMasterQnCode(), request);
            return ResponseEntity.ok(details);
        }
        catch (CustomException e) {
            log.error("Error while fetching contests details: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/get-review-pending")
    public ResponseEntity<List<ExpertQuestionResponse>> getReviewPendingQuestions(
            @Valid @RequestBody GetExpertQuestionsRequest request) {
        try {
            List<ExpertQuestionResponse> questions = expertService.getReviewPendingQuestions(
                    request.getRequestInfo().getUserInfo().getUserDetails().getEmailId(),
                    String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid())
            );
            return ResponseEntity.ok(questions);
        }
        catch (CustomException e) {
            log.error("Error while fetching pending review: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/get-review-submitted")
    public ResponseEntity<List<ExpertQuestionResponse>> getReviewSubmittedQuestions(
            @Valid @RequestBody GetExpertQuestionsRequest request) {
        try{
            List<ExpertQuestionResponse> questions = expertService.getReviewSubmittedQuestions(
                    request.getRequestInfo().getUserInfo().getUserDetails().getEmailId(),
                    String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid())
            );
            return ResponseEntity.ok(questions);
        }
        catch (CustomException e) {
            log.error("Error while fetching saved review: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/review/submit")
    public ResponseEntity<String> submitReview(@Valid @RequestBody ExpertReviewRequest request) {
        try {
            String result = expertService.submitReview(request);
            return ResponseEntity.ok(result);
        }
        catch (CustomException e) {
            log.error("Error while saving review: {}", e.getMessage());
            throw e;
        }catch (Throwable e) {
            throw e;
        }
    }

    //grouped by all three sources
    @PostMapping("/contests/grouped-by-all-sources")
    public ResponseEntity<SimpleGroupedResponse> getGroupedContests(
            @Valid @RequestBody GroupedContestsRequest req) throws AccessDeniedException {
        try {
            return ResponseEntity.ok(
                    expertService.getSimpleGroupedContests(String.valueOf(req.getRequestInfo().getUserInfo().getUserDetails().getUuid()),
                            req.getMasterQnCode(),
                            req.getOption().toUpperCase()
                    )
            );
        }
        catch (CustomException e) {
            log.error("Error while fetching grouped by all sources: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }



    @PostMapping("/contests/grouped-by-first-source")
    public ResponseEntity<SimpleGroupedResponse> getGroupedContestsByFirstSource(
            @Valid @RequestBody GroupedContestsRequest req) throws AccessDeniedException {
        try {
            return ResponseEntity.ok(
                    expertService.getSimpleGroupedContestsByFirstSource(String.valueOf(req.getRequestInfo().getUserInfo().getUserDetails().getUuid()),
                            req.getMasterQnCode(),
                            req.getOption().toUpperCase()
                    )
            );
        }
        catch (CustomException e) {
            log.error("Error while fetching grouped by first source: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/contests/group/details-by-all-source")
    public ResponseEntity<List<ContestResponse>> getGroupContestsByAllSources(
            @Valid @RequestBody GroupContestsRequest request) throws AccessDeniedException {
        try {
            if (request.getMasterQnCode() == null || request.getMasterQnCode().isBlank()) {
                throw new IllegalArgumentException("masterQnCode is required");
            }

            // Special case: Ungrouped group
            if ("_ungrouped_".equals(request.getGroupId())) {
                return ResponseEntity.ok(
                        expertService.getUngroupedContestsByAllSources(String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()), request.getMasterQnCode())
                );
            }

            // Normal group → match using all files (multi-file aware)
            if (request.getGroupId() != null && !request.getGroupId().isBlank()) {
                return ResponseEntity.ok(
                        expertService.getContestsForGroupByAllSources(
                                String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()),
                                request.getGroupId(),
                                request.getMasterQnCode()
                        )
                );
            }

            // Fallback: if no groupId → return contests by option (same behavior as the first-source version)
            if (request.getOption() != null && !request.getOption().isBlank()) {
                return ResponseEntity.ok(
                        expertService.getContestsByOption(
                                String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()),
                                request.getOption(),
                                request.getMasterQnCode()
                        )
                );
            }

            throw new IllegalArgumentException("Either groupId or option must be provided");
        }
        catch (CustomException e) {
            log.error("Error while fetching details by all source: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }




    @PostMapping("/contests/group/details-by-first-source")
    public ResponseEntity<List<ContestResponse>> getGroupContests(
            @Valid @RequestBody GroupContestsRequest request) throws AccessDeniedException {
        try {
            if (request.getOption() != null && request.getGroupId() == null) {
                return ResponseEntity.ok(
                        expertService.getContestsByOption(
                                String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()),
                                request.getOption(),
                                request.getMasterQnCode()
                        )
                );
            }
            if (request.getGroupId() != null) {
                return ResponseEntity.ok(
                        expertService.getContestsForGroup(
                                request.getGroupId(),
                                request.getMasterQnCode()
                        )
                );
            }
            throw new IllegalArgumentException(
                    "Either groupId or option must be provided"
            );
        }
        catch (CustomException e) {
            log.error("Error while fetching details by first source: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }


    @PostMapping("/contests/grouped-by-reason")
    public ResponseEntity<SimpleGroupedResponse> getGroupedContestsByReason(
            @Valid @RequestBody GroupedContestsRequest req) throws AccessDeniedException {
        try {
            return ResponseEntity.ok(
                    expertService.getSimpleGroupedContestsByReason(
                            String.valueOf(req.getRequestInfo().getUserInfo().getUserDetails().getUuid()),
                            req.getMasterQnCode(),
                            req.getOption().toUpperCase()
                    )
            );
        }
        catch (CustomException e) {
            log.error("Error while fetching grouped by reason: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/contests/reason-group/details")
    public ResponseEntity<List<ContestResponse>> getReasonGroupContests(
            @Valid @RequestBody ReasonGroupContestsRequest request) throws AccessDeniedException {
        try {
            return ResponseEntity.ok(
                    expertService.getContestsForReasonGroup(
                            String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()),
                            request.getGroupId(),
                            request.getMasterQnCode(),
                            request.getOption().toUpperCase()
                    )
            );
        }
        catch (CustomException e) {
            log.error("Error while fetching contests reason group details: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/contests/grouped-by-all-sources-no-dup")
    public ResponseEntity<SimpleGroupedResponse> getGroupedContestsAllSourcesNoDup(
            @Valid @RequestBody GroupedContestsRequest req) throws AccessDeniedException {
        try {
            return ResponseEntity.ok(
                    expertService.getSimpleGroupedContestsAllSourcesNoDup(
                            String.valueOf(req.getRequestInfo().getUserInfo().getUserDetails().getUuid()),
                            req.getMasterQnCode(),
                            req.getOption().toUpperCase()
                    )
            );
        }
        catch (CustomException e) {
            log.error("Error while fetching grouped by all sources no dup: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/contests/group/details-by-all-sources-no-dup")
    public ResponseEntity<List<ContestResponse>> getGroupDetailsAllSourcesNoDup(
            @Valid @RequestBody GroupContestsRequest request) throws AccessDeniedException {
        try {
            if (request.getMasterQnCode() == null || request.getMasterQnCode().isBlank()) {
                throw new IllegalArgumentException("masterQnCode is required");
            }

            String groupId = request.getGroupId();
            String masterQnCode = request.getMasterQnCode();

            if ("_ungrouped_".equals(groupId)) {
                return ResponseEntity.ok(
                        expertService.getUngroupedContestsAllSourcesNoDup(String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()), masterQnCode, request.getOption())
                );
            }

            if (groupId != null && !groupId.isBlank()) {
                return ResponseEntity.ok(
                        expertService.getContestsForGroupAllSourcesNoDup(String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()), groupId, masterQnCode, request.getOption())
                );
            }

            if (request.getOption() != null && !request.getOption().isBlank()) {
                return ResponseEntity.ok(
                        expertService.getContestsByOption(String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()), request.getOption(), masterQnCode)
                );
            }

            throw new IllegalArgumentException("Either groupId or option must be provided");
        }
        catch (CustomException e) {
            log.error("Error while fetching details by all sources no dup: {}", e.getMessage());
            throw e;
        }
        catch (Throwable e) {
            throw e;
        }
//        } catch (Exception e) {
//            log.error("Unexpected error while fetching details by all sources no dupe: {}", e.getMessage(), e);
//            throw new CustomException("SERVER_ERROR", "Something went wrong while fetching details by all sources no dup.");
//        }
    }

}