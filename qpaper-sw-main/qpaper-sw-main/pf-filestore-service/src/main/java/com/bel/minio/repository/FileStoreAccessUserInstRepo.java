package com.bel.minio.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import com.bel.minio.entity.FileStoreAccessUserInst;

public interface FileStoreAccessUserInstRepo extends JpaRepository<FileStoreAccessUserInst, UUID> {

	@Modifying
	@Transactional
	@Query("DELETE FROM FileStoreAccessUserInst e WHERE e.filestoreId = :filestoreId")
	void deleteByFileStoreId(UUID filestoreId);
}
