// Expert.java
package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "experts", indexes = {
        @Index(name = "idx_expert_email", columnList = "email")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Expert{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Embedded
    private AuditDetails auditDetails;
}