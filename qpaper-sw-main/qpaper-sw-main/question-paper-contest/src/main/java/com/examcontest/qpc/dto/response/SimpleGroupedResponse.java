package com.examcontest.qpc.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class SimpleGroupedResponse {
    private boolean success = true;
    private String message = "Grouped contests fetched";
    private long totalContests;
    private long totalGroups;
    private Map<String, Long> statusCounts = new HashMap<>();
    private List<SimpleGroup> groups = new ArrayList<>();

    @Data
    public static class SimpleGroup {
        private String groupId;
        private String displayName;
        private long contestCount;
        private Map<String, Long> statusCounts = new HashMap<>();
        private LocalDateTime latestDate;
    }
}
