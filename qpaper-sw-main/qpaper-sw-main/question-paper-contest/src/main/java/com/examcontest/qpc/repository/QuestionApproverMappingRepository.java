package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.QuestionApproverMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface QuestionApproverMappingRepository extends JpaRepository<QuestionApproverMapping, Long> {
    List<QuestionApproverMapping> findByApproverId(String approverId);

    List<QuestionApproverMapping> findByMasterQnCode(String masterQnCode);

    @Query("SELECT qam.masterQnCode FROM QuestionApproverMapping qam " +
            "WHERE qam.approverId = :approverId")
    List<String> findMasterQnCodesByApproverId(@Param("approverId") String approverId);

    @Query("SELECT COUNT(qam) FROM QuestionApproverMapping qam WHERE qam.masterQnCode = :masterQnCode")
    Integer countByMasterQnCode(String masterQnCode);

    void deleteByMasterQnCode(String masterQnCode);

    List<QuestionApproverMapping> findByMasterQnCodeIn(List<String> masterQnCodes);

    Optional<QuestionApproverMapping> findByMasterQnCodeAndApproverId(String masterQnCode, String approverId);
    @Query(value = """
    SELECT CASE WHEN (COUNT(m) > 0) THEN true ELSE false END
    FROM question_approver_mapping m
    WHERE m.approver_id = :approverId
      AND m.master_qn_code = :masterQnCode
""", nativeQuery = true)
    boolean existsByApproverAndMasterQnCode(
            @Param("approverId") String approverId,
            @Param("masterQnCode") String masterQnCode
    );

    void deleteAllByMasterQnCode(String s);
}