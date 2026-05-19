package org.bel.mdms.dto;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceSearchV1Dto {
	private String id;
	private String code;
	private String displayName;
	private String type;
	private String path;
	private Boolean enabled;
	private String link;
	private String apiEndpoint;
	private Integer limit;
	private Integer offset;
}
