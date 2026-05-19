//package com.examcontest.qpc.service;
//
//import com.examcontest.qpc.dto.request.ExpertReviewRequest;
//import com.examcontest.qpc.dto.response.ContestDetailResponse;
//import com.examcontest.qpc.dto.response.ContestResponse;
//import com.examcontest.qpc.dto.response.ExpertQuestionResponse;
//import com.examcontest.qpc.dto.response.ExpertReviewResponse;
//import com.examcontest.qpc.entity.*;
//import com.examcontest.qpc.exception.ResourceNotFoundException;
//import com.examcontest.qpc.repository.*;
//import lombok.RequiredArgsConstructor;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.util.*;
//import java.util.stream.Collectors;
//
//@Service
//@RequiredArgsConstructor
//public class ExpertService {
//
//    private final ExpertRepository expertRepository;
//    private final MasterQuestionRepository masterQuestionRepository;
//    private final QuestionExpertMappingRepository questionExpertMappingRepository;
//    private final ContestRepository contestRepository;
//    private final ExpertReviewRepository expertReviewRepository;
//
//    public List<ExpertQuestionResponse> getExpertQuestions(String expertEmail) {
//        Expert expert = expertRepository.findByEmail(expertEmail)
//                .orElseThrow(() -> new ResourceNotFoundException("Expert not found with email: " + expertEmail));
//
//        // Get assigned question codes for this expert
//        List<String> assignedQnCodes = questionExpertMappingRepository.findMasterQnCodesByExpertId(expert.getId());
//
//        // Build contest count map for assigned questions
//        Map<String, Long> contestCountMap = new HashMap<>();
//        for (String masterQnCode : assignedQnCodes) {
//            // Only count submitted (not draft) contests for the expert's view
//            Long count = contestRepository.countSubmittedContestsByMasterQnCode(masterQnCode);
//            contestCountMap.put(masterQnCode, count);
//        }
//
//        // Get assigned questions
//        List<MasterQuestion> assignedQuestions = assignedQnCodes.stream()
//                .map(code -> masterQuestionRepository.findByMasterQnCode(code).orElse(null))
//                .filter(Objects::nonNull)
//                .collect(Collectors.toList());
//
//        // Sort assigned questions by contest count (descending)
//        assignedQuestions.sort((q1, q2) -> {
//            Long count1 = contestCountMap.getOrDefault(q1.getMasterQnCode(), 0L);
//            Long count2 = contestCountMap.getOrDefault(q2.getMasterQnCode(), 0L);
//            return count2.compareTo(count1); // Descending order
//        });
//
//        // Get all questions and filter out assigned ones to avoid duplicates
//        List<MasterQuestion> allQuestions = masterQuestionRepository.findAll();
//        List<MasterQuestion> otherQuestions = allQuestions.stream()
//                .filter(q -> !assignedQnCodes.contains(q.getMasterQnCode()))
//                .collect(Collectors.toList());
//
//        List<ExpertQuestionResponse> responses = new ArrayList<>();
//
//        // Add assigned questions first
//        for (MasterQuestion q : assignedQuestions) {
//            ExpertQuestionResponse response = createQuestionResponse(q, true);
//            response.setContestCount(contestCountMap.getOrDefault(q.getMasterQnCode(), 0L));
//            responses.add(response);
//        }
//
//        // Add other questions
//        for (MasterQuestion q : otherQuestions) {
//            // For other questions, still show contest count, but they are not 'assigned'
//            Long contestCount = contestRepository.countSubmittedContestsByMasterQnCode(q.getMasterQnCode());
//            ExpertQuestionResponse response = createQuestionResponse(q, false);
//            response.setContestCount(contestCount);
//            responses.add(response);
//        }
//
//        return responses;
//    }
//
//    public ContestDetailResponse getContestDetails(String masterQnCode) {
//        // Validate that the question exists
//        masterQuestionRepository.findByMasterQnCode(masterQnCode)
//                .orElseThrow(() -> new ResourceNotFoundException(
//                        "Question not found with code: " + masterQnCode));
//
//        // Get all contests for this question that are not drafts
//        List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalseOrderByCreatedAtDesc(masterQnCode);
//        List<ContestResponse> contestResponses = contests.stream()
//                .map(this::mapToContestResponse)
//                .collect(Collectors.toList());
//
//        // Get all expert reviews for this question
//        List<ExpertReview> reviews = expertReviewRepository.findByMasterQnCode(masterQnCode);
//        List<ExpertReviewResponse> reviewResponses = reviews.stream()
//                .map(this::mapToExpertReviewResponse)
//                .collect(Collectors.toList());
//
//        ContestDetailResponse response = new ContestDetailResponse();
//        response.setContests(contestResponses);
//        // Uncomment if you want to include expert reviews in the response
//         // Assuming you want expert reviews here
//        //response.setMasterQnCode(masterQnCode); // Add masterQnCode to ContestDetailResponse
//
//        return response;
//    }
//
//    @Transactional
//    public String submitReview(ExpertReviewRequest request) {
//        Expert expert = expertRepository.findByEmail(request.getExpertEmail())
//                .orElseThrow(() -> new ResourceNotFoundException(
//                        "Expert not found with email: " + request.getExpertEmail()));
//
//        // Validate that the question exists
//        masterQuestionRepository.findByMasterQnCode(request.getMasterQnCode())
//                .orElseThrow(() -> new ResourceNotFoundException(
//                        "Question not found with code: " + request.getMasterQnCode()));
//
//        // Create new review
//        ExpertReview review = new ExpertReview();
//        review.setMasterQnCode(request.getMasterQnCode());
//        review.setExpertId(expert.getId());
//        review.setReviewText(request.getReviewText());
//        review.setRecommendedOption(request.getRecommendedOption());
//
//        expertReviewRepository.save(review);
//        return "Review submitted successfully";
//    }
//
//    private ExpertQuestionResponse createQuestionResponse(MasterQuestion q, boolean isAssigned) {
//        ExpertQuestionResponse response = new ExpertQuestionResponse();
//        response.setId(q.getId());
//        response.setMasterQnCode(q.getMasterQnCode());
//        response.setExamName(q.getExamName());
//        response.setExamYear(q.getExamYear());
//        response.setQuestionText(q.getQuestionText());
//        response.setKeyAnswer(q.getKeyAnswer());
//        response.setSubjectName(q.getSubject() != null ? q.getSubject().getName() : null);
//        response.setIsAssignedToExpert(isAssigned);
//        return response;
//    }
//
//    private ContestResponse mapToContestResponse(Contest contest) {
//        ContestResponse response = new ContestResponse();
//        response.setId(contest.getId());
//        response.setMasterQnCode(contest.getMasterQnCode());
//        response.setCandidateName(contest.getCandidateName());
//        response.setCandidateEmail(contest.getCandidateEmail());
//        response.setCandidateOption(contest.getCandidateOption());
//        response.setReason(contest.getReason());
//        response.setSource(contest.getSource());
//        response.setAuthor(contest.getAuthor());
//        // Removed `response.setFileStoreId(contest.getFileStoreId());`
//        // Removed `response.setFileName(contest.getFileName());`
//        response.setIsDraft(contest.getIsDraft());
//        response.setStatus(contest.getStatus());
//        response.setCreatedAt(contest.getCreatedAt());
//        response.setSubmittedAt(contest.getSubmittedAt());
//
//        // Map the list of ContestFile entities to ContestResponse.FileInfo DTOs
//        List<ContestResponse.FileInfo> fileInfos = contest.getFiles().stream()
//                .map(this::mapToFileInfo)
//                .collect(Collectors.toList());
//        response.setFiles(fileInfos); // Set the list of FileInfo objects
//
//        return response;
//    }
//
//    private ContestResponse.FileInfo mapToFileInfo(ContestFile contestFile) {
//        ContestResponse.FileInfo fileInfo = new ContestResponse.FileInfo();
//        fileInfo.setId(contestFile.getId());
//        fileInfo.setFileName(contestFile.getFileName());
//        fileInfo.setFileStoreId(contestFile.getFileStoreId());
//        fileInfo.setFileSize(contestFile.getFileSize());
//        fileInfo.setFileType(contestFile.getFileType());
//        fileInfo.setUploadedAt(contestFile.getUploadedAt());
//        return fileInfo;
//    }
//
//    private ExpertReviewResponse mapToExpertReviewResponse(ExpertReview review) {
//        Expert expert = expertRepository.findById(review.getExpertId()).orElse(null);
//
//        ExpertReviewResponse response = new ExpertReviewResponse();
//        response.setId(review.getId());
//        response.setMasterQnCode(review.getMasterQnCode());
//        response.setExpertName(expert != null ? expert.getName() : "Unknown");
//        response.setExpertEmail(expert != null ? expert.getEmail() : "Unknown");
//        response.setReviewText(review.getReviewText());
//        response.setRecommendedOption(review.getRecommendedOption());
//        response.setCreatedAt(review.getCreatedAt());
//        return response;
//    }
//}


//


package com.examcontest.qpc.service;

