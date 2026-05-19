package org.bel.mdms;

import org.bel.mdms.dto.*;
import org.bel.mdms.entity.Role;
import org.bel.mdms.repository.RoleRepo;
import org.bel.mdms.service.TenantService;
import org.bel.mdms.service.RoleService;
import org.bel.mdms.util.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class MdmsServiceApplicationTests {


	@Mock
	private RoleRepo roleRepo;

	@Mock
	private TenantService orgService;

	@Mock
	private RestTemplate restTemplate;

	@InjectMocks
	private RoleService roleService;

	@BeforeEach
	public void setup() {
		// Any setup code if needed
	}

	@Test
	void testCreateRole_RoleAlreadyExists() {
		RoleRequestDto roleRequestDto = getRoleRequestDto("USER", null);
		Role role = getRole("USER", null);

		when(roleRepo.getByRoleNameAndParentRole(anyString(), any())).thenReturn(role);

		CustomException exception = assertThrows(CustomException.class, () -> {
			roleService.createRole(roleRequestDto);
		});

		assertEquals("An unexpected error occurred while updating the role of User.", exception.getMessage());
	}

	@Test
	void testCreateRole_ParentRoleNotFound() {
		RoleRequestDto roleRequestDto = getRoleRequestDto("USER", UUID.randomUUID().toString());

		when(roleRepo.findById(any(String.class))).thenReturn(Optional.empty());

		CustomException exception = assertThrows(CustomException.class, () -> {
			roleService.createRole(roleRequestDto);
		});

		assertEquals("An unexpected error occurred while updating the role of User.", exception.getMessage());
	}

	@Test
	void testCreateRole_InvalidParentRoleType() {
		RoleRequestDto roleRequestDto = getRoleRequestDto("USER", UUID.randomUUID().toString());
		Role parentRole = getRole("USER", new Role());

		when(roleRepo.findById(any(String.class))).thenReturn(Optional.of(parentRole));

		CustomException exception = assertThrows(CustomException.class, () -> {
			roleService.createRole(roleRequestDto);
		});

		assertEquals("UNKNOWN_ERROR", exception.getCode());
	}

//	@Test
//	void testCreateRole_UserCreationFailed() {
//		RoleRequestDto roleRequestDto = getRoleRequestDto("USER", UUID.randomUUID());
//		Role parentRole = getRole("ORG", getRole("ORG",new Role()));
//		Role role = getRole("USER", parentRole.getParentRole());
//
//		when(roleRepo.getByRoleNameAndParentRole(anyString(), any())).thenReturn(null);
//		when(roleRepo.findById(any(UUID.class))).thenReturn(Optional.of(parentRole));
//		when(roleRepo.save(any(Role.class))).thenReturn(role);
//
//		ResponseEntity<String> responseEntity = new ResponseEntity<>(HttpStatus.BAD_REQUEST);
//		when(restTemplate.exchange(anyString(), any(HttpMethod.class), any(HttpEntity.class), eq(String.class))).thenReturn(responseEntity);
//
//		CustomException exception = assertThrows(CustomException.class, () -> {
//			roleService.createRole(roleRequestDto);
//		});
//
//		assertEquals("User creation failed.", exception.getMessage());
//	}
	private RoleRequestDto getRoleRequestDto(String type, String parentRoleId) {
		RoleDto roleDto = new RoleDto();
		roleDto.setName("TestRole");
		roleDto.setType(type);
		roleDto.setParentRoleId(parentRoleId);

		RequestInfo requestInfo = new RequestInfo();

		RoleRequestDto roleRequestDto = new RoleRequestDto();
		roleRequestDto.setRoleDto(roleDto);
		roleRequestDto.setRequestInfo(requestInfo);
		return roleRequestDto;
	}

	private Role getRole(String type, Role parentRoleId) {
		Role role = new Role();
		role.setName("TestRole");
		role.setType(type);
		role.setParentRole(new Role());
		role.setId("test_path");
		return role;
	}
}
