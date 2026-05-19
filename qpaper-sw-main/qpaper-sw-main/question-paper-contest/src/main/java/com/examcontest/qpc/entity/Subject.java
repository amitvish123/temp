// Subject.java  (updated - belongs to one ExamData)
package com.examcontest.qpc.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "subjects")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subject{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_data_id", nullable = false)
    @JsonBackReference
    private ExamData examData;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(length = 50,unique = true)
    private String subjectCode;

    @Column(nullable = false)
    private Integer totalNoOfQuestions;

    @Column(nullable = false)
    private Integer minExpertsToBeAssigned;

    @Column(nullable = false)
    private Integer maximumExpertsAllowed;

    @Column(name = "created_by_user_stamp")
    private String createdByUserStamp;

    @Column(name = "updated_by_user_stamp")
    private String updatedByUserStamp;

    @Embedded
    private AuditDetails auditDetails;
}