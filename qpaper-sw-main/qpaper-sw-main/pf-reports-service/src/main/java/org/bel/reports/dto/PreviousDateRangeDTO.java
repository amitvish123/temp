package org.bel.reports.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PreviousDateRangeDTO {
    private long prevFromDate;
    private long prevToDate;
    private int gapDays;
}