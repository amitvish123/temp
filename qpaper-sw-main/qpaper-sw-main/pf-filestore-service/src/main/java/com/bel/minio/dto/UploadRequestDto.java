package com.bel.minio.dto;

import lombok.*;


@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
@ToString
public class UploadRequestDto {

    private String tenantId;

    private FileStoreDetailsDto fileStoreDetailsDto;
}
