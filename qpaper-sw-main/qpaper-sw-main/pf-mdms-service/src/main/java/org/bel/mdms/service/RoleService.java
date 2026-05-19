package org.bel.mdms.service;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import jakarta.annotation.PostConstruct;

import jakarta.validation.constraints.Null;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.bel.mdms.dto.*;
import org.bel.mdms.entity.*;
import org.bel.mdms.repository.*;
import org.bel.mdms.util.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class RoleService {

	@Autowired
	private RoleRepo roleRepo;
	
	@Autowired
	private TenantRepo tenantRepo;
	
	@Autowired
	private UserRepo userRepo;

	@Autowired
	private TenantService tenantService;

	@Autowired
	private RestTemplate restTemplate;

	@Value("${pf.user.host}")
	private String userHost;
	
	@Value("${pf.user.ctx}")
	private String userCtx;

	@Value("${pf.user.update}")
	private String user_update;

	@Value("${pf.user.create}")
	private String user_create;
	
	@Value("${page.limit}")
	private int pageLimit;
	
	@Value("${default.tenant}")
	private String def_tenant;
	
	@Value("${default.user}")
	private String def_user;
	
	@Value("${default.super.user}")
	private String def_super_user;
	
	@Value("${test.tenant.prefix}")
	private String test_tenant_prefix;
	
	@Value("${default.password}")
	private String def_password;
	
	@Autowired
    private CommonUtils commonUtils;

	@PostConstruct
	public void postCreateActivities(){
		//Don't Create Default Roles on Post Construct for now.
		//createDefaultTenantRole();
		//createDefaultUserRoles();
	}
	
	
	public void createDefaultTenantRole(){
		boolean pf_tenant = roleRepo.existsByName(def_tenant);
		if(!pf_tenant) {
			UUID uuid = UUID.randomUUID();
			createDefaultRoles(uuid,def_tenant,"This is of pf tenant instance","TENANT",null);
		}


	}

	public void createDefaultRoles(UUID useruid, String tenantName, String discription, String type, String parentRoleId){
		RoleRequestDto roleRequestDto = new RoleRequestDto();
		RequestInfo requestInfo = new RequestInfo();
		UserInfo userInfo = new UserInfo();
		User user = new User();


		user.setUuid(useruid);
		userInfo.setUserDetails(user);
		requestInfo.setUserInfo(userInfo);

		RoleDto roleDto = new RoleDto();
		roleDto.setName(tenantName);
		roleDto.setDescription(discription);
		roleDto.setType(type);
		if(parentRoleId != null){
			roleDto.setParentRoleId(parentRoleId);
		}

		roleRequestDto.setRequestInfo(requestInfo);
		roleRequestDto.setRoleDto(roleDto);
		createRole(roleRequestDto);

	}

	public void createDefaultUserRoles(){
		Optional<Role> role1 = roleRepo.findById(def_tenant);

		if(role1.isEmpty()) {
			log.error("PF_TENANT is not exist. First Create a Role with type 'TENANT'.");
		}
		boolean pf_user = roleRepo.existsById(def_user);
		User user = new User();
		UUID uuid = UUID.randomUUID();
		user.setUuid(uuid);

		if(!pf_user) {
			String path =
					(role1 != null) ? role1.get().getId() + "." + def_user.toLowerCase()
							: def_user.toLowerCase();

			Role role = Role.builder().parentRole(role1.get()).name(def_user).description("This is of type user role").type("USER").id(path).auditDetails(PfUtil.generateAuditDetails(user, true, null)) .build();
			roleRepo.save(role);
		}

		boolean super_user = roleRepo.existsByName(def_super_user);
		if(!super_user) {
			String path =
					(role1 != null) ? role1.get().getId() + "." + def_super_user.toLowerCase()
							: def_super_user.toLowerCase();

			Role role = Role.builder().parentRole(role1.get()).name(def_super_user).description("This is of type user role").type("USER").id(path).auditDetails(PfUtil.generateAuditDetails(user, true, null)) .build();
			roleRepo.save(role);

		}
	}

	public RoleResponseDto createRole(RoleRequestDto roleDto) {
		try {
			log.info("Starting role creation process for role: {}", roleDto.getRoleDto().getName());
			User user = roleDto.getRequestInfo().getUserInfo().getUserDetails();
			
			String parentRoleId = roleDto.getRoleDto().getParentRoleId();

			Role existRole = roleRepo.getByRoleNameAndParentRole(roleDto.getRoleDto().getName(),
					parentRoleId);

			if (existRole != null) {
				log.warn("Role already exists in the given Tenant: {}", existRole);
				throw new CustomException("INVALID_INPUT", "Role already exists in the given Tenant.");
			}

			// Find the parent role if it exists
			Role parentRole = null;

			if (parentRoleId != null) {
			    Optional<Role> optionalParent = roleRepo.findById(parentRoleId);
			    if (optionalParent.isPresent()) {
			        parentRole = optionalParent.get();
			    } else {
			        log.warn("Parent Role not found with path: {}", parentRoleId);
			        throw new CustomException("INVALID_PARENT_ROLE", "Parent role not found.");
			    }
			}

			ModelMapper modelMapper = new ModelMapper();
			Role entity = modelMapper.map(roleDto.getRoleDto(), Role.class);
			entity.setId(
					(parentRole != null) ? parentRole.getId() + "." + roleDto.getRoleDto().getName().toUpperCase()
							: roleDto.getRoleDto().getName().toUpperCase());
			entity.setParentRole(parentRole);
			entity.setAuditDetails(PfUtil.generateAuditDetails(user, true, null));

			Role savedRole = new Role();

			if (roleDto.getRoleDto().getType().equalsIgnoreCase("TENANT")) {
				List<Tenant> tenants = new ArrayList<>();
				if (parentRole != null) {
					if (parentRole.getType().equalsIgnoreCase("USER")) {
						log.warn("Type of Parent Role must be 'TENANT' type. Parent Role: {}", parentRole);
						throw new CustomException("INVALID_PARENT_ROLE", "Type of Parent Role must be 'TENANT' type.");
					}
					List<String> roleIds = new ArrayList<>();
					roleIds.add(parentRole.getId());

					tenants = tenantService.searchTenants(roleDto.getRequestInfo(), null, null, roleIds,
							null, null);
				}

				savedRole = roleRepo.save(entity);

				log.info("Creating Role: {}", test_tenant_prefix + savedRole);
				
				String id = test_tenant_prefix + savedRole.getName();
				String name = def_tenant.equals(savedRole.getName()) ? savedRole.getName() : id;
				
				TenantDto tenantDto = TenantDto.builder().Id(id).name(name)
						.description("test").code("TENANT-" + System.currentTimeMillis()).parentTenant(tenants.isEmpty() ? null : tenants.get(0).getId())
						.roleId(savedRole.getId()).build();

				TenantRequestDto tenantReq = TenantRequestDto.builder().requestInfo(roleDto.getRequestInfo()).tenantDto(tenantDto)
						.build();

				Tenant newTenant = tenantService.createTenant(tenantReq);

				log.info("Creating Tenant instance: {}", newTenant);
			} else if (parentRoleId != null
					&& roleDto.getRoleDto().getType().equalsIgnoreCase("USER")) {
				List<Tenant> tenants = null;
				if (parentRole != null) {
					List<String> roleIds = new ArrayList<>();
					roleIds.add(parentRole.getId());

					tenants = tenantService.searchTenants(roleDto.getRequestInfo(), null, null, roleIds,
							null, null);

					if (tenants.isEmpty()) {
						log.warn("Type of Parent Role must be 'TENANT' type. Parent Role: {}", parentRole);
						throw new CustomException("INVALID_PARENT_ROLE", "Type of Parent Role must be 'TENANT' type.");
					}
				}
				savedRole = roleRepo.save(entity);

				log.info("Creating Role: {}", savedRole);

				String newPath = savedRole.getId().replace('.', '_');

				UserDto userDto = UserDto.builder().firstName(savedRole.getName()).lastName("TEST")
						.phoneNo("" + ThreadLocalRandom.current().nextLong(1000000000L, 10000000000L))
						.username(test_tenant_prefix + newPath.toUpperCase()).emailId(test_tenant_prefix.toLowerCase() + newPath + "@example.com").password(def_password).usertype("")
						.pwdResetByAdmin(false)
						.build();

				String url = userHost + userCtx + user_create;

				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);

				HttpEntity<UserDto> requestEntity = new HttpEntity<>(userDto, headers);

				ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity,
						String.class);

				if (responseEntity.getStatusCode() != HttpStatus.CREATED) {
					log.warn("User creation failed.");
					throw new CustomException("INVALID_INPUT", "User creation failed.");
				}
				log.info("Creating User instance: {}", responseEntity.getBody());
				
				ObjectMapper objectMapper = new ObjectMapper();
				UserMessageDto userMessage = objectMapper.readValue(responseEntity.getBody(), UserMessageDto.class);
				
				User userInfo = userMessage.getUser();
				
				//updating the role of that test_user

				JsonNode userJsonDetails = objectMapper.valueToTree(userInfo);
				
				List<Role> newRoles = new ArrayList<>();
				newRoles.add(savedRole);
				
				Role existParentRole = savedRole.getParentRole();
				log.info("Parent Role : {}", existParentRole);
				
				List<Tenant> newTenant = tenantRepo.findByParentRole(existParentRole.getId());
				
//				List<Tenant> newTenants = new ArrayList<>();
				
				for(User2TenantMap y : userInfo.getUser2TenantMap()) {
					Tenant tenant1 = y.getTenant();
					newTenant.add(tenant1);
				}
				
//				newTenants.add(newTenant);  //user will associate with the new Tenant instance which has this role of type 'USER'
				
				UserResponseDto userDetails = UserResponseDto.builder().userDetails(userJsonDetails).selectedRoleDetails(newRoles).selectedTenantDetails(newTenant).build();
						
				String url1 = userHost + userCtx + user_update;

				HttpHeaders headers1 = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);

				HttpEntity<UserResponseDto> requestEntity1 = new HttpEntity<>(userDetails, headers1);

				ResponseEntity<String> responseEntity1 = restTemplate.exchange(url1, HttpMethod.POST, requestEntity1,
						String.class);

				if (responseEntity1.getStatusCode() != HttpStatus.OK) {
					log.warn("User updation failed.");
					throw new CustomException("INVALID_INPUT", "User updation failed.");
				}
				log.info("Updating User instance: {}", responseEntity1.getBody());
				
			} else {
				log.warn("Saving of user instance failed. User must be associated with at least 1 tenant.");
				throw new CustomException("INVALID_INPUT",
						"Saving of user instance failed. User must be associated with at least 1 tenant.");
			}

			RoleResponseDto roleResponseDto = modelMapper.map(savedRole, RoleResponseDto.class);

			// Map parentRole to RoleParentDto
			if (parentRole != null) {
				RoleParentDto parentDto = modelMapper.map(parentRole, RoleParentDto.class);
				roleResponseDto.setParentRole(parentDto);
			}

			log.info("Role '{}' created successfully", roleResponseDto);
			return roleResponseDto;
			
		}catch (CustomException e) {
			throw e;

		} catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw new CustomException("UNKNOWN_ERROR", "An unexpected error occurred while updating the role of User.");
		}
	}

	public RoleResponseDto updateRole(RoleRequestDto roleDto) {
		try {
			log.info("Starting role update process for role UUID: {}", roleDto.getRoleDto().getId());

			User user = roleDto.getRequestInfo().getUserInfo().getUserDetails();
			RoleDto roleDto2 = roleDto.getRoleDto();

			Role existRole = null;
			String roleId = roleDto2.getId();

			if (roleId != null) {
			    Optional<Role> optionalRole = roleRepo.findById(roleId);
			    if (optionalRole.isPresent()) {
			        existRole = optionalRole.get();
			    } else {
			        log.warn("Role not found with ID: {}", roleId);
				    throw new CustomException("INVALID_INPUT", "Role not found.");
			    }
			}
			
			Optional<Role> parentRole = null;
			if (roleDto2.getParentRoleId() != null) {
				parentRole = roleRepo.findById(roleDto2.getParentRoleId());
				if(parentRole == null) {
					throw new CustomException("INVALID_INPUT", "Parent Role not found.");
				}
			}

			ModelMapper modelMapper = new ModelMapper();
			modelMapper.map(roleDto2, existRole);

			existRole.setId((parentRole == null) ? roleDto2.getName().toLowerCase()
					: parentRole.get().getId() + "." + roleDto2.getName().toLowerCase());
			existRole.setParentRole(parentRole.get());
			existRole.setAuditDetails(PfUtil.generateAuditDetails(user, false, existRole.getAuditDetails()));

			log.info("Updating Role: {}", existRole.getName());

			Role newRole = roleRepo.save(existRole);

			log.info("Role '{}' updated successfully", newRole.getName());

			Role newParentRole = newRole.getParentRole();
			RoleResponseDto roleResponseDto = modelMapper.map(newRole, RoleResponseDto.class);

			if (newParentRole != null) {
				RoleParentDto parentDto = modelMapper.map(newParentRole, RoleParentDto.class);
				roleResponseDto.setParentRole(parentDto);
			}

			log.info("Returning updated role response for role: {}", roleResponseDto);
			return roleResponseDto;

		} catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw e;
		}
	}

	public void deleteRole(RoleRequestDto roleDto) {
		try {
			String roleId = roleDto.getRoleDto().getId();
			log.info("Starting role deletion process for role ID: {}", roleId);
			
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

			log.info("Deleting Role: {}", existRole.getName());

			roleRepo.delete(existRole);

			log.info("Role '{}' deleted successfully", existRole.getName());

		} catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw e;
		}
	}

	public List<RoleResponseDto> searchRoles(SearchRoleDto searchRoleDto) {
		try {
			log.info(
					"Fetching Roles with parameters: roleId={}, name={}, path={}, type={}, tenantId={}, emailId={} count={}, offset={}",
					searchRoleDto.getRoleId(), searchRoleDto.getName(), searchRoleDto.getPath(),
					searchRoleDto.getType(), searchRoleDto.getTenantId(), searchRoleDto.getEmailId(), searchRoleDto.getCount(),
					searchRoleDto.getOffset());

			List<Role> newRoles = roleRepo.getRolesByParam(searchRoleDto.getRoleId(), searchRoleDto.getName(),
					searchRoleDto.getPath(), searchRoleDto.getType(), searchRoleDto.getTenantId(), searchRoleDto.getEmailId(),
					searchRoleDto.getCount() != null ? searchRoleDto.getCount() : pageLimit, searchRoleDto.getOffset());
			List<RoleResponseDto> roles = new ArrayList<>();

			ModelMapper modelMapper = new ModelMapper();

			log.info("Found {} Roles", newRoles.size());

			for (Role newRole : newRoles) {
				Role newParentRole = newRole.getParentRole();
				RoleResponseDto roleResponseDto = modelMapper.map(newRole, RoleResponseDto.class);

				if (newParentRole != null) {
					RoleParentDto parentDto = modelMapper.map(newParentRole, RoleParentDto.class);
					roleResponseDto.setParentRole(parentDto);
				}

				roles.add(roleResponseDto);
			}

			log.info("Returning list of Roles: {}", roles);
			return roles;

		} catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw e;
		}
	}

	public RoleBulkResponseDto createRoles(MultipartFile file, RequestInfo requestInfo, String actionType)
			throws InvalidDataException, IOException {
		// TODO Auto-generated method stub
		if ("DELETE_AND_UPDATE".equals(actionType)) {
			commonUtils.clearRepositoryData(roleRepo, "Role", true);
			commonUtils.clearRepositoryData(userRepo, "User", true);
			commonUtils.clearRepositoryData(tenantRepo, "Tenant", true);
		}

		List<RoleDto> roles = parseExcelFile(file, ExcelDataType.ROLE_DATA);
		return processRoleCreation(requestInfo, roles);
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
				case ROLE_DATA -> (T) mapRowToRoleDto(row, headerMap);
				default -> throw new InvalidDataException("Unknown Excel type: " + excelDataType);
				};
				resultList.add(dto);
			}
		}
		return resultList;
	}

	private RoleDto mapRowToRoleDto(Row row, Map<String, Integer> headerMap) {
		// TODO Auto-generated method stub
		String name = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "name"));
		String description = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "description"));
		String type = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "type"));
		String parentRoleId = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "parentRole"));

		return RoleDto.builder().name(name).description(description).type(type).parentRoleId(parentRoleId).build();
	}
	
	private RoleBulkResponseDto processRoleCreation(RequestInfo requestInfo, List<RoleDto> roles) {
	    List<RoleResponseDto> createdRoles = new ArrayList<>();
	    List<String> errorDescList = new ArrayList<>();
	    int totalRolesSent = roles.size();
	    int totalRolesCreated = 0;
	    int totalRolesNotCreated = 0;
	    int rowNo = 2;

	    for (RoleDto r : roles) {
	        try {
	            String parentRole = null;
	            if (r.getParentRoleId() != null) {
	                Optional<Role> parentRoleOpt = roleRepo.findById(r.getParentRoleId());
	                if (parentRoleOpt.isPresent()) {
	                    parentRole = parentRoleOpt.get().getId();
	                }
	            }

	            r.setParentRoleId(parentRole);
	            RoleRequestDto requestDto = new RoleRequestDto();
	            requestDto.setRequestInfo(requestInfo);
	            requestDto.setRoleDto(r);

	            RoleResponseDto response = createRole(requestDto);
	            if (response != null) {
	                createdRoles.add(response);
	                totalRolesCreated++;
	            }

	        } catch (CustomException ce) {
	            totalRolesNotCreated++;
	            errorDescList.add("Row: " + rowNo + ", Role '" + r.getName() + "': " + ce.getMessage());
	            log.warn("CustomException during role creation: {}", ce.getMessage());
	            rowNo++;
	        } catch (Exception e) {
	            totalRolesNotCreated++;
	            errorDescList.add("Row: " + rowNo +", Role '" + r.getName() + "': Unexpected error - " + e.getMessage());
	            log.error("Unexpected error during role creation: {}", e.getMessage(), e);
	            rowNo++;
	        }
	        rowNo++;
	    }

	    return RoleBulkResponseDto.builder()
	            .totalRolesSentForCreation(totalRolesSent)
	            .totalRolesCreated(totalRolesCreated)
	            .totalRolesNotCreated(totalRolesNotCreated)
	            .rolesCreated(createdRoles)
	            .errorDescList(errorDescList)
	            .build();
	}

	public List<String> getUnassignedRolesForResource(ResourceSearchDto resourceSearchDto){

		UUID userUuid = resourceSearchDto.getRequestInfo().getUserInfo().getUserDetails().getUuid();
		String resourceId = resourceSearchDto.getResourceSearchDto().getId();

		if(userUuid == null){
			throw new CustomException("INVALID_REQUEST", "Requesting user is not authorized");
		}
		if(resourceId == null){
			throw new CustomException("INVALID_RESOURCE", "Requesting resource is invalid");
		}

		List<String> roleIds = roleRepo.getUnassignedRolesForResource(resourceId);

		return roleIds;
	}

}
