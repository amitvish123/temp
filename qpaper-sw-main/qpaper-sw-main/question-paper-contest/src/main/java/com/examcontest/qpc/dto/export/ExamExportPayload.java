// dto/export/ExamExportPayload.java
package com.examcontest.qpc.dto.export;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ExamExportPayload {

    private String exportVersion;           // e.g. "1.0" — useful for future compatibility
    private LocalDateTime exportedAt;
    private String exportedBy;             // admin username/email who triggered the export

    private ExamDataExport examData;
    private List<MasterQuestionExport> masterQuestions;
    private List<ContestExport> contests;
    private List<FinalSubmissionExport> finalSubmissions;

    /** Table data for pf_filestore_dtls and pf_filestore_acs_tenant_user_roles (exported from filestore by bucket). */
    private List<FileStoreDetailsExportDto> fileStoreDetails;
    private List<FileStoreAccessTenantUserRoleExportDto> fileStoreAccessTenantUserRoles;

    // Summary counts for quick validation on import side
    private ExportSummary summary;

    @Data
    @Builder
    public static class ExportSummary {
        private int totalMasterQuestions;
        private int totalContests;
        private int totalContestFiles;
        private int totalFileStoreDetails;
        private int totalFileStoreAccessTenantUserRoles;
        /** Total bytes across all MinIO objects at export time. Used by the
         *  import progress bar as the denominator for the file-upload phase. */
        private long totalBucketBytes;
    }
}