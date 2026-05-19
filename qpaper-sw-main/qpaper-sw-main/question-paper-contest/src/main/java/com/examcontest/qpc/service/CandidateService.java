package com.examcontest.qpc.service;

import com.examcontest.qpc.NICIntegration.ExternalTokenValidator;
import com.examcontest.qpc.NICIntegration.NicAuthClient;
import com.examcontest.qpc.NICIntegration.NonceData;
import com.examcontest.qpc.dto.request.*;
import com.examcontest.qpc.dto.response.*;
import com.examcontest.qpc.dto.response.FilestoreResponse;
import com.examcontest.qpc.entity.*;
import com.examcontest.qpc.exception.*;
import com.examcontest.qpc.repository.*;
import com.examcontest.qpc.security.CandidateUserClaims;
import com.examcontest.qpc.security.JwtUtil;
import com.examcontest.qpc.security.UserClaims;
import com.examcontest.qpc.utils.AuditUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CandidateService {

    private static final String ALLOWED_TEXT_PATTERN = "^[a-zA-Z0-9\\u0900-\\u097F .,;:'\"()\\-_/?!\\n\\r]+$";
    private static final String SESSION_PREFIX = "contest_portal:session:";
    private static final String URN_PREFIX = "contest_portal:urn:";
    private static final int SESSION_TTL_MINUTES = 1440; // 24 hours (1 day)

    @Value("${nic.integration.canary.testing.enabled}")
    private Boolean nicIntegrationCanaryTestingEnabled;

    @Value("${pf.filestore.host}")
    private String filestoreHost;

    @Value("${pf.filestore.ctx}")
    private String filestoreCtx;

    @Value("${pf.filestore.url.delete}")
    private String filestoreDeletePath;

    @Value("${bel.client.id}")
    private String clientId;

    @Value("${bel.client.secret}")
    private String clientSecret;

    @Value("${nic.logout.url}")
    private String logoutUrl;

    @Autowired
    private RestTemplate restTemplate;

    private final MasterQuestionRepository masterQuestionRepository;
    private final ContestRepository contestRepository;
    private final ContestFileRepository contestFileRepository;
    private final FinalSubmissionRepository finalSubmissionRepository;
    private final SubjectRepository subjectRepository;  // NEW DEPENDENCY
    private final NicAuthClient nicAuthClient;
    private final ExamDataRepository examDataRepository;
    private final ExternalTokenValidator externalTokenValidator;
    private final JwtUtil jwtUtil;
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${bel.portal.frontend.url}")
    private String belPortalFrontendUrl;

    @Value("${app.testing.enabled:false}")
    private boolean testingEnabled;

    @Value("${app.testing.jwt-token:}")
    private String testingJwtToken;
    @Transactional(readOnly = true)
    public CandidateProfileResponse getCandidateProfile(CandidateUserClaims candidateClaims) {
        log.info("[PROFILE] Building profile for URN={}", candidateClaims.getUrn());

        // Get overall contest stats for this candidate across all exams
        List<Contest> allContests = contestRepository.findByCandidateUrn(candidateClaims.getUrn());
        log.info("[PROFILE] Total contests found for URN={}: {}", candidateClaims.getUrn(), allContests.size());

        long draftCount = allContests.stream().filter(c -> "DRAFT".equals(c.getStatus())).count();
        long submittedCount = allContests.stream().filter(c -> "SUBMITTED".equals(c.getStatus())).count();
        LocalDateTime lastSubmission = allContests.stream()
                .filter(c -> "SUBMITTED".equals(c.getStatus()))
                .map(Contest::getSubmittedAt)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        CandidateProfileResponse.CandidateStats stats = CandidateProfileResponse.CandidateStats.builder()
                .totalContestsSubmitted((int) submittedCount)
                .draftContests((int) draftCount)
                .lastSubmissionDate(lastSubmission)
                .build();

        CandidateProfileResponse.ContestStatus contestStatus = CandidateProfileResponse.ContestStatus.builder()
                .hasActiveDraft(draftCount > 0)
                .canSubmitMore(true)
                .remainingSubmissions(null)
                .contestDeadline(null)
                .build();

        // Build exam details — look up each exam in DB by examIdentifier, fetch all subjects
        List<CandidateProfileResponse.ExamDetail> examDetails = new java.util.ArrayList<>();
        if (candidateClaims.getExamDetails() != null) {
            for (CandidateUserClaims.ExamDetail examDetail : candidateClaims.getExamDetails()) {
                log.info("[PROFILE] Looking up exam in DB for examIdentifier={}", examDetail.getExamIdentifier());

                ExamData examData = examDataRepository
                        .findByExamIdentifier(examDetail.getExamIdentifier())
                        .orElse(null);

                List<String> subjectNames = new java.util.ArrayList<>();
                List<String> subjectCodes = new java.util.ArrayList<>();

                if (examData != null) {
                    List<Subject> subjects = subjectRepository
                            .findByExamData_ExamIdentifier(examDetail.getExamIdentifier());
                    subjectNames = subjects.stream().map(Subject::getName).toList();
                    subjectCodes = subjects.stream().map(Subject::getSubjectCode).toList();
                    log.info("[PROFILE] Found {} subjects for examIdentifier={}", subjects.size(), examDetail.getExamIdentifier());
                } else {
                    log.warn("[PROFILE] No exam found in DB for examIdentifier={}", examDetail.getExamIdentifier());
                }

                examDetails.add(CandidateProfileResponse.ExamDetail.builder()
                        .examCode(examDetail.getExamCode())
                        .examYear(examDetail.getExamYear())
                        .examIdentifier(examDetail.getExamIdentifier())
                        .examName(examData != null ? examData.getExamName() : null)
                        .subjects(subjectNames)
                        .subjectCodes(subjectCodes)
                        .build());
            }
        }

        CandidateProfileResponse profileResponse = CandidateProfileResponse.builder()
                .name(candidateClaims.getName())
                .urn(candidateClaims.getUrn())
                .email(candidateClaims.getEmail())
                .phoneNumber(candidateClaims.getPhoneNumber())
                .applicationNumber(candidateClaims.getApplicationNumber())
                .rollNumber(candidateClaims.getRollNumber())
                .examDetails(examDetails)
                .stats(stats)
                .contestStatus(contestStatus)
                .build();

        log.info("[PROFILE] Profile built successfully for URN={}", candidateClaims.getUrn());
        return profileResponse;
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

    public List<KeyAnswerResponse> getKeyAnswers(String set, String subjectName, String examIdentifier, String examYear, CandidateUserClaims candidateClaims) {
        log.info("[KEY-ANSWERS] URN={}, examIdentifier={}, examYear={}, subject={}, set={}", candidateClaims.getUrn(), examIdentifier, examYear, subjectName, set);

        Integer examYearInt = null;
        try { examYearInt = Integer.parseInt(examYear); } catch (Exception ignored) {}

        // Validate subject exists for this exam
        Subject subject = subjectRepository.findByExamData_ExamIdentifierAndName(
                examIdentifier, subjectName
        ).orElseThrow(() -> new InvalidContestStateException(
                "Subject '" + subjectName + "' not found for exam " + examIdentifier
        ));

        // Get questions for this exam, year, and subject
        List<MasterQuestion> questions = masterQuestionRepository
                .findByExamIdentifierAndExamYearAndSubject(examIdentifier, examYearInt, subject);
        log.info("[KEY-ANSWERS] {} questions fetched for examIdentifier={}", questions.size(), examIdentifier);

        // Get candidate's contests for this subject (draft + submitted)
        List<Contest> candidateContests = contestRepository
                .findByCandidateUrnAndSubject(candidateClaims.getUrn(), subjectName);

        Map<String, Contest> contestMap = candidateContests.stream()
                .collect(Collectors.toMap(
                        Contest::getMasterQnCode,
                        contest -> contest,
                        (existing, replacement) -> existing
                ));

        List<KeyAnswerResponse> responses = new ArrayList<>();

        for (MasterQuestion question : questions) {
            Integer setQnNo = getSetQuestionNumber(question, set);
            if (setQnNo != null) {
                KeyAnswerResponse response = new KeyAnswerResponse();
                response.setQnNo(setQnNo);
                response.setKeyAnswer(question.getKeyAnswer());
                response.setMasterQnCode(question.getMasterQnCode());

                Contest contest = contestMap.get(question.getMasterQnCode());
                if (contest != null) {
                    response.setHasContest(true);
                    response.setContestStatus(contest.getStatus());
                } else {
                    response.setHasContest(false);
                    response.setContestStatus(null);
                }

                responses.add(response);
            }
        }

        responses.sort(Comparator.comparing(KeyAnswerResponse::getQnNo));
        return responses;
    }

    @Transactional(readOnly = true)
    public MyFinalSubmissionResponse getMyFinalSubmission(CandidateUserClaims candidateClaims, String subject, String examIdentifier, String examYear) {
        if (examIdentifier == null || examIdentifier.isBlank()) {
            throw new CustomException("INVALID_INPUT", "examIdentifier is required");
        }
        if (examYear == null || examYear.isBlank()) {
            throw new CustomException("INVALID_INPUT", "examYear is required");
        }

        Integer examYearInt = null;
        try { examYearInt = Integer.parseInt(examYear); } catch (Exception ignored) {}

        log.info("[ACK-DETAILS] URN={}, examIdentifier={}, examYear={}, subject={}", candidateClaims.getUrn(), examIdentifier, examYearInt, subject);

        String examNameForLookup = examDataRepository.findByExamIdentifier(examIdentifier)
                .map(ExamData::getExamName)
                .filter(n -> n != null && !n.isBlank())
                .orElse(examIdentifier);

        Optional<FinalSubmission> submissionOpt = finalSubmissionRepository
                .findByCandidateUrnAndExamIdentifierAndExamYearAndSubject(
                        candidateClaims.getUrn(), examIdentifier, examYearInt, subject.trim());

        if (submissionOpt.isEmpty()) {
            return MyFinalSubmissionResponse.builder()
                    .hasSubmitted(false)
                    .candidateName(candidateClaims.getName())
                    .candidateEmail(candidateClaims.getEmail())
                    .candidateUrn(candidateClaims.getUrn())
                    .examName(examNameForLookup)
                    .subject(subject.trim())
                    .examYear(examYearInt)
                    .build();
        }

        FinalSubmission submission = submissionOpt.get();

        return MyFinalSubmissionResponse.builder()
                .hasSubmitted(true)
                .acknowledgementNo(submission.getAcknowledgementNo())
                .candidateName(submission.getCandidateName())
                .candidateEmail(submission.getCandidateEmail())
                .candidateUrn(submission.getCandidateUrn())
                .examName(submission.getExamName())
                .examYear(submission.getExamYear())
                .subject(submission.getSubject())
                .set(submission.getSet())
                .totalContestsSubmitted(submission.getTotalContestsSubmitted())
                .submittedAt(submission.getSubmittedAt())
                .build();
    }

//    @Transactional
//    public String createDraftContest(ContestRequest request, UserClaims userClaims) {
//        if (!Boolean.TRUE.equals(userClaims.getContestEligible())) {
//            throw new InvalidContestStateException("You are not eligible to submit contests");
//        }
//
//        // Validate subject exists
////        Subject subject = subjectRepository.findByName(request.getSubject())
////                .orElseThrow(() -> new RuntimeException("Subject not found: " + request.getSubject()));
//
//        // Check if final submission already exists for this subject
//        if (finalSubmissionRepository.existsByCandidateEmailAndExamNameAndExamYearAndSubject(
//                userClaims.getEmail(),
//                userClaims.getExam(),
//                userClaims.getExamYear(),
//                request.getSubject())) {
//            throw new InvalidContestStateException(
//                    "Final submission already completed for this subject. No more contests can be created.");
//        }
//
//        if (finalSubmissionRepository.existsByCandidateUrnAndExamNameAndExamYearAndSubject(
//                userClaims.getUrn(),
//                userClaims.getExam(),
//                userClaims.getExamYear(),
//                request.getSubject())) {
//            throw new InvalidContestStateException(
//                    "Final submission already completed for this subject. No more contests can be created.");
//        }
//
//
//
//        MasterQuestion question = masterQuestionRepository.findByMasterQnCode(request.getMasterQnCode())
//                .orElseThrow(() -> new ResourceNotFoundException(
//                        "Question not found with code: " + request.getMasterQnCode()
//                ));
//
//        // Verify question belongs to the specified subject
////        if (question.getSubject() == null || !question.getSubject().getName().equals(request.getSubject())) {
////            throw new InvalidContestStateException(
////                    "Question does not belong to the specified subject");
////        }
//
//        Integer qnNum = getQuestionNumberForSet(request.getMasterQnCode(), request.getSet());
//
//        Contest contest = new Contest();
//
//        String reason = request.getReason();
//
//        if (reason == null || reason.trim().isEmpty()) {
//            throw new InvalidContestStateException("Reason cannot be empty");
//        }
//
//        reason = reason.trim();
//
//        if (reason.length() < 10) {
//            throw new InvalidContestStateException("Reason must be at least 10 characters long");
//        }
//
//        if (reason.length() > 2000) {
//            throw new InvalidContestStateException("Reason cannot exceed 2000 characters");
//        }
//
//        /* Character safety check */
//        if (!reason.matches("^[a-zA-Z0-9 .,;:'\"()\\-_/?!\\n\\r]+$")) {
//            throw new InvalidContestStateException(
//                    "Reason contains invalid or unsafe characters");
//        }
//
//        /* Basic SQL / script injection patterns */
//        String lowerReason = reason.toLowerCase();
//        if (lowerReason.contains("--")
//                || lowerReason.contains("/*")
//                || lowerReason.contains("*/")
//                || lowerReason.contains("<script")
//                || lowerReason.contains("</script")) {
//            throw new InvalidContestStateException(
//                    "Reason contains unsafe patterns");
//        }
//
//        contest.setReason(reason);
//
//        contest.setMasterQnCode(question.getMasterQnCode());
//        contest.setCandidateName(userClaims.getName());
//        contest.setCandidateEmail(userClaims.getEmail());
//        contest.setExamName(userClaims.getExam());
//        contest.setExamYear(userClaims.getExamYear());
//        contest.setSubject(request.getSubject());  // NEW FIELD
//        contest.setCandidateOption(request.getCandidateOption());
//        contest.setSet(request.getSet());
//        contest.setKeyAnswer(request.getKeyAnswer());
//        contest.setQnNum(qnNum);
//        contest.setCandidatePhNum(userClaims.getPhNum());
//        contest.setCandidateUrn(userClaims.getUrn());
//        contest.setCandidateApplnNum(userClaims.getApplnNum());
//        contest.setCandidateRollNum(userClaims.getRollNum());
//        contest.setExamIdentifier(userClaims.getExamIdentifier());
//        //contest.setReason(request.getReason());
//        //contest.setSource(request.getSource());
//        //contest.setAuthor(request.getAuthor());
//        //contest.setPageNum(request.getPageNum());
//        contest.setIsDraft(true);
//        contest.setStatus("DRAFT");
//
//        Contest savedContest = contestRepository.save(contest);
//
//        if (request.getFiles() != null && !request.getFiles().isEmpty()) {
//            for (ContestRequest.FileInfo fileInfo : request.getFiles()) {
//                ContestFile file = new ContestFile();
//                file.setContestId(savedContest.getId());
//                file.setFileName(fileInfo.getFileName());
//                file.setFileStoreId(fileInfo.getFileStoreId());
//                file.setFileSize(fileInfo.getFileSize());
//                file.setFileType(fileInfo.getFileType());
//                file.setAuthor(fileInfo.getAuthor());
//                file.setSource(fileInfo.getSource());
//                file.setPageNum(fileInfo.getPageNum());
//                contestFileRepository.save(file);
//            }
//        }
//
//        return "Contest draft created successfully";
//    }


    @Transactional
    public String createDraftContest(ContestRequest request, CandidateUserClaims candidateClaims) {
        String examIdentifier = request.getExamIdentifier();
        Integer examYearInt = null;
        try { examYearInt = Integer.parseInt(request.getExamYear()); } catch (Exception ignored) {}

        log.info("[DRAFT] URN={}, examIdentifier={}, examYear={}, subject={}", candidateClaims.getUrn(), examIdentifier, examYearInt, request.getSubject());

        // Block if FINAL already exists (URN-based check)
        if (finalSubmissionRepository.existsByCandidateUrnAndExamIdentifierAndExamYearAndSubject(
                candidateClaims.getUrn(), examIdentifier, examYearInt, request.getSubject())) {
            throw new InvalidContestStateException(
                    "Final submission already completed for this subject. No more contests can be created.");
        }

    //    MasterQuestion question = masterQuestionRepository.findByMasterQnCode(request.getMasterQnCode())
    //            .orElseThrow(() -> new ResourceNotFoundException(
    //                    "Question not found with code: " + request.getMasterQnCode()));

        Integer qnNum = request.getQnNum();
        log.info("[DRAFT] Creating/updating draft for question={}", request.getQnNum());

        // Look up exam name from DB
        String examName = examDataRepository.findByExamIdentifier(examIdentifier)
                .map(ExamData::getExamName)
                .orElse(examIdentifier);

        // ─── Find existing draft ───────────────────────────────────────
        Contest contest;
        if (request.getMasterQnCode() != null && !request.getMasterQnCode().trim().isEmpty()) {
            contest = contestRepository.findByCandidateUrnAndMasterQnCodeAndIsDraftTrue(
                    candidateClaims.getUrn(), request.getMasterQnCode()
            ).orElse(new Contest());
        } else {
            contest = contestRepository.findDraftByCandidateUrnAndExamIdentifierAndSetAndSubjectAndQnNum(
                    candidateClaims.getUrn(), examIdentifier, request.getSet(), request.getSubject(), qnNum
            ).orElse(new Contest());
        }

        boolean isNew = contest.getId() == null;

        // ─── Always overwrite changeable fields ────────────────────────
        contest.setReason(request.getReason().trim());
        contest.setMasterQnCode(request.getMasterQnCode());
        contest.setCandidateName(candidateClaims.getName());
        contest.setCandidateEmail(candidateClaims.getEmail());
        contest.setExamName(examName);
        contest.setExamYear(examYearInt);
        contest.setSubject(request.getSubject());
        contest.setCandidateOption(request.getCandidateOption());
        contest.setSet(request.getSet());
        contest.setKeyAnswer(request.getKeyAnswer());
        contest.setQnNum(qnNum);
        contest.setCandidatePhNum(candidateClaims.getPhoneNumber());
        contest.setCandidateUrn(candidateClaims.getUrn());
        contest.setCandidateApplnNum(candidateClaims.getApplicationNumber());
        contest.setCandidateRollNum(candidateClaims.getRollNumber());
        contest.setExamIdentifier(examIdentifier);
        contest.setIsDraft(true);
        contest.setStatus("DRAFT");

        // Optional: update timestamp if you want "last modified" feel
        // contest.setUpdatedAt(LocalDateTime.now());  // if you have this field

        // ─── Reason validation (moved after loading so we don't waste time on invalid input) ───
        String reason = contest.getReason();  // already trimmed above

        if (reason.isEmpty()) {
            throw new InvalidContestStateException("Reason cannot be empty");
        }
        if (reason.length() < 10) {
            throw new InvalidContestStateException("Reason must be at least 10 characters long");
        }
        if (reason.length() > 2000) {
            throw new InvalidContestStateException("Reason cannot exceed 2000 characters");
        }
        // Allow English letters/digits, spaces, punctuation, and Hindi (Devanagari) characters
        if (!reason.matches(ALLOWED_TEXT_PATTERN)) {
            throw new InvalidContestStateException("Reason contains invalid or unsafe characters");
        }
        String lower = reason.toLowerCase();
        if (lower.contains("--") || lower.contains("/*") || lower.contains("*/") ||
                lower.contains("<script") || lower.contains("</script")) {
            throw new InvalidContestStateException("Reason contains unsafe patterns");
        }

        // ─── Save contest first ────────────────────────────────────────
        contest.setAuditDetails(AuditUtil.apply(contest.getAuditDetails(), candidateClaims.getUrn()));
        Contest savedContest = contestRepository.save(contest);

        // ─── Files: replace completely (simplest & most common pattern) ───
        if (!isNew) {
            contestFileRepository.deleteByContestId(savedContest.getId());
        }

        if (request.getFiles() != null && !request.getFiles().isEmpty()) {
            for (ContestRequest.FileInfo fileInfo : request.getFiles()) {
                String source = fileInfo.getSource() != null ? fileInfo.getSource().trim() : "";
                String author = fileInfo.getAuthor() != null ? fileInfo.getAuthor().trim() : "";

                if (!source.isEmpty() && !source.matches(ALLOWED_TEXT_PATTERN)) {
                    throw new InvalidContestStateException("Book name contains invalid or unsafe characters");
                }
                if (!author.isEmpty() && !author.matches(ALLOWED_TEXT_PATTERN)) {
                    throw new InvalidContestStateException("Author name contains invalid or unsafe characters");
                }

                ContestFile file = new ContestFile();
                file.setContestId(savedContest.getId());
                file.setFileName(fileInfo.getFileName());
                file.setFileStoreId(fileInfo.getFileStoreId());
                file.setFileSize(fileInfo.getFileSize());
                file.setFileType(fileInfo.getFileType());
                file.setAuthor(author);
                file.setSource(source);
                file.setPageNum(fileInfo.getPageNum());
                file.setAuditDetails(AuditUtil.apply(file.getAuditDetails(), candidateClaims.getUrn()));
                contestFileRepository.save(file);
            }
        }

        return isNew
                ? "Contest draft created successfully"
                : "Contest draft updated successfully";
    }

    @Transactional
    public void deleteDraftContest(ContestDeleteDto request, CandidateUserClaims candidateClaims) {
        log.info("[DELETE-DRAFT] URN={}, masterQnCode={}", candidateClaims.getUrn(), request.getMasterQnCode());
        Optional<Contest> contest = contestRepository.findByCandidateUrnAndMasterQnCodeAndIsDraftTrue(candidateClaims.getUrn(), request.getMasterQnCode());
        contest.ifPresentOrElse(
                contest1 -> {
                    Set<String> fileStoreIds = new HashSet<>();
                    List<ContestFile> contestFiles = contestFileRepository.findByContestId(contest1.getId());
                    if(!contestFiles.isEmpty()){
                        contestFiles.forEach(contestFile -> {
                            if(contestFile.getFileStoreId() != null && !contestFile.getFileStoreId().isBlank()){
                                fileStoreIds.add(contestFile.getFileStoreId());
                            }
                        });
                    }
                    fileStoreIds.forEach(fileStoreId -> {
                        DownloadRequestDto dto = DownloadRequestDto.builder()
                                .fileStoreId(fileStoreId)
                                .examIdentifier(contest1.getExamIdentifier())
                                .build();
                        deleteFile(dto, candidateClaims.getUrn());
                    });
                    contestFileRepository.deleteByContestId(contest1.getId());
                    contestRepository.delete(contest1);
                },
                () -> {
                    throw new CustomException(
                            "INVALID_INPUT",
                            "Contest not found with Master Question code: " + request.getMasterQnCode()
                    );
                }
        );
    }

    @Transactional
    public ResponseEntity<String> deleteFile(DownloadRequestDto requestDto, String urn) {

        String fileStoreId = requestDto.getFileStoreId();
        String bucket = requestDto.getExamIdentifier().trim().toLowerCase();

        String url = filestoreHost + filestoreCtx + filestoreDeletePath;

        MultiValueMap<String, Object> requestBody = new LinkedMultiValueMap<>();
        requestBody.add("fileStoreId", fileStoreId);
        requestBody.add("bucket", bucket);
        requestBody.add("urn", urn);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        RestTemplate restTemplate = new RestTemplate();

        try {
            restTemplate.postForEntity(url, entity, String.class);
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            String body = e.getResponseBodyAsString();
            if (body.contains("INVALID_INPUT") || body.contains("File already deleted")) {
                log.warn("File {} already deleted from filestore — skipping delete, clearing DB record.", fileStoreId);
            } else {
                throw e;
            }
        }

        // Clear fileStoreId and fileName in contest_files table
        contestFileRepository.clearFileDetailsByFileStoreId(fileStoreId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body("{\"success\": true, \"message\": \"File deleted successfully\"}");
    }


    @Transactional(readOnly = true)
    public List<ContestResponse> getDraftContests(CandidateUserClaims candidateClaims, String subject) {
        log.info("[DRAFT-LIST] URN={}, subject={}", candidateClaims.getUrn(), subject);
        List<Contest> contests =
                contestRepository.findByCandidateUrnAndSubjectAndIsDraftTrue(
                        candidateClaims.getUrn(), subject
                );

        return contests.stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public FinalSubmissionResponse finalSubmitContests(
            ContestSubmitRequest request, CandidateUserClaims candidateClaims) {

        if (request.getContests() == null || request.getContests().isEmpty()) {
            throw new IllegalArgumentException("Contests list cannot be empty");
        }

        String examIdentifier = request.getExamIdentifier();
        Integer examYearInt = null;
        try { examYearInt = Integer.parseInt(request.getExamYear()); } catch (Exception ignored) {}

        log.info("[SUBMIT] URN={}, examIdentifier={}, examYear={}", candidateClaims.getUrn(), examIdentifier, examYearInt);

        // Resolve exam name from DB
        ExamData examData = examDataRepository.findByExamIdentifier(examIdentifier)
                .orElseThrow(() -> new InvalidContestStateException("Exam not found: " + examIdentifier));
        String examNameForSubmission = examData.getExamName() != null && !examData.getExamName().isBlank()
                ? examData.getExamName() : examIdentifier;

        // ────────────────────────────────────────────────
        // Determine subject from the contests (all must match)
        // ────────────────────────────────────────────────
        String subjectName = null;
        for (ContestSubmitRequest.ContestItem item : request.getContests()) {
            if (item.getSubject() == null || item.getSubject().trim().isEmpty()) {
                throw new InvalidContestStateException("Subject is required for every contest item");
            }
            if (subjectName == null) {
                subjectName = item.getSubject().trim();
            } else if (!subjectName.equalsIgnoreCase(item.getSubject().trim())) {
                throw new InvalidContestStateException(
                        "All contests in one submission must belong to the same subject. " +
                                "Found: " + subjectName + " and " + item.getSubject());
            }
        }

        // Get or create subject
        String finalSubjectName = subjectName;
        Subject subject = subjectRepository.findByExamData_ExamIdentifierAndName(
                examIdentifier, subjectName
        ).orElseThrow(() -> new InvalidContestStateException(
                "Subject '" + finalSubjectName + "' not found for exam " + examIdentifier
        ));

        // Check if already submitted for this exam + year + subject (URN-based)
        if (finalSubmissionRepository.existsByCandidateUrnAndExamIdentifierAndExamYearAndSubject(
                candidateClaims.getUrn(), examIdentifier, examYearInt, subjectName)) {
            throw new InvalidContestStateException(
                    "You have already made a final submission for this exam, year and subject. " +
                            "Only one final submission is allowed per candidate per exam per subject.");
        }



        for (ContestSubmitRequest.ContestItem item : request.getContests()) {
            Contest existingContest = contestRepository
                    .findById(item.getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Draft contest not found with ID: " + item.getId()
                    ));

            if (!existingContest.getCandidateUrn().equals(candidateClaims.getUrn())) {
                throw new SecurityException("You can only submit your own contests");
            }

            if (!existingContest.getIsDraft()) {
                throw new InvalidContestStateException(
                        "Contest with ID " + item.getId() + " is not a draft");
            }

            // Verify contest belongs to the same subject (extra safety)
            if (!subjectName.equals(existingContest.getSubject())) {
                throw new InvalidContestStateException(
                        "Contest " + item.getId() + " subject mismatch. " +
                                "Expected: " + subjectName + ", found: " + existingContest.getSubject());
            }

            // Validate that all 3 file attachments are present with fileStoreId
            int qnNum = existingContest.getQnNum() != null ? existingContest.getQnNum() : 0;
            if (item.getFiles() == null || item.getFiles().size() < 3) {
                throw new InvalidContestStateException(
                        "Question " + qnNum + ": All 3 attachments are mandatory. " +
                                "Found " + (item.getFiles() == null ? 0 : item.getFiles().size()) + " attachment(s).");
            }
            for (int i = 0; i < item.getFiles().size(); i++) {
                ContestSubmitRequest.ContestItem.FileInfo fileInfo = item.getFiles().get(i);
                if (fileInfo.getFileStoreId() == null || fileInfo.getFileStoreId().isBlank()) {
                    throw new InvalidContestStateException(
                            "Question " + qnNum + ": Attachment " + (i + 1) + " is missing. " +
                                    "All 3 attachments are mandatory.");
                }
            }

            existingContest.setIsDraft(false);
            existingContest.setStatus("SUBMITTED");
            existingContest.setSubmittedAt(LocalDateTime.now());

            if (item.getCandidateOption() != null) {
                existingContest.setCandidateOption(item.getCandidateOption());
            }
            if (item.getReason() != null) {
                existingContest.setReason(item.getReason());
            }
//            if (item.getSource() != null) {
//                existingContest.setSource(item.getSource());
//            }
//            if (item.getAuthor() != null) {
//                existingContest.setAuthor(item.getAuthor());
//            }
//            if (item.getPageNum() != null) {
//                existingContest.setPageNum(item.getPageNum());
//            }

            // Optional: also update subject in contest if you want consistency
            // existingContest.setSubject(subjectName);

            existingContest.setAuditDetails(AuditUtil.apply(existingContest.getAuditDetails(), candidateClaims.getUrn()));

            contestRepository.save(existingContest);

            if (item.getFiles() != null && !item.getFiles().isEmpty()) {
                contestFileRepository.deleteByContestId(existingContest.getId());

                for (ContestSubmitRequest.ContestItem.FileInfo fileInfo : item.getFiles()) {
                    ContestFile file = new ContestFile();
                    file.setContestId(existingContest.getId());
                    file.setFileName(fileInfo.getFileName());
                    file.setFileStoreId(fileInfo.getFileStoreId());
                    file.setFileSize(fileInfo.getFileSize());
                    file.setAuthor(fileInfo.getAuthor());
                    file.setPageNum(fileInfo.getPageNum());
                    file.setSource(fileInfo.getSource());
                    file.setFileType(fileInfo.getFileType());
                    file.setAuditDetails(AuditUtil.apply(file.getAuditDetails(), candidateClaims.getUrn()));
                    contestFileRepository.save(file);
                }
            }
        }

        String acknowledgementNo = generateAcknowledgementNumber(
                examNameForSubmission, examYearInt, subjectName);

        FinalSubmission finalSubmission = new FinalSubmission();
        finalSubmission.setAcknowledgementNo(acknowledgementNo);
        finalSubmission.setCandidateName(candidateClaims.getName());
        finalSubmission.setCandidateEmail(candidateClaims.getEmail());
        finalSubmission.setCandidateUrn(candidateClaims.getUrn());
        finalSubmission.setExamName(examNameForSubmission);
        finalSubmission.setExamIdentifier(examIdentifier);
        finalSubmission.setExamYear(examYearInt);
        finalSubmission.setSubject(subjectName);
        finalSubmission.setSet(request.getContests().get(0).getSet());
        finalSubmission.setTotalContestsSubmitted(request.getContests().size());
        finalSubmission.setAuditDetails(AuditUtil.apply(finalSubmission.getAuditDetails(), candidateClaims.getUrn()));

        finalSubmissionRepository.save(finalSubmission);

        FinalSubmissionResponse response = new FinalSubmissionResponse();
        response.setAcknowledgementNo(acknowledgementNo);
        response.setCandidateName(candidateClaims.getName());
        response.setCandidateEmail(candidateClaims.getEmail());
        response.setCandidateUrn(candidateClaims.getUrn());
        response.setExamName(examNameForSubmission);
        response.setExamYear(examYearInt);
        response.setSubject(subjectName);
        response.setTotalContestsSubmitted(request.getContests().size());
        response.setSubmittedAt(LocalDateTime.now());

        return response;
    }

    private String generateAcknowledgementNumber(String examName, Integer examYear, String subject) {
        // Ensure no nulls so acknowledgement number and DB never get "null" or NPE
        String safeExamName = (examName != null && !examName.isBlank()) ? examName : "EXAM";
        int year = (examYear != null) ? examYear : 0;
        String safeSubject = (subject != null && !subject.isBlank()) ? subject : "SUBJECT";
        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return String.format("%s_%d_%s_%s_%s", safeExamName, year, safeSubject, timestamp, random);
    }

    private Integer getSetQuestionNumber(MasterQuestion question, String set) {
        if (set == null) {
            return question.getSetANo(); // safest default
        }

        return switch (set.toUpperCase()) {
            case "A" -> question.getSetANo();
            case "B" -> question.getSetBNo() != null ? question.getSetBNo() : question.getSetANo();
            case "C" -> question.getSetCNo() != null ? question.getSetCNo() : question.getSetANo();
            case "D" -> question.getSetDNo() != null ? question.getSetDNo() : question.getSetANo();
            default  -> question.getSetANo(); // invalid set → fallback to A
        };
    }

    private ContestResponse mapToContestResponse(Contest contest) {
        ContestResponse response = new ContestResponse();
        response.setId(contest.getId());
        response.setMasterQnCode(contest.getMasterQnCode());
        response.setCandidateName(contest.getCandidateName());
        response.setCandidateEmail(contest.getCandidateEmail());
        response.setCandidateOption(contest.getCandidateOption());
        response.setCandidateUrn(contest.getCandidateUrn());
        response.setSubject(contest.getSubject());
        response.setSet(contest.getSet());
        response.setQnNum(contest.getQnNum());
        response.setKeyAnswer(contest.getKeyAnswer());
        response.setReason(contest.getReason());
        //response.setSource(contest.getSource());
        //response.setAuthor(contest.getAuthor());
        response.setIsDraft(contest.getIsDraft());
        response.setStatus(contest.getStatus());
        response.setCreatedAt(contest.getAuditDetails().getCreatedAt());
        response.setSubmittedAt(contest.getSubmittedAt());

        List<ContestFile> files = contestFileRepository.findByContestId(contest.getId());
        List<ContestResponse.FileInfo> fileInfos = files.stream()
                .map(file -> new ContestResponse.FileInfo(
                        file.getId(),
                        file.getFileName(),
                        file.getFileStoreId(),
                        file.getFileSize(),
                        file.getSource(),
                        file.getAuthor(),
                        file.getPageNum(),
                        file.getFileType(),
                        file.getUploadedAt()
                ))
                .collect(Collectors.toList());
        response.setFiles(fileInfos);

        return response;
    }

    public Integer getQuestionNumberForSet(String masterQnCode, String set) {
        MasterQuestion question = masterQuestionRepository.findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question not found with code: " + masterQnCode
                ));

        if (set == null || set.trim().isEmpty()) {
            throw new IllegalArgumentException("Set cannot be null or empty");
        }

        String upperSet = set.trim().toUpperCase();

        return switch (upperSet) {
            case "A" -> question.getSetANo();
            case "B" -> question.getSetBNo();
            case "C" -> question.getSetCNo();
            case "D" -> question.getSetDNo();
            default -> throw new IllegalArgumentException("Invalid set: " + set + ". Must be A, B, C, or D");
        };
    }

    public FormSubmitResponse processNICCallback(String code, String state, String accessTok) {

        // Step 1: Exchange NIC code for the URN-only JWT (server-to-server).
        String urnOnlyToken = nicAuthClient.exchangeCodeForJwtToken(code, accessTok);
        log.info("[CALLBACK] Step 1 done. URN-only JWT received.");

        // Step 2: Decode the URN-only JWT to extract the candidate URN.
        String urn;
        try {
            urn = jwtUtil.extractUrnOnly(urnOnlyToken);
        } catch (Exception e) {
            log.error("[CALLBACK] Failed to decode URN-only JWT", e);
            throw new RuntimeException("Failed to decode URN from NIC token", e);
        }
        if (urn == null || urn.isBlank()) {
            throw new RuntimeException("URN missing from NIC token");
        }
        log.info("[CALLBACK] Step 2 done. URN extracted: {}", urn);

        // Step 3: Find all exams currently in their contest window from our DB.
        List<ExamData> activeExams =
                examDataRepository.findActiveContestExams(LocalDateTime.now());
        if (activeExams.isEmpty()) {
            log.warn("[CALLBACK] No exam currently has an open contest window. URN={}", urn);
            throw new ExamNotInWindowException(
                    "No exam currently has an open contest window");
        }
        List<String> activeExamCodes = activeExams.stream()
                .map(ExamData::getExamIdentifier)
                .filter(ec -> ec != null && !ec.isBlank())
                .collect(Collectors.toList());
        log.info("[CALLBACK] Step 3 done. Active exam codes (exam identifiers): {}", activeExamCodes);

        // Step 4: Fetch encrypted admit-card data from NIC datashare and decrypt.
        CandidateUserClaims candidateClaims = nicAuthClient.fetchAndDecryptDatashare(code, urn, activeExamCodes, accessTok);
        log.info("[CALLBACK] Step 4 done. CandidateUserClaims: {}", candidateClaims);

        // Step 5 (old — JWT validation): commented out, no longer needed with datashare approach.
        // String fullJwtToken = nicAuthClient.getFullCandidateToken(urn, activeExamIdentifiers);
        // Map<String, Object> candidateData = externalTokenValidator.validateExternalToken(fullJwtToken);

        // Step 6: Generate BEL nonce — serialize CandidateUserClaims as JSON to store in Redis.
        String candidateClaimsJson;
        try {
            candidateClaimsJson = objectMapper.writeValueAsString(candidateClaims);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize candidate claims", e);
        }
        log.info("[CALLBACK] Step 6 - generating nonce for URN={}", urn);
        String belNonce = nicAuthClient.generateBELNonce(candidateClaimsJson, urn);
        log.info("[CALLBACK] Step 6 done. Nonce={}", belNonce);

        // Step 7: Return response with nonce and redirect URL.
        return new FormSubmitResponse(
                belNonce,
                belPortalFrontendUrl,
                "success"
        );
    }
    /**
     * Validates and consumes a nonce, creating a BEL session
     *
     * Steps:
     * 1. Check if nonce exists in Redis
     * 2. Check if status is UNUSED
     * 3. Check if not expired (TTL handled by Redis)
     * 4. Mark nonce as USED
     * 5. Retrieve candidate data
     * 6. Create BEL session token
     * 7. Store session in Redis
     * 8. Set session cookie
     * 9. Return session token and candidate data
     */

    public String validateAndConsumeNonce(String nonce, HttpServletResponse response) {

        String candidateClaimsJson;
        if (testingEnabled) {
            log.info("[VALIDATE-NONCE] Testing mode enabled — using dummy CandidateUserClaims");
            try {
                CandidateUserClaims dummyClaims = CandidateUserClaims.builder()
                        .urn("1234567890122")
                        .name("Test Candidate 2")
                        .email("test2@gmail.com")
                        .phoneNumber(null)
                        .applicationNumber("TEST-APPLN-001")
                        .rollNumber("0100001")
                        .examDetails(java.util.List.of(
                                CandidateUserClaims.ExamDetail.builder()
                                        .examCode("UPSC")
                                        .examYear("2026")
                                        .examIdentifier("UPSC-2026")
                                        .build()
                        ))
                        .build();
                candidateClaimsJson = objectMapper.writeValueAsString(dummyClaims);
                log.info("[VALIDATE-NONCE] Dummy CandidateUserClaims: {}", candidateClaimsJson);
            } catch (Exception e) {
                throw new RuntimeException("Failed to build dummy candidate claims for testing", e);
            }
        } else {
            NonceData nonceData = nicAuthClient.validateAndConsumeNonceInternal(nonce);
            log.info("[VALIDATE-NONCE] Nonce data retrieved from Redis for nonce={}", nonce);
            candidateClaimsJson = nonceData.getJwtToken();
            log.info("[VALIDATE-NONCE] CandidateUserClaims JSON extracted from nonce");
        }

        try {
            // Deserialize CandidateUserClaims from stored JSON
            CandidateUserClaims candidateClaims = objectMapper.readValue(
                    candidateClaimsJson, CandidateUserClaims.class);
            log.info("[VALIDATE-NONCE] CandidateUserClaims deserialized: URN={}, name={}, examCount={}",
                    candidateClaims.getUrn(), candidateClaims.getName(),
                    candidateClaims.getExamDetails() != null ? candidateClaims.getExamDetails().size() : 0);

            // Generate session identifier
            String sessionId = UUID.randomUUID().toString();

            // Store session: sessionId → CandidateUserClaims JSON
            String sessionJson = objectMapper.writeValueAsString(candidateClaims);
            redisTemplate.opsForValue().set(
                    SESSION_PREFIX + sessionId, sessionJson, SESSION_TTL_MINUTES, TimeUnit.MINUTES);
            log.info("[VALIDATE-NONCE] Session stored in Redis: key={}{}, TTL={}min",
                    SESSION_PREFIX, sessionId, SESSION_TTL_MINUTES);

            // Store URN → sessionId mapping
            String urn = candidateClaims.getUrn();
            if (urn != null && !urn.isBlank()) {
                redisTemplate.opsForValue().set(
                        URN_PREFIX + urn, sessionId, SESSION_TTL_MINUTES, TimeUnit.MINUTES);
                log.info("[VALIDATE-NONCE] URN mapping stored: URN={} → sessionId={}", urn, sessionId);
            }

            log.info("[VALIDATE-NONCE] Session created successfully for URN={}, sessionId={}", urn, sessionId);
            return sessionId;

        } catch (Exception e) {
            log.error("[VALIDATE-NONCE] Failed to create session: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to create session", e);
        }
    }

    /**
     * Looks up UserClaims from Redis by session UUID.
     * Returns null if session not found or expired.
     */
    public CandidateUserClaims getUserClaimsBySessionId(String sessionId) {
        try {
            String userClaimsJson = redisTemplate.opsForValue().get(SESSION_PREFIX + sessionId);
            if (userClaimsJson == null) {
                return null;
            }
            return objectMapper.readValue(userClaimsJson, CandidateUserClaims.class);
        } catch (Exception e) {
            log.error("Failed to read session from Redis for sessionId={}", sessionId, e);
            return null;
        }
    }

    /**
     * Removes both session Redis keys: session UUID and URN mapping.
     */
    public void removeSession(String sessionId, String urn) {
        try {
            redisTemplate.delete(SESSION_PREFIX + sessionId);
            if (urn != null && !urn.isBlank()) {
                redisTemplate.delete(URN_PREFIX + urn);
            }
            log.info("Session removed for sessionId={}, urn={}", sessionId, urn);
        } catch (Exception e) {
            log.error("Failed to remove session from Redis for sessionId={}", sessionId, e);
        }
    }

    /**
     * Logout a candidate by URN. Looks up sessionId from Redis URN mapping,
     * then removes both session and URN keys.
     * @return true if session was found and removed, false if no active session
     */
    public boolean logoutByUrn(String urn) {
        if (urn == null || urn.isBlank()) {
            throw new CustomException("INVALID_INPUT", "Candidate URN is required.");
        }

        String sessionId = redisTemplate.opsForValue().get(URN_PREFIX + urn);
        if (sessionId == null) {
            return false; // no active session for this URN
        }

        redisTemplate.delete(SESSION_PREFIX + sessionId);
        redisTemplate.delete(URN_PREFIX + urn);
        log.info("Candidate logged out by URN={}, sessionId={}", urn, sessionId);
        return true;
    }

    public Map<String, Object> logoutByUrnNicServerCall(String candidateUrn) {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        if(nicIntegrationCanaryTestingEnabled){
            headers.set("canary","upsc-canary");
        }

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("urn", candidateUrn);
        body.add("client_id", clientId);
        body.add("client_secret", clientSecret);

        HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<>(body, headers);

        log.info("[NIC-LOGOUT] >>> URL: {}, headers: {}, body - urn: {}, client_id: {}", logoutUrl, headers, candidateUrn, clientId);

        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                logoutUrl,
                HttpMethod.POST,
                requestEntity,
                new ParameterizedTypeReference<Map<String, Object>>() {}
        );

        log.info("[NIC-LOGOUT] <<< Response: {}", response);

        return response.getBody();
    }



    private void validateState(String state) {
        // Will be done later
        // This will:
        // - Verify state parameter matches the one stored in session
        // - Check if state is not expired
        // - Prevent CSRF attacks

        // For now, just basic validation
        if (state == null || state.isEmpty()) {
            throw new IllegalArgumentException("Invalid state parameter");
        }
    }

