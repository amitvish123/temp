package com.bel.minio.model;

import lombok.*;

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class FilestoreResponse {

	private String user_uuid;
	private String tenant_id;
	private String filename;
	private String filestore_id;
	private String module_id;
}