import com.examcontest.qpc.config.TextSimilarityUtil;
import com.examcontest.qpc.dto.request.ExpertReviewRequest;
import com.examcontest.qpc.dto.request.GetContestDetailsRequest;
import com.examcontest.qpc.dto.response.*;
import com.examcontest.qpc.entity.*;
import com.examcontest.qpc.exception.CustomException;
import com.examcontest.qpc.exception.InvalidContestStateException;
import com.examcontest.qpc.exception.ResourceNotFoundException;
import com.examcontest.qpc.repository.*;
import com.examcontest.qpc.utils.AuditUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.apache.commons.text.similarity.CosineSimilarity;

import java.nio.file.AccessDeniedException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExpertService {

    @Value("${review.text.allowed.pattern}")
    private String allowedTextPattern;

    @Value("${review.text.allowed.description}")
    private String allowedTextDescription;

    @Value("${similarity.author.weight:0.4}")
    private double authorWeight;

    @Value("${similarity.source.weight:0.6}")
    private double sourceWeight;

    @Value("${similarity.threshold.default:0.55}")
    private double defaultThreshold;




    private final MasterQuestionRepository masterQuestionRepository;
    private final QuestionExpertMappingRepository questionExpertMappingRepository;
    private final ContestRepository contestRepository;
    private final ExpertReviewRepository expertReviewRepository;
    private final QuestionApproverMappingRepository questionApproverMappingRepository;
    private final ResolutionRepository resolutionRepository;
    private final AdminService adminService;

    /**
     * Validates that the user is assigned to the question as expert, approver, or is a super admin.
     */
    private void validateAssignment(String userId, String masterQnCode, List<String> roles) throws AccessDeniedException {
        if (roles != null && roles.contains("BOARD.SUPER_ADMIN")) {
            return;
        }
        boolean isAssigned = questionExpertMappingRepository
                .existsByExpertIdentifierAndMasterQnCode(userId, masterQnCode);
        boolean isApproverAssigned = questionApproverMappingRepository
                .existsByApproverAndMasterQnCode(userId, masterQnCode);
        if (!isAssigned && !isApproverAssigned) {
            throw new AccessDeniedException("You are not assigned to question: " + masterQnCode);
        }
    }

    public List<ExpertQuestionResponse> getExpertQuestions(String expertEmail, String expertId) {
        String expertIdentifier = getExpertIdentifier(expertEmail, expertId);

        // 1. Assigned question codes for this expert (1 query)
        List<String> assignedQnCodes = questionExpertMappingRepository.findMasterQnCodesByExpertIdentifier(expertIdentifier);
        if (assignedQnCodes.isEmpty()) return Collections.emptyList();

        // 2. Already-reviewed codes as Set for O(1) lookup (1 query)
        Set<String> reviewedSet = new HashSet<>(expertReviewRepository.findMasterQnCodesByExpertIdentifier(expertIdentifier));

        // 3. Bulk contest counts — single GROUP BY query instead of N per-question queries (1 query)
        Map<String, Long> contestCountMap = contestRepository
                .countSubmittedContestsByMasterQnCodes(assignedQnCodes)
                .stream()
                .collect(Collectors.toMap(row -> (String) row[0], row -> (Long) row[1]));

        // 4. Bulk fetch questions with subject + examData via JOIN FETCH — no lazy-load N+1 (1 query)
        List<MasterQuestion> assignedQuestions = masterQuestionRepository
                .findAllWithSubjectAndExamDataByMasterQnCodeIn(assignedQnCodes);

        // 5. Bulk fetch all review details for reviewed questions (1 query)
        Map<String, ExpertReview> reviewMap = expertReviewRepository
                .findByExpertIdentifierAndMasterQnCodeIn(expertIdentifier, new ArrayList<>(reviewedSet))
                .stream()
                .collect(Collectors.toMap(ExpertReview::getMasterQnCode, r -> r));

        List<ExpertQuestionResponse> responses = new ArrayList<>();

        for (MasterQuestion q : assignedQuestions) {
            String qCode = q.getMasterQnCode();
            boolean isReviewed = reviewedSet.contains(qCode);

            // Skip all questions belonging to an exam whose expert review is COMPLETED
            ExamData examData = q.getSubject() != null ? q.getSubject().getExamData() : null;
            if (examData != null && "COMPLETED".equals(examData.getExpertReviewStatus())) {
                continue;
            }

            ExpertQuestionResponse response = createQuestionResponse(q, true);
            response.setIsReviewed(isReviewed);
            response.setContestCount(contestCountMap.getOrDefault(qCode, 0L));

            if (isReviewed) {
                ExpertReview review = reviewMap.get(qCode);
                if (review != null) {
                    response.setReviewText(review.getReviewText());
                    response.setRecommendedOption(review.getRecommendedOption());
                    response.setRecommendedDecision(review.getRecommendedDecision());
                    response.setReviewedAt(review.getAuditDetails().getCreatedAt());
                    response.setFileStoreId(review.getFileStoreId());
                }
            }

            responses.add(response);
        }

        // Sort by contest count descending
        responses.sort((r1, r2) -> r2.getContestCount().compareTo(r1.getContestCount()));

        return responses;
    }

    public List<ExpertQuestionResponse> getReviewPendingQuestions(String expertEmail, String expertId) {
        String expertIdentifier = getExpertIdentifier(expertEmail, expertId);

        // Get assigned question codes for this expert
        List<String> assignedQnCodes = questionExpertMappingRepository.findMasterQnCodesByExpertIdentifier(expertIdentifier);

        // Get all reviewed question codes by this expert
        List<String> reviewedQnCodes = expertReviewRepository.findMasterQnCodesByExpertIdentifier(expertIdentifier);

        // Filter out reviewed questions from assigned questions
        List<String> pendingQnCodes = assignedQnCodes.stream()
                .filter(code -> !reviewedQnCodes.contains(code))
                .collect(Collectors.toList());

        return buildQuestionResponses(pendingQnCodes);
    }

    public List<ExpertQuestionResponse> getReviewSubmittedQuestions(String expertEmail, String expertId) {
        String expertIdentifier = getExpertIdentifier(expertEmail, expertId);

        // Get assigned question codes for this expert
        List<String> assignedQnCodes = questionExpertMappingRepository.findMasterQnCodesByExpertIdentifier(expertIdentifier);

        // Get all reviewed question codes by this expert
        List<String> reviewedQnCodes = expertReviewRepository.findMasterQnCodesByExpertIdentifier(expertIdentifier);

        // Get only questions that are both assigned and reviewed
        List<String> submittedQnCodes = assignedQnCodes.stream()
                .filter(reviewedQnCodes::contains)
                .collect(Collectors.toList());

        return buildQuestionResponses(submittedQnCodes);
    }

    private List<ExpertQuestionResponse> buildQuestionResponses(List<String> qnCodes) {
        List<ExpertQuestionResponse> responses = new ArrayList<>();

        for (String qnCode : qnCodes) {
            MasterQuestion question = masterQuestionRepository.findByMasterQnCode(qnCode).orElse(null);
            if (question != null) {
                ExpertQuestionResponse response = createQuestionResponse(question, true);
                Long contestCount = contestRepository.countSubmittedContestsByMasterQnCode(qnCode);
                response.setContestCount(contestCount);
                responses.add(response);
            }
        }

        return responses;
    }

    public ContestDetailResponse getContestDetails(String expertId, String masterQnCode, GetContestDetailsRequest request) throws AccessDeniedException {
        // Validate that the question exists

        log.info("reached service getContestDetails no error yet ");
        boolean isAssigned = questionExpertMappingRepository
                .existsByExpertIdentifierAndMasterQnCode(expertId, masterQnCode);

        if (!isAssigned) {
            throw new AccessDeniedException(
                    "You are not assigned to question: " + masterQnCode
            );
        }

        MasterQuestion question = masterQuestionRepository.findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question not found with code: " + masterQnCode));

        log.info(" exxecuting in  383  getContestDetails no error yet ");
//        Sort.Direction direction ="ASC".equalsIgnoreCase(request.getSortDir())? Sort.Direction.ASC : Sort.Direction.DESC;
//        Sort sort = Sort.by(direction, request.getSortBy());
//        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), sort);

//        String effectiveSortBy = request.getSortBy();
//        if (effectiveSortBy == null || effectiveSortBy.trim().isEmpty()) {
//            effectiveSortBy = "auditDetails.createdAt";
//            // optional: log.info("sortBy was missing/empty → using default 'createdAt'");
//        }
        Map<String, String> sortMapping = Map.of(
                "createdAt", "auditDetails.createdAt",
                "updatedAt", "auditDetails.updatedAt",
                "status", "status",
                "examYear", "examYear"
        );

        String effectiveSortBy = sortMapping.getOrDefault(
                request.getSortBy(),
                "auditDetails.createdAt"
        );

        Sort.Direction direction = "ASC".equalsIgnoreCase(request.getSortDir())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        Sort sort = Sort.by(direction, effectiveSortBy);
        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), sort);


        Slice<Contest> slice = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode, pageable);
        List<ContestResponse> contestResponses = slice.getContent().stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());

        long totalContests = contestRepository.countByMasterQnCodeAndIsDraftFalse(masterQnCode);
        // Get all contests for this question that are not drafts
        //List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalseOrderByCreatedAtDesc(masterQnCode);
       // List<ContestResponse> contestResponses = contests.stream()
         //       .map(this::mapToContestResponse)
         //       .collect(Collectors.toList());

        // Get all expert reviews for this question

