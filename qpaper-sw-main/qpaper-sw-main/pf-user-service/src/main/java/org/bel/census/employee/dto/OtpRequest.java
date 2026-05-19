package org.bel.census.employee.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OtpRequest {

    private String mobileOtp;

    private String emailOtp;

    private String token;

    private String emailId;

    private String phoneNo;

}
