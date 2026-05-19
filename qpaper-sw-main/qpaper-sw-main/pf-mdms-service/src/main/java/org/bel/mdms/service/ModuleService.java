package org.bel.mdms.service;

import java.io.IOException;
import java.util.*;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.bel.mdms.dto.*;
import org.bel.mdms.entity.*;
import org.bel.mdms.entity.Module;
import org.bel.mdms.repository.*;
import org.bel.mdms.util.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class ModuleService {

	@Autowired
	private ModuleRepository modulesRepository;

	@Autowired
	private TenantRepo tenantRepository;

	@Autowired
	private Module2TenantMapRepo moduleTenantRepo;
	
	@Value("${page.limit}")
	private int pageLimit;
	
	@Autowired
    private CommonUtils commonUtils;

	public Module createModule(ModuleRequestDto moduleDto) {
		log.info("Starting module creation process");

		User user = moduleDto.getRequestInfo().getUserInfo().getUserDetails();
		String moduleCode = moduleDto.getModuleDto().getCode();

		if (!StringUtils.hasText(moduleCode)) {
			throw new CustomException("INVALID_INPUT", "Module Code must not be empty.");
		}

		log.debug("Checking if module exists with code: {}", moduleCode);
		if (modulesRepository.existsById(moduleCode)) {
			log.warn("Module already exists with ID: {}", moduleCode);
			throw new CustomException("INVALID_INPUT", "Module already exists.");
		}

		Module entity = new ModelMapper().map(moduleDto.getModuleDto(), Module.class);
		entity.setId(moduleCode);
		entity.setAuditDetails(PfUtil.generateAuditDetails(user, true, null));
		log.debug("Mapped Module entity: {}", entity);

		Module savedModule = modulesRepository.save(entity);
		log.info("Module created successfully with ID: {}", savedModule.getId());

		return savedModule;
	}

	public Module updateModule(ModuleRequestDto updatedModuleDto) {
		log.info("Starting module update process");

		User user = updatedModuleDto.getRequestInfo().getUserInfo().getUserDetails();
		ModuleDto moduleDto = updatedModuleDto.getModuleDto();
		log.debug("Module DTO: {}", moduleDto);

		String code = StringUtils.hasText(moduleDto.getId()) ? moduleDto.getId() : moduleDto.getCode();

		if (!StringUtils.hasText(code)) {
			throw new CustomException("INVALID_INPUT", "Module Code/ID must not be empty.");
		}

		log.debug("Trying to find module by ID: {}", code);
		Module existModule = modulesRepository.findById(code).orElseThrow(() -> {
			log.warn("Module not found for code/id: {}", code);
			return new CustomException("INVALID_INPUT", "Module not found.");
		});

		// Map DTO to entity and retain existing audit details
		Module entity = new ModelMapper().map(moduleDto, Module.class);
		entity.setAuditDetails(PfUtil.generateAuditDetails(user, false, existModule.getAuditDetails()));

		log.debug("Mapped updated Module entity: {}", entity);

		Module savedModule = modulesRepository.save(entity);
		log.info("Module updated successfully with ID: {}", savedModule.getId());

		return savedModule;
	}

	public void deleteModule(ModuleRequestDto moduleReqDto) {
		log.info("Starting module deletion process");

		ModuleDto moduleDto = moduleReqDto.getModuleDto();
		String code = moduleDto.getId() != null ? moduleDto.getId() : moduleDto.getCode();

		if (!StringUtils.hasText(code)) {
			log.warn("Module code or ID is missing.");
			throw new CustomException("INVALID_INPUT", "Module code or ID is required.");
		}

		log.debug("Trying to find module by code: {}", code);

		Module existModule = modulesRepository.findById(code).orElseThrow(() -> {
			log.warn("Module not found for code: {}", code);
			return new CustomException("INVALID_INPUT", "Module not found.");
		});

		modulesRepository.delete(existModule);
		log.info("Module '{}' deleted successfully", code);
	}


    public List<Module> searchModulesByParam(RequestInfo requestInfo, String id, Integer count, Integer offset) {
        log.info("Starting module search process");
        log.debug("Search parameters - ID: {}, Count: {}, Offset: {}", id, count, offset);

        List<Module> modules = modulesRepository.getByParams(id, count != null ? count : pageLimit, offset);
        log.info("Module search completed with {} results", modules.size());

        return modules;
    }

	public Module2TenantMap createModuleTenantRelation(Module2TenantRequestDto moduleTenantDto) {
		log.info("Starting module-tenant relation creation process");

		User user = moduleTenantDto.getRequestInfo().getUserInfo().getUserDetails();
		Module2TenantMapDto moduleTenant = moduleTenantDto.getModuleTenantDto();
		log.debug("Module2TenantMapDto: {}", moduleTenant);

		String moduleId = moduleTenant.getModuleId();
		if (!StringUtils.hasText(moduleId)) {
			throw new CustomException("INVALID_INPUT", "Module ID must not be empty.");
		}

		Module existModule = modulesRepository.findById(moduleId).orElseThrow(() -> {
			log.warn("Module not found with ID: {}", moduleId);
			return new CustomException("INVALID_INPUT", "Module not found.");
		});

		Tenant existTenant = tenantRepository.findById(moduleTenant.getTenantId()).orElseThrow(() -> {
			log.warn("Tenant not found with ID: {}", moduleTenant.getTenantId());
			return new CustomException("INVALID_INPUT", "Tenant not found.");
		});

		// Prevent circular serialization issues if any
		existTenant.setTenant2RoleMap(null);
		existTenant.setTenant2TenantMap(null);

		if (moduleTenantRepo.existsByModuleIdAndTenantId(moduleId, moduleTenant.getTenantId())) {
			log.warn("Module Tenant Relation already exists for Module ID: {} and Tenant ID: {}", moduleId,
					moduleTenant.getTenantId());
			throw new CustomException("INVALID_INPUT", "Module Tenant Relation already exists.");
		}

		Module2TenantMap entity = new ModelMapper().map(moduleTenant, Module2TenantMap.class);
		entity.setModule(existModule);
		entity.setTenant(existTenant);
		entity.setAuditDetails(PfUtil.generateAuditDetails(user, true, null));
		log.debug("Mapped Module2TenantMap entity: {}", entity);

		Module2TenantMap savedEntity = moduleTenantRepo.save(entity);
		log.info("Module-tenant relation created successfully with ID: {}", savedEntity.getUuid());

		return savedEntity;
	}

	public Module2TenantMap updateModuleTenantRelation(Module2TenantRequestDto updatedModuleTenantDto) {
		log.info("Starting module-tenant relation update process");

		User user = updatedModuleTenantDto.getRequestInfo().getUserInfo().getUserDetails();
		Module2TenantMapDto updatedModuleTenant = updatedModuleTenantDto.getModuleTenantDto();
		log.debug("Updated Module2TenantMapDto: {}", updatedModuleTenant);

		UUID relationUuid = updatedModuleTenant.getUuid();
		if (relationUuid == null) {
			throw new CustomException("INVALID_INPUT", "ModuleTenantRelation UUID must not be empty.");
		}

		Module2TenantMap existMap = moduleTenantRepo.findById(relationUuid).orElseThrow(() -> {
			log.warn("ModuleTenantRelation not found with UUID: {}", relationUuid);
			return new CustomException("INVALID_INPUT", "ModuleTenantRelation not found.");
		});

		String moduleId = updatedModuleTenant.getModuleId();
		if (!StringUtils.hasText(moduleId)) {
			throw new CustomException("INVALID_INPUT", "Module ID must not be empty.");
		}

		Module existModule = modulesRepository.findById(moduleId).orElseThrow(() -> {
			log.warn("Module not found with ID: {}", moduleId);
			return new CustomException("INVALID_INPUT", "Module not found.");
		});

		Tenant existTenant = tenantRepository.findById(updatedModuleTenant.getTenantId()).orElseThrow(() -> {
			log.warn("Tenant not found with ID: {}", updatedModuleTenant.getTenantId());
			return new CustomException("INVALID_INPUT", "Tenant not found.");
		});

		// Clean tenant references to avoid circular serialization problems
		if (existTenant.getTenant2RoleMap() != null) {
			existTenant.getTenant2RoleMap().forEach(orMap -> {
				if (orMap.getRole() != null) {
					orMap.getRole().setParentRole(null);
				}
			});
		}

		if (existTenant.getTenant2TenantMap() != null) {
			existTenant.getTenant2TenantMap().forEach(ooMap -> {
				if (ooMap.getChildTenant() != null) {
					ooMap.getChildTenant().setTenant2RoleMap(null);
					ooMap.getChildTenant().setTenant2TenantMap(null);
				}
			});
		}

		Module2TenantMap entity = new ModelMapper().map(updatedModuleTenant, Module2TenantMap.class);
		entity.setModule(existModule);
		entity.setTenant(existTenant);
		entity.setAuditDetails(PfUtil.generateAuditDetails(user, false, existMap.getAuditDetails()));
		log.debug("Mapped updated Module2TenantMap entity: {}", entity);

		Module2TenantMap savedEntity = moduleTenantRepo.save(entity);
		log.info("Module-tenant relation updated successfully with ID: {}", savedEntity.getUuid());

		return savedEntity;
	}

    public void deleteModuleTenantRelation(Module2TenantRequestDto moduleTenantDto) {
        try {
            log.info("Starting module-tenant relation deletion process");

            UUID uuid = moduleTenantDto.getModuleTenantDto().getUuid();
            log.debug("ModuleTenantRelation UUID: {}", uuid);

            if (uuid == null) {
                log.warn("ModuleTenantRelation UUID must not be empty");
                throw new CustomException("INVALID INPUT", "ModuleTenantRelation UUID must not be empty.");
            }

            Module2TenantMap module2TenantMap = moduleTenantRepo.findById(uuid)
                    .orElseThrow(() -> {
                        log.warn("ModuleTenantRelation not found with UUID: {}", uuid);
                        return new CustomException("INVALID INPUT", "ModuleTenantRelation not found.");
                    });

            moduleTenantRepo.delete(module2TenantMap);
            log.info("Module-tenant relation '{}' deleted successfully", uuid);

        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage(), e);
            throw e;
        }
    }

    public List<Module2TenantMap> searchModuleTenantRelationsByParameter(RequestInfo requestInfo, UUID uuid, String moduleId,
																	  String tenantName, String tenantId, Integer count, Integer offset) {
        log.info("Starting module-tenant relation search process");
        log.debug("Search parameters - UUID: {}, Module ID: {}, Tenant Name: {}, Tenant ID: {}, Count: {}, Offset: {}",
                uuid, moduleId, tenantName, tenantId, count, offset);

        List<Module2TenantMap> moduleLists = moduleTenantRepo.searchModuleTenantByParams(uuid, moduleId, tenantName, tenantId, count != null ? count : pageLimit, offset);

        for (Module2TenantMap module2TenantMap : moduleLists) {
            Tenant tenantList = module2TenantMap.getTenant();

            List<Tenant2RoleMap> tenant2RoleMap = tenantList.getTenant2RoleMap();
            List<Tenant2RoleMap> newTenant2RoleMap = new ArrayList<>();

            for (Tenant2RoleMap orMap : tenant2RoleMap) {
                orMap.getRole().setParentRole(null);
                newTenant2RoleMap.add(orMap);
            }

            tenantList.setTenant2RoleMap(newTenant2RoleMap);

            List<Tenant2TenantMap> tenant2TenantMap = tenantList.getTenant2TenantMap();
            List<Tenant2TenantMap> newTenant2TenantMap = new ArrayList<>();

            for (Tenant2TenantMap ooMap : tenant2TenantMap) {
                ooMap.getChildTenant().setTenant2RoleMap(null);
                ooMap.getChildTenant().setTenant2TenantMap(null);
                newTenant2TenantMap.add(ooMap);
            }

            tenantList.setTenant2TenantMap(newTenant2TenantMap);
        }

        log.info("Module-tenant relation search completed with {} results", moduleLists.size());
        return moduleLists;
    }

