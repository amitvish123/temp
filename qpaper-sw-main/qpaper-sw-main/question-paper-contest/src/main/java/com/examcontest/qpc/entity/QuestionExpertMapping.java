package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "question_expert_mapping", indexes = {
        @Index(name = "idx_master_qn_code_mapping", columnList = "masterQnCode"),
        @Index(name = "idx_expert_identifier_mapping", columnList = "expertIdentifier")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionExpertMapping{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "master_qn_code", nullable = false, length = 255)
    private String masterQnCode;

    @Column(name = "expert_identifier", nullable = false, length = 255)
    private String expertIdentifier;

    @Column(name = "expert_name", length = 100)  // NEW FIELD
    private String expertName;

    @Column(name = "expert_email", length = 100)  // NEW FIELD
    private String expertEmail;

    @Embedded
    private AuditDetails auditDetails;
}