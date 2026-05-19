package com.examcontest.qpc.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContestSubmitRequest {



    private String examIdentifier;
    private String examYear;

    @NotEmpty(message = "Contests list cannot be empty")
    @Valid
    private List<ContestItem> contests;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContestItem {
        @NotNull(message = "Contest ID is required")
        private Long id;
        private String candidateOption;
        private String reason;

        private String set;
        private String subject;


        // Changed to support multiple files
        private List<FileInfo> files = new ArrayList<>();


        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class FileInfo {
            private String fileName;
            private String fileStoreId;
            private Long fileSize;
            private String fileType;
            private String source;
            private String author;
            private Integer pageNum;
        }
    }
}
