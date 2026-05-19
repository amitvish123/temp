package org.bel.mdms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mdms2Dto {
	private String id;                   // e.g., 'abcd', 'abcd.a'
	private String parentId;             // parent reference
	private String name;                 // human-friendly name (max 50 chars)
	private boolean isDirectory;         // true if directory
	private Map<String, Object> jsonData; // json payload for files
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
