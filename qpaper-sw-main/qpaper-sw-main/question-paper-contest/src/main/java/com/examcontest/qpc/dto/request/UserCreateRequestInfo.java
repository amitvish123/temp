package com.examcontest.qpc.dto.request;

import lombok.Data;
import java.util.UUID;

@Data
public class UserCreateRequestInfo {

    private UserInfo userInfo;

    @Data
    public static class UserInfo {
        private UserDetails userDetails;
        private String selectedTenantId;
    }

    @Data
    public static class UserDetails {
        private String uuid;   // or String
    }
}
