package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContestRequest {
    //@NotBlank(message = "Master question code is required")
    private String masterQnCode;

    @NotBlank(message = "Reason is required")
    private String reason;

    private String examIdentifier;
    private String examYear;
    private String subjectCode;
    private String set;
    private Integer qnNum;

    private String subject;

    private String keyAnswer;

    private String candidateOption;
    private String source;
    private String author;
    private Integer pageNum;

    // Changed to support multiple files
    private List<FileInfo> files = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FileInfo {
        @NotBlank(message = "File name is required")
        private String fileName;

        @NotBlank(message = "File store ID is required")
        private String fileStoreId;

        private Long fileSize; // Optional
        private String fileType;

        private String source;
        private String author;
        private Integer pageNum;// Optional
    }
}