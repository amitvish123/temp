package com.examcontest.qpc.dto.response;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class GroupsMetadataResponse {
    private boolean success = true;
    private String message;
    private ResponseData data;

    @Data
    public static class ResponseData {
        private String masterQnCode;
        private String option;
        private String optionText;
        private Summary summary;
        private AppliedFilters appliedFilters;
        private List<GroupMetadata> groups;
        private Pagination pagination;
    }

    @Data
    public static class Summary {
        private Long totalContests;
        private Integer totalGroups;
        private Long filteredContests;
        private Integer filteredGroups;
    }

    @Data
    public static class AppliedFilters {
        private String source;
        private String author;
    }

    @Data
    public static class GroupMetadata {
        private String groupId;
        private GroupKey groupKey;
        private String displayName;
        private Long contestCount;
        private Integer uniqueContestTexts;
        private LocalDateTime latestContestDate;
        private LocalDateTime oldestContestDate;
    }

    @Data
    public static class GroupKey {
        private String source;
        private String author;
        private Integer pageNo;
    }

    @Data
    public static class Pagination {
        private Integer currentPage;
        private Integer pageSize;
        private Integer totalPages;
        private Long totalElements;
        private Boolean hasNext;
        private Boolean hasPrevious;
    }
}