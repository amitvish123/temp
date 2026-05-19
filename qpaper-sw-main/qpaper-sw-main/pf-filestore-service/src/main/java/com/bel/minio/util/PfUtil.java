package com.bel.minio.util;

import com.bel.minio.entity.AuditDetails;

public class PfUtil {

	/*
	 * generates audit details
	 */	
	public static AuditDetails generateAuditDetails(UuidProvider user, Boolean isCreate, AuditDetails auditDetails) {
	    Long time = System.currentTimeMillis();
	    String uuid = user.getUuid();

	    if (isCreate && auditDetails == null) {
	        return AuditDetails.builder()
	            .createdBy(uuid)
	            .lastModifiedBy(uuid)
	            .createdTime(time)
	            .lastModifiedTime(time)
	            .build();
	    } else {
	        return AuditDetails.builder()
	            .createdBy(auditDetails.getCreatedBy())
	            .lastModifiedBy(uuid)
	            .createdTime(auditDetails.getCreatedTime())
	            .lastModifiedTime(time)
	            .build();
	    }
	}

	
}