//        List<ExpertReviewResponse> reviewResponses = reviews.stream()
//                .map(this::mapToExpertReviewResponse)
//                .collect(Collectors.toList());
        Map<String, Long> optionCounts = new HashMap<>(Map.of("A", 0L, "B", 0L, "C", 0L, "D", 0L, "N", 0L));

        contestRepository.findOptionDistribution(masterQnCode).forEach(row -> {
            String opt = (String) row[0];
            Long count = (Long) row[1];
            if ("ABCDN".contains(opt)) {
                optionCounts.merge(opt, count, Long::sum);
            } else {
                optionCounts.merge("N", count, Long::sum);
            }
        });
//        Map<String, Long> optionCounts = new HashMap<>();
//        optionCounts.put("A", 0L);
//        optionCounts.put("B", 0L);
//        optionCounts.put("C", 0L);
//        optionCounts.put("D", 0L);
//        optionCounts.put("N", 0L);

        // Count only valid options (A/B/C/D)
//        contests.stream()
//                .map(Contest::getCandidateOption)
//                .filter(option -> option != null && !option.trim().isEmpty())
//                .forEach(option -> {
//                    String normalized = option.trim().toUpperCase();
//                    // Only count if it's A/B/C/D
//                    if ("ABCDN".contains(normalized)) {
//                        optionCounts.merge(normalized, 1L, Long::sum);
//                    }
//                });

        ContestDetailResponse response = new ContestDetailResponse();

        ExpertReview review = expertReviewRepository.findByExpertIdentifierAndMasterQnCode(
                expertId,masterQnCode
        ).orElse(null);
        // Pagination metadata
        response.setPage(request.getPage());
        response.setSize(request.getSize());
        response.setHasNext(slice.hasNext());
        response.setHasPrevious(slice.hasPrevious() || request.getPage() > 0);

        if (review != null) {
            response.setReviewText(review.getReviewText());
            response.setRecommendedOption(review.getRecommendedOption());
            response.setRecommendedDecision(review.getRecommendedDecision());
            response.setFileStoreId(review.getFileStoreId());
            response.setFileName(review.getFileName());// optional
        }

        response.setContests(contestResponses);
        response.setCandidateOptionCounts(optionCounts);
        response.setMasterQnCode(masterQnCode);
        response.setEnglishQnFileStoreId(question.getEnglishQnFileStoreId());
        response.setEnglishQnFileName(question.getEnglishQnFileName());
        response.setHindiQnFileStoreId(question.getHindiQnFileStoreId());
        response.setHindiQnFileName(question.getHindiQnFileName());
        response.setQuestionText(question.getQuestionText());
        // optional but recommended:
        response.setExamName(question.getExamName());
        response.setTotalContests(totalContests);
        response.setExamYear(question.getExamYear());
        response.setCurrentKeyAnswer(question.getKeyAnswer());
        response.setSubject(question.getSubject().getName());
        //response.setExpertReviews(reviewResponses);
        log.info("reached building response  getContestDetails no error yet ");
        return response;
    }
//
//    @Transactional
//    public String submitReview(ExpertReviewRequest request) {
//        String expertIdentifier = getExpertIdentifier(request.getRequestInfo().getUserInfo().getUserDetails().getEmailId(), String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid()));
//
//        // Validate that the question exists
//        masterQuestionRepository.findByMasterQnCode(request.getMasterQnCode())
//                .orElseThrow(() -> new ResourceNotFoundException(
//                        "Question not found with code: " + request.getMasterQnCode()));
//
//        // Create new review
//        ExpertReview review = new ExpertReview();
//        review.setMasterQnCode(request.getMasterQnCode());
//        review.setExpertIdentifier(expertIdentifier);
//        review.setExpertName(request.getExpertName());
//        review.setExpertEmail(request.getExpertEmail());
//        review.setRecommendedOption(request.getRecommendedOption());
//        review.setRecommendedDecision(request.getRecommendedDecision());
//        review.setReviewText(request.getReviewText());
//        review.setRecommendedOption(request.getRecommendedOption());
//
//        expertReviewRepository.save(review);
//        return "Review submitted successfully";
//    }

    @Transactional
    public String submitReview(ExpertReviewRequest request) {
        String expertIdentifier = getExpertIdentifier(
                request.getRequestInfo().getUserInfo().getUserDetails().getEmailId(),
                String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid())
        );

        String masterQnCode = request.getMasterQnCode();

        // Validate question exists
        masterQuestionRepository.findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question not found with code: " + masterQnCode));

        // Block if approver has already finalized their decision
        Optional<Resolution> resolution = resolutionRepository.findByMasterQnCode(masterQnCode);
        if (resolution.isPresent() && resolution.get().getRecommendedDecision() != null) {
            throw new CustomException("APPROVER_ALREADY_FINALIZED",
                    "Approver has already finalized the key for this question. You cannot submit or update your review.");
        }

        ExpertReview review = expertReviewRepository
                .findByExpertIdentifierAndMasterQnCode(expertIdentifier, masterQnCode)
                .orElse(new ExpertReview());

        boolean isNew = review.getId() == null;

        com.examcontest.qpc.dto.gatewayDto.User userDetails =
                request.getRequestInfo().getUserInfo().getUserDetails();
        String derivedExpertName = null;
        String derivedExpertEmail = null;
        if (userDetails != null) {
            String first = userDetails.getFirstName() != null ? userDetails.getFirstName().trim() : "";
            String last = userDetails.getLastName() != null ? userDetails.getLastName().trim() : "";
            String fullName = (first + " " + last).trim();
            derivedExpertName = !fullName.isEmpty() ? fullName : userDetails.getUsername();
            derivedExpertEmail = userDetails.getEmailId();
        }

        review.setMasterQnCode(masterQnCode);
        review.setExpertIdentifier(expertIdentifier);
        review.setExpertName(derivedExpertName);
        review.setExpertEmail(derivedExpertEmail);
        review.setDeclaration(request.getDeclaration());

        String reviewText = request.getReviewText() != null ? request.getReviewText().trim() : "";
        if (reviewText.isEmpty()) {
            throw new InvalidContestStateException("Please provide remarks before submitting.");
        }
        if (!reviewText.matches(allowedTextPattern)) {
            throw new InvalidContestStateException(allowedTextDescription);
        }
        review.setReviewText(reviewText);
        // fileStoreId and fileName are managed separately via /updateAttachment
        review.setRecommendedOption(request.getRecommendedOption());
        review.setRecommendedDecision(request.getRecommendedDecision());
        review.setAuditDetails(AuditUtil.apply(review.getAuditDetails(), String.valueOf(request.getRequestInfo().getUserInfo().getUserDetails().getUuid())));


        expertReviewRepository.save(review);

        // Recalculate recommended option/decision on master_questions
        adminService.recalculateRecommendation(masterQnCode);

        return isNew
                ? "Review submitted successfully"
                : "Review updated successfully";
    }

    /**
     * Update only the attachment (fileStoreId/fileName) on an expert review,
     * without requiring a full decision submit.
     */
    @Transactional
    public String updateAttachment(String expertIdentifier, String masterQnCode,
                                   String fileStoreId, String fileName) {
        if (masterQnCode == null || masterQnCode.isBlank()) {
            throw new CustomException("INVALID_INPUT", "Master question code is required.");
        }

        masterQuestionRepository.findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question not found with code: " + masterQnCode));

        ExpertReview review = expertReviewRepository
                .findByExpertIdentifierAndMasterQnCode(expertIdentifier, masterQnCode)
                .orElse(new ExpertReview());

        boolean isNew = review.getId() == null;
        if (isNew) {
            review.setMasterQnCode(masterQnCode);
            review.setExpertIdentifier(expertIdentifier);
        }

        review.setFileStoreId(fileStoreId);
        review.setFileName(fileName);
        review.setAuditDetails(AuditUtil.apply(review.getAuditDetails(), expertIdentifier));

        expertReviewRepository.save(review);
        return "Attachment updated successfully";
    }

    private String getExpertIdentifier(String expertEmail, String expertId) {
        if (expertId != null && !expertId.trim().isEmpty()) {
            return expertId;
        }
        if (expertEmail != null && !expertEmail.trim().isEmpty()) {
            return expertEmail;
        }
        throw new IllegalArgumentException("Either expertEmail or expertId must be provided");
    }

    private ExpertQuestionResponse createQuestionResponse(MasterQuestion q, boolean isAssigned) {
        ExpertQuestionResponse response = new ExpertQuestionResponse();
        response.setId(q.getId());
        response.setMasterQnCode(q.getMasterQnCode());
        response.setExamName(q.getExamName());
        response.setExamYear(q.getExamYear());
        response.setQuestionText(q.getQuestionText());
        response.setEnglishFileStoreId(q.getEnglishQnFileStoreId());
        response.setHindiFileStoreId(q.getHindiQnFileStoreId());
        response.setKeyAnswer(q.getKeyAnswer());
        response.setSetANum(q.getSetANo());
        response.setSubjectName(q.getSubject() != null ? q.getSubject().getName() : null);
        response.setIsAssignedToExpert(isAssigned);
        return response;
    }

    private ContestResponse mapToContestResponse(Contest contest) {
        ContestResponse response = new ContestResponse();
        response.setId(contest.getId());
        response.setMasterQnCode(contest.getMasterQnCode());
        response.setCandidateName(contest.getCandidateName());
        response.setCandidateEmail(contest.getCandidateEmail());
        response.setCandidateOption(contest.getCandidateOption());
        response.setReason(contest.getReason());
        //response.setSource(contest.getSource());
        //response.setAuthor(contest.getAuthor());
        response.setIsDraft(contest.getIsDraft());
        response.setStatus(contest.getStatus());
        response.setCreatedAt(contest.getAuditDetails().getCreatedAt());
        response.setSubmittedAt(contest.getSubmittedAt());

        List<ContestResponse.FileInfo> fileInfos = contest.getFiles().stream()
                .map(this::mapToFileInfo)
                .collect(Collectors.toList());
        response.setFiles(fileInfos);

        return response;
    }

    private ContestResponse.FileInfo mapToFileInfo(ContestFile contestFile) {
        ContestResponse.FileInfo fileInfo = new ContestResponse.FileInfo();
        fileInfo.setId(contestFile.getId());
        fileInfo.setFileName(contestFile.getFileName());
        fileInfo.setFileStoreId(contestFile.getFileStoreId());
        fileInfo.setFileSize(contestFile.getFileSize());
        fileInfo.setFileType(contestFile.getFileType());
        fileInfo.setAuthor(contestFile.getAuthor());
        fileInfo.setSource(contestFile.getSource());
        fileInfo.setPageNum(contestFile.getPageNum());
        fileInfo.setUploadedAt(contestFile.getUploadedAt());
        return fileInfo;
    }

    private ExpertReviewResponse mapToExpertReviewResponse(ExpertReview review) {
        ExpertReviewResponse response = new ExpertReviewResponse();
        response.setId(review.getId());
        response.setMasterQnCode(review.getMasterQnCode());
        response.setExpertName(review.getExpertName());
        response.setExpertEmail(review.getExpertEmail());
        response.setReviewText(review.getReviewText());
        response.setFileStoreId(review.getFileStoreId());
        response.setFileName(review.getFileName());
        response.setRecommendedDecision(review.getRecommendedDecision());
        response.setRecommendedOption(review.getRecommendedOption());
        response.setCreatedAt(review.getAuditDetails().getCreatedAt());
        return response;
    }


    @Autowired
    private TextSimilarityUtil similarityUtil;

    // Normalize helper
    private String normalize(String s) {
        if (s == null) return "";
        return s.trim().toLowerCase();
    }




