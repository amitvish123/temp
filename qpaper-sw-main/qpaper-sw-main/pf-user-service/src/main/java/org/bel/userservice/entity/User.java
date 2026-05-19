package org.bel.userservice.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import utility.EmptyCollectionSerializer;


@Entity
@Table(name = "pf_user")
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID uuid;

	@Column(name = "first_name")
	private String firstName;

	@Column(name = "middle_name")
	private String middleName;

	@Column(name = "last_name")
	private String lastName;

	@Column(name = "phone_no", unique = true)
	private String phoneNo;

	@Column(name = "aadhaar_number", length = 64)
	private String aadhaarNumber;

	@Column(name = "pan_number", length = 64)
	private String panNumber;

	@Column(name = "alt_phone_no", nullable = true)
	private String altPhoneNo;

	@Column(name = "email_id", unique = true)
	private String emailId;

	@Column(name = "username", unique = true)
	private String username;

	@Column(name = "password")
	@JsonIgnore
	private String password;
	
	@Builder.Default 
	@Column(name = "failed_Attempts")
	private int failedAttempts=0;

	@Builder.Default
	@Column(name = "is_locked", nullable = false)
	private Boolean isLocked = false;

	@Column(name = "unlocked_at")
	@JsonSerialize(using = LocalDateTimeSerializer.class)
	@JsonDeserialize(using = LocalDateTimeDeserializer.class)
	private LocalDateTime unlockedAt;

	@Column(name = "unlocked_by")
	private String unlockedBy;

	@Column(name = "locked_by")
	private String lockedBy;

	@Column(name = "locked_at")
	@JsonSerialize(using = LocalDateTimeSerializer.class)
	@JsonDeserialize(using = LocalDateTimeDeserializer.class)
	private LocalDateTime lockedAt;

	@Column(name = "designation", length = 50)
	private String designation;

	@Column(name = "organisation", length = 50)
	private String organisation;

	@Embedded
	private AuditDetails auditDetails;

	@Builder.Default 
	@Column(name = "is_Deleted")
	private Boolean isDeleted = false;
	

	@Column(name = "status")
	private String status;
	
	@Column(name = "deleted_At")
	private LocalDateTime deletedAt;
	 
	@Builder.Default
	@JsonManagedReference
	@JsonSerialize(using = EmptyCollectionSerializer.class)
	@OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
	@JsonIgnore
	private List<User2TenantMap> user2TenantMap = new ArrayList<>();

	@Builder.Default
	@JsonManagedReference
	@JsonSerialize(using = EmptyCollectionSerializer.class)
	@OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
	@JsonIgnore
	private List<User2RoleMap> user2RoleMap = new ArrayList<>();

	@Column(name = "gender")
	private String gender;

	@Column(name = "address1")
	private String address1;

	@Column(name = "address2")
	private String address2;

	@Column(name = "city")
	private String city;

	@Column(name = "state")
	private String state;

	@Column(name = "zip")
	private String zip;

	@Column(name = "picture")
	private String picture;

	@Column(name = "user_status_note")
	private String userStatusNote;

	@Column(name = "active")
	private Boolean isActive;
	
	@Column(name="attribute_usertype")
	private String usertype;
	
	@Column(name="attribute2")
	private String attribute2;
	
	@Column(name="attribute3")
	private String attribute3;
	
	@Column(name="pwd_reset_by_admin")
	private Boolean pwdResetByAdmin;
	
	@Builder.Default
	@Column(name = "pass_change_required")
	private Boolean passChangeRequired = true;
}
