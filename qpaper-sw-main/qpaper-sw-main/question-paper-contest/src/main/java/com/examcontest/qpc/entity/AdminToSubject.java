package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "admin_to_subject")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminToSubject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false, unique = true)
    private Subject subject;

    @Column(name = "admin_uuid", length = 36, nullable = false)
    private String adminUuid;

    @Embedded
    private AuditDetails auditDetails;
}
