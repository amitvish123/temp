package org.bel.userservice.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaginationRequest {
    private Integer page = 1;        // 1-indexed from frontend
    private Integer limit = 10;      // rows per page
    private Integer offset;          // calculated: (page-1) * limit
    private String sortBy = "username";  // default sort column
    private String sortOrder = "ASC";    // ASC or DESC

    // getOffset to override lombok's default implementation

    public int getOffset() {
        if (offset != null) return offset;
        return (page - 1) * limit;
    }
}
