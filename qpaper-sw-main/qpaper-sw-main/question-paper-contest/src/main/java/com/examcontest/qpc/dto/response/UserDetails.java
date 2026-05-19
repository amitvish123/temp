package com.examcontest.qpc.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDetails {
    private String uuid;
    private String firstName;
    private String lastName;
    private String email;
    private String username;
    private String selectedTenantId;
    private List<String> selectedRoleIds;
}
