package com.examcontest.qpc.service;

import com.examcontest.qpc.dto.request.GetContestDetailsRequest;
import com.examcontest.qpc.dto.request.ResolveRequest;
import com.examcontest.qpc.dto.response.*;
import com.examcontest.qpc.entity.Contest;
import com.examcontest.qpc.entity.ContestFile;
import com.examcontest.qpc.entity.ExamData;
import com.examcontest.qpc.entity.ExpertReview;
import com.examcontest.qpc.entity.MasterQuestion;
import com.examcontest.qpc.entity.Resolution;
import com.examcontest.qpc.exception.CustomException;
import com.examcontest.qpc.exception.DuplicateDraftContestException;
import com.examcontest.qpc.exception.InvalidContestStateException;
import com.examcontest.qpc.exception.ResourceNotFoundException;
import com.examcontest.qpc.repository.*;
import com.examcontest.qpc.utils.AuditUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ApproverService {

    @Value("${review.text.allowed.pattern}")
    private String allowedTextPattern;

    @Value("${review.text.allowed.description}")
    private String allowedTextDescription;

    private final ContestRepository contestRepository;
    private final ExpertReviewRepository expertReviewRepository;
    private final MasterQuestionRepository masterQuestionRepository;
    private final ResolutionRepository resolutionRepository;
    private final QuestionApproverMappingRepository questionApproverMappingRepository;
    private final QuestionExpertMappingRepository questionExpertMappingRepository;


    public List<ApproverQuestionResponse> getAllQuestionsWithResolutionStatus() {
        List<MasterQuestion> questions = masterQuestionRepository.findAll();

        List<String> resolvedQnCodes = resolutionRepository.findAll()
                .stream()
                .map(Resolution::getMasterQnCode)
                .collect(Collectors.toList());

        List<ApproverQuestionResponse> responses = questions.stream()
                .map(question -> {
                    ApproverQuestionResponse resp = new ApproverQuestionResponse();

                    resp.setId(question.getId());
                    resp.setMasterQnCode(question.getMasterQnCode());
                    resp.setExamName(question.getExamName());
                    resp.setExamYear(question.getExamYear());
                    resp.setSetANum(question.getSetANo());
                    resp.setQuestionText(question.getQuestionText());
                    resp.setKeyAnswer(question.getKeyAnswer());
                    resp.setSubjectName(question.getSubject() != null ? question.getSubject().getName() : null);

                    long contestCnt = contestRepository.countSubmittedContestsByMasterQnCode(question.getMasterQnCode());
                    resp.setContestCount(contestCnt);

                    long reviewCnt = expertReviewRepository.countByMasterQnCode(question.getMasterQnCode());
                    resp.setExpertReviewCount(reviewCnt);

                    resp.setIsResolved(resolvedQnCodes.contains(question.getMasterQnCode()));

                    return resp;
                })
                .collect(Collectors.toList());

        // Sort by masterQnCode ascending
        responses.sort((a, b) -> a.getMasterQnCode().compareTo(b.getMasterQnCode()));

        return responses;
    }


    public List<ContestGroupResponse> getAllContests() {
        List<Contest> allContests = contestRepository.findByIsDraftFalse();
        List<ExpertReview> allReviews = expertReviewRepository.findAll();

        Map<String, List<Contest>> contestsByCode = allContests.stream()
                .collect(Collectors.groupingBy(Contest::getMasterQnCode));

        Map<String, List<ExpertReview>> reviewsByCode = allReviews.stream()
                .collect(Collectors.groupingBy(ExpertReview::getMasterQnCode));

        List<String> masterQnCodes = new ArrayList<>();
        masterQnCodes.addAll(contestsByCode.keySet());
        reviewsByCode.keySet().forEach(code -> {
            if (!masterQnCodes.contains(code)) {
                masterQnCodes.add(code);
            }
        });

        List<ContestGroupResponse> responses = new ArrayList<>();

        for (String masterQnCode : masterQnCodes) {
            MasterQuestion question = masterQuestionRepository.findByMasterQnCode(masterQnCode)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Question not found with code: " + masterQnCode
                    ));

            List<Contest> contests = contestsByCode.getOrDefault(masterQnCode, new ArrayList<>());
            List<ExpertReview> reviews = reviewsByCode.getOrDefault(masterQnCode, new ArrayList<>());

            ContestGroupResponse response = new ContestGroupResponse();
            response.setMasterQnCode(masterQnCode);
            response.setExamName(question.getExamName());
            response.setExamYear(question.getExamYear());
            response.setQuestionText(question.getQuestionText());
            response.setCurrentKeyAnswer(question.getKeyAnswer());
            response.setSetANo(question.getSetANo());
            response.setSetBNo(question.getSetBNo());
            response.setSetCNo(question.getSetCNo());
            response.setSetDNo(question.getSetDNo());
            response.setTotalContests((long) contests.size());
            response.setTotalExpertReviews((long) reviews.size());

            List<ContestResponse> contestResponses = contests.stream()
                    .map(this::mapToContestResponse)
                    .collect(Collectors.toList());
            response.setContests(contestResponses);

            List<ExpertReviewDetailResponse> reviewDetails = reviews.stream()
                    .map(this::mapToExpertReviewDetail)
                    .collect(Collectors.toList());
            response.setExpertReviews(reviewDetails);

            responses.add(response);
        }

        return responses;
    }

    @Transactional
    public String resolveContest(String approverId,ResolveRequest request) {
        MasterQuestion question = masterQuestionRepository.findByMasterQnCode(request.getMasterQnCode())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question not found with code: " + request.getMasterQnCode()
                ));

        // Check all assigned experts have submitted their opinion (not just uploaded attachment)
        int assignedExpertCount = questionExpertMappingRepository.countByMasterQnCode(request.getMasterQnCode());
        long submittedReviewCount = expertReviewRepository.countByMasterQnCodeAndRecommendedDecisionIsNotNull(request.getMasterQnCode());
        if (assignedExpertCount > 0 && submittedReviewCount < assignedExpertCount) {
            throw new CustomException("EXPERTS_PENDING",
                    "All assigned experts must submit their opinion before approver can finalize. "
                            + submittedReviewCount + " of " + assignedExpertCount + " experts have submitted.");
        }

        List<Contest> contests = contestRepository.findByMasterQnCodeAndStatus(
                request.getMasterQnCode(),
                "SUBMITTED"
        );

