package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinalizationResult {
    private String recommendedOption;
    private String recommendedDecision;
    private boolean isFinalized;
    private boolean isAmbiguous;
}
