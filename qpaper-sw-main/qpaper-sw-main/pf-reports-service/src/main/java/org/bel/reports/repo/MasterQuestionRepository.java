package org.bel.reports.repo;

import org.bel.reports.entity.MasterQuestion;
import org.bel.reports.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;


public interface MasterQuestionRepository extends JpaRepository<MasterQuestion, Integer> {

    @Query("""
        SELECT m FROM MasterQuestion m
        WHERE m.examIdentifier = :examIdentifier
        AND m.subjectId = :subjectId
        ORDER BY m.id ASC
    """)
    List<MasterQuestion> findByExamIdentifierAndSubjectId(
            @Param("examIdentifier") String examIdentifier,
            @Param("subjectId") Long subjectId
    );

    @Query("""
        SELECT m FROM MasterQuestion m
        WHERE m.examIdentifier = :examIdentifier
        ORDER BY m.id ASC
    """)
    List<MasterQuestion> findByExamIdentifier(
            @Param("examIdentifier") String examIdentifier
    );

    java.util.Optional<MasterQuestion> findByMasterQnCode(String masterQnCode);
}