//        if (contests.isEmpty()) {
//            throw new ResourceNotFoundException(
//                    "No pending contests found for question code: " + request.getMasterQnCode()
//            );
//        }

        for (Contest contest : contests) {
            contest.setStatus("RESOLVED");
            contest.setResolvedAt(LocalDateTime.now());
            contest.setAuditDetails(AuditUtil.apply(contest.getAuditDetails(),approverId));
            contestRepository.save(contest);
        }

        List<ExpertReview> reviews = expertReviewRepository.findByMasterQnCode(
                request.getMasterQnCode()
        );

        Resolution resolution = resolutionRepository
                .findByMasterQnCode(request.getMasterQnCode())
                .orElse(new Resolution());
        resolution.setApproverId(approverId);
        resolution.setMasterQnCode(request.getMasterQnCode());

        String reviewText = request.getReviewText() != null ? request.getReviewText().trim() : "";
        if (reviewText.isEmpty()) {
            throw new InvalidContestStateException("Please provide remarks before submitting.");
        }
        if (!reviewText.matches(allowedTextPattern)) {
            throw new InvalidContestStateException(allowedTextDescription);
        }
        resolution.setReviewText(reviewText);
        resolution.setRecommendedOption(request.getRecommendedOption());
        resolution.setRecommendedDecision(request.getRecommendedDecision());
        resolution.setDeclaration(request.getDeclaration());
