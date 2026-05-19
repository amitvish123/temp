package com.examcontest.qpc.dto.response;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class OptionsMetadataResponse {
        private boolean success;
        private String message;
        private ResponseData data;

        @Data
        public static class ResponseData {
            private String masterQnCode;
            private String questionText;
            private Integer qnNum;
            private Long totalContests;
            private Map<String, Long> optionsCount; // NEW: {"A": 0, "B": 0, "C": 1, "D": 0}
            private List<ContestedOption> contestedOptions;
            private List<String> nonContestedOptions;
        }

        @Data
        public static class ContestedOption {
            private String option;
            private String optionText;
            private Long contestCount;
            private Integer uniqueSources;
            private Integer uniqueAuthors;
            private LocalDateTime latestContestDate;
        }
    }