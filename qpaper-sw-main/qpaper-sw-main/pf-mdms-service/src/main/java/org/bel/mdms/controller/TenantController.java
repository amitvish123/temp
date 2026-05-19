package org.bel.mdms.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bel.mdms.dto.*;
import org.bel.mdms.entity.Tenant;
import org.bel.mdms.service.TenantService;
import org.bel.mdms.util.InvalidDataException;
// Import statements
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/tenant")
public class TenantController {

	@Autowired
	private TenantService tenantService;

	@PostMapping("/_create")
	public ResponseEntity<?> createTenant(@RequestBody @Valid TenantRequestDto tenantDto) {
		Tenant tenant = tenantService.createTenant(tenantDto);
		return new ResponseEntity<>(tenant, HttpStatus.CREATED);
	}

	@PostMapping("/_update")
	public ResponseEntity<?> updateTenant(@RequestBody @Valid TenantRequestDto updatedTenant) {
		TenantResponseDto updatedOrg = tenantService.updateTenant(updatedTenant);
		return new ResponseEntity<>(updatedOrg, HttpStatus.OK);
	}

	@PostMapping("/_delete")
	public ResponseEntity<?> deleteTenant(@RequestBody @Valid TenantRequestDto organisation) {
		tenantService.deleteTenant(organisation);
		Map<String, Object> response = new HashMap<>();
		response.put("success", true);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	@PostMapping("/_search")
	public ResponseEntity<?> searchTenants(@RequestBody @Valid RequestInfo requestInfo,
			@RequestParam(required = false) String id, @RequestParam(required = false) String name,
			@RequestParam(required = false) List<String> roleIds, @RequestParam(required = false) Integer count,
			@RequestParam(defaultValue = "0") Integer offset) {

		List<Tenant> tenants = tenantService.searchTenants(requestInfo, id, name, roleIds,
				count, offset);
		return new ResponseEntity<>(tenants, HttpStatus.OK);
	}

//	@PostMapping("/_getUuid")
//	public UUID getOrgUuid(@RequestBody @Valid RequestWrapper request) {
//		UUID orgUuid = tenantService.getOrgUuid(request.getName());
//		return orgUuid;
//	}
	
	/**
	 * Create bulk Tenants from the EXCEL sheet(version 1).
	 * @author Jogeswar K.
	 * @RequestPart MultipartFile file: contain the Tenant details
	 * @RequestPart requestInfo: contain the user details
	 * @RequestParam requestInfo: contain the action type 
	 * @return the created Tenants list with other info and HTTP status code 201 (Created)
	 */
	@PostMapping(value = "/_bulkCreateTenant", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> createBulkTenants(@RequestPart("file") MultipartFile file,
			@RequestParam("actionType") String actionType,  @RequestPart("requestInfo") RequestInfo requestInfo, 
			@RequestParam("delete_test_instances") String deleteTestInstances)
			throws InvalidDataException, IOException {

		if (!"DELETE_AND_UPDATE".equals(actionType) && !"UPDATE".equals(actionType)) {
			throw new InvalidDataException("Invalid actionType. Allowed values are: DELETE_AND_UPDATE or UPDATE.");
		}

		TenantsResponseDto response = tenantService.createTenants(file, requestInfo, actionType, deleteTestInstances);
		return new ResponseEntity<>(response, HttpStatus.CREATED);
	}

	/**
	 * Create bulk Tenants from the Array List.
	 * @author Jogeswar K.
	 * @RequestBody Dto file: contain the Tenant's details and user info
	 * @RequestParam actionType: contain the action type
	 * @return the created Tenant's list with other info and HTTP status code 201 (Created)
	 */
	@PostMapping(value = "/_bulkCreateTenantV1")
	public ResponseEntity<?> createBulkTenantV1(@RequestBody @Valid TenantRequestDtoV1 tenantRequestDtoV1,
											   @RequestParam("actionType") String actionType,
											   @RequestParam("delete_test_instances") String deleteTestInstances)
			throws InvalidDataException, IOException {

		if (!"DELETE_AND_UPDATE".equals(actionType) && !"UPDATE".equals(actionType)) {
			throw new InvalidDataException("Invalid actionType. Allowed values are: DELETE_AND_UPDATE AND UPDATE.");
		}

		TenantsResponseDto response = tenantService.createTenantByList(tenantRequestDtoV1, actionType, deleteTestInstances);
		return new ResponseEntity<>(response, HttpStatus.CREATED);
	}

	/**
	 * Get the immediate children of the parent tenant.
	 * @param parentTenantId
	 * @return list of tenants which are children of parent tenant.
	 */
	@PostMapping("/_getChildTenants")
	public ResponseEntity<?> getChildren(@RequestParam String parentTenantId){
		List<SimpleTenantInterface> tenants = tenantService.getChildren(parentTenantId);
		return new ResponseEntity<>(tenants, HttpStatus.OK);
	}

	@GetMapping("/_getSearchSuggestion")
	public ResponseEntity<?> getSuggestion(@RequestParam String searchQuery){
		List<SimpleTenantInterface> tenants = tenantService.getSuggestions(searchQuery);
		return new ResponseEntity<>(tenants, HttpStatus.OK);
	}

	@GetMapping("/_getHierarchy")
	public ResponseEntity<?> getHierarchy(@RequestParam String tenantId,
													  @RequestParam String rootTenantId) {
		List<Map<String, Object>> path = tenantService.getHierarchy(tenantId, rootTenantId);
		if (path.isEmpty()) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body("No hierarchy path found for given tenants.");
		}
		return ResponseEntity.ok(path);
	}

}