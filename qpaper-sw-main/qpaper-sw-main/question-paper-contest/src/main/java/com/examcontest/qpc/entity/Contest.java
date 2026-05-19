package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "contests", indexes = {
        @Index(name = "idx_master_qn_code_contest", columnList = "masterQnCode"),
        @Index(name = "idx_candidate_email", columnList = "candidateEmail"),
        @Index(name = "idx_status", columnList = "status"),
        @Index(name = "idx_exam_subject", columnList = "examName, examYear, subject"),
        @Index(name = "idx_contest_masterqncode_draft_createdat", columnList = "masterQnCode, isDraft, createdAt DESC"),
        @Index(name = "idx_contest_masterqncode_draft_option", columnList = "masterQnCode, isDraft, candidateOption")
})// NEW INDEX

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Contest{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;



    @Column(name = "master_qn_code", length = 255)
    private String masterQnCode;

    @Column(name = "candidate_name", length = 100)
    private String candidateName;

    @Column(name = "candidate_ph_num", length = 50)
    private String candidatePhNum;

    @Column(name = "candidate_URN",  length = 50)
    private String candidateUrn;

    @Column(name = "candidate_appln_num", length = 50)
    private String candidateApplnNum;

    @Column(name = "candidate_roll_num", length = 50)
    private String candidateRollNum;

    @Column(name = "candidate_email",  length = 100)
    private String candidateEmail;

    @Column(name = "qn_num")
    private Integer qnNum;

    @Column(name = "set_code", length = 1)
    private String set;

    @Column(name = "key_answer", length = 1)
    private String keyAnswer;

    @Column(name = "candidate_option", length = 1)
    private String candidateOption;

    @Column(columnDefinition = "TEXT")
    private String reason;
//
//    @Column(length = 100)
//    private String source;
//
//    @Column(length = 100)
//    private String author;
//
//    @Column(name = "pageNum")
//    private Integer pageNum;

    @Column(name = "examName", columnDefinition = "TEXT")
    private String examName;

    @Column(name = "examYear")
    private Integer examYear;

    @Column(name = "examIdentifier")
    private String examIdentifier;

    @Column(name="examDate")
    private LocalDateTime examDate;

    @Column(name = "subject", length = 50)  // NEW FIELD
    private String subject;

    @Column(nullable = false)
    private Boolean isDraft = true;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

//    @CreationTimestamp
//    @Column(name = "created_at", nullable = false, updatable = false)
//    private LocalDateTime createdAt;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Embedded
    private AuditDetails auditDetails;

    @OneToMany(mappedBy = "contest", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ContestFile> files = new ArrayList<>();

    public void addFile(ContestFile file) {
        files.add(file);
        file.setContestId(this.id);
    }

    public void removeFile(ContestFile file) {
        files.remove(file);
        file.setContestId(null);
    }


}




//1	Candidate Name	Yes
//2	Candidate Phone Number	Yes
//3	Candidate Email	Yes
//4	Candidate URN	Yes
//5	Candidate Application Number	Yes
//6	Candidate Roll Number	Yes
//7	Exam Identifier	Yes
//8	Exam Date	Yes







//package com.examcontest.qpc.entity;
//
//import jakarta.persistence.*;
//        import lombok.AllArgsConstructor;
//import lombok.Data;
//import lombok.NoArgsConstructor;
//
//import java.time.LocalDateTime;
//import java.util.ArrayList;
//import java.util.List;
//
//@Entity
//@Table(name = "contests")
//@Data
//@NoArgsConstructor
//@AllArgsConstructor
//public class Contest {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    /* ==============================
//       QUESTION DETAILS
//    ============================== */
//
//    @Column(name = "master_qn_code", length = 200)
//    private String masterQnCode;
//
//    @Column(name = "qn_num")
//    private Integer qnNum;
//
//    @Column(name = "set_code", length = 1)
//    private String set;
//
//    @Column(name = "key_answer", length = 1)
//    private String keyAnswer;
//
//    @Column(name = "candidate_option", length = 1)
//    private String candidateOption;
//
//    @Column(name = "reason", columnDefinition = "TEXT")
//    private String reason;
//
//    /* ==============================
//       CANDIDATE DETAILS
//    ============================== */
//
//    @Column(name = "candidate_name", length = 50, nullable = false)
//    private String candidateName;
//
//    @Column(name = "candidate_ph_num", length = 50)
//    private String candidatePhNum;
//
//    @Column(name = "candidate_urn", length = 50)
//    private String candidateUrn;
//
//    @Column(name = "candidate_appln_num", length = 50)
//    private String candidateApplnNum;
//
//    @Column(name = "candidate_roll_num", length = 50, nullable = false)
//    private String candidateRollNum;
//
//    @Column(name = "candidate_email", length = 100, nullable = false)
//    private String candidateEmail;
//
//    /* ==============================
//       EXAM DETAILS
//    ============================== */
//
//    @Column(name = "exam_name")
//    private String examName;
//
//    @Column(name = "exam_year")
//    private Integer examYear;
//
//    @Column(name = "exam_identifier")
//    private String examIdentifier;
//
//    @Column(name = "exam_date")
//    private LocalDateTime examDate;
//
//    @Column(name = "subject", length = 50)
//    private String subject;
//
//    /* ==============================
//       STATUS
//    ============================== */
//
//    @Column(name = "is_draft", nullable = false)
//    private Boolean isDraft = true;
//
//    @Column(name = "status", nullable = false, length = 20)
//    private String status = "PENDING";
//
//    @Embedded
//    private AuditDetails auditDetails;
//    /* ==============================
//       SUBMISSION
//    ============================== */
//
//    @Column(name = "submitted_at")
//    private LocalDateTime submittedAt;
//
//    @Column(name = "resolved_at")
//    private LocalDateTime resolvedAt;
//
//    /* ==============================
//       FILE RELATION
//    ============================== */
//
//    @OneToMany(mappedBy = "contest", cascade = CascadeType.ALL, orphanRemoval = true)
//    private List<ContestFile> files = new ArrayList<>();
//
//    public void addFile(ContestFile file) {
//        files.add(file);
//        file.setContest(this);
//    }
//
//    public void removeFile(ContestFile file) {
//        files.remove(file);
//        file.setContest(null);
//    }
//}

