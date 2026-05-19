package org.bel.mdms.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bel.mdms.dto.*;
import org.bel.mdms.service.RoleService;
import org.bel.mdms.util.InvalidDataException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/role")
public class RoleController {

	@Autowired
	private RoleService roleService;

	@PostMapping("/_create")
	public ResponseEntity<?> createRole(@RequestBody @Valid RoleRequestDto roleDto) {
		RoleResponseDto role = roleService.createRole(roleDto);
		return new ResponseEntity<>(role, HttpStatus.CREATED);
	}

	@PostMapping("/_update")
	public ResponseEntity<?> updateRole(@RequestBody @Valid RoleRequestDto updatedRoleDto) {
		RoleResponseDto	 updatedRole = roleService.updateRole(updatedRoleDto);
		return new ResponseEntity<>(updatedRole, HttpStatus.OK);
	}

	@PostMapping("/_delete")
	public ResponseEntity<?> deleteRole(@RequestBody @Valid RoleRequestDto roleDto) {
		roleService.deleteRole(roleDto);
		Map<String, Object> response = new HashMap<>();
		response.put("success", true);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	@PostMapping("/_search")
	public ResponseEntity<?> searchRoles(@RequestBody SearchRoleDto searchDto) {
		List<RoleResponseDto> roles = roleService.searchRoles(searchDto);
		return new ResponseEntity<>(roles, HttpStatus.OK);
	}

	@PostMapping("/_createDefaultUserRoles")
	public ResponseEntity<?> createDefaultUser(){
			roleService.createDefaultUserRoles();
			return new ResponseEntity<>(HttpStatus.CREATED);
	}
	
	/**
	 * Create bulk Roles from the EXCEL sheet(version 1).
	 * @author Jogeswar K.
	 * @RequestParam MultipartFile file: contain the Roles details 
	 * @RequestParam requestInfo: contain the user details 
	 * @RequestParam actionType: contain the action type
	 * @return the created Roles list with other info and HTTP status code 201 (Created)
	 */
	@PostMapping(value = "/_bulkCreateRoles", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> createBulkRoles(
	        @RequestPart("requestInfo") RequestInfo requestInfo,
	        @RequestPart("file") MultipartFile file,
	        @RequestParam("actionType") String actionType
	) throws InvalidDataException, IOException {

	    if (!"DELETE_AND_UPDATE".equals(actionType)) {
	        throw new InvalidDataException("Invalid actionType. Allowed value is: DELETE_AND_UPDATE.");
	    }

	    RoleBulkResponseDto response = roleService.createRoles(file, requestInfo, actionType);
	    return new ResponseEntity<>(response, HttpStatus.CREATED);
	}

	@PostMapping("/_getUnassignedRolesForResource")
	public ResponseEntity<?> getUnassignedRolesForResource(@RequestBody ResourceSearchDto resourceSearchDto) {
		List<String> roles = roleService.getUnassignedRolesForResource(resourceSearchDto);
		return new ResponseEntity<>(roles, HttpStatus.OK);
	}
}