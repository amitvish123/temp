package org.bel.userservice.dto;

import java.util.List;
import java.util.UUID;

import org.bel.userservice.entity.Tenant;
import org.bel.userservice.entity.Role;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RegistrationInputDto {
    private UUID user_uuid;

    @NotNull(message = "User First name must not be null")
    @Pattern(regexp = "^[A-Za-z0-9\\s_.'-]+$", message = "First name contains invalid special characters")
    private String firstName;

    private String middleName;

    @Pattern(regexp = "^[A-Za-z0-9\\s_.'-]*$", message = "Last name contains invalid special characters")
    private String lastName;

    // Optional: empty allowed; if present must match the phone format.
    @Pattern(regexp = "^(\\+?\\d{1,3}?[-.\\s]?\\(?(\\d{1,4})\\)?[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,9})?$", message = "Invalid phone number format")
    private String phoneNo;

    // Optional: empty allowed; if present must match the phone format.
    @Pattern(regexp = "^(\\+?\\d{1,3}?[-.\\s]?\\(?(\\d{1,4})\\)?[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,9})?$", message = "Invalid phone number format")
    private String altPhoneNo;

    @NotNull
    @Pattern(regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "Invalid email format")
    private String emailId;

    // Optional: empty allowed; if present must match the Aadhaar 12-digit format.
    @Pattern(regexp = "^([2-9][0-9]{11})?$", message = "Invalid Aadhaar number.")
    private String aadhaarNumber;

    // Optional: empty allowed; if present must match the PAN format.
    @Pattern(regexp = "^([A-Z]{5}[0-9]{4}[A-Z])?$", message = "Invalid PAN Card Number.")
    private String panNumber;

    @NotNull
    @Pattern(regexp = "^([A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}|^[A-Za-z][A-Za-z0-9._-]{2,}|\\+?\\d{1,3}?[-.\\s]?\\(?(\\d{1,4})\\)?[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,9})$", message = "Invalid Username format")
    private String username;

    @NotNull(message = "Password must not be null")
    @Pattern(regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{8,16}$", message = "Password must be 8 to 16 characters long and contain at least one digit, one uppercase letter, one lowercase letter, and one special character")
    private String password;
    private String gender;

    private String organisation;

    private String designation;

    private String address1;

    private String address2;

    private String city;

    private String state;

    private String zip;

    private String picture;

    private String userStatusNote;

    List<Role> roleDetails;

    List<Tenant> tenantDetails;
    
//	@NotBlank(message = "User type must not be empty.")
	private String usertype;

	private String attribute2;

	private String attribute3;
}
