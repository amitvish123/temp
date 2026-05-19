package org.bel.mdms.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
public class ResourceDto {

	private String id;
	
//	@NotBlank(message = "Resource code must not be empty.")
	private String code;

	@NotBlank(message = "Resource Display Name must not be empty.")
	@NotBlank(message = "Resource Display Name must not be empty.")
	private String displayName;
	
//	@NotBlank(message = "Resource Alternate Name must not be empty.")
	private String altName;

	@NotBlank(message = "Resource Type must not be empty.")
	@Pattern(regexp = "^(HMENU|VMENU|API|URL|CARD)$", message = "Resource Type must be 'HMENU' or 'VMENU' or 'API' or 'URL' or 'CARD'.")
	private String type;

//	@NotBlank(message = "Resource Path must not be empty.")
	@Pattern(regexp = "^[a-zA-Z]+(?:-[a-zA-Z]+)?(?:\\.[a-zA-Z]+(?:-[a-zA-Z]+)?){0,4}$", message = "Resource Path must be in the format 'Segment' or 'Segment.Segment...' or 'Segment.Segment-Segment'.")
	private String path;

//	@NotNull(message = "Resource Order no. must not be null.")
	private String orderNo;

//	@NotBlank(message = "Resource Icon must not be empty.")
	private String icon;

	private boolean enabled;

//	@NotBlank(message = "Link must not be empty.")
	@Pattern(regexp = "^([A-Za-z]+\\/)*[A-Za-z]+$", message = "Link must be in the format 'segment/segment/...'.")
	private String link;

	@Pattern(regexp = "^(/?[a-zA-Z_][a-zA-Z0-9_-]*/?)*[a-zA-Z0-9_-]+$", message = "API Endpoint must be in the format '/segment/_segment/ or segment/_segment ...'. Each segment should contain only lowercase letters uppur case")
	private String apiEndpoint;

}