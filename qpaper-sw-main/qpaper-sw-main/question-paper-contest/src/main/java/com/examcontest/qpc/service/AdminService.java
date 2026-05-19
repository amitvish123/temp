
package com.examcontest.qpc.service;

import com.examcontest.qpc.dto.gatewayDto.User;
import com.examcontest.qpc.dto.request.*;
import com.examcontest.qpc.dto.response.*;
import com.examcontest.qpc.entity.*;
import com.examcontest.qpc.exception.CustomException;
import com.examcontest.qpc.exception.ResourceNotFoundException;
import com.examcontest.qpc.exception.ValidationNumberOfExperts;
import com.examcontest.qpc.repository.*;
import com.examcontest.qpc.utils.AuditUtil;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.xmlbeans.impl.xb.xsdschema.Attribute;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;


import java.nio.file.AccessDeniedException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    private final MasterQuestionRepository masterQuestionRepository;
    private final ApproverRepository approverRepository;
    private final SubjectRepository subjectRepository;
    private final QuestionExpertMappingRepository questionExpertMappingRepository;
    private final ContestRepository contestRepository;
    private final ExpertReviewRepository expertReviewRepository;
    private final ResolutionRepository resolutionRepository;
    private final AdminDecisionRepository adminDecisionRepository;
    private final ExamDataRepository examDataRepository;
    private final QuestionApproverMappingRepository questionApproverMappingRepository;
    private final AdminToSubjectRepository adminToSubjectRepository;

    // Self proxy reference — used by bulk operations so each per-question
    // @Transactional call goes through Spring's AOP proxy and gets its own
    // rollback boundary (a single failure does not corrupt the rest).
    @Autowired
    @Lazy
    private AdminService self;

    @Value("${pf.userservice.host}")
    private  String userServiceHost;
    @Value("${pf.userservice.ctx}")
    private  String userServiceCtx;
    @Value("${pf.userservice.search}")
    private  String userSearch;
    @Value("${pf.userservice.bulkcreate}")
    private String userBulkCreate;

    @Transactional
    public String uploadKeyAnswers(String adminUuid, KeyAnswerUploadRequest request) throws AccessDeniedException {
        boolean hasAccess = adminToSubjectRepository.existsByAdminUuidAndExamIdentifierAndSubjectName(
                adminUuid,
                request.getExamIdentifier(),
                request.getSubject()
        );

        if (!hasAccess) {
            throw new AccessDeniedException(
                    "You do not have permission to upload key answers for exam: " + request.getExamIdentifier()
            );
        }
        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(UUID.fromString(adminUuid));
        List<User> users = searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        //String examName = request.getExamName();
        //Integer examYear = request.getExamYear();
        String subjectName = request.getSubject();
        Subject subject = subjectRepository.findByExamData_ExamIdentifierAndSubjectCode(request.getExamIdentifier(), request.getSubjectCode())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Subject not found: " + request.getSubjectCode()+ " in exam " + request.getExamIdentifier()));

        String examName = subject.getExamData().getExamName();   // assuming ExamData has examName
        Integer examYear = Integer.valueOf(subject.getExamData().getExamYear());
        String subjectCodePart = subject.getSubjectCode();
      //  validateSetNumberUniqueness(request.getKeyAnswers());
        validateSetNumbers(
                request.getKeyAnswers(),
                KeyAnswerUploadRequest.KeyAnswerItem::getSetANo,
                KeyAnswerUploadRequest.KeyAnswerItem::getSetBNo,
                KeyAnswerUploadRequest.KeyAnswerItem::getSetCNo,
                KeyAnswerUploadRequest.KeyAnswerItem::getSetDNo,
                true,
                subject.getTotalNoOfQuestions());


        List<MasterQuestion> questions = new ArrayList<>();

        for (KeyAnswerUploadRequest.KeyAnswerItem item : request.getKeyAnswers()) {
            Optional<MasterQuestion> existing = masterQuestionRepository
                    .findByExamNameAndExamYearAndSubjectAndSetANo(
                            examName,
                            examYear,
                            subject,
                            item.getSetANo()
                    );



            MasterQuestion question;
            if (existing.isPresent()) {
                question = existing.get();
            } else {
                question = new MasterQuestion();
                String masterQnCode = String.format("%s_%d_%s_%03d",
                        request.getExamIdentifier(),
                        examYear,
                        subject.getSubjectCode(),
                        item.getSetANo());
                question.setMasterQnCode(masterQnCode);
                question.setExamName(request.getExamName());
                question.setExamYear(request.getExamYear());
                question.setExamIdentifier(request.getExamIdentifier());
                question.setSubject(subject);
            }

            if (item.getSetBNo() != null) {
                question.setSetBNo(item.getSetBNo());
                //validateAndSetSetNumber(question, "B", item.getSetBNo(), examName, examYear, subject);
            }
            if (item.getSetCNo() != null) {
                question.setSetCNo(item.getSetCNo());
                //validateAndSetSetNumber(question, "C", item.getSetCNo(), examName, examYear, subject);
            }
            if (item.getSetDNo() != null) {
                question.setSetDNo(item.getSetDNo());
                //validateAndSetSetNumber(question, "D", item.getSetDNo(), examName, examYear, subject);
            }
            if (item.getKeyAnswer() != null) {
                question.setKeyAnswer(item.getKeyAnswer());
            }


            question.setSetANo(item.getSetANo());
            question.setSetBNo(item.getSetBNo());
            question.setSetCNo(item.getSetCNo());
            question.setSetDNo(item.getSetDNo());
            question.setKeyAnswer(item.getKeyAnswer());
            if(question.getCreatedByUserStamp() != null) {
                question.setUpdatedByUserStamp(userStamp);
            }else{
                question.setCreatedByUserStamp(userStamp);
                question.setUpdatedByUserStamp(userStamp);
            }
            question.setAuditDetails(AuditUtil.apply(question.getAuditDetails(),adminUuid));
            questions.add(question);
        }

        masterQuestionRepository.saveAll(questions);


        updateContestMasterQnCodes(
                request.getExamIdentifier(),
                subject.getSubjectCode(),
                subject.getName(),// or subject.getName() — choose what matches your data
                examName,
                examYear
        );
        return "Key answers uploaded successfully";
    }





    @Transactional
    public String uploadKeyAnswersSimple(String examIdentifier, String subjectCode,
                                         List<SimpleKeyAnswerUploadRequest.KeyAnswerItem> items,
                                         String userId)
            throws AccessDeniedException {



        Subject subject = subjectRepository.findByExamData_ExamIdentifierAndSubjectCode(examIdentifier, subjectCode)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Subject not found: " + subjectCode + " in exam " + examIdentifier));

        String examName = subject.getExamData().getExamName();   // assuming ExamData has examName
        Integer examYear = Integer.valueOf(subject.getExamData().getExamYear());  // assuming ExamData has examYear

        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(UUID.fromString(userId));
        List<User> users = searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        // Check duplicate setANo in the upload
       // validateSetNumberUniquenessSimple(items);
        validateSetNumbers(
                items,
                SimpleKeyAnswerUploadRequest.KeyAnswerItem::getSetANo,
                null,
                null,
                null,
                true,
                subject.getTotalNoOfQuestions());


        List<MasterQuestion> toSave = new ArrayList<>();

        for (var item : items) {
            String masterQnCode = String.format("%s_%d_%s_%03d",
                    examIdentifier, examYear, subject.getSubjectCode(), item.getSetANo());
            //boolean isKeyUploaded = masterQuestionRepository.isKeyUploaded(masterQnCode);

//            if (isKeyUploaded) {
//                return  "Provisional Key is already uploaded successfully.";
//            }

            validateAnswerOption(item.getKeyAnswer());
            // Upsert
            MasterQuestion q = masterQuestionRepository.findByMasterQnCode(masterQnCode)
                    .orElse(new MasterQuestion());

            // Set/override fields
            q.setMasterQnCode(masterQnCode);
            q.setExamName(examName);
            q.setExamYear(examYear);
            q.setExamIdentifier(examIdentifier);
            q.setSubject(subject);
            q.setSetANo(item.getSetANo());
            q.setKeyAnswer(item.getKeyAnswer());
            q.setQuestionText(item.getQnText());
            if(q.getCreatedByUserStamp() != null) {
                q.setUpdatedByUserStamp(userStamp);
            }else{
                q.setCreatedByUserStamp(userStamp);
                q.setUpdatedByUserStamp(userStamp);
            }
            q.setAuditDetails(AuditUtil.apply(q.getAuditDetails(), userId));
            toSave.add(q);
        }

        masterQuestionRepository.saveAll(toSave);

        updateContestMasterQnCodes(
                examIdentifier,
                subject.getSubjectCode(),
                subject.getName(),// or subject.getName() — choose what matches your data
                examName,
                examYear
        );

        return "Key answers uploaded/updated successfully (" + toSave.size() + " questions)";
    }

    private void validateAnswerOption(String answer) {

        if (answer == null || (answer = answer.trim()).isEmpty()) {
            throw new RuntimeException("Answer cannot be empty. Allowed values: A, B, C, D.");
        }

        // Length safety (VARCHAR(7))
        if (answer.length() > 7) {
            throw new RuntimeException(
                    "Answer '" + answer + "' exceeds maximum allowed length of 7 characters."
            );
        }

        // Format validation
        if (!answer.matches("^[ABCDX](,[ABCDX])*$")) {
            throw new RuntimeException(
                    "Invalid answer format '" + answer +
                            "'. Only uppercase A, B, C, D, X (dropped) are allowed (comma-separated)."
            );
        }

        // Duplicate prevention
        String[] parts = answer.split(",");
        Set<String> unique = new HashSet<>(Arrays.asList(parts));

        if (unique.size() != parts.length) {
            throw new RuntimeException(
                    "Duplicate options are not allowed in '" + answer + "'."
            );
        }
    }


    @Transactional
    public String uploadSetMapping(String examIdentifier, String subjectCode,
                                   List<SetMappingUploadRequest.SetMappingItem> items, String s)
            throws AccessDeniedException {

        // Access check


        // Get subject
        Subject subject = subjectRepository.findByExamData_ExamIdentifierAndSubjectCode(examIdentifier, subjectCode)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Subject not found: " + subjectCode + " in exam " + examIdentifier));

        String examName = subject.getExamData().getExamName();
        Integer examYear = Integer.valueOf(subject.getExamData().getExamYear());


        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(UUID.fromString(s));
        List<User> users = searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();


        // Validate no duplicates in upload
       // validateSetNumberUniquenessForMapping(items);
        validateSetNumbers(
                items,
                SetMappingUploadRequest.SetMappingItem::getSetANo,
                SetMappingUploadRequest.SetMappingItem::getSetBNo,
                SetMappingUploadRequest.SetMappingItem::getSetCNo,
                SetMappingUploadRequest.SetMappingItem::getSetDNo,
                true,
                subject.getTotalNoOfQuestions()
        );


        List<MasterQuestion> toSave = new ArrayList<>();

        for (var item : items) {
            String masterQnCode = String.format("%s_%d_%s_%03d",
                    examIdentifier, examYear, subject.getSubjectCode(), item.getSetANo());

//            boolean isMapped = masterQuestionRepository.isMappingComplete(masterQnCode);
//            if (isMapped) {
//                return "Series Mapping is already completed.";
//            }

            MasterQuestion q = masterQuestionRepository.findByMasterQnCode(masterQnCode)
                    .orElse(new MasterQuestion());

            // Common fields
            q.setMasterQnCode(masterQnCode);
            q.setExamName(examName);
            q.setExamYear(examYear);
            q.setExamIdentifier(examIdentifier);
            q.setSubject(subject);
            q.setSetANo(item.getSetANo());

            // Mapping fields (override only if provided)
            if (item.getSetBNo() != null) q.setSetBNo(item.getSetBNo());
            if (item.getSetCNo() != null) q.setSetCNo(item.getSetCNo());
            if (item.getSetDNo() != null) q.setSetDNo(item.getSetDNo());
            if(q.getCreatedByUserStamp() != null) {
                q.setUpdatedByUserStamp(userStamp);
            }else{
                q.setCreatedByUserStamp(userStamp);
                q.setUpdatedByUserStamp(userStamp);
            }
            q.setAuditDetails(AuditUtil.apply(q.getAuditDetails(),s));
            toSave.add(q);
        }

        masterQuestionRepository.saveAll(toSave);

        updateContestMasterQnCodes(
                examIdentifier,
                subject.getSubjectCode(),
                subject.getName(),
                examName,
                examYear
        );
        return "Set mappings uploaded/updated successfully (" + toSave.size() + " questions)";
    }

    private void validateSetNumberUniquenessForMapping(List<SetMappingUploadRequest.SetMappingItem> items) {
        Set<Integer> a = new HashSet<>();
        Set<Integer> b = new HashSet<>();
        Set<Integer> c = new HashSet<>();
        Set<Integer> d = new HashSet<>();

        for (var item : items) {
            if (item.getSetANo() == null || !a.add(item.getSetANo())) {
                throw new IllegalArgumentException("Duplicate/missing Set A: " + item.getSetANo());
            }
            if (item.getSetBNo() != null && !b.add(item.getSetBNo())) {
                throw new IllegalArgumentException("Duplicate Set B: " + item.getSetBNo());
            }
            if (item.getSetCNo() != null && !c.add(item.getSetCNo())) {
                throw new IllegalArgumentException("Duplicate Set C: " + item.getSetCNo());
            }
            if (item.getSetDNo() != null && !d.add(item.getSetDNo())) {
                throw new IllegalArgumentException("Duplicate Set D: " + item.getSetDNo());
            }
        }
    }

    private void validateSetNumberUniquenessSimple(List<SimpleKeyAnswerUploadRequest.KeyAnswerItem> items) {
        Set<Integer> setANos = new HashSet<>();
        for (var item : items) {
            if (item.getSetANo() == null || !setANos.add(item.getSetANo())) {
                throw new IllegalArgumentException("Duplicate or missing Set A number: " + item.getSetANo());
            }
        }
    }

    private void validateSetNumberUniqueness(List<KeyAnswerUploadRequest.KeyAnswerItem> keyAnswers) {
        Set<Integer> setANumbers = new HashSet<>();
        Set<Integer> setBNumbers = new HashSet<>();
        Set<Integer> setCNumbers = new HashSet<>();
        Set<Integer> setDNumbers = new HashSet<>();

        for (KeyAnswerUploadRequest.KeyAnswerItem item : keyAnswers) {
            // Validate Set A uniqueness
            if (!setANumbers.add(item.getSetANo())) {
                throw new RuntimeException("Duplicate Set A number found: " + item.getSetANo());
            }

            // Validate Set B uniqueness
            if (!setBNumbers.add(item.getSetBNo())) {
                throw new RuntimeException("Duplicate Set B number found: " + item.getSetBNo());
            }

            // Validate Set C uniqueness
            if (!setCNumbers.add(item.getSetCNo())) {
                throw new RuntimeException("Duplicate Set C number found: " + item.getSetCNo());
            }

            // Validate Set D uniqueness
            if (!setDNumbers.add(item.getSetDNo())) {
                throw new RuntimeException("Duplicate Set D number found: " + item.getSetDNo());
            }
        }
    }

    @Transactional
    public String uploadQuestions(String adminUuid,QuestionUploadRequest request) throws AccessDeniedException {


        boolean hasAccess = adminToSubjectRepository.existsByAdminUuidAndExamIdentifierAndSubjectName(
                adminUuid,
                request.getExamIdentifier(),
                request.getSubject()
        );

        if (!hasAccess) {
            throw new AccessDeniedException(
                    "You do not have permission to upload key answers for exam: " + request.getExamIdentifier()
            );
        }


        String examName = request.getExamName();
        Integer examYear = request.getExamYear();
        String subjectName = request.getSubject();

        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(UUID.fromString(adminUuid));
        List<User> users = searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        if (subjectName == null) {
            throw new RuntimeException("Subject is required");
        }

        // Fetch or create subject
        Subject subject = subjectRepository.findByExamData_ExamIdentifierAndName(
                request.getExamIdentifier(),
                request.getSubject()
        ).orElseThrow(() -> new RuntimeException(
                "Subject not found for exam " + request.getExamIdentifier() + ": " + request.getSubject()
        ));

        List<QuestionUploadRequest.QuestionItem> items =
                Optional.ofNullable(request.getQuestions())
                        .orElse(Collections.emptyList());

        Integer maxSetANo = null;

        if (examName != null && examYear != null) {
            maxSetANo = masterQuestionRepository
                    .findMaxSetANoByExamNameAndExamYearAndSubject(examName, examYear, subject);
        }

        int currentSetANo = (maxSetANo != null) ? maxSetANo + 1 : 1;

        for (QuestionUploadRequest.QuestionItem item : items) {
            MasterQuestion question = null;

            // Try update path if identifying info exists
            if (examName != null && examYear != null && item.getSetANo() != null) {
                question = masterQuestionRepository
                        .findByExamNameAndExamYearAndSubjectAndSetANo(
                                examName, examYear, subject, item.getSetANo()
                        )
                        .orElse(null);
            }

            if (question == null) {
                question = new MasterQuestion();

                if (examName != null && examYear != null) {
                    int setANo = (item.getSetANo() != null)
                            ? item.getSetANo()
                            : currentSetANo++;

                    question.setExamName(examName);
                    question.setExamYear(examYear);
                    question.setSetANo(setANo);
                    question.setSubject(subject);

                    question.setMasterQnCode(
                            String.format("%s_%d_%s_%03d", request.getExamIdentifier(), examYear, subject.getSubjectCode(), setANo)
                    );
                }
            }

            // Safe field updates
            if (item.getQuestion() != null) {
                question.setQuestionText(item.getQuestion());
            }
            if (item.getSetBNo() != null) {
                //question.setSetBNo(item.getSetBNo());
                validateAndSetSetNumber(question, "B", item.getSetBNo(), examName, examYear, subject);
            }
            if (item.getSetCNo() != null) {
                //question.setSetCNo(item.getSetCNo());
                validateAndSetSetNumber(question, "C", item.getSetCNo(), examName, examYear, subject);
            }
            if (item.getSetDNo() != null) {
                //question.setSetDNo(item.getSetDNo());
                validateAndSetSetNumber(question, "D", item.getSetDNo(), examName, examYear, subject);
            }
            if (item.getKeyAnswer() != null) {
                question.setKeyAnswer(item.getKeyAnswer());
            }

            question.setExamIdentifier(request.getExamIdentifier());
            if(question.getCreatedByUserStamp() != null) {
                question.setUpdatedByUserStamp(userStamp);
            }else{
                question.setCreatedByUserStamp(userStamp);
                question.setUpdatedByUserStamp(userStamp);
            }
            question.setAuditDetails(AuditUtil.apply(question.getAuditDetails(),adminUuid));

            MasterQuestion savedQuestion = masterQuestionRepository.save(question);

            // === EXPERT MAPPING ===
            List<QuestionUploadRequest.ExpertInfo> experts =
                    Optional.ofNullable(item.getExperts())
                            .orElse(Collections.emptyList());

            for (QuestionUploadRequest.ExpertInfo expert : experts) {
                if (expert != null && expert.getExpertId() != null && !expert.getExpertId().trim().isEmpty()) {
                    List<QuestionExpertMapping> existingMappings =
                            questionExpertMappingRepository.findByMasterQnCode(savedQuestion.getMasterQnCode());

                    boolean alreadyMapped = existingMappings.stream()
                            .anyMatch(m -> m.getExpertIdentifier().equals(expert.getExpertId()));

                    if (!alreadyMapped) {
                        QuestionExpertMapping mapping = new QuestionExpertMapping();
                        mapping.setMasterQnCode(savedQuestion.getMasterQnCode());
                        mapping.setExpertIdentifier(expert.getExpertId());
                        mapping.setExpertName(expert.getExpertName());
                        mapping.setAuditDetails(AuditUtil.apply(new AuditDetails(),adminUuid));
                        questionExpertMappingRepository.save(mapping);
                    }
                }
            }
        }

        return "Questions processed successfully";
    }

    public List<MasterQuestionDetailResponse> getAllQuestions( String adminUuid,String examIdentifier ,String subjectName) throws AccessDeniedException {
        Subject subject = subjectRepository.findByExamData_ExamIdentifierAndName(
                examIdentifier, subjectName
        ).orElseThrow(() -> new RuntimeException("Subject not found for exam"));

        List<MasterQuestion> questions =
                masterQuestionRepository.findByExamIdentifierAndSubject_Name(
                        examIdentifier,
                        subjectName
                );
        // Sort by setANo
        questions.sort((q1, q2) -> {
            Integer setA1 = q1.getSetANo() != null ? q1.getSetANo() : Integer.MAX_VALUE;
            Integer setA2 = q2.getSetANo() != null ? q2.getSetANo() : Integer.MAX_VALUE;
            return setA1.compareTo(setA2);
        });

        return questions.stream().map(q -> {
            MasterQuestionDetailResponse response = new MasterQuestionDetailResponse();

            // Basic information
            response.setId(q.getId());
            response.setMasterQnCode(q.getMasterQnCode());
            response.setExamName(q.getExamName());
            response.setExamYear(q.getExamYear());
            response.setQuestionText(q.getQuestionText());
            response.setKeyAnswer(q.getKeyAnswer());

            // Set numbers
            response.setSetANo(q.getSetANo());
            response.setSetBNo(q.getSetBNo());
            response.setSetCNo(q.getSetCNo());
            response.setSetDNo(q.getSetDNo());
            response.setEnglishQnFileStoreId(q.getEnglishQnFileStoreId());
            response.setHindiQnFileStoreId(q.getHindiQnFileStoreId());


            // Subject information
            if (q.getSubject() != null) {
                response.setSubjectName(q.getSubject().getName());
                response.setSubjectId(q.getSubject().getId());
            }

            // Contest statistics
            Long totalSubmitted = contestRepository.countSubmittedContestsByMasterQnCode(q.getMasterQnCode());
            response.setTotalContestsSubmitted(totalSubmitted);

            Long totalDrafts = contestRepository.countDraftContestsByMasterQnCode(q.getMasterQnCode());
            response.setTotalDraftContests(totalDrafts);

            Long totalPending = contestRepository.countPendingContestsByMasterQnCode(q.getMasterQnCode());
            response.setTotalPendingContests(totalPending);

            Long totalResolved = contestRepository.countResolvedContestsByMasterQnCode(q.getMasterQnCode());
            response.setTotalResolvedContests(totalResolved);

            // Expert reviews
            Long totalReviews = expertReviewRepository.countByMasterQnCode(q.getMasterQnCode());
            response.setTotalExpertReviews(totalReviews);

            // Expert assignment
            List<QuestionExpertMapping> mappings = questionExpertMappingRepository
                    .findByMasterQnCode(q.getMasterQnCode());

            response.setAssignedExpertsCount(mappings.size());

            List<MasterQuestionDetailResponse.ExpertInfo> expertInfoList = mappings.stream()
                    .map(mapping -> new MasterQuestionDetailResponse.ExpertInfo(
                            mapping.getExpertIdentifier(),  // Expert UUID
                            mapping.getExpertName() ,   // Expert name
                            mapping.getExpertEmail()                  // Email (not needed anymore)
                    ))
                    .collect(Collectors.toList());

            response.setAssignedExperts(expertInfoList);

            //------------------------------------------------------------------------------------------------------------------

            List<QuestionApproverMapping> approverMappings =
                    questionApproverMappingRepository.findByMasterQnCode(q.getMasterQnCode());



            List<MasterQuestionDetailResponse.ApproverInfo> approverInfoList = approverMappings.stream()
                    .map(mapping -> {
                        return new MasterQuestionDetailResponse.ApproverInfo(
                                mapping.getApproverId(),
                                mapping.getApproverName(),
                                mapping.getApproverEmail()   // email — add later if needed
                        );
                    })
                    .toList();

            response.setApprovers(approverInfoList);
//            response.setApproverName("Admin Approver");
//            response.setApproverId(String.valueOf(1L));


          //-------------------------Finalization logic (read from DB columns) -----------------------------------------------
            response.setRecommendedOption(q.getRecommendedOption());
            response.setRecommendedDecision(q.getRecommendedDecision());
            response.setIsFinalized(q.getIsFinalized() != null ? q.getIsFinalized() : false);

            // Resolution information
            Optional<Resolution> resolution = resolutionRepository.findByMasterQnCode(q.getMasterQnCode());
            if (resolution.isPresent()) {
                response.setIsResolved(true);
                response.setResolutionStatus(resolution.get().getStatus());
                response.setResolutionRemarks(resolution.get().getRemarks());
                response.setApprovedOption(resolution.get().getApproverOption());
            } else {
                response.setIsResolved(false);
            }


            // Timestamps
//            response.setCreatedAt(q.getCreatedAt());
//            response.setUpdatedAt(q.getUpdatedAt());

            return response;
        }).collect(Collectors.toList());
    }

