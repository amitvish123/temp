package org.bel.userservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for the self-service change-password flow:
 * an already-authenticated user updating their own password by
 * supplying the current password plus a new one. No password_change_token
 * is required (that's only used for the forced first-login flow).
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChangeOwnPasswordRequestDto {

    @Valid
    private RequestInfo requestInfo;

    @NotBlank(message = "old_password is required")
    @JsonProperty("old_password")
    private String oldPassword;

    @NotBlank(message = "new_password is required")
    @JsonProperty("new_password")
    private String newPassword;
}
