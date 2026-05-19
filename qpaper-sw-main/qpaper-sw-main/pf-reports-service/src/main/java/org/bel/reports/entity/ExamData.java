package org.bel.reports.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "exam_data")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_name", nullable = false, length = 100)
    private String examName;

    @Column(name = "exam_year", nullable = false, length = 10)
    private String examYear;

    @Column(name = "exam_identifier", nullable = false, length = 50, unique = true)
    private String examIdentifier;

    @Column(name = "exam_date")
    private LocalDate examDate;

    @Column(name = "exam_contest_start_time")
    private LocalDateTime examContestStartTime;

    @Column(name = "exam_contest_end_time")
    private LocalDateTime examContestEndTime;

    @Column(name = "exam_code", length = 20)
    private String examCode;

    @Column(name = "created_by_user_stamp")
    private String createdByUserStamp;
}