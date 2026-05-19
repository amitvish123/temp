package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * TODO: Create this entity when implementing approver functionality
 * Maps questions to their assigned approvers
 */
@Entity
@Table(name = "question_approver_mapping")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionApproverMapping{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "master_qn_code", nullable = false)
    private String masterQnCode;

    @Column(name = "approver_id", nullable = false)
    private String approverId;

    @Column(name = "approver_name", length = 100)  // NEW FIELD
    private String ApproverName;

    @Column(name = "approver_email", length = 100)  // NEW FIELD
    private String ApproverEmail;


    @Column(name = "assigned_date")
    private LocalDateTime assignedDate;

//    @CreationTimestamp
//    @Column(name = "created_at", nullable = false, updatable = false)
//    private LocalDateTime createdAt;

    @Embedded
    private AuditDetails auditDetails;
}