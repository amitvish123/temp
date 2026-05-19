package org.bel.mdms.dto;

import java.util.Collections;
import java.util.List;

import org.bel.mdms.entity.Resource;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ResourceResponseDto {
	private int totalResourcesSentForCreation;
    private int totalResourcesNotCreated;
    private int totalResourcesCreated;
    private List<Resource> resourcesCreated;
    private List<String> errorDescList;

    public static ResourceResponseDto empty() {
        return ResourceResponseDto.builder()
                .totalResourcesSentForCreation(0)
                .totalResourcesCreated(0)
                .totalResourcesNotCreated(0)
                .resourcesCreated(Collections.emptyList())
                .errorDescList(Collections.emptyList())
                .build();
    }
}