//    public List<ExamWithSubjectsDto> getAllExamSubject() {
//
//        List<Object[]> rows =
//                adminDecisionRepository.findExamYearAndSubjectFlat();
//
//        Map<String, ExamWithSubjectsDto> map = new LinkedHashMap<>();
//
//        for (Object[] row : rows) {
//
//            String examName = (String) row[0];
//            Integer examYear = ((Number) row[1]).intValue();
//
//            Long subjectId = ((Number) row[2]).longValue();
//            String subjectName = (String) row[3];
//
//            // Build Subject entity manually
//          //  Subject subject = new Subject(subjectId, subjectName);
//
//            String key = examName + "-" + examYear;
//
//            map.computeIfAbsent(key,
//                    k -> new ExamWithSubjectsDto(
//                            examName,
//                            examYear,
//                            new ArrayList<>()
//                    )
//            ).getSubjects().add(subject);
//        }
//
//        return new ArrayList<>(map.values());
//    }

    public List<UserDetails> getUsersByRole(String roleName) {

        if (roleName == null || roleName.isBlank()) {
            throw new IllegalArgumentException("Role name must not be null or empty");
        }

        List<Object[]> rows =
                adminDecisionRepository.findUsersByRoleNative(roleName.trim());

        // Keyed by user UUID (String)
        Map<String, UserDetails> userMap = new LinkedHashMap<>();

        for (Object[] row : rows) {

            //  FIX: UUID → String (this was causing the error)
            String uuid = row[0] != null ? row[0].toString() : null;

            String firstName = (String) row[1];
            String lastName  = (String) row[2];
            String email     = (String) row[3];
            String username  = (String) row[4];
            String tenantId  = (String) row[5];   // may be null
            String roleId    = (String) row[6];

            UserDetails userDetails = userMap.computeIfAbsent(uuid, k ->
                    UserDetails.builder()
                            .uuid(uuid)
                            .firstName(firstName)
                            .lastName(lastName)
                            .email(email)
                            .username(username)
                            .selectedTenantId(tenantId)
                            .selectedRoleIds(new ArrayList<>())
                            .build()
            );

            // Avoid duplicate roles
            if (roleId != null && !userDetails.getSelectedRoleIds().contains(roleId)) {
                userDetails.getSelectedRoleIds().add(roleId);
            }
        }

        return new ArrayList<>(userMap.values());
    }


    private void validateAndSetSetNumber(MasterQuestion question,
                                         String setType,
                                         Integer requestedNo,
                                         String examName,
                                         Integer examYear,
                                         Subject subject
                                         ) {

        if (requestedNo == null) {
            return;
        }

        if (requestedNo <= 0) {
            throw new IllegalArgumentException(
                    String.format("Set %s number must be positive: %d", setType, requestedNo));
        }

        // Build dynamic query or use specific methods
        boolean conflict = false;
        Integer currentValue = null;

        switch (setType) {
            case "B":
                currentValue = question.getSetBNo();
                conflict = masterQuestionRepository.existsByExamNameAndExamYearAndSubjectAndSetBNo(
                        examName, examYear, subject, requestedNo);
                break;
            case "C":
                currentValue = question.getSetCNo();
                conflict = masterQuestionRepository.existsByExamNameAndExamYearAndSubjectAndSetCNo(
                        examName, examYear, subject, requestedNo);
                break;
            case "D":
                currentValue = question.getSetDNo();
                conflict = masterQuestionRepository.existsByExamNameAndExamYearAndSubjectAndSetDNo(
                        examName, examYear, subject, requestedNo);
                break;
        }

        if (conflict) {
            throw new IllegalArgumentException(
                    String.format("Set %s number %d is already used in %s %d - %s",
                            setType, requestedNo, examName, examYear, subject.getName()));
        }

        // Set the value
        switch (setType) {
            case "B" -> question.setSetBNo(requestedNo);
            case "C" -> question.setSetCNo(requestedNo);
            case "D" -> question.setSetDNo(requestedNo);
        }
    }



    private FinalizationResult finalizeQuestion(MasterQuestion question) {
        FinalizationResult result = new FinalizationResult();

        // Get all expert reviews for this question
        List<ExpertReview> reviews = expertReviewRepository.findByMasterQnCode(question.getMasterQnCode());

        if (reviews.isEmpty()) {
            // No reviews - cannot finalize
            result.setRecommendedOption(null);
            result.setRecommendedDecision(null);
            result.setFinalized(false);
            result.setAmbiguous(false);
            return result;
        }

        // Count votes for recommended options
        Map<String, Long> optionVotes = reviews.stream()
                .filter(r -> r.getRecommendedOption() != null && !r.getRecommendedOption().trim().isEmpty())
                .collect(Collectors.groupingBy(
                        ExpertReview::getRecommendedOption,
                        Collectors.counting()
                ));

        // Count votes for recommended decisions
        Map<String, Long> decisionVotes = reviews.stream()
                .filter(r -> r.getRecommendedDecision() != null && !r.getRecommendedDecision().trim().isEmpty())
                .collect(Collectors.groupingBy(
                        ExpertReview::getRecommendedDecision,
                        Collectors.counting()
                ));
        // ────────────────────────────────────────────────
        // OPTION logic
        // ────────────────────────────────────────────────
        String finalOption;
        if (optionVotes.isEmpty()) {
            // All reviews had null/blank RecommendedOption → finalize to null
            finalOption = null;
        } else {
            finalOption = findMajority(optionVotes);
        }

        // ────────────────────────────────────────────────
        // DECISION logic (same pattern)
        // ────────────────────────────────────────────────
        String finalDecision;
        if (decisionVotes.isEmpty()) {
            finalDecision = null;
        } else {
            finalDecision = findMajority(decisionVotes);
        }


        // Check if there's a clear majority
        boolean hasOptionMajority = finalOption != null && !finalOption.equals("AMBIGUOUS");
        boolean hasDecisionMajority = finalDecision != null && !finalDecision.equals("AMBIGUOUS");

        boolean shouldFinalize = hasOptionMajority || finalOption == null;

        if (shouldFinalize) {
            // Case 1: Clear majority
            result.setRecommendedOption(finalOption);
            result.setRecommendedDecision(finalDecision);
            result.setFinalized(true);
            result.setAmbiguous(false);
            // No DB write here — isFinalized is only set when approver submits
        } else {
            // Case 2: Tie/Ambiguous - do not finalize
            result.setRecommendedOption("AMBIGUOUS");
            result.setRecommendedDecision("AMBIGUOUS");
            result.setFinalized(false);
            result.setAmbiguous(true);

            // Do NOT update is_finalized in database (keep it as is)
        }

        return result;
    }

    // Helper method to find majority or detect tie
    private String findMajority(Map<String, Long> votes) {
        if (votes.isEmpty()) {
            return null;
        }

        // Find the maximum vote count
        long maxVotes = votes.values().stream()
                .max(Long::compareTo)
                .orElse(0L);

        // Find all entries with max votes
        List<String> winners = votes.entrySet().stream()
                .filter(entry -> entry.getValue() == maxVotes)
                .map(Map.Entry::getKey)
                .toList();

        // If there's a tie (more than one winner), return AMBIGUOUS
        if (winners.size() > 1) {
            return "AMBIGUOUS";
        }

        // Clear majority
        return winners.get(0);
    }

    /**
     * Recalculates recommended_option and recommended_decision on master_questions
     * based on all existing expert reviews (majority voting).
     * Called after each expert submit.
     */
    @Transactional
    public void recalculateRecommendation(String masterQnCode) {
        MasterQuestion question = masterQuestionRepository.findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Question not found with code: " + masterQnCode));

        // If approver has already finalized, don't overwrite master_questions
        if (Boolean.TRUE.equals(question.getIsFinalized())) {
            log.info("Skipping recalculation for {} — approver has already finalized", masterQnCode);
            return;
        }

        List<ExpertReview> reviews = expertReviewRepository.findByMasterQnCode(masterQnCode);

        if (reviews.isEmpty()) {
            question.setRecommendedOption(null);
            question.setRecommendedDecision(null);
            masterQuestionRepository.save(question);
            return;
        }

        // Count votes for recommended options
        Map<String, Long> optionVotes = reviews.stream()
                .filter(r -> r.getRecommendedOption() != null && !r.getRecommendedOption().trim().isEmpty())
                .collect(Collectors.groupingBy(
                        ExpertReview::getRecommendedOption,
                        Collectors.counting()
                ));

        // Count votes for recommended decisions
        Map<String, Long> decisionVotes = reviews.stream()
                .filter(r -> r.getRecommendedDecision() != null && !r.getRecommendedDecision().trim().isEmpty())
                .collect(Collectors.groupingBy(
                        ExpertReview::getRecommendedDecision,
                        Collectors.counting()
                ));

        String finalOption = optionVotes.isEmpty() ? null : findMajority(optionVotes);
        String finalDecision = decisionVotes.isEmpty() ? null : findMajority(decisionVotes);

        question.setRecommendedOption(finalOption);
        question.setRecommendedDecision(finalDecision);
        masterQuestionRepository.save(question);

        log.info("Recalculated recommendation for {}: option={}, decision={}, finalized={}",
                masterQnCode, finalOption, finalDecision, question.getIsFinalized());
    }


