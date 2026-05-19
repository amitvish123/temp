package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * TODO: Create this entity when implementing approver functionality
 * Represents an approver who can approve/reject contest resolutions
 */
@Entity
@Table(name = "approvers")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Approver{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "phone_number")
    private String phoneNumber;

    @Column(name = "designation")
    private String designation; // e.g., "Senior Approver", "Chief Examiner"

    @Column(name = "department")
    private String department;

    @Column(name = "is_active")
    private Boolean isActive = true;

//    @CreationTimestamp
//    @Column(name = "created_at", nullable = false, updatable = false)
//    private LocalDateTime createdAt;

//    @UpdateTimestamp
//    @Column(name = "updated_at")
//    private LocalDateTime updatedAt;


    @Embedded
    private AuditDetails auditDetails;
}