public SimpleGroupedResponse getSimpleGroupedContestsByFirstSource(
        String expertId,
        String masterQnCode,
        String option) throws AccessDeniedException {

    boolean isAssigned = questionExpertMappingRepository
            .existsByExpertIdentifierAndMasterQnCode(expertId, masterQnCode);

    if (!isAssigned) {
        throw new AccessDeniedException(
                "You are not assigned to question: " + masterQnCode
        );
    }
    // Get the question (just for validation & ID)
    MasterQuestion question = masterQuestionRepository.findByMasterQnCode(masterQnCode)
            .orElseThrow(() -> new ResourceNotFoundException("Question not found"));

    // Get all submitted contests for this question
    List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode);

    // Filter by option
    contests = contests.stream()
            .filter(c -> option.equalsIgnoreCase(c.getCandidateOption()))
            .collect(Collectors.toList());

    // Group by fuzzy source + author + page (FIRST FILE ONLY)
    Map<String, List<Contest>> groups = new HashMap<>();
    Map<String, GroupKeyMetadata> groupKeyMetadata = new HashMap<>();
    CosineSimilarity cosineSimilarity = new CosineSimilarity();

    for (Contest contest : contests) {
        if (contest.getFiles().isEmpty()) {
            // Contests with no files get individual groups (will be marked ungrouped later)
            String uniqueKey = buildGroupId("NO_SOURCE", "N/A", 0) + "_" + contest.getId();
            groups.computeIfAbsent(uniqueKey, k -> new ArrayList<>()).add(contest);

            GroupKeyMetadata meta = groupKeyMetadata.computeIfAbsent(uniqueKey, k -> new GroupKeyMetadata());
            meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), "No Source", "N/A", 0);
        } else {
            // Use ONLY the first file for grouping
            ContestFile firstFile = contest.getFiles().get(0);

            String source = normalize(firstFile.getSource());
            String author = normalize(firstFile.getAuthor());
            Integer page = firstFile.getPageNum() != null ? firstFile.getPageNum() : 0;

            if (source != null && !source.isBlank()) {
                // Find existing group or create new one
                String groupKey = findOrCreateGroupKeyByConcatenation(
                        groups, groupKeyMetadata, source, author, page, defaultThreshold, contest, cosineSimilarity);

                groups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(contest);

                // Update metadata
                GroupKeyMetadata meta = groupKeyMetadata.computeIfAbsent(groupKey, k -> new GroupKeyMetadata());
                meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), source, author, page);
            } else {
                // Blank source gets individual group (will be marked ungrouped later)
                String uniqueKey = buildGroupId("NO_SOURCE", "N/A", 0) + "_" + contest.getId();
                groups.computeIfAbsent(uniqueKey, k -> new ArrayList<>()).add(contest);

                GroupKeyMetadata meta = groupKeyMetadata.computeIfAbsent(uniqueKey, k -> new GroupKeyMetadata());
                meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), "No Source", "N/A", 0);
            }
        }
    }

    // Build response and identify ungrouped contests (groups with only 1 contest)
    SimpleGroupedResponse response = new SimpleGroupedResponse();
    response.setTotalContests(contests.size());

    List<SimpleGroupedResponse.SimpleGroup> groupList = new ArrayList<>();
    List<Contest> ungroupedContests = new ArrayList<>();

    for (Map.Entry<String, List<Contest>> entry : groups.entrySet()) {
        String key = entry.getKey();
        List<Contest> rawList = entry.getValue();
        GroupKeyMetadata meta =groupKeyMetadata.get(key);   // or groupKeyMetadata

        // Deduplicate for counting & stats
        Set<Contest> uniqueContests = new LinkedHashSet<>(rawList);  // preserves insertion order
        int distinctCount = uniqueContests.size();

        if (distinctCount <= 1) {
            if (distinctCount == 1) {
                ungroupedContests.add(uniqueContests.iterator().next());
            }
            continue;
        }

        SimpleGroupedResponse.SimpleGroup g = new SimpleGroupedResponse.SimpleGroup();
        g.setGroupId(key);
        g.setDisplayName(meta != null ? meta.displayName : key);
        g.setContestCount(distinctCount);               // ← correct number

        // Use unique contests for accurate status counts
        Map<String, Long> statusCount = uniqueContests.stream()
                .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting()));
        g.setStatusCounts(statusCount);

        g.setLatestDate(meta != null ? meta.latestDate : null);

        groupList.add(g);
    }

    // Add ungrouped as a special group if there are any
    if (!ungroupedContests.isEmpty()) {
        SimpleGroupedResponse.SimpleGroup ungroupedGroup = new SimpleGroupedResponse.SimpleGroup();
        ungroupedGroup.setGroupId("_ungrouped_");
        ungroupedGroup.setDisplayName("Ungrouped");
        ungroupedGroup.setContestCount(ungroupedContests.size());

        Map<String, Long> ungroupedStatusCount = ungroupedContests.stream()
                .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting()));
        ungroupedGroup.setStatusCounts(ungroupedStatusCount);

        // Find latest date among ungrouped
