package org.bel.userservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditDetails {

    @Column(name = "createdby")
    private String createdBy;

    @Column(name = "lastmodifiedby")
    private String lastModifiedBy;

    @Column(name = "createdtime")
    private Long createdTime;

    @Column(name = "lastmodifiedtime")
    private Long lastModifiedTime;

    @PrePersist
    protected void onCreate() {
        this.createdTime = System.currentTimeMillis(); // Set current time when entity is created
        this.lastModifiedTime = this.createdTime; // Initially, last modified time is same as created time
    }

    @PreUpdate
    protected void onUpdate() {
        this.lastModifiedTime = System.currentTimeMillis(); // Update last modified time when entity is updated
    }
}