//    @Transactional
//    public AssignmentResponseDto assignExpertsToQuestion(AssignmentDto assignmentDto) {
//        log.info("Starting expert assignment for masterQnCode: {}", assignmentDto.getMasterQnCode());
//
//        validateAssignmentRequest(assignmentDto);
//
//        String masterQnCode = assignmentDto.getMasterQnCode();
//        List<ExpertsDto> expertsDtos = assignmentDto.getExpertsDtos();
//
//        List<ExpertsDto> assignedExperts = new ArrayList<>();
//
//        if (expertsDtos != null && !expertsDtos.isEmpty()) {
//            for (ExpertsDto expertsDto : expertsDtos) {
//                try {
//                    assignExpertToQuestion(masterQnCode, expertsDto);
//                    assignedExperts.add(expertsDto);
//                } catch (Exception e) {
//                    log.error("Failed to assign expert {} to question {}: {}",
//                            expertsDto.getExpertId(), masterQnCode, e.getMessage());
//                    // Continue with next expert instead of failing completely
//                }
//            }
//        }
//
//        log.info("Successfully assigned {} experts to question {}",
//                assignedExperts.size(), masterQnCode);
//
//        return AssignmentResponseDto.builder()
//                .masterQnCode(masterQnCode)
//                .expertsDtos(assignedExperts)
//                .build();
//    }
//
    private void validateAssignmentRequest(AssignmentDto assignmentDto) throws Exception {

        Subject subject = subjectRepository.findBySubjectCode(assignmentDto.getSubjectCode());

        int expertCount = assignmentDto.getExpertsDtos().size();
        int minExperts = subject.getMinExpertsToBeAssigned();
        int maxExperts = subject.getMaximumExpertsAllowed();

        if (expertCount < minExperts || expertCount > maxExperts) {
            String errorMessage = "Experts required must be between " + minExperts +
                    " and " + maxExperts + ", but found " + expertCount + ".";
            log.info("Inside assignExpertsToQuestion");
            throw new ValidationNumberOfExperts(errorMessage);
        }

        if (assignmentDto.getMasterQnCode() == null || assignmentDto.getMasterQnCode().trim().isEmpty()) {
            throw new IllegalArgumentException("Master question code cannot be null or empty");
        }

        if (assignmentDto.getExpertsDtos() == null || assignmentDto.getExpertsDtos().isEmpty()) {
            log.warn("No experts provided for assignment");
            throw new IllegalArgumentException("At least one expert must be provided");
        }

        // Validate each expert DTO
        for (ExpertsDto expertsDto : assignmentDto.getExpertsDtos()) {
            if (expertsDto.getExpertId() == null || expertsDto.getExpertId().trim().isEmpty()) {
                throw new IllegalArgumentException("Expert ID cannot be null or empty");
            }
            if (expertsDto.getExpertName() == null || expertsDto.getExpertName().trim().isEmpty()) {
                throw new IllegalArgumentException("Expert name cannot be null or empty");
            }
        }
    }