//        LocalDateTime latestUngrouped = ungroupedContests.stream()
//                .map(Contest::getCreatedAt)
//                .filter(Objects::nonNull)
//                .max(LocalDateTime::compareTo)
//                .orElse(null);

        LocalDateTime latestUngrouped = ungroupedContests.stream()
                .map(c -> c.getAuditDetails().getCreatedAt())
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        ungroupedGroup.setLatestDate(latestUngrouped);

        groupList.add(ungroupedGroup);
    }

    response.setTotalGroups(groupList.size());
    response.setGroups(groupList);

    // Global status counts
    Map<String, Long> globalStatus = contests.stream()
            .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting()));
    response.setStatusCounts(globalStatus);

    return response;
}

    public List<ContestResponse> getContestsForGroup(String groupId, String masterQnCode) {
        // Handle ungrouped specially
        if ("_ungrouped_".equals(groupId)) {
            return getUngroupedContests(masterQnCode);
        }

        List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode);
        List<Contest> matchingContests = new ArrayList<>();
        CosineSimilarity cosineSimilarity = new CosineSimilarity();

        for (Contest contest : contests) {
            if (contest.getFiles().isEmpty()) {
                continue; // Skip, these go to ungrouped
            }

            ContestFile firstFile = contest.getFiles().get(0);
            String source = normalize(firstFile.getSource());
            String author = normalize(firstFile.getAuthor());
            Integer page = firstFile.getPageNum() != null ? firstFile.getPageNum() : 0;

            if (source == null || source.isBlank()) {
                continue; // Skip, these go to ungrouped
            }

            // Check if this contest's first file matches the groupId
            // Need to find which group this belongs to by similarity matching
            String computedGroupId = findMatchingGroupId(groupId, source, author, page, cosineSimilarity, defaultThreshold);

            if (computedGroupId != null && computedGroupId.equals(groupId)) {
                matchingContests.add(contest);
            }
        }

        return matchingContests.stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());
    }

    // Helper: Get ungrouped contests (single-contest groups)
    private List<ContestResponse> getUngroupedContests(String masterQnCode) {
        List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode);
        Map<String, List<Contest>> allGroups = computeAllGroupsSimple(contests,  defaultThreshold);

        List<Contest> ungroupedContests = new ArrayList<>();
        for (Map.Entry<String, List<Contest>> entry : allGroups.entrySet()) {
            if (entry.getValue().size() == 1) {
                ungroupedContests.addAll(entry.getValue());
            }
        }

        return ungroupedContests.stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());
    }

    // Helper: Compute all groups for internal use
    private Map<String, List<Contest>> computeAllGroupsSimple(List<Contest> contests, double threshold) {
        Map<String, List<Contest>> groups = new HashMap<>();
        Map<String, GroupKeyMetadata> metadata = new HashMap<>();
        CosineSimilarity cosineSimilarity = new CosineSimilarity();

        for (Contest contest : contests) {
            if (contest.getFiles().isEmpty()) {
                String uniqueKey = buildGroupId("NO_SOURCE", "N/A", 0) + "_" + contest.getId();
                groups.computeIfAbsent(uniqueKey, k -> new ArrayList<>()).add(contest);
            } else {
                ContestFile firstFile = contest.getFiles().get(0);
                String source = normalize(firstFile.getSource());
                String author = normalize(firstFile.getAuthor());
                Integer page = firstFile.getPageNum() != null ? firstFile.getPageNum() : 0;

                if (source != null && !source.isBlank()) {
                    String groupKey = findOrCreateGroupKeyByConcatenation(
                            groups, metadata, source, author, page, threshold, contest, cosineSimilarity);
                    groups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(contest);

                    GroupKeyMetadata meta = metadata.computeIfAbsent(groupKey, k -> new GroupKeyMetadata());
                    meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), source, author, page);
                } else {
                    String uniqueKey = buildGroupId("NO_SOURCE", "N/A", 0) + "_" + contest.getId();
                    groups.computeIfAbsent(uniqueKey, k -> new ArrayList<>()).add(contest);
                }
            }
        }

        return groups;
    }

    // Build group ID from concatenation of normalized source, author, and page
    private String buildGroupId(String source, String author, Integer page) {
        String normalizedSource = source != null ? source.trim().toUpperCase() : "UNKNOWN";
        String normalizedAuthor = author != null ? author.trim().toUpperCase() : "UNKNOWN";
        return normalizedSource + "__" + normalizedAuthor + "__" + page;
    }

    // Find or create group key based on similarity
    private String findOrCreateGroupKeyByConcatenation(
            Map<String, List<Contest>> groups,
            Map<String, GroupKeyMetadata> metadata,
            String source,
            String author,
            Integer page,
            double threshold,
            Contest contest,
            CosineSimilarity cosineSimilarity) {

        // Try to find an existing group with similar source/author/page
        for (Map.Entry<String, GroupKeyMetadata> entry : metadata.entrySet()) {
            GroupKeyMetadata meta = entry.getValue();


            if (!meta.pageNum.equals(page)) {
                continue;
            }


            double AUTHOR_WEIGHT = authorWeight;
            double SOURCE_WEIGHT = sourceWeight;

            double authorSimilarity = 0.0;
            if (author != null && meta.author != null) {
                authorSimilarity = cosineSimilarity.cosineSimilarity(
                        convertToCharSequenceMap(author),
                        convertToCharSequenceMap(meta.author)
                );
            }

            double sourceSimilarity = 0.0;
            if (source != null && meta.source != null) {
                sourceSimilarity = cosineSimilarity.cosineSimilarity(
                        convertToCharSequenceMap(source),
                        convertToCharSequenceMap(meta.source)
                );
            }

// --- Weighted final score ---
            double finalScore =
                    (authorSimilarity * AUTHOR_WEIGHT) +
                            (sourceSimilarity * SOURCE_WEIGHT);

            log.info("final score {}",finalScore);
            if (finalScore >= threshold) {
                return entry.getKey();
            }
        }

        // No match found, create new group with concatenated ID
        return buildGroupId(source, author, page);
    }

    // Find matching group ID for a given source/author/page
    private String findMatchingGroupId(
            String targetGroupId,
            String source,
            String author,
            Integer page,
            CosineSimilarity cosineSimilarity,
            double threshold) {

        // Direct match
        String directMatch = buildGroupId(source, author, page);
        if (directMatch.equals(targetGroupId)) {
            return targetGroupId;
        }

        // Parse the target group ID to get its components
        String[] parts = targetGroupId.split("__");
        if (parts.length != 3) {
            return null; // Invalid format
        }

        String targetSource = parts[0];
        String targetAuthor = parts[1];
        Integer targetPage;

        try {
            targetPage = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            return null;
        }

// --- Page check (STRICT, unchanged) ---
        if (!page.equals(targetPage)) {
            return null;
        }


        final double AUTHOR_WEIGHT = 0.4;
        final double SOURCE_WEIGHT = 0.6;

// --- Author similarity ---
        double authorSimilarity = 0.0;
        if (author != null && targetAuthor != null) {
            authorSimilarity = cosineSimilarity.cosineSimilarity(
                    convertToCharSequenceMap(author),
                    convertToCharSequenceMap(targetAuthor)
            );
        }

// --- Source similarity ---
        double sourceSimilarity = 0.0;
        if (source != null && targetSource != null) {
            sourceSimilarity = cosineSimilarity.cosineSimilarity(
                    convertToCharSequenceMap(source),
                    convertToCharSequenceMap(targetSource)
            );
        }

// --- Final weighted score ---
        double finalScore =
                (authorSimilarity * AUTHOR_WEIGHT) +
                        (sourceSimilarity * SOURCE_WEIGHT);

        if (finalScore >= threshold) {
            return targetGroupId;
        }

        return null;
    }

    // Convert string to character frequency map for cosine similarity
    private Map<CharSequence, Integer> convertToCharSequenceMap(String text) {
        Map<CharSequence, Integer> map = new HashMap<>();
        if (text == null || text.isEmpty()) {
            return map;
        }

        // Split into words/tokens
        String[] tokens = text.toLowerCase().split("\\s+");
        for (String token : tokens) {
            map.put(token, map.getOrDefault(token, 0) + 1);
        }
        return map;
    }

    // Metadata class for group tracking
    private static class GroupKeyMetadata {
        String source;
        String author;
        Integer pageNum;
        String displayName;
        LocalDateTime latestDate;

        void update(String status, LocalDateTime createdAt, String src, String auth, Integer page) {
            this.source = src;
            this.author = auth;
            this.pageNum = page;
            this.displayName = src + " (pg. " + page + ")";
            if (latestDate == null || (createdAt != null && createdAt.isAfter(latestDate))) {
                latestDate = createdAt;
            }
        }
    }



    public SimpleGroupedResponse getSimpleGroupedContests(
            String expertId,
            String masterQnCode,
            String option) throws AccessDeniedException {
        boolean isAssigned = questionExpertMappingRepository
                .existsByExpertIdentifierAndMasterQnCode(expertId, masterQnCode);

        if (!isAssigned) {
            throw new AccessDeniedException(
                    "You are not assigned to question: " + masterQnCode
            );
        }
        // Get the question (just for validation & ID)
        MasterQuestion question = masterQuestionRepository.findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));

        // Get all submitted contests for this question
        List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode);

        // Filter by option
        contests = contests.stream()
                .filter(c -> option.equalsIgnoreCase(c.getCandidateOption()))
                .collect(Collectors.toList());

        // Prepare grouping structures
        Map<String, List<Contest>> groups = new HashMap<>();
        Map<String, GroupKeyMetadata> metadata = new HashMap<>();
        CosineSimilarity cosineSimilarity = new CosineSimilarity();

        // Track which contests are in at least one "real" group (size >= 2)
        Set<Contest> contestsInRealGroups = new HashSet<>();

        for (Contest contest : contests) {
            boolean hasAnyValidFile = false;

            // Process each file independently → contest can belong to multiple groups
            for (ContestFile file : contest.getFiles()) {
                String source = normalize(file.getSource());
                String author = normalize(file.getAuthor());
                Integer page = file.getPageNum() != null ? file.getPageNum() : 0;
                log.info(("source = " + source));
                log.info(("author = " + author));
                if (source == null || source.isBlank()) {
                    continue;
                }

                hasAnyValidFile = true;

                // Find or create group key using fuzzy matching
                String groupKey = findOrCreateGroupKeyByConcatenation(
                        groups, metadata, source, author, page, defaultThreshold, contest, cosineSimilarity);
                log.info("group key *************{}", groupKey);
                // Add contest only if not already present in this group (by ID)
                List<Contest> groupList = groups.computeIfAbsent(groupKey, k -> new ArrayList<>());
                if (groupList.stream().noneMatch(c -> c.getId().equals(contest.getId()))) {
                    groupList.add(contest);
                }

                // Update metadata
                GroupKeyMetadata meta = metadata.computeIfAbsent(groupKey, k -> new GroupKeyMetadata());
                meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), source, author, page);
            }

            // If contest had NO valid files at all → treat as singleton
            if (!hasAnyValidFile) {
                String uniqueKey = "_no_files_" + contest.getId();
                List<Contest> groupList = groups.computeIfAbsent(uniqueKey, k -> new ArrayList<>());
                if (groupList.stream().noneMatch(c -> c.getId().equals(contest.getId()))) {
                    groupList.add(contest);
                }

                GroupKeyMetadata meta = metadata.computeIfAbsent(uniqueKey, k -> new GroupKeyMetadata());
                meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), "No Source", "Unknown", 0);
            }
        }

        // Build response
        SimpleGroupedResponse response = new SimpleGroupedResponse();
        response.setTotalContests(contests.size());

        List<SimpleGroupedResponse.SimpleGroup> groupList = new ArrayList<>();
        List<Contest> ungroupedContests = new ArrayList<>();

        // First pass: collect real groups and mark contests that belong to them
        for (Map.Entry<String, List<Contest>> entry : groups.entrySet()) {
            String key = entry.getKey();
            List<Contest> groupContests = entry.getValue();

            if (groupContests.size() >= 2) {
                // This is a real group → add it and mark all its contests
                SimpleGroupedResponse.SimpleGroup g = new SimpleGroupedResponse.SimpleGroup();
                g.setGroupId(key);
                GroupKeyMetadata meta = metadata.get(key);
                g.setDisplayName(meta != null ? meta.displayName : key);
                g.setContestCount(groupContests.size());

                Map<String, Long> statusCount = groupContests.stream()
                        .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting()));
                g.setStatusCounts(statusCount);

                g.setLatestDate(meta != null ? meta.latestDate : null);

                groupList.add(g);

                // Remember these contests are already grouped meaningfully
                contestsInRealGroups.addAll(groupContests);
            }
        }

        // Second pass: collect all singleton contests that are NOT in any real group
        for (Map.Entry<String, List<Contest>> entry : groups.entrySet()) {
            List<Contest> groupContests = entry.getValue();

            if (groupContests.size() == 1) {
                Contest singleContest = groupContests.get(0);
                // Only add to ungrouped if this contest doesn't belong to any real group
                if (!contestsInRealGroups.contains(singleContest)) {
                    ungroupedContests.add(singleContest);
                }
            }
        }

        // Add special "_ungrouped_" group if any
        if (!ungroupedContests.isEmpty()) {
            SimpleGroupedResponse.SimpleGroup ungroupedGroup = new SimpleGroupedResponse.SimpleGroup();
            ungroupedGroup.setGroupId("_ungrouped_");
            ungroupedGroup.setDisplayName("Ungrouped");
            ungroupedGroup.setContestCount(ungroupedContests.size());

            Map<String, Long> ungroupedStatusCount = ungroupedContests.stream()
                    .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting()));
            ungroupedGroup.setStatusCounts(ungroupedStatusCount);

