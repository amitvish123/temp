package com.examcontest.qpc.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserDto {

    private String firstName;
    private String lastName;
    private String phoneNo;
    private String emailId;
    private String lgdCode;
    private String creationDescription; // Optional field for context-specific data
    //	private String username;
//	private String password;
    private String aadhaarNumber;
    private String panNumber;
    private String designation;
    private String organisation;
    private List<String> lgdCodes;
    private String tenantId;
    private String roleId;
}
