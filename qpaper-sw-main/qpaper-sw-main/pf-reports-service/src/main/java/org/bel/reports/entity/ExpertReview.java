package org.bel.reports.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "expert_reviews", schema = "public")
public class ExpertReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "master_qn_code")
    private String masterQnCode;

    @Column(name = "expert_identifier")
    private String expertIdentifier;

    @Column(name = "expert_name")
    private String expertName;

    @Column(name = "expert_email")
    private String expertEmail;

    @Column(name = "review_text")
    private String reviewText;

    @Column(name = "recommended_option")
    private String recommendedOption;

    @Column(name = "recommended_decision")
    private String recommendedDecision;

    @Column(name = "declaration")
    private Boolean declaration;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "file_store_id")
    private String fileStoreId;

}