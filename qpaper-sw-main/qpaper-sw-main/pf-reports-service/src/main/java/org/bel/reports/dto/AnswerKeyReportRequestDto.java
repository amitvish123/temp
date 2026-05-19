package org.bel.reports.dto;

import lombok.Data;

/**
 * Request body for POST /api/reports/answer-key/pdf
 *
 * Example JSON:
 * {
 *   "examIdentifier": "CMS-EXAM-2025",
 *   "subjectId": "4",
 *   "subject": "Surg, Gy&Ob, PSM",
 *   "examName": "CMS-EXAM-2025",
 *   "paper": "TWO",
 *   "totalQuestions": 120,
 *   "maxMarks": 250
 * }
 */
@Data
public class AnswerKeyReportRequestDto {


    private String examIdentifier;
    private Long subjectId;

    private String examName;

    private  String subject;



    /** Total number of questions in the exam */
    private int totalQuestions;

    /** Maximum marks for the exam */
    private int maxMarks;
}