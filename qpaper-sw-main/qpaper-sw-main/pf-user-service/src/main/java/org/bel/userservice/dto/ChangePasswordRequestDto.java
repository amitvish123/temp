package org.bel.userservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChangePasswordRequestDto {

    @Valid
    private RequestInfo requestInfo;

    @NotBlank(message = "password_change_token is required")
    @JsonProperty("password_change_token")
    private String passwordChangeToken;

    @NotBlank(message = "old_password is required")
    @JsonProperty("old_password")
    private String oldPassword;

    @NotBlank(message = "new_password is required")
    @JsonProperty("new_password")
    private String newPassword;
}
