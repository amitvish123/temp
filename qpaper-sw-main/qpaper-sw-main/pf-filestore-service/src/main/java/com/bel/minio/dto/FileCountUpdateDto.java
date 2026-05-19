package com.bel.minio.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.UUID;


@Data
public class FileCountUpdateDto {

    @NotNull(message = "File store ID is required")
    private UUID fileStoreId;

    @NotNull(message = "File count is required")
    @Min(value = 1, message = "File count must be at least 1")
    @Max(value = 3, message = "File count must not exceed 3")
    private Integer fileCount;

    private String userIdMasterQnCode;
}