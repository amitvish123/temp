package org.bel.reports.entity;



import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "final_submissions")
@Data // Using Lombok to handle Getters, Setters, and toString
public class FinalSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "acknowledgement_no")
    private String acknowledgementNo;

    @Column(name = "candidate_name")
    private String candidateName;

    @Column(name = "candidate_email")
    private String candidateEmail;

    @Column(name = "candidate_urn")
    private String candidateUrn;

    @Column(name = "exam_name")
    private String examName;

    @Column(name = "exam_identifier")
    private String examIdentifier;

    @Column(name = "exam_year")
    private Integer examYear;

    @Column(name = "subject")
    private String subject;

    @Column(name = "set_code")
    private String setCode;

    @Column(name = "total_contests_submitted")
    private Integer totalContestsSubmitted;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "rev_id")
    private Long revId;
}
