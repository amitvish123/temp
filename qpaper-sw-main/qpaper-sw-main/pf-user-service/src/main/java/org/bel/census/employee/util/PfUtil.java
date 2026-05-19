package org.bel.census.employee.util;

import org.bel.census.employee.entity.AuditDetails;
import org.bel.census.employee.entity.UserV1;

public class PfUtil {

	/*
	 * generates audit details
	 */
	public static AuditDetails generateAuditDetails(UserV1 userV1, Boolean isCreate, AuditDetails auditDetails) {
		Long time = System.currentTimeMillis();
		if(isCreate && auditDetails == null)
			return AuditDetails.builder().createdBy(userV1.getUuid().toString()).lastModifiedBy(userV1.getUuid().toString()).createdTime(time).lastModifiedTime(time).build();
		else
			return AuditDetails.builder().createdBy(auditDetails.getCreatedBy()).lastModifiedBy(userV1.getUuid().toString()).createdTime(auditDetails.getCreatedTime()).lastModifiedTime(time).build();
	}
	
}
