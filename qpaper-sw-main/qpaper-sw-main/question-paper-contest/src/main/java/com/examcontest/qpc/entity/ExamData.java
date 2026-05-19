// ExamData.java  (new entity - represents one exam instance)
package com.examcontest.qpc.entity;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exam_data")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamData{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String examName;

    @Column(nullable = false, length = 10)
    private String examYear;

    @Column(nullable = false, length = 50, unique = true)
    private String examIdentifier;

    @Column
    private LocalDate examDate;

    @Column
    private LocalDateTime examContestStartTime;

    @Column
    private LocalDateTime examContestEndTime;

    @Column(length = 20)
    private String examCode;

    @Column(length = 20)
    private String expertReviewStatus; // PENDING or COMPLETED

    @Column(name = "created_by_user_stamp")
    private String createdByUserStamp;

    @Column(name = "updated_by_user_stamp")
    private String updatedByUserStamp;

    @Embedded
    private AuditDetails auditDetails;

    @OneToMany(mappedBy = "examData", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("name ASC")
    @Builder.Default
    @JsonManagedReference
    private List<Subject> subjects = new ArrayList<>();

    public void addSubject(Subject subject) {
        subjects.add(subject);
        subject.setExamData(this);
    }

    public void removeSubject(Subject subject) {
        subjects.remove(subject);
        subject.setExamData(null);
    }

}