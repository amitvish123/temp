// dto/export/SubjectExport.java
package com.examcontest.qpc.dto.export;

import com.examcontest.qpc.entity.AuditDetails;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SubjectExport {
    private Long id;
    private String name;
    private String subjectCode;
    private Integer totalNoOfQuestions;
    private Integer minExpertsToBeAssigned;
    private Integer maximumExpertsAllowed;
    private String createdByUserStamp;
    private String updatedByUserStamp;
    private AuditDetails auditDetails;
}