//            LocalDateTime latestUngrouped = ungroupedContests.stream()
//                    .map(Contest::getCreatedAt)
//                    .filter(Objects::nonNull)
//                    .max(LocalDateTime::compareTo)
//                    .orElse(null);
            LocalDateTime latestUngrouped = ungroupedContests.stream()
                    .map(c -> c.getAuditDetails().getCreatedAt())
                    .filter(Objects::nonNull)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);

            ungroupedGroup.setLatestDate(latestUngrouped);

            groupList.add(ungroupedGroup);
        }

        response.setTotalGroups(groupList.size());
        response.setGroups(groupList);

        // Global status counts
        Map<String, Long> globalStatus = contests.stream()
                .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting()));
        response.setStatusCounts(globalStatus);

        return response;
    }


    public SimpleGroupedResponse getSimpleGroupedContestsByReason(
            String expertId,
            String masterQnCode,
            String option) throws AccessDeniedException {
        return getSimpleGroupedContestsByReason(expertId, masterQnCode, option, null);
    }

    public SimpleGroupedResponse getSimpleGroupedContestsByReason(
            String expertId,
            String masterQnCode,
            String option,
            List<String> roles) throws AccessDeniedException {

        validateAssignment(expertId, masterQnCode, roles);

        masterQuestionRepository.findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));

        // Get all submitted contests for this question and option
        List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode)
                .stream()
                .filter(c -> option.equalsIgnoreCase(c.getCandidateOption()))
                .collect(Collectors.toList());

        // Group by reason similarity
        Map<String, List<Contest>> groups = groupByReasonSimilarity(contests, defaultThreshold);

        // Build response
        return buildGroupedResponse(contests, groups);
    }

    /**
     * Groups contests by reason text similarity using cosine similarity
     */
    private Map<String, List<Contest>> groupByReasonSimilarity(
            List<Contest> contests,
            double threshold) {

        Map<String, List<Contest>> groups = new HashMap<>();
        Map<String, ReasonGroupMetadata> metadata = new HashMap<>();
        CosineSimilarity cosineSimilarity = new CosineSimilarity();

        for (Contest contest : contests) {
            String reason = normalizeReason(contest.getReason());

            if (reason.isEmpty()) {
                // Contests with no reason get individual groups
                String uniqueKey = "_no_reason_" + contest.getId();
                groups.computeIfAbsent(uniqueKey, k -> new ArrayList<>()).add(contest);
                continue;
            }

            // Try to find existing similar group
            String groupKey = findSimilarReasonGroup(
                    reason,
                    metadata,
                    cosineSimilarity,
                    threshold
            );

            if (groupKey == null) {
                // Create new group
                groupKey = "reason_" + metadata.size();
                ReasonGroupMetadata meta = new ReasonGroupMetadata();
                meta.representativeReason = reason;
                meta.reasonLength = reason.length();
                metadata.put(groupKey, meta);
            }

            groups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(contest);

            // Update metadata
            ReasonGroupMetadata meta = metadata.get(groupKey);
            meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt());
        }

        // Store metadata for later use
        reasonGroupMetadataCache.putAll(metadata);

        return groups;
    }

    /**
     * Normalizes reason text for comparison
     */
    private String normalizeReason(String reason) {
        if (reason == null) return "";

        return reason.trim()
                .toLowerCase()
                .replaceAll("\\s+", " ")  // Normalize whitespace
                .replaceAll("[^a-z0-9\\s]", "");  // Remove punctuation
    }

    /**
     * Finds an existing group with similar reason text
     */
    private String findSimilarReasonGroup(
            String reason,
            Map<String, ReasonGroupMetadata> metadata,
            CosineSimilarity cosineSimilarity,
            double threshold) {

        for (Map.Entry<String, ReasonGroupMetadata> entry : metadata.entrySet()) {
            String existingReason = entry.getValue().representativeReason;

            double similarity = calculateTextSimilarity(
                    reason,
                    existingReason,
                    cosineSimilarity
            );

            log.info("Similarity score: {}", similarity);
            if (similarity >= threshold) {
                return entry.getKey();
            }
        }

        return null;
    }

    /**
     * Calculates cosine similarity between two text strings
     */
    private double calculateTextSimilarity(
            String text1,
            String text2,
            CosineSimilarity cosineSimilarity) {

        if (text1.isEmpty() || text2.isEmpty()) {
            return 0.0;
        }

        Map<CharSequence, Integer> vec1 = convertToCharSequenceMap(text1);
        Map<CharSequence, Integer> vec2 = convertToCharSequenceMap(text2);

        return cosineSimilarity.cosineSimilarity(vec1, vec2);
    }

    /**
     * Builds the final grouped response
     */
    private SimpleGroupedResponse buildGroupedResponse(
            List<Contest> allContests,
            Map<String, List<Contest>> groups) {

        SimpleGroupedResponse response = new SimpleGroupedResponse();
        response.setTotalContests(allContests.size());

        List<SimpleGroupedResponse.SimpleGroup> groupList = new ArrayList<>();
        List<Contest> ungroupedContests = new ArrayList<>();

        for (Map.Entry<String, List<Contest>> entry : groups.entrySet()) {
            String key = entry.getKey();
            List<Contest> groupContests = entry.getValue();

            // Deduplicate
            Set<Contest> uniqueContests = new LinkedHashSet<>(groupContests);
            int distinctCount = uniqueContests.size();

            if (distinctCount <= 1) {
                if (distinctCount == 1) {
                    ungroupedContests.add(uniqueContests.iterator().next());
                }
                continue;
            }

            SimpleGroupedResponse.SimpleGroup g = new SimpleGroupedResponse.SimpleGroup();
            g.setGroupId(key);

            // Get representative reason from metadata
            ReasonGroupMetadata meta = reasonGroupMetadataCache.get(key);
            if (meta != null) {
                g.setDisplayName(truncateReason(meta.representativeReason, 100));
                g.setLatestDate(meta.latestDate);
            } else {
                g.setDisplayName("Group " + key);
            }

            g.setContestCount(distinctCount);

            Map<String, Long> statusCount = uniqueContests.stream()
                    .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting()));
            g.setStatusCounts(statusCount);

            groupList.add(g);
        }
        String key= String.valueOf(groups.size());
        // Add ungrouped if any
        if (!ungroupedContests.isEmpty()) {
            SimpleGroupedResponse.SimpleGroup ungroupedGroup = new SimpleGroupedResponse.SimpleGroup();
            ungroupedGroup.setGroupId("_ungrouped_");
            ungroupedGroup.setDisplayName("Group "+key);
            ungroupedGroup.setContestCount(ungroupedContests.size());

            Map<String, Long> ungroupedStatusCount = ungroupedContests.stream()
                    .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting()));
            ungroupedGroup.setStatusCounts(ungroupedStatusCount);

