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
public class UserPaginationSearchDto {

    private RequestInfo requestInfo;
    private boolean sameTenant;

    // NEW: Pagination parameters
    private PaginationRequest pagination;

    // NEW: Filter parameters
    private UserFilterRequest filters;


}
