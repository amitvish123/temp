package org.bel.userservice.controller;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bel.userservice.dto.*;
import org.bel.userservice.entity.User;
import org.bel.userservice.service.AuthService;
import org.bel.userservice.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import utility.CustomException;
import org.bel.userservice.util.RsaKeyUtil;

@RestController
@RequestMapping("/auth")
public class AuthController {



	@Autowired
	private AuthService authService;

	@Autowired
	private StringRedisTemplate stringRedisTemplate;

	ObjectMapper objectMapper = new ObjectMapper();

	@Autowired
	private UserService userService;

	@Autowired
	private RsaKeyUtil rsaKeyUtil;

	@Value("${max.failed.attempts}")
	private long maxFailedAttempts;

	@Value("${max.failed.attempts.token.duration}")
	private long maxFailedAttemptsDuration;

	@Value("${max.failed.attempts.prefix}")
	private String maxFailedAttemptsPrefix;

	@Value("${authType}")
	private String authType;

	@Value("${hosted.environment}")
	private String hostedEnvironment;

	@GetMapping("/_getPublicKey")
	public ResponseEntity<?> getPublicKey() {
		return ResponseEntity.ok(Map.of("publicKey", rsaKeyUtil.getPublicKeyPem()));
	}

	@PostMapping("/_validateToken")
	public ResponseEntity<?> validateJwtToken(@RequestBody @Valid ValidateTokenReq validateTokenReq) {
		AuthResponseDto response = null;
		if(authType.equals("JWT")) {
			response = authService.validateJwtToken(validateTokenReq.getRequestInfo().getAuthToken());
		} else {
			response = authService.validateNormalToken(validateTokenReq.getRequestInfo().getAuthToken());
		}
		
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	@PostMapping("/_selectTenant")
	public ResponseEntity<String> selectTenant(@RequestBody @Valid UserTenantSelectionAuthDto userTenantSelectionAuthDto) {
		return (ResponseEntity<String>) authService.validateTenantSelectionJWTToken(userTenantSelectionAuthDto);
	}


	@PostMapping("/_authenticate")
	public ResponseEntity<?> authenticateUser(@RequestBody @Valid UserAuthDto userauthdto) {
		String username = userauthdto.getUsername();
		String password = rsaKeyUtil.decrypt(userauthdto.getPassword());
		userauthdto.setPassword(password);
		boolean isValid;
		String captchaText = userauthdto.getCaptchaText();
		String captchaToken = userauthdto.getCaptchaToken();
		//isValid = userService.checkCredentials(username, password, captchaText, captchaToken);
//		if (isValid) {
//			return authService.authenticateResponse(userauthdto, authType);
//		}

		CredentialCheckResult credResult = userService.checkCredentials2(username, password, captchaText, captchaToken);

		if (credResult.isAuthenticated()) {
			//remove the failed attempts info from redis before creating session
			stringRedisTemplate.delete(maxFailedAttemptsPrefix + username);

			AuthResponseDto authResponseDto = (AuthResponseDto) authService.authenticateResponse(userauthdto, authType).getBody();

			if (credResult.getFailedAttemptsBefore() > 0) {
                assert authResponseDto != null;
                authResponseDto.setMessage("Login successful. There were "
						+ credResult.getFailedAttemptsBefore()
						+ " failed attempt(s) before this successful login.");
				authResponseDto.setMessageCode("Authentication successful with some failed attempts");
			}
			assert authResponseDto != null;
			authResponseDto.setHostedEnvironment(hostedEnvironment);
			return ResponseEntity.ok(authResponseDto);
		}
		else {
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String prefix = maxFailedAttemptsPrefix + username;
			String failedAttempts = (String) valueOps.get(prefix);
			if (failedAttempts == null) {
				valueOps.set(prefix, "1", Duration.ofSeconds(maxFailedAttemptsDuration));
			} else {
				try {
					long totalAttempts = Long.parseLong(failedAttempts) + 1;
					String s = objectMapper.writeValueAsString(totalAttempts);
					valueOps.set(prefix, s, Duration.ofSeconds(maxFailedAttemptsDuration));
				} catch (Exception e) {
					throw new CustomException("SERVER_ERROR", "Server Error. Please try again later");
				}
			}
			//throw new CustomException("INVALID_CREDENTIALS", "Please check your credentials and try Again");
			throw new CustomException(credResult.getMessageCode(), credResult.getMessage());
		}
	}

	@PostMapping("/_logout")
	public ResponseEntity<?> logout(@RequestBody @Valid LogoutReq logoutReq) {
		ObjectMapper o = new ObjectMapper();
		try {
			String s = o.writeValueAsString(logoutReq);
			System.out.print("Check input " + s);
		} catch (JsonProcessingException e) {
			throw new RuntimeException(e);
		}

		UserInfo userInfo = logoutReq.getRequestInfo().getUserInfo();
		User user = userInfo.getUserDetails();
		UUID usrId = user.getUuid();
		return new ResponseEntity<>(authService.logout(usrId), HttpStatus.OK);
	}

	@PostMapping("/2FA/_authenticate")
	public ResponseEntity<?> authenticate2FA(@RequestBody @Valid UserAuthDto userauthdto) {
		String username = userauthdto.getUsername();
		String password = rsaKeyUtil.decrypt(userauthdto.getPassword());
		userauthdto.setPassword(password);
		String captchaText = userauthdto.getCaptchaText();
		String captchaToken = userauthdto.getCaptchaToken();
		if (userService.checkCredentials(username, password, captchaText, captchaToken))
			return authService.authenticate2FA(userauthdto);
		else {
			throw new CustomException("INVALID_CREDENTIALS", "Please check your credentials and try Again");
		}

	}

	@PostMapping("/2FA/_verifyOtp")
	public ResponseEntity<?> verifyOtp(@RequestBody OtpRequest otpRequest) {

		return authService.verify2FAOtp(otpRequest);

	}

	/**
	 * This service is responsible for generation of OTP, for general purpose access
	 * to resources before logging in. For Ex: Registration.
	 * 
	 * @param - emailId, mobileNo
	 * @return - tempToken
	 */
	@PostMapping("/common/_getOtp")
	public ResponseEntity<?> commonGetOtp(@RequestBody GetOtp otpDetails) {
		OtpResponse res = userService.getOtpDetails(otpDetails, false);
		return ResponseEntity.ok(res);
	}

	/**
	 * This service is responsible for verification of OTP, for general purpose
	 * access to resources before logging in. For Ex: Registration.
	 * 
	 * @param - tempToken, otpReceivedOnMobile, otpReceivedOnEmail
	 * @return - On successful verification -> SpecialToken + UserDetails if user
	 *         exists. User Details will be empty if user does not exist.
	 */
	@PostMapping("/common/_verifyOtp")
	public ResponseEntity<?> commonVerifyOtp(@RequestBody OtpRequest otpRequest) {
		return userService.verifyOtp(otpRequest);
	}

	/**
	 * This is responsible for resending the email otp by taking token as a input.
	 * 
	 * @param token
	 * @return - After successfully sent it will return msg + msgCode + boolean
	 *         Success
	 */
	@PostMapping("/common/_resendOtp")
	public ResponseEntity<?> resendOtp(@RequestBody Map<String, String> token) {
		OtpResponse response = authService.resendOtp(token);
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	/**
	 * This service is responsible for verification of the token,
	 * 
	 * @param - SpecialToken +
	 * @return - On successful verification
	 */
	@PostMapping("/common/_verifyToken")
	public ResponseEntity<?> commonVerifyOtpToken(@RequestBody OtpRequest otpRequest) {
		return userService.verifyOtp(otpRequest);
	}
	
	/**
	 * This API is responsible for reset the password to the default,
	 * 
	 * @param - Username
	 * @return - UserMessaageDto- contains user details, message, messagecode
	 */
	@PostMapping("/adminResetPassword/reset")
	public ResponseEntity<?> adminResetPassword(@RequestBody AuthUserDto userDto) {
		return new ResponseEntity<>(authService.adminResetPassword(userDto), HttpStatus.OK);
	}
	
	/**
	 * This API is responsible for update the password when the admin has reset it to the default,
	 * 
	 * @param - UpdatePasswordDto- tempToken, newPassword, confirmPassword
	 * @return - Response- success: "true", message, messagecode
	 */
	@PostMapping("/adminResetPassword/update")
	public ResponseEntity<?> passwordUpdate(@RequestBody UpdatePassword updatePassword)  {
		updatePassword.setNewPassword(rsaKeyUtil.decrypt(updatePassword.getNewPassword()));
		updatePassword.setConfirmPassword(rsaKeyUtil.decrypt(updatePassword.getConfirmPassword()));
		return new ResponseEntity<>(authService.passwordUpdate(updatePassword),HttpStatus.OK);
	}

	/**
	 * Change password using password_change_token (from auth response when password_change_required is true).
	 * Request: requestInfo (with userDetails.uuid), password_change_token, old_password, new_password.
	 */
	@PostMapping("/change_password")
	public ResponseEntity<?> changePassword(@RequestBody @Valid ChangePasswordRequestDto request) {
		request.setOldPassword(rsaKeyUtil.decrypt(request.getOldPassword()));
		request.setNewPassword(rsaKeyUtil.decrypt(request.getNewPassword()));
		return new ResponseEntity<>(authService.changePassword(request), HttpStatus.OK);
	}

	/**
	 * Self-service change password for an already-authenticated user.
	 * Request: requestInfo (with userDetails.uuid), old_password, new_password.
	 * Unlike /change_password, no password_change_token is required.
	 */
	@PostMapping("/change_password_self")
	public ResponseEntity<?> changeOwnPassword(@RequestBody @Valid ChangeOwnPasswordRequestDto request) {
		request.setOldPassword(rsaKeyUtil.decrypt(request.getOldPassword()));
		request.setNewPassword(rsaKeyUtil.decrypt(request.getNewPassword()));
		return new ResponseEntity<>(authService.changeOwnPassword(request), HttpStatus.OK);
	}

}
