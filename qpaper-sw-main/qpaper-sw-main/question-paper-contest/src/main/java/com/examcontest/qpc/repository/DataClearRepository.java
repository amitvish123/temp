package com.examcontest.qpc.repository;


import com.examcontest.qpc.dto.request.DownloadRequestDto;
import com.examcontest.qpc.entity.*;
import com.examcontest.qpc.exception.CustomException;
import com.examcontest.qpc.service.CandidateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Repository
public class DataClearRepository {
    private final ContestRepository contestRepository;
    private final ContestFileRepository contestFileRepository;
    private final AdminDecisionRepository adminDecisionRepository;
    private final AdminToSubjectRepository adminToSubjectRepository;
    private final ApproverRepository approverRepository;
    private final ExamDataRepository examDataRepository;
    private final ExpertRepository expertRepository;
    private final ExpertReviewRepository expertReviewRepository;
    private final FinalSubmissionRepository finalSubmissionRepository;
    private final MasterQuestionRepository masterQuestionRepository;
    private final QuestionApproverMappingRepository questionApproverMappingRepository;
    private final QuestionExpertMappingRepository questionExpertMappingRepository;
    private final ResolutionRepository resolutionRepository;
    private final SubjectRepository subjectRepository;
    private final SubSubjectRepository subSubjectRepository;
    private final CandidateService candidateService;

    private final JdbcTemplate jdbcTemplate = new JdbcTemplate();

    private static final List<String> SEQUENCES = List.of(
            "exam_data_id_seq", "subjects_id_seq", "sub_subjects_id_seq",
            "admin_to_subject_id_seq", "master_questions_id_seq", "admin_decisions_id_seq",
            "contests_id_seq", "contest_files_id_seq", "final_submissions_id_seq",
            "experts_id_seq", "expert_reviews_id_seq", "question_expert_mapping_id_seq",
            "question_approver_mapping_id_seq", "resolutions_id_seq", "approvers_id_seq"
    );


