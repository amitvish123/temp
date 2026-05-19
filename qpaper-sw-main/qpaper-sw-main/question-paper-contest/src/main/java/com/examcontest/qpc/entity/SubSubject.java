// SubSubject.java
package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "sub_subjects",
        uniqueConstraints = @UniqueConstraint(columnNames = {"name", "subject_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubSubject{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Embedded
    private AuditDetails auditDetails;
}