package org.bel.reports.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "resolutions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Resolutions {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "master_qn_code", nullable = false)
    private String masterQnCode;

    @Column(name = "status")
    private String status;

    @Column(name = "approver_identifier")
    private String approverIdentifier;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "review_text", columnDefinition = "TEXT")
    private String reviewText;

    @Column(name = "recommended_option")
    private String recommendedOption;

    @Column(name = "recommended_decision")
    private String recommendedDecision;

    @Column(name = "declaration")
    private Boolean declaration;

    @Column(name = "approver_name")
    private String approverName;

    @Column(name = "approver_email")
    private String approverEmail;

    @Column(name = "approver_option")
    private String approverOption;

    @Column(name = "file_name", columnDefinition = "TEXT")
    private String fileName;

    @Column(name = "file_store_id", columnDefinition = "TEXT")
    private String fileStoreId;

    @Column(name = "total_contests_resolved")
    private Integer totalContestsResolved;

    @Column(name = "total_reviews_resolved")
    private Integer totalReviewsResolved;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "rev_id")
    private Integer revId;
}
