package utility;

import org.bel.userservice.entity.AuditDetails;

public class Pf_Util {
	public static AuditDetails generateAuditDetails(String user, Boolean isCreate) {
		Long time = System.currentTimeMillis();
		if(isCreate)
			return AuditDetails.builder().createdBy(user).lastModifiedBy(user).createdTime(time).lastModifiedTime(time).build();
		else
			return AuditDetails.builder().lastModifiedBy(user).lastModifiedTime(time).build();
	}
}
