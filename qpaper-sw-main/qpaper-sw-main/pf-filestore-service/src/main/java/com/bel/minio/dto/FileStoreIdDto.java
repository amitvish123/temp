package com.bel.minio.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class FileStoreIdDto{
	private RequestInfo requestInfo;
	private String fileStoreId;
}
