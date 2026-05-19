package org.bel.mdms.dto;

import org.bel.mdms.entity.*;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ModuleMappingBulkResponseDto {
	private int totalModuleMappingSentForCreation;
    private int totalModuleMappingNotCreated;
    private int totalModuleMappingCreated;
    private List<Module2TenantMap> moduleMappingCreated;
    private List<String> errorDescList;
}
