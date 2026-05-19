package org.bel.reports.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.util.List;

@Entity
@Table(name = "contests")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExamObjection {

    @Id
    private Integer id;

    @Column(name = "candidate_email")
    private String candidateEmail;

    @Column(name = "candidate_name")
    private String candidateName;

    @Column(name = "candidate_option")
    private String candidateOption;

    @Column(name = "candidate_ph_num")
    private String candidatePhNum;

    @Column(name = "candidate_roll_num")
    private String candidateRollNum;

    @Column(name = "candidate_urn")
    private String candidateUrn;

    @Column(name = "created_at")
    private Timestamp createdAt;

    @Column(name = "exam_date")
    private Timestamp examDate;

    @Column(name = "exam_identifier")
    private String examIdentifier;

    @Column(name = "exam_name")
    private String examName;

    @Column(name = "exam_year")
    private Integer examYear;

    @Column(name = "is_draft")
    private Boolean isDraft;

    @Column(name = "key_answer")
    private String keyAnswer;

    @Column(name = "master_qn_code")
    private String masterQnCode;

    @Column(name = "qn_num")
    private Integer qnNum;

    @Column(name = "reason")
    private String reason;

    @Column(name = "resolved_at")
    private Timestamp resolvedAt;

    @Column(name = "\"set_code\"")
    private String set;

    private String status;

    private String subject;

    @Column(name = "submitted_at")
    private Timestamp submittedAt;

    @OneToMany
    @JoinColumn(name = "contest_id", referencedColumnName = "id", insertable = false, updatable = false)
    private List <ContestFile> contestFiles;
}
