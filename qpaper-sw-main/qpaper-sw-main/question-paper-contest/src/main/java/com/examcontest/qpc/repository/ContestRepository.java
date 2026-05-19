package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.Contest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ContestRepository extends JpaRepository<Contest, Long> {

    List<Contest> findByCandidateEmailAndIsDraftTrue(String candidateEmail);

//    List<Contest> findByMasterQnCodeOrderByCreatedAtDesc(String masterQnCode);

    List<Contest> findByMasterQnCodeOrderByAuditDetails_CreatedAtDesc(String masterQnCode);


    @Query("SELECT COUNT(c) FROM Contest c WHERE c.masterQnCode = :masterQnCode AND c.isDraft = false")
    Long countSubmittedContestsByMasterQnCode(String masterQnCode);

    @Query("SELECT c.masterQnCode, COUNT(c) FROM Contest c WHERE c.masterQnCode IN :codes AND c.isDraft = false GROUP BY c.masterQnCode")
    List<Object[]> countSubmittedContestsByMasterQnCodes(@Param("codes") List<String> codes);

    Optional<Contest> findByCandidateEmailAndMasterQnCodeAndIsDraftTrue(
            String candidateEmail,
            String masterQnCode
    );

    boolean existsByCandidateEmailAndMasterQnCodeAndIsDraftTrue(
            String candidateEmail,
            String masterQnCode
    );

    boolean existsByCandidateEmailAndMasterQnCodeAndIsDraftFalse(
            String candidateEmail,
            String masterQnCode
    );

    List<Contest> findByIsDraftFalse();

    List<Contest> findByMasterQnCodeAndStatus(String masterQnCode, String status);

    List<Contest> findByCandidateEmailAndExamNameAndExamYearAndSubject(
            String candidateEmail,
            String examName,
            Integer examYear,
            String subject
    );


    @Query("SELECT COUNT(c) FROM Contest c WHERE c.masterQnCode = :masterQnCode AND c.isDraft = true")
    Long countDraftContestsByMasterQnCode(String masterQnCode);

    @Query("SELECT COUNT(c) FROM Contest c WHERE c.masterQnCode = :masterQnCode AND c.status = 'SUBMITTED'")
    Long countPendingContestsByMasterQnCode(String masterQnCode);

    @Query("SELECT COUNT(c) FROM Contest c WHERE c.masterQnCode = :masterQnCode AND c.status = 'RESOLVED'")
    Long countResolvedContestsByMasterQnCode(String masterQnCode);

    List<Contest> findByCandidateEmailAndExamNameAndExamYear(
            String candidateEmail, String examName, Integer examYear);

//    List<Contest> findByMasterQnCodeAndIsDraftFalseOrderByCreatedAtDesc(String masterQnCode);

    List<Contest> findByMasterQnCodeAndIsDraftFalseOrderByAuditDetails_CreatedAtDesc(String masterQnCode);


    /**
     * Find all non-draft contests by master question code
     * (without ordering for flexibility in service layer)
     */
    List<Contest> findByMasterQnCodeAndIsDraftFalse(String masterQnCode);

    /**
     * Find contests by master question code and candidate option
     * Useful for filtering by option early
     */
    @Query("SELECT c FROM Contest c WHERE c.masterQnCode = :masterQnCode " +
            "AND c.isDraft = false AND UPPER(c.candidateOption) = UPPER(:option)")
    List<Contest> findByMasterQnCodeAndOption(
            @Param("masterQnCode") String masterQnCode,
            @Param("option") String option
    );

    /**
     * Count contests by option for a question
     */
    @Query("SELECT c.candidateOption, COUNT(c) FROM Contest c " +
            "WHERE c.masterQnCode = :masterQnCode AND c.isDraft = false " +
            "GROUP BY c.candidateOption")
    List<Object[]> countContestsByOption(@Param("masterQnCode") String masterQnCode);


    List<Contest> findByCandidateUrn(String urn);

    List<Contest> findByCandidateUrnAndIsDraftTrue(String urn);

    List<Contest> findByCandidateUrnAndExamNameAndExamYear(String email, String exam, Integer examYear);

    List<Contest> findByCandidateUrnAndSubject(String urn, String subject);

    List<Contest> findByCandidateUrnAndSubjectAndIsDraftTrue(String urn, String subject);

    // Paginated slice – fast, no total count query
    Slice<Contest> findByMasterQnCodeAndIsDraftFalse(
            String masterQnCode,
            Pageable pageable
    );

    // Fast total count (single scalar query)
    long countByMasterQnCodeAndIsDraftFalse(String masterQnCode);

    // Grouped option counts – single query, very efficient with index
    @Query("""
        SELECT 
            COALESCE(UPPER(TRIM(c.candidateOption)), 'N') AS opt,
            COUNT(*) AS cnt
        FROM Contest c
        WHERE c.masterQnCode = :masterQnCode
          AND c.isDraft = false
        GROUP BY COALESCE(UPPER(TRIM(c.candidateOption)), 'N')
        """)
    List<Object[]> findOptionDistribution(@Param("masterQnCode") String masterQnCode);

    List<Contest> findByExamYearAndExamIdentifier(Integer examYear, String examIdentifier);

    Optional<Contest> findByCandidateUrnAndMasterQnCodeAndIsDraftTrue(
            String urn,
            String masterQnCode
    );

    Optional<Contest> findByCandidateUrnAndMasterQnCodeAndQnNum(
            String candidateUrn,
            String masterQnCode,
            Integer qnNum
    );

    Optional<Contest> findByCandidateEmailAndMasterQnCodeAndQnNum(
            String candidateEmail,
            String masterQnCode,
            Integer qnNum
    );

    Optional<Contest> findByMasterQnCodeAndQnNum(
            String masterQnCode,
            Integer qnNum
    );
    // (duplicate method removed)

    // For set + qnNum path
    Optional<Contest> findDraftByCandidateUrnAndExamIdentifierAndSetAndSubjectAndQnNum(
            String urn,
            String examIdentifier,
            String set,
            String subject,
            Integer qnNum
    );

    List<Contest> findByExamIdentifierAndSubjectAndMasterQnCodeIsNull(
            String examIdentifier, String subject);



    List<Contest> findByExamIdentifierAndSubject(String examIdentifier, String subject);

    void deleteAllByExamIdentifier(String examIdentifier);

    void deleteAllByMasterQnCode(String masterQnCode);

    List<Contest> findAllByExamIdentifier(String examIdentifier);

    @Query("SELECT COUNT(c) FROM Contest c WHERE c.examIdentifier = :examIdentifier AND c.subject = :subject AND c.isDraft = false")
    Long countContestsByExamAndSubject(@Param("examIdentifier") String examIdentifier, @Param("subject") String subject);

    @Query("SELECT COUNT(DISTINCT c.masterQnCode) FROM Contest c WHERE c.examIdentifier = :examIdentifier AND c.subject = :subject AND c.isDraft = false")
    Long countDistinctContestedQuestionsByExamAndSubject(@Param("examIdentifier") String examIdentifier, @Param("subject") String subject);
}