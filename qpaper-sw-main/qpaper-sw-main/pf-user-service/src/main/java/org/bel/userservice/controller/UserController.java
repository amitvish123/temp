package org.bel.userservice.controller;

import java.io.IOException;
import java.util.List;

import org.bel.census.employee.util.CustomException;
import org.bel.userservice.dto.UserPaginationSearchDto;
import org.bel.userservice.dto.UserUpdateRequestDto;
import org.bel.userservice.dto.*;
import org.bel.userservice.entity.User;
import org.bel.userservice.service.AuthService;
import org.bel.userservice.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import utility.InvalidDataException;

import org.springframework.web.multipart.MultipartFile;
import org.bel.userservice.util.RsaKeyUtil;

@CrossOrigin("*")
@RestController
@RequestMapping("/user")
public class UserController {

	@Autowired
	private UserService userService;

	@Autowired
	private AuthService authService;

	@Autowired
	private RsaKeyUtil rsaKeyUtil;

	@PostMapping("/_search")
	public ResponseEntity<List<UserSearchResponseDto>> getUser(@RequestBody UserSearchDto userSearchDto) {
		List<UserSearchResponseDto> userList = userService.getUserWithRoles(userSearchDto);
		return new ResponseEntity<>(userList, HttpStatus.OK);
	}

	
	@PostMapping("/_create")
	public ResponseEntity<?> createUser(@RequestBody @Valid RegistrationInputDto userDto) {
		UserMessageDto createdUser = userService.createUser(userDto);
		User usr = createdUser.getUser();
		usr.setPassword(null);
		return new ResponseEntity<>(createdUser, HttpStatus.CREATED);
	}

	@PostMapping("/_update")
	public ResponseEntity<?> updateUser(@RequestBody @Valid UserResponseDto requestInfoDto) {
		UserMessageDto updatedUser = userService.updateUser(requestInfoDto);
		User usr = updatedUser.getUser();
		usr.setPassword(null);
		return new ResponseEntity<>(updatedUser, HttpStatus.OK);
	}

	@PostMapping("/_delete")
	public ResponseEntity<?> deleteUser(@RequestBody @Valid RequestInfo requestInfo) {
		return userService.deleteUser(requestInfo);
	}

	@PostMapping("/registration/_create")
	public ResponseEntity<?> registerUser(@RequestBody @Valid RegistrationInputDto userDto)  {

			return userService.registerUser(userDto);
    }

	@PostMapping("/registration/_verifyOtp")
	public ResponseEntity<?> verifyOtp(@RequestBody OtpRequest otpRequest)  {

		return userService.verifyOtp(otpRequest);
	}

	@PostMapping("/forgotPassword/_getOtp")
	public ResponseEntity<?> getOtpPassword(@RequestBody GetOtp otpDetails)  {
		OtpResponse out = userService.updatePassword(otpDetails);
		return ResponseEntity.ok(out);
	}
	@PostMapping("/forgotPassword/_verifyOtp")
	public ResponseEntity<?> verifyOtpPassword(@RequestBody ForgotPassword otpDetails)  {
		MessageResponseDto out = userService.updateForgotPassword(otpDetails);
		return new ResponseEntity<>(out, HttpStatus.OK);
	}

	@PostMapping("/user_service/_getOtp")
	public ResponseEntity<?> getOtpDetails(@RequestBody GetOtp otpDetails)  {
		OtpResponse res = userService.getOtpDetails(otpDetails, false);
		return ResponseEntity.ok(res);
	}
	
	@PostMapping("/forgotPassword_v2/_getOtp")
	public ResponseEntity<?> forgotPassword_getOtp(@RequestBody GetOtp getOtp)  {
		return new ResponseEntity<>( userService.getOtpV2(getOtp),HttpStatus.OK);
	}
	
	@PostMapping("/forgotPassword_v2/_verifyOtp")
	public ResponseEntity<?> forgotPassword_verifyOtp(@RequestBody VerifyOtp2 verifyOtp2)  {
		return new ResponseEntity<>(userService.verifyOtpV2(verifyOtp2),HttpStatus.OK);
	}
	
	
	@PostMapping("/forgotPassword_v2/_updatePassword")
	public ResponseEntity<?> forgotPassword_updatePassword(@RequestBody UpdatePassword updatePassword)  {
		updatePassword.setNewPassword(rsaKeyUtil.decrypt(updatePassword.getNewPassword()));
		updatePassword.setConfirmPassword(rsaKeyUtil.decrypt(updatePassword.getConfirmPassword()));
		return new ResponseEntity<>(userService.updatePasswordV2(updatePassword),HttpStatus.OK);
		
	
	}

