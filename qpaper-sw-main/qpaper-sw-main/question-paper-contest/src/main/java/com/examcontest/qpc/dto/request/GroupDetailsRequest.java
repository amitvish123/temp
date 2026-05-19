package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GroupDetailsRequest {
    @NotBlank(message = "Master question code is required")
    private String masterQnCode;

    @NotBlank(message = "Option is required")
    private String option;

    @NotBlank(message = "Group ID is required")
    private String groupId;

    private FilterParams filters;
    private SortParams sort;
    private PaginationParams pagination;

    @Data
    public static class FilterParams {
        private String contestText;
    }

    @Data
    public static class SortParams {
        private String field = "createdAt";
        private String direction = "DESC";
    }

    @Data
    public static class PaginationParams {
        private Integer page = 0;
        private Integer size = 20;
    }
}