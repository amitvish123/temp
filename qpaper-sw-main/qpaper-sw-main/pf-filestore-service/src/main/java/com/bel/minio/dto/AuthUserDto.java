package com.bel.minio.dto;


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
//
//
//    private String altPhoneNo;
//
//
    private String emailId;
//
//
    private String username;
//
//    private String picture;
//
//	private String usertype;
//
//	private String attribute2;
//
//	private String attribute3;
}
