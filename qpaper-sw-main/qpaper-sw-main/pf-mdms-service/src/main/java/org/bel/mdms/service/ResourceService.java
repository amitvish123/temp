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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class ResourceService {

    @Value("${channel}")
    private String channel;
    
    @Value("${page.limit}")
	private int pageLimit;

	@Autowired
	private ResourceRepo resourceRepo;

	@Autowired
	private RoleRepo roleRepo;

	@Autowired
	private ResourceAccessRepo resourceAccessRepo;

    @Autowired
    private StringRedisTemplate redisTemplate;
    
    @Autowired
    private CommonUtils commonUtils;

	public Resource createResource(ResourceRequestDto resourceDto) {
        log.info("Starting resource creation process");
        User user = resourceDto.getRequestInfo().getUserInfo().getUserDetails();

        ResourceDto newResourceDto = resourceDto.getResourceDto();
        log.debug("Resource DTO: {}", newResourceDto);
        
        if(resourceDto.getResourceDto().getType() == "HMENU" || resourceDto.getResourceDto().getType() == "VMENU")
        {
        	if(resourceDto.getResourceDto().getAltName() == null)
        		throw new CustomException("INVALID INPUT", "altName field must not be empty.");
        	
        	if(resourceDto.getResourceDto().getPath() == null)
        		throw new CustomException("INVALID INPUT", "path field must not be empty.");
        	
        	if(resourceDto.getResourceDto().getOrderNo() == null)
        		throw new CustomException("INVALID INPUT", "orderNo field must not be empty.");
        	
        	if(resourceDto.getResourceDto().getIcon() == null)
        		throw new CustomException("INVALID INPUT", "icon field must not be empty.");
        	
        	if(resourceDto.getResourceDto().getLink() == null)
        		throw new CustomException("INVALID INPUT", "link field must not be empty.");
        }
        
        Optional<Resource> existResource = resourceRepo.findById(newResourceDto.getCode());
        
        if(existResource.isPresent()) {
        	log.warn("Resource already exist with code: {}", existResource.get().getId());
            throw new CustomException("INVALID INPUT", "Resource already exist.");
        }

        if (newResourceDto.getType().equalsIgnoreCase("API") && newResourceDto.getApiEndpoint() == null) {
            log.warn("If Resource Type is 'API' then apiEndpoint field must not be empty.");
            throw new CustomException("INVALID INPUT", "If Resource Type is 'API' then apiEndpoint field must not be empty.");
        }

        ModelMapper modelMapper = new ModelMapper();
        Resource resource = modelMapper.map(newResourceDto, Resource.class);
        resource.setId(newResourceDto.getCode());
        log.debug("Mapped Resource entity: {}", resource);

        resource.setAuditDetails(PfUtil.generateAuditDetails(user, true, null));
        log.info("Audit details set for the new resource");

        Resource savedResource = resourceRepo.save(resource);
        log.info("Resource created successfully with ID: {}", savedResource.getId());

        return savedResource;
    }

	public Resource updateResource(ResourceRequestDto updatedResourceDto) {
        log.info("Starting resource update process");
        User user = updatedResourceDto.getRequestInfo().getUserInfo().getUserDetails();

        ResourceDto resourceDto = updatedResourceDto.getResourceDto();
        String resourceId = resourceDto.getId();
        
        log.debug("Resource ID: {}", resourceId);

        Resource existResource = null;

        if (resourceId != null) {
            existResource = resourceRepo.findById(resourceId)
                    .orElseThrow(() -> new CustomException("INVALID INPUT", "Resource not found."));
        }

        if (existResource == null) {
            log.warn("Resource not found by code or ID.");
            throw new CustomException("INVALID INPUT", "Resource not found.");
        }

        if (resourceDto.getType().equalsIgnoreCase("API") && resourceDto.getApiEndpoint().isEmpty()) {
            log.warn("If Resource Type is 'API' then apiEndpoint field must not be empty.");
            throw new CustomException("INVALID INPUT", "If Resource Type is 'API' then apiEndpoint field must not be empty.");
        }

        ModelMapper modelMapper = new ModelMapper();
        Resource updatedResource = modelMapper.map(resourceDto, Resource.class);
        log.debug("Mapped updated Resource entity: {}", updatedResource);

        updatedResource.setAuditDetails(PfUtil.generateAuditDetails(user, false, existResource.getAuditDetails()));
        log.info("Audit details updated for the resource");

        Resource savedResource = resourceRepo.save(updatedResource);
        log.info("Resource updated successfully with ID: {}", savedResource.getId());

        return savedResource;
    }

	public void deleteResource(ResourceRequestDto resourceDto) {
        try {
            log.info("Starting resource deletion process");

            ResourceDto resourceDto1 = resourceDto.getResourceDto();
            String resourceId = resourceDto1.getId();
//            String resourceCode = resourceDto1.getCode();

            log.debug("Resource UUID: {}", resourceId);
//            log.debug("Resource Code: {}", resourceCode);

            Resource existResource = null;

            // Fallback to UUID if code lookup fails
            if (resourceId != null) {
                existResource = resourceRepo.findById(resourceId)
                        .orElseThrow(() -> new CustomException("INVALID INPUT", "Resource not found."));
            }

            // If both lookups fail or UUID was null
            if (existResource == null) {
                log.warn("Resource not found by code or UUID.");
                throw new CustomException("INVALID INPUT", "Resource not found.");
            }

            log.info("Deleting Resource: {}", existResource.getId());

            resourceRepo.delete(existResource);
            log.info("Resource '{}' deleted successfully", existResource.getId());

        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage(), e);
            throw e;
        }
    }

	public List<Resource> searchResources(RequestInfo requestInfo, String roleId, String roleName, UUID userUuid,
            Integer count, Integer offset) {
        log.info("Starting resource search process");
        log.debug("Search parameters - Role ID: {}, Role Name: {}, User UUID: {}, Count: {}, Offset: {}",
        		roleId, roleName, userUuid, count, offset);

        List<Resource> resources = resourceRepo.getResourcesByUuids(roleId, roleName, userUuid, count != null ? count : pageLimit, offset);
        log.info("Resources search completed with {} results", resources.size());

        return resources;
    }

	// Resource Access

	public ResourceAccess createResourceAccess(ResourceAccessRequestDto resourceAccesDto) {
        log.info("Starting resource access creation process");
        User user = resourceAccesDto.getRequestInfo().getUserInfo().getUserDetails();

        String resourceId = resourceAccesDto.getResourceAccessDto().getResourceId();
        log.debug("Resource ID: {}", resourceId);

        Resource existResource = null;

        if (resourceId != null) {
            existResource = resourceRepo.findById(resourceId)
                    .orElseThrow(() -> new CustomException("INVALID INPUT", "Resource not found."));
        }

        if (existResource == null) {
            log.warn("Resource not found by ID.");
            throw new CustomException("INVALID INPUT", "Resource not found.");
        }

        Role existRole = null;
        String roleId = resourceAccesDto.getResourceAccessDto().getRoleId();
        
        if (roleId != null) {
            Optional<Role> optionalRole = roleRepo.findById(roleId);
            if (optionalRole.isPresent()) {
                existRole = optionalRole.get();
            } else {
                log.warn("Role not found with ID: {}", roleId);
    			throw new CustomException("INVALID_INPUT", "Role not found.");
            }
        }

        if(resourceAccessRepo.existsByResourceIdAndRoleId(resourceId, roleId)) {
        	throw new CustomException("RESOURCE_ALREADY_ASSIGNED", "Resource access already exists for this role.");
        }

        ResourceAccess resourceAccess = ResourceAccess.builder()
                .role(existRole)
                .resource(existResource)
                .auditDetails(PfUtil.generateAuditDetails(user, true, null))
                .build();
        ResourceAccess savedResourceAccess = resourceAccessRepo.save(resourceAccess);
        log.info("Resource access created successfully with ID: {}", savedResourceAccess.getUuid());
        redisTemplate.convertAndSend(channel,"RESOURCE_UPDATED");
        return savedResourceAccess;
    }

	public ResourceAccess updateResourceAccess(ResourceAccessRequestDto resourceAccesDto) {
		log.info("Starting resource access update process");
		User user = resourceAccesDto.getRequestInfo().getUserInfo().getUserDetails();

		ResourceAccessDto raDto = resourceAccesDto.getResourceAccessDto();
		UUID accessId = raDto.getUuid();
		log.debug("Resource Access UUID: {}", accessId);

		String resourceId = raDto.getResourceId();
		log.debug("Resource ID: {}", resourceId);

		String roleId = raDto.getRoleId();
		log.debug("Role Id: {}", roleId);

		if (accessId == null) {
			log.warn("Resource Access UUID must not be null");
			throw new CustomException("INVALID INPUT", "Resource Access UUID must not be null.");
		}

		ResourceAccess existResourceAccess = resourceAccessRepo.findById(accessId).orElseThrow(() -> {
			log.warn("Resource Access not found with UUID: {}", accessId);
			return new CustomException("INVALID INPUT", "Resource Access not found.");
		});

		if (existResourceAccess.getRole().getId().equals(roleId)
				&& existResourceAccess.getResource().getId().equals(resourceId)) {
			log.info("No changes detected in Resource Access");
			return existResourceAccess;
		}

		Role existRole = null;

		if (roleId != null) {
			Optional<Role> optionalRole = roleRepo.findById(roleId);
			if (optionalRole.isPresent()) {
				existRole = optionalRole.get();
			} else {
				log.warn("Role not found with ID: {}", roleId);
				throw new CustomException("INVALID_INPUT", "Role not found.");
			}
		}

		Resource existResource = null;

		if (resourceId != null) {
			existResource = resourceRepo.findById(resourceId)
					.orElseThrow(() -> new CustomException("INVALID INPUT", "Resource not found."));
		}

		ResourceAccess updatedResourceAccess = ResourceAccess.builder().role(existRole).resource(existResource)
				.auditDetails(PfUtil.generateAuditDetails(user, false, existResourceAccess.getAuditDetails())).build();
		ResourceAccess savedResourceAccess = resourceAccessRepo.save(updatedResourceAccess);
		log.info("Resource access updated successfully with ID: {}", savedResourceAccess.getUuid());
		redisTemplate.convertAndSend(channel, "RESOURCE_UPDATED");
		return savedResourceAccess;

	}

	public void deleteResourceAccess(ResourceAccessRequestDto resourceAccesDto) {
        try {
            log.info("Starting resource access deletion process");

            UUID accessId = resourceAccesDto.getResourceAccessDto().getUuid();
            log.debug("Resource Access UUID: {}", accessId);

            if (accessId == null) {
                log.warn("Resource Access UUID must not be null");
                throw new CustomException("INVALID INPUT", "Resource Access UUID must not be null.");
            }

            ResourceAccess existResourceAccess = resourceAccessRepo.findById(accessId)
                    .orElseThrow(() -> {
                        log.warn("Resource Access not found with UUID: {}", accessId);
                        return new CustomException("INVALID INPUT", "Resource Access not found.");
                    });

            resourceAccessRepo.delete(existResourceAccess);
            log.info("Resource Access '{}' deleted successfully", accessId);
            redisTemplate.convertAndSend(channel,"RESOURCE_UPDATED");
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage(), e);
            throw e;
        }
    }

	public List<ResourceAccess> searchResourceAccessByParam(RequestInfo requestInfo, String roleId,
            UUID userUuid, Integer count, Integer offset) {
        log.info("Starting resource access search process");
        log.debug("Search parameters - Role UUID: {}, User UUID: {}, Count: {}, Offset: {}",
                roleId, userUuid, count, offset);

        List<ResourceAccess> resourceAccesses = resourceAccessRepo.getResourcesAccessByParams(roleId, userUuid, count != null ? count : pageLimit, offset);
        log.info("Resource access search completed with {} results", resourceAccesses.size());

        return resourceAccesses;
    }

