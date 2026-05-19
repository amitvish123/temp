package org.bel.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserFilterRequest {

    private String name;        // searches firstName, middleName, lastName
    private String username;
    private String role;
    private String tenant;      //Used only when an admin is filtering search through tenant_id in his subordinate users(Sub-Tenant view)

}