//        resolution.setStatus(request.getStatus());
//        resolution.setRemarks(request.getRemarks());
        resolution.setApproverOption(request.getRecommendedOption());
        resolution.setTotalContestsResolved(contests.size());
        // fileStoreId and fileName are managed separately via /updateAttachment
        resolution.setTotalReviewsResolved(reviews.size());
        resolution.setAuditDetails(AuditUtil.apply(resolution.getAuditDetails(),approverId));

        resolutionRepository.save(resolution);

        // Update master_questions with approver's final decision
        question.setRecommendedOption(request.getRecommendedOption());
        question.setRecommendedDecision(request.getRecommendedDecision());
        question.setIsFinalized(true);
        masterQuestionRepository.save(question);

        return String.format(
                "Successfully resolved %d contest(s) and %d expert review(s) for question code: %s",
                contests.size(),
                reviews.size(),
                request.getMasterQnCode()
        );
    }

    /**
     * Update only the attachment (fileStoreId/fileName) on a resolution,
     * without requiring a full decision submit.
     */
    @Transactional
    public String updateAttachment(String approverId, String masterQnCode,
                                   String fileStoreId, String fileName) {
        if (masterQnCode == null || masterQnCode.isBlank()) {
            throw new CustomException("INVALID_INPUT", "Master question code is required.");
        }

        masterQuestionRepository.findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question not found with code: " + masterQnCode));

        Resolution resolution = resolutionRepository
                .findByMasterQnCode(masterQnCode)
                .orElse(new Resolution());

        boolean isNew = resolution.getId() == null;
        if (isNew) {
            resolution.setMasterQnCode(masterQnCode);
            resolution.setApproverId(approverId);
        }

        resolution.setFileStoreId(fileStoreId);
        resolution.setFileName(fileName);
        resolution.setAuditDetails(AuditUtil.apply(resolution.getAuditDetails(), approverId));

        resolutionRepository.save(resolution);
        return "Attachment updated successfully";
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
       // response.setAuthor(contest.getAuthor());
        response.setIsDraft(contest.getIsDraft());
        response.setStatus(contest.getStatus());
        response.setCreatedAt(contest.getAuditDetails().getCreatedAt());
        response.setSubmittedAt(contest.getSubmittedAt());

        // Map the list of ContestFile entities to ContestResponse.FileInfo DTOs
        List<ContestResponse.FileInfo> fileInfos = contest.getFiles().stream()
                .map(this::mapToFileInfo)
                .collect(Collectors.toList());
        response.setFiles(fileInfos); // Set the list of FileInfo objects

        return response;
    }

    private ContestResponse.FileInfo mapToFileInfo(ContestFile contestFile) {
        ContestResponse.FileInfo fileInfo = new ContestResponse.FileInfo();
        fileInfo.setId(contestFile.getId());
        fileInfo.setSource(contestFile.getSource());
        fileInfo.setAuthor(contestFile.getAuthor());
        fileInfo.setPageNum(contestFile.getPageNum());
        fileInfo.setFileName(contestFile.getFileName());
        fileInfo.setFileStoreId(contestFile.getFileStoreId());
        fileInfo.setFileSize(contestFile.getFileSize());
        fileInfo.setFileType(contestFile.getFileType());
        fileInfo.setUploadedAt(contestFile.getUploadedAt());
        return fileInfo;
    }

    private ExpertReviewDetailResponse mapToExpertReviewDetail(ExpertReview review) {
        ExpertReviewDetailResponse response = new ExpertReviewDetailResponse();
        response.setId(review.getId());
        response.setMasterQnCode(review.getMasterQnCode());
        response.setExpertId(review.getExpertIdentifier());
        response.setReviewText(review.getReviewText());
        response.setRecommendedOption(review.getRecommendedOption());
        response.setCreatedAt(review.getAuditDetails().getCreatedAt());
        return response;
    }

    public ContestDetailResponse getContestDetails(String masterQnCode , GetContestDetailsRequest request) {
        // 1. Validate question exists
        MasterQuestion question = masterQuestionRepository.findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question not found with code: " + masterQnCode));

        Sort.Direction dir = "ASC".equalsIgnoreCase(request.getSortDir())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

//        String effectiveSortBy = StringUtils.hasText(request.getSortBy())
//                ? request.getSortBy()
//                : "createdAt";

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

        Sort sort = Sort.by(dir, effectiveSortBy);
        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), sort);

        Slice<Contest> slice = contestRepository.findByMasterQnCodeAndIsDraftFalse(masterQnCode, pageable);
        List<ContestResponse> contestResponses = slice.getContent().stream()
                .map(this::mapToContestResponse)
                .toList();