//            LocalDateTime latestUngrouped = ungroupedContests.stream()
//                    .map(Contest::getCreatedAt)
//                    .filter(Objects::nonNull)
//                    .max(LocalDateTime::compareTo)
//                    .orElse(null);

            LocalDateTime latestUngrouped = ungroupedContests.stream()
                    .map(c -> c.getAuditDetails().getCreatedAt())
                    .filter(Objects::nonNull)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);

            ungroupedGroup.setLatestDate(latestUngrouped);

            groupList.add(ungroupedGroup);
        }

        response.setTotalGroups(groupList.size());
        response.setGroups(groupList);

        // Global status counts
        Map<String, Long> globalStatus = allContests.stream()
                .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting()));
        response.setStatusCounts(globalStatus);

        return response;
    }

    /**
     * Truncates reason text for display
     */
    private String truncateReason(String reason, int maxLength) {
        if (reason.length() <= maxLength) {
            return reason;
        }
        return reason.substring(0, maxLength - 3) + "...";
    }

    // Metadata class for reason groups
    private static class ReasonGroupMetadata {
        String representativeReason;
        int reasonLength;
        LocalDateTime latestDate;

        void update(String status, LocalDateTime createdAt) {
            if (latestDate == null || (createdAt != null && createdAt.isAfter(latestDate))) {
                latestDate = createdAt;
            }
        }
    }

    // Cache for metadata (add as class field)
    private final Map<String, ReasonGroupMetadata> reasonGroupMetadataCache = new HashMap<>();

    /**
     * Get all contests belonging to a specific reason group
     */
    public List<ContestResponse> getContestsForReasonGroup(
            String  expertId,
            String groupId,
            String masterQnCode,
            String option) throws AccessDeniedException {
        return getContestsForReasonGroup(expertId, groupId, masterQnCode, option, null);
    }

    public List<ContestResponse> getContestsForReasonGroup(
            String expertId,
            String groupId,
            String masterQnCode,
            String option,
            List<String> roles) throws AccessDeniedException {

        validateAssignment(expertId, masterQnCode, roles);
        // Handle ungrouped specially
        if ("_ungrouped_".equals(groupId)) {
            return getUngroupedContestsByReason(masterQnCode, option);
        }

        // Get all contests for this question and option
        List<Contest> allContests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode)
                .stream()
                .filter(c -> option.equalsIgnoreCase(c.getCandidateOption()))
                .collect(Collectors.toList());

        // Rebuild groups to find matching contests
        Map<String, List<Contest>> groups = groupByReasonSimilarity(allContests, defaultThreshold);

        // Get contests for the requested group
        List<Contest> groupContests = groups.getOrDefault(groupId, new ArrayList<>());

        return groupContests.stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get ungrouped contests (single-contest groups) by reason
     */
    private List<ContestResponse> getUngroupedContestsByReason(
            String masterQnCode,
            String option) {

        List<Contest> allContests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode)
                .stream()
                .filter(c -> option.equalsIgnoreCase(c.getCandidateOption()))
                .collect(Collectors.toList());

        Map<String, List<Contest>> groups = groupByReasonSimilarity(allContests, defaultThreshold);

        List<Contest> ungroupedContests = new ArrayList<>();
        for (List<Contest> groupContests : groups.values()) {
            if (groupContests.size() == 1) {
                ungroupedContests.addAll(groupContests);
            }
        }

        return ungroupedContests.stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());
    }


    public List<ContestResponse> getContestsByOption(String expertId,String option, String masterQnCode) throws AccessDeniedException {
        return getContestsByOption(expertId, option, masterQnCode, null);
    }

    public List<ContestResponse> getContestsByOption(String expertId, String option, String masterQnCode, List<String> roles) throws AccessDeniedException {

        validateAssignment(expertId, masterQnCode, roles);

        if (option == null || option.trim().isEmpty()) {
            throw new IllegalArgumentException("Option cannot be null or empty when fetching by option");
        }

        // Use the already existing query method (case-insensitive)
        List<Contest> contests = contestRepository.findByMasterQnCodeAndOption(
                masterQnCode,
                option.trim()   // just in case of accidental spaces
        );

        // Convert to DTO
        return contests.stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());
    }


    /**
     * Returns all contests that belong to a group, considering **all files** (not just first file)
     */
    public List<ContestResponse> getContestsForGroupByAllSources(String expertId, String groupId, String masterQnCode) throws AccessDeniedException {

        boolean isAssigned = questionExpertMappingRepository
                .existsByExpertIdentifierAndMasterQnCode(expertId, masterQnCode);

        if (!isAssigned) {
            throw new AccessDeniedException(
                    "You are not assigned to question: " + masterQnCode
            );
        }


        List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode);
        List<Contest> matching = new ArrayList<>();

        CosineSimilarity cosine = new CosineSimilarity();
        double threshold = defaultThreshold;

        for (Contest contest : contests) {
            if (contest.getFiles() == null || contest.getFiles().isEmpty()) {
                continue;
            }

            // A contest belongs to the group if **at least one** of its files matches the group
            boolean belongsToGroup = false;

            for (ContestFile file : contest.getFiles()) {
                String source = normalize(file.getSource());
                String author = normalize(file.getAuthor());
                Integer page = file.getPageNum() != null ? file.getPageNum() : 0;

                if (source == null || source.isBlank()) {
                    continue;
                }

                String computedGroupId = findMatchingGroupId(
                        groupId,
                        source,
                        author,
                        page,
                        cosine,
                        threshold
                );

                if (computedGroupId != null && computedGroupId.equals(groupId)) {
                    belongsToGroup = true;
                    break;  // one matching file is enough
                }
            }

            if (belongsToGroup) {
                matching.add(contest);
            }
        }
        return matching.stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());
    }

    public List<ContestResponse> getUngroupedContestsByAllSources(String expertId, String masterQnCode) throws AccessDeniedException {

        boolean isAssigned = questionExpertMappingRepository
                .existsByExpertIdentifierAndMasterQnCode(expertId, masterQnCode);

        if (!isAssigned) {
            throw new AccessDeniedException(
                    "You are not assigned to question: " + masterQnCode
            );
        }
        List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode);

        // Re-run the same grouping logic used in getSimpleGroupedContests(...)
        Map<String, List<Contest>> groups = computeAllGroupsByAllFiles(contests, defaultThreshold);

        List<Contest> ungrouped = new ArrayList<>();

        for (Map.Entry<String, List<Contest>> entry : groups.entrySet()) {
            List<Contest> groupContests = entry.getValue();
            // In the all-sources version, singletons are either:
            // • real single-file singletons, or
            // • contests with no valid source/author files
            if (groupContests.size() == 1) {
                ungrouped.addAll(groupContests);
            }
        }

        return ungrouped.stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());
    }


    private Map<String, List<Contest>> computeAllGroupsByAllFiles(
            List<Contest> contests,
            double threshold) {

        Map<String, List<Contest>> groups = new HashMap<>();
        Map<String, GroupKeyMetadata> metadata = new HashMap<>();
        CosineSimilarity cosineSimilarity = new CosineSimilarity();

        for (Contest contest : contests) {
            boolean hasAnyValidFile = false;

            for (ContestFile file : contest.getFiles()) {
                String source = normalize(file.getSource());
                String author = normalize(file.getAuthor());
                Integer page = file.getPageNum() != null ? file.getPageNum() : 0;

                if (source == null || source.isBlank()) {
                    continue;
                }

                hasAnyValidFile = true;

                String groupKey = findOrCreateGroupKeyByConcatenation(
                        groups, metadata, source, author, page,
                        threshold, contest, cosineSimilarity);

                List<Contest> groupList = groups.computeIfAbsent(groupKey, k -> new ArrayList<>());
                // Avoid duplicate addition of same contest to same group
                if (groupList.stream().noneMatch(c -> c.getId().equals(contest.getId()))) {
                    groupList.add(contest);
                }

                GroupKeyMetadata meta = metadata.computeIfAbsent(groupKey, k -> new GroupKeyMetadata());
                meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), source, author, page);
            }

            // Contest with no valid source/author files at all → singleton
            if (!hasAnyValidFile) {
                String uniqueKey = "_no_valid_source_" + contest.getId();
                List<Contest> list = groups.computeIfAbsent(uniqueKey, k -> new ArrayList<>());
                if (list.stream().noneMatch(c -> c.getId().equals(contest.getId()))) {
                    list.add(contest);
                }
                GroupKeyMetadata meta = metadata.computeIfAbsent(uniqueKey, k -> new GroupKeyMetadata());
                meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), "No Source", "N/A", 0);
            }
        }

        return groups;
    }



    /**
     * Groups by all files, but assigns each contest to AT MOST ONE group
     * (first match wins → no duplicates across groups)
     */
    public SimpleGroupedResponse getSimpleGroupedContestsAllSourcesNoDup(
            String expertId,
            String masterQnCode, String option) throws AccessDeniedException {
        return getSimpleGroupedContestsAllSourcesNoDup(expertId, masterQnCode, option, null);
    }

    public SimpleGroupedResponse getSimpleGroupedContestsAllSourcesNoDup(
            String expertId,
            String masterQnCode, String option, List<String> roles) throws AccessDeniedException {

        validateAssignment(expertId, masterQnCode, roles);

        MasterQuestion question = masterQuestionRepository.findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));

        List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode);
        contests = contests.stream()
                .filter(c -> option.equalsIgnoreCase(c.getCandidateOption()))
                .collect(Collectors.toList());

        Map<String, List<Contest>> groups = new LinkedHashMap<>(); // preserve insertion order
        Map<String, GroupKeyMetadata> metadata = new HashMap<>();
        CosineSimilarity cosine = new CosineSimilarity();

        // Keep track of which contests are already assigned
        Set<Long> assignedContestIds = new HashSet<>();

        for (Contest contest : contests) {
            Long contestId = contest.getId();
            if (assignedContestIds.contains(contestId)) {
                continue; // already in some group → skip
            }

            boolean placed = false;

            for (ContestFile file : contest.getFiles()) {
                String source = normalize(file.getSource());
                String author = normalize(file.getAuthor());
                Integer page = file.getPageNum() != null ? file.getPageNum() : 0;

                if (source == null || source.isBlank()) {
                    continue;
                }

                String groupKey = findOrCreateGroupKeyByConcatenation(
                        groups, metadata, source, author, page,
                        defaultThreshold, contest, cosine);

                // Add only if not already assigned anywhere
                if (!assignedContestIds.contains(contestId)) {
                    groups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(contest);
                    assignedContestIds.add(contestId);
                    placed = true;

                    // Update metadata
                    GroupKeyMetadata meta = metadata.computeIfAbsent(groupKey, k -> new GroupKeyMetadata());
                    meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), source, author, page);

                    break; // first match wins → stop checking other files
                }
            }

            // If no valid file placed it → singleton (will be collected as ungrouped later)
            if (!placed) {
                String key = "_singleton_" + contestId;
                groups.computeIfAbsent(key, k -> new ArrayList<>()).add(contest);
                assignedContestIds.add(contestId);

                GroupKeyMetadata meta = metadata.computeIfAbsent(key, k -> new GroupKeyMetadata());
                meta.update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), "No Source", "N/A", 0);
            }
        }

        // Build response (same logic as before, but now no overlaps)
        SimpleGroupedResponse response = new SimpleGroupedResponse();
        response.setTotalContests(contests.size());

        List<SimpleGroupedResponse.SimpleGroup> groupList = new ArrayList<>();
        List<Contest> ungrouped = new ArrayList<>();

        for (Map.Entry<String, List<Contest>> entry : groups.entrySet()) {
            String key = entry.getKey();
            List<Contest> groupContests = entry.getValue();

            if (groupContests.size() >= 2) {
                SimpleGroupedResponse.SimpleGroup g = new SimpleGroupedResponse.SimpleGroup();
                g.setGroupId(key);
                GroupKeyMetadata meta = metadata.get(key);
                g.setDisplayName(meta != null ? meta.displayName : key);
                g.setContestCount(groupContests.size());
                g.setStatusCounts(groupContests.stream()
                        .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting())));
                g.setLatestDate(meta != null ? meta.latestDate : null);
                groupList.add(g);
            } else if (groupContests.size() == 1) {
                ungrouped.add(groupContests.get(0));
            }
        }

        // Ungrouped pseudo-group
        if (!ungrouped.isEmpty()) {
            SimpleGroupedResponse.SimpleGroup ug = new SimpleGroupedResponse.SimpleGroup();
            ug.setGroupId("_ungrouped_");
            ug.setDisplayName("Others");
            ug.setContestCount(ungrouped.size());
            ug.setStatusCounts(ungrouped.stream()
                    .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting())));
