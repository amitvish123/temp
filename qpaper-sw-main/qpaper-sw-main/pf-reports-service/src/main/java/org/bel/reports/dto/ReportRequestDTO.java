package org.bel.reports.dto;

import lombok.Data;

@Data
public class ReportRequestDTO {
    private String examIdentifier;
    private String name;
    private Integer setANo;
}