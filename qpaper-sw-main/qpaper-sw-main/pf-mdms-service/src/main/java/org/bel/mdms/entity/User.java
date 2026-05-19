package org.bel.mdms.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;



@Entity
@Table(name = "pf_user")
@Data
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

	@Column(name = "alt_phone_no", nullable = true)
	private String altPhoneNo;

	@Column(name = "email_id", unique = true)
	private String emailId;

	@Column(name = "username", unique = true)
	private String username;

	@Column(name = "password")
	private String password;
	
	@Builder.Default 
	@Column(name = "failed_Attempts")
	private int failedAttempts=0;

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
//	@JsonSerialize(using = EmptyCollectionSerializer.class)
	@OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
	private List<User2TenantMap> user2TenantMap = new ArrayList<>();

	@Builder.Default
	@JsonManagedReference
//	@JsonSerialize(using = EmptyCollectionSerializer.class)
	@OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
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
}
