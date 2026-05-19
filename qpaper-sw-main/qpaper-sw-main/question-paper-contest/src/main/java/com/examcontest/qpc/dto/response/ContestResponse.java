package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContestResponse {
    private Long id;
    private String masterQnCode;
    private String candidateName;
    private String candidateEmail;
    private String candidateUrn;
    private Integer qnNum;
    private String set;
    private String subject;
    private String keyAnswer;
    private String candidateOption;
    private String reason;
   // private String source;
    //private String author;
    //private String pageNum;
    private Boolean isDraft;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime submittedAt;

    // Changed to support multiple files
    private List<FileInfo> files = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FileInfo {
        private Long id;
        private String fileName;
        private String fileStoreId;
        private Long fileSize;
        private String source;
        private String author;
        private Integer pageNum;
        private String fileType;
        private LocalDateTime uploadedAt;
    }
}