package com.examcontest.qpc.controller;

import com.examcontest.qpc.dto.gatewayDto.*;
import com.examcontest.qpc.dto.request.*;
import com.examcontest.qpc.dto.response.*;
import com.examcontest.qpc.entity.ExamData;
import com.examcontest.qpc.exception.CustomException;
import com.examcontest.qpc.exception.ValidationNumberOfExperts;
import com.examcontest.qpc.repository.ExamDataRepository;
import com.examcontest.qpc.repository.MasterQuestionRepository;
import com.examcontest.qpc.service.AdminService;
import com.examcontest.qpc.service.ExamExportService;
import com.examcontest.qpc.service.ExamImportService;
import com.examcontest.qpc.service.AuthClientService;
import com.examcontest.qpc.service.SuperAdminService;
import com.examcontest.qpc.utils.ExcelValidation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import jakarta.persistence.EntityNotFoundException;
import java.nio.file.AccessDeniedException;
import java.util.*;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class AdminController {

    @Value("${pf.userservice.host}")
    private String userServiceHost;
    @Value("${pf.userservice.ctx}")
    private String userServiceCtx;
    @Value("${pf.userservice.search}")
    private String userSearch;
    @Value("${pf.filestore.host}")
    private String filestoreHost;
    @Value("${pf.filestore.ctx}")
    private String filestoreCtx;

    @Value("${max.file.count}")
    private int maxFileCount;

    @Autowired
    private ExamDataRepository examDataRepository;

    @Autowired
    private com.examcontest.qpc.repository.AdminToSubjectRepository adminToSubjectRepository;

    private static final long MAX_IMAGE_SIZE = 1_048_576L;
    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png");
    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of(
            "sh", "exe", "bat", "cmd", "ps1", "js", "php", "py", "rb", "pl", "vbs", "jar", "class", "msi");

    private final SuperAdminService service;
    private final AdminService adminService;
    private final AuthClientService authClientService;
    private final MasterQuestionRepository  masterQuestionRepository;

    @PostMapping(value = "/uploadImage", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FilestoreResponse> uploadImage(
            @RequestPart("file") MultipartFile file,
            @RequestPart("masterQnCode") String masterQnCode,
            @RequestPart("fileCount") String fileCount,
            HttpServletRequest httpRequest) {
        validateImageFile(file);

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
        } catch (HttpClientErrorException e1) {
            // extract message from downstream service error response
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode errorBody = mapper.readTree(e1.getResponseBodyAsString());
                String code    = errorBody.path("code").asText("INVALID_INPUT");
                String message = errorBody.path("message").asText("File upload failed.");
                throw new CustomException(code, message);
            } catch (CustomException ce) {
                throw ce;
            } catch (Exception parseEx) {
                throw new CustomException("INVALID_INPUT", e1.getResponseBodyAsString());
            }

        } catch (Exception e) {
            log.error("File upload failed: {}", e.getMessage(), e);
            throw new CustomException("UPLOAD_FAILED", "File upload failed. Please try again.");
        }
    }

    @PostMapping(value = "/deleteFile")
    public ResponseEntity<Void> deleteFile(
            @RequestBody DownloadRequestDto request,
            HttpServletRequest httpRequest) {

        String token = httpRequest.getHeader(HttpHeaders.AUTHORIZATION);
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        AuthResponseDto authResponseDto = authClientService.validateToken(token);
        if(authResponseDto == null){
            throw new CustomException("INVALID_INPUT", "Invalid or Expired token.");
        }

        if(request.getMasterQnCode() == null){
            throw new CustomException("INVALID_INPUT", "Question code is required.");
        }
        if(request.getFileStoreId() == null || request.getFileStoreId().isBlank()){
            throw new CustomException("INVALID_INPUT", "File store ID is required.");
        }
        boolean exist = masterQuestionRepository.existsByMasterQnCode(request.getMasterQnCode());
        if (!exist) {
            throw new CustomException("INVALID_INPUT", "Question does not exist.");
        }

        try {
            String uuid = authResponseDto.getUserDetails().getUuid().toString();
            String requestBody = String.format("""
                {
                    "requestInfo": {
                        "authToken": "%s",
                        "userInfo": {
                            "userDetails": {
                                "uuid": "%s"
                            }
                        }
                    },
                    "fileStoreId": "%s"
                }
                """, token, uuid, request.getFileStoreId());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set(HttpHeaders.AUTHORIZATION, token);

            String url = filestoreHost + filestoreCtx + "filestore/_delete";

            RestTemplate restTemplate = new RestTemplate();
            restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    new HttpEntity<>(requestBody, headers),
                    Void.class
            );

            return ResponseEntity.ok().build();

        } catch (CustomException e) {
            throw e;
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            String responseBody = e.getResponseBodyAsString();
            log.error("Filestore delete error [{}]: {}", e.getStatusCode(), responseBody);

            // Handle filestore NPE when file doesn't exist
            if (responseBody != null && responseBody.contains("is null")) {
                throw new CustomException("FILE_NOT_FOUND",
                        "File not found in filestore. It may have already been deleted.");
            }
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode errorBody = mapper.readTree(responseBody);
                String code    = errorBody.path("code").asText("DELETE_FAILED");
                String message = errorBody.path("message").asText("File delete failed.");
                throw new CustomException(code, message);
            } catch (CustomException ce) {
                throw ce;
            } catch (Exception parseEx) {
                throw new CustomException("DELETE_FAILED", "File delete failed. Please try again.");
            }
        } catch (Exception e) {
            log.error("File delete failed: {}", e.getMessage(), e);
            throw new CustomException("DELETE_FAILED", "File delete failed. Please try again.");
        }
    }

    private void validateImageFile(MultipartFile file) {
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
        if (!ALLOWED_IMAGE_EXTENSIONS.contains(extension)) {
            throw new CustomException("INVALID_FILE_TYPE",
                    "Invalid file type. Only image files are allowed: jpg, jpeg, png.");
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
                "jpg", Set.of("image/jpeg", "image/jpg"),
                "jpeg", Set.of("image/jpeg", "image/jpg"),
                "png", Set.of("image/png")
        );
        Set<String> expectedMimes = allowedMimeTypes.get(extension);
        if (expectedMimes != null && (contentType == null || !expectedMimes.contains(contentType.toLowerCase()))) {
            throw new CustomException("INVALID_CONTENT_TYPE",
                    "Content-Type '" + contentType + "' does not match the file extension '." + extension + "'.");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new CustomException("FILE_TOO_LARGE", "File size exceeds the 1MB limit.");
        }
    }

    






    @PostMapping("/key-answers/upload")
    public ResponseEntity<String> uploadKeyAnswers(@Valid @RequestBody KeyAnswerUploadRequest request) throws AccessDeniedException {
        try {
            String result = adminService.uploadKeyAnswers(String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()), request);
            return ResponseEntity.ok(result);
        }
        catch (CustomException e) {
            log.error("Error while uploading question - answers: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/excel/keyAnswer")
    public ResponseEntity<String> uploadKeyAnswersSimple(
            @Valid @RequestBody SimpleKeyAnswerUploadRequest request) throws AccessDeniedException {
        try {
            String result = adminService.uploadKeyAnswersSimple(
                    request.getExamIdentifier(),
                    request.getSubjectCode(),
                    request.getKeyAnswers(),
                    String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid())
            );
            return ResponseEntity.ok(result);
        }catch (CustomException e) {
            log.error("Error while uploading Answers from excel: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/excel/setMapping")
    public ResponseEntity<String> uploadSetMapping(
            @Valid @RequestBody SetMappingUploadRequest request) throws AccessDeniedException {
        try {
            String result = adminService.uploadSetMapping(
                    request.getExamIdentifier(),
                    request.getSubjectCode(),
                    request.getMappings(),
                    String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()));
            return ResponseEntity.ok(result);
        }catch (CustomException e) {
            log.error("Error while set mapping: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }

    }



    @PostMapping("/questions/upload")
    public ResponseEntity<String> uploadQuestions(@Valid @RequestBody QuestionUploadRequest request) throws AccessDeniedException {
        try{
            String result = adminService.uploadQuestions(String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()),request);
            return ResponseEntity.ok(result);
        }catch (CustomException e) {
            log.error("Error while uploading questions: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/questions/list")
    public ResponseEntity<List<MasterQuestionDetailResponse>> getAllQuestions(
            @RequestBody @Valid QuestionListRequest request) throws AccessDeniedException {
        try{
            boolean isAssigned = adminToSubjectRepository.existsByAdminUuidAndExamIdentifierAndSubjectName(
                    String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()),
                    request.getExamIdentifier(),
                    request.getSubject());
            if(!isAssigned){
                throw new CustomException("INVALID_INPUT","You are unauthorized to access this exam and subject data.");
            }
            List<MasterQuestionDetailResponse> questions = adminService.getAllQuestions(String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()),
                    request.getExamIdentifier(),
                    request.getSubject()
                    // can be null
            );

            return ResponseEntity.ok(questions);
            }
        catch (CustomException e) {
            log.error("Error while fetching all questions: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }



    @PostMapping("/getAllExams")
    public ResponseEntity<ApiResponse<List<ExamData>>> getAllExams(@Valid @RequestBody RequestInfo requestInfo) throws AccessDeniedException {
        try {
            List<ExamData> exams = service.getAllExams();
            ApiResponse<List<ExamData>> response = ApiResponse.success("Exams fetched successfully", exams);
            return ResponseEntity.ok(response);

        } catch (CustomException e) {
            log.error("Error while fetching all exams: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/getAdminExams")
    public ResponseEntity<ApiResponse<List<ExamDataResponse>>> getAdminExams(
            @RequestBody @Valid GetAdminExams request){
        try {
            List<ExamDataResponse> exams = service.getAdminExams(
                    String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()));
            return ResponseEntity.ok(ApiResponse.success("Exams fetched successfully", exams));
        }catch (CustomException e) {
            log.error("Error in fetching Admin's exam: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }


    }


//    @GetMapping("/getAllexams")
//    public ResponseEntity<ApiResponse<List<ExamData>>> getAllExams() {
//        return ResponseEntity.ok(
//                ApiResponse.success("Exams fetched successfully", SuperAdminService.getAllExams()));
//    }

    @PostMapping("/getUserByRole")
    public ResponseEntity<List<UserDetails>> getByRole(
            @Valid @RequestBody GetUsersByRoleRequest request) {
        try {
            String roleName = request.getRole();
            List<String> callerRoles = request.getRequestInfo() != null
                    && request.getRequestInfo().getUserInfo() != null
                    && request.getRequestInfo().getUserInfo().getSelectedRoleIds() != null
                    ? request.getRequestInfo().getUserInfo().getSelectedRoleIds()
                    : List.of();

            if ("BOARD.ADMIN".equals(roleName)) {
                if (!callerRoles.contains("BOARD.SUPER_ADMIN")) {
                    throw new CustomException("ACCESS_DENIED",
                            "Only users with role BOARD.SUPER_ADMIN can retrieve users of role BOARD.ADMIN");
                }
            } else if ("BOARD.EXPERT".equals(roleName) || "BOARD.APPROVER".equals(roleName)) {
                if (!callerRoles.contains("BOARD.ADMIN")) {
                    throw new CustomException("ACCESS_DENIED",
                            "Only users with role BOARD.ADMIN can retrieve users of role " + roleName);
                }
            } else {
                throw new CustomException("INVALID_ROLE",
                        "Invalid role '" + roleName + "'. Allowed values are: BOARD.ADMIN, BOARD.EXPERT, BOARD.APPROVER");
            }

            List<UserDetails> userDetails = adminService.getUsersByRole(roleName);
            return ResponseEntity.ok(userDetails);
        } catch (CustomException e) {
            log.error("Error while searching user by role: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }


    
    @PostMapping("/assignExpert")
    public ResponseEntity<AssignmentResponseDto> assignExpertApprover(
            @Valid @RequestBody AssignmentDto assignmentDto) throws Exception {

        try {
            log.info("Received assignment request for masterQnCode: {}", assignmentDto.getMasterQnCode());

            AssignmentResponseDto response = adminService.assignExpertsToQuestion(String.valueOf(assignmentDto.getRequestInfo().getUserInfo().getUserDetails().getUuid()),assignmentDto);

            return ResponseEntity.ok(response);

        }catch (ValidationNumberOfExperts e) {
            log.warn("Validation failed: {}", e.getMessage());
            throw e;
        } catch (IllegalArgumentException e) {
            log.warn("Invalid request: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error assigning experts to question", e);
            throw e;
        }
    }

    /**
     * Bulk-assign the same set of experts to multiple master questions.
     * Reuses the per-question assign flow internally; per-question failures
     * are reported in the response without aborting the rest.
     */
    @PostMapping("/assignExpertsBulk")
    public ResponseEntity<BulkAssignmentResponseDto> assignExpertsBulk(
            @Valid @RequestBody BulkAssignmentDto bulkDto) {
        log.info("Received bulk expert-assignment request for {} master question(s)",
                bulkDto.getMasterQnCodes() != null ? bulkDto.getMasterQnCodes().size() : 0);

        String adminUuid = String.valueOf(
                bulkDto.getRequestInfo().getUserInfo().getUserDetails().getUuid());
        BulkAssignmentResponseDto response = adminService.assignExpertsToQuestionsBulk(adminUuid, bulkDto);
        if (response.getSuccessCount() == 0) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    /**
     * Bulk-assign the same approver(s) to multiple master questions.
     */
    @PostMapping("/assignApproverBulk")
    public ResponseEntity<BulkAssignmentResponseDto> assignApproverBulk(
            @Valid @RequestBody BulkApproverRequestDto bulkDto) {
        log.info("Received bulk approver-assignment request for {} master question(s)",
                bulkDto.getMasterQnCodes() != null ? bulkDto.getMasterQnCodes().size() : 0);

        String adminUuid = String.valueOf(
                bulkDto.getRequestInfo().getUserInfo().getUserDetails().getUuid());
        BulkAssignmentResponseDto response = adminService.assignApproverToQuestionsBulk(adminUuid, bulkDto);
        if (response.getSuccessCount() == 0) {
            return ResponseEntity.badRequest().body(response);
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/assignApprover")
    public  ResponseEntity<ApproverResponseDto> assignApprover(@Valid @RequestBody ApproverRequestDto approverRequestDto) throws  Exception {
        try {
            log.info("Received assignment request for masterQnCode for Approver : {}", approverRequestDto.getMasterQnCode());

            String adminUuid = String.valueOf(approverRequestDto.getRequestInfo().getUserInfo().getUserDetails().getUuid());
            ApproverResponseDto response = adminService.assignApproverToQuestion(adminUuid, approverRequestDto);

            return ResponseEntity.ok(response);

        } catch (AccessDeniedException e) {
            log.warn("Access denied for assignment of Approver: {}", e.getMessage());
            throw new CustomException("ACCESS_DENIED", e.getMessage());
        } catch (EntityNotFoundException e) {
            log.warn("Entity not found for assignment of Approver: {}", e.getMessage());
            throw new CustomException("NOT_FOUND", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid request for assignment of Approver: {}", e.getMessage());
            throw new CustomException("INVALID_INPUT", e.getMessage());
        } catch (Exception e) {
            log.error("Error assigning Approver to question", e);
            throw new CustomException("SERVER_ERROR", "Error assigning approver. Please try again.");
        }
    }


    @PostMapping("/userSearch")
    public ResponseEntity<List<User>> getUserSearch(@Valid @RequestBody UserSearchDto userSearchDto) {

        try{
            log.info("searching for {}", userSearchDto);
            List<User> users = adminService.searchUsers(userSearchDto);

            return ResponseEntity.ok(users);
        }catch (CustomException e) {
            log.error("Error while searching User: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }

    }

    @PostMapping("/updateUserRole")
    public ResponseEntity<User> updateUserRole(@Valid @RequestBody UpdateRoleRequestDto updateRoleRequestDto){
        try {
            User user = adminService.updateUserRole(updateRoleRequestDto);
            return ResponseEntity.ok(user);
        }catch (CustomException e) {
            log.error("Error while updating user role: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/getUserRoles")
    public ResponseEntity<List<RoleResponseDto>> getUserRoles(@Valid @RequestBody RequestInfo requestInfo){
        try {
            List<RoleResponseDto> roleResponseDtos = adminService.getUserRoles();
            return ResponseEntity.ok(roleResponseDtos);
        }catch (CustomException e) {
            log.error("Error occurred in Roles: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping(value = "/bulkCreateExpert", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> adminBulkCreateExpert(
            @RequestHeader(name = "Authorization") String token,
            @RequestPart("file") MultipartFile file,
            @RequestParam("actionType") String actionType,
            @RequestParam("delete_test_users") String deleteTestUsers
    ) {
        try {
            AuthResponseDto authResponse = authClientService.validateToken(token);

            if (authResponse == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Invalid or Expired Token.");
            }
            ExcelValidation.validateExcelFile(file,List.of());
            return adminService.bulkCreateUsersByRole(file, actionType, deleteTestUsers, "EXPERT");
        }catch (CustomException e) {
            log.error("Error while creating Expert: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping(value = "/bulkCreateApprover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> adminBulkCreateApprovers(
            @RequestHeader(name = "Authorization") String token,
            @RequestPart("file") MultipartFile file,
            @RequestParam("actionType") String actionType,
            @RequestParam("delete_test_users") String deleteTestUsers
    ) {
        try {
            AuthResponseDto authResponse = authClientService.validateToken(token);

            if (authResponse == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Invalid or Expired Token.");
            }
            ExcelValidation.validateExcelFile(file,List.of());
            return adminService.bulkCreateUsersByRole(file, actionType, deleteTestUsers, "APPROVER");
        }catch (CustomException e) {
            log.error("Error while creating Approver: {}", e.getMessage());
            throw e;
        }catch (Throwable e) {
            throw e;
        }
    }


    @PostMapping("/questions/file-upload")
    public ResponseEntity<String> uploadQuestionFiles(@Valid @RequestBody QuestionFileUploadRequest request)
            throws AccessDeniedException {

        try {
            String adminUuid = String.valueOf(request.getRequestInfo()
                    .getUserInfo()
                    .getUserDetails()
                    .getUuid());

            String result = adminService.updateQuestionFileStores(adminUuid, request);
            return ResponseEntity.ok(result);
        }catch (CustomException e) {
            log.error("Error occurred while file upload: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping(value = "/provisional-key/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> uploadProvisionalKey(
            @RequestHeader(name = "Authorization") String token,
            @RequestPart("data") ProvisionalKeyUploadRequest request,
            @RequestPart("file") MultipartFile file) throws Exception {
        try {
            AuthResponseDto authResponse = authClientService.validateToken(token);

            if (authResponse == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Invalid or Expired Token.");
            }
            //        System.out.println(authResponse.toString());
            ExcelValidation.validateExcelFile(file,List.of());
            String response = adminService.upload(request, file, authResponse.getUserDetails().getUuid());
            return ResponseEntity.ok(response);
        }catch (CustomException e) {
            log.error("Error in Provisional key Upload: {}", e.getMessage());
            throw e;
        }
        catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping(value = "/master-question/map", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> mapMasterQuestions(
            @RequestHeader(name = "Authorization") String token,
            @RequestPart("data") ProvisionalKeyUploadRequest request,
            @RequestPart("file") MultipartFile file) throws Exception {
        try {
            AuthResponseDto authResponse = authClientService.validateToken(token);

            if (authResponse == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Invalid or Expired Token.");
            }

            ExcelValidation.validateExcelFile(file,List.of("QUESTION_MAPPING"));
            String response = adminService.uploadSetMappingFromExcel(request.getExamCode(), request.getSubjectCode(), file, authResponse.getUserDetails().getUuid());
            return ResponseEntity.ok(response);

        } catch (CustomException e) {
            log.error("Error in Series mapping: {}", e.getMessage());
            throw e;
        }catch (Throwable e) {
            throw e;
        }
    }

}