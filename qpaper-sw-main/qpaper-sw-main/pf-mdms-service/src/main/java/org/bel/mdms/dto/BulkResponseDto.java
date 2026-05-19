package org.bel.mdms.dto;

import java.util.List;

import org.bel.mdms.entity.*;
import org.bel.mdms.entity.Module;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BulkResponseDto {
	private Integer totalRecordsSentForCreation;
    private Integer totalRecordsCreated;
    private Integer totalRecordsNotCreated;
    private Integer totalRolesCreated;
    private Integer totalRolesNotCreated;
    private Integer totalTenantsCreated;
    private Integer totalTenantsNotCreated;
    private Integer totalResourcesCreated;
    private Integer totalResourcesNotCreated;
    private Integer totalResourceAccessCreated;
    private Integer totalResourceAccessNotCreated;
    private Integer totalModulesCreated;
    private Integer totalModulesNotCreated;
    private Integer totalModuleMappingCreated;
    private Integer totalModuleMappingNotCreated;
    private Integer totalDepartmentsCreated;
    private Integer totalDepartmentsNotCreated;
    private List<RoleResponseDto> rolesCreated;
    private List<Tenant> tenantsCreated;
    private List<Resource> resourcesCreated;
    private List<ResourceAccess> resourceAccessCreated;
    private List<Module> modulesCreated;
    private List<Module2TenantMap> moduleMappingCreated;
    private List<Department> departmentsCreated;
    private List<String> errorDescList;
}
