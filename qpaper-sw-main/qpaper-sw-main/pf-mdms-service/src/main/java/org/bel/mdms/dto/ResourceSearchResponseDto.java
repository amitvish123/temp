package org.bel.mdms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bel.mdms.entity.Resource;

import java.util.List;

@Data
@AllArgsConstructor
@Builder
@NoArgsConstructor
public class ResourceSearchResponseDto {
    private List<Resource> Resource;
    private Long totalCount;
}
