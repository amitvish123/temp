package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "resolutions")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Resolution{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "master_qn_code", nullable = false, unique = true, length = 255)
    private String masterQnCode;

    @Column(name = "status")
    private String status; // APPROVED or REJECTED

    @Column(name = "approver_identifier",  length = 255)
    private String approverId;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "review_text", columnDefinition = "TEXT")
    private String reviewText;

    @Column(name = "recommended_option", length = 10)
    private String recommendedOption;

    @Column(name = "recommended_decision")
    private String recommendedDecision;

    @Column(name ="declaration")
    private  Boolean declaration;

    @Column(name = "approver_name")
    private String approverName;

    @Column(name = "approver_email")
    private String approverEmail;

    @Column(name = "approver_option", length = 50)
    private String approverOption;

    @Column(name = "file_name", columnDefinition = "TEXT")
    private String fileName;

    @Column(name = "file_store_id", columnDefinition = "TEXT")
    private String fileStoreId;


    @Column(name = "total_contests_resolved")
    private Integer totalContestsResolved;

    @Column(name = "total_reviews_resolved")
    private Integer totalReviewsResolved;

    @CreationTimestamp
    @Column(name = "resolved_at", nullable = false, updatable = false)
    private LocalDateTime resolvedAt;

    @Embedded
    private AuditDetails auditDetails;
}