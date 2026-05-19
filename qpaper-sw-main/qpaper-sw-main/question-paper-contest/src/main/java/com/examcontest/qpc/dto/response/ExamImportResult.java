package com.examcontest.qpc.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ExamImportResult {

    private String status;                  // "SUCCESS" | "PARTIAL" | "FAILED"
    private LocalDateTime importedAt;
    private String examIdentifier;
    private Integer examYear;
    private String exportVersion;

    private ImportCounts created;
    private ImportCounts updated;
    private ImportCounts skipped;

    private List<String> warnings;         // non-fatal issues encountered
    private int filesRestored;             // files re-uploaded to the filestore bucket

    @Data
    @Builder
    public static class ImportCounts {
        private int examData;
        private int subjects;
        private int masterQuestions;
        private int contests;
        private int contestFiles;
        private int expertMappings;
        private int approverMappings;
    }
}