//
//    private void assignExpertToQuestion(String masterQnCode, ExpertsDto expertsDto) {
//        String expertId = expertsDto.getExpertId();
//        String expertName = expertsDto.getExpertName();
//
//        // Check if mapping already exists
//        Optional<QuestionExpertMapping> existingMapping = questionExpertMappingRepository
//                .findByMasterQnCodeAndExpertIdentifier(masterQnCode, expertId);
//
//        if (existingMapping.isPresent()) {
//            log.debug("Expert {} already assigned to question {}", expertId, masterQnCode);
//            // Optionally update the expert name if it has changed
//            QuestionExpertMapping mapping = existingMapping.get();
//            if (!expertName.equals(mapping.getExpertName())) {
//                mapping.setExpertName(expertName);
//                questionExpertMappingRepository.save(mapping);
//                log.debug("Updated expert name for {} on question {}", expertId, masterQnCode);
//            }
//            return;
//        }
//
//        // Create new mapping
//        QuestionExpertMapping mapping = new QuestionExpertMapping();
//        mapping.setMasterQnCode(masterQnCode);
//        mapping.setExpertIdentifier(expertId);
//        mapping.setExpertName(expertName);
//
//        questionExpertMappingRepository.save(mapping);
//        log.debug("Successfully assigned expert {} ({}) to question {}",
//                expertName, expertId, masterQnCode);
//    }


    @Transactional
    public AssignmentResponseDto assignExpertsToQuestion(String adminUuid,AssignmentDto assignmentDto) throws Exception {

        String testmasterQnCode = assignmentDto.getMasterQnCode();

        // Fetch the question to get exam context
        MasterQuestion question = masterQuestionRepository
                .findByMasterQnCode(testmasterQnCode)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Master question not found: " + testmasterQnCode));

        // Now we can do the real authorization check
        boolean hasAccess = adminToSubjectRepository.existsByAdminUuidAndExamIdentifierAndSubjectName(
                adminUuid,
                question.getExamIdentifier(),
                question.getSubject() != null ? question.getSubject().getName() : null
        );

        if (!hasAccess) {
            throw new AccessDeniedException(
                    "You do not have permission to assign experts for this subject in exam: " +
                            question.getExamIdentifier()
            );
        }

        // Block if approver has already submitted their decision
        Optional<Resolution> resolution = resolutionRepository.findByMasterQnCode(testmasterQnCode);
        if (resolution.isPresent() && resolution.get().getRecommendedDecision() != null) {
            throw new CustomException("APPROVER_ALREADY_FINALIZED",
                    "Approver has already finalized the key for this question. You cannot assign new experts.");
        }

        log.info("Replacing expert assignments for masterQnCode: {}",
                assignmentDto.getMasterQnCode());

        validateAssignmentRequest(assignmentDto);

        String masterQnCode = assignmentDto.getMasterQnCode();
        List<ExpertsDto> expertsDtos = assignmentDto.getExpertsDtos();

        // 1. DELETE all existing experts for this question
        questionExpertMappingRepository.deleteByMasterQnCode(masterQnCode);
        log.info("Deleted existing expert mappings for question {}", masterQnCode);

        // 2. INSERT only experts received in request
        List<QuestionExpertMapping> mappings = expertsDtos.stream()
                .map(dto -> {
                    QuestionExpertMapping mapping = new QuestionExpertMapping();
                    mapping.setMasterQnCode(masterQnCode);
                    mapping.setExpertIdentifier(dto.getExpertId());
                    mapping.setExpertName(dto.getExpertName());
                    mapping.setExpertEmail(dto.getExpertEmail());
                    mapping.setAuditDetails(AuditUtil.apply(mapping.getAuditDetails(),adminUuid));
                    return mapping;
                })
                .toList();

        questionExpertMappingRepository.saveAll(mappings);

        // Recalculate recommendation since expert pool changed
        recalculateRecommendation(masterQnCode);

        log.info("Assigned {} experts to question {}",
                mappings.size(), masterQnCode);

        return AssignmentResponseDto.builder()
                .masterQnCode(masterQnCode)
                .expertsDtos(expertsDtos)
                .build();
    }

    @Transactional
    public ApproverResponseDto assignApproverToQuestion(String adminUuid, @Valid ApproverRequestDto requestDto) throws  Exception {

        String masterQnCode = requestDto.getMasterQnCode();
        log.info("Replacing approver assignments for masterQnCode: {}", masterQnCode);

        // Fetch the question to get exam context
        MasterQuestion question = masterQuestionRepository
                .findByMasterQnCode(masterQnCode)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Master question not found: " + masterQnCode));

        // Authorization check: verify admin has access to this subject
        boolean hasAccess = adminToSubjectRepository.existsByAdminUuidAndExamIdentifierAndSubjectName(
                adminUuid,
                question.getExamIdentifier(),
                question.getSubject() != null ? question.getSubject().getName() : null
        );

        if (!hasAccess) {
            throw new AccessDeniedException(
                    "You do not have permission to assign approvers for this subject in exam: " +
                            question.getExamIdentifier()
            );
        }

        List<ApproverDto> approvers = requestDto.getApproverDtos();
        if (approvers == null || approvers.isEmpty()) {
            throw new IllegalArgumentException("At least one approver is required");
        }

        //  Delete existing approvers for this question
        questionApproverMappingRepository.deleteByMasterQnCode(masterQnCode);
        log.info("Deleted existing approver mappings for {}", masterQnCode);

        //  Map DTO → Entity
        List<QuestionApproverMapping> mappings = approvers.stream()
                .map(dto -> {
                    QuestionApproverMapping mapping = new QuestionApproverMapping();
                    mapping.setMasterQnCode(masterQnCode);
                    mapping.setApproverId(String.valueOf(UUID.fromString(dto.getExpertId()))); // String → UUID
                    mapping.setAssignedDate(LocalDateTime.now());
                    mapping.setApproverName(dto.getExpertName());
                    mapping.setApproverEmail(dto.getExpertEmail());
                    mapping.setAuditDetails(AuditUtil.apply(mapping.getAuditDetails(), String.valueOf(requestDto.getRequestInfo().getUserInfo().getUserDetails().getUuid())));
                    return mapping;
                })
                .toList();

        // Save to DB
        questionApproverMappingRepository.saveAll(mappings);

        log.info("Assigned {} approvers to question {}", mappings.size(), masterQnCode);

        // Return response
        return ApproverResponseDto.builder()
                .masterQnCode(masterQnCode)
                .approverDtos(approvers)
                .build();
    }

    /**
     * Bulk version of {@link #assignExpertsToQuestion}. Applies the same set of
     * experts to every master question in the list. Each question is processed
     * in its own transaction (via self proxy) so a single failure does not
     * roll back the rest — the response reports successes and per-question failures.
     */
    public BulkAssignmentResponseDto assignExpertsToQuestionsBulk(String adminUuid, BulkAssignmentDto request) {
        List<String> masterQnCodes = request.getMasterQnCodes();
        List<String> succeeded = new ArrayList<>();
        List<BulkAssignmentResponseDto.FailureDetail> failures = new ArrayList<>();

        for (String masterQnCode : masterQnCodes) {
            AssignmentDto perQuestion = AssignmentDto.builder()
                    .requestInfo(request.getRequestInfo())
                    .masterQnCode(masterQnCode)
                    .subjectCode(request.getSubjectCode())
                    .expertsDtos(request.getExpertsDtos())
                    .build();
            try {
                self.assignExpertsToQuestion(adminUuid, perQuestion);
                succeeded.add(masterQnCode);
            } catch (CustomException e) {
                log.warn("Bulk expert assign failed for {}: {}", masterQnCode, e.getMessage());
                failures.add(BulkAssignmentResponseDto.FailureDetail.builder()
                        .masterQnCode(masterQnCode)
                        .errorCode(e.getCode())
                        .message(e.getMessage())
                        .build());
            } catch (Exception e) {
                log.warn("Bulk expert assign failed for {}: {}", masterQnCode, e.getMessage());
                failures.add(BulkAssignmentResponseDto.FailureDetail.builder()
                        .masterQnCode(masterQnCode)
                        .errorCode(e.getClass().getSimpleName())
                        .message(e.getMessage())
                        .build());
            }
        }

        return BulkAssignmentResponseDto.builder()
                .totalRequested(masterQnCodes.size())
                .successCount(succeeded.size())
                .failureCount(failures.size())
                .succeeded(succeeded)
                .failures(failures)
                .build();
    }

    /**
     * Bulk version of {@link #assignApproverToQuestion}. Same approver(s) applied
     * to every master question. Per-question transaction via self proxy.
     */
    public BulkAssignmentResponseDto assignApproverToQuestionsBulk(String adminUuid, BulkApproverRequestDto request) {
        List<String> masterQnCodes = request.getMasterQnCodes();
        List<String> succeeded = new ArrayList<>();
        List<BulkAssignmentResponseDto.FailureDetail> failures = new ArrayList<>();

        for (String masterQnCode : masterQnCodes) {
            ApproverRequestDto perQuestion = ApproverRequestDto.builder()
                    .requestInfo(request.getRequestInfo())
                    .masterQnCode(masterQnCode)
                    .approverDtos(request.getApproverDtos())
                    .build();
            try {
                self.assignApproverToQuestion(adminUuid, perQuestion);
                succeeded.add(masterQnCode);
            } catch (CustomException e) {
                log.warn("Bulk approver assign failed for {}: {}", masterQnCode, e.getMessage());
                failures.add(BulkAssignmentResponseDto.FailureDetail.builder()
                        .masterQnCode(masterQnCode)
                        .errorCode(e.getCode())
                        .message(e.getMessage())
                        .build());
            } catch (Exception e) {
                log.warn("Bulk approver assign failed for {}: {}", masterQnCode, e.getMessage());
                failures.add(BulkAssignmentResponseDto.FailureDetail.builder()
                        .masterQnCode(masterQnCode)
                        .errorCode(e.getClass().getSimpleName())
                        .message(e.getMessage())
                        .build());
            }
        }

        return BulkAssignmentResponseDto.builder()
                .totalRequested(masterQnCodes.size())
                .successCount(succeeded.size())
                .failureCount(failures.size())
                .succeeded(succeeded)
                .failures(failures)
                .build();
    }


    public  List<User> searchUsers(UserSearchDto request) {

        String url = userServiceHost + userServiceCtx + userSearch;
        // ->
       // String url="http://localhost:8079/pf-user-service/user/_search";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        RestTemplate restTemplate = new RestTemplate();
        HttpEntity<UserSearchDto> entity = new HttpEntity<>(request, headers);
        ResponseEntity<List<User>> response =
                restTemplate.exchange(
                        url,
                        HttpMethod.POST,
                        entity,
                        new ParameterizedTypeReference<List<User>>() {}
                );
//        log.info("Searching users for {}", url);
//        log.info("response: {}", response.getBody());
        return response.getBody();
    }

    @Transactional
    public User updateUserRole(@Valid UpdateRoleRequestDto dto) {

        UUID userUuid = dto.getUuid();
        List<String> roleIds = dto.getRoleIds();

        if (userUuid == null) {
            throw new IllegalArgumentException("User UUID is required");
        }

        if (roleIds == null || roleIds.isEmpty()) {
            throw new IllegalArgumentException("RoleIds cannot be empty");
        }

        if (Objects.equals(dto.getActionType(), "DELETE_UPDATE")) {
            adminDecisionRepository.deleteRoleByUserUuid(dto.getUuid());
        }


        // Loop and save new roles
        for (String roleIdStr : roleIds) {
           boolean roleExists = adminDecisionRepository.existsRoleById(roleIdStr);
           if(!roleExists){
               throw new RuntimeException(roleIdStr + " does not exist");
           }
           adminDecisionRepository.updateUserRole(dto.getUuid(), roleIdStr);

        }
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(userUuid);
        List<User> users = searchUsers(userSearchDto);
        return users.stream().findFirst().orElse(null);
    }

    public List<RoleResponseDto> getUserRoles() {

        List<Object[]> roles = adminDecisionRepository.getUserRoles();

        if (roles == null || roles.isEmpty()) {
            return Collections.emptyList();
        }

        return roles.stream()
                .map(obj -> RoleResponseDto.builder()
                        .id(obj[0] != null ? obj[0].toString() : null)
                        .name(obj[1] != null ? obj[1].toString() : null)
                        .description(obj[2] != null ? obj[2].toString() : null)
                        .type(obj[3] != null ? obj[3].toString() : null)
                        .parentRole(obj[4] != null ? obj[4].toString() : null)
                        .build()
                )
                .toList();
    }

    public boolean validateExcelRoleId(MultipartFile file, String expectedRoleId) throws Exception {

        DataFormatter formatter = new DataFormatter();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);

            // If only header exists (no data rows)
            if (sheet.getLastRowNum() == 0) {
                return false;
            }
            //If header is missing
            Row header = sheet.getRow(0);
            if (header == null) {
                return false;
            }

            int roleIdColIndex = -1;

            // Find RoleId column
            for (Cell cell : header) {
                if ("RoleId".equalsIgnoreCase(formatter.formatCellValue(cell).trim())) {
                    roleIdColIndex = cell.getColumnIndex();
                    break;
                }
            }

            // RoleId column not found
            if (roleIdColIndex == -1) {
                return false;
            }

            // Validate each row
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;   // skip empty rows
                }

                String role = formatter
                        .formatCellValue(row.getCell(roleIdColIndex))
                        .trim();

                // Only check mismatch (empty allowed now)
                if (!role.isEmpty() && !expectedRoleId.equalsIgnoreCase(role)) {
                    return false;
                }
            }
        }

        return true;
    }


    @Transactional
    public String updateQuestionFileStores(String adminUuid, QuestionFileUploadRequest request)
            throws AccessDeniedException {

        if (request.getMasterQnCode() == null || request.getMasterQnCode().trim().isEmpty()) {
            throw new IllegalArgumentException("masterQnCode is required");
        }


        MasterQuestion question = masterQuestionRepository
                .findByMasterQnCode(request.getMasterQnCode())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Question not found with masterQnCode: " + request.getMasterQnCode()
                ));
