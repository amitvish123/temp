package org.bel.mdms.dto;

import org.bel.mdms.entity.Module;

import java.util.Collections;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ModuleBulkResponseDto {
	private int totalModulesSentForCreation;
    private int totalModulesNotCreated;
    private int totalModulesCreated;
    private List<Module> modulesCreated;
    private List<String> errorDescList;

    public static ModuleBulkResponseDto empty() {
        return ModuleBulkResponseDto.builder()
                .totalModulesSentForCreation(0)
                .totalModulesCreated(0)
                .totalModulesNotCreated(0)
                .modulesCreated(Collections.emptyList())
                .errorDescList(Collections.emptyList())
                .build();
    }
}
