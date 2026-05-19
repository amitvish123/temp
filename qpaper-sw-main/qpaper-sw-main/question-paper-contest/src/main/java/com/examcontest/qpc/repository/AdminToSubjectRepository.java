package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.AdminToSubject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AdminToSubjectRepository extends JpaRepository<AdminToSubject, Long> {

    Optional<AdminToSubject> findBySubject_Id(Long subjectId);

    @Query("""
        SELECT ats FROM AdminToSubject ats
        WHERE ats.subject.examData.examIdentifier = :examIdentifier
          AND ats.subject.name = :subjectName
    """)
    Optional<AdminToSubject> findByExamIdentifierAndSubjectName(
            @Param("examIdentifier") String examIdentifier,
            @Param("subjectName") String subjectName
    );

    // JOIN FETCH is deliberate: getAdminExams traverses subject + examData for each row.
    // Without it, we'd get 1 + N + N queries (N = assignments). With it, a single SELECT.
    @Query("""
        SELECT ats FROM AdminToSubject ats
        JOIN FETCH ats.subject s
        JOIN FETCH s.examData
        WHERE ats.adminUuid = :adminUuid
    """)
    List<AdminToSubject> findByAdminUuid(@Param("adminUuid") String adminUuid);

    List<AdminToSubject> findBySubject_ExamData_Id(Long examId);

    @Query("""
        SELECT CASE WHEN COUNT(ats) > 0 THEN true ELSE false END
        FROM AdminToSubject ats
        WHERE ats.adminUuid = :adminUuid
          AND ats.subject.examData.examIdentifier = :examIdentifier
          AND ats.subject.name = :subjectName
    """)
    boolean existsByAdminUuidAndExamIdentifierAndSubjectName(
            @Param("adminUuid") String adminUuid,
            @Param("examIdentifier") String examIdentifier,
            @Param("subjectName") String subjectName
    );

    void deleteBySubject_ExamData_Id(Long examId);
}
