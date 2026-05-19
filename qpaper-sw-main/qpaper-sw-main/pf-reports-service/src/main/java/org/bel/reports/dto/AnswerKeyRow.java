package org.bel.reports.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents one row in the Answer Key table.
 * Each row shows the Q.No and Key for all four series (A, B, C, D)
 * mapped to their respective set question numbers.
 *
 * The report layout mirrors the CMS-EXAM-2025 answer key PDF:
 * Series A: setANo -> keyAnswer
 * Series B: setBNo -> (derived key for B)
 * Series C: setCNo -> (derived key for C)
 * Series D: setDNo -> (derived key for D)
 *
 * Since master_questions stores the canonical answer (key_answer),
 * and set_x_no stores the question number in that series,
 * each MasterQuestion row contributes one "slot" in each series table.
 *
 * For display, we group by series and show (setXNo, keyAnswer) per row.
 * The Jasper report uses a flat bean with all 4 series columns per row
 * (one display row = 4 parallel entries side by side per the PDF layout).
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AnswerKeyRow {

    private Integer seriesAQNo;
    private String  seriesAKey;

    private Integer seriesBQNo;
    private String  seriesBKey;

    private Integer seriesCQNo;
    private String  seriesCKey;

    private Integer seriesDQNo;
    private String  seriesDKey;
}