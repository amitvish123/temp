package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.Resolution;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResolutionRepository extends JpaRepository<Resolution, Long> {
    Optional<Resolution> findByMasterQnCode(String masterQnCode);
    boolean existsByMasterQnCode(String masterQnCode);

    List<Resolution> findByMasterQnCodeIn(List<String> assignedQnCodes);

    Optional<Resolution> findByApproverIdAndMasterQnCode(String approverId, @NotBlank(message = "Master question code is required") String masterQnCode);

    void deleteAllByMasterQnCode(String masterQnCode);
}