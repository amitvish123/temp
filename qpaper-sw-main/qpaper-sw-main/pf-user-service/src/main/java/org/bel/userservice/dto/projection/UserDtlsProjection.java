package org.bel.userservice.dto.projection;

import java.util.UUID;

public interface UserDtlsProjection {
    UUID getUuid();

    String getFirstName();

    String getMiddleName();

    String getLastName();

    String getPhoneNo();

    String getEmailId();

    String getUsername();

    String getRole_ids();

    String getTenant_ids();
}
