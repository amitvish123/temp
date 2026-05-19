package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.Approver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ApproverRepository extends JpaRepository<Approver, Long> {
    Optional<Approver> findByEmail(String email);
    boolean existsById(Long id);
}