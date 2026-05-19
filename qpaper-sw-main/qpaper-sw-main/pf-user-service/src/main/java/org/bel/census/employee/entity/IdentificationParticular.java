package org.bel.census.employee.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Type;
import io.hypersistence.utils.hibernate.type.json.JsonBinaryType;

import java.util.Map;
import java.util.UUID;


@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "cns_identification_particular")
public class IdentificationParticular {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "uuid")
    private UUID uuid;

    @Column(name = "lgd_code")
    private Long lgdCode;


    @Column(name = "state_lgd_code")
    private Integer stateLgdCode;

    @Column(name = "rev_id")
    private Long revId;

    @Column(name = "state")
    private String state;

    @Column(name = "district")
    private String district;

    @Column(name = "district_lgd_code")
    private Long districtLgdCode;

    @Column(name = "tehsil")
    private String tehsil;

    @Column(name = "tehsil_lgd_code")
    private Long tehsilLgdCode;

    @Column(name = "town")
    private String town;

    @Column(name = "town_lgd_code")
    private Long townLgdCode;

    @Column(name = "ufs_block_no")
    private Long  ufsBlock;

    @Column(name = "village")
    private String village;

    @Column(name = "village_lgd_code")
    private Long villageLgdCode;

    @Column(name = "pin_code")
    private Integer pinCode;

    //GeoFencing
    @Type(JsonBinaryType.class)
    @Column(name = "geo_fence", columnDefinition = "jsonb")
    private Map<String, Object> geoFence;

    @Embedded
    private AuditDetails auditDetails;
}
