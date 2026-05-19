package org.bel.mdms.dto;

import java.util.Collections;
import java.util.List;
import org.bel.mdms.entity.ResourceAccess;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ResourceAccessResponseDto {
	private int totalResourceAccessSentForCreation;
    private int totalResourceAccessNotCreated;
    private int totalResourceAccessCreated;
    private List<ResourceAccess> resourceAccessCreated;
    private List<String> errorDescList;

    public static ResourceAccessResponseDto empty() {
        return ResourceAccessResponseDto.builder()
                .totalResourceAccessSentForCreation(0)
                .totalResourceAccessCreated(0)
                .totalResourceAccessNotCreated(0)
                .resourceAccessCreated(Collections.emptyList())
                .errorDescList(Collections.emptyList())
                .build();
    }
}
