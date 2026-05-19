package org.bel.reports.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResolutionDTO {
    private String masterQnCode;
    private String recommendedDecision;
    private String remarks;
}
