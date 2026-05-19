package com.examcontest.qpc.dto.gatewayDto;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
    private UUID uuid;

    private String firstName;

    private String middleName;

    private String lastName;

    private String phoneNo;

    private String altPhoneNo;

    private String emailId;

    private String aadhaarNumber;

    private String panNumber;

    private String username;

    private String password;

    private Integer failedAttempts;

    private AuditDetails auditDetails;

    private Boolean isDeleted;

    private Boolean isDisabled;

}
