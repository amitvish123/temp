package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "final_submissions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_candidate_exam_subject",
                        columnNames = {"candidateEmail", "examIdentifier", "examYear", "subject"}
                )
        },
        indexes = {
                @Index(name = "idx_acknowledgement_no", columnList = "acknowledgementNo")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinalSubmission{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String acknowledgementNo;

    @Column(nullable = false, length = 100)
    private String candidateName;

    @Column(nullable = false, length = 100)
    private String candidateEmail;

    @Column(nullable = false, length = 50)
    private String candidateUrn;

    @Column(nullable = false, length = 50)
    private String examName;

    @Column(nullable = false, length = 50)
    private String examIdentifier;

    @Column(nullable = false)
    private Integer examYear;

    @Column(nullable = false, length = 50)  // NEW FIELD
    private String subject;

    @Column(name = "set_code",nullable = false, length = 1)
    private String set;

    @Column(nullable = false)
    private Integer totalContestsSubmitted;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @Embedded
    private AuditDetails auditDetails;
}