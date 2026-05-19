package org.bel.reports.repo;

import org.bel.reports.entity.FileStoreDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface FileStoreDetailsRepo extends JpaRepository<FileStoreDetails, UUID> {

    @Query("SELECT fsd FROM FileStoreDetails fsd " +
            "LEFT JOIN FETCH fsd.fileStoreAccessTenantRoleList fsao " +
            "LEFT JOIN FETCH fsd.fileStoreAcessUserInstList fsauil " +
            "LEFT JOIN FETCH fsd.fileStoreAccessTenantUserRoleList fsaoiur " +
            "WHERE fsd.uuid = :filestoreId")
    FileStoreDetails findByFilestoreId(@Param("filestoreId") UUID filestoreId);
}
