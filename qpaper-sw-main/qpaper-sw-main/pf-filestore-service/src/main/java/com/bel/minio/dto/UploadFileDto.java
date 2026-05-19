package com.bel.minio.dto;

import lombok.Data;

@Data
public class UploadFileDto {
	private RequestInfo requestInfo;
	private FileStoreDetailsDto fileStoreDetailsDto;
}
