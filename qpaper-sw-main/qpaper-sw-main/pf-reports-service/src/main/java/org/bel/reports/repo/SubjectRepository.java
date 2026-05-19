package org.bel.reports.repo;

import org.bel.reports.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Optional<Subject> findBySubjectName(String subjectName);

    @Query(value = "SELECT s.* FROM subjects s JOIN exam_data e ON s.exam_data_id = e.id WHERE e.exam_identifier = :examIdentifier AND s.name = :subjectName LIMIT 1",
            nativeQuery = true)
    Optional<Subject> findByExamIdentifierAndSubjectName(
            @Param("examIdentifier") String examIdentifier,
            @Param("subjectName") String subjectName
    );

    @Query(value = "SELECT * FROM subjects WHERE exam_data_id = :examDataId AND name = :name LIMIT 1",
            nativeQuery = true)
    Optional<Subject> findByExamDataIdAndName(
            @Param("examDataId") Long examDataId,
            @Param("name") String name
    );
}