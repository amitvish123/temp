package org.bel.mdms.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bel.mdms.dto.Module2TenantRequestDto;
import org.bel.mdms.dto.ModuleRequestDto;
import org.bel.mdms.dto.RequestInfo;
import org.bel.mdms.entity.Module;
import org.bel.mdms.entity.Module2TenantMap;
import org.bel.mdms.service.ModuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/modules")
public class ModuleController {
	@Autowired
	private ModuleService moduleService;

	@PostMapping("/_create")
	public ResponseEntity<?> createModule(@RequestBody @Valid ModuleRequestDto moduleDto) {
		Module module = moduleService.createModule(moduleDto);
		return new ResponseEntity<>(module, HttpStatus.CREATED);
	}

	@PostMapping("/_update")
	public ResponseEntity<?> updateModule(@RequestBody @Valid ModuleRequestDto updatedModuleDto) {
		Module updatedModule = moduleService.updateModule(updatedModuleDto);
		return new ResponseEntity<>(updatedModule, HttpStatus.OK);
	}

	@PostMapping("/_delete")
	public ResponseEntity<?> deleteModule(@RequestBody @Valid ModuleRequestDto moduleDto) {
		moduleService.deleteModule(moduleDto);
		Map<String, Object> response = new HashMap<>();
		response.put("success", true);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	@PostMapping("/_search")
	public ResponseEntity<?> searchModulesByParam(@RequestBody @Valid RequestInfo requestInfo,
			@RequestParam(required = false) String id,
			@RequestParam Integer count, @RequestParam(defaultValue = "0") Integer offset) {
		List<Module> exist_module = moduleService.searchModulesByParam(requestInfo, id, count, offset);
		return new ResponseEntity<>(exist_module, HttpStatus.OK);
	}

//	@PostMapping("/_getUuid")
//	public UUID getModuleUuid(@RequestBody @Valid RequestWrapper request) {
//		UUID moduleUuid = moduleService.getModuleUuid(request.getCode());
//		return moduleUuid;
//	}

	// module2orgmap's controller

	@PostMapping("/orgmap/_create")
	public ResponseEntity<?> createModuleTenantRelation(@RequestBody @Valid Module2TenantRequestDto moduleTenantDto) {
		Module2TenantMap moduleTenantMap = moduleService.createModuleTenantRelation(moduleTenantDto);
		return new ResponseEntity<>(moduleTenantMap, HttpStatus.CREATED);
	}

	@PostMapping("/orgmap/_update")
	public ResponseEntity<?> updateModuleTenantRelation(@RequestBody @Valid Module2TenantRequestDto updatedModuleTenantDto) {
		Module2TenantMap updatedModule2TenantMap = moduleService.updateModuleTenantRelation(updatedModuleTenantDto);
		return new ResponseEntity<>(updatedModule2TenantMap, HttpStatus.OK);
	}

	@PostMapping("/orgmap/_delete")
	public ResponseEntity<?> deleteModuleTenantRelation(@RequestBody @Valid Module2TenantRequestDto moduleTenantDto) {
		moduleService.deleteModuleTenantRelation(moduleTenantDto);
		Map<String, Object> response = new HashMap<>();
		response.put("success", true);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	@PostMapping("/orgmap/_search")
	public ResponseEntity<?> searchModulesTenantRelationByParam(@RequestBody @Valid RequestInfo requestInfo,
			@RequestParam(required = false) UUID uuid, @RequestParam(required = false) String moduleId,
			@RequestParam(required = false) String orgName, @RequestParam(required = false) String orgId, 
			@RequestParam(required = false) Integer count, @RequestParam(required = false) Integer offset) {
		List<Module2TenantMap> module2org = moduleService.searchModuleTenantRelationsByParameter(requestInfo, uuid,
				moduleId, orgName, orgId, count, offset);
		return new ResponseEntity<>(module2org, HttpStatus.OK);
	}

}