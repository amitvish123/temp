package org.bel.mdms.service;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.bel.mdms.dto.*;
import org.bel.mdms.entity.*;
import org.bel.mdms.repository.*;
import org.bel.mdms.util.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class TenantService {

	@Autowired
	private TenantRepo tenantRepo;

	@Autowired
	private RoleRepo roleRepo;

	@Autowired
	private Tenant2TenantMapRepo tenant2TenantMapRepo;

	@Autowired
	private Tenant2RoleMapRepo tenant2RoleMapRepo;
	
	@Autowired
	private UserRepo userRepo;
	
	@Value("${page.limit}")
	private int pageLimit;
	
	@Autowired
    private CommonUtils commonUtils;

	public Tenant createTenant(TenantRequestDto tenantDto) {
		try {
			log.info("Checking if tenant already exists with the name: {}",
					tenantDto.getTenantDto().getName());
			Tenant existTenant = tenantRepo.findByName(tenantDto.getTenantDto().getName());

			if (existTenant != null) {
				log.warn("Tenant already exists: {}", existTenant);
				throw new CustomException("INVALID INPUT", "Tenant already exists.");
			}

			User user = tenantDto.getRequestInfo().getUserInfo().getUserDetails();

			ModelMapper modelMapper = new ModelMapper();
			Tenant entity = modelMapper.map(tenantDto.getTenantDto(), Tenant.class);
			entity.setId(tenantDto.getTenantDto().getName());
			entity.setAuditDetails(PfUtil.generateAuditDetails(user, true, null));
			entity.setCode(tenantDto.getTenantDto().getCode() == null ? "TENANT-" + System.currentTimeMillis()
					: tenantDto.getTenantDto().getCode());

			Role role = null;

			String tenantRoleId = tenantDto.getTenantDto().getRoleId();

			// Try finding role by path first
			if (tenantRoleId != null) {
				Optional<Role> optionalRole = roleRepo.findById(tenantRoleId);
				if (optionalRole.isPresent()) {
					role = optionalRole.get();
					if (role.getType().equalsIgnoreCase("USER")) {
						log.warn("Role with ID {} is of type USER, which is invalid for this operation", role.getId());
						throw new CustomException("INVALID INPUT", "Role must be of type 'TENANT'.");
					}
				} else {
					log.warn("Role not found by path or ID.");
					throw new CustomException("INVALID_INPUT", "Tenant Role not found.");
				}
			}

			Tenant parentTenant = null;
			String parentTenantId = tenantDto.getTenantDto().getParentTenant();
			List<String> eligibleTenantRoles = new ArrayList<>();
			if (parentTenantId != null) {
				log.info("Fetching parent tenant with ID: {}", parentTenantId);
				parentTenant = tenantRepo.findById(parentTenantId)
						.orElseThrow(() -> new CustomException("INVALID INPUT", "Parent Tenant not found."));
				eligibleTenantRoles = roleRepo.getRoleNamesByTenantId(parentTenantId);
			}

			if (!eligibleTenantRoles.isEmpty() && !eligibleTenantRoles.contains(role.getName())) {
				log.error("Eligible Tenant Roles are: {}", eligibleTenantRoles);
				throw new CustomException("INVALID_TENANT_ROLE", "Tenant Role: '" + role.getName()
						+ "' is not associated with the given Parent Tenant: '" + parentTenant.getName() + "'.");
			}

			log.info("Saving new tenant entity");
			Tenant childTenant = tenantRepo.save(entity);

			log.info("Creating Tenant: {}", childTenant);

			Tenant2RoleMap tenant2RoleMap = Tenant2RoleMap.builder().tenant(entity).role(role).build();
			Tenant2RoleMap tenantRoleMap = tenant2RoleMapRepo.save(tenant2RoleMap);

			log.info("Assigning Role '{}' to Tenant '{}'", tenantRoleMap.getRole(), tenantRoleMap.getTenant());

			List<Tenant2RoleMap> listRolesList = new ArrayList<>();
			List<Tenant2TenantMap> listTenantsList = new ArrayList<>();

			listRolesList.add(tenantRoleMap);
			childTenant.setTenant2RoleMap(listRolesList);

			if (parentTenant != null) {
				Tenant2TenantMap tenant2TenantMap = Tenant2TenantMap.builder().childTenant(entity).parentTenant(parentTenant).build();
				Tenant2TenantMap tenantTenantMap = tenant2TenantMapRepo.save(tenant2TenantMap);
				listTenantsList.add(tenantTenantMap);
				log.info("Assigning Tenant '{}' to Tenant '{}'", tenantTenantMap.getParentTenant().getName(),
						tenantTenantMap.getChildTenant().getName());
			}

			log.info("Tenant creation process completed successfully");
			return childTenant;
		} catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw e;
		}
	}

	public TenantResponseDto updateTenant(TenantRequestDto updatedTenant) {
		try {
			TenantDto latestTenant = updatedTenant.getTenantDto();

			String tenantId = latestTenant.getId();
			String roleId = latestTenant.getRoleId();
//			String rolePath = latestTenant.getTenantRolePath();
			String parentTenantId = latestTenant.getParentTenant();

			if (tenantId == null) {
				log.warn("Tenant ID must not be null");
				throw new CustomException("INVALID INPUT", "Tenant ID must not be null.");
			}

			log.info("Fetching existing tenant with ID: {}", tenantId);
			Tenant existTenant = tenantRepo.findById(tenantId)
					.orElseThrow(() -> new CustomException("INVALID INPUT", "Tenant not found."));

			List<Tenant2RoleMap> tenantRoleMapList = new ArrayList<>();
			List<Tenant2TenantMap> tenantTenantMapList = new ArrayList<>();

			ModelMapper modelMapper = new ModelMapper();
			TenantResponseDto tenantResponseDto = new TenantResponseDto();

			List<RoleResponseDto> roleDtos = new ArrayList<>();
			List<Tenant2TenantResponseDto> tenantDtos = new ArrayList<>();

			if (roleId != null) {
				Role role = null;
				Optional<Role> optionalRole = roleRepo.findById(roleId);
				if (optionalRole.isPresent()) {
					role = optionalRole.get();
				} else {
					log.warn("Tenant Role not found with ID: {}", roleId);
					throw new CustomException("INVALID INPUT", "Tenant Role not found.");
				}

				if (role.getType().equalsIgnoreCase("USER")) {
					log.warn("Role with UUID {} is of type 'USER', which is invalid for this operation", roleId);
					throw new CustomException("INVALID INPUT", "Role must be of type 'TENANT'.");
				}

				log.info("Fetching Tenant2RoleMap for tenant UUID: {} and role path: {}", tenantId, roleId);
				Tenant2RoleMap roleMp = tenant2RoleMapRepo.getByRolePath(tenantId, roleId);

				Tenant2RoleMap tenantRoleMap;
				if (roleMp == null) {
					log.info("No existing Tenant2RoleMap found, creating new mapping.");
					Tenant2RoleMap tenant2RoleMap = Tenant2RoleMap.builder().tenant(existTenant).role(role).build();
					tenantRoleMap = tenant2RoleMapRepo.save(tenant2RoleMap);
					tenantRoleMapList.add(tenantRoleMap);
				} else {
					tenantRoleMapList.add(roleMp);
				}

				existTenant.setTenant2RoleMap(tenantRoleMapList);
				tenantResponseDto = modelMapper.map(existTenant, TenantResponseDto.class);

				for (Tenant2RoleMap tenantRole : tenantRoleMapList) {
					Role savedRole = tenantRole.getRole();
					RoleResponseDto roleResponseDto = modelMapper.map(savedRole, RoleResponseDto.class);

					if (savedRole.getParentRole() != null) {
						RoleParentDto parentDto = modelMapper.map(savedRole.getParentRole(), RoleParentDto.class);
						roleResponseDto.setParentRole(parentDto);
					}

					roleDtos.add(roleResponseDto);
				}
			}

			if (parentTenantId != null) {
				log.info("Fetching parent tenant with ID: {}", parentTenantId);
				Tenant parentTenant = tenantRepo.findById(parentTenantId)
						.orElseThrow(() -> new CustomException("INVALID INPUT", "Parent Tenant not found."));

				log.info("Fetching Tenant2TenantMap for tenant ID: {} and parent tenant ID: {}", tenantId,
						parentTenantId);
				Tenant2TenantMap tenantMp = tenant2TenantMapRepo.getByTenantId(tenantId, parentTenantId);

				Tenant2TenantMap tenantTenantMap;
				if (tenantMp == null) {
					log.info("No existing Tenant2TenantMap found, creating new mapping.");
					Tenant2TenantMap tenant2TenantRel = Tenant2TenantMap.builder().childTenant(existTenant).parentTenant(parentTenant).build();
					tenantTenantMap = tenant2TenantMapRepo.save(tenant2TenantRel);
					tenantTenantMapList.add(tenantTenantMap);
				} else {
					tenantTenantMapList.add(tenantMp);
				}

				existTenant.setTenant2TenantMap(tenantTenantMapList);

				for (Tenant2TenantMap tenantMap : tenantTenantMapList) {
					Tenant2TenantResponseDto tenant2TenantDto = new Tenant2TenantResponseDto();

					if (tenantMap.getParentTenant() != null) {
						List<Tenant2TenantMap> tenantMp1 = tenant2TenantMapRepo.getByChildTenant(tenantId);
						for (Tenant2TenantMap tenantMap2 : tenantMp1) {
							if (tenantMap2 != null) {
								tenant2TenantDto.setUuid(tenantMap.getUuid());
								SimpleTenantResponseDto childTenantDto = modelMapper.map(tenantMap2.getChildTenant(),
										SimpleTenantResponseDto.class);
								tenant2TenantDto.setChildTenant(childTenantDto);
								tenantDtos.add(tenant2TenantDto);
							} else {
								tenantDtos.add(null);
							}
						}
					}
				}
			}
			User user = updatedTenant.getRequestInfo().getUserInfo().getUserDetails();

			log.info("Mapping latest tenant details to entity");
			Tenant entity = modelMapper.map(latestTenant, Tenant.class);
			entity.setAuditDetails(PfUtil.generateAuditDetails(user, false, existTenant.getAuditDetails()));

			log.info("Saving updated tenant entity");
			tenantRepo.save(entity);

			tenantResponseDto.setTenant2RoleMap(roleDtos);
			tenantResponseDto.setTenant2TenantMap(tenantDtos);

			log.info("Tenant update process completed successfully");
			return tenantResponseDto;
		} catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw e;
		}
	}

	public void deleteTenant(TenantRequestDto tenantDto) {
		try {
			String tenantId = tenantDto.getTenantDto().getId();

			if (tenantId == null) {
				log.warn("Tenant UUID must not be empty.");
				throw new CustomException("INVALID INPUT", "Tenant ID must not be empty.");
			}

			log.info("Fetching tenant with ID: {}", tenantId);
			Tenant existTenant = tenantRepo.findById(tenantId)
					.orElseThrow(() -> new CustomException("INVALID INPUT", "Tenant not found."));

			log.info("Deleting tenant with UUID: {}", tenantId);
			tenantRepo.delete(existTenant);

			log.info("Tenant with UUID: {} deleted successfully", tenantId);
		} catch (Exception e) {
			log.error("An unexpected error occurred while deleting tenant: {}", e.getMessage(), e);
			throw e;
		}
	}

	public List<Tenant> searchTenants(RequestInfo requestInfo, String id, String name, List<String> roleIds, Integer count, Integer offset) {

		try {
			log.info(
					"Searching for tenants with parameters - ID: {}, Name: {}, Role IDs: {}, Count: {}, Offset: {}",
					id, name, roleIds, count, offset);
			List<Tenant> tenants = new ArrayList<>();
			if (id == null && name == null && roleIds == null && count == null && offset == null) {
			    return tenantRepo.findAll();  // Ensure findAll() fetches all fields correctly
			}
			if (roleIds == null) {
				tenants = tenantRepo.searchTenants(id, name, roleIds, count, offset);
			} else {
				for (String roleId : roleIds) {
					List<String> newRolePath = new ArrayList<>();
					newRolePath.add(roleId);
					log.info("Searching tenants with role ID: {}", roleId);
					List<Tenant> newTenant = tenantRepo.searchTenants(id, name, newRolePath, count, offset);
					tenants.addAll(newTenant);
				}
			}

			log.info("Search completed successfully. Found {} tenants.", tenants.size());
			return tenants;
		} catch (Exception e) {
			log.error("An unexpected error occurred while searching for tenants: {}", e.getMessage(), e);
			throw e;
		}
	}

