package com.examcontest.qpc.dto.response;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class GroupDetailsResponse {
    private boolean success = true;
    private String message;
    private ResponseData data;

    @Data
    public static class ResponseData {
        private String masterQnCode;
        private String option;
        private String optionText;
        private GroupInfo groupInfo;
        private Summary summary;
        private AppliedFilters appliedFilters;
        private List<ContestDetail> contests;
        private Pagination pagination;
        private List<Breadcrumb> breadcrumb;
    }

    @Data
    public static class GroupInfo {
        private String groupId;
        private String source;
        private String author;
        private Integer pageNo;
        private String displayName;
    }

    @Data
    public static class Summary {
        private Long totalContests;
        private Long filteredContests;
    }

    @Data
    public static class AppliedFilters {
        private String contestText;
    }

    @Data
    public static class ContestDetail {
        private Long contestId;
        private String contestText;
        private List<String> allSources;
        private String author;
        private Integer pageNo;
        private CreatedBy createdBy;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private List<Evidence> evidences;
        private List<Comment> comments;

        public void setSimilarContestsCount(int similarCount) {
        }
    }

    @Data
    public static class CreatedBy {
        private String userId;
        private String userName;
        private String email;
    }

    @Data
    public static class Evidence {
        private Long evidenceId;
        private String evidenceType;
        private String evidenceUrl;
        private String description;
    }

    @Data
    public static class Comment {
        private Long commentId;
        private String commentText;
        private String commentBy;
        private LocalDateTime commentAt;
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

    @Data
    public static class Breadcrumb {
        private String level;
        private String id;
        private String displayName;
    }
}