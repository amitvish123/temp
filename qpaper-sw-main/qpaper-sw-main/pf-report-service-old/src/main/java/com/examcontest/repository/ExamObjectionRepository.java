package com.examcontest.repository;

import com.examcontest.entity.ExamObjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;
import java.util.List;

public interface ExamObjectionRepository extends JpaRepository<ExamObjection, Integer> {

    @Query("SELECT c FROM ExamObjection c " +
            "WHERE c.createdAt BETWEEN :start AND :end " +
            "AND (:examName IS NULL OR c.examName = :examName) " +
            "AND (:subject IS NULL OR c.subject = :subject) " +
            "ORDER BY c.qnNum DESC, c.createdAt DESC")
    List<ExamObjection> findObjections(@Param("start") Timestamp start,
                                          @Param("end") Timestamp end,
                                          @Param("examName") String examName,
                                          @Param("subject") String subject);
}