//	public UUID getTenantUuid(String name) {
//		System.out.println(name);
//		Tenant tenant = tenantRepo.findByName(name);
//		return tenant.getUuid();
//	}

	public TenantsResponseDto createTenants(MultipartFile file, RequestInfo requestInfo, String actionType, String deleteTestInstances) throws InvalidDataException, IOException {
		// TODO Auto-generated method stub
		if ("DELETE_AND_UPDATE".equals(actionType)) {
			boolean shouldDeleteTestInstances = Boolean.parseBoolean(deleteTestInstances);
			commonUtils.clearRepositoryData(tenantRepo, "Tenant", shouldDeleteTestInstances);
			commonUtils.clearRepositoryData(userRepo, "User", shouldDeleteTestInstances);
		}

		List<TenantDto> tenants = parseExcelFile(file, ExcelDataType.TENANT_DATA);
		return processTenantsCreation(tenants, requestInfo);
	}

	@SuppressWarnings("unchecked")
	private <T> List<T> parseExcelFile(MultipartFile file, ExcelDataType excelDataType)
			throws IOException, InvalidDataException {
		List<T> resultList = new ArrayList<>();

		try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
//			Sheet sheet = workbook.getSheetAt(0);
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
				case TENANT_DATA -> (T) mapRowToTenantDto(row, headerMap);
				default -> throw new InvalidDataException("Unknown Excel type: " + excelDataType);
				};
				resultList.add(dto);
			}
		}
		return resultList;
	}

	private TenantsResponseDto processTenantsCreation(List<TenantDto> tenants, RequestInfo requestInfo) {
	    List<Tenant> tenantsCreated = new ArrayList<>();
	    List<String> errorDescList = new ArrayList<>();

	    int totalTenantsSentForCreation = tenants.size();
	    int totalTenantsCreated = 0;
	    int totalTenantsNotCreated = 0;
	    int rowNo = 2;

	    Map<String, Tenant> nameToTenantMap = new HashMap<>();
        Map<String, Tenant> codeToTenantMap = new HashMap<>();
	    Map<String, Role> pathToRoleMap = new HashMap<>();

	    for (TenantDto dto : tenants) {
	        try {
	            TenantRequestDto requestDto = new TenantRequestDto();

                // ===== Resolve Multiple Parent Tenant Codes =====
                List<String> parentTenantIds = new ArrayList<>();

                if (dto.getParentTenantCode() != null && !dto.getParentTenantCode().trim().isEmpty()) {
                    String[] names = dto.getParentTenantCode().split(",");
                    for (String rawName : names) {
                        String trimmed = rawName.trim();
                        if (trimmed.isEmpty()) continue;

                        Tenant parentTenant = codeToTenantMap.get(trimmed);
                        if (parentTenant == null) {
                            parentTenant = tenantRepo.findByCode(trimmed);
                            if (parentTenant != null) {
                                codeToTenantMap.put(trimmed, parentTenant);
                            }
                        }

                        if (parentTenant != null) {
                            parentTenantIds.add(parentTenant.getId());
                        }
                    }

                    if (parentTenantIds.isEmpty()) {
                        errorDescList.add("Row: " + rowNo + " parent tenant(s) '" + dto.getParentTenantCode() + "' not found.");
                        totalTenantsNotCreated++;
                        rowNo++;
                        continue;
                    }
                }

	            // ===== Resolve Multiple Parent Tenant IDs =====
	            String parentTenantNames = dto.getParentTenantName();

	            if (parentTenantNames != null && !parentTenantNames.trim().isEmpty()) {
	                String[] names = parentTenantNames.split(",");
	                for (String rawName : names) {
	                    String trimmed = rawName.trim();
	                    if (trimmed.isEmpty()) continue;

	                    Tenant parentTenant = nameToTenantMap.get(trimmed);
	                    if (parentTenant == null) {
	                        parentTenant = tenantRepo.findByName(trimmed);
	                        if (parentTenant != null) {
	                            nameToTenantMap.put(trimmed, parentTenant);
	                        }
	                    }

	                    if (parentTenant != null) {
	                    	parentTenantIds.add(parentTenant.getId());
	                    }
	                }

	                if (parentTenantIds.isEmpty()) {
	                    errorDescList.add("Row: " + rowNo + " parent tenant(s) '" + parentTenantNames + "' not found.");
	                    totalTenantsNotCreated++;
	                    rowNo++;
	                    continue;
	                }
	            }

	            // ===== Resolve Multiple Role UUIDs =====
	            String rolePath = dto.getTenantRolePath();
	            List<String> roleIds = new ArrayList<>();

	            if (rolePath != null && !rolePath.trim().isEmpty()) {
	                String[] rolePaths = rolePath.split(",");
	                for (String rawPath : rolePaths) {
	                    String trimmed = rawPath.trim();
	                    if (trimmed.isEmpty()) continue;

	                    Role role = pathToRoleMap.get(trimmed);
	                    if (role == null) {
	                        Optional<Role> roleSearch = roleRepo.findById(trimmed);
	                        if (roleSearch.isPresent()) {
	                            role = roleSearch.get();
	                            pathToRoleMap.put(trimmed, role);
	                        }
	                    }

	                    if (role != null) {
	                    	roleIds.add(role.getId());
	                    }
	                }

	                if (roleIds.isEmpty()) {
	                    errorDescList.add("Row: " + rowNo + " role path(s) '" + rolePath + "' not found.");
	                    totalTenantsNotCreated++;
	                    rowNo++;
	                    continue;
	                }
	            }

	            // ===== Call Creation Method =====
	            dto.setParentTenantName(null);
	            dto.setTenantRolePath(null);

	            requestDto.setTenantDto(dto);
	            requestDto.setRequestInfo(requestInfo);

	            // Assign all resolved IDs to the requestDto
	            requestDto.getTenantDto().setParentTenantIds(parentTenantIds);
	            requestDto.getTenantDto().setRoleIds(roleIds);

	            Tenant createdTenant = createTenantV1(requestDto); // Assumes it handles multiple IDs
	            if (createdTenant != null) {
	                tenantsCreated.add(createdTenant);
	                nameToTenantMap.put(createdTenant.getName(), createdTenant);
	                totalTenantsCreated++;
	            } else {
	                errorDescList.add("Row: " + rowNo + " could not create tenant.");
	                totalTenantsNotCreated++;
	            }
	        } catch (CustomException ex) {
	            totalTenantsNotCreated++;
	            errorDescList.add("Row: " + rowNo + " failed. Reason: " + ex.getMessage());
	        } catch (Exception ex) {
	            totalTenantsNotCreated++;
	            errorDescList.add("Row: " + rowNo + " failed due to unexpected error: " + ex.getMessage());
	        }
	        rowNo++;
	    }

	    return TenantsResponseDto.builder()
	            .totalTenantsSentForCreation(totalTenantsSentForCreation)
	            .totalTenantsCreated(totalTenantsCreated)
	            .totalTenantsNotCreated(totalTenantsNotCreated)
	            .tenantsCreated(tenantsCreated)
	            .errorDescList(errorDescList)
	            .build();
	}


	private TenantDto mapRowToTenantDto(Row row, Map<String, Integer> headerMap) {
		String name = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "name"));
	    String description = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "description"));
	    String parentTenantNames = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "parent_tenant_name"));
	    String tenantRolePaths = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "tenant_role_path"));
