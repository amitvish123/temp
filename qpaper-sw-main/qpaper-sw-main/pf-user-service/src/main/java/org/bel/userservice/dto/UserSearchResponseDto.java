package org.bel.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSearchResponseDto {

    private UUID uuid;

    private String firstName;

    private String middleName;

    private String lastName;

    private String phoneNo;

    private String altPhoneNo;

    private String emailId;

    private String username;

    private String password;

    private String gender;

    private String address1;

    private String address2;

    private String city;

    private String state;

    private String zip;

    private String picture;

    private String status;

    private String userStatusNote;

    //Returning all the Roles and Tenants associated
    private List<String> RoleIds;
    private List<String> TenantIds;

    //List of assignable Roles to the user - Used by admins only
    private List<String> assignableRoleIds;

    private Boolean isLocked;
}
