// dto/export/QuestionExpertMappingExport.java
package com.examcontest.qpc.dto.export;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class QuestionExpertMappingExport {
    private Long id;
    private String masterQnCode;
    private String expertIdentifier;
    private String expertName;
    private String expertEmail;
}