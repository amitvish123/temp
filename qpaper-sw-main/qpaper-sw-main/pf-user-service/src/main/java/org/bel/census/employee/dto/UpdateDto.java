package org.bel.census.employee.dto;

import jakarta.validation.Valid;
import lombok.Data;

@Data
public class UpdateDto {
    @Valid
    private RequestInfo requestInfo;

    @Valid
    private UserAllotmentDto allotmentDto;
}
