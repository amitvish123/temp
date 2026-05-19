package com.examcontest.qpc.repository;

import com.examcontest.qpc.entity.ContestFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContestFileRepository extends JpaRepository<ContestFile, Long> {

    List<ContestFile> findByContestId(Long contestId);

    void deleteByContestId(Long contestId);

    @Modifying
    @Query("UPDATE ContestFile cf SET cf.fileStoreId = NULL, cf.fileName = NULL WHERE cf.fileStoreId = :fileStoreId")
    void clearFileDetailsByFileStoreId(@Param("fileStoreId") String fileStoreId);
}