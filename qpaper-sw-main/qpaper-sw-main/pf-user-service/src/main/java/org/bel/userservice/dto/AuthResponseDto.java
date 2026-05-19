package org.bel.userservice.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthResponseDto {
    private String token;
    private AuthUserDto userDetails;
    private String selectedTenantId;
    private List<String> selectedRoleIds;
    private boolean mobileOtpRequired;
    private boolean emailOtpRequired;
    private String maskedMobileNumber;
    private String maskedEmailId;

    private String message;

    private String messageCode;
    private long idleTimeout;

    @JsonProperty("password_change_required")
    private Boolean passwordChangeRequired;

    /** Temp token for password-change flow; only present when password_change_required is true. */
    @JsonProperty("password_change_token")
    private String passwordChangeToken;

    private String hostedEnvironment;
}
