package org.bel.userservice.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthUserDto {

    private UUID uuid;

    private String firstName;

    private String middleName;

    private String lastName;

    private String phoneNo;

    private String emailId;

    private String username;

    private String aadhaarNumber;

    private String panNumber;

    private String designation;

    private String organization;

    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String address1;

    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String address2;

    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String city;

    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String state;

    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String zip;
}
