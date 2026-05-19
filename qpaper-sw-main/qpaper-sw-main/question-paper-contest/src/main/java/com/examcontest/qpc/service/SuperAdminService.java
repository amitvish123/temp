package com.examcontest.qpc.service;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.examcontest.qpc.dto.gatewayDto.User;
import com.examcontest.qpc.dto.gatewayDto.UserInfo;
import com.examcontest.qpc.dto.request.*;
import com.examcontest.qpc.dto.request.ExamDataCreateDTO;
import com.examcontest.qpc.dto.request.SubjectCreateDTO;
import com.examcontest.qpc.dto.response.*;
import com.examcontest.qpc.entity.*;
import com.examcontest.qpc.exception.*;
import com.examcontest.qpc.repository.*;
import com.examcontest.qpc.utils.AuditUtil;
import com.examcontest.qpc.repository.DataClearRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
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


import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SuperAdminService {
    @Value("${pf.userservice.host}")
    private String userServiceHost;
    @Value("${pf.userservice.ctx}")
    private String userServiceCtx;
    @Value("${pf.userservice.bulkcreate}")
    private String userBulkCreate;
    @Value("${db.flush.secret}")
    private String configuredFlushSecret;

    private final ExamDataRepository examDataRepository;
    private final SubjectRepository subjectRepository;
    private final MasterQuestionRepository masterQuestionRepository;
    private final ContestRepository contestRepository;
    private final QuestionExpertMappingRepository questionExpertMappingRepository;
    private final QuestionApproverMappingRepository questionApproverMappingRepository;
    private final ExpertReviewRepository expertReviewRepository;
    private final ResolutionRepository resolutionRepository;
    private final AdminDecisionRepository adminDecisionRepository;
    private final AdminService adminService;
    private final AuthClientService authClientService;
    private final DataClearRepository dataClearRepository;
    private final AdminToSubjectRepository adminToSubjectRepository;
    private static final int MINIMUM_PRESERVE_YEARS = 2;

    // Create full exam + subjects in one go (most common admin flow)
    public ExamData createExamWithSubjects(ExamDataCreateDTO dto) {

        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(dto.getRequestInfo().getUserInfo().getUserDetails().getUuid());
        List<User> users = authClientService.searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        ExamData exam = ExamData.builder()
                .examName(dto.getExamName())
                .examYear(dto.getExamYear())
                .examIdentifier(dto.getExamIdentifier())
                .examDate(dto.getExamDate())
                .examCode(dto.getExamCode())
                .createdByUserStamp(userStamp)
                .updatedByUserStamp(userStamp)
                .auditDetails(AuditUtil.apply(new AuditDetails(),dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString()))
                .build();

        dto.getSubjects().forEach(subjectCreateDTO -> {
            Subject subject = Subject.builder()
                    .name(subjectCreateDTO.getName())
                    .subjectCode(subjectCreateDTO.getSubjectCode())
                    .totalNoOfQuestions(subjectCreateDTO.getTotalNoOfQuestions())
                    .minExpertsToBeAssigned(subjectCreateDTO.getMinExpertsToBeAssigned())
                    .maximumExpertsAllowed(subjectCreateDTO.getMaximumExpertsAllowed())
                    .createdByUserStamp(userStamp)
                    .updatedByUserStamp(userStamp)
                    .auditDetails(AuditUtil.apply(new  AuditDetails(),dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString()))
                    .examData(exam)
                    .build();

            exam.addSubject(subject);
        });

        return examDataRepository.save(exam);
    }

    public ExamData updateExam(Long examId, ExamDataCreateDTO dto) {
        ExamData exam = examDataRepository.findById(examId)
                .orElseThrow(() -> new EntityNotFoundException("Exam not found"));

        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(dto.getRequestInfo().getUserInfo().getUserDetails().getUuid());
        List<User> users = authClientService.searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        // Update scalar fields
        exam.setExamName(dto.getExamName());
        exam.setExamYear(dto.getExamYear());
        exam.setExamIdentifier(dto.getExamIdentifier());
        exam.setExamDate(dto.getExamDate());
        exam.setExamCode(dto.getExamCode());
        if(exam.getCreatedByUserStamp() == null){
            exam.setUpdatedByUserStamp(userStamp);
        }else {
            exam.setCreatedByUserStamp(userStamp);
            exam.setUpdatedByUserStamp(userStamp);
        }
        exam.setAuditDetails(AuditUtil.apply(exam.getAuditDetails(),dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString()));

        // For simplicity: clear and re-add subjects (you can implement diff logic later)
        exam.getSubjects().clear();
        dto.getSubjects().forEach(subDto -> {
            Subject s = Subject.builder()
                    .name(subDto.getName())
                    .subjectCode(subDto.getSubjectCode())
                    .totalNoOfQuestions(subDto.getTotalNoOfQuestions())
                    .minExpertsToBeAssigned(subDto.getMinExpertsToBeAssigned())
                    .maximumExpertsAllowed(subDto.getMaximumExpertsAllowed())
                    .createdByUserStamp(userStamp)
                    .updatedByUserStamp(userStamp)
                    .auditDetails(AuditUtil.apply(new AuditDetails(),dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString()))
                    .examData(exam)
                    .build();
            exam.addSubject(s);
        });

        return examDataRepository.save(exam);
    }

    public void deleteExam(String examIdentifier) {
        ExamData exam = examDataRepository.findByExamIdentifier(examIdentifier)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Exam not found with examIdentifier: " + examIdentifier));
        exam.setAuditDetails(AuditUtil.apply(exam.getAuditDetails(),"null"));

        examDataRepository.delete(exam);
    }

    public List<ExamData> getAllExams() {
        return examDataRepository.findAll();
    }


    public List<ExamDataResponse> getAllExamswithAdmin(RequestInfo requestInfo) {

        List<ExamData> exams = examDataRepository.findAll();
        exams.sort(Comparator.comparing(ExamData::getExamDate, Comparator.nullsLast(Comparator.reverseOrder())));

        // Cache user lookups within this call to avoid hitting user-service once per subject
        Map<String, AdminSummaryDto> adminCache = new HashMap<>();

        return exams.stream().map(exam -> {

            List<SubjectResponseDto> subjectDtos = exam.getSubjects().stream().map(subject -> {
                Long totalContests = contestRepository.countContestsByExamAndSubject(
                        exam.getExamIdentifier(), subject.getName());
                Long questionsContested = contestRepository.countDistinctContestedQuestionsByExamAndSubject(
                        exam.getExamIdentifier(), subject.getName());

                AdminSummaryDto assignedAdmin = adminToSubjectRepository
                        .findBySubject_Id(subject.getId())
                        .map(assignment -> adminCache.computeIfAbsent(
                                assignment.getAdminUuid(),
                                uuid -> lookupAdminSummary(uuid, requestInfo)))
                        .orElse(null);

                return SubjectResponseDto.builder()
                        .id(subject.getId())
                        .name(subject.getName())
                        .subjectCode(subject.getSubjectCode())
                        .totalNoOfQuestions(subject.getTotalNoOfQuestions())
                        .minExpertsToBeAssigned(subject.getMinExpertsToBeAssigned())
                        .maximumExpertsAllowed(subject.getMaximumExpertsAllowed())
                        .totalContests(totalContests != null ? totalContests : 0L)
                        .questionsContested(questionsContested != null ? questionsContested : 0L)
                        .assignedAdmin(assignedAdmin)
                        .build();
            }).toList();

            return ExamDataResponse.builder()
                    .id(exam.getId())
                    .examName(exam.getExamName())
                    .examYear(exam.getExamYear())
                    .examIdentifier(exam.getExamIdentifier())
                    .examDate(exam.getExamDate())
                    .examContestStartTime(exam.getExamContestStartTime())
                    .examContestEndTime(exam.getExamContestEndTime())
                    .examCode(exam.getExamCode())
                    .expertReviewStatus(exam.getExpertReviewStatus() != null ? exam.getExpertReviewStatus() : "PENDING")
                    .subjects(subjectDtos)
                    .assignedAdmins(List.of())
                    .build();

        }).toList();
    }

    private AdminSummaryDto lookupAdminSummary(String uuidStr, RequestInfo requestInfo) {
        UserSearchDto search = UserSearchDto.builder()
                .requestInfo(requestInfo)
                .uuid(UUID.fromString(uuidStr))
                .build();

        List<User> users = adminService.searchUsers(search);

        if (users.isEmpty()) {
            return AdminSummaryDto.builder()
                    .uuid(uuidStr)
                    .fullName("User not found")
                    .email("—")
                    .build();
        }

        User user = users.get(0);
        String fullName = Stream.of(user.getFirstName(), user.getMiddleName(), user.getLastName())
                .filter(Objects::nonNull)
                .filter(s -> !s.trim().isEmpty())
                .collect(Collectors.joining(" "))
                .trim();

        return AdminSummaryDto.builder()
                .uuid(uuidStr)
                .fullName(fullName.isEmpty() ? "Unknown" : fullName)
                .email(user.getEmailId() != null ? user.getEmailId() : "—")
                .build();
    }
    // tiny helper
    private void addUnknownAdmin(List<AdminSummaryDto> list, String uuid) {
        list.add(AdminSummaryDto.builder()
                .uuid(uuid)
                .fullName("User not found")
                .email("—")
                .build());
    }

    public ExamData getExamById(String examIdentifier) {   // ← renamed parameter for clarity
        return examDataRepository.findByExamIdentifier(examIdentifier)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Exam not found with examIdentifier: " + examIdentifier));
    }


//    @Transactional
//    public ExamData createOrUpdateExamWithSubjects(ExamDataCreateDTO dto) {
//        // 1. Try to find existing exam by business key
//        Optional<ExamData> existingOpt = examDataRepository.findByExamIdentifier(dto.getExamIdentifier());
//
//        ExamData exam;
//
//        if (existingOpt.isPresent()) {
//            // Update path: overwrite scalar fields + replace subjects
//            exam = existingOpt.get();
//
//            // Overwrite top-level fields
//            exam.setExamName(dto.getExamName());
//            exam.setExamYear(dto.getExamYear());
//            exam.setExamDate(dto.getExamDate());
//            exam.setExamCode(dto.getExamCode());
//
//            // Critical: replace subjects completely → orphanRemoval will delete old ones
//            exam.getSubjects().clear();  // removes old subjects (orphans them → deleted)
//
//            // Add all new subjects from DTO
//            addSubjectsToExam(exam, dto.getSubjects());
//        } else {
//            // Create path
//            exam = ExamData.builder()
//                    .examName(dto.getExamName())
//                    .examYear(dto.getExamYear())
//                    .examIdentifier(dto.getExamIdentifier())
//                    .examDate(dto.getExamDate())
//                    .examCode(dto.getExamCode())
//                    .subjects(new ArrayList<>()) // explicit, though @Builder.Default already helps
//                    .build();
//
//            addSubjectsToExam(exam, dto.getSubjects());
//        }
//
//        // Save once (insert or update + cascade)
//        return examDataRepository.save(exam);
//    }


    @Transactional
    public ExamData createOrUpdateExamWithSubjects(ExamDataCreateDTO dto) {
        Optional<ExamData> existingOpt = examDataRepository.findByExamIdentifier(dto.getExamIdentifier());

        ExamData exam;
        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(dto.getRequestInfo().getUserInfo().getUserDetails().getUuid());
        List<User> users = authClientService.searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        if (existingOpt.isPresent()) {
            exam = existingOpt.get();

            // Track if exam name changed — need to update master question codes
            String oldExamName = exam.getExamName();
            boolean examNameChanged = !oldExamName.equals(dto.getExamName());

            // Update top-level fields
            exam.setExamName(dto.getExamName());
            exam.setExamYear(dto.getExamYear());
            exam.setExamDate(dto.getExamDate());
            exam.setExamCode(dto.getExamCode());
            exam.setExamContestStartTime(dto.getExamContestStartTime());
            exam.setExamContestEndTime(dto.getExamContestEndTime());
            if (dto.getExpertReviewStatus() != null) {
                exam.setExpertReviewStatus(dto.getExpertReviewStatus());
            }
            if(exam.getCreatedByUserStamp() != null){
                exam.setUpdatedByUserStamp(userStamp);
            }else {
                exam.setCreatedByUserStamp(userStamp);
                exam.setUpdatedByUserStamp(userStamp);
            }
            exam.setAuditDetails(AuditUtil.apply(exam.getAuditDetails(),dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString()));

            // If exam name changed, update examName and masterQnCode on all master questions
            if (examNameChanged) {
                updateMasterQuestionsForExamNameChange(exam);
            }

            // Smart subject update: keep, update, or remove
            updateSubjects(exam, dto.getSubjects(),dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString());
        } else {
            // Create new exam
            exam = ExamData.builder()
                    .examName(dto.getExamName())
                    .examYear(dto.getExamYear())
                    .examIdentifier(dto.getExamIdentifier())
                    .examDate(dto.getExamDate())
                    .examContestStartTime(dto.getExamContestStartTime())
                    .examContestEndTime(dto.getExamContestEndTime())
                    .createdByUserStamp(userStamp)
                    .updatedByUserStamp(userStamp)
                    .auditDetails(AuditUtil.apply(new AuditDetails(),dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString()))
                    .examCode(dto.getExamCode())
                    .expertReviewStatus(dto.getExpertReviewStatus() != null ? dto.getExpertReviewStatus() : "PENDING")
                    .subjects(new ArrayList<>())
                    .build();

            addSubjectsToExam(exam, dto.getSubjects(),dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString());
        }

        exam= examDataRepository.save(exam);

        for(Subject subject : exam.getSubjects()) {
            syncMasterQuestionsForSubject(subject,exam,dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString());
        }
        return exam;
    }

    /**
     * Strict create: fails if an exam with the same examIdentifier already exists.
     * Use this when you want pure "create" semantics instead of upsert.
     */
    @Transactional
    public ExamData createExamWithSubjectsStrict(ExamDataCreateDTO dto) {
        if (examDataRepository.existsByExamIdentifier(dto.getExamIdentifier())) {
            throw new IllegalArgumentException(
                    "Exam with identifier '" + dto.getExamIdentifier() + "' already exists");
        }
        // Reuse existing create-or-update logic for the actual creation path
        return createOrUpdateExamWithSubjects(dto);
    }



    private void updateSubjects(ExamData exam, List<SubjectCreateDTO> dtoSubjects, String uuid) {
        // Build a set of incoming subject IDs (for existing subjects)
        Set<Long> incomingIds = dtoSubjects.stream()
                .map(SubjectCreateDTO::getId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(UUID.fromString(uuid));
        List<User> users = authClientService.searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        // Clean up all related data for subjects being removed, then remove them
        List<Subject> subjectsToRemove = exam.getSubjects().stream()
                .filter(subject -> !incomingIds.contains(subject.getId()))
                .toList();

        for (Subject subject : subjectsToRemove) {
            cleanupSubjectData(subject);
        }

        exam.getSubjects().removeAll(subjectsToRemove);

        // Update existing or add new subjects
        for (SubjectCreateDTO dto : dtoSubjects) {

            Integer minExperts = dto.getMinExpertsToBeAssigned();
            Integer maxExperts = dto.getMaximumExpertsAllowed();

            // Basic validation
            if (minExperts == null || maxExperts == null) {
                throw new IllegalArgumentException(
                        "Min and max experts must be provided for subject: " + dto.getName());
            }

            if (minExperts < 0 || maxExperts < 0) {
                throw new IllegalArgumentException(
                        "Expert counts cannot be negative for subject: " + dto.getName());
            }

            if (minExperts > maxExperts) {
                throw new IllegalArgumentException(
                        String.format(
                                "Minimum experts (%d) cannot be greater than maximum experts (%d) for subject: %s",
                                minExperts, maxExperts, dto.getName()
                        ));
            }
            log.info("Adding subjects for exam: " + dto.getName());
            log.info("minimum experts: " + minExperts);
            log.info("maximum experts: " + maxExperts);

            // Match by database ID for existing subjects
            Subject existing = null;
            if (dto.getId() != null) {
                existing = exam.getSubjects().stream()
                        .filter(s -> s.getId().equals(dto.getId()))
                        .findFirst()
                        .orElse(null);
            }

            if (existing != null) {
                // Validate subject code has correct examIdentifier prefix
                String expectedPrefix = exam.getExamIdentifier() + "-";
                if (dto.getSubjectCode() != null && !dto.getSubjectCode().startsWith(expectedPrefix)) {
                    throw new CustomException("INVALID_SUBJECT_CODE",
                            "Subject code must start with '" + expectedPrefix + "'.");
                }

                // Track if subject code changed — need to update master question codes
                String oldSubjectCode = existing.getSubjectCode();
                boolean subjectCodeChanged = !oldSubjectCode.equals(dto.getSubjectCode());

                // Update existing subject (keeps same ID)
                existing.setName(dto.getName());
                existing.setSubjectCode(dto.getSubjectCode());
                existing.setTotalNoOfQuestions(dto.getTotalNoOfQuestions());
                existing.setMinExpertsToBeAssigned(dto.getMinExpertsToBeAssigned());
                existing.setMaximumExpertsAllowed(dto.getMaximumExpertsAllowed());
                if(existing.getCreatedByUserStamp() == null){
                    existing.setUpdatedByUserStamp(userStamp);
                }else {
                    existing.setCreatedByUserStamp(userStamp);
                    exam.setUpdatedByUserStamp(userStamp);
                }
                existing.setAuditDetails(AuditUtil.apply(existing.getAuditDetails(),uuid));

                // If subject code changed, update masterQnCode on all existing master questions
                if (subjectCodeChanged) {
                    updateMasterQuestionCodes(existing, exam, oldSubjectCode, dto.getSubjectCode());
                }
            } else {
                // Pre-validate: check if subject code or name already exists in another exam
                if (subjectRepository.existsBySubjectCodeAndExamData_IdNot(dto.getSubjectCode(), exam.getId())) {
                    throw new CustomException("DUPLICATE_SUBJECT_CODE",
                            "Subject with code '" + dto.getSubjectCode() + "' already exists in another exam.");
                }
                if (subjectRepository.existsByNameAndExamData_Id(dto.getName(), exam.getId())) {
                    throw new CustomException("DUPLICATE_SUBJECT_NAME",
                            "Subject with name '" + dto.getName() + "' already exists in this exam.");
                }
                // Add new subject
                Subject newSubject = Subject.builder()
                        .name(dto.getName())
                        .subjectCode(dto.getSubjectCode())
                        .totalNoOfQuestions(dto.getTotalNoOfQuestions())
                        .minExpertsToBeAssigned(dto.getMinExpertsToBeAssigned())
                        .maximumExpertsAllowed(dto.getMaximumExpertsAllowed())
                        .createdByUserStamp(userStamp)
                        .updatedByUserStamp(userStamp)
                        .auditDetails(AuditUtil.apply(new AuditDetails(),uuid))
                        .examData(exam)
                        .build();
                exam.getSubjects().add(newSubject);
            }
        }
    }

    /**
     * Updates the masterQnCode on all existing master questions when a subject code is changed.
     * Replaces the old subject code portion in the masterQnCode with the new subject code.
     */
    private void updateMasterQuestionCodes(Subject subject, ExamData exam, String oldSubjectCode, String newSubjectCode) {
        List<MasterQuestion> questions = masterQuestionRepository.findBySubjectIdOrderByMasterQnCodeAsc(subject.getId());
        String examNamePart = exam.getExamName().replaceAll("[^A-Za-z0-9]", "");
        String yearPart = String.valueOf(exam.getExamYear());

        for (MasterQuestion mq : questions) {
            // Rebuild the masterQnCode with the new subject code
            String oldCode = mq.getMasterQnCode();
            // Extract sequence number from the end of the existing code
            String[] parts = oldCode.split("_");
            String seqPart = parts[parts.length - 1]; // last part is the sequence number

            String newCode = String.format("%s_%s_%s_%s", examNamePart, yearPart, newSubjectCode, seqPart);
            mq.setMasterQnCode(newCode);
            masterQuestionRepository.save(mq);
        }
        log.info("Updated masterQnCode for {} questions: subjectCode changed from '{}' to '{}'",
                questions.size(), oldSubjectCode, newSubjectCode);
    }

    /**
     * Updates examName and masterQnCode on all master questions when exam name changes.
     * Only called during initial setup before any contests/assignments exist.
     */
    private void updateMasterQuestionsForExamNameChange(ExamData exam) {
        String newExamNamePart = exam.getExamName().replaceAll("[^A-Za-z0-9]", "");
        String yearPart = String.valueOf(exam.getExamYear());

        for (Subject subject : exam.getSubjects()) {
            List<MasterQuestion> questions = masterQuestionRepository
                    .findBySubjectIdOrderByMasterQnCodeAsc(subject.getId());

            for (MasterQuestion mq : questions) {
                // Extract sequence number from the end of the existing code
                String[] parts = mq.getMasterQnCode().split("_");
                String seqPart = parts[parts.length - 1];

                String newCode = String.format("%s_%s_%s_%s",
                        newExamNamePart, yearPart, subject.getSubjectCode(), seqPart);
                mq.setMasterQnCode(newCode);
                mq.setExamName(exam.getExamName());
                masterQuestionRepository.save(mq);
            }
        }
        log.info("Updated masterQnCode and examName for all master questions: exam name changed to '{}'",
                exam.getExamName());
    }

    /**
     * Cleans up all data related to a subject before it is deleted.
     * Deletes in order: contests, expert reviews, expert mappings, approver mappings,
     * resolutions, admin decisions, and finally master questions.
     */
    private void cleanupSubjectData(Subject subject) {
        List<MasterQuestion> masterQuestions = masterQuestionRepository
                .findBySubjectIdOrderByMasterQnCodeAsc(subject.getId());

        if (masterQuestions.isEmpty()) {
            log.info("No master questions to clean up for subject: {}", subject.getName());
            return;
        }

        for (MasterQuestion mq : masterQuestions) {
            String code = mq.getMasterQnCode();

            // 1. Delete contests (contest_files cascade automatically via ON DELETE CASCADE)
            contestRepository.deleteAllByMasterQnCode(code);

            // 2. Delete expert reviews
            expertReviewRepository.deleteAllByMasterQnCode(code);

            // 3. Delete expert mappings
            questionExpertMappingRepository.deleteByMasterQnCode(code);

            // 4. Delete approver mappings
            questionApproverMappingRepository.deleteByMasterQnCode(code);

            // 5. Delete resolutions (has FK to master_questions.master_qn_code with ON DELETE CASCADE,
            //    but delete explicitly to be safe)
            resolutionRepository.deleteAllByMasterQnCode(code);

            // 6. Delete admin decisions (has FK to master_questions.id with ON DELETE CASCADE,
            //    but delete explicitly to be safe)
            adminDecisionRepository.deleteAllByMasterQnId(mq.getId());
        }

        // 7. Finally delete all master questions for this subject
        masterQuestionRepository.deleteBySubjectId(subject.getId());

        log.info("Cleaned up all data for subject '{}': {} master questions and related records removed",
                subject.getName(), masterQuestions.size());
    }

    private void addSubjectsToExam(ExamData exam, List<SubjectCreateDTO> subjectDtos,String uuid) {
        if (subjectDtos == null || subjectDtos.isEmpty()) {
            return;
        }

        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(UUID.fromString(uuid));
        List<User> users = authClientService.searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        subjectDtos.forEach(subDto -> {

            Integer minExperts = subDto.getMinExpertsToBeAssigned();
            Integer maxExperts = subDto.getMaximumExpertsAllowed();

            // Basic validation
            if (minExperts == null || maxExperts == null) {
                throw new IllegalArgumentException(
                        "Min and max experts must be provided for subject: " + subDto.getName());
            }

            if (minExperts < 0 || maxExperts < 0) {
                throw new IllegalArgumentException(
                        "Expert counts cannot be negative for subject: " + subDto.getName());
            }

            if (minExperts > maxExperts) {
                throw new IllegalArgumentException(
                        String.format(
                                "Minimum experts (%d) cannot be greater than maximum experts (%d) for subject: %s",
                                minExperts, maxExperts, subDto.getName()
                        ));
            }
            log.info("Adding subjects for exam: " + subDto.getName());
            log.info("minimum experts: " + minExperts);
            log.info("maximum experts: " + maxExperts);

            // Pre-validate: check if constructed subject code or name already exists
            String constructedCode = exam.getExamIdentifier() + "-" + subDto.getSubjectCode();
            if (subjectRepository.existsBySubjectCode(constructedCode)) {
                throw new CustomException("DUPLICATE_SUBJECT_CODE",
                        "Subject with code '" + constructedCode + "' already exists.");
            }
            if (subjectRepository.existsByNameAndExamData_Id(subDto.getName(), exam.getId())) {
                throw new CustomException("DUPLICATE_SUBJECT_NAME",
                        "Subject with name '" + subDto.getName() + "' already exists in this exam.");
            }

            Subject subject = Subject.builder()
                    .name(subDto.getName())
                    .subjectCode(constructedCode)
                    .totalNoOfQuestions(subDto.getTotalNoOfQuestions())
                    .minExpertsToBeAssigned(subDto.getMinExpertsToBeAssigned())
                    .maximumExpertsAllowed(subDto.getMaximumExpertsAllowed())
                    .createdByUserStamp(userStamp)
                    .updatedByUserStamp(userStamp)
                    .auditDetails(AuditUtil.apply(new AuditDetails(),uuid))
                    .examData(exam)
                    .build();

            exam.getSubjects().add(subject);  // also sets back-reference via addSubject() if you keep it
        });
    }


    private void syncMasterQuestionsForSubject(Subject subject, ExamData exam, String uuid) {
        if (subject.getTotalNoOfQuestions() == null || subject.getTotalNoOfQuestions() <= 0) {
            // Optional: clean up if total set to 0
            masterQuestionRepository.deleteBySubjectId(subject.getId());
            return;
        }

        int targetCount = subject.getTotalNoOfQuestions();
        List<MasterQuestion> existing = masterQuestionRepository.findBySubjectIdOrderByMasterQnCodeAsc(subject.getId());

        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(UUID.fromString(uuid));
        List<User> users = authClientService.searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();
        int currentCount = existing.size();

        if (currentCount == targetCount) {
            // Nothing to do — count matches
            return;
        }

        if (currentCount > targetCount) {
            // Remove excess (higher sequence numbers)
            // Option A: using query
            masterQuestionRepository.deleteExcessQuestions(subject.getId(), targetCount);

            // Option B: in-memory (if list is small)
            // existing.subList(targetCount, currentCount).forEach(mq -> masterQuestionRepository.delete(mq));
            return;
        }

        // Need to create new questions: from currentCount+1 to targetCount
        String examIdentifierPart = exam.getExamIdentifier();
        String yearPart = String.valueOf(exam.getExamYear());
        String subjectCodePart = subject.getSubjectCode();

        for (int seq = currentCount + 1; seq <= targetCount; seq++) {
            String masterQnCode = String.format("%s_%s_%s_%03d",
                    examIdentifierPart,
                    yearPart,
                    subjectCodePart,
                    seq);

            // Check if already exists (should not, but safety)
            if (masterQuestionRepository.findByMasterQnCode(masterQnCode).isPresent()) {
                log.warn("Skipping duplicate master code: {}", masterQnCode);
                continue;
            }

            MasterQuestion mq = MasterQuestion.builder()
                    .masterQnCode(masterQnCode)
                    .examName(exam.getExamName())
                    .examYear(Integer.valueOf(exam.getExamYear()))
                    .examIdentifier(exam.getExamIdentifier())
                    .setANo(seq)           // using sequence as setA number
                    .setBNo(null)
                    .setCNo(null)
                    .setDNo(null)
                    .subject(subject)
                    .isFinalized(false)
                    .createdByUserStamp(userStamp)
                    .updatedByUserStamp(userStamp)
                    .auditDetails(AuditUtil.apply(new AuditDetails(),uuid))
                    .build();

            masterQuestionRepository.save(mq);
        }

        log.info("Synced {} master questions for subject: {} (total now: {})",
                targetCount - currentCount, subject.getName(), targetCount);
    }

    @Transactional
    public void assignAdminToExam(String examIdentifier, String subjectName, String adminUuid, String superUuid) {
        Subject subject = subjectRepository
                .findByExamData_ExamIdentifierAndName(examIdentifier, subjectName)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Subject '" + subjectName + "' not found for exam " + examIdentifier));

        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(UUID.fromString(superUuid));
        List<User> users = authClientService.searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        AdminToSubject assignment = adminToSubjectRepository
                .findBySubject_Id(subject.getId())
                .orElseGet(() -> AdminToSubject.builder()
                        .subject(subject)
                        .auditDetails(AuditUtil.apply(new AuditDetails(), superUuid))
                        .build());

        assignment.setAdminUuid(adminUuid);
        assignment.setAuditDetails(AuditUtil.apply(assignment.getAuditDetails(), superUuid));
        adminToSubjectRepository.save(assignment);

        subject.setUpdatedByUserStamp(userStamp);
        if (subject.getCreatedByUserStamp() == null) {
            subject.setCreatedByUserStamp(userStamp);
        }
        subjectRepository.save(subject);
    }

    @Transactional
    public void removeAdminFromExam(String examIdentifier, String subjectName, String adminUuid, UUID uuid) {
        Subject subject = subjectRepository
                .findByExamData_ExamIdentifierAndName(examIdentifier, subjectName)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Subject '" + subjectName + "' not found for exam " + examIdentifier));

        AdminToSubject assignment = adminToSubjectRepository
                .findBySubject_Id(subject.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No admin is currently assigned to subject '" + subjectName + "'"));

        if (!assignment.getAdminUuid().equals(adminUuid)) {
            throw new ResourceNotFoundException(
                    "Admin " + adminUuid + " is not assigned to subject '" + subjectName + "'");
        }

        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(uuid);
        List<User> users = authClientService.searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        adminToSubjectRepository.delete(assignment);

        subject.setUpdatedByUserStamp(userStamp);
        subjectRepository.save(subject);
    }


    @Transactional(readOnly = true)
    public List<ExamDataResponse> getAdminExams(String adminUuid) {
        if (adminUuid == null || adminUuid.trim().isEmpty()) {
            return List.of();
        }

        List<AdminToSubject> assignments = adminToSubjectRepository.findByAdminUuid(adminUuid);

        Map<Long, ExamDataResponse.ExamDataResponseBuilder> examBuilders = new LinkedHashMap<>();
        Map<Long, List<SubjectResponseDto>> subjectDtosByExamId = new LinkedHashMap<>();

        for (AdminToSubject assignment : assignments) {
            Subject subject = assignment.getSubject();
            ExamData exam = subject.getExamData();

            examBuilders.computeIfAbsent(exam.getId(), k -> ExamDataResponse.builder()
                    .id(exam.getId())
                    .examName(exam.getExamName())
                    .examYear(exam.getExamYear())
                    .examIdentifier(exam.getExamIdentifier())
                    .examDate(exam.getExamDate())
                    .examContestStartTime(exam.getExamContestStartTime())
                    .examContestEndTime(exam.getExamContestEndTime())
                    .examCode(exam.getExamCode())
                    .assignedAdmins(List.of()));

            Long totalContests = contestRepository.countContestsByExamAndSubject(
                    exam.getExamIdentifier(), subject.getName());
            Long questionsContested = contestRepository.countDistinctContestedQuestionsByExamAndSubject(
                    exam.getExamIdentifier(), subject.getName());

            SubjectResponseDto subjectDto = toSubjectDto(subject);
            subjectDto.setTotalContests(totalContests != null ? totalContests : 0L);
            subjectDto.setQuestionsContested(questionsContested != null ? questionsContested : 0L);

            subjectDtosByExamId
                    .computeIfAbsent(exam.getId(), k -> new ArrayList<>())
                    .add(subjectDto);
        }

        List<ExamDataResponse> result = new ArrayList<>(examBuilders.size());
        for (Map.Entry<Long, ExamDataResponse.ExamDataResponseBuilder> entry : examBuilders.entrySet()) {
            result.add(entry.getValue()
                    .subjects(subjectDtosByExamId.getOrDefault(entry.getKey(), List.of()))
                    .build());
        }
        return result;
    }

    private SubjectResponseDto toSubjectDto(Subject subject) {
        return SubjectResponseDto.builder()
                .id(subject.getId())
                .name(subject.getName())
                .subjectCode(subject.getSubjectCode())
                .totalNoOfQuestions(subject.getTotalNoOfQuestions())
                .minExpertsToBeAssigned(subject.getMinExpertsToBeAssigned())
                .maximumExpertsAllowed(subject.getMaximumExpertsAllowed())
                .build();
    }


    @Transactional
    public List<ExamData> createOrUpdateExamsWithSubjects(List<ExamDataCreateDTO> dtos) {

        List<ExamData> result = new ArrayList<>();

        for (ExamDataCreateDTO dto : dtos) {
            ExamData exam = createOrUpdateSingleExam(dto);
            result.add(exam);
        }

        return result;
    }


    private ExamData createOrUpdateSingleExam(ExamDataCreateDTO dto) {

        Optional<ExamData> existingOpt =
                examDataRepository.findByExamIdentifier(dto.getExamIdentifier());

        ExamData exam;
        //get user details from the UUID
        UserSearchDto userSearchDto = new UserSearchDto();
        userSearchDto.setUuid(dto.getRequestInfo().getUserInfo().getUserDetails().getUuid());
        List<User> users = authClientService.searchUsers(userSearchDto);
        String userStamp = users.getFirst().getUsername() + "_" + users.getFirst().getPhoneNo();

        if (existingOpt.isPresent()) {
            exam = existingOpt.get();

            exam.setExamName(dto.getExamName());
            exam.setExamYear(dto.getExamYear());
            exam.setExamDate(dto.getExamDate());
            exam.setExamCode(dto.getExamCode());
            if(exam.getCreatedByUserStamp() == null){
                exam.setUpdatedByUserStamp(userStamp);
            }else {
                exam.setCreatedByUserStamp(userStamp);
                exam.setUpdatedByUserStamp(userStamp);
            }
            exam.getSubjects().clear();
            addSubjectsToExam(exam, dto.getSubjects(),dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString());

        } else {
            exam = ExamData.builder()
                    .examName(dto.getExamName())
                    .examYear(dto.getExamYear())
                    .examIdentifier(dto.getExamIdentifier())
                    .examDate(dto.getExamDate())
                    .examCode(dto.getExamCode())
                    .createdByUserStamp(userStamp)
                    .updatedByUserStamp(userStamp)
                    .subjects(new ArrayList<>())
                    .build();

            addSubjectsToExam(exam, dto.getSubjects(), dto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString());
        }

        return examDataRepository.save(exam);
    }


//    @Transactional
//    public void mapToMasterQuestion(ProvisionalKeyUploadRequest request, MultipartFile file) throws Exception {
//
//        DataFormatter formatter = new DataFormatter();
//
//        String[] parts = request.getExamCode().split("-");
//        String examName = parts[0];
//        Integer examYear = Integer.valueOf(parts[1]);
//        String examIdentifier = request.getExamCode();
//
//        Subject subject = subjectRepository
//                .findBySubjectCode(request.getSubjectCode());
//        if (subject == null) {
//            throw  new ResourceNotFoundException("Subject not found");
//        }
//        validateSetNumberUniqueness(file,subject.getTotalNoOfQuestions());
//
//        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
//
//            Sheet sheet = workbook.getSheet("QUESTION_MAPPING");
//
//            for (Row row : sheet) {
//
//                if (row.getRowNum() == 0) continue; // skip header
//
//                if (row.getRowNum() > subject.getTotalNoOfQuestions()) break;
//
//                String setA = formatter.formatCellValue(row.getCell(0)).trim();
//                String setB = formatter.formatCellValue(row.getCell(1)).trim();
//                String setC = formatter.formatCellValue(row.getCell(2)).trim();
//                String setD = formatter.formatCellValue(row.getCell(3)).trim();
//
//                if (setA.isEmpty()) continue;
//
//                String masterQnCode = String.format("%s_%d_%s_%03d",
//                        examName,
//                        examYear,
//                        subject.getSubjectCode(),
//                        Integer.valueOf(setA));
//
//                // UPSERT CALL (Insert or Update automatically)
//                masterQuestionRepository.upsertMasterQuestion(
//                        masterQnCode,
//                        examName,
//                        examYear,
//                        examIdentifier,
//                        subject.getId(),
//                        Integer.valueOf(setA),
//                        Integer.valueOf(setB),
//                        Integer.valueOf(setC),
//                        Integer.valueOf(setD)
//                );
//            }
//        }
//    }


    //    @Transactional
//    public void upload(ProvisionalKeyUploadRequest request, MultipartFile file) throws Exception {
//
//        DataFormatter formatter = new DataFormatter();
//
//        String[] parts = request.getExamCode().split("-");
//        String examName = parts[0];
//        Integer examYear = Integer.valueOf(parts[1]);
//        String examIdentifier = request.getExamCode();
//
//        Subject subject = subjectRepository.findBySubjectCode(request.getSubjectCode());
//        validateProvisionalKeyExcel(file,subject.getTotalNoOfQuestions());
//
//        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
//
//            Sheet sheet = workbook.getSheetAt(0);
//
//            for (Row row : sheet) {
//
//                if (row.getRowNum() == 0) continue;
//
//                String setA = formatter.formatCellValue(row.getCell(0)).trim();
//                String provisionalAnswer = formatter.formatCellValue(row.getCell(1)).trim();
//                String questionText = formatter.formatCellValue(row.getCell(2)).trim();
//                if (subject.getTotalNoOfQuestions()<Integer.parseInt(setA)) break;
//                if (setA.isEmpty() || provisionalAnswer.isEmpty()) continue;
//
//                String masterQnCode = String.format("%s_%d_%s_%03d",
//                        examName,
//                        examYear,
//                        subject.getSubjectCode(),
//                        Integer.valueOf(setA));
//
//                // Check if mapping exists & sets are complete
//                boolean mappingComplete =
//                        masterQuestionRepository.isMappingComplete(masterQnCode);
//
//                if (mappingComplete) {
//
//                    // UPDATE only key_answer
//                    masterQuestionRepository.updateKeyAnswer(
//                            masterQnCode,
//                            provisionalAnswer,
//                            questionText
//                    );
//
//                } else {
//
//                    // INSERT basic record (without setB,C,D)
//                    masterQuestionRepository.insertBasicMasterQuestion(
//                            masterQnCode,
//                            examName,
//                            examYear,
//                            examIdentifier,
//                            subject.getId(),
//                            Integer.valueOf(setA),
//                            provisionalAnswer,
//                            questionText
//                    );
//                }
//            }
//        }
//    }


    public boolean validateExcelRoleId(MultipartFile file, List<String> validRoleIds) throws Exception {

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
                if (!role.isEmpty() && validRoleIds.stream().noneMatch(r -> r.equalsIgnoreCase(role))) {
                    return false;
                }
            }
        }

        return true;
    }

    @Transactional
    public ResponseEntity<?> bulkCreateAdminUsers(
            MultipartFile file,
            String actionType,
            String deleteTestUsers
    ) {

        try {

            boolean validateExcel = validateExcelRoleId(file, List.of("ADMIN", "VIEWER"));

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

            // Convert file → ByteArrayResource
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

            String url = userServiceHost
                    + userServiceCtx
                    + userBulkCreate;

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
                  "message":"Admin bulk user creation failed.Check whether you are uploading valid excel file.",
                  "errors":null
                }
                """.getBytes());
        }
    }

    public Map<String, Object> flushExamData(String examIdentifier) {

        // Step 1: Validate exam exists + 2-year preservation
        ExamData exam = validateExamEligibleForFlush(examIdentifier);

        // Step 2: Delete exam-specific data only (NOT entire DB)
        Map<String, Integer> deletionCounts = dataClearRepository.deleteExamSpecificData(examIdentifier,exam.getId());

        // Step 3: Build response
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", "Exam data flushed successfully");
        result.put("examIdentifier", examIdentifier);
        result.put("examName", exam.getExamName());
        result.put("examYear", exam.getExamYear());
        result.put("deletionSummary", deletionCounts);
        result.put("timestamp", LocalDateTime.now().toString());
        return result;
    }


    //Returns ExamData for reuse in response
    private ExamData validateExamEligibleForFlush(String examIdentifier) {

        ExamData exam = examDataRepository.findByExamIdentifier(examIdentifier)
                .orElseThrow(() -> new CustomException(
                        "EXAM_NOT_FOUND",
                        "No exam found with examIdentifier: " + examIdentifier
                ));

        LocalDate examDate = exam.getExamDate();
        if (examDate == null) {
            throw new CustomException(
                    "INVALID_EXAM_DATA",
                    "Exam date is missing for examIdentifier: " + examIdentifier
            );
        }

        LocalDate minimumFlushDate = examDate.plusYears(MINIMUM_PRESERVE_YEARS);
        LocalDate today = LocalDate.now();

        log.info("Exam: {} | Exam Date: {} | Minimum Flush Date: {} | Today: {}",
                examIdentifier, examDate, minimumFlushDate, today);

        if (today.isBefore(minimumFlushDate)) {
            long monthsRemaining = ChronoUnit.MONTHS.between(today, minimumFlushDate);
            long daysRemaining = ChronoUnit.DAYS.between(today, minimumFlushDate);

            throw new CustomException(
                    "MINIMUM_PRESERVATION_NOT_COMPLETED",
                    String.format(
                            //"Cannot flush data for examIdentifier '%s'. " +
                            "Minimum preservation period of %d years not completed. " +
                                    "Exam held on: %s. Eligible for flush after: %s. " +
                                    "Remaining: %d months (%d days).",
                            //examIdentifier,
                            MINIMUM_PRESERVE_YEARS,
                            examDate, minimumFlushDate,
                            monthsRemaining, daysRemaining
                    )
            );
        }

        log.info("Exam {} passed preservation validation. Eligible for flush.", examIdentifier);
        return exam;
    }


    public boolean isValidFlushSecret(String secret) {
        return configuredFlushSecret != null && configuredFlushSecret.equals(secret);
    }

    public Map<String, Object> flushAllExportFiles(String exportStoragePath) {
        List<ExamData> allExams = examDataRepository.findAll();
        if (allExams.isEmpty()) {
            throw new CustomException("NO_EXAMS", "No exams found in the database.");
        }

        java.nio.file.Path exportDir = java.nio.file.Paths.get(exportStoragePath);
        List<String> deletedFiles = new ArrayList<>();
        List<String> notFoundFiles = new ArrayList<>();

        for (ExamData exam : allExams) {
            String globPattern = exam.getExamIdentifier() + "-" + exam.getExamYear() + "-*.zip";
            boolean foundAny = false;
            try (java.nio.file.DirectoryStream<java.nio.file.Path> ds =
                         java.nio.file.Files.newDirectoryStream(exportDir, globPattern)) {
                for (java.nio.file.Path filePath : ds) {
                    foundAny = true;
                    try {
                        java.nio.file.Files.delete(filePath);
                        deletedFiles.add(filePath.getFileName().toString());
                        log.info("Deleted export file: {}", filePath);
                    } catch (Exception e) {
                        log.warn("Failed to delete file: {} — {}", filePath, e.getMessage());
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to list export files for pattern {} — {}", globPattern, e.getMessage());
            }
            if (!foundAny) {
                notFoundFiles.add(globPattern);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        if (deletedFiles.isEmpty()) {
            result.put("message", "No exported ZIP files found to delete.");
        } else {
            result.put("message", deletedFiles.size() + " export file(s) deleted successfully.");
        }
        result.put("deletedFiles", deletedFiles);
        result.put("deletedCount", deletedFiles.size());
        result.put("timestamp", LocalDateTime.now().toString());
        return result;
    }

    public Map<String, Object> flushExportFile(String exportStoragePath, String examIdentifier, Object examYear) {
        String globPattern = examIdentifier + "-" + examYear + "-*.zip";
        java.nio.file.Path exportDir = java.nio.file.Paths.get(exportStoragePath);

        List<java.nio.file.Path> matches = new ArrayList<>();
        try (java.nio.file.DirectoryStream<java.nio.file.Path> ds =
                     java.nio.file.Files.newDirectoryStream(exportDir, globPattern)) {
            for (java.nio.file.Path p : ds) matches.add(p);
        } catch (Exception e) {
            throw new CustomException("FLUSH_EXPORT_FAILED",
                    "Failed to list export files: " + e.getMessage());
        }

        if (matches.isEmpty()) {
            throw new CustomException("FILE_NOT_FOUND",
                    "No exported file found for exam '" + examIdentifier + "' year " + examYear);
        }

        List<String> deletedFiles = new ArrayList<>();
        for (java.nio.file.Path filePath : matches) {
            try {
                java.nio.file.Files.delete(filePath);
                deletedFiles.add(filePath.getFileName().toString());
                log.info("Deleted export file: {}", filePath);
            } catch (Exception e) {
                throw new CustomException("FLUSH_EXPORT_FAILED",
                        "Failed to delete file " + filePath.getFileName() + ": " + e.getMessage());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", deletedFiles.size() + " export file(s) deleted successfully.");
        result.put("deletedFiles", deletedFiles);
        result.put("timestamp", LocalDateTime.now().toString());
        return result;
    }




//    private void validateSetNumberUniqueness(MultipartFile file, Integer totalNoOfQuestions) throws Exception {
//
//        Set<Integer> setANumbers = new HashSet<>();
//        Set<Integer> setBNumbers = new HashSet<>();
//        Set<Integer> setCNumbers = new HashSet<>();
//        Set<Integer> setDNumbers = new HashSet<>();
//
//        DataFormatter formatter = new DataFormatter();
//
//        int dataRowCount = 0;
//
//        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
//
//            Sheet sheet = workbook.getSheet("QUESTION_MAPPING");
//
//            if (sheet == null) {
//                throw new RuntimeException("Sheet 'QUESTION_MAPPING' not found in Excel");
//            }
//
//            for (Row row : sheet) {
//
//                if (row.getRowNum() == 0) continue; // skip header
//
//                String setAStr = formatter.formatCellValue(row.getCell(0)).trim();
//                String setBStr = formatter.formatCellValue(row.getCell(1)).trim();
//                String setCStr = formatter.formatCellValue(row.getCell(2)).trim();
//                String setDStr = formatter.formatCellValue(row.getCell(3)).trim();
//
//                // Skip completely empty rows
//                if (setAStr.isEmpty() && setBStr.isEmpty() && setCStr.isEmpty() && setDStr.isEmpty()) {
//                    continue;
//                }
//
//                dataRowCount++;
//
//                if (setAStr.isEmpty() || setBStr.isEmpty() || setCStr.isEmpty() || setDStr.isEmpty()) {
//                    throw new RuntimeException("Set numbers cannot be empty at row: " + (row.getRowNum() + 1));
//                }
//
//                Integer setA = Integer.valueOf(setAStr);
//                Integer setB = Integer.valueOf(setBStr);
//                Integer setC = Integer.valueOf(setCStr);
//                Integer setD = Integer.valueOf(setDStr);
//
//                // Range validation
//                if (setA < 1 || setA > totalNoOfQuestions) {
//                    throw new RuntimeException("Set A number out of range at row " + (row.getRowNum() + 1) + ": " + setA);
//                }
//                if (setB < 1 || setB > totalNoOfQuestions) {
//                    throw new RuntimeException("Set B number out of range at row " + (row.getRowNum() + 1) + ": " + setB);
//                }
//                if (setC < 1 || setC > totalNoOfQuestions) {
//                    throw new RuntimeException("Set C number out of range at row " + (row.getRowNum() + 1) + ": " + setC);
//                }
//                if (setD < 1 || setD > totalNoOfQuestions) {
//                    throw new RuntimeException("Set D number out of range at row " + (row.getRowNum() + 1) + ": " + setD);
//                }
//
//                // Duplicate validation
//                if (!setANumbers.add(setA)) {
//                    throw new RuntimeException("Duplicate Set A number found: " + setA);
//                }
//
//                if (!setBNumbers.add(setB)) {
//                    throw new RuntimeException("Duplicate Set B number found: " + setB);
//                }
//
//                if (!setCNumbers.add(setC)) {
//                    throw new RuntimeException("Duplicate Set C number found: " + setC);
//                }
//
//                if (!setDNumbers.add(setD)) {
//                    throw new RuntimeException("Duplicate Set D number found: " + setD);
//                }
//            }
//
//            // Question count validation
//            if (dataRowCount < totalNoOfQuestions) {
//                throw new RuntimeException(
//                        "Less questions uploaded. Expected: " + totalNoOfQuestions +
//                                ", Found: " + dataRowCount
//                );
//            }
//
//            if (dataRowCount > totalNoOfQuestions) {
//                throw new RuntimeException(
//                        "More questions uploaded than allowed. Expected: " + totalNoOfQuestions +
//                                ", Found: " + dataRowCount
//                );
//            }
//        }
//    }
//
//
//    private void validateProvisionalKeyExcel(MultipartFile file, Integer totalNoOfQuestions) throws Exception {
//
//        Set<Integer> setANumbers = new HashSet<>();
//        DataFormatter formatter = new DataFormatter();
//        int dataRowCount = 0;
//
//        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
//
//            Sheet sheet = workbook.getSheetAt(0);
//            if (sheet == null) {
//                throw new RuntimeException("Excel sheet not found");
//            }
//
//            for (Row row : sheet) {
//                if (row.getRowNum() == 0) continue; // header
//
//                String setAStr = formatter.formatCellValue(row.getCell(0)).trim();
//                String answer  = formatter.formatCellValue(row.getCell(1)).trim();
//
//                // skip fully empty rows
//                if (setAStr.isEmpty() && answer.isEmpty()) continue;
//
//                dataRowCount++;
//
//                if (setAStr.isEmpty()) {
//                    throw new RuntimeException("Set A number cannot be empty at row: " + (row.getRowNum() + 1));
//                }
//
//                Integer setA = Integer.valueOf(setAStr);
//
//                // Range: 1..totalNoOfQuestions
//                if (setA < 1 || setA > totalNoOfQuestions) {
//                    throw new RuntimeException(
//                            "Set A number out of range at row " + (row.getRowNum() + 1) +
//                                    ". Value: " + setA + ", Allowed: 1 to " + totalNoOfQuestions
//                    );
//                }
//
//                // Duplicate check
//                if (!setANumbers.add(setA)) {
//                    throw new RuntimeException("Duplicate Set A number found: " + setA);
//                }
//
//                // ---- Answer option validation (ONLY Capital A/B/C/D) ----
//                if (answer.isEmpty()) {
//                    throw new RuntimeException("Answer option cannot be empty at row: " + (row.getRowNum() + 1));
//                }
//
//                if (!answer.equals("A") &&
//                        !answer.equals("B") &&
//                        !answer.equals("C") &&
//                        !answer.equals("D")) {
//
//                    throw new RuntimeException(
//                            "Invalid answer option at row " + (row.getRowNum() + 1) +
//                                    ". Only capital A, B, C, D are allowed. Found: " + answer
//                    );
//                }
//
//            }
//
//            // Question count must match exactly
//            if (dataRowCount < totalNoOfQuestions) {
//                throw new RuntimeException(
//                        "Less provisional keys uploaded. Expected: " +
//                                totalNoOfQuestions + ", Found: " + dataRowCount
//                );
//            }
//
//            if (dataRowCount > totalNoOfQuestions) {
//                throw new RuntimeException(
//                        "More provisional keys uploaded than allowed. Expected: " +
//                                totalNoOfQuestions + ", Found: " + dataRowCount
//                );
//            }
//
//            // coverage check: all numbers 1...N present exactly once
//            if (setANumbers.size() != totalNoOfQuestions) {
//                throw new RuntimeException(
//                        "All questions from 1 to " + totalNoOfQuestions +
//                                " must be present exactly once."
//                );
//            }
//        }
//    }
//


    /**
     * Build contest summary for a given exam + subject.
     * Returns per-question contest counts and option distribution (mapped to Series A).
     */
    @Transactional(readOnly = true)
    public ContestSummaryResponse getContestSummary(String examIdentifier, String subjectName) {
        // Find the exam
        ExamData exam = examDataRepository.findByExamIdentifier(examIdentifier)
                .orElseThrow(() -> new ResourceNotFoundException("Exam not found: " + examIdentifier));

        // Find the subject under this exam
        Subject subject = exam.getSubjects().stream()
                .filter(s -> s.getName().equalsIgnoreCase(subjectName))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found: " + subjectName));

        // Get all master questions for this exam + subject, ordered by setANo
        List<MasterQuestion> masterQuestions = masterQuestionRepository
                .findBySubjectIdOrderByMasterQnCodeAsc(subject.getId());

        // Build per-question detail with option distribution
        List<ContestSummaryResponse.QuestionContestDetail> questionDetails = new ArrayList<>();
        long totalContestsSum = 0;
        long questionsWithContests = 0;

        for (MasterQuestion mq : masterQuestions) {
            String code = mq.getMasterQnCode();
            long contestCount = contestRepository.countByMasterQnCodeAndIsDraftFalse(code);

            if (contestCount == 0) continue; // only include questions that have contests

            // Get option distribution
            List<Object[]> distribution = contestRepository.findOptionDistribution(code);
            long optA = 0, optB = 0, optC = 0, optD = 0, optN = 0;
            for (Object[] row : distribution) {
                String opt = (String) row[0];
                long cnt = (Long) row[1];
                switch (opt) {
                    case "A" -> optA = cnt;
                    case "B" -> optB = cnt;
                    case "C" -> optC = cnt;
                    case "D" -> optD = cnt;
                    case "N" -> optN = cnt;
                }
            }

            questionDetails.add(ContestSummaryResponse.QuestionContestDetail.builder()
                    .questionNo(mq.getSetANo())
                    .masterQnCode(code)
                    .totalContests(contestCount)
                    .keyAnswer(mq.getKeyAnswer())
                    .optionA(optA)
                    .optionB(optB)
                    .optionC(optC)
                    .optionD(optD)
                    .optionN(optN)
                    .build());

            totalContestsSum += contestCount;
            questionsWithContests++;
        }

        // Sort by question number (setANo)
        questionDetails.sort(Comparator.comparingInt(ContestSummaryResponse.QuestionContestDetail::getQuestionNo));

        return ContestSummaryResponse.builder()
                .examName(exam.getExamName())
                .examIdentifier(examIdentifier)
                .subject(subjectName)
                .totalQuestions(subject.getTotalNoOfQuestions())
                .questionsContested(questionsWithContests)
                .totalContests(totalContestsSum)
                .questions(questionDetails)
                .build();
    }

}
