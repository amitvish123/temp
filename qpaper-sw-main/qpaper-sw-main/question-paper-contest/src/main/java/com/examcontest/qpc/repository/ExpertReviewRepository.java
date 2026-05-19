package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.ExpertReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExpertReviewRepository extends JpaRepository<ExpertReview, Long> {
    List<ExpertReview> findByMasterQnCode(String masterQnCode);

    @Query("SELECT COUNT(e) FROM ExpertReview e WHERE e.masterQnCode = :masterQnCode")
    Long countByMasterQnCode(String masterQnCode);

    @Query("SELECT DISTINCT er.masterQnCode FROM ExpertReview er WHERE er.expertIdentifier = :expertIdentifier")
    List<String> findMasterQnCodesByExpertIdentifier(@Param("expertIdentifier") String expertIdentifier);

    Optional<ExpertReview> findByExpertIdentifierAndMasterQnCode(
            String expertIdentifier,
            String masterQnCode
    );

    @Query("SELECT er FROM ExpertReview er WHERE er.expertIdentifier = :expertIdentifier AND er.masterQnCode IN :codes")
    List<ExpertReview> findByExpertIdentifierAndMasterQnCodeIn(
            @Param("expertIdentifier") String expertIdentifier,
            @Param("codes") List<String> codes
    );

    @Query("SELECT er.masterQnCode, COUNT(er) FROM ExpertReview er WHERE er.masterQnCode IN :codes GROUP BY er.masterQnCode")
    List<Object[]> countByMasterQnCodeIn(@Param("codes") List<String> codes);

    void deleteAllByMasterQnCode(String masterQnCode);

    Long countByMasterQnCodeAndRecommendedDecisionIsNotNull(String masterQnCode);
}