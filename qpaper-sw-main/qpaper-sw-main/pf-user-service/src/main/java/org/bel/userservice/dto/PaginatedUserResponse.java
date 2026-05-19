package org.bel.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaginatedUserResponse {

    private List<UserDtlsProjection> users;
    private Long totalRecords;
    private Integer currentPage;
    private Integer pageSize;
    private Integer totalPages;

    public PaginatedUserResponse(List<UserDtlsProjection> users, Long totalRecords,
                                 Integer currentPage, Integer pageSize) {
        this.users = users;
        this.totalRecords = totalRecords;
        this.currentPage = currentPage;
        this.pageSize = pageSize;
        this.totalPages = (int) Math.ceil((double) totalRecords / pageSize);
    }
}