//	public String getModuleUuid(String code) {
//		Module module = modulesRepository.findByCode(code);
//		return module.getId();
//	}
	
	public ModuleBulkResponseDto createModules(MultipartFile file, RequestInfo requestInfo, String actionType)
			throws InvalidDataException, IOException {
		// TODO Auto-generated method stub
		if ("DELETE_AND_UPDATE".equals(actionType)) {
			commonUtils.clearRepositoryData(modulesRepository, "Module", true);
		}

		List<ModuleDto> modules = parseExcelFile(file, ExcelDataType.MODULE_DATA);
		return processModuleCreation(requestInfo, modules);
	}

	@SuppressWarnings("unchecked")
	private <T> List<T> parseExcelFile(MultipartFile file, ExcelDataType excelDataType)
			throws IOException, InvalidDataException {
		List<T> resultList = new ArrayList<>();

		try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
			String defaultSheetName = commonUtils.getDefaultSheetName(excelDataType);
			Sheet sheet = workbook.getSheet(defaultSheetName);

			// Fallback to first sheet if named sheet is not found
			if (sheet == null) {
				sheet = workbook.getSheetAt(0);
			}

			Row headerRow = sheet.getRow(0);

			if (headerRow == null) {
				throw new InvalidDataException("Header row is missing.");
			}

			List<String> expectedHeaders = commonUtils.getHeaders(excelDataType);
			Map<String, Integer> headerMap = commonUtils.buildHeaderIndexMap(headerRow, expectedHeaders);

			for (Row row : sheet) {
				if (row.getRowNum() == 0 || commonUtils.isRowEmpty(row))
					continue;

				T dto = switch (excelDataType) {
				case MODULE_DATA -> (T) mapRowToModuleDto(row, headerMap);
				default -> throw new InvalidDataException("Unknown Excel type: " + excelDataType);
				};
				resultList.add(dto);
			}
		}
		return resultList;
	}

	private ModuleDto mapRowToModuleDto(Row row, Map<String, Integer> headerMap) {
		String code = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "code"));
		String desc = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "description"));
		String enabledStr = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "enabled"));

		boolean enabled = "TRUE".equalsIgnoreCase(enabledStr);

		return ModuleDto.builder().code(code).desc(desc).enable(enabled).build();
	}

	private ModuleBulkResponseDto processModuleCreation(RequestInfo requestInfo, List<ModuleDto> modules) {
		List<Module> createdModules = new ArrayList<>();
		List<String> errorDescList = new ArrayList<>();
		int totalModulesSent = modules.size();
		int totalModulesCreated = 0;
		int totalModulesNotCreated = 0;
		int rowNo = 2;

		for (ModuleDto moduleDto : modules) {
			try {
				ModuleRequestDto moduleRequestDto = ModuleRequestDto.builder().moduleDto(moduleDto)
						.requestInfo(requestInfo).build();

				Module createdModule = createModule(moduleRequestDto);
				createdModules.add(createdModule);
				totalModulesCreated++;

			} catch (CustomException ce) {
				totalModulesNotCreated++;
				errorDescList.add("Row: " + rowNo + " - " + ce.getMessage());
				log.warn("CustomException during module creation at row {}: {}", rowNo, ce.getMessage());
			} catch (Exception e) {
				totalModulesNotCreated++;
				errorDescList.add("Row: " + rowNo + " - Unexpected error: " + e.getMessage());
				log.error("Unexpected error during module creation at row {}: {}", rowNo, e.getMessage(), e);
			}
			rowNo++;
		}

		return ModuleBulkResponseDto.builder().totalModulesSentForCreation(totalModulesSent)
				.totalModulesCreated(totalModulesCreated).totalModulesNotCreated(totalModulesNotCreated)
				.modulesCreated(createdModules).errorDescList(errorDescList).build();
	}

	public ModuleMappingBulkResponseDto createModuleMapping(RequestInfo requestInfo, Map<String, List<String>> moduleCodesFromTenantSheet) {
	    List<Module2TenantMap> moduleTenantMappings = new ArrayList<>();
	    List<String> errorDescList = new ArrayList<>();

	    int totalMappingAttempts = 0;
	    int totalMappingCreated = 0;
	    int totalMappingNotCreated = 0;

	    for (Map.Entry<String, List<String>> entry : moduleCodesFromTenantSheet.entrySet()) {
	        String tenantName = entry.getKey();
	        List<String> moduleCodes = entry.getValue();

	        Tenant tenant = tenantRepository.findByName(tenantName);
	        if (tenant == null) {
	            for (String code : moduleCodes) {
	                errorDescList.add("Tenant not found: " + tenantName + " (Module: " + code + ")");
	                totalMappingAttempts++;
	                totalMappingNotCreated++;
	            }
	            continue;
	        }

	        for (String code : moduleCodes) {
	            totalMappingAttempts++;
	            Module module = modulesRepository.findById(code).orElseThrow(() -> {
	    			log.warn("Module not found for code: {}", code);
	    			throw new CustomException("INVALID_INPUT", "Module not found.");
	    		});
	            if (module == null) {
	                errorDescList.add("Module not found for code: " + code + " (Tenant: " + tenantName + ")");
	                totalMappingNotCreated++;
	                continue;
	            }

	            try {
	                Module2TenantMapDto dto = Module2TenantMapDto.builder()
	                        .moduleId(module.getId())
	                        .tenantId(tenant.getId())
	                        .build();

	                Module2TenantRequestDto requestDto = Module2TenantRequestDto.builder()
	                        .moduleTenantDto(dto)
	                        .requestInfo(requestInfo)
	                        .build();

	                Module2TenantMap relation = createModuleTenantRelation(requestDto);
	                moduleTenantMappings.add(relation);
	                totalMappingCreated++;

	            } catch (CustomException ce) {
	                errorDescList.add("Mapping failed for Tenant: " + tenantName + ", Module: " + code + " - " + ce.getMessage());
	                totalMappingNotCreated++;
	            } catch (Exception e) {
	                errorDescList.add("Unexpected error while mapping Tenant: " + tenantName + ", Module: " + code + " - " + e.getMessage());
	                totalMappingNotCreated++;
	            }
	        }
	    }

	    return ModuleMappingBulkResponseDto.builder()
	            .totalModuleMappingSentForCreation(totalMappingAttempts)
	            .totalModuleMappingCreated(totalMappingCreated)
	            .totalModuleMappingNotCreated(totalMappingNotCreated)
	            .moduleMappingCreated(moduleTenantMappings)
	            .errorDescList(errorDescList)
	            .build();
	}
}