//	public UUID getResourceUuid(String code) {
//		Resource resource = resourceRepo.findByCode(code);
//		return resource.getUuid();
//	}

	public ResourceSearchResponseDto searchResourcesList(ResourceSearchDto searchDto) {
		ResourceSearchV1Dto resourceDto = searchDto.getResourceSearchDto();
		Specification<Resource> specification = Specification.where(null);

		// Adding specifications based on searchDto
		if (resourceDto.getId() != null) {
			specification = specification.and((root, query, criteriaBuilder) ->
					criteriaBuilder.equal(root.get("id"), resourceDto.getId()));
		}

		if (resourceDto.getCode() != null) {
			specification = specification.and((root, query, criteriaBuilder) ->
					criteriaBuilder.equal(root.get("code"), resourceDto.getCode()));
		}

		if (resourceDto.getDisplayName() != null) {
			specification = specification.and((root, query, criteriaBuilder) ->
					criteriaBuilder.like(root.get("displayName"), "%" + resourceDto.getDisplayName() + "%"));
		}

		if (resourceDto.getType() != null) {
			specification = specification.and((root, query, criteriaBuilder) ->
					criteriaBuilder.equal(root.get("type"), resourceDto.getType()));
		}

		if (resourceDto.getPath() != null) {
			specification = specification.and((root, query, criteriaBuilder) ->
					criteriaBuilder.like(root.get("path"), "%" + resourceDto.getPath() + "%"));
		}

		if (resourceDto.getEnabled() != null) {
			if(resourceDto.getEnabled()) {
				specification = specification.and((root, query, criteriaBuilder) ->
						criteriaBuilder.isTrue(root.get("enabled")));
			}
			else {
				specification = specification.and((root, query, criteriaBuilder) ->
						criteriaBuilder.isFalse(root.get("enabled")));
			}
		}

		if (resourceDto.getLink() != null) {
			specification = specification.and((root, query, criteriaBuilder) ->
					criteriaBuilder.like(root.get("link"), "%" + resourceDto.getLink() + "%"));
		}

		if (resourceDto.getApiEndpoint() != null) {
			specification = specification.and((root, query, criteriaBuilder) ->
					criteriaBuilder.like(root.get("apiEndpoint"), "%" + resourceDto.getApiEndpoint() + "%"));
		}

		// Get total count BEFORE pagination
		long totalCount = resourceRepo.count(specification);

		int limit = (resourceDto.getLimit() != null) ? resourceDto.getLimit() : pageLimit;
		int offset = (resourceDto.getOffset() != null) ? resourceDto.getOffset() : 0;

		// Calculate page number from offset
		int pageNumber = offset / limit;
		PageRequest pageRequest = PageRequest.of(pageNumber, limit);

		List<Resource> resources = resourceRepo.findAll(specification, pageRequest).getContent();

		// Return ResourceResponseDto
		return ResourceSearchResponseDto.builder()
				.Resource(resources)
				.totalCount(totalCount)
				.build();
	}

	public List<ResourceAccess> searchResourcesAccessList(AccessSearchDto resourceAccessDto) {
		// TODO Auto-generated method stub
		AccessParamDto resourceDto = resourceAccessDto.getAccessSearchDto();
        Specification<ResourceAccess> specification = Specification.where(null);

        // Adding specifications based on searchDto
        if (resourceDto.getUuid() != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("uuid"), resourceDto.getUuid()));
        }

        if (resourceDto.getResourceId() != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("resource").get("id"), resourceDto.getResourceId()));
        }
        
        if (resourceDto.getRoleId() != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("role").get("id"), resourceDto.getRoleId()));
        }
        
        int limit = (resourceDto.getLimit() != null) ? resourceDto.getLimit() : pageLimit;
        int offset = (resourceDto.getOffset() != null) ? resourceDto.getOffset() : 0;

        PageRequest pageRequest = PageRequest.of(offset, limit);

        return resourceAccessRepo.findAll(specification, pageRequest).getContent();
	}

	public List<ResourceAccess> searchResourceAccessForGateway() {
		// TODO Auto-generated method stub
		List<ResourceAccess> resourceAccesses = resourceAccessRepo.getResourcesAccessByParams(null, null, Integer.MAX_VALUE, null);
        log.info("Resource access search completed with {} results", resourceAccesses.size());

        return resourceAccesses;
	}

	public ResourceResponseDto createResources(MultipartFile file, RequestInfo requestInfo, String actionType) throws InvalidDataException, IOException {
		// TODO Auto-generated method stub
		if ("DELETE_AND_UPDATE".equals(actionType)) {
			commonUtils.clearRepositoryData(resourceRepo, "Resource", true);
		}

		List<ResourceDto> resources = parseExcelFile(file, ExcelDataType.RESOURCE_DATA);
		return processResourceCreation(requestInfo, resources);
	}

	@SuppressWarnings("unchecked")
	private <T> List<T> parseExcelFile(MultipartFile file, ExcelDataType excelDataType)
	        throws IOException, InvalidDataException {

	    List<T> resultList = new ArrayList<>();

	    try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
//	        Sheet sheet = workbook.getSheetAt(0);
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
	            if (row.getRowNum() == 0 || commonUtils.isRowEmpty(row)) continue;

	            List<T> dtos = switch (excelDataType) {
	                case RESOURCE_DATA ->
	                    // single DTO per row
	                    List.of((T) mapRowToResourceDto(row, headerMap));
	                case RESOURCE_ACCESS_DATA ->
	                    // multiple DTOs per row
	                    (List<T>) mapRowToResourceAccessDto(row, headerMap);
	                default ->
	                    throw new InvalidDataException("Unknown Excel type: " + excelDataType);
	            };

	            if (dtos != null) {
	                resultList.addAll(dtos);
	            }
	        }
	    }

	    return resultList;
	}
	
	private ResourceDto mapRowToResourceDto(Row row, Map<String, Integer> headerMap) {
	    String code = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "code"));
	    String displayName = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "displayName"));
	    String type = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "type"));
	    String enabledStr = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "enabled"));
	    String apiEndpoint = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "apiEndpoint"));
	    String link = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "link"));
	    String orderno = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "orderno"));
		String path = commonUtils.getCellValueAsString(commonUtils.getCell(row,headerMap, "path"));
		String icon = commonUtils.getCellValueAsString(commonUtils.getCell(row,headerMap, "icon"));

		boolean enabled = "true".equalsIgnoreCase(
				enabledStr != null ? enabledStr.trim() : ""
		);

	    return ResourceDto.builder()
	            .code(code)
	            .displayName(displayName)
	            .type(type)
	            .enabled(enabled)
	            .apiEndpoint(apiEndpoint)
	            .link(link)
	            .orderNo(orderno)
				.path(path)
				.icon(icon)
	            .build();
	}
	
	private ResourceResponseDto processResourceCreation(RequestInfo requestInfo, List<ResourceDto> resources) {
	    List<ResourceDto> validResources = new ArrayList<>();
	    List<ResourceDto> invalidResources = new ArrayList<>();
	    List<String> errorDescriptions = new ArrayList<>();
	    
	    User user = requestInfo.getUserInfo().getUserDetails();

	    int rowNumber = 2; // assuming 1-based Excel row index, starting after header

	    for (ResourceDto resource : resources) {
	        boolean isValid = true;

	        String code = safeTrim(resource.getCode());
	        String type = safeTrim(resource.getType());
	        String apiEndpoint = safeTrim(resource.getApiEndpoint());

	        if (isBlank(code)) {
	            errorDescriptions.add("Row " + rowNumber + ": Code must not be blank or empty.");
	            isValid = false;
	        }

	        if ("API".equalsIgnoreCase(type) && isBlank(apiEndpoint)) {
	            errorDescriptions.add("Row " + rowNumber + ": API Endpoint must not be blank or empty for type API.");
	            isValid = false;
	        }

	        if (isValid) {
	            validResources.add(resource);
	        } else {
	            invalidResources.add(resource);
	        }

	        rowNumber++;
	    }

	    // Save valid resources if needed
	    List<Resource> savedResources = Collections.emptyList();
	    if (!validResources.isEmpty()) {
	    	
	    	validResources.forEach(dto -> dto.setId(dto.getCode()));
	    	
	        ModelMapper mapper = new ModelMapper();
	        List<Resource> resourceEntities = validResources.stream()
	                .map(dto -> {
	                	Resource resource = mapper.map(dto, Resource.class);
	                	resource.setAuditDetails(PfUtil.generateAuditDetails(user, true, null));
	                	return resource;
	                })
	                .collect(Collectors.toList());
	        savedResources = resourceRepo.saveAll(resourceEntities);
	    }

	    return ResourceResponseDto.builder()
	            .totalResourcesSentForCreation(resources.size())
	            .totalResourcesCreated(validResources.size())
	            .totalResourcesNotCreated(invalidResources.size())
	            .resourcesCreated(savedResources)
	            .errorDescList(errorDescriptions)
	            .build();
	}

	// Utility helpers
	private boolean isBlank(String str) {
	    return str == null || str.trim().isEmpty();
	}

	private String safeTrim(String str) {
	    return str == null ? null : str.trim();
	}

	public ResourceAccessResponseDto createResourceAcess(MultipartFile file, RequestInfo requestInfo,
			String actionType) throws InvalidDataException, IOException {
		// TODO Auto-generated method stub
		if ("DELETE_AND_UPDATE".equals(actionType)) {
			commonUtils.clearRepositoryData(resourceAccessRepo, "Resource Access", true);
		}

		List<ResourceAccessDto> resources = parseExcelFile(file, ExcelDataType.RESOURCE_ACCESS_DATA);
		return processResourceAccessCreation(requestInfo, resources);
	}
	
	private List<ResourceAccessDto> mapRowToResourceAccessDto(Row row, Map<String, Integer> headerMap) {
	    List<ResourceAccessDto> accessDtos = new ArrayList<>();

	    String resourceCode = safeTrim(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "code")));
	    String rolePathsStr = safeTrim(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "resourceAccessList")));

	    if (resourceCode.isEmpty() || rolePathsStr.isEmpty()) return accessDtos;

	    Optional<Resource> resource = resourceRepo.findById(resourceCode);
	    if (!resource.isPresent()) return accessDtos;

	    Arrays.stream(rolePathsStr.split(","))
	        .map(String::trim)
	        .filter(path -> !path.isEmpty())
	        .map(roleRepo::findById)
	        .filter(Optional::isPresent)
	        .map(Optional::get)
	        .forEach(role ->
	            accessDtos.add(ResourceAccessDto.builder()
	                .resourceId(resource.get().getId())
	                .roleId(role.getId())
	                .build())
	        );

	    return accessDtos;
	}

	@Transactional
	private ResourceAccessResponseDto processResourceAccessCreation(RequestInfo requestInfo, List<ResourceAccessDto> resourceAccessList) {
	    List<ResourceAccess> validMappings = new ArrayList<>();
	    List<String> errorDescriptions = new ArrayList<>();
	    int rowNumber = 2;
	    
	    User user = requestInfo.getUserInfo().getUserDetails();

	    Map<String, Resource> resourceCache = new HashMap<>();
	    Map<String, Role> roleCache = new HashMap<>();
	    Set<String> resourceAccessToClear = new HashSet<>();

	    for (ResourceAccessDto dto : resourceAccessList) {
	        String resourceId = dto.getResourceId();
	        String roleId = dto.getRoleId();
	        boolean isValid = true;

	        if (resourceId == null) {
	            errorDescriptions.add("Row " + rowNumber + ": Resource code is missing.");
	            isValid = false;
	        }

	        if (roleId == null) {
	            errorDescriptions.add("Row " + rowNumber + ": Role paths are missing.");	
	            isValid = false;
	        }

	        Resource resource = resourceCache.computeIfAbsent(resourceId, id -> resourceRepo.findById(id).orElse(null));
	        Role role = roleCache.computeIfAbsent(roleId, uuid -> roleRepo.findById(uuid).orElse(null));

	        if (resource == null) {
	            errorDescriptions.add("Row " + rowNumber + ": Resource not found for ID " + resourceId);
	            isValid = false;
	        }

	        if (role == null) {
	            errorDescriptions.add("Row " + rowNumber + ": Role not found for ID " + roleId);
	            isValid = false;
	        }

	        if (isValid) {
	            validMappings.add(ResourceAccess.builder().resource(resource).role(role).auditDetails(PfUtil.generateAuditDetails(user, true, null)).build());
	            resourceAccessToClear.add(resourceId);
	        }

	        rowNumber++;
	    }
	    
	    // Delete all existing resource access for the resources that will have new mappings
	    if (!resourceAccessToClear.isEmpty()) {
	        resourceAccessRepo.deleteByResourceIds(resourceAccessToClear);
	    }

	    List<ResourceAccess> createdMappings = validMappings.isEmpty() ? Collections.emptyList() : resourceAccessRepo.saveAll(validMappings);

	    return ResourceAccessResponseDto.builder()
	            .totalResourceAccessSentForCreation(resourceAccessList.size())
	            .totalResourceAccessCreated(createdMappings.size())
	            .totalResourceAccessNotCreated(resourceAccessList.size() - createdMappings.size())
	            .resourceAccessCreated(createdMappings)
	            .errorDescList(errorDescriptions)
	            .build();
	}

}