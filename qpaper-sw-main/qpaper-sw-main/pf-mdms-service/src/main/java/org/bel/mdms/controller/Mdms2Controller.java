package org.bel.mdms.controller;

import org.bel.mdms.dto.BulkResponseDto;
import org.bel.mdms.dto.Mdms2Dto;
import org.bel.mdms.dto.Mdms2RequestDto;
import org.bel.mdms.dto.RequestInfo;
import org.bel.mdms.entity.Mdms2;
import org.bel.mdms.service.CommonService;
import org.bel.mdms.service.Mdms2Service;
import org.bel.mdms.util.InvalidDataException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/mdms2")
public class Mdms2Controller {

	@Autowired
	private Mdms2Service mdms2Service;

	@PostMapping("/_create")
	public ResponseEntity<Mdms2> create(@RequestBody Mdms2RequestDto entry) {
		return ResponseEntity.ok(mdms2Service.create(entry));
	}

	@PostMapping("/update")
	public ResponseEntity<Mdms2Dto> update(@RequestBody Mdms2RequestDto entry) {
		Mdms2Dto dto = entry.getMdms2Dto(); // extract the actual data object

		return mdms2Service.update(dto.getId(), dto)
				.map(ResponseEntity::ok)
				.orElseGet(() -> ResponseEntity.notFound().build());
	}

	@PostMapping("/_delete")
	public ResponseEntity<Void> delete(@RequestBody Map<String, String> request) {
		String id = request.get("id");
		if (id == null) {
			return ResponseEntity.badRequest().build();
		}
		boolean deleted = mdms2Service.delete(id);
		return deleted ? ResponseEntity.noContent().build()
				: ResponseEntity.notFound().build();
	}

	@PostMapping("/_search")
	public ResponseEntity<Mdms2Dto> search(@RequestBody Map<String, String> request) {
		String id = request.get("id");
		if (id == null) {
			return ResponseEntity.badRequest().build();
		}
		return mdms2Service.findById(id)
				.map(ResponseEntity::ok)
				.orElseGet(() -> ResponseEntity.notFound().build());
	}

}
