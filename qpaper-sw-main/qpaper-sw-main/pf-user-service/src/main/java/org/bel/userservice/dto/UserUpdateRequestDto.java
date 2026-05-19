package org.bel.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bel.census.employee.dto.RequestInfo;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateRequestDto {
    private RequestInfo requestInfo;

    private boolean forceDelete;
    //Added validations for fields
    private UserUpdatesDto userUpdatesDto;
}
