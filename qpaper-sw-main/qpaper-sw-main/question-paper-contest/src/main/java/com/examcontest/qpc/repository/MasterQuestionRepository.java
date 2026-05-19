package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.MasterQuestion;
import com.examcontest.qpc.entity.Subject;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MasterQuestionRepository extends JpaRepository<MasterQuestion, Long> {
    Optional<MasterQuestion> findByExamNameAndExamYearAndSetANo(
            String examName, Integer examYear, Integer setANo);

    List<MasterQuestion> findByExamNameAndExamYearOrderBySetANo(
            String examName, Integer examYear);

    Optional<MasterQuestion> findByMasterQnCode(String masterQnCode);

    // Check if masterQnCode exists
    boolean existsByMasterQnCode(String masterQnCode);



    // NEW METHOD: Find by exam, year, subject, and setANo
    Optional<MasterQuestion> findByExamNameAndExamYearAndSubjectAndSetANo(
            String examName,
            Integer examYear,
            Subject subject,
            Integer setANo
    );


    @Query("SELECT MAX(m.setANo) FROM MasterQuestion m WHERE m.examName = :examName AND m.examYear = :examYear AND m.subject = :subject")
    Integer findMaxSetANoByExamNameAndExamYearAndSubject(
            @Param("examName") String examName,
            @Param("examYear") Integer examYear,
            @Param("subject") Subject subject
    );

    List<MasterQuestion> findByExamNameAndExamYearAndSubject(
            String examName,
            Integer examYear,
            Subject subject
    );


    @Query("SELECT MAX(m.setANo) FROM MasterQuestion m WHERE m.examName = :examName AND m.examYear = :examYear")
    Integer findMaxSetANoByExamNameAndExamYear(
            @Param("examName") String examName,
            @Param("examYear") Integer examYear
    );

    List<MasterQuestion> findAll();

    List<MasterQuestion> findBySubject(Subject subject);

    boolean existsByExamNameAndExamYearAndSubjectAndSetBNoAndIdNot(String examName, Integer examYear, Subject subject, Integer requestedNo, long l);

    boolean existsByExamNameAndExamYearAndSubjectAndSetBNo(String examName, Integer examYear, Subject subject, Integer requestedNo);

    boolean existsByExamNameAndExamYearAndSubjectAndSetCNo(String examName, Integer examYear, Subject subject, Integer requestedNo);

    boolean existsByExamNameAndExamYearAndSubjectAndSetDNo(String examName, Integer examYear, Subject subject, Integer requestedNo);

    List<MasterQuestion> findByExamIdentifierAndSubject_Name(String examIdentifier, String subjectName);

    List<MasterQuestion> findByExamIdentifier(String examIdentifier);

    @Modifying
    @Transactional
    @Query(value = """
    INSERT INTO master_questions (
        master_qn_code,
        exam_name,
        exam_year,
        exam_identifier,
        subject_id,
        set_a_no,
        set_b_no,
        set_c_no,
        set_d_no,
        created_at
    )
    VALUES (
        :masterQnCode,
        :examName,
        :examYear,
        :examIdentifier,
        :subjectId,
        :setA,
        :setB,
        :setC,
        :setD,
        NOW()
    )
    ON CONFLICT (master_qn_code)
    DO UPDATE SET
        set_b_no = EXCLUDED.set_b_no,
        set_c_no = EXCLUDED.set_c_no,
        set_d_no = EXCLUDED.set_d_no,
        updated_at = NOW()
    """, nativeQuery = true)
    void upsertMasterQuestion(
            String masterQnCode,
            String examName,
            Integer examYear,
            String examIdentifier,
            Long subjectId,
            Integer setA,
            Integer setB,
            Integer setC,
            Integer setD
    );


    @Query(value = """
    SELECT COUNT(*) > 0
    FROM master_questions
    WHERE master_qn_code = :masterQnCode
      AND set_a_no IS NOT NULL
      AND set_b_no IS NOT NULL
      AND set_c_no IS NOT NULL
      AND set_d_no IS NOT NULL
    """, nativeQuery = true)
    boolean isMappingComplete(@Param("masterQnCode") String masterQnCode);

    @Query(value = """
    SELECT COUNT(*) > 0
    FROM master_questions
    WHERE master_qn_code = :masterQnCode
      AND key_answer IS NOT NULL
    """, nativeQuery = true)
    boolean isKeyUploaded(@Param("masterQnCode") String masterQnCode);

    @Modifying
    @Transactional
    @Query(value = """
    UPDATE master_questions
    SET key_answer = :answer,
        updated_at = NOW(),
        question_text = :questionText
    WHERE master_qn_code = :masterQnCode
    """, nativeQuery = true)
    void updateKeyAnswer(@Param("masterQnCode") String masterQnCode,
                         @Param("answer") String answer,
                         @Param("questionText") String questionText);



    @Modifying
    @Transactional
    @Query(value = """
    INSERT INTO master_questions (
        master_qn_code,
        exam_name,
        exam_year,
        exam_identifier,
        subject_id,
        set_a_no,
        key_answer,
        question_text,
        created_at
    )
    VALUES (
        :masterQnCode,
        :examName,
        :examYear,
        :examIdentifier,
        :subjectId,
        :setA,
        :answer,
        :questionText,
        NOW()
    )
    ON CONFLICT (master_qn_code) DO NOTHING
    """, nativeQuery = true)
    void insertBasicMasterQuestion(
            String masterQnCode,
            String examName,
            Integer examYear,
            String examIdentifier,
            Long subjectId,
            Integer setA,
            String answer,
            String questionText
    );


    List<MasterQuestion> findByMasterQnCodeIn(List<String> assignedQnCodes);

    @Query("SELECT mq FROM MasterQuestion mq JOIN FETCH mq.subject s JOIN FETCH s.examData WHERE mq.masterQnCode IN :codes")
    List<MasterQuestion> findAllWithSubjectAndExamDataByMasterQnCodeIn(@Param("codes") List<String> codes);

    List<MasterQuestion> findByExamIdentifierAndExamYearAndSubject(String examIdentifier, Integer examYear, Subject subject);


    List<MasterQuestion> findBySubjectIdOrderByMasterQnCodeAsc(Long subjectId);

    void deleteBySubjectIdAndSetANoGreaterThan(Long subjectId, Integer setANo);

    @Modifying
    @Query("DELETE FROM MasterQuestion mq WHERE mq.subject.id = :subjectId AND mq.setANo > :maxSetNo")
    void deleteExcessQuestions(@Param("subjectId") Long subjectId, @Param("maxSetNo") Integer maxSetNo);


    void deleteBySubjectId(Long id);


    // In MasterQuestionRepository

    @Query("""
    SELECT mq.masterQnCode
    FROM MasterQuestion mq
    WHERE mq.examIdentifier = :examIdentifier
      AND mq.subject.subjectCode = :subjectCode
      AND mq.setANo = :qnNum
""")
    String findMasterQnCodeBySetANo(
            @Param("examIdentifier") String examIdentifier,
            @Param("subjectCode") String subjectCode,
            @Param("qnNum") Integer qnNum);

    @Query("""
    SELECT mq.masterQnCode
    FROM MasterQuestion mq
    WHERE mq.examIdentifier = :examIdentifier
      AND mq.subject.subjectCode = :subjectCode
      AND mq.setBNo = :qnNum
""")
    String findMasterQnCodeBySetBNo(@Param("examIdentifier") String examIdentifier,
                                    @Param("subjectCode") String subjectCode,
                                    @Param("qnNum") Integer qnNum);   // same pattern, change setBNo

    @Query("""
    SELECT mq.masterQnCode
    FROM MasterQuestion mq
    WHERE mq.examIdentifier = :examIdentifier
      AND mq.subject.subjectCode = :subjectCode
      AND mq.setCNo = :qnNum
""")
    String findMasterQnCodeBySetCNo(@Param("examIdentifier") String examIdentifier,
                                    @Param("subjectCode") String subjectCode,
                                    @Param("qnNum") Integer qnNum);

    @Query("""
    SELECT mq.masterQnCode
    FROM MasterQuestion mq
    WHERE mq.examIdentifier = :examIdentifier
      AND mq.subject.subjectCode = :subjectCode
      AND mq.setDNo = :qnNum
""")
    String findMasterQnCodeBySetDNo(@Param("examIdentifier") String examIdentifier,
                                    @Param("subjectCode") String subjectCode,
                                    @Param("qnNum") Integer qnNum);

    List<MasterQuestion> findAllByExamIdentifier(String examIdentifier);

    void deleteAllByMasterQnCode(String s);
}