package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserSearchDto {
    private RequestInfo requestInfo;
    private UUID uuid;
    private String firstName;
    private String middleName;
    private String lastName;
    private String phoneNo;
    private String altPhoneNo;
    private String emailId;
    private String username;
    private List<String> roleIds;
    private List<String> tenantIds;
    private Integer count;
    private Integer offset;
    private String aadhaarNumber;
    private String panNumber;

}
