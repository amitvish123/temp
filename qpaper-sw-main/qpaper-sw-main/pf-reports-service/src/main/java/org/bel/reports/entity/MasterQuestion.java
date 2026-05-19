package org.bel.reports.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "master_questions", schema = "public")
public class MasterQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "master_qn_code")
    private String masterQnCode;

    @Column(name = "exam_name", nullable = false)
    private String examName;

    @Column(name = "exam_year", nullable = false)
    private Integer examYear;

    @Column(name = "exam_identifier")
    private String examIdentifier;

    @Column(name = "set_a_no")
    private Integer setANo;

    @Column(name = "set_b_no")
    private Integer setBNo;

    @Column(name = "set_c_no")
    private Integer setCNo;

    @Column(name = "set_d_no")
    private Integer setDNo;

    @Column(name = "key_answer")
    private String keyAnswer;

    @Column(name = "question_text", columnDefinition = "text")
    private String questionText;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(name = "sub_subject")
    private Integer subSubject;

    @Column(name = "english_qn_file_store_id")
    private String englishQnFileStoreId;

    @Column(name = "english_qn_file_name")
    private String englishQnFileName;

    @Column(name = "hindi_qn_file_store_id")
    private String hindiQnFileStoreId;

    @Column(name = "hindi_qn_file_name")
    private String hindiQnFileName;

    @Column(name = "is_finalized")
    private Boolean isFinalized;

    @Column(name = "recommended_option")
    private String recommendedOption;

    @Column(name = "recommended_decision")
    private String recommendedDecision;

    @Column(name = "created_by_user_stamp")
    private String createdByUserStamp;

    @Column(name = "updated_by_user_stamp")
    private String updatedByUserStamp;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "rev_id")
    private Integer revId;
}