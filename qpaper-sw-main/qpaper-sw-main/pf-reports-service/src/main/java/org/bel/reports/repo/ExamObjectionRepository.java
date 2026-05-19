package org.bel.reports.repo;

import org.bel.reports.entity.ExamObjection;
import org.bel.reports.entity.MasterQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;
import java.util.List;

public interface ExamObjectionRepository extends JpaRepository<ExamObjection, Integer> {

    @Query("""
    SELECT DISTINCT c FROM ExamObjection c
    LEFT JOIN FETCH c.contestFiles
    WHERE (c.createdAt BETWEEN :start AND :end OR c.createdAt IS NULL)
    AND (c.examIdentifier = :examIdentifier)
    AND (c.subject = :subject)
    AND (
            :questionNums IS NULL 
            OR c.qnNum IN :questionNums
        )
    ORDER BY c.qnNum ASC, c.createdAt DESC
""")
    List<ExamObjection> findObjectionsWithFilter(
            @Param("start") Timestamp start,
            @Param("end") Timestamp end,
            @Param("examIdentifier") String examIdentifier,
            @Param("subject") String subject,
            @Param("questionNums") List<Integer> questionNums
    );



    @Query("""
    SELECT DISTINCT c FROM ExamObjection c
    LEFT JOIN FETCH c.contestFiles
    WHERE (c.createdAt BETWEEN :start AND :end OR c.createdAt IS NULL)
    AND (c.examIdentifier = :examIdentifier)
    AND (c.subject = :subject)
    AND (
            :questionNums IS NULL 
            OR c.masterQnCode IN :questionNums
        )
    AND c.status IN ('SUBMITTED','RESOLVED')
   ORDER BY c.masterQnCode ASC, c.qnNum ASC, c.createdAt DESC
""")
    List<ExamObjection> findObjectionsWithFilter2(
            @Param("start") Timestamp start,
            @Param("end") Timestamp end,
            @Param("examIdentifier") String examIdentifier,
            @Param("subject") String subject,
            @Param("questionNums") List<String> questionNums
    );


    @Query("""
    SELECT mq.masterQnCode 
    FROM MasterQuestion mq
    WHERE mq.examIdentifier = :examIdentifier
    AND mq.subjectId = :subjectId
    AND mq.setANo = :questionNumber
""")
    String findMasterQnCodeFromSetA(
            String examIdentifier,
            Long subjectId,
            Integer questionNumber);

    @Query("SELECT COUNT(e) FROM ExamObjection e WHERE e.masterQnCode = :masterQnCode " +
            "AND e.createdAt BETWEEN :start AND :end " +
            "AND (:examIdentifier IS NULL OR e.examIdentifier = :examIdentifier) " +
            "AND (:subject IS NULL OR e.subject = :subject)")
    Integer countByMasterQnCode(
            @Param("masterQnCode") String masterQnCode,
            @Param("start") Timestamp start,
            @Param("end") Timestamp end,
            @Param("examIdentifier") String examIdentifier,
            @Param("subject") String subject
    );

    @Query("""
        SELECT DISTINCT c FROM ExamObjection c
        LEFT JOIN FETCH c.contestFiles
        WHERE c.masterQnCode = :masterQnCode
        AND c.status IN ('SUBMITTED','RESOLVED')
        ORDER BY c.createdAt DESC
    """)
    List<ExamObjection> findByMasterQnCodeAndStatusSubmittedOrResolved(@Param("masterQnCode") String masterQnCode);

}