    @Transactional
    public  Map<String, Integer> deleteExamSpecificData(String examIdentifier, Long examId) {
        Map<String, Integer> counts = new LinkedHashMap<>();

        // ================================================
        // STEP 1: DELETE MAIN TABLES (child → parent order)
        // ================================================
        ExamData examData = examDataRepository.findByExamIdentifier(examIdentifier)
                .orElseThrow(() -> new CustomException(
                        "EXAM_NOT_FOUND",
                        "No exam found with examIdentifier: " + examIdentifier
                ));

//        // 1. contest_files → via contest_id → contests.id → exam_identifier (1+N)
//        Set<Long> contestIds = contestRepository.findAllByExamIdentifier(examIdentifier)
//                .stream()
//                .map(Contest::getId)
//                .collect(Collectors.toSet());
//        contestIds.forEach(contestFileRepository::deleteByContestId);

        // 2. contests → exam_identifier
        List<Contest> contests = contestRepository.findAllByExamIdentifier(examIdentifier);

        contests.forEach(contest -> {
            List<ContestFile> contestFiles = contestFileRepository.findByContestId(contest.getId());

            Set<String> fileStoreIds = contestFiles.stream()
                    .map(ContestFile::getFileStoreId)
                    .collect(Collectors.toSet());

            fileStoreIds.forEach(fileStoreId -> {
                DownloadRequestDto dto = DownloadRequestDto.builder()
                        .fileStoreId(fileStoreId)
                        .examIdentifier(contest.getExamIdentifier())
                        .build();
                candidateService.deleteFile(dto, contest.getCandidateUrn());
                contestFileRepository.deleteByContestId(contest.getId());
            });
        });
        contestRepository.deleteAllByExamIdentifier(examIdentifier);

        // 3. final_submissions → exam_name (exam_identifier IS exam_name here)
        finalSubmissionRepository.deleteAllByExamNameAndExamYear(
                examData.getExamName(),
                Integer.valueOf(examData.getExamYear())
        );

        // 4. expert_reviews → master_qn_code → master_questions.exam_identifier (1+N)
        Set<String> masterQuestionsList = masterQuestionRepository.findAllByExamIdentifier(examIdentifier)
                .stream()
                .map(MasterQuestion::getMasterQnCode)
                .collect(Collectors.toSet());
        masterQuestionsList.forEach(expertReviewRepository::deleteAllByMasterQnCode);

        // 5. resolutions → master_qn_code FK → master_questions.master_qn_code (1+N)
        masterQuestionsList.forEach(resolutionRepository::deleteAllByMasterQnCode);

        // 6. admin_decisions → master_qn_id → master_questions.id (1+N)
        Set<Long> masterQuestionIds = masterQuestionRepository.findAllByExamIdentifier(examIdentifier)
                .stream()
                .map(MasterQuestion::getId)
                .collect(Collectors.toSet());
        masterQuestionIds.forEach(adminDecisionRepository::deleteAllByMasterQnId);

        // 7. question_expert_mapping → master_qn_code → master_questions (1+N)
        masterQuestionsList.forEach(questionExpertMappingRepository::deleteAllByMasterQnCode);

        // 8. question_approver_mapping → master_qn_code → master_questions (1+N)
        masterQuestionsList.forEach(questionApproverMappingRepository::deleteAllByMasterQnCode);

        // 9. master_questions → exam_identifier
        masterQuestionsList.forEach(masterQuestionRepository::deleteAllByMasterQnCode);

        // 10. sub_subjects → subject_id → subjects.id → exam_data_id (1+N)
        Set<Long> subjectIds = subjectRepository.findAllByExamDataId(examId)
                .stream()
                .map(Subject::getId)
                .collect(Collectors.toSet());
        subjectIds.forEach(subSubjectRepository::deleteAllBySubjectId);

        // 10b. admin_to_subject → subject_id → subjects.id (must clear before subjects
        //      since subjects_id FK cascades, and we also want the audit trigger to fire here)
        adminToSubjectRepository.deleteBySubject_ExamData_Id(examId);

        // 11. subjects → exam_data_id → exam_data.id
        subjectRepository.deleteAllByExamDataId(examId);

        // 12. exam_data → id (last — parent of all)
        examDataRepository.deleteById(examId);

        // 14. approvers
        approverRepository.deleteAll();

        // 15. experts
        expertRepository.deleteAll();

        // 16. reset sequences
//        List<String> failedSequences = new ArrayList<>();
//        failedSequences = resetSequences();

        counts.put("Main Tables Deleted:",15);
        //counts.put("Failed Reset Sequences:",failedSequences.size());

        /*
        // ================================================
        // STEP 2: DELETE AUDIT TABLES for this exam
        // ================================================

        // 1. contest_files_audit → contest_id (no FK but store contest_id)
        int contestFilesAudit = jdbcTemplate.update("""
        DELETE FROM contest_files_audit
        WHERE contest_id IN (
            SELECT id FROM contests_audit WHERE exam_identifier = ?
        )
    """, examIdentifier);
        counts.put("contestFilesAudit", contestFilesAudit);
        log.info("Deleted contestFilesAudit: {}", contestFilesAudit);

        // 2. contests_audit → exam_identifier
        int contestsAudit = jdbcTemplate.update(
                "DELETE FROM contests_audit WHERE exam_identifier = ?",
                examIdentifier);
        counts.put("contestsAudit", contestsAudit);
        log.info("Deleted contestsAudit: {}", contestsAudit);

        // 3. final_submissions_audit → exam_year (match via exam_data)
        int finalSubmissionsAudit = jdbcTemplate.update("""
        DELETE FROM final_submissions_audit
        WHERE exam_year = (
            SELECT CAST(exam_year AS INTEGER)
            FROM exam_data_audit
            WHERE exam_identifier = ?
            LIMIT 1
        )
    """, examIdentifier);
        counts.put("finalSubmissionsAudit", finalSubmissionsAudit);
        log.info("Deleted finalSubmissionsAudit: {}", finalSubmissionsAudit);

        // 4. expert_reviews_audit → master_qn_code
        int expertReviewsAudit = jdbcTemplate.update("""
        DELETE FROM expert_reviews_audit
        WHERE master_qn_code IN (
            SELECT master_qn_code FROM master_questions_audit
            WHERE exam_identifier = ?
        )
    """, examIdentifier);
        counts.put("expertReviewsAudit", expertReviewsAudit);
        log.info("Deleted expertReviewsAudit: {}", expertReviewsAudit);

        // 5. resolutions_audit → master_qn_code
        int resolutionsAudit = jdbcTemplate.update("""
        DELETE FROM resolutions_audit
        WHERE master_qn_code IN (
            SELECT master_qn_code FROM master_questions_audit
            WHERE exam_identifier = ?
        )
    """, examIdentifier);
        counts.put("resolutionsAudit", resolutionsAudit);
        log.info("Deleted resolutionsAudit: {}", resolutionsAudit);

        // 6. admin_decisions_audit → master_qn_id
        int adminDecisionsAudit = jdbcTemplate.update("""
        DELETE FROM admin_decisions_audit
        WHERE master_qn_id IN (
            SELECT id FROM master_questions_audit
            WHERE exam_identifier = ?
        )
    """, examIdentifier);
        counts.put("adminDecisionsAudit", adminDecisionsAudit);
        log.info("Deleted adminDecisionsAudit: {}", adminDecisionsAudit);

        // 7. question_expert_mapping_audit → master_qn_code
        int qemAudit = jdbcTemplate.update("""
        DELETE FROM question_expert_mapping_audit
        WHERE master_qn_code IN (
            SELECT master_qn_code FROM master_questions_audit
            WHERE exam_identifier = ?
        )
    """, examIdentifier);
        counts.put("questionExpertMappingsAudit", qemAudit);
        log.info("Deleted questionExpertMappingsAudit: {}", qemAudit);

        // 8. question_approver_mapping_audit → master_qn_code
        int qamAudit = jdbcTemplate.update("""
        DELETE FROM question_approver_mapping_audit
        WHERE master_qn_code IN (
            SELECT master_qn_code FROM master_questions_audit
            WHERE exam_identifier = ?
        )
    """, examIdentifier);
        counts.put("questionApproverMappingsAudit", qamAudit);
        log.info("Deleted questionApproverMappingsAudit: {}", qamAudit);

        // 9. master_questions_audit → exam_identifier
        int masterQuestionsAudit = jdbcTemplate.update(
                "DELETE FROM master_questions_audit WHERE exam_identifier = ?",
                examIdentifier);
        counts.put("masterQuestionsAudit", masterQuestionsAudit);
        log.info("Deleted masterQuestionsAudit: {}", masterQuestionsAudit);

        // 10. sub_subjects_audit → subject_id
        int subSubjectsAudit = jdbcTemplate.update("""
        DELETE FROM sub_subjects_audit
        WHERE subject_id IN (
            SELECT id FROM subjects_audit WHERE exam_data_id = ?
        )
    """, examId);
        counts.put("subSubjectsAudit", subSubjectsAudit);
        log.info("Deleted subSubjectsAudit: {}", subSubjectsAudit);

        // 11. subjects_audit → exam_data_id
        int subjectsAudit = jdbcTemplate.update(
                "DELETE FROM subjects_audit WHERE exam_data_id = ?",
                examId);
        counts.put("subjectsAudit", subjectsAudit);
        log.info("Deleted subjectsAudit: {}", subjectsAudit);

        // 12. admin_to_subject_audit → subject_id (via subjects_audit.exam_data_id)
        int adminToSubjectAudit = jdbcTemplate.update("""
            DELETE FROM admin_to_subject_audit
            WHERE subject_id IN (
                SELECT id FROM subjects_audit WHERE exam_data_id = ?
            )
        """, examId);
        counts.put("adminToSubjectAudit", adminToSubjectAudit);
        log.info("Deleted adminToSubjectAudit: {}", adminToSubjectAudit);

        // 13. exam_data_audit → exam_identifier
        int examDataAudit = jdbcTemplate.update(
                "DELETE FROM exam_data_audit WHERE exam_identifier = ?",
                examIdentifier);
        counts.put("examDataAudit", examDataAudit);
        log.info("Deleted examDataAudit: {}", examDataAudit);

        //experts + approvers are SHARED across exams — NOT deleted
        // experts_audit and approvers_audit intentionally skipped
*/

        log.warn("Exam-specific deletion completed for examIdentifier: {} | Summary: {}",
                examIdentifier, counts);

        return counts;
    }

    public List<String> resetSequences() {
        List<String> failedSequences = new ArrayList<>();

        for (String seq : SEQUENCES) {
            try {
                jdbcTemplate.execute("ALTER SEQUENCE " + seq + " RESTART WITH 1");
                log.info("Reset sequence: {}", seq);
            } catch (Exception e) {
                log.warn("Could not reset sequence {}: {}", seq, e.getMessage());
                failedSequences.add(seq);
            }
        }

        return failedSequences;
    }
}