//        // 2. Get all submitted (non-draft) contests, newest first
//        List<Contest> contests = contestRepository
//                .findByMasterQnCodeAndIsDraftFalseOrderByCreatedAtDesc(masterQnCode);
//
//        List<ContestResponse> contestResponses = contests.stream()
//                .map(this::mapToContestResponse)
//                .collect(Collectors.toList());

        // 3. Get ALL expert reviews for this question
        List<ExpertReview> reviews = expertReviewRepository.findByMasterQnCode(masterQnCode);

        List<ExpertReviewDetailResponse> reviewResponses = reviews.stream()
                .map(this::mapToExpertReviewDetail)
                .collect(Collectors.toList());

        long totalContests = contestRepository.countByMasterQnCodeAndIsDraftFalse(masterQnCode);
        Map<String, Long> optionCounts = new HashMap<>(Map.of("A", 0L, "B", 0L, "C", 0L, "D", 0L, "N", 0L));

        contestRepository.findOptionDistribution(masterQnCode).forEach(row -> {
            String opt = (String) row[0];
            Long cnt = (Long) row[1];
            if ("ABCDN".contains(opt)) {
                optionCounts.merge(opt, cnt, Long::sum);
            } else {
                optionCounts.merge("N", cnt, Long::sum);
            }
        });

        // 7. Resolution (unchanged logic)
        Resolution resolution = resolutionRepository.findByMasterQnCode(masterQnCode).orElse(null);

        ContestDetailResponse.ResolutionDetailResponse resDetail = null;
        boolean resolved = resolution != null;

        if (resolved) {
            resDetail = new ContestDetailResponse.ResolutionDetailResponse();
            resDetail.setStatus(resolution.getStatus());
            resDetail.setApproverOption(resolution.getApproverOption());
            resDetail.setRemarks(resolution.getRemarks());
            resDetail.setReviewText(resolution.getReviewText());
            resDetail.setRecommendedOption(resolution.getRecommendedOption());
            resDetail.setRecommendedDecision(resolution.getRecommendedDecision());
            resDetail.setTotalContestsResolved(resolution.getTotalContestsResolved());
            resDetail.setTotalReviewsResolved(resolution.getTotalReviewsResolved());
            resDetail.setFileStoreId(resolution.getFileStoreId());
            resDetail.setFileName(resolution.getFileName());

            // resolvedAt logic – adjust as needed
//            LocalDateTime resolvedAt = contests.isEmpty() ? null :
//                    slice.getContent().stream()
//                            .filter(c -> c.getResolvedAt() != null)
//                            .map(Contest::getResolvedAt)
//                            .max(LocalDateTime::compareTo)
//                            .orElse(null);
//
//            resDetail.setResolvedAt(resolvedAt);
        }

        // 8. Build response
        ContestDetailResponse response = new ContestDetailResponse();
        response.setMasterQnCode(masterQnCode);
        response.setQuestionText(question.getQuestionText());
        response.setEnglishQnFileStoreId(question.getEnglishQnFileStoreId());
        response.setEnglishQnFileName(question.getEnglishQnFileName());
        response.setHindiQnFileStoreId(question.getHindiQnFileStoreId());
        response.setHindiQnFileName(question.getHindiQnFileName());
        response.setExamName(question.getExamName());
        response.setExamYear(question.getExamYear());
        response.setSubject(question.getSubject().getName());
        response.setCurrentKeyAnswer(question.getKeyAnswer());

        response.setContests(contestResponses);
        response.setCandidateOptionCounts(optionCounts);
        response.setExpertReviews(reviewResponses);
        response.setResolved(resolved);
        response.setResolution(resDetail);

        // Pagination metadata
        response.setPage(request.getPage());
        response.setSize(request.getSize());
        response.setTotalContests(totalContests);
        response.setHasNext(slice.hasNext());
        response.setHasPrevious(slice.hasPrevious());

        return response;
    }



    public List<ApproverQuestionResponse> getAssignedQuestionsForApprover(String approverUuid) {

        // 1. Get assigned question codes (1 query)
        List<String> assignedQnCodes = questionApproverMappingRepository
                .findMasterQnCodesByApproverId(String.valueOf(UUID.fromString(approverUuid)));

        if (assignedQnCodes.isEmpty()) return Collections.emptyList();

        // 2. Bulk fetch questions with subject + examData via JOIN FETCH — no lazy N+1 (1 query)
        List<MasterQuestion> questions = masterQuestionRepository
                .findAllWithSubjectAndExamDataByMasterQnCodeIn(assignedQnCodes);

        // 3. Bulk contest counts — single GROUP BY query (1 query)
        Map<String, Long> contestCountMap = contestRepository
                .countSubmittedContestsByMasterQnCodes(assignedQnCodes)
                .stream()
                .collect(Collectors.toMap(row -> (String) row[0], row -> (Long) row[1]));

        // 4. Bulk expert review counts (1 query)
        Map<String, Long> expertReviewCountMap = expertReviewRepository
                .countByMasterQnCodeIn(assignedQnCodes)
                .stream()
                .collect(Collectors.toMap(row -> (String) row[0], row -> (Long) row[1]));

        // 5. Bulk fetch resolutions (1 query)
        Map<String, Resolution> resolutionMap = resolutionRepository
                .findByMasterQnCodeIn(assignedQnCodes)
                .stream()
                .collect(Collectors.toMap(Resolution::getMasterQnCode, r -> r, (r1, r2) -> r1));

        List<ApproverQuestionResponse> responses = new ArrayList<>();

        for (MasterQuestion q : questions) {
            // Skip all questions belonging to an exam whose expert review is COMPLETED
            ExamData examData = q.getSubject() != null ? q.getSubject().getExamData() : null;
            if (examData != null && "COMPLETED".equals(examData.getExpertReviewStatus())) {
                continue;
            }

            String code = q.getMasterQnCode();
            ApproverQuestionResponse r = new ApproverQuestionResponse();
            r.setId(q.getId());
            r.setMasterQnCode(code);
            r.setExamName(q.getExamName());
            r.setExamYear(q.getExamYear());
            r.setSetANum(q.getSetANo());
            r.setQuestionText(q.getQuestionText());
            r.setEnglishFileStoreId(q.getEnglishQnFileStoreId());
            r.setEnglishFileName(q.getEnglishQnFileName());
            r.setHindiFileName(q.getHindiQnFileName());
            r.setHindiFileStoreId(q.getHindiQnFileStoreId());
            r.setKeyAnswer(q.getKeyAnswer());
            r.setSubjectName(q.getSubject() != null ? q.getSubject().getName() : null);
            r.setContestCount(contestCountMap.getOrDefault(code, 0L));
            r.setExpertReviewCount(expertReviewCountMap.getOrDefault(code, 0L));

            Resolution res = resolutionMap.get(code);
            if (res != null) {
                r.setIsResolved(true);
                r.setResolutionStatus(res.getStatus());
                r.setApproverOption(res.getApproverOption());
                r.setRemarks(res.getRemarks());
                r.setResolvedAt(res.getResolvedAt());
                r.setApproverName(res.getApproverName());
                r.setFileStoreId(res.getFileStoreId());
                r.setFileName(res.getFileName());
            } else {
                r.setIsResolved(false);
            }

            responses.add(r);
        }

        responses.sort((a, b) -> Long.compare(b.getContestCount(), a.getContestCount()));
        return responses;
    }
}