//    @Transactional(readOnly = true)
//    public ContestResponse getDraftContestDetail(@Valid GetContestDetailDto request, UserClaims userClaims) {
//        Optional<Contest> contest = contestRepository.findByCandidateUrnAndMasterQnCodeAndIsDraftTrue
//                (userClaims.getUrn(),request.getMasterQnCode());
//        if (contest.isEmpty()) {
//            throw new CustomException("INVALID_INPUT", "Contest not found.");
//        }
//        return mapToContestResponse(contest.get());
//    }


@Transactional(readOnly = true)
public ContestResponse getDraftContestDetail(@Valid GetContestDetailDto request, CandidateUserClaims candidateClaims) {
    log.info("[DRAFT-DETAIL] URN={}, masterQnCode={}", candidateClaims.getUrn(), request.getMasterQnCode());
    Optional<Contest> contest = contestRepository
            .findByCandidateUrnAndMasterQnCodeAndIsDraftTrue(
                    candidateClaims.getUrn(), request.getMasterQnCode()
            );
    return contest.map(this::mapToContestResponse).orElseGet(ContestResponse::new);
}

    public List<FilestoreResponse> getFileDetailsFromFilestore(
            GetContestDetailDto requestDto, CandidateUserClaims candidateClaims) {

        String url = filestoreHost + filestoreCtx + "filestore/open/getFiles";

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            GetFilesDto dto = new GetFilesDto();
            dto.setUserIdMasterQnCode(requestDto.getMasterQnCode() + "_" + candidateClaims.getUrn());

            HttpEntity<GetFilesDto> request = new HttpEntity<>(dto, headers);

            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<List<FilestoreResponse>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    new ParameterizedTypeReference<List<FilestoreResponse>>() {}
            );

            return response.getBody();

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode errorJson = mapper.readTree(e.getResponseBodyAsString());
                String code    = errorJson.path("code").asText("");
                String message = errorJson.path("message").asText("");
                if ("NO_FILE_FOUND".equals(code)) {
                    log.info("No files found for masterQnCode: {}", requestDto.getMasterQnCode());
                    return Collections.emptyList();
                }
                throw new CustomException(code, message);
            } catch (CustomException ce) {
                throw ce;
            } catch (Exception parseEx) {
                throw new CustomException("DOWNSTREAM_ERROR", e.getResponseBodyAsString());
            }
        } catch (Exception e) {
            throw new CustomException("INTERNAL_SERVER_ERROR", "Failed to call filestore service.");
        }
    }

}