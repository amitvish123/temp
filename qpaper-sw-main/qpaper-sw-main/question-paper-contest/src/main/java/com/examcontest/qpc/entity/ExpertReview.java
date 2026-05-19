package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "expert_reviews", indexes = {
        @Index(name = "idx_master_qn_code_review", columnList = "masterQnCode"),
        @Index(name = "idx_expert_identifier_review", columnList = "expertIdentifier")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpertReview{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "master_qn_code", nullable = false, length = 255)
    private String masterQnCode;

    @Column(name = "expert_identifier", nullable = false, length = 255)
    private String expertIdentifier; // Can be either UUID or email

    @Column(name = "expert_name", length = 255)
    private String expertName;

    @Column(name = "expert_email", length = 255)
    private String expertEmail;

    @Column(name = "review_text", columnDefinition = "TEXT")
    private String reviewText;

    @Column(name = "recommended_option", length = 10)
    private String recommendedOption;

    @Column(name = "recommended_decision")
    private String recommendedDecision;

    @Column(name ="declaration")
    private  Boolean declaration;

    @Column(name = "file_name", columnDefinition = "TEXT")
    private String fileName;

    @Column(name = "file_store_id", columnDefinition = "TEXT")
    private String fileStoreId;

//    @CreationTimestamp
//    @Column(name = "created_at", nullable = false, updatable = false)
//    private LocalDateTime createdAt;


    @Embedded
    private AuditDetails auditDetails;
}