//
//        // Access check using examIdentifier + subject of the question
        boolean hasAccess = adminToSubjectRepository.existsByAdminUuidAndExamIdentifierAndSubjectName(
                adminUuid,
                question.getExamIdentifier(),
                question.getSubject() != null ? question.getSubject().getName() : null
        );

        if (!hasAccess) {
            throw new AccessDeniedException(
                    "You do not have permission to update files for this subject in exam: " + question.getExamIdentifier()
            );
        }
        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(UUID.fromString(adminUuid));
        List<User> users = searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        boolean updated = false;

        if (request.getEnglishFileStoreId() != null) {
            question.setEnglishQnFileStoreId(request.getEnglishFileStoreId());
            updated = true;
        } else if (request.isClearEnglishFile()) {
            question.setEnglishQnFileStoreId(null);
            question.setEnglishQnFileName(null);
            updated = true;
        }

        if (request.getHindiFileStoreId() != null) {
            question.setHindiQnFileStoreId(request.getHindiFileStoreId());
            updated = true;
        } else if (request.isClearHindiFile()) {
            question.setHindiQnFileStoreId(null);
            question.setHindiQnFileName(null);
            updated = true;
        }

        if (!updated) {
            return "No file store IDs provided → no changes made";
        }
        if(question.getCreatedByUserStamp() != null) {
            question.setUpdatedByUserStamp(userStamp);
        }else{
            question.setCreatedByUserStamp(userStamp);
            question.setUpdatedByUserStamp(userStamp);
        }
        question.setAuditDetails(AuditUtil.apply(question.getAuditDetails(),adminUuid));

        masterQuestionRepository.save(question);

        return String.format("File store IDs updated successfully for %s", request.getMasterQnCode());
    }

