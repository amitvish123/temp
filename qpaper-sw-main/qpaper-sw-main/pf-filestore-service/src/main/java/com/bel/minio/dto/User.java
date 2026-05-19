package com.bel.minio.dto;

import java.util.UUID;

import com.bel.minio.entity.AuditDetails;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
	private UUID uuid;

	private String firstName;

	private String middleName;

	private String lastName;

	private String phoneNo;

	private String altPhoneNo;

	private String emailId;

	private String username;

	private String password;
	
	private int failedAttempts;

	private AuditDetails auditDetails;

	private Boolean isDeleted;
	
	private Boolean isDisabled;
	
}
