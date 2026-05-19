package com.bel.minio.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import com.bel.minio.entity.FileStoreAccessTenantUserRole;

public interface FileStoreAccessTenantUserRoleRepo extends JpaRepository<FileStoreAccessTenantUserRole, UUID> {

	@Modifying
	@Transactional
	@Query("DELETE FROM FileStoreAccessTenantUserRole e WHERE e.filestoreId = :filestoreId")
	void deleteByFileStoreId(UUID filestoreId);
}