	@PostMapping("/edit/_changeProfileImage")
	public ResponseEntity<?> change_profile_image(@RequestParam("updateImage")MultipartFile updatedImage,@RequestHeader("Authorization") String token,@RequestParam("userUUID") String userUUID) throws IOException {
		userService.changeProfileImage(updatedImage,token,userUUID);
		return new ResponseEntity<>("Profile Picture updated Successfully ", HttpStatus.OK);
	}
	
	@PostMapping("/activation/_activate")
	public ResponseEntity<?> activateUser(@RequestBody @Valid ActivateDto userDto)  {
		OtpResponse response = userService.activateUser(userDto);
		return new ResponseEntity<>(response, HttpStatus.OK); 
    }
	
	@PostMapping("/activation/_verifyOtp")
	public ResponseEntity<?> activateVerifyOtp(@RequestBody OtpRequest otpRequest) {
		OtpResponse response = userService.activateVerifyOtp(otpRequest);
		return new ResponseEntity<>(response, HttpStatus.OK); 
	}
	
	@PostMapping("/_bulkCreateUserData")
    public ResponseEntity<?> createBulkUsers(@RequestParam("file") MultipartFile file,
                                                 @RequestParam("actionType") String actionType,
                                                 @RequestParam("delete_test_users") String deleteTestUsers,
                                                 HttpServletRequest request) throws InvalidDataException, IOException {

        if (!"DELETE_AND_UPDATE".equals(actionType) && !"UPDATE".equals(actionType)) {
            throw new InvalidDataException("Invalid actionType. Allowed values are: DELETE_AND_UPDATE or UPDATE.");
        }

        BulkUsersResponseDto userResponseDto = userService.processUsers(file, request, actionType, deleteTestUsers);
        return new ResponseEntity<>(userResponseDto, HttpStatus.CREATED);
    }

	@PostMapping("/_getMyReportingAndPeerUsers")
	public ResponseEntity<?> getReportingUsers(@RequestBody UserPaginationSearchDto userPaginationSearchDto){
		return new ResponseEntity<>(userService.getMyReportingAndPeerUsersAtTenantLevel(userPaginationSearchDto), HttpStatus.OK);
	}

	@PostMapping("/_getMyReportingOrPeerUser")
	public ResponseEntity<?> getReportingUser(@RequestBody UserSearchDto userSearchDto){
		return new ResponseEntity<>(userService.getMyReportingOrPeerUser(userSearchDto),HttpStatus.OK);
	}

	@PostMapping("/_updateUserByAdmin")
	public ResponseEntity<?> updateUserByAdmin(@RequestBody @Valid UserUpdateRequestDto userUpdateRequestDto){
		return new ResponseEntity<>(userService.updateUserByAdmin(userUpdateRequestDto),HttpStatus.OK);
	}

	@PostMapping("/lockUnlockUser")
	public ResponseEntity<String> unlockUser(@RequestBody @Valid  UserSearchDto userSearchDto) throws Exception {
//		return new ResponseEntity<>(userService.unLockUser(userSearchDto),HttpStatus.OK);
		  try {
			  if (userSearchDto.getLockUser() == null) {
				  throw new CustomException("INVALID_REQUEST", "lockUser field is required (true to lock, false to unlock)");
			  }

			  // Validate requestInfo and authToken
			  if (userSearchDto.getRequestInfo() == null || userSearchDto.getRequestInfo().getAuthToken() == null) {
				  throw new CustomException("UNAUTHORIZED", "Auth token is missing");
			  }

			  if (userSearchDto.getLockUser()) {
				  return new ResponseEntity<>(userService.lockUser(userSearchDto), HttpStatus.OK);
			  } else {
				  return new ResponseEntity<>(userService.unLockUser(userSearchDto), HttpStatus.OK);
			  }
		  }
		  catch(CustomException e){
				return new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST);
		  }
	}

	@PostMapping("/resetPassword")
	public ResponseEntity<?> resetPassword(@RequestBody @Valid UserSearchDto userSearchDto) throws Exception {
		return new ResponseEntity<>(userService.resetPassword(userSearchDto),HttpStatus.OK);
	}

}