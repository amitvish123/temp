// MasterQuestion.java
package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "master_questions", indexes = {
        @Index(name = "idx_exam_name_year", columnList = "examName, examYear"),
        @Index(name = "idx_master_qn_code", columnList = "masterQnCode")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MasterQuestion{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "master_qn_code", unique = true, length = 100)
    private String masterQnCode;

    @Column(name = "exam_name", nullable = false, length = 50)
    private String examName;

    @Column(name = "exam_year", nullable = false)
    private Integer examYear;

    @Column(name= "exam_identifier")
    private String examIdentifier;

    @Column(name = "set_a_no")
    private Integer setANo;

    @Column(name = "set_b_no")
    private Integer setBNo;

    @Column(name = "set_c_no")
    private Integer setCNo;

    @Column(name = "set_d_no")
    private Integer setDNo;

    @Column(name = "key_answer", length = 7)
    private String keyAnswer;

    @Column(name = "question_text", columnDefinition = "TEXT")
    private String questionText;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @Column(name = "english_qn_file_store_id", length = 100)
    private String englishQnFileStoreId;

    @Column(name = "english_qn_file_name", length = 100)
    private String englishQnFileName;

    @Column(name = "hindi_qn_file_store_id", length = 100)
    private String hindiQnFileStoreId;

    @Column(name = "hindi_qn_file_name", length = 100)
    private String hindiQnFileName;

    @Column(name = "sub_subject")
    private Integer subSubject;

    @Column(name="is_finalized")
    private Boolean isFinalized;

    @Column(name = "recommended_option", length = 10)
    private String recommendedOption;

    @Column(name = "recommended_decision", length = 50)
    private String recommendedDecision;

//    @CreationTimestamp
//    @Column(name = "created_at", nullable = false, updatable = false)
//    private LocalDateTime createdAt;

//    @UpdateTi estamp
//    @Column(name = "updated_at")
//    private LocalDateTime updatedAt;

    @Column(name = "created_by_user_stamp")
    private String createdByUserStamp;

    @Column(name = "updated_by_user_stamp")
    private String updatedByUserStamp;

    @Embedded
    private AuditDetails auditDetails;
}