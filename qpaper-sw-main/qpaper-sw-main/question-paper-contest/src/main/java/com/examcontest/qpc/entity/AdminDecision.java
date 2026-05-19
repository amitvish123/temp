// AdminDecision.java
package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "admin_decisions", indexes = {
        @Index(name = "idx_master_qn_id_decision", columnList = "masterQnId")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminDecision{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "master_qn_id", nullable = false)
    private Long masterQnId;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "final_answer", length = 1)
    private String finalAnswer;

    @Column(columnDefinition = "TEXT")
    private String remarks;

//    @CreationTimestamp
//    @Column(name = "created_at", nullable = false, updatable = false)
//    private LocalDateTime createdAt;

    @Embedded
    private AuditDetails auditDetails;
}