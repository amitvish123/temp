package org.bel.userservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserUpdatesDto {

    private UUID uuid;

    @NotNull(message = "User First name must not be null")
    private String firstName;

    private String middleName;

    @NotNull(message = "User Last name must not be null")
    private String lastName;

    @NotNull
    @Pattern(regexp = "^\\+?\\d{1,3}?[-.\\s]?\\(?(\\d{1,4})\\)?[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,9}$", message = "Invalid phone number format")
    private String phoneNo;

    @Pattern(regexp = "^\\+?\\d{1,3}?[-.\\s]?\\(?(\\d{1,4})\\)?[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,4}[-.\\s]?\\d{1,9}$", message = "Invalid phone number format")
    private String altPhoneNo;

    @NotNull
    @Pattern(regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "Invalid email format")
    private String emailId;

    @NotNull
    @Pattern(regexp = "^[a-zA-Z0-9][a-zA-Z0-9._-]{2,99}$", message = "Username must start with a letter or number, and can include letters, numbers, underscores, and hyphens. Length must be between 3 and 30 characters.")
    private String username;

//    @NotNull(message = "Password must not be null")
//    @Pattern(regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{8,16}$", message = "Password must be 8 to 16 characters long and contain at least one digit, one uppercase letter, one lowercase letter, and one special character")
//    private String password;

    private String gender;

    private String address1;

    private String address2;

    private String city;

    private String state;

    private String zip;

    private String picture;

    private String status;

    private String userStatusNote;

    //Returning all the Roles and Tenants associated
    private List<String> RoleIds;
    private List<String> TenantIds;

}
