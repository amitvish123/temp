package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.FinalSubmission;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FinalSubmissionRepository extends JpaRepository<FinalSubmission, Long> {
    boolean existsByCandidateEmailAndExamNameAndExamYear(
            String candidateEmail, String examName, Integer examYear);

    Optional<FinalSubmission> findByCandidateEmailAndExamNameAndExamYear(
            String candidateEmail, String examName, Integer examYear);

    boolean existsByCandidateEmailAndExamNameAndExamYearAndSubject(
            String candidateEmail,
            String examName,
            Integer examYear,
            String subject
    );

    boolean existsByCandidateUrnAndExamNameAndExamYearAndSubject(String urn, String exam, Integer examYear, String subject);

    Optional<FinalSubmission> findByCandidateEmailAndExamNameAndExamYearAndSubject(String email, String exam, Integer examYear, String trim);

    boolean existsByCandidateEmailAndExamIdentifierAndExamYearAndSubject(
            String candidateEmail, String examIdentifier, Integer examYear, String subject);

    boolean existsByCandidateUrnAndExamIdentifierAndExamYearAndSubject(
            String urn, String examIdentifier, Integer examYear, String subject);

    Optional<FinalSubmission> findByCandidateEmailAndExamIdentifierAndExamYearAndSubject(
            String email, String examIdentifier, Integer examYear, String subject);

    Optional<FinalSubmission> findByCandidateUrnAndExamIdentifierAndExamYearAndSubject(
            String urn, String examIdentifier, Integer examYear, String subject);

    List<FinalSubmission> findByExamNameAndExamYear(String examName, Integer examYear);

    List<FinalSubmission> findByExamIdentifierAndExamYear(String examIdentifier, Integer examYear);

    void deleteAllByExamName(String examIdentifier);

    @Modifying
    @Transactional
    void deleteAllByExamNameAndExamYear(String examName, Integer examYear);
}
