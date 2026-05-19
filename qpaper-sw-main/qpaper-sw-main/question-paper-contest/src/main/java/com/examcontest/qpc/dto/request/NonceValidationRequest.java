package com.examcontest.qpc.dto.request;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;


/**
 * DTO for nonce validation request from frontend
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NonceValidationRequest {

    @NotNull(message = "Nonce is required")
    private String nonce;
}