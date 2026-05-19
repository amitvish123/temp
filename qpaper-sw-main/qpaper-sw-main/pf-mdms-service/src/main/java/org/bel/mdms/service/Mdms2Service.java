package org.bel.mdms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.bel.mdms.dto.*;
import org.bel.mdms.entity.Mdms2;
import org.bel.mdms.repository.Mdms2Repo;
import org.bel.mdms.util.InvalidDataException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
public class Mdms2Service {

	@Autowired
	private Mdms2Repo repository;

	@Autowired
	private ObjectMapper objectMapper;

	@Transactional
	public Mdms2 create(Mdms2RequestDto entry) {

		Mdms2 entity = objectMapper.convertValue(entry.getMdms2Dto(), Mdms2.class);
		entity.setId(
				(entry.getMdms2Dto().getParentId() == null || entry.getMdms2Dto().getParentId().isBlank())
						? entry.getMdms2Dto().getName()
						: entry.getMdms2Dto().getParentId() + "." + entry.getMdms2Dto().getName()
		);
		return repository.save(entity);

	}

	@Transactional
	public Optional<Mdms2Dto> update(String id, Mdms2Dto dto) {
		return repository.findById(id).map(existing -> {
			dto.setId(id); // enforce consistency
			Mdms2 entity = objectMapper.convertValue(dto, Mdms2.class);
			Mdms2 saved = repository.save(entity);
			return objectMapper.convertValue(saved, Mdms2Dto.class);
		});
	}

	@Transactional
	public boolean delete(String id) {
		if (repository.existsById(id)) {
			repository.deleteById(id);
			return true;
		}
		return false;
	}

	public Optional<Mdms2Dto> findById(String id) {
		return repository.findById(id)
				.map(entity -> objectMapper.convertValue(entity, Mdms2Dto.class));
	}

}
