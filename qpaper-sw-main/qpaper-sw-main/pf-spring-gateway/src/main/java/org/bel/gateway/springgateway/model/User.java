package org.bel.gateway.springgateway.model;

import java.util.UUID;

import lombok.Data;

@Data
public class User {

	private UUID uuid;

	private String firstName;

	private String middleName;

	private String lastName;

	private String phoneNo;

	private String altPhoneNo;

	private String emailId;

	private String username;

}
