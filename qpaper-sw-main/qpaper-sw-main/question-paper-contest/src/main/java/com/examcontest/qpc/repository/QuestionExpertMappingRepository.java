package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.QuestionExpertMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionExpertMappingRepository extends JpaRepository<QuestionExpertMapping, Long> {
    List<QuestionExpertMapping> findByExpertIdentifier(String expertIdentifier);

    List<QuestionExpertMapping> findByMasterQnCode(String masterQnCode);

    @Query("SELECT qem.masterQnCode FROM QuestionExpertMapping qem WHERE qem.expertIdentifier = :expertIdentifier")
    List<String> findMasterQnCodesByExpertIdentifier(@Param("expertIdentifier") String expertIdentifier);

    @Query("SELECT COUNT(qem) FROM QuestionExpertMapping qem WHERE qem.masterQnCode = :masterQnCode")
    Integer countByMasterQnCode(String masterQnCode);


    Optional<QuestionExpertMapping> findByMasterQnCodeAndExpertIdentifier(
            String masterQnCode, String expertIdentifier);

    void deleteByMasterQnCode(String masterQnCode);

    @Query("""
        SELECT CASE WHEN (COUNT(m) > 0) THEN true ELSE false END
        FROM QuestionExpertMapping m
        WHERE m.expertIdentifier = :expertId
          AND m.masterQnCode    = :masterQnCode
    """)
    boolean existsByExpertIdentifierAndMasterQnCode(
            @Param("expertId") String expertId,
            @Param("masterQnCode") String masterQnCode
    );

    List<QuestionExpertMapping> findByMasterQnCodeIn(List<String> masterQnCodes);

    void deleteAllByMasterQnCode(String s);
}