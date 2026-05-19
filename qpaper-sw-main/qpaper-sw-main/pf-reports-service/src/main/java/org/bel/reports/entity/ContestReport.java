package org.bel.reports.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "contests")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContestReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "candidate_name")
    private String candidateName;

    @Column(name = "candidate_appln_num")
    private String candidateAppln;

    @Column(name = "candidate_email")
    private String candidateEmail;

    @Column(name = "candidate_roll_num")
    private String candidateRollNum;

    @Column(name = "exam_name")
    private String examName;

    @Column(name = "exam_year")
    private Integer examYear;

    @Column(name = "status")
    private String status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "exam_identifier")
    private String examIdentifier;

    private String subject;
}

