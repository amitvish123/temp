package org.bel.reports.dto;

import lombok.*;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ContestReportDTO {

    private Long id;
    private String candidateName;
    private String examName;
    private Integer examYear;
    private String status;
    private LocalDateTime createdAt;
}