//	    String sbuCode = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "sbuCode"));
	    
	    return TenantDto.builder()
	            .name(name)
	            .description(description)
	            .tenantRolePath(tenantRolePaths)
	            .parentTenantName(parentTenantNames)
	            .build();
	}
	
	/*
	 * This method takes multiple tenant role paths and parent tenant names to create tenant instances.
	 */
	@Transactional(rollbackFor = Exception.class)
	public Tenant createTenantV1(TenantRequestDto tenantDto) {
	    try {
			String tenantId = tenantDto.getTenantDto().getId() != null ? tenantDto.getTenantDto().getId() : null;
            String tenantCode = tenantDto.getTenantDto().getCode() != null ? tenantDto.getTenantDto().getCode() : null;
            log.info("Checking if tenant already exists with the Code: {}", tenantCode);
            if (tenantCode != null) {
                Tenant existsTenant = tenantRepo.findByCode(tenantCode);
                if (existsTenant != null) {
                    log.warn("Tenant already exists: {}", existsTenant);
                    throw new CustomException("INVALID INPUT", "Tenant already exists.");
                }
            }

			User user = tenantDto.getRequestInfo().getUserInfo().getUserDetails();
			ModelMapper modelMapper = new ModelMapper();
			Tenant entity = modelMapper.map(tenantDto.getTenantDto(), Tenant.class);
			if (tenantId == null) {
				entity.setId(entity.getName());
				entity.setCode(entity.getCode() == null ? "TENANT-" + System.currentTimeMillis() : entity.getCode());
			}
			entity.setAuditDetails(PfUtil.generateAuditDetails(user, true, null));

	        List<String> roleIds = tenantDto.getTenantDto().getRoleIds();
	        List<String> parentTenantIds = tenantDto.getTenantDto().getParentTenantIds();

	        if (roleIds == null || roleIds.isEmpty()) {
	            throw new CustomException("INVALID INPUT", "Role IDs must not be empty.");
	        }
	        
	        if (roleIds.size() > 1 && (parentTenantIds == null || parentTenantIds.stream().allMatch(Objects::isNull))) {
	            log.warn("Skipping creation: '{}' has multi-level role path but missing parent tenant instance mapping.", tenantDto.getTenantDto().getName());
	            throw new CustomException("INVALID INPUT", "Missing parent tenant instance name(s) for multi-level role path.");
	        }

	        // Save the tenant first
	        log.info("Saving new tenant entity");
	        Tenant savedTenant = tenantRepo.save(entity);

	        List<Tenant2RoleMap> tenantRoleMaps = new ArrayList<>();
	        List<Tenant2TenantMap> tenantToTenantMaps = new ArrayList<>();

	        for (int i = 0; i < roleIds.size(); i++) {
	            String roleId = roleIds.get(i);
	            Optional<Role> optionalRole = roleRepo.findById(roleId);
	            if(optionalRole.isEmpty()) {
					throw new CustomException("INVALID_INPUT", "Role not found.");
				}
	            
	            Role role = optionalRole.get();

	            if ("USER".equalsIgnoreCase(role.getType())) {
	                throw new CustomException("INVALID INPUT", "Role '" + role.getName() + "' must be of type 'TENANT'.");
	            }

	            // Validate parent linkage if role has a parentRole
	            List<Tenant> matchedParentTenantList = new ArrayList<>();
	            boolean isValidParent = false;
	            
	            if (role.getParentRole() != null) {
	            	// Validate parent role linkage
	            	if (parentTenantIds == null || parentTenantIds.size() <= i || parentTenantIds.get(i) == null) {
	                    log.warn("Skipping creation: '{}' needs parent tenant mapping for role '{}'", tenantDto.getTenantDto().getName(), role.getName());
	                    throw new CustomException("INVALID INPUT", "Missing parent tenant instance for role: " + role.getName());
		            }
	            	
	                for (String parentId : parentTenantIds) {
	                    if (parentId == null) continue;

	                    Tenant potentialParent = tenantRepo.findById(parentId)
	                        .orElseThrow(() -> new CustomException("INVALID INPUT", "Parent Tenant not found: " + parentId));

	                    List<String> eligibleRoles = roleRepo.getRoleNamesByTenantId(parentId);
	                    if (eligibleRoles.contains(role.getName())) {
	                        isValidParent = true;
	                        matchedParentTenantList.add(potentialParent);
//	                        break;
	                    }
	                }

	                if (!isValidParent) {
                        log.error("Error from this Tenant code: " + entity.getCode());
	                    throw new CustomException("INVALID_TENANT_ROLE",
	                        "Tenant Role: '" + role.getName() + "' is not associated with any of the given Parent Tenants.");
	                }
	            }

	            // Check for duplicate Tenant2RoleMap before saving
	            boolean roleMapExists = tenant2RoleMapRepo.existsByTenantAndRole(savedTenant, role);
	            if (!roleMapExists) {
	                Tenant2RoleMap roleMap = tenant2RoleMapRepo.save(
	                    Tenant2RoleMap.builder().tenant(savedTenant).role(role).build());
	                tenantRoleMaps.add(roleMap);
	                log.info("Assigned Role '{}' to Tenant '{}'", role.getName(), savedTenant.getName());
	            } else {
	                log.info("Skipping duplicate Tenant2RoleMap for Role '{}' and Tenant '{}'", role.getName(), savedTenant.getName());
	            }
	            
	            // Save Tenant2TenantMap if parent matched
	            if (!matchedParentTenantList.isEmpty()) {
					for (Tenant matchedParentTenant : matchedParentTenantList) {
						boolean tenantMapExists = tenant2TenantMapRepo.existsByParentTenantAndChildTenant(matchedParentTenant, savedTenant);
						if (!tenantMapExists) {
							Tenant2TenantMap tenantMap = tenant2TenantMapRepo
									.save(Tenant2TenantMap.builder().childTenant(savedTenant).parentTenant(matchedParentTenant).build());
							tenantToTenantMaps.add(tenantMap);
							log.info("Assigned Tenant '{}' to Parent Tenant '{}'", savedTenant.getName(),
									matchedParentTenant.getName());
						} else {
							log.info("Skipping duplicate Tenant2TenantMap for Parent '{}' and Child '{}'",
									matchedParentTenant.getName(), savedTenant.getName());
						}
					}
	            }
	        }

	        savedTenant.setTenant2RoleMap(tenantRoleMaps);
	        savedTenant.setTenant2TenantMap(tenantToTenantMaps);

	        log.info("Tenant creation process completed successfully.");
	        return savedTenant;

	    } catch (Exception e) {
	        log.error("An unexpected error occurred: {}", e.getMessage(), e);
	        throw e;
	    }
	}
	
	public Map<String, List<String>> extractTenantModulesMap(MultipartFile file, ExcelDataType excelDataType) {
	    Map<String, List<String>> tenantModuleMap = new HashMap<>();
	    try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
	    	String defaultSheetName = commonUtils.getDefaultSheetName(excelDataType);
	        Sheet sheet = workbook.getSheet(defaultSheetName);
	        if (sheet == null) {
	            throw new CustomException("SHEET_NOT_FOUND", "Sheet 'tenant_instances' not found in the file.");
	        }

	        Row headerRow = sheet.getRow(0);
	        int nameColIndex = -1;
	        int modulesColIndex = -1;

	        for (Cell cell : headerRow) {
	            String value = cell.getStringCellValue().trim().toLowerCase();
	            if ("name".equals(value)) nameColIndex = cell.getColumnIndex();
	            if ("modules".equals(value)) modulesColIndex = cell.getColumnIndex();
	        }

	        if (nameColIndex == -1 || modulesColIndex == -1) {
	            throw new CustomException("COLUMN_NOT_FOUND", "'name' or 'modules' column not found.");
	        }

	        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
	            Row row = sheet.getRow(i);
	            if (row == null) continue;

	            Cell nameCell = row.getCell(nameColIndex);
	            Cell moduleCell = row.getCell(modulesColIndex);
	            if (nameCell == null || moduleCell == null) continue;

	            String tenantName = nameCell.getStringCellValue().trim();
	            String moduleCellValue = moduleCell.getStringCellValue().trim();

	            if (!tenantName.isEmpty() && !moduleCellValue.isEmpty()) {
	                List<String> moduleCodes = Arrays.stream(moduleCellValue.split(","))
	                        .map(String::trim)
	                        .filter(code -> !code.isEmpty())
	                        .collect(Collectors.toList());
	                tenantModuleMap.put(tenantName, moduleCodes);
	            }
	        }
	    } catch (IOException e) {
	        throw new CustomException("FILE_READ_ERROR", "Unable to read Excel file: " + e.getMessage());
	    }

	    return tenantModuleMap;
	}

	public TenantsResponseDto createTenantByList(TenantRequestDtoV1 tenantRequestDtoV1, String actionType, String deleteTestInstances) {
		if ("DELETE_AND_UPDATE".equals(actionType)) {
			boolean shouldDeleteTestInstances = Boolean.parseBoolean(deleteTestInstances);
			commonUtils.clearRepositoryData(tenantRepo, "Tenant", shouldDeleteTestInstances);
			commonUtils.clearRepositoryData(userRepo, "User", shouldDeleteTestInstances);
		}

		List<TenantDto> tenants = tenantRequestDtoV1.getTenantDto();

		for (TenantDto tenant : tenants) {
			if (tenant.getRoleId() != null) {
				tenant.setTenantRolePath(tenant.getRoleId());
			}
		}
		return processTenantsCreation(tenants, tenantRequestDtoV1.getRequestInfo());
	}

	public List<SimpleTenantInterface> getChildren(String tenantId){
        return tenantRepo.findChildrenTenantsByParentTenantId(tenantId);
	}

	public List<SimpleTenantInterface> getSuggestions(String searchQuery){
		return tenantRepo.findSuggestions(searchQuery);
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> getHierarchy(String tenantId, String rootTenantId) {
		Object result = tenantRepo.findAncestorsTillRoot(rootTenantId, tenantId);

		if (result == null) {
			return Collections.emptyList();
		}

		List<String> pathIds;

		try {
			pathIds = Arrays.asList((String[]) result);
		} catch (Exception e) {
			e.printStackTrace();
			return Collections.emptyList();
		}

		// Return early if no tenant path found
		if (pathIds.isEmpty()) {
			return Collections.emptyList();
		}

		// Fetch all tenant entities corresponding to IDs in the path
		List<Tenant> tenants = tenantRepo.findAllById(pathIds);

		Map<String, Tenant> tenantMap = tenants.stream()
				.collect(Collectors.toMap(Tenant::getId, t -> t));

		// Now strictly follow pathIds order
		List<Map<String, Object>> path = new ArrayList<>(pathIds.size());

		for (int i = 0; i < pathIds.size(); i++) {
			String currentId = pathIds.get(i);
			Tenant tenant = tenantMap.get(currentId);

			// If tenant not found (rare, but safe to skip)
			if (tenant == null) continue;

			// Derive parent from previous ID in pathIds
			String parentId = (i == 0) ? null : pathIds.get(i - 1);

			Map<String, Object> entry = new LinkedHashMap<>();
			entry.put("id", tenant.getId());
			entry.put("name", tenant.getName());
			entry.put("code", tenant.getCode());
			entry.put("description",tenant.getDescription());
			entry.put("children", tenantRepo.findChildrenTenantsByParentTenantId(tenant.getId()));
			entry.put("parentTenantId", parentId);

			path.add(entry);
		}

		return path;
	}

}
