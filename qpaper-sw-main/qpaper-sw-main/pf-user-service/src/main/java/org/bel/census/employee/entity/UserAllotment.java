package org.bel.census.employee.entity;

import java.util.UUID;

import org.bel.userservice.entity.User;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "census_emp_enumblock_allotment")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAllotment {
	
	@Id
	@GeneratedValue (strategy = GenerationType.AUTO)
	@Column(name = "uuid")
	private UUID uuid;
	
	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_uuid", nullable = false)
	@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
	private User userDetails;
	
	@Column(name = "lgd_code", nullable = false)
	private String lgd_code;
	
	@Embedded
	private AuditDetails auditDetails;
}
