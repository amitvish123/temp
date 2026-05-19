package org.bel.reports.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "pf_filestore_acs_userinstance")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileStoreAccessUserInst {
    @Id
    @Column(name = "uuid")
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID uuid;

    @Column(name = "userinstanceid")
    private UUID userInstanceId;

    @Column(name = "filestoreid")
    private UUID filestoreId;
}