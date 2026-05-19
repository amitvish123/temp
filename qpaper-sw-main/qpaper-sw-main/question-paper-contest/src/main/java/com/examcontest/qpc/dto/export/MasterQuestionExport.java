// dto/export/MasterQuestionExport.java
package com.examcontest.qpc.dto.export;

import com.examcontest.qpc.entity.AuditDetails;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MasterQuestionExport {
    private Long id;
    private String masterQnCode;
    private String examName;
    private Integer examYear;
    private String examIdentifier;
    private Integer setANo;
    private Integer setBNo;
    private Integer setCNo;
    private Integer setDNo;
    private String keyAnswer;
    private String questionText;
    private Long subjectId;
    private String subjectName;
    private String englishQnFileStoreId;
    private String englishQnFileName;
    private String hindiQnFileStoreId;
    private String hindiQnFileName;
    private Integer subSubject;
    private Boolean isFinalized;
    private String recommendedOption;
    private String recommendedDecision;
    private String createdByUserStamp;
    private String updatedByUserStamp;
    private AuditDetails auditDetails;
}