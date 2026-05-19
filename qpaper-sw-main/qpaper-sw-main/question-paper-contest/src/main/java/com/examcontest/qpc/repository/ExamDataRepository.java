package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.ExamData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExamDataRepository extends JpaRepository<ExamData, Long> {
    boolean existsByExamIdentifier(String examIdentifier);

    Optional<ExamData> findByExamIdentifier(String examIdentifier);

    @Query("SELECT e FROM ExamData e WHERE e.examContestStartTime <= :now AND e.examContestEndTime >= :now")
    List<ExamData> findActiveContestExams(@Param("now") LocalDateTime now);

    @Query("SELECT e FROM ExamData e WHERE e.examContestStartTime <= :endOfDay AND e.examContestEndTime >= :startOfDay")
    List<ExamData> findExamsActiveOnDate(@Param("startOfDay") LocalDateTime startOfDay,
                                         @Param("endOfDay") LocalDateTime endOfDay);

}
