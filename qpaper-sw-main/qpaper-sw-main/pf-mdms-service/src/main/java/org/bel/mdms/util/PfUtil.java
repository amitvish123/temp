package org.bel.mdms.util;

import org.bel.mdms.entity.AuditDetails;
import org.bel.mdms.entity.User;

public class PfUtil {

	/*
	 * generates audit details
	 */
	public static AuditDetails generateAuditDetails(User user, Boolean isCreate, AuditDetails auditDetails) {
		Long time = System.currentTimeMillis();
		if(isCreate && auditDetails == null)
			return AuditDetails.builder().createdBy(user.getUuid().toString()).lastModifiedBy(user.getUuid().toString()).createdTime(time).lastModifiedTime(time).build();
		else
			return AuditDetails.builder().createdBy(auditDetails.getCreatedBy()).lastModifiedBy(user.getUuid().toString()).createdTime(auditDetails.getCreatedTime()).lastModifiedTime(time).build();
	}
	
}
