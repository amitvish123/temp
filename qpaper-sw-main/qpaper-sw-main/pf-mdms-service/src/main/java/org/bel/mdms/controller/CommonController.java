package org.bel.mdms.controller;

import java.io.IOException;

import org.bel.mdms.dto.*;
import org.bel.mdms.service.CommonService;
import org.bel.mdms.util.InvalidDataException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/common")
public class CommonController {
	
	@Autowired
	private CommonService commonService;
	
	/**
	 * Create bulk Roles, Orgs and Resources from the EXCEL sheet(version 1).
	 * @author Jogeswar K.
	 * @RequestParam MultipartFile file: contain the Roles, Orgs and Resources details 
	 * @RequestParam requestInfo: contain the user details 
	 * @RequestParam actionType: contain the action type
	 * @return the created Roles, Orgs and Resources list with other info and HTTP status code 201 (Created)
	 */
	@PostMapping(value = "/_bulkFullMdmsBootstrap", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> createBulkRoles(@RequestPart("requestInfo") RequestInfo requestInfo,
			@RequestPart("file") MultipartFile file, @RequestParam("actionType") String actionType, @RequestParam("filterSheets") String filterSheets)
			throws InvalidDataException, IOException {

		if (!"DELETE_AND_UPDATE".equals(actionType)) {
			throw new InvalidDataException("Invalid actionType. Allowed value is: DELETE_AND_UPDATE.");
		}

		BulkResponseDto response = commonService.createBulkMdms(file, requestInfo, actionType, filterSheets);
		return new ResponseEntity<>(response, HttpStatus.CREATED);
	}


}