//    private <T> void validateSetNumbers(
//            List<T> items,
//            Function<T, Integer> setAExtractor,
//            Function<T, Integer> setBExtractor,
//            Function<T, Integer> setCExtractor,
//            Function<T, Integer> setDExtractor,
//            boolean allowNullForBCD,
//            Integer totalNoOfQuestions) {
//
//        Set<Integer> a = new HashSet<>();
//        Set<Integer> b = new HashSet<>();
//        Set<Integer> c = new HashSet<>();
//        Set<Integer> d = new HashSet<>();
//
//        for (T item : items) {
//
//            Integer setA = setAExtractor.apply(item);
//            if (setA == null || !a.add(setA)) {
//                throw new IllegalArgumentException("Duplicate/missing Set A: " + setA);
//            }
//
//            Integer setB = setBExtractor != null ? setBExtractor.apply(item) : null;
//            Integer setC = setCExtractor != null ? setCExtractor.apply(item) : null;
//            Integer setD = setDExtractor != null ? setDExtractor.apply(item) : null;
//
//            if (!allowNullForBCD || setB != null) {
//                if (setB != null && !b.add(setB)) {
//                    throw new IllegalArgumentException("Duplicate Set B: " + setB);
//                }
//            }
//
//            if (!allowNullForBCD || setC != null) {
//                if (setC != null && !c.add(setC)) {
//                    throw new IllegalArgumentException("Duplicate Set C: " + setC);
//                }
//            }
//
//            if (!allowNullForBCD || setD != null) {
//                if (setD != null && !d.add(setD)) {
//                    throw new IllegalArgumentException("Duplicate Set D: " + setD);
//                }
//            }
//        }
//    }

    private <T> void validateSetNumbers(
            List<T> items,
            Function<T, Integer> setAExtractor,
            Function<T, Integer> setBExtractor,
            Function<T, Integer> setCExtractor,
            Function<T, Integer> setDExtractor,
            boolean allowNullForBCD,
            Integer totalNoOfQuestions) {

        Set<Integer> a = new HashSet<>();
        Set<Integer> b = new HashSet<>();
        Set<Integer> c = new HashSet<>();
        Set<Integer> d = new HashSet<>();

        int row = 0;

        for (T item : items) {
            row++;

            Integer setA = setAExtractor.apply(item);
            Integer setB = setBExtractor != null ? setBExtractor.apply(item) : null;
            Integer setC = setCExtractor != null ? setCExtractor.apply(item) : null;
            Integer setD = setDExtractor != null ? setDExtractor.apply(item) : null;

            // ===== EMPTY VALIDATION =====
            if (setA == null) {
                throw new IllegalArgumentException(
                        "Row " + row + ": Set A  cannot be empty. Expected range: 1 to " + totalNoOfQuestions
                );
            }

            if (!allowNullForBCD) {
                if (setB == null) {
                    throw new IllegalArgumentException("Row " + row + ": Set B  cannot be empty");
                }
                if (setC == null) {
                    throw new IllegalArgumentException("Row " + row + ": Set C  cannot be empty");
                }
                if (setD == null) {
                    throw new IllegalArgumentException("Row " + row + ": Set D  cannot be empty");
                }
            }

            // ===== RANGE VALIDATION =====
            if (setA < 1 || setA > totalNoOfQuestions) {
                throw new IllegalArgumentException(
                        "Row " + row + ": Set A  invalid value " + setA +
                                ". Allowed range: 1 to " + totalNoOfQuestions
                );
            }

            if (setB != null && (setB < 1 || setB > totalNoOfQuestions)) {
                throw new IllegalArgumentException(
                        "Row " + row + ": Set B  invalid value " + setB +
                                ". Allowed range: 1 to " + totalNoOfQuestions
                );
            }

            if (setC != null && (setC < 1 || setC > totalNoOfQuestions)) {
                throw new IllegalArgumentException(
                        "Row " + row + ": Set C  invalid value " + setC +
                                ". Allowed range: 1 to " + totalNoOfQuestions
                );
            }

            if (setD != null && (setD < 1 || setD > totalNoOfQuestions)) {
                throw new IllegalArgumentException(
                        "Row " + row + ": Set D  invalid value " + setD +
                                ". Allowed range: 1 to " + totalNoOfQuestions
                );
            }

            // ===== DUPLICATE VALIDATION =====
            if (!a.add(setA)) {
                throw new IllegalArgumentException(
                        "Row " + row + ": Set A  duplicate value " + setA +
                                ". Each question number must be unique"
                );
            }

            if (setB != null && !b.add(setB)) {
                throw new IllegalArgumentException(
                        "Row " + row + ": Set B  duplicate value " + setB
                );
            }

            if (setC != null && !c.add(setC)) {
                throw new IllegalArgumentException(
                        "Row " + row + ": Set C  duplicate value " + setC
                );
            }

            if (setD != null && !d.add(setD)) {
                throw new IllegalArgumentException(
                        "Row " + row + ": Set D  duplicate value " + setD
                );
            }
        }

        // ===== COUNT VALIDATION =====
        if (row < totalNoOfQuestions) {
            throw new IllegalArgumentException(
                    "Invalid upload: Less questions provided. Expected: " + totalNoOfQuestions +
                            ", Found: " + row
            );
        }

        if (row > totalNoOfQuestions) {
            throw new IllegalArgumentException(
                    "Invalid upload: More questions provided. Expected: " + totalNoOfQuestions +
                            ", Found: " + row
            );
        }

        // ===== COVERAGE VALIDATION =====
        if (a.size() != totalNoOfQuestions) {
            throw new IllegalArgumentException(
                    "Set A → incomplete coverage. Expected all numbers from 1 to " +
                            totalNoOfQuestions + ", but found only " + a.size() + " unique values"
            );
        }

        if (setBExtractor != null && !allowNullForBCD && b.size() != totalNoOfQuestions) {
            throw new IllegalArgumentException(
                    "Set B → incomplete coverage. Expected " + totalNoOfQuestions +
                            " unique values, but found " + b.size()
            );
        }

        if (setCExtractor != null && !allowNullForBCD && c.size() != totalNoOfQuestions) {
            throw new IllegalArgumentException(
                    "Set C → incomplete coverage. Expected " + totalNoOfQuestions +
                            " unique values, but found " + c.size()
            );
        }

        if (setDExtractor != null && !allowNullForBCD && d.size() != totalNoOfQuestions) {
            throw new IllegalArgumentException(
                    "Set D → incomplete coverage. Expected " + totalNoOfQuestions +
                            " unique values, but found " + d.size()
            );
        }

        // ===== EXPLICIT MISSING / EXTRA CHECK =====
        Set<Integer> expected = new HashSet<>();
        for (int i = 1; i <= totalNoOfQuestions; i++) {
            expected.add(i);
        }

        Set<Integer> missing = new HashSet<>(expected);
        missing.removeAll(a);

        Set<Integer> extra = new HashSet<>(a);
        extra.removeAll(expected);

        if (!missing.isEmpty()) {
            throw new IllegalArgumentException(
                    "Set A  missing question numbers: " + missing +
                            ". All values from 1 to " + totalNoOfQuestions + " must be present"
            );
        }

        if (!extra.isEmpty()) {
            throw new IllegalArgumentException(
                    "Set A  invalid extra numbers: " + extra +
                            ". Allowed range is 1 to " + totalNoOfQuestions
            );
        }
    }

    @Transactional
    public String uploadSetMappingFromExcel(
            String examIdentifier,
            String subjectCode,
            MultipartFile file,
            UUID uuid) throws Exception {

        SetMappingUploadRequest request =
                buildSetMappingFromExcel(file, examIdentifier, subjectCode);

        return uploadSetMapping(
                request.getExamIdentifier(),
                request.getSubjectCode(),
                request.getMappings(),
                String.valueOf(uuid)
        );
    }


    public SetMappingUploadRequest buildSetMappingFromExcel(
            MultipartFile file,
            String examIdentifier,
            String subjectCode
    ) throws Exception {

        DataFormatter formatter = new DataFormatter();
        List<SetMappingUploadRequest.SetMappingItem> mappings = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {

            Sheet sheet = workbook.getSheet("QUESTION_MAPPING");

            if (sheet == null) {
                throw new RuntimeException("Sheet 'QUESTION_MAPPING' not found");
            }

            for (Row row : sheet) {

                if (row.getRowNum() == 0) continue; // skip header

                String setAStr = formatter.formatCellValue(row.getCell(0)).trim();
                String setBStr = formatter.formatCellValue(row.getCell(1)).trim();
                String setCStr = formatter.formatCellValue(row.getCell(2)).trim();
                String setDStr = formatter.formatCellValue(row.getCell(3)).trim();

                if (setAStr.isEmpty()) continue;

                SetMappingUploadRequest.SetMappingItem item =
                        new SetMappingUploadRequest.SetMappingItem();

                item.setSetANo(Integer.valueOf(setAStr));

                if (!setBStr.isEmpty())
                    item.setSetBNo(Integer.valueOf(setBStr));

                if (!setCStr.isEmpty())
                    item.setSetCNo(Integer.valueOf(setCStr));

                if (!setDStr.isEmpty())
                    item.setSetDNo(Integer.valueOf(setDStr));

                mappings.add(item);
            }
        }

        SetMappingUploadRequest request = new SetMappingUploadRequest();
        request.setExamIdentifier(examIdentifier);
        request.setSubjectCode(subjectCode);
        request.setMappings(mappings);

        return request;
    }

    @Transactional
    public String upload(ProvisionalKeyUploadRequest request, MultipartFile file, UUID uuid) throws Exception {

        // Build DTO from Excel using your existing helper method
        SimpleKeyAnswerUploadRequest simpleRequest =
                buildRequestFromExcel(
                        file,
                        request.getExamCode(),
                        request.getSubjectCode()
                );

        // Directly call the new method
        return  uploadKeyAnswersSimple(
                simpleRequest.getExamIdentifier(),
                simpleRequest.getSubjectCode(),
                simpleRequest.getKeyAnswers(),
                String.valueOf(uuid)
        );
    }


    public SimpleKeyAnswerUploadRequest buildRequestFromExcel(
            MultipartFile file,
            String examIdentifier,
            String subjectCode
    ) throws Exception {

        DataFormatter formatter = new DataFormatter();
        List<SimpleKeyAnswerUploadRequest.KeyAnswerItem> items = new ArrayList<>();
        List<String> validationErrors = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);

            for (Row row : sheet) {

                if (row.getRowNum() == 0) continue; // skip header

                int rowNum = row.getRowNum() + 1; // human-readable row number (1-based)

                String setAStr = formatter.formatCellValue(row.getCell(0)).trim();
                String answer = formatter.formatCellValue(row.getCell(1)).trim();
                String qntext = formatter.formatCellValue(row.getCell(2)).trim();

                // skip empty rows
                if (setAStr.isEmpty() && answer.isEmpty() && qntext.isEmpty()) {
                    continue;
                }

                // validate setA question number
                if (setAStr.isEmpty()) {
                    validationErrors.add("Row " + rowNum + ": Set A question number is missing.");
                    continue;
                }

                // validate answer if setA is present
                if (answer.isEmpty()) {
                    validationErrors.add("Row " + rowNum + ": Answer is empty for Set A question number " + setAStr + ".");
                    continue;
                }

                // validate setA is a valid number
                try {
                    Integer.parseInt(setAStr);
                } catch (NumberFormatException e) {
                    validationErrors.add("Row " + rowNum + ": Set A question number '" + setAStr + "' is not a valid number.");
                    continue;
                }

                SimpleKeyAnswerUploadRequest.KeyAnswerItem item =
                        new SimpleKeyAnswerUploadRequest.KeyAnswerItem();

                item.setSetANo(Integer.valueOf(setAStr));
                item.setKeyAnswer(answer);
                item.setQnText(qntext);
                items.add(item);
            }
        }

        // throw all validation errors at once
        if (!validationErrors.isEmpty()) {
            throw new CustomException("INVALID_INPUT", String.join(" | ", validationErrors));
        }

        if (items.isEmpty()) {
            throw new CustomException("INVALID_INPUT", "No valid data found in the uploaded file.");
        }

        SimpleKeyAnswerUploadRequest request = new SimpleKeyAnswerUploadRequest();
        request.setExamIdentifier(examIdentifier);
        request.setSubjectCode(subjectCode);
        request.setKeyAnswers(items);

        return request;
    }


    @Transactional
    public ResponseEntity<?> bulkCreateUsersByRole(
            MultipartFile file,
            String actionType,
            String deleteTestUsers,
            String role
    ) {

        try {

            boolean validateExcel = validateExcelRoleId(file, role);

            if (!validateExcel) {
                throw new RuntimeException("RoleId is not valid.");
            }

            // Build requestInfo
            UserCreateRequestInfo requestInfo = new UserCreateRequestInfo();

            UserCreateRequestInfo.UserInfo userInfo = new UserCreateRequestInfo.UserInfo();
            UserCreateRequestInfo.UserDetails userDetails = new UserCreateRequestInfo.UserDetails();

            userDetails.setUuid("d4755057-561b-4eea-af2b-e18c9818e138");
            userInfo.setUserDetails(userDetails);
            userInfo.setSelectedTenantId("UPSC");

            requestInfo.setUserInfo(userInfo);

            ObjectMapper objectMapper = new ObjectMapper();
            String requestInfoJson = objectMapper.writeValueAsString(requestInfo);

            ByteArrayResource fileResource = new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };

            HttpHeaders jsonHeaders = new HttpHeaders();
            jsonHeaders.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> requestInfoPart =
                    new HttpEntity<>(requestInfoJson, jsonHeaders);

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", fileResource);
            body.add("requestInfo", requestInfoPart);
            body.add("actionType", actionType);
            body.add("delete_test_users", deleteTestUsers);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            HttpEntity<MultiValueMap<String, Object>> entity =
                    new HttpEntity<>(body, headers);

            String url = userServiceHost + userServiceCtx + userBulkCreate;

            RestTemplate restTemplate = new RestTemplate();

            ResponseEntity<EmployeeResponseDto> response =
                    restTemplate.postForEntity(
                            url,
                            entity,
                            EmployeeResponseDto.class
                    );

            return ResponseEntity.status(response.getStatusCode())
                    .body(response.getBody());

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
                {
                  "code":"INVALID_INPUT",
                  "message":"Bulk user creation failed.Check whether you are uploading valid excel file.",
                  "errors":null
                }
                """.getBytes());
        }
    }


    private void updateContestMasterQnCodes(
            String examIdentifier,
            String subjectCode,
            String subject,
            String examName,
            Integer examYear) {

        // Get only contests that still miss masterQnCode
        List<Contest> contestsNeedingUpdate = contestRepository
                .findByExamIdentifierAndSubject(examIdentifier, subject);


        if (contestsNeedingUpdate.isEmpty()) {
            log.info("No contests need masterQnCode update for {} / {}", examIdentifier, subject);
            return;
        }

        int updatedCount = 0;

        for (Contest contest : contestsNeedingUpdate) {
            Integer qnNum = contest.getQnNum();
            String setCode = contest.getSet();   // "A", "B", "C", "D"  (hopefully uppercase)

            if (qnNum == null || setCode == null || setCode.length() != 1) {
                log.warn("Skipping invalid contest {} - missing qnNum or set", contest.getId());
                continue;
            }

            String masterCode = switch (setCode.toUpperCase()) {
                case "A" -> masterQuestionRepository.findMasterQnCodeBySetANo(
                        examIdentifier, subjectCode, qnNum);
                case "B" -> masterQuestionRepository.findMasterQnCodeBySetBNo(
                        examIdentifier, subjectCode, qnNum);
                case "C" -> masterQuestionRepository.findMasterQnCodeBySetCNo(
                        examIdentifier, subjectCode, qnNum);
                case "D" -> masterQuestionRepository.findMasterQnCodeBySetDNo(
                        examIdentifier, subjectCode, qnNum);
                default -> {
                    log.warn("Invalid set code '{}' in contest {}", setCode, contest.getId());
                    yield null;
                }
            };

            if (masterCode != null) {
                contest.setMasterQnCode(masterCode);
                updatedCount++;
            } else {
                log.debug("No matching master question found for contest {} (set={}, qn={})",
                        contest.getId(), setCode, qnNum);
            }
        }

        if (updatedCount > 0) {
            contestRepository.saveAll(contestsNeedingUpdate);
            log.info("Updated masterQnCode in {} contest records ({} / {})",
                    updatedCount, examIdentifier, subjectCode);
        }
    }

}