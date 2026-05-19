package org.bel.mdms.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bel.mdms.dto.*;
import org.bel.mdms.entity.Resource;
import org.bel.mdms.entity.ResourceAccess;
import org.bel.mdms.service.ResourceService;
import org.bel.mdms.util.CustomException;
import org.bel.mdms.util.InvalidDataException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/resource")
public class ResourceController {
	@Autowired
	private ResourceService resourceService;

	// Resource

	@PostMapping("/_create")
	public ResponseEntity<?> createResource(@RequestBody @Valid ResourceRequestDto resourceDto) {
		Resource savedResource = resourceService.createResource(resourceDto);
		return new ResponseEntity<>(savedResource, HttpStatus.CREATED);
	}

	@PostMapping("/_update")
	public ResponseEntity<?> updateResource(@RequestBody @Valid ResourceRequestDto resourceDto) {
		Resource updatedResource = resourceService.updateResource(resourceDto);
		return new ResponseEntity<>(updatedResource, HttpStatus.OK);
	}

	@PostMapping("/_delete")
	public ResponseEntity<?> deleteResource(@RequestBody @Valid ResourceRequestDto resourceDto) {
		resourceService.deleteResource(resourceDto);
		Map<String, Object> response = new HashMap<>();
		response.put("success", true);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	@PostMapping("/_search")
	public ResponseEntity<?> searchResources(@RequestBody @Valid RequestInfo requestInfo,
			@RequestParam(required = false) String roleId, @RequestParam(required = false) String roleName,
			@RequestParam(required = false) UUID userUuid, @RequestParam Integer count,
			@RequestParam(defaultValue = "0") Integer offset) {
		List<Resource> existResource = resourceService.searchResources(requestInfo, roleId, roleName, userUuid, count,
				offset);
		return new ResponseEntity<>(existResource, HttpStatus.OK);
	}
	
	@PostMapping("/_searchV1")
	public ResponseEntity<ResourceSearchResponseDto> searchResourcesV1(@RequestBody @Valid ResourceSearchDto searchDto) {
		ResourceSearchResponseDto response = resourceService.searchResourcesList(searchDto);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

//	@PostMapping("/_getUuid")
//	public UUID getResourceUuid(@RequestBody @Valid RequestWrapper request) {
//		UUID resourceUuid = resourceService.getResourceUuid(request.getCode());
//		return resourceUuid;
//	}
	// Resource Access

	@PostMapping("/access/_create")
	public ResponseEntity<?> createResourceAccess(@RequestBody @Valid ResourceAccessRequestDto resourceAccessDto) {
		ResourceAccess savedResAccess = resourceService.createResourceAccess(resourceAccessDto);
		return new ResponseEntity<>(savedResAccess, HttpStatus.CREATED);
	}

	@PostMapping("/access/_update")
	public ResponseEntity<?> updateResourceAccess(@RequestBody @Valid ResourceAccessRequestDto resourceAccessDto) {
		ResourceAccess updatedResAccess = resourceService.updateResourceAccess(resourceAccessDto);
		return new ResponseEntity<>(updatedResAccess, HttpStatus.OK);
	}

	@PostMapping("/access/_delete")
	public ResponseEntity<?> deleteResourceAccess(@RequestBody @Valid ResourceAccessRequestDto resourceAccessDto) {
		resourceService.deleteResourceAccess(resourceAccessDto);
		Map<String, Object> response = new HashMap<>();
		response.put("success", true);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	@PostMapping("access/_search")
	public ResponseEntity<?> searchResourcesAccess(@RequestBody @Valid RequestInfo requestInfo,
			@RequestParam(required = false) String roleId,
			@RequestParam(required = false) UUID userUuid, @RequestParam(required = false) Integer count,
			@RequestParam(required = false) Integer offset) {
		List<ResourceAccess> existResAccess = resourceService.searchResourceAccessByParam(requestInfo, roleId,
				userUuid, count, offset);
		return new ResponseEntity<>(existResAccess, HttpStatus.OK);
	}

	@PostMapping("access/_searchMyAccess")
	public ResponseEntity<?> searchResourcesAccessMyAccessOnly(@RequestBody @Valid ResourceSearchMyAccessReq resourceSearchMyAccessReq) {
        List<String> roleIds = resourceSearchMyAccessReq
                .getRequestInfo()
                .getUserInfo()
                .getSelectedRoleIds();

        if (roleIds == null || roleIds.isEmpty()) {
            throw new CustomException("INVALID_INPUT", "SelectedRoleIds cannot be null or empty");
        }
		List<ResourceAccess> existResAccess = resourceService.searchResourceAccessByParam(null,
                resourceSearchMyAccessReq.getRequestInfo().getUserInfo().getSelectedRoleIds().get(0), resourceSearchMyAccessReq.getRequestInfo().getUserInfo().getUserDetails().getUuid(), null, null);
		return new ResponseEntity<>(existResAccess, HttpStatus.OK);
	}
	
	@PostMapping("access/_searchV1")
	public ResponseEntity<?> searchResourceAccessV1(@RequestBody @Valid AccessSearchDto resourceAccessDto) {
		List<ResourceAccess> existResource = resourceService.searchResourcesAccessList(resourceAccessDto);
		return new ResponseEntity<>(existResource, HttpStatus.OK);
	}
	
	@PostMapping("access/_searchForGateway")
	public ResponseEntity<?> searchResourcesAccessForGateway(@RequestBody @Valid ResourceSearchMyAccessReq resourceSearchMyAccessReq) {
		List<ResourceAccess> existResAccess = resourceService.searchResourceAccessForGateway();
		return new ResponseEntity<>(existResAccess, HttpStatus.OK);
	}
	
	/**
	 * Create bulk Resource from the EXCEL sheet(version 1).
	 * @author Jogeswar K.
	 * @RequestParam MultipartFile file: contain the Resource details 
	 * @return the created Resource list with other info and HTTP status code 201 (Created)
	 */
	@PostMapping("/_bulkCreateResource")
	public ResponseEntity<?> createBulkResources(@RequestParam("file") MultipartFile file,
			@RequestParam("actionType") String actionType, RequestInfo request)
			throws InvalidDataException, IOException {

		if (!"DELETE_AND_UPDATE".equals(actionType) && !"UPDATE".equals(actionType)) {
			throw new InvalidDataException("Invalid actionType. Allowed values are: DELETE_AND_UPDATE or UPDATE.");
		}

		ResourceResponseDto response = resourceService.createResources(file, request, actionType);
		return new ResponseEntity<>(response, HttpStatus.CREATED);
	}
	
	/**
	 * Create bulk Resource Access from the EXCEL sheet(version 1).
	 * @author Jogeswar K.
	 * @RequestParam MultipartFile file: contain the Resource Access details 
	 * @return the created Resource Access list with other info and HTTP status code 201 (Created)
	 */
	@PostMapping("access/_bulkCreateResourceAcess")
	public ResponseEntity<?> createBulkResourceAccess(@RequestParam("file") MultipartFile file,
			@RequestParam("actionType") String actionType, RequestInfo request)
			throws InvalidDataException, IOException {

		if (!"DELETE_AND_UPDATE".equals(actionType) && !"UPDATE".equals(actionType)) {
			throw new InvalidDataException("Invalid actionType. Allowed values are: DELETE_AND_UPDATE or UPDATE.");
		}

		ResourceAccessResponseDto response = resourceService.createResourceAcess(file, request, actionType);
		return new ResponseEntity<>(response, HttpStatus.CREATED);
	}

}