//            ug.setLatestDate(ungrouped.stream()
//                    .map(Contest::getCreatedAt)
//                    .filter(Objects::nonNull)
//                    .max(LocalDateTime::compareTo)
//                    .orElse(null));

            ug.setLatestDate(
                    ungrouped.stream()
                            .map(Contest::getAuditDetails)
                            .filter(Objects::nonNull)
                            .map(AuditDetails::getCreatedAt)
                            .filter(Objects::nonNull)
                            .max(LocalDateTime::compareTo)
                            .orElse(null)
            );

            groupList.add(ug);
        }

        response.setTotalGroups(groupList.size());
        response.setGroups(groupList);
        response.setStatusCounts(contests.stream()
                .collect(Collectors.groupingBy(Contest::getStatus, Collectors.counting())));

        return response;
    }

    public List<ContestResponse> getContestsForGroupAllSourcesNoDup(String expertId,String groupId, String masterQnCode ,String option) throws AccessDeniedException {
        return getContestsForGroupAllSourcesNoDup(expertId, groupId, masterQnCode, option, null);
    }

    public List<ContestResponse> getContestsForGroupAllSourcesNoDup(String expertId, String groupId, String masterQnCode, String option, List<String> roles) throws AccessDeniedException {
        if ("_ungrouped_".equals(groupId)) {
            return getUngroupedContestsAllSourcesNoDup(expertId, masterQnCode, option, roles);
        }

        List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode);
        contests = contests.stream()
                .filter(c -> option.equalsIgnoreCase(c.getCandidateOption()))
                .collect(Collectors.toList());
        List<Contest> matching = new ArrayList<>();

        // Re-run the same deterministic grouping to find which contests landed in this groupId
        Map<String, List<Contest>> groups = computeGroupsNoDup(contests, defaultThreshold);

        List<Contest> group = groups.getOrDefault(groupId, Collections.emptyList());

        return group.stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());
    }

    public List<ContestResponse> getUngroupedContestsAllSourcesNoDup(String expertId, String masterQnCode ,String option) throws AccessDeniedException {
        return getUngroupedContestsAllSourcesNoDup(expertId, masterQnCode, option, null);
    }

    public List<ContestResponse> getUngroupedContestsAllSourcesNoDup(String expertId, String masterQnCode, String option, List<String> roles) throws AccessDeniedException {
        validateAssignment(expertId, masterQnCode, roles);
        List<Contest> contests = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode);

        contests = contests.stream()
                .filter(c -> option.equalsIgnoreCase(c.getCandidateOption()))
                .collect(Collectors.toList());

        Map<String, List<Contest>> groups = computeGroupsNoDup(contests, defaultThreshold);

        List<Contest> ungrouped = new ArrayList<>();
        for (List<Contest> list : groups.values()) {
            if (list.size() == 1) {
                ungrouped.addAll(list);
            }
        }

        return ungrouped.stream()
                .map(this::mapToContestResponse)
                .collect(Collectors.toList());
    }

    /**
     * Helper: same logic as grouping, but returns raw groups map
     */
    private Map<String, List<Contest>> computeGroupsNoDup(List<Contest> contests, double threshold) {
        Map<String, List<Contest>> groups = new LinkedHashMap<>();
        Map<String, GroupKeyMetadata> metadata = new HashMap<>();
        CosineSimilarity cosine = new CosineSimilarity();
        Set<Long> assigned = new HashSet<>();

        for (Contest contest : contests) {
            Long id = contest.getId();
            if (assigned.contains(id)) continue;

            boolean placed = false;
            for (ContestFile file : contest.getFiles()) {
                String source = normalize(file.getSource());
                String author = normalize(file.getAuthor());
                Integer page = file.getPageNum() != null ? file.getPageNum() : 0;

                if (source == null || source.isBlank()) continue;

                String groupKey = findOrCreateGroupKeyByConcatenation(
                        groups, metadata, source, author, page, threshold, contest, cosine);

                if (!assigned.contains(id)) {
                    groups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(contest);
                    assigned.add(id);
                    placed = true;
                    metadata.computeIfAbsent(groupKey, k -> new GroupKeyMetadata())
                            .update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), source, author, page);
                    break;
                }
            }

            if (!placed) {
                String key = "_singleton_" + id;
                groups.computeIfAbsent(key, k -> new ArrayList<>()).add(contest);
                assigned.add(id);
                metadata.computeIfAbsent(key, k -> new GroupKeyMetadata())
                        .update(contest.getStatus(), contest.getAuditDetails().getCreatedAt(), "No Source", "N/A", 0);
            }
        }
        return groups;
    }

}