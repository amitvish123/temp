// SubjectRepository.java
package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.Subject;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {


    Optional<Subject> findByExamData_ExamIdentifierAndName(String examIdentifier, String name);

    List<Subject> findByExamData_ExamIdentifier(String examIdentifier);

    // Optional: if you keep examName + examYear
    List<Subject> findByExamData_ExamNameAndExamData_ExamYear(String examName, String examYear);


    Optional<Subject> findByName(String subjectName);

    Optional<Subject> findBySubjectCodeAndExamData_ExamIdentifier(
            String subjectCode,
            String examIdentifier
    );

    Optional<Subject> findByExamData_ExamIdentifierAndSubjectCode(
            String examIdentifier,
            String subjectCode
    );


    @Query(value = "SELECT s.* FROM subjects AS s where s.subject_code = :subjectCode",nativeQuery = true)
    Subject findBySubjectCode(@Param("subjectCode") String subjectCode);

    List<Subject> findAllByExamDataId(Long examId);

    void deleteAllByExamDataId(Long examId);

    boolean existsBySubjectCode(String subjectCode);

    boolean existsBySubjectCodeAndExamData_IdNot(String subjectCode, Long examId);

    boolean existsByName(String name);

    boolean existsByNameAndExamData_Id(String name, Long examDataId);

    boolean existsByNameAndExamData_IdNot(String name, Long examId);
}