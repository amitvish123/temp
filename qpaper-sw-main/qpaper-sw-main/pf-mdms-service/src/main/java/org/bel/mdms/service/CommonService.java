package org.bel.mdms.service;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.bel.mdms.dto.*;
import org.bel.mdms.util.CustomException;
import org.bel.mdms.util.InvalidDataException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class CommonService {
	
	@Autowired
	private RoleService roleService;
	
	@Autowired
	private TenantService tenantService;
	
	@Autowired
	private ResourceService resourceService;
	
	@Autowired
	private ModuleService moduleService;
	
	@Autowired
	private DepartmentService deptService;

    @Value("${role.template.sheet}")
    private String roleSheet;

    @Value("${tenant.template.sheet}")
    private String tenantSheet;

    @Value("${resource.template.sheet}")
    private String resourceSheet;

    @Value("${module.template.sheet}")
    private String moduleSheet;

    @Value("${dept.template.sheet}")
    private String deptSheet;

	public BulkResponseDto createBulkMdms(MultipartFile file, RequestInfo requestInfo, String actionType, String filterSheets)
	        throws InvalidDataException, IOException {

        // ✅ Parse and validate filterSheets
        if (filterSheets == null || filterSheets.trim().isEmpty()) {
            throw new CustomException("INVALID_INPUT", "Parameter 'filterSheets' is mandatory and must contain at least one sheet name.");
        }

        Set<String> sheetsToProcess = Arrays.stream(filterSheets.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());

        // Initialize response placeholders
        RoleBulkResponseDto roleResponse = RoleBulkResponseDto.empty();
        ResourceResponseDto resourceResponse = ResourceResponseDto.empty();
        ResourceAccessResponseDto accessResponse = ResourceAccessResponseDto.empty();
        TenantsResponseDto tenantResponse = TenantsResponseDto.empty();
        ModuleBulkResponseDto moduleResponse = ModuleBulkResponseDto.empty();
        DeptBulkResponseDto deptResponse = DeptBulkResponseDto.empty();
        ModuleMappingBulkResponseDto moduleMappingResponse = ModuleMappingBulkResponseDto.builder()
                .totalModuleMappingSentForCreation(0)
                .totalModuleMappingCreated(0)
                .totalModuleMappingNotCreated(0)
                .moduleMappingCreated(Collections.emptyList())
                .errorDescList(Collections.emptyList())
                .build();

        // ✅ Conditional processing

        // Process roles
        if (sheetsToProcess.contains(roleSheet)) {
            roleResponse = roleService.createRoles(file, requestInfo, actionType);
        }

        // Process resources & access
        if (sheetsToProcess.contains(resourceSheet)) {
            resourceResponse = resourceService.createResources(file, requestInfo, actionType);
            accessResponse = resourceService.createResourceAcess(file, requestInfo, actionType);
        }

        // Process tenants
        if (sheetsToProcess.contains(tenantSheet)) {
            tenantResponse = tenantService.createTenants(file, requestInfo, actionType, "false");
        }

        // Process modules
        if (sheetsToProcess.contains(moduleSheet)) {
            moduleResponse = moduleService.createModules(file, requestInfo, actionType);
        }
        
        // Process departments
        if (sheetsToProcess.contains(deptSheet)) {
            deptResponse = deptService.createBulkDeptment(file, requestInfo, actionType);
        }

        // Process module mapping (only if module or tenant processed)
        if (moduleResponse != null && sheetsToProcess.contains(moduleSheet)) {
            Map<String, List<String>> moduleCodesFromTenantSheet =
                    tenantService.extractTenantModulesMap(file, ExcelDataType.TENANT_DATA);

            moduleMappingResponse = moduleService.createModuleMapping(requestInfo, moduleCodesFromTenantSheet);
        }

	    // Totals
	    int totalRecordsSent = roleResponse.getTotalRolesSentForCreation()
	            + tenantResponse.getTotalTenantsSentForCreation()
	            + resourceResponse.getTotalResourcesSentForCreation()
	            + accessResponse.getTotalResourceAccessSentForCreation()
	            + (moduleResponse != null ? moduleResponse.getTotalModulesSentForCreation() : 0)
	            + moduleMappingResponse.getTotalModuleMappingSentForCreation()
	            + deptResponse.getTotalDepartmentsSentForCreation();

	    int totalCreated = roleResponse.getTotalRolesCreated()
	            + tenantResponse.getTotalTenantsCreated()
	            + resourceResponse.getTotalResourcesCreated()
	            + accessResponse.getTotalResourceAccessCreated()
	            + (moduleResponse != null ? moduleResponse.getTotalModulesCreated() : 0)
	            + moduleMappingResponse.getTotalModuleMappingCreated()
	            + deptResponse.getTotalDepartmentsCreated();

	    int totalNotCreated = roleResponse.getTotalRolesNotCreated()
	    		+ tenantResponse.getTotalTenantsNotCreated()
	            + resourceResponse.getTotalResourcesNotCreated()
	            + accessResponse.getTotalResourceAccessNotCreated()
	            + (moduleResponse != null ? moduleResponse.getTotalModulesNotCreated() : 0)
	            + moduleMappingResponse.getTotalModuleMappingNotCreated()
	            + deptResponse.getTotalDepartmentsNotCreated();

	    // Combine error messages
	    List<String> errorList = Stream.of(
	    		roleResponse.getErrorDescList(),
	            tenantResponse.getErrorDescList(),
	            resourceResponse.getErrorDescList(),
	            accessResponse.getErrorDescList(),
	            moduleResponse.getErrorDescList(),
	            moduleMappingResponse.getErrorDescList(),
	            deptResponse.getErrorDescList()
	    ).flatMap(Collection::stream).collect(Collectors.toList());

	    return BulkResponseDto.builder()
	            .totalRecordsSentForCreation(totalRecordsSent)
	            .totalRecordsCreated(totalCreated)
	            .totalRecordsNotCreated(totalNotCreated)
	            .totalRolesCreated(roleResponse.getTotalRolesCreated())
	            .totalRolesNotCreated(roleResponse.getTotalRolesNotCreated())
	            .totalTenantsCreated(tenantResponse.getTotalTenantsCreated())
	            .totalTenantsNotCreated(tenantResponse.getTotalTenantsNotCreated())
	            .totalResourcesCreated(resourceResponse.getTotalResourcesCreated())
	            .totalResourcesNotCreated(resourceResponse.getTotalResourcesNotCreated())
	            .totalResourceAccessCreated(accessResponse.getTotalResourceAccessCreated())
	            .totalResourceAccessNotCreated(accessResponse.getTotalResourceAccessNotCreated())
	            .totalModulesCreated(moduleResponse.getTotalModulesCreated())
	            .totalModulesNotCreated(moduleResponse.getTotalModulesNotCreated())
	            .totalModuleMappingCreated(moduleMappingResponse.getTotalModuleMappingCreated())
	            .totalModuleMappingNotCreated(moduleMappingResponse.getTotalModuleMappingNotCreated())
	            .totalDepartmentsCreated(deptResponse.getTotalDepartmentsCreated())
	            .totalDepartmentsNotCreated(deptResponse.getTotalDepartmentsNotCreated())
	            .rolesCreated(roleResponse.getRolesCreated())
	            .tenantsCreated(tenantResponse.getTenantsCreated())
	            .resourcesCreated(resourceResponse.getResourcesCreated())
	            .resourceAccessCreated(accessResponse.getResourceAccessCreated())
	            .modulesCreated(moduleResponse.getModulesCreated())
	            .moduleMappingCreated(moduleMappingResponse.getModuleMappingCreated())
	            .departmentsCreated(deptResponse.getDepartmentsCreated())
	            .errorDescList(errorList)
	            .build();
	}


}
