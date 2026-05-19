package org.bel.census.employee.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserAllotmentDto {
    @NotNull(message = "UUID must not be null")
    private UUID uuid;
    @NotNull(message = "Employee UUID must not be null")
    private UUID userUuid;
    @NotNull(message = "LGD code must not be null")
    private String lgdCode;
}
