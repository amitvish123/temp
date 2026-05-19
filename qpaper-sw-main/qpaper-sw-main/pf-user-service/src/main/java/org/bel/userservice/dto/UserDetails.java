package org.bel.userservice.dto;


import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.bel.userservice.entity.AuditDetails;
import org.bel.userservice.entity.User2TenantMap;
import org.bel.userservice.entity.User2RoleMap;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public class UserDetails {

    private UUID uuid;

    private String firstName;

    private String middleName;

    private String lastName;

    private String phoneNo;

    private String altPhoneNo;

    private String emailId;

    private String username;

    private String password;

    private int failedAttempts=0;

    private AuditDetails auditDetails;

    private Boolean isDeleted = false;

    private String status;

    private LocalDateTime deletedAt;

    private List<User2TenantMap> user2TenantMap = new ArrayList<>();
    private List<User2RoleMap> user2RoleMap = new ArrayList<>();

    @JsonCreator
    public UserDetails(
            @JsonProperty("uuid") UUID uuid,
            @JsonProperty("firstName") String firstName,
            @JsonProperty("middleName") String middleName,
            @JsonProperty("lastName") String lastName,
            @JsonProperty("phoneNo") String phoneNo,
            @JsonProperty("altPhoneNo") String altPhoneNo,
            @JsonProperty("emailId") String emailId,
            @JsonProperty("username") String username,
            @JsonProperty("password") String password,
            @JsonProperty("failedAttempts") int failedAttempts,
            @JsonProperty("auditDetails") AuditDetails auditDetails,
            @JsonProperty("isDeleted") Boolean isDeleted,
            @JsonProperty("status") String status,
            @JsonProperty("deletedAt") LocalDateTime deletedAt,
            @JsonProperty("user2TenantMap") List<User2TenantMap> user2TenantMap,
            @JsonProperty("user2RoleMap") List<User2RoleMap> user2RoleMap
    ) {
        this.uuid = uuid;
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.phoneNo = phoneNo;
        this.altPhoneNo = altPhoneNo;
        this.emailId = emailId;
        this.username = username;
        this.password = password;
        this.failedAttempts = failedAttempts;
        this.auditDetails = auditDetails;
        this.isDeleted = isDeleted;
        this.status = status;
        this.deletedAt = deletedAt;
        this.user2TenantMap = user2TenantMap == null ? new ArrayList<>() : user2TenantMap;
        this.user2RoleMap = user2RoleMap == null ? new ArrayList<>() : user2RoleMap;
    }

    public UserDetails() {

    }
}
