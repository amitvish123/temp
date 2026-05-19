package org.bel.census.employee.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

import org.bel.census.employee.entity.Role;
import org.bel.census.employee.entity.Tenant;

@Data
@Builder
public class RegistrationInputDto2 {
	private UUID user_uuid;
	private String firstName;

	private String middleName;

	private String lastName;
	private String phoneNo;
	private String altPhoneNo;

	private String emailId;

	private String username;

	private String password;
	private String gender;

	private String address1;

	private String address2;

	private String city;

	private String state;

	private String zip;

	private String picture;

	private String userStatusNote;

	List<Role> roleDetails;

	List<Tenant> orgDetails;
	
	private String lgdCode;
	private int limit;
	private int offset;
}