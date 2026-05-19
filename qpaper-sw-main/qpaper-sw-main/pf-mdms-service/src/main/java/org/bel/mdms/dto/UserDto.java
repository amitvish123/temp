package org.bel.mdms.dto;

import java.util.UUID;

import jakarta.persistence.Column;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserDto {
	private UUID user_uuid;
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

//	private UUID role_uuid;

	private String role_name;

//	private UUID org_uuid;

	private String tenant_name;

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
