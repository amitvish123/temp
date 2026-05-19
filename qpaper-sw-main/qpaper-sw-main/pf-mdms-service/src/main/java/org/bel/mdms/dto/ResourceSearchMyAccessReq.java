package org.bel.mdms.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
public class ResourceSearchMyAccessReq {

	@JsonProperty("requestInfo")
	private RequestInfo requestInfo;
}
