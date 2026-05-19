package org.bel.userservice.controller;


import java.io.IOException;
import java.util.List;

//import org.bel.census.employee.dto.ActivateDto;
import org.bel.census.employee.dto.*;
//import org.bel.census.employee.dto.OtpRequest;
//import org.bel.census.employee.dto.OtpResponse;
import org.bel.census.employee.dto.RequestInfo;
import org.bel.census.employee.entity.UserAllotment;
import org.bel.census.employee.service.EmployeeService;
import org.bel.census.employee.util.InvalidDataException;
import org.bel.userservice.dto.*;
import org.bel.userservice.dto.ActivateDto;
import org.bel.userservice.dto.OtpRequest;
import org.bel.userservice.dto.OtpResponse;
import org.bel.userservice.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import org.bel.userservice.util.RsaKeyUtil;

@RestController
@RequestMapping("/employee")
public class EmployeeControllerV1 {
	@Autowired
	private EmployeeService employeeService;

	@Autowired
	private UserService userService;

	@Autowired
	private RsaKeyUtil rsaKeyUtil;
	
	/**
	 * Create users from the Array list(version 1).
	 * @author Jogeswar K.
	 * @RequestBody List<RegistrationInputDto2> registrationDto: contain the list of user details
	 * @return the created users list with other info and HTTP status code 201 (Created)
	 */
	@PostMapping("/_createV1")
	public ResponseEntity<?> createEmployees(@RequestBody @Valid RegistrationRequestDto registrationDto) throws InvalidDataException, IOException {
		EmployeeResponseDto createdEmployees = employeeService.createEmployee(registrationDto);
        return new ResponseEntity<>(createdEmployees, HttpStatus.CREATED);
	}
	
	/**
	 * Create bulk users (other level employees) from the EXCEL sheet(version 1).
	 * @author Jogeswar K.
	 * @RequestPart MultipartFile file: contain the user details
	 * @return the created users list with other info and HTTP status code 201 (Created)
	 */
	@PostMapping(value = "/_bulkCreateV1", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> createBulkEmployees(@RequestPart("file") MultipartFile file, @RequestPart("requestInfo") RequestInfo requestInfo, @RequestParam("actionType") String actionType,
												 @RequestParam("delete_test_users") String deleteTestUsers) throws InvalidDataException, IOException {
        if (!("DELETE_AND_UPDATE".equals(actionType) || "UPDATE".equals(actionType))) {
            throw new InvalidDataException("Invalid actionType. Allowed values are: DELETE_AND_UPDATE and UPDATE");
        }

		EmployeeResponseDto createdEmployees = employeeService.createUsersAndEmployees(file, requestInfo, actionType, deleteTestUsers);
        return new ResponseEntity<>(createdEmployees, HttpStatus.CREATED);
	}

	/**
	 * Create bulk enumerators and supervisors from the EXCEL sheet(version 2).
	 * @author Jogeswar K.
	 * @RequestPart MultipartFile file: contain the user details
	 * @return the created users list with other info and HTTP status code 201 (Created)
	 */
	@PostMapping(value = "/_bulkCreateV2", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> createBulkEnumeratorSupervisor(@RequestPart("file") MultipartFile file, @RequestPart("requestInfo") RequestInfo requestInfo, @RequestParam("actionType") String actionType,
															@RequestParam("delete_test_users") String deleteTestUsers) throws InvalidDataException, IOException {
		if (!("DELETE_AND_UPDATE".equals(actionType) || "UPDATE".equals(actionType))) {
			throw new InvalidDataException("Invalid actionType. Allowed values are: DELETE_AND_UPDATE and UPDATE");
		}

		EmployeeResponseDto createdEmployees = employeeService.createEnumeratorAndSupervisor(file, requestInfo, actionType, deleteTestUsers);
		return new ResponseEntity<>(createdEmployees, HttpStatus.CREATED);
	}
	
	/**
	 * User Registration.
	 * @author Jogeswar K.
	 * @RequestBody ActivateDto: contains the user details
	 * @return the response from the user-service
	 * @throws Exception 
	 */
	@PostMapping("/_register")
	public ResponseEntity<?> userRegistration(@RequestBody @Valid ActivateDto activateDto) throws Exception{
		OtpResponse response = userService.activateUser(activateDto);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}
	
	/**
	 * VerifyOtp and Update the password of existing user.
	 * @author Jogeswar K.
	 * @RequestBody OtpRequest: contains the OTP and Token
	 * @return the response from the user-service
	 * @throws IOException 
	 */
	@PostMapping("/_registerVerifyOtp")
	public ResponseEntity<?> activateOtpCheck(@RequestBody OtpRequest otpRequest) throws IOException{
        OtpResponse response = userService.activateVerifyOtp(otpRequest);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}
//	
	/**
	 * Employee search.
	 * @author Jogeswar K.
	 * @RequestBody SearchDto: contains the search parameters
	 * @return the List of employees
	 */
	@PostMapping("/_search")
	public ResponseEntity<?> employeeSearch(@RequestBody SearchDto searchDto){
        List<UserAllotment> employeeList = employeeService.employeeSearch(searchDto);
        return new ResponseEntity<>(employeeList, HttpStatus.OK);
	}

	/**
	 * Employee update.
	 * @author Jogeswar K.
	 * @RequestBody SearchDto: contains the update parameters
	 * @return the List of employees
	 */
	@PostMapping("/_update")
	public ResponseEntity<?> employeeUpdate(@RequestBody @Valid UpdateDto updateDto){
		UserAllotment updatedEmployee = employeeService.employeeUpdate(updateDto);
		return new ResponseEntity<>(updatedEmployee, HttpStatus.OK);
	}


    @PostMapping("/_activateUserGetOtp")
    public ResponseEntity<?> forgotPassword_getOtp(@RequestBody GetOtp getOtp)  {
        return new ResponseEntity<>( userService.getOtpV2(getOtp),HttpStatus.OK);
    }

    @PostMapping("/_activateUserVerifyOtp")
    public ResponseEntity<?> forgotPassword_verifyOtp(@RequestBody VerifyOtp2 verifyOtp2)  {
        return new ResponseEntity<>(userService.verifyOtpV2(verifyOtp2),HttpStatus.OK);
    }


    @PostMapping("/_activateUserSetPassword")
    public ResponseEntity<?> forgotPassword_updatePassword(@RequestBody UpdatePassword updatePassword)  {
        updatePassword.setNewPassword(rsaKeyUtil.decrypt(updatePassword.getNewPassword()));
        updatePassword.setConfirmPassword(rsaKeyUtil.decrypt(updatePassword.getConfirmPassword()));
        return new ResponseEntity<>(userService.updatePasswordV2(updatePassword),HttpStatus.OK);


    }


}
