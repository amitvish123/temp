package org.bel.userservice.service;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.bel.userservice.util.SensitiveDataUtil;

import jakarta.validation.Valid;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.bel.census.employee.util.RoleUtil;
import org.bel.userservice.dto.*;
import org.bel.userservice.dto.ActivateDto;
import org.bel.userservice.dto.OtpRequest;
import org.bel.userservice.dto.OtpResponse;
import org.bel.userservice.dto.RequestInfo;
import org.bel.userservice.dto.UserDto;
import org.bel.userservice.dto.UserInfo;
import org.bel.userservice.dto.UserMessageDto;
import org.bel.userservice.entity.*;
import org.bel.userservice.repository.*;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import utility.*;

@Service
@Slf4j
public class UserService {

	@Value("${max.failed.attempts}")
	private int maxFailedAttempts;

	@Value("${max.failed.attempts.prefix}")
	private String maxFailedAttemptsPrefix;

	@Value("${redis.token.prefix}")
	private String tokenPrefix;

	@Value("${redis.userId.prefix}")
	private String userIdPrefix;

	@Value("${redis.preTenantSelectToken.prefix}")
	private String pretenantselectPrefix;

	@Value("${captcha.enabled}")
	private boolean isCaptchaEnabled;

	@Autowired
	private StringRedisTemplate stringRedisTemplate;

	ObjectMapper objectMapper = new ObjectMapper();

	private ModelMapper modelMapper = new ModelMapper();

	@Value("${otp.length}")
	private int otpLength;

	@Value("${register.token.prefix}")
	private String register_prefix;

	@Value("${jwt.short.expiration.time}")
	private long jwtExpirationTime;

	@Value("${otp.useDefaultOtpForTesting}")
	private boolean defaultOtp;

	@Value("${otp.sendToMobile}")
	private boolean mobileOtpEnabled;

	@Value("${otp.sendToEmail}")
	private boolean emailOtpEnabled;

	@Value("${forgotPassword_v2.otp.getOtp.acceptUsername}")
	private boolean acceptUsername;

	@Value("${forgotPassword_v2.otp.getOtp.acceptPhoneNo}")
	private boolean acceptPhoneNo;

	@Value("${forgotPassword_v2.otp.getOtp.acceptEmail}")
	private boolean acceptEmail;

	@Value("${forgotPassword_v2.otp.getOtp.getOtpOnMobile}")
	private boolean getOtpOnMobile;

	@Value("${forgotPassword_v2.otp.getOtp.getOtpOnEmail}")
	private boolean getOtpOnEmail;

	@Value("${forgotPassword_v2.redis.prefix}")
	private String userDetails_prefix;

	@Value("${otp.default}")
	String otpDefault;

	@Value("${otp.verify.prefix}")
	String otpVerificationPrefix;

	@Value("${sameOtpForMobileAndEmail}")
	private boolean sameOtpEmailAndMobile;

	@Value("${user.create.mobileNo.required}")
	private boolean mobileNoRequired;

	@Value("${pf.filestore.host}")
	private String fileStoreServiceUrl;
	@Value("${filestore.service.module}")
	private String fileServiceModule;

	@Value("${filestore.service.get.module}")
	private String fileStoreGetModule;

	@Value("${captcha.key-prefix}")
	private String captchaKeyPrefix;

	@Value("${auth.defaultPassword}")
	private String defaultPassword;

	@Autowired
	private RoleRepo roleRepo;

	@Autowired
	private AuthService authService;

	@Autowired
	private TenantRepo tenantRepo;

	@Autowired
	private UserRepo userRepo;

	@Autowired
	private User2RoleRepo user2roleRepo;

	@Autowired
	private User2TenantRepo user2tenantRepo;
	
	@Autowired
	private Tenant2RoleMapRepo tenant2roleRepo;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private RestTemplate restTemplate;

	@Autowired
	private CaptchaRepo captchaRepo;
	
	@Value("${activation.userId.type}")
	private String activationParam;
	
	@Value("${activation.token.prefix}")
	private String activationTokenPrefix;
	
	@Value("${page.limit}")
	private int pageLimit;
	
	@Value("${authType}")
	private String authType;
	
	@Autowired
    private CommonUtils commonUtils;

	private static final Logger logger = LoggerFactory.getLogger(UserService.class);

	public String getCaptcha(String captchaToken) {
		try {
			String keyWithPrefix = captchaKeyPrefix + captchaToken; // Use the prefix from application.properties
			String storedCaptcha = stringRedisTemplate.opsForValue().get(keyWithPrefix);
			if (storedCaptcha == null) {
				throw new CustomException("INVALID_TOKEN", "Captcha is expired. Please refresh the captcha image");
			}
			return storedCaptcha;
		} catch (CustomException e) {
			throw new CustomException("GET_CAPTCHA_ERROR", e.getMessage());
		}
	}

	public List<User> getUser(UserSearchDto userSearchDto) {

		try {
			log.info(
					"Fetching users with parameters: uuid={}, firstName={}, middleName={}, lastName={}, phoneNo={}, altPhoneNo={}, emailId={}, username={}, roleIds={}, tenantIds={}, count={}, offset={}, aadhaarNumber={},panNumber={}",
					userSearchDto.getUuid(), userSearchDto.getFirstName(), userSearchDto.getMiddleName(),
					userSearchDto.getLastName(), userSearchDto.getPhoneNo(), userSearchDto.getAltPhoneNo(),
					userSearchDto.getEmailId(), userSearchDto.getUsername(), userSearchDto.getRoleIds(),
					userSearchDto.getTenantIds(), userSearchDto.getCount(), userSearchDto.getOffset(),
					userSearchDto.getAadhaarNumber(),userSearchDto.getPanNumber());

//			List<User> users = userRepo.findByParameters(userSearchDto.getUuid(), userSearchDto.getFirstName(),
//					userSearchDto.getMiddleName(), userSearchDto.getLastName(), userSearchDto.getPhoneNo(),
//					userSearchDto.getAltPhoneNo(), userSearchDto.getEmailId(), userSearchDto.getUsername(),
//					userSearchDto.getRoleIds(), userSearchDto.getTenantIds(),
//					userSearchDto.getRoleIds() != null && !userSearchDto.getRoleIds().isEmpty(),
//					userSearchDto.getTenantIds() != null && !userSearchDto.getTenantIds().isEmpty(),
//					userSearchDto.getCount() != null ? userSearchDto.getCount() : pageLimit,
//					userSearchDto.getOffset() != null ? userSearchDto.getOffset() : 0,
//					userSearchDto.getAadhaarNumber(),userSearchDto.getPanNumber());

			List<User> users = userRepo.findByParameters(
					userSearchDto.getUuid(),
					userSearchDto.getFirstName(),
					userSearchDto.getMiddleName(),
					userSearchDto.getLastName(),
					userSearchDto.getPhoneNo(),
					userSearchDto.getAltPhoneNo(),
					userSearchDto.getEmailId(),
					userSearchDto.getUsername(),
					toPostgresArray(userSearchDto.getRoleIds()),
					toPostgresArray(userSearchDto.getTenantIds()),
					userSearchDto.getRoleIds() != null && !userSearchDto.getRoleIds().isEmpty(),
					userSearchDto.getTenantIds() != null && !userSearchDto.getTenantIds().isEmpty(),
					userSearchDto.getCount() != null ? userSearchDto.getCount() : pageLimit,
					userSearchDto.getOffset() != null ? userSearchDto.getOffset() : 0,
					SensitiveDataUtil.hash(userSearchDto.getAadhaarNumber()),
					SensitiveDataUtil.hash(userSearchDto.getPanNumber())
			);

			log.info("Found {} users", users.size());

			List<User> newUsers = new ArrayList<>();
			for (User u : users) {
				u.setPassword(null);
				newUsers.add(u);
			}

			log.info("Returning list of users without password detail");
			return newUsers;
		} catch (Exception e) {
			log.error("Error while fetching users", e);
			throw e;
		}
	}

	public List<UserSearchResponseDto> getUserWithRoles(UserSearchDto userSearchDto) {
		List<User> users = getUser(userSearchDto);
		List<UserSearchResponseDto> result = new ArrayList<>();
		for (User u : users) {
			UserSearchResponseDto dto = modelMapper.map(u, UserSearchResponseDto.class);
			dto.setPassword(null);
			List<String> roleIds = user2roleRepo.getUserRoles(u.getUuid());
			dto.setRoleIds(roleIds);
			List<String> tenantIds = user2tenantRepo.getUserTenants(u.getUuid());
			dto.setTenantIds(tenantIds);
			dto.setIsLocked(u.getIsLocked());
			result.add(dto);
		}
		return result;
	}

	@Transactional(rollbackFor = Exception.class)
	public UserMessageDto createUser(RegistrationInputDto userDto) {

		// Check if the Username already exists
		if (userRepo.existsByUsername(userDto.getUsername())) {
			log.warn("Username already exists: {}", userDto.getUsername());
			throw new CustomException("Username already exists", "Try with a different username.");
		}
		if (mobileNoRequired) {
			String mobileNO = userDto.getPhoneNo();
			if (mobileNO == null) {
				throw new CustomException("PHONE_NO_REQUIRED", "Phone Number is mandatory. Plz enter");
			}
			if (userRepo.existsByPhoneNo(userDto.getPhoneNo())) {
				log.warn("Phone no already exists: {}", userDto.getUsername());
				throw new CustomException("PHONE_NO_EXISTS", "Phone Number already exists enter new Phone Number");
			}
		}

		// Check if tenant_uuid is present
//	    if (userDto.getTenant_uuid() == null) {
//	        log.warn("Tenant is missing for user: {}", userDto.getUsername());
//	        throw new CustomException("Tenant is missing", "User must be associated with at least 1 tenant.");
//	    }
		User existUser = new User();
		try {
			// Create User
			User user = User.builder().firstName(userDto.getFirstName()).middleName(userDto.getMiddleName())
					.lastName(userDto.getLastName()).phoneNo(userDto.getPhoneNo()).altPhoneNo(userDto.getAltPhoneNo())
					.emailId(userDto.getEmailId()).username(userDto.getUsername())
					.aadhaarNumber(SensitiveDataUtil.hash(userDto.getAadhaarNumber())).panNumber(SensitiveDataUtil.hash(userDto.getPanNumber()))
					.designation(userDto.getDesignation())
					.organisation(userDto.getOrganisation())
					.password(passwordEncoder.encode(userDto.getPassword())).gender(userDto.getGender())
					.city(userDto.getCity()).state(userDto.getState()).zip(userDto.getZip())
					.address1(userDto.getAddress2()).address2(userDto.getAddress2()).picture(userDto.getPicture())
					.userStatusNote(userDto.getUserStatusNote()).isActive(false).auditDetails(Pf_Util.generateAuditDetails(" ", true)).usertype(userDto.getUsertype())
					.attribute2(userDto.getAttribute2()).attribute3(userDto.getAttribute3()).status("REGISTERED")
					.build();

			log.info("Creating user: {}", user.getUsername());

			// Save User
			existUser = userRepo.save(user);

			// Get and Save Role
			Role role = roleRepo.findByName("PF_USER");
			// Role role1 = roleRepo.findById(userDto.getRole_uuid()).orElseThrow(() -> new
			// CustomException("INVALID_INPUT", "Role not found."));
			if (role != null) {
				User2RoleMap user2role = User2RoleMap.builder().user(existUser).role(role).build();
				user2roleRepo.save(user2role);
				existUser.getUser2RoleMap().add(user2role);
				log.info("Assigning role '{}' to user '{}'", role.getName(), existUser.getUsername());
			} else {
				throw new CustomException("INVALID_INPUT", "Failed to map the 'PF_USER' role to the user.");
			}

			// Get and Save Tenant
			Tenant tenant = tenantRepo.findByName("PF_ORG");
			// Tenant tenant1 = tenantRepo.findById(userDto.getTenant_uuid()).orElseThrow(() ->
			// new CustomException("INVALID_INPUT", "Tenant not found."));
			if (tenant != null) {
				User2TenantMap user2tenant = User2TenantMap.builder().user(existUser).tenant(tenant).build();
				user2tenantRepo.save(user2tenant);
				existUser.getUser2TenantMap().add(user2tenant);
				log.info("Assigning tenant '{}' to user '{}'", tenant.getName(), existUser.getUsername());
			} else {
				throw new CustomException("INVALID_INPUT", "Failed to map the 'PF_ORG' tenant to the user.");
			}
			
			// Set auditDetails to null
			stripAuditDetails(existUser);

			log.info("User '{}' created successfully", existUser.getUsername());
			UserMessageDto updateResponse = UserMessageDto.builder().user(existUser).messageCode("CREATED_SUCCESSFULLY")
					.message("User created successfully").build();
			return updateResponse; // Return the created user
		} catch (Exception e) {
			log.error("Error while creating user", e);
			userRepo.delete(existUser);
			throw e;
		}
	}

	public ResponseEntity<?> registerUser(RegistrationInputDto userDto) {
		try {

			if (userRepo.existsByEmailId(userDto.getEmailId())) {
				log.warn("Email id already exists: {}", userDto.getEmailId());
				throw new CustomException("EMAIL_EXISTS", "Email already exists enter new Email id");
				// return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("EMAIL EXISTS");
			} else if (userRepo.existsByPhoneNo(userDto.getPhoneNo())) {
				log.warn("Phone no already exists: {}", userDto.getPhoneNo());
				throw new CustomException("PHONE_NO_EXISTS", "Phone Number already exists enter new Phone Number");
				// return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("PHONENO EXISTS");
			} else if (userRepo.existsByUsername(userDto.getUsername())) {
				log.warn("Username already exists: {}", userDto.getUsername());
				throw new CustomException("USERNAME_EXISTS", "User name already exists enter different user name");
				// return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("USERNAME EXISTS");
			} else {
				String mobileOtp;
				String emailOtp;
				if (defaultOtp) {
					mobileOtp = otpDefault;
					emailOtp = otpDefault;
				} else {
					mobileOtp = RandomStringUtils.randomNumeric(otpLength);
					emailOtp = RandomStringUtils.randomNumeric(otpLength);
				}
				// System.out.println("default OTP "+ mobileOtp + emailOtp);
				String token;
				if (authType.equals("JWT")) {
					token = authService.generateToken(userDto.getUsername());
				}
				token = UUID.randomUUID().toString();
				
				RegistrationResponseDto response;
				response = RegistrationResponseDto.builder().token(token).mobileOtp(mobileOtp).emailOtp(emailOtp)
						.emailOtpVerified(false).mobileOtpVerified(false).userDetails(userDto).build();
				storeOtpandUserDetails(token, response);
				OtpResponse otpResponse = OtpResponse.builder().emailOtpVerified(false).mobileOtpVerified(false)
						.token(token).messageCode("OTP_SENT").message("Otp sent successfully").build();
				return ResponseEntity.ok(otpResponse);
			}

		} catch (CustomException ex) {
			log.error("Caught CustomException: code={}, message={}", ex.getCode(), ex.getMessage());
			// Re-throwing the same exception or you can create a new one if needed
			throw new CustomException("SERVER_ERROR", ex.getMessage());
		} catch (Exception e) {
			e.printStackTrace();
			// Wrap the original exception if needed
			throw new CustomException("SERVER_ERROR", "Server Error. Please try again");
		}
	}

	public ResponseEntity<?> verifyOtp(OtpRequest otpRequest) {
		try {
			OtpResponse otpResponse = new OtpResponse();
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String tempToken = activationTokenPrefix + otpRequest.getToken();
			String s = (String) valueOps.get(tempToken);
			RegistrationResponseDto response = objectMapper.readValue(s, RegistrationResponseDto.class);
			if (response == null) {
				throw new CustomException("INVALID_TOKEN", "Token was invalid or expired");
			}
			RegistrationInputDto userDetails = response.getUserDetails();
//			String newOtpToken = authService.generateToken("VerificationToken");
			if (mobileOtpEnabled && !emailOtpEnabled) {
				if (otpRequest.getMobileOtp() != null) {
					String mobileOtp = otpRequest.getMobileOtp();
					String mobileNoGiven = otpRequest.getPhoneNo();
					if (mobileNoGiven != null) {
						if (!mobileNoGiven.equals(userDetails.getPhoneNo())) {
							throw new CustomException("INVALID_PHONE_NO",
									"Invalid phone no given, plz provide correct phone number");
						}
					}
					if (mobileOtp.equals(response.getMobileOtp())) {
						response.setMobileOtpVerified(true);
//							storeOtpandUserDetails(otpRequest.getToken(),response);
						otpResponse.setMobileOtpVerified(true);
						// createUser(response.getUserDetails());
						// stringRedisTemplate.delete(tempToken);
						// storeOtpVerifyUserDetails(otpRequest.getToken(),response);
					} else {
						log.warn("Invalid Mobile Otp entered");
						throw new CustomException("INVALID_MOBILE_OTP", "Incorrect mobile otp entered");
					}
				}
				// Map<String, Object> res = new HashMap<>();
				// Map<Boolean, String> out = new HashMap<>();
				// out.put(true, otpRequest.getToken());
				// res.put("mobileOtpVerified", out);
//					System.err.println(response);
				otpResponse.setMobileOtpVerified(true);
				otpResponse.setEmailOtpVerified(true);
				otpResponse.setToken(otpRequest.getToken());
				otpResponse.setMessage("Otp verified succesfully");
				otpResponse.setMessageCode("OTP_VERIFIED");
				return ResponseEntity.ok(otpResponse);

			} else if (emailOtpEnabled && !mobileOtpEnabled) {
				if (otpRequest.getEmailOtp() != null) {
					String emailOtp = otpRequest.getEmailOtp();
					String emailGiven = otpRequest.getEmailId();
					if (emailGiven != null) {
						if (!emailGiven.equals(userDetails.getEmailId())) {
							throw new CustomException("INVALID_EMAIL",
									"Invalid Email id given, plz provide correct email id");
						}
					}
					if (emailOtp.equals(response.getEmailOtp())) {
						response.setEmailOtpVerified(true);
						// storeOtpandUserDetails(otpRequest.getToken(),response);
						otpResponse.setEmailOtpVerified(true);
						// createUser(response.getUserDetails());
						// stringRedisTemplate.delete(tempToken);
						// storeOtpVerifyUserDetails(otpRequest.getToken(),response);

					} else {
						log.warn("Invalid Email Otp entered");
						throw new CustomException("INVALID_EMAIL_OTP", "Incorrect email otp entered");
					}

				}
				// Map<String, Object> res = new HashMap<>();
				// Map<Boolean, String> out = new HashMap<>();
				// out.put(true, otpRequest.getToken());
				// res.put("emailOtpVerified", out);
				// return ResponseEntity.ok(res);
				otpResponse.setEmailOtpVerified(true);
				otpResponse.setMobileOtpVerified(true);
				otpResponse.setToken(otpRequest.getToken());
				otpResponse.setMessage("Otp verified succesfully");
				otpResponse.setMessageCode("OTP_VERIFIED");
				return ResponseEntity.ok(otpResponse);

			} else if (emailOtpEnabled && mobileOtpEnabled) {
				String mobileNoGiven = otpRequest.getPhoneNo();
				if (mobileNoGiven != null) {
					if (!mobileNoGiven.equals(userDetails.getPhoneNo())) {
						throw new CustomException("INVALID_PHONE_NO",
								"Invalid phone no given, plz provide correct phone number");
					}
				}
				String emailGiven = otpRequest.getEmailId();
				if (emailGiven != null) {
					if (!emailGiven.equals(userDetails.getEmailId())) {
						throw new CustomException("INVALID_EMAIL",
								"Invalid Email id given, plz provide correct email id");
					}
				}
				if (otpRequest.getMobileOtp() != null) {
					String mobileOtp = otpRequest.getMobileOtp();
					if (mobileOtp.equals(response.getMobileOtp())) {
						response.setMobileOtpVerified(true);
						storeOtpandUserDetails(otpRequest.getToken(), response);
						otpResponse.setMobileOtpVerified(true);
					} else {
						log.warn("Invalid Mobile Otp entered");
						throw new CustomException("INVALID_MOBILE_OTP", "Incorrect mobile otp entered");
					}
				}
				if (otpRequest.getEmailOtp() != null) {
					String emailOtp = otpRequest.getEmailOtp();

					if (emailOtp.equals(response.getEmailOtp())) {
						response.setEmailOtpVerified(true);
						storeOtpandUserDetails(otpRequest.getToken(), response);
						otpResponse.setEmailOtpVerified(true);

					} else {
						log.warn("Invalid Email Otp entered");
						throw new CustomException("INVALID_EMAIL_OTP", "Incorrect email otp entered");
					}

				}
				if (response.isEmailOtpVerified() && response.isMobileOtpVerified()) {
					System.out.println("Both are verified");
					// createUser(response.getUserDetails());
					otpResponse.setMobileOtpVerified(true);
					otpResponse.setEmailOtpVerified(true);
					// stringRedisTemplate.delete(tempToken);
					// storeOtpVerifyUserDetails(otpRequest.getToken(),response);
					otpResponse.setToken(otpRequest.getToken());
					otpResponse.setMessage("Otp verified succesfully");
					otpResponse.setMessageCode("OTP_VERIFIED");

				}
				return ResponseEntity.ok(otpResponse);

			} else {
				throw new CustomException("OTP_NOT_ENABLED", "Both email and mobile otp are disabled");
			}

		} catch (CustomException e) {
			throw e;
		}

		catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("OTP_VERIFICATION_FAILED", "Otp verification failed. Please try again later");
		}

	}

//	public void saveDataToDatabase(RegistrationResponseDto registrationResponseDto){
//		RegistrationInputDto userDto = registrationResponseDto.getUserDetails();
//		if(userDto != null) {
//			User user = User.builder()
//					.firstName(userDto.getFirstName()).middleName(userDto.getMiddleName())
//					.lastName(userDto.getLastName()).phoneNo(userDto.getPhoneNo()).altPhoneNo(userDto.getAltPhoneNo())
//					.emailId(userDto.getEmailId()).username(userDto.getUsername())
//					.password(passwordEncoder.encode(userDto.getPassword())).gender(userDto.getGender())
//					.city(userDto.getCity()).state(userDto.getState()).zip(userDto.getZip()).address1(userDto.getAddress2())
//					.address2(userDto.getAddress2()).picture(userDto.getPicture()).userStatusNote(userDto.getUserStatusNote())
//					.auditDetails(Pf_Util.generateAuditDetails(" ", true)).build();
//
//			log.info("Creating user: {}", user.getUsername());
//
//			// Save User to Database
//			User existUser = userRepo.save(user);
//		}
//
//	}

	private void storeOtpandUserDetails(String token, RegistrationResponseDto userDetails) {
		try {
			String tempTokenKey = activationTokenPrefix + token;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String s = objectMapper.writeValueAsString(userDetails);
			valueOps.set(tempTokenKey, s, Duration.ofSeconds(jwtExpirationTime));
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR", "Server Error. Please try again later");
		}
	}

	@Transactional(rollbackFor = Exception.class)
	public UserMessageDto updateUser(UserResponseDto requestInfoDto) {
		ObjectMapper mapper = new ObjectMapper();

		List<Role> newRoles = requestInfoDto.getSelectedRoleDetails();
		// Check if there are other roles besides "PF_USER"
		boolean hasOtherRoles = newRoles.stream().anyMatch(role -> !role.getName().equals("PF_USER"));
		if (hasOtherRoles) {
			newRoles.removeIf(role -> role.getName().equals("PF_USER"));
		}
		// System.out.println("Roles to remove "+ newRoles.size());

		try {
			User usr = mapper.treeToValue(requestInfoDto.getUserDetails(), User.class);

//	        UserDto usr = requestInfoDto.getUserDto();
			User existingUser = userRepo.findById(usr.getUuid())
					.orElseThrow(() -> new EntityNotFoundException("User not found"));

			boolean flag_del = existingUser.getIsDeleted();

			if (flag_del) {
				log.warn("User '{}' is deleted and cannot be updated", existingUser.getUsername());
				throw new CustomException("INVALID_INPUT", "No Such User Exists");
			} else {
				log.info("Updating user: {}", existingUser.getUsername());

				// Update other user details
				existingUser.setFirstName(usr.getFirstName());
				existingUser.setMiddleName(usr.getMiddleName());
				existingUser.setLastName(usr.getLastName());
				// existingUser.setPhoneNo(usr.getPhoneNo());
				existingUser.setAltPhoneNo(usr.getAltPhoneNo());
				// existingUser.setEmailId(usr.getEmailId());
				// existingUser.setUsername(usr.getUsername());
				existingUser.setStatus(usr.getStatus());
				existingUser.setGender(usr.getGender());
				existingUser.setAddress1(usr.getAddress1());
				existingUser.setAddress2(usr.getAddress2());
				existingUser.setCity(usr.getCity());
				existingUser.setState(usr.getState());
				existingUser.setZip(usr.getZip());
				existingUser.setPicture(usr.getPicture());
				existingUser.setUserStatusNote(usr.getUserStatusNote());

				// Check if the password is updated and encode it
//	            if (!existingUser.getPassword().equals(passwordEncoder.encode(usr.getPassword()))) {
//	                existingUser.setPassword(passwordEncoder.encode(usr.getPassword()));
//	                log.info("Password updated for user '{}'", existingUser.getUsername());
//	            }

				// Update audit details
				existingUser.setAuditDetails(Pf_Util.generateAuditDetails(" ", true));
				// Fetch existing roles
				List<User2RoleMap> existingRoleMaps = existingUser.getUser2RoleMap();

				// Create a set of new role UUIDs for comparison
				Set<String> newRoleIds = newRoles.stream().map(Role::getId).collect(Collectors.toSet());

				// Remove roles that are not in the new role list
				List<User2RoleMap> rolesToRemove = existingRoleMaps.stream()
						.filter(urm -> !newRoleIds.contains(urm.getRole().getId())).collect(Collectors.toList());

				// Remove the roles from the user and the repository
				for (User2RoleMap roleToRemove : rolesToRemove) {
					existingUser.getUser2RoleMap().remove(roleToRemove);
					user2roleRepo.delete(roleToRemove);
				}

				// Map existing roles for easy lookup
				Map<String, User2RoleMap> existingRoleMap = existingRoleMaps.stream()
						.collect(Collectors.toMap(urm -> urm.getRole().getId(), Function.identity()));

				// Add or update roles
				for (Role newRole : newRoles) {
					User2RoleMap user2RoleMap = existingRoleMap.get(newRole.getId());
					if (user2RoleMap != null) {
						// Update existing role mapping if necessary
						// Update fields of user2RoleMap if necessary
					} else {
						// Add new role mapping
						user2RoleMap = User2RoleMap.builder().user(existingUser).role(newRole).build();
						existingRoleMaps.add(user2RoleMap);
					}
				}
				// Handle roles if roles list is empty by assigning default role
				if (newRoles == null || newRoles.isEmpty()) {
					Role role = roleRepo.findByName("PF_USER");
					User2RoleMap user2role = User2RoleMap.builder().user(existingUser).role(role).build();
					existingRoleMaps.add(user2role);

				}

				// Tenant Updation
				List<Tenant> newTenants = requestInfoDto.getSelectedTenantDetails();
				// Check if there are other tenants besides "PF_ORG"
				boolean hasOtherTenants = newTenants.stream().anyMatch(tenant -> !tenant.getName().equals("PF_ORG"));

				if (hasOtherTenants) {
					newTenants.removeIf(tenant -> tenant.getName().equals("PF_ORG"));
				}
				List<User2TenantMap> existingTenantMaps = existingUser.getUser2TenantMap();

				// Create a set of new tenant UUIDs for comparison
				Set<String> newTenantIds = newTenants.stream().map(Tenant::getId).collect(Collectors.toSet());

				// Remove tenants that are not in the new tenant list
				List<User2TenantMap> tenantsToRemove = existingTenantMaps.stream()
						.filter(uom -> !newTenantIds.contains(uom.getTenant().getId()))
						.collect(Collectors.toList());

				// Remove the tenants from the user and the repository
				for (User2TenantMap tenantToRemove : tenantsToRemove) {
					existingUser.getUser2TenantMap().remove(tenantToRemove);
					user2tenantRepo.delete(tenantToRemove);
				}

				// Map existing tenants
				Map<String, User2TenantMap> existingTenantMap = existingTenantMaps.stream()
						.collect(Collectors.toMap(uom -> uom.getTenant().getId(), Function.identity()));

				// Add or update tenants
				for (Tenant newTenant : newTenants) {
					User2TenantMap user2TenantMap = existingTenantMap.get(newTenant.getId());
					if (user2TenantMap != null) {
						// Update existing tenant mapping if necessary
						// Update fields of user2TenantMap if necessary
					} else {
						// Add new tenant mapping
						user2TenantMap = User2TenantMap.builder().user(existingUser).tenant(newTenant).build();
						existingTenantMaps.add(user2TenantMap);
					}
				}

				// Handle Tenant if tenants list is empty by assigning default tenant
				if (newTenants == null || newTenants.isEmpty()) {

					Tenant tenant = tenantRepo.findByName("PF_ORG");
					User2TenantMap user2tenant = User2TenantMap.builder().user(existingUser).tenant(tenant).build();
					existingTenantMaps.add(user2tenant);

				}

				// Remove the Tenant from user association if they do not have any roles
				List<Tenant> tenantsList = tenantRepo.findTenantsWithoutRoles();

				if (tenantsList != null && !tenantsList.isEmpty()) {
					Set<String> tenantUuidsWithoutRoles = tenantsList.stream().map(Tenant::getId)
							.collect(Collectors.toSet());
					List<User2TenantMap> existingTenantMapings = existingUser.getUser2TenantMap();

					// Identify and collect the mappings to remove
					List<User2TenantMap> tenantsToRemoval = existingTenantMapings.stream()
							.filter(uom -> tenantUuidsWithoutRoles.contains(uom.getTenant().getId()))
							.collect(Collectors.toList());

					// Remove the identified mappings from the user and the repository
					for (User2TenantMap tenantToRemove : tenantsToRemoval) {
						existingUser.getUser2TenantMap().remove(tenantToRemove);
						user2tenantRepo.delete(tenantToRemove);
					}

				}

			}

			// Save the updated user
			User savedUser = userRepo.save(existingUser);
			stripAuditDetails(savedUser);  //Set auditDetails to null
			
			log.info("User '{}' updated successfully", savedUser.getUsername());
			UserMessageDto updateResponse = UserMessageDto.builder().user(savedUser).messageCode("UPDATED_SUCCESSFULLY")
					.message("User was updated successfully").build();
			return updateResponse;
		} catch (Exception e) {
			log.error("Error while updating user", e);
			throw new CustomException("UPDATION_ERROR", "Error in updating");

		}

	}

	public ResponseEntity<?> deleteUser(RequestInfo requestInfo) {

		try {
			UserInfo userInfo = requestInfo.getUserInfo();
			User user = userInfo.getUserDetails();
			UUID user_uuid = user.getUuid();
			User existingUser = userRepo.findByUuid(user_uuid);

			if (existingUser == null) {
				log.warn("User not found with UUID: {}", user_uuid);
				throw new CustomException("INVALID INPUT", "User not found");
			}

			log.info("Deleting user: {}", existingUser.getUsername());

			// Mark the user as deleted (soft delete)
			existingUser.setIsDeleted(true);
			existingUser.setStatus("INACTIVE");
			existingUser.setDeletedAt(LocalDateTime.now());
			userRepo.save(existingUser);

			MessageResponseDto messageResponseDto = MessageResponseDto.builder().success(true)
					.messageCode("DELETED_SUCCESSFULLY").message("User was deleted successfully").build();

			log.info("User '{}' deleted successfully", existingUser.getUsername());
			return new ResponseEntity<>(messageResponseDto, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error while deleting user", e);
			throw e;
		}
	}

	private boolean validateCaptcha(String captchaText, String captchaToken) {

		if (captchaToken == null) {
			throw new CustomException("GET_CAPTCHA_ERROR",
					"Please disable CAPTCHA in configurations or enter CAPTCHA text");
		}
		String storedCaptcha = captchaRepo.getCaptcha(captchaToken);
		if (storedCaptcha == null || !storedCaptcha.equals(captchaText)) {
			log.warn("CAPTCHA validation failed for token: {}", captchaToken);
			throw new CustomException("captcha_Error", "Please enter the correct CAPTCHA");
		}

		// CAPTCHA is valid; remove it from Redis so it cannot be reused
		captchaRepo.deleteCaptcha(captchaToken);
		log.info("CAPTCHA validated and removed for token: {}", captchaToken);

		return true; // CAPTCHA is valid
	}

	public boolean checkCredentials(String username, String password, String captchaText, String captchaToken) {
		try {
			if (isCaptchaEnabled && captchaText != null && !captchaText.trim().isEmpty() && captchaToken != null
					&& !captchaToken.trim().isEmpty()) {
				boolean isCaptchaValid = validateCaptcha(captchaText, captchaToken);
				if (!isCaptchaValid) {
					log.warn("Invalid CAPTCHA for '{}'", username);
					log.info("Authentication failed for '{}'", username);
					throw new CustomException("captcha_Error", "Please Enter the correct captcha");
				}
			}
			User user = userRepo.findByUsername(username);
			if (user == null) {
				log.warn("User not found with username: {}", username);
				log.info("Authentication failed for '{}'", username);
				return false;
			}

			if (user.getIsLocked() == true){
				log.warn("User '{}' is locked", username);
				log.info("Authentication failed for '{}'", username);
				return false;
			}

			if (user.getIsDeleted()) {
				log.warn("User '{}' is deleted and cannot be authenticated", username);
				log.info("Authentication failed for '{}'", username);
				return false;
			}

	        if (user.getFailedAttempts() >= maxFailedAttempts) {
	        	//user.setStatus("INACTIVE");
				user.setIsLocked(true);
				userRepo.save(user);
	            log.warn("User '{}' has exceeded maximum failed attempts and is locked", username);
	            log.info("Authentication unsuccessful for '{}'", username);
	            return false;
	        }

			boolean isAuthenticated = passwordEncoder.matches(password, user.getPassword());

			if (isAuthenticated) {
				user.setFailedAttempts(0);// Reset failed attempts on successful login
				userRepo.save(user);
				log.info("Authentication successful for '{}'", username);
				return true;
			} else {
				user.setFailedAttempts(user.getFailedAttempts() + 1);
				userRepo.save(user);
				log.info("Authentication failed for '{}'", username);
				return false;
			}
		} catch (Exception e) {
			log.error("Error during authentication", e);
			throw e;
		}
	}

	public CredentialCheckResult checkCredentials2(String username, String password,
												  String captchaText, String captchaToken) {
		try {
			// ── Captcha check ──────────────────────────────────────────────────
			if (isCaptchaEnabled
					&& captchaText != null && !captchaText.trim().isEmpty()
					&& captchaToken != null && !captchaToken.trim().isEmpty()) {

				boolean isCaptchaValid = validateCaptcha(captchaText, captchaToken);
				if (!isCaptchaValid) {
					log.warn("Invalid CAPTCHA for '{}'", username);
					throw new CustomException("CAPTCHA_ERROR", "Please enter the correct captcha.");
				}
			}

			// ── User existence check ───────────────────────────────────────────
			User user = userRepo.findByUsername(username);
			if (user == null) {
				log.warn("User not found: {}", username);
				return CredentialCheckResult.builder()
						.authenticated(false)
						.messageCode("USER_NOT_FOUND")
						.message("Invalid username or password.")
						.build();
			}

			// ── Deleted check ──────────────────────────────────────────────────
			if (Boolean.TRUE.equals(user.getIsDeleted())) {
				log.warn("Deleted user '{}' attempted login", username);
				return CredentialCheckResult.builder()
						.authenticated(false)
						.messageCode("USER_DELETED")
						.message("This account has been removed. Please contact support.")
						.build();
			}

			// ── Already-locked check ───────────────────────────────────────────
			if (Boolean.TRUE.equals(user.getIsLocked())) {
				log.warn("Locked user '{}' attempted login", username);
				return CredentialCheckResult.builder()
						.authenticated(false)
						.locked(true)
						.messageCode("ACCOUNT_LOCKED")
						.message("Your account is locked due to too many failed attempts. "
								+ "Please contact your administrator.")
						.build();
			}

			int currentFailed   = user.getFailedAttempts() == 0 ? 0 : user.getFailedAttempts();
			int remaining       = maxFailedAttempts - currentFailed;  // attempts left before lock

			// ── Exceeded-attempts check (locks account now) ────────────────────
			if (currentFailed >= maxFailedAttempts) {
				user.setIsLocked(true);
				userRepo.save(user);
				log.warn("User '{}' exceeded max failed attempts and is now locked", username);
				return CredentialCheckResult.builder()
						.authenticated(false)
						.locked(true)
						.messageCode("ACCOUNT_LOCKED")
						.message("Your account has been locked after " + currentFailed
								+ " failed attempts. Please contact your administrator.")
						.build();
			}

			// ── Password check ─────────────────────────────────────────────────
			boolean isAuthenticated = passwordEncoder.matches(password, user.getPassword());

			if (isAuthenticated) {
				int failedBeforeThisLogin = currentFailed;  // snapshot before reset
				user.setFailedAttempts(0);
				userRepo.save(user);
				log.info("Authentication successful for '{}'", username);

				String message = (failedBeforeThisLogin > 0)
						? "Login successful. Note: there were " + failedBeforeThisLogin
						+ " failed attempt(s) before this successful login."
						: "Login successful.";

				return CredentialCheckResult.builder()
						.authenticated(true)
						.failedAttemptsBefore(failedBeforeThisLogin)
						.messageCode("AUTHENTICATION_SUCCESSFUL")
						.message(message)
						.build();

			} else {
				int newFailed      = currentFailed + 1;
				int newRemaining   = maxFailedAttempts - newFailed;

				user.setFailedAttempts(newFailed);

				// Lock immediately if limit now reached
				if (newFailed >= maxFailedAttempts) {
					user.setIsLocked(true);
					userRepo.save(user);
					log.warn("User '{}' locked after {} failed attempts", username, newFailed);
					return CredentialCheckResult.builder()
							.authenticated(false)
							.locked(true)
							.messageCode("ACCOUNT_LOCKED")
							.message("Invalid password. Your account is now locked after "
									+ newFailed + " failed attempts. Contact your administrator.")
							.build();
				}

				userRepo.save(user);
				log.info("Failed attempt {} of {} for '{}'", newFailed, maxFailedAttempts, username);
				return CredentialCheckResult.builder()
						.authenticated(false)
						.messageCode("INVALID_CREDENTIALS")
						.message("Invalid password. You have " + newRemaining
								+ " attempt(s) remaining before your account is locked.")
						.remainingAttempts(newRemaining)
						.build();
			}

		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			log.error("Unexpected error during credential check for '{}'", username, e);
			throw new CustomException("SERVER_ERROR", "Authentication error. Please try again.");
		}
	}

	public OtpResponse updatePassword(GetOtp otpDetails) {
		try {
			String email = otpDetails.getEmailId();
			String mobileNo = otpDetails.getPhoneNo();
			User userDetails = userRepo.findByEmailId(email);
			String token = authService.generateToken("TOKEN");
			RegistrationInputDto registerDetails = new RegistrationInputDto();
			if (userDetails != null) {
				if (mobileOtpEnabled && emailOtpEnabled) {
					if (!mobileNo.equals(userDetails.getPhoneNo())) {
						throw new CustomException("DIFFERENT_PHONE_NO",
								"This user have different phone no for the given email id");
					}

				}
				BeanUtils.copyProperties(userDetails, registerDetails);
				registerDetails.setUser_uuid(userDetails.getUuid());
				registerDetails.setTenantDetails(tenantRepo.getTenantsByUuid(userDetails.getUuid()));
				registerDetails.setRoleDetails(roleRepo.getRolesByUuid(userDetails.getUuid()));
				String mobileOtp;
				String emailOtp;
				if (defaultOtp) {
					mobileOtp = otpDefault;
					emailOtp = otpDefault;
					if (sameOtpEmailAndMobile && mobileOtpEnabled && emailOtpEnabled) {
						emailOtp = mobileOtp;
					}
				} else {
					mobileOtp = RandomStringUtils.randomNumeric(otpLength);
					emailOtp = RandomStringUtils.randomNumeric(otpLength);
					if (sameOtpEmailAndMobile && mobileOtpEnabled && emailOtpEnabled) {
						emailOtp = mobileOtp;
					}
				}
				RegistrationResponseDto response;
				response = RegistrationResponseDto.builder().token(token).mobileOtp(mobileOtp).emailOtp(emailOtp)
						.emailOtpVerified(false).mobileOtpVerified(false).userDetails(registerDetails).build();
				storeOtpandUserDetails(token, response);
				OtpResponse otpResponse = OtpResponse.builder().emailOtpVerified(false).mobileOtpVerified(false)
						.token(token).messageCode("OTP_SENT").message("Otp sent successfully").build();
				return otpResponse;

			} else {
				throw new CustomException("USER_NOT_EXISTS", "User not exists for the given email id");
			}

		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("OTP_ERROR", "Error in generating otp.");
		}

	}

//	private void storeFtenantetOtpandUserDetails(String token, FtenantotPassword userDetails) {
//		try {
//			String tempTokenKey = register_prefix + token;
//			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
//			String s = objectMapper.writeValueAsString(userDetails);
//			valueOps.set(tempTokenKey, s, Duration.ofSeconds(jwtExpirationTime));
//		} catch (Exception e) {
//			e.printStackTrace();
//			throw new CustomException("SERVER_ERROR", "Server Error. Please try again later");
//		}
//
//	}

	public OtpResponse getOtpDetails(GetOtp otpDetails, Boolean throwExceptionIfUserNotFound) {
		try {
			String email = otpDetails.getEmailId();
			String mobileNo = otpDetails.getPhoneNo();
			String userName = otpDetails.getUsername();
			String mobileOtp = null;
			String emailOtp = null;
			String token = authService.generateToken("TOKEN");
			RegistrationInputDto registerDetails = new RegistrationInputDto();
			AuthUserDto authUserDto = new AuthUserDto();
			User userDetails = null;
			if (mobileOtpEnabled && !emailOtpEnabled) {
				if (defaultOtp) {
					mobileOtp = otpDefault;

				} else {
					mobileOtp = RandomStringUtils.randomNumeric(otpLength);
				}
				if (mobileNo != null) {
					userDetails = userRepo.findByPhoneNo(mobileNo);
				} else if (email != null) {
					userDetails = userRepo.findByEmailId(email);
				} else if (userName != null) {
					userDetails = userRepo.findByUsername(userName);
				}
				if (userDetails == null && throwExceptionIfUserNotFound) {
					throw new CustomException("INVALID INPUT", "User not found.");
				}
			}

			if (!mobileOtpEnabled && emailOtpEnabled) {
				if (defaultOtp) {
					mobileOtp = otpDefault;
					emailOtp = otpDefault;
				} else {
					mobileOtp = RandomStringUtils.randomNumeric(otpLength);
					emailOtp = RandomStringUtils.randomNumeric(otpLength);

				}
				if (email != null) {
					userDetails = userRepo.findByEmailId(email);
				} else if (mobileNo != null) {
					userDetails = userRepo.findByPhoneNo(mobileNo);
				} else if (userName != null) {
					userDetails = userRepo.findByUsername(userName);
				}
				if (userDetails == null && throwExceptionIfUserNotFound) {
					throw new CustomException("INVALID INPUT", "User not found.");
				}
			}

			if (mobileOtpEnabled && emailOtpEnabled) {
				if (defaultOtp) {
					mobileOtp = otpDefault;
					emailOtp = otpDefault;
					if (sameOtpEmailAndMobile) {
						mobileOtp = emailOtp;
					}
				} else {
					mobileOtp = RandomStringUtils.randomNumeric(otpLength);
					emailOtp = RandomStringUtils.randomNumeric(otpLength);
					if (sameOtpEmailAndMobile) {
						mobileOtp = emailOtp;
					}
				}
				if (email != null) {
					userDetails = userRepo.findByEmailId(email);
				} else if (mobileNo != null) {
					userDetails = userRepo.findByPhoneNo(mobileNo);
				} else if (userName != null) {
					userDetails = userRepo.findByUsername(userName);
				}
//			userDetails = userRepo.findByEmailId(email);
				if (userDetails == null && throwExceptionIfUserNotFound) {
					throw new CustomException("INVALID INPUT", "User not found.");
				}
			}

			// User userDetails = userRepo.findByEmailId(email);
			if (userDetails != null) {
//			if(mobileOtpEnabled && emailOtpEnabled){
//				if(!mobileNo.equals(userDetails.getPhoneNo())){
//					throw new CustomException("DIFFERENT_PHONE_NO", "This user have different phone no for the given email id");
//				}
//			}

				BeanUtils.copyProperties(userDetails, authUserDto);
			} else {
				authUserDto.setEmailId(email);
				authUserDto.setPhoneNo(mobileNo);
			}
			BeanUtils.copyProperties(authUserDto, registerDetails);
			RegistrationResponseDto response;
			response = RegistrationResponseDto.builder().token(token).mobileOtp(mobileOtp).emailOtp(emailOtp)
					.emailOtpVerified(false).mobileOtpVerified(false).userDetails(registerDetails).build();
			storeOtpandUserDetails(token, response);
			System.err.println(response);
			OtpResponse otpResponse = OtpResponse.builder().emailOtpVerified(false).mobileOtpVerified(false)
					.token(token).messageCode("OTP_SENT").message("Otp sent successfully").build();
			return otpResponse;
		} catch (CustomException ex) {
			throw new CustomException("CAPTCHA_ERROR", ex.getMessage());
		}
	}

//	private void storeOtpVerifyUserDetails(String token, RegistrationResponseDto userDetails)
//			throws JsonProcessingException {
//		try {
//			String tempTokenKey = otpVerificationPrefix + token;
//			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
//			String s = objectMapper.writeValueAsString(userDetails);
//			valueOps.set(tempTokenKey, s, Duration.ofSeconds(jwtExpirationTime));
//		} catch (Exception e) {
//			e.printStackTrace();
//			throw new CustomException("SERVER_ERROR", "Server Error. Please try again later");
//		}
//	}

	public ResponseGetOtpV2 getOtpV2(GetOtp getOtp) {

		try {

			if (getOtp.getEmailId() == null && getOtp.getPhoneNo() == null && getOtp.getUsername() == null) {
				throw new CustomException("INVALID_INPUT", "Invalid input");
			}

			if (acceptEmail == true) {

				if (getOtp.getEmailId() == null) {
					throw new CustomException("INVALID_INPUT", "Email is required");
				}
				if (getOtp.getPhoneNo() != null) {
					throw new CustomException("INVALID_INPUT", "Phone No is not accepted");
				}
				if (getOtp.getUsername() != null) {
					throw new CustomException("INVALID_INPUT", "Username is not accepted");
				}

			} else if (acceptPhoneNo == true) {

				if (getOtp.getPhoneNo() == null) {
					throw new CustomException("INVALID_INPUT", "Phone No is required");
				}
				if (getOtp.getEmailId() != null) {
					throw new CustomException("INVALID_INPUT", "Email is not accepted");
				}
				if (getOtp.getUsername() != null) {
					throw new CustomException("INVALID_INPUT", "Username is not accepted");
				}

			} else if (acceptUsername == true) {

				if (getOtp.getUsername() == null) {
					throw new CustomException("INVALID_INPUT", "Username is required");
				}
				if (getOtp.getPhoneNo() != null) {
					throw new CustomException("INVALID_INPUT", "Phone No is not accepted");
				}
				if (getOtp.getEmailId() != null) {
					throw new CustomException("INVALID_INPUT", "Email is not accepted");
				}

			}

			OtpResponse otpResponse = getOtpDetails(getOtp, true);

			ResponseGetOtpV2 responseGetOtpV2 = new ResponseGetOtpV2();

			if (otpResponse != null) {
				responseGetOtpV2.setToken(otpResponse.getToken());
				responseGetOtpV2.setMessage(otpResponse.getMessage());
				responseGetOtpV2.setMessageCode(otpResponse.getMessageCode());

				storeOtpVerificationUser(otpResponse.getToken(), getOtp);

				return responseGetOtpV2;
			} else {
				throw new CustomException("SERVER_ERROR", "Failed to sent OTP");
			}

		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw new CustomException("SERVER_ERROR", "Server error occured while creation. please try again");

		}

	}

	public ResponseVerifyOtpV2 verifyOtpV2(VerifyOtp2 verifyOtp2) {
		try {

			OtpRequest otpRequest = new OtpRequest();

			if (getOtpOnEmail == true) {
				otpRequest.setEmailOtp(verifyOtp2.getOtp());
			}
			if (getOtpOnMobile == true) {
				otpRequest.setMobileOtp(verifyOtp2.getOtp());
			}

			otpRequest.setToken(verifyOtp2.getToken());

			ResponseVerifyOtpV2 responseVerifyOtpV2 = new ResponseVerifyOtpV2();

			ResponseEntity<?> otpVerificationResponse = verifyOtp(otpRequest);

			ObjectMapper objectMapper = new ObjectMapper();
			OtpResponse otpResponse = objectMapper.convertValue(otpVerificationResponse.getBody(), OtpResponse.class);

//            System.err.println(otpResponse);
			if (otpVerificationResponse.getStatusCode() == HttpStatus.OK) {

				responseVerifyOtpV2.setMessage(otpResponse.getMessage());
				responseVerifyOtpV2.setMessageCode(otpResponse.getMessageCode());

				storeOtpVerificationResponse(otpResponse);

				return responseVerifyOtpV2;

			} else {

				throw new CustomException("INVALID_INPUT", "Otp verification failed");
			}

		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw new CustomException("SERVER_ERROR", "Server error occured while creation. please try again");

		}
	}

	public ResponseUpdatePasswordV2 updatePasswordV2(UpdatePassword updatePassword) {
		try {
			String newpasswod = updatePassword.getNewPassword();
			String confirmNewpasswod = updatePassword.getConfirmPassword();
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String tempTokenKey = userDetails_prefix + updatePassword.getToken();

			String s = (String) valueOps.get(tempTokenKey);

			if (s == null || s.isEmpty()) {
				throw new CustomException("INVALID_TOKEN", "Token was invalid or expired");
			}

			OtpVerificationDetails response = objectMapper.readValue(s, OtpVerificationDetails.class);

			if (!newpasswod.equals(confirmNewpasswod)) {
				throw new CustomException("INVALID_PASSWORD", "Entered Password Not Matched");
			}

			if (response.isEmailOtpVerified() == true || response.isMobileOtpVerified() == true) {

				User user = new User();

				if (response.getGetOtp().getEmailId() != null) {
					user = userRepo.findByEmailId(response.getGetOtp().getEmailId());
				} else if (response.getGetOtp().getPhoneNo() != null) {
					user = userRepo.findByPhoneNo(response.getGetOtp().getPhoneNo());
				} else if (response.getGetOtp().getUsername() != null) {
					user = userRepo.findByUsername(response.getGetOtp().getUsername());
				}
				String updatedPassword = passwordEncoder.encode(newpasswod);
				user.setPassword(updatedPassword);
                user.setStatus("REGISTERED");
				userRepo.save(user);
				stringRedisTemplate.delete(tempTokenKey);
				ResponseUpdatePasswordV2 responseDto = ResponseUpdatePasswordV2.builder().success(true)
						.message("Password Updated Successfully").messageCode("PASSWORD_UPDATED").build();
				return responseDto;

			}

			else {
				throw new CustomException("INVALID_INPUT", "Password updation failed");
			}

		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw new CustomException("SERVER_ERROR", "Server error occured while creation. please try again");

		}
	}

	public void storeOtpVerificationUser(String token, GetOtp getOtp) {
		try {
			String tempTokenKey = userDetails_prefix + token;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String s = objectMapper.writeValueAsString(getOtp);
			valueOps.set(tempTokenKey, s, Duration.ofSeconds(jwtExpirationTime));
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR", "Server Error. Please try again later");
		}
	}

	public void storeOtpVerificationResponse(OtpResponse otpResponse) {
		try {

			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();

			OtpVerificationDetails otpVerificationDetails = new OtpVerificationDetails();

			String tempTokenKey = userDetails_prefix + otpResponse.getToken();

			String s1 = (String) valueOps.get(tempTokenKey);

			GetOtp response1 = objectMapper.readValue(s1, GetOtp.class);

			otpVerificationDetails.setGetOtp(response1);
			otpVerificationDetails.setEmailOtpVerified(otpResponse.isEmailOtpVerified());
			otpVerificationDetails.setMobileOtpVerified(otpResponse.isMobileOtpVerified());
			otpVerificationDetails.setToken(otpResponse.getToken());
			otpVerificationDetails.setMessage(otpResponse.getMessage());
			otpVerificationDetails.setMessageCode(otpResponse.getMessageCode());

			String s = objectMapper.writeValueAsString(otpVerificationDetails);
			valueOps.set(tempTokenKey, s, Duration.ofSeconds(jwtExpirationTime));

		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR", "Server Error. Please try again later");
		}
	}

	public MessageResponseDto updateForgotPassword(ForgotPassword otpDetails) {
		try {
			String otp = otpDetails.getOtp();
			String newpasswod = otpDetails.getPassword();
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String tempToken = activationTokenPrefix + otpDetails.getToken();
			String s = (String) valueOps.get(tempToken);
			RegistrationResponseDto response = objectMapper.readValue(s, RegistrationResponseDto.class);
			if (response == null) {
				throw new CustomException("INVALID_TOKEN", "Token was invalid or expired");
			}
			String storedOtp = response.getEmailOtp();
			if (otp.equals(storedOtp)) {
				RegistrationInputDto userDetails = response.getUserDetails();
				User user = userRepo.findByEmailId(userDetails.getEmailId());
				String updatedPassword = passwordEncoder.encode(newpasswod);
				user.setPassword(updatedPassword);
				userRepo.save(user);
				MessageResponseDto responseDto = MessageResponseDto.builder().success(true)
						.message("Password Updated Successfully").messageCode("PASSWORD_UPDATED").build();
				return responseDto;

			} else {
				throw new CustomException("INVALID_OTP", "Invalid otp entered. Plz try again");
			}
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("UPDATION_ERROR", "Error in updating password");
		}

	}

	public void changeProfileImage(MultipartFile updatedImage, String token, String userUUID) throws IOException {
		try {
			String url = fileStoreServiceUrl + fileServiceModule;
			HttpHeaders headers = new HttpHeaders();
			headers.set("Authorization", token);
			headers.setContentType(MediaType.MULTIPART_FORM_DATA);
			MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
			body.add("file", new ByteArrayResource(updatedImage.getBytes()) {
				@Override
				public String getFilename() {
					return updatedImage.getOriginalFilename();
				}
			});
			HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
			ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
			ObjectMapper objectMapper = new ObjectMapper();
			JsonNode rootNode = objectMapper.readTree(response.getBody());
			String filestoreId = rootNode.get("filestore_id").asText();

			User user = userRepo.findByUuid(UUID.fromString(userUUID));

			if (user != null) {
				user.setPicture(filestoreId);
				userRepo.save(user);
			} else {
				throw new CustomException("INVALID_DATA", "User Data not found");
			}
		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR", "Server Error. Please try again later");
		}

	}
	
	public OtpResponse activateUser(ActivateDto userDto) {
		try {
			// Validation for required fields based on activation parameter
			String token = "";
			User existingUser = null;
			RegistrationInputDto userDetails = RegistrationInputDto.builder().password(userDto.getPassword()).build();
			
			if(activationParam.contentEquals("EMAIL")) {
				if(userDto.getEmailId() == null) {
					throw new CustomException("REQUIRED_FIELD", "Provide the Email ID.");
				}
				existingUser = userRepo.findByEmailId(userDto.getEmailId());
				
				if(existingUser == null) {
					throw new CustomException("EMAIL_NOT_FOUND", "Provide correct Email Id.");
				}
//				token = authService.generateToken(userDto.getEmailId());
				token = UUID.randomUUID().toString();
				userDetails.setEmailId(userDto.getEmailId());
			}
			
			if(activationParam.contentEquals("PHNO")) {
				if(userDto.getPhoneNo() == null) {
					throw new CustomException("REQUIRED_FIELD", "Provide the Phone no.");
				}
				existingUser = userRepo.findByPhoneNo(userDto.getPhoneNo());
				
				if(existingUser == null) {
					throw new CustomException("PH_NO_NOT_FOUND", "Provide correct Phone no.");
				}
//				token = authService.generateToken(userDto.getPhoneNo());
				token = UUID.randomUUID().toString();
				userDetails.setPhoneNo(userDto.getPhoneNo());
			}
			
			if(activationParam.contentEquals("USERNAME")) {
				if(userDto.getUsername() == null) {
					throw new CustomException("REQUIRED_FIELD", "Provide the username.");
				}
				existingUser = userRepo.findByUsername(userDto.getUsername());
				
				if(existingUser == null) {
					throw new CustomException("USERNAME_NOT_FOUND", "Provide correct Username.");
				}
//				token = authService.generateToken(userDto.getUsername());
				token = UUID.randomUUID().toString();
				userDetails.setUsername(userDto.getUsername());
			}

			// Generate OTPs
			String mobileOtp = defaultOtp ? otpDefault : RandomStringUtils.randomNumeric(otpLength);
			String emailOtp = defaultOtp ? otpDefault : RandomStringUtils.randomNumeric(otpLength);
			
			RegistrationResponseDto response = RegistrationResponseDto.builder().token(token).mobileOtp(mobileOtp)
					.emailOtp(emailOtp).emailOtpVerified(false).mobileOtpVerified(false).userDetails(userDetails).build();
			
			System.out.println(response);

			// Store OTP and user details
			storeOtpandUserDetails(token, response);
			
			OtpResponse otpResponse = OtpResponse.builder().emailOtpVerified(false).mobileOtpVerified(false)
					.token(token).messageCode("OTP_SENT").message("OTP sent successfully").build();

			return otpResponse;

		} catch (CustomException ex) {
			log.error("Caught CustomException: code={}, message={}", ex.getCode(), ex.getMessage());
			throw ex; // Re-throwing the exception
		} catch (Exception e) {
			log.error("Unexpected error occurred", e);
			throw new RuntimeException("An unexpected error occurred.", e); // Wrapping the exception
		}
	}

	public OtpResponse activateVerifyOtp(OtpRequest otpRequest) {
		try {
			OtpResponse otpResponse = new OtpResponse();
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String tempToken = activationTokenPrefix + otpRequest.getToken();
			String storedData = valueOps.get(tempToken);

			if (storedData == null) {
				throw new CustomException("INVALID_TOKEN", "Token was invalid or expired");
			}

			RegistrationResponseDto response = objectMapper.readValue(storedData, RegistrationResponseDto.class);
			RegistrationInputDto userDetails = response.getUserDetails();

			User existingUser = findExistingUser(userDetails);
			if (existingUser == null) {
				throw new CustomException("USER_NOT_FOUND", "User not found with the provided details");
			}

			existingUser.setPassword(passwordEncoder.encode(userDetails.getPassword()));
			existingUser.setIsActive(true);

			// Email OTP enabled and Mobile OTP disabled
			if (emailOtpEnabled && !mobileOtpEnabled) {
				if (otpRequest.getEmailOtp() == null || otpRequest.getEmailOtp().isEmpty()) {
					throw new CustomException("REQUIRED_FIELD", "Email Otp is required");
				}
				if (otpRequest.getEmailOtp() != null && otpRequest.getEmailOtp().equals(response.getEmailOtp())) {
					response.setEmailOtpVerified(true);
					otpResponse.setEmailOtpVerified(true);
				} else {
					throw new CustomException("INVALID_EMAIL_OTP", "Incorrect email otp");
				}
			}

			// Mobile OTP enabled and Email OTP disabled
			if (mobileOtpEnabled && !emailOtpEnabled) {
				if (otpRequest.getMobileOtp() == null || otpRequest.getMobileOtp().isEmpty()) {
					throw new CustomException("REQUIRED_FIELD", "Mobile Otp is required");
				}
				if (otpRequest.getMobileOtp() != null && otpRequest.getMobileOtp().equals(response.getMobileOtp())) {
					response.setMobileOtpVerified(true);
					otpResponse.setMobileOtpVerified(true);
				} else {
					throw new CustomException("INVALID_MOBILE_OTP", "Incorrect mobile otp");
				}
			}

			// Both Email and Mobile OTP enabled
			if (emailOtpEnabled && mobileOtpEnabled) {
				if ((otpRequest.getMobileOtp() == null || otpRequest.getMobileOtp().isEmpty())
						&& (otpRequest.getEmailOtp() == null || otpRequest.getEmailOtp().isEmpty())) {
					throw new CustomException("REQUIRED_FIELD", "Both Mobile and Email Otps are required");
				}
				boolean emailVerified = otpRequest.getEmailOtp() != null
						&& otpRequest.getEmailOtp().equals(response.getEmailOtp());
				boolean mobileVerified = otpRequest.getMobileOtp() != null
						&& otpRequest.getMobileOtp().equals(response.getMobileOtp());

				if (emailVerified) {
					response.setEmailOtpVerified(true);
					otpResponse.setEmailOtpVerified(true);
				}
				if (mobileVerified) {
					response.setMobileOtpVerified(true);
					otpResponse.setMobileOtpVerified(true);
				}

				if (!emailVerified && !mobileVerified) {
					throw new CustomException("OTP_VERIFIED_FAILED", "Check both the OTPs.");
				}

				if (!emailVerified || !mobileVerified) {
					throw new CustomException("PARTIAL_OTP_VERIFIED",
							"Both Email and Mobile OTPs must be verified successfully.");
				}
			}

			userRepo.save(existingUser);
			otpResponse.setToken(otpRequest.getToken());
			otpResponse.setMessage("Otp verified successfully");
			otpResponse.setMessageCode("OTP_VERIFIED");
			return otpResponse;

		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("OTP_VERIFICATION_FAILED", "Otp verification failed. Please try again later");
		}
	}

	private User findExistingUser(RegistrationInputDto userDetails) {
	    if (userDetails.getEmailId() != null) {
	        return userRepo.findByEmailId(userDetails.getEmailId());
	    }
	    if (userDetails.getPhoneNo() != null) {
	        return userRepo.findByEmailId(userDetails.getPhoneNo());
	    }
	    if (userDetails.getUsername() != null) {
	        return userRepo.findByEmailId(userDetails.getUsername());
	    }
	    return null;
	}


	public BulkUsersResponseDto processUsers(MultipartFile file, HttpServletRequest request, String actionType, String deleteTestUsers) throws IOException, InvalidDataException {
		if ("DELETE_AND_UPDATE".equals(actionType)) {
			boolean shouldDeleteTestUsers = Boolean.parseBoolean(deleteTestUsers);
            commonUtils.clearRepositoryData(userRepo, shouldDeleteTestUsers);
        }

		List<UserDto> excelData = parseExcelFile(file, ExcelDataType.USER_DATA);
		return createAllUserRecords(excelData);
	}
	
	private BulkUsersResponseDto createAllUserRecords(List<UserDto> excelData) {
	    List<UserDto> validUsers = new ArrayList<>();
	    List<UserDto> invalidUsers = new ArrayList<>();
	    List<String> errorDescriptions = new ArrayList<>();
	    Set<String> seenEmailIds = new HashSet<>();

	    Map<String, List<Tenant>> tenantMap = new HashMap<>();
	    Map<String, List<Role>> roleMap = new HashMap<>();

	    int rowNumber = 2;

	    for (UserDto user : excelData) {
	        boolean isValid = true;
	        String emailId = trim(user.getEmailId());
	        String firstName = trim(user.getFirstName());
	        String tenantNames = trim(user.getTenantNames());
	        String rolePaths = trim(user.getRolePaths());

	        if (isBlank(firstName)) {
	            errorDescriptions.add("Row " + rowNumber + ": First name is null or empty");
	            isValid = false;
	        }

	        if (isBlank(emailId)) {
	            errorDescriptions.add("Row " + rowNumber + ": Email ID is null or empty");
	            isValid = false;
	        } else {
	            String normalizedEmail = emailId.toLowerCase();
	            if (!seenEmailIds.add(normalizedEmail)) {
	                errorDescriptions.add("Row " + rowNumber + ": Duplicate Email ID in file: " + emailId);
	                isValid = false;
	            }
	        }

	        if (isBlank(tenantNames)) {
	            errorDescriptions.add("Row " + rowNumber + ": Tenant Names are null or empty");
	            isValid = false;
	        }

	        if (isBlank(rolePaths)) {
	            errorDescriptions.add("Row " + rowNumber + ": Role Paths are null or empty");
	            isValid = false;
	        }

	        List<Tenant> matchedTenants = new ArrayList<>();
	        List<Role> matchedRoles = new ArrayList<>();

	        if (isValid) {
	            for (String tenantName : tenantNames.split(",")) {
	                Tenant tenant = tenantRepo.findByName(tenantName.trim());
	                if (tenant != null) {
	                    matchedTenants.add(tenant);
	                } else {
	                    errorDescriptions.add("Row " + rowNumber + ": Tenant not found: " + tenantName);
	                    isValid = false;
	                }
	            }
	            
	         // Only proceed to role validation if tenants are valid
	            if (isValid) {
	                List<Tenant2RoleMap> allowedTenantRoles = tenant2roleRepo.findByTenantIn(matchedTenants);
	                Set<String> allowedTenantRoleIds = allowedTenantRoles.stream()
	                    .map(map -> map.getRole().getId())
	                    .collect(Collectors.toSet());

	                for (String rawRolePath : rolePaths.split(",")) {
	                    final String rolePath = rawRolePath.trim();
	                    if (!rolePath.isEmpty()) {
	                        Optional<Role> roleOpt = roleRepo.findById(rolePath);
	                        if (roleOpt.isPresent()) {
	                            boolean isAllowed = allowedTenantRoleIds.stream()
	                                .anyMatch(tenantRolePath -> rolePath.startsWith(tenantRolePath));

	                            if (isAllowed) {
	                                matchedRoles.add(roleOpt.get());
	                            } else {
	                                errorDescriptions.add("Row " + rowNumber + ": Role path '" + rolePath +
	                                    "' is not under allowed tenant roles for tenant(s): " +
	                                    matchedTenants.stream().map(Tenant::getName).collect(Collectors.joining(", ")));
	                                // isValid remains true — don't block
	                            }
	                        } else {
	                            errorDescriptions.add("Row " + rowNumber + ": Role not found: " + rolePath);
	                            // isValid remains true — collect valid roles only
	                        }
	                    }
	                }
	                if (matchedRoles.isEmpty()) {
	                    errorDescriptions.add("Row " + rowNumber + ": No valid roles found among given role paths");
	                    isValid = false;
	                }
	            }

	            if (isValid) {
	                tenantMap.put(user.getUsername(), matchedTenants);
	                roleMap.put(user.getUsername(), matchedRoles);
	                validUsers.add(user);
	            } else {
	                invalidUsers.add(user);
	            }
	        } else {
	            invalidUsers.add(user);
	        }

	        rowNumber++;
	    }

	    List<User> savedUsers = new ArrayList<>();
	    if (!validUsers.isEmpty()) {
	        ModelMapper modelMapper = new ModelMapper();
	        savedUsers = validUsers.stream().map(dto -> {
	            User existingUser = userRepo.findByEmailId(dto.getEmailId());
	            if (existingUser != null) {
	            	dto.setUuid(existingUser.getUuid());
	                modelMapper.map(dto, existingUser); // update existing user object
	                return existingUser;
	            } else {
	                return modelMapper.map(dto, User.class); // create new user object
	            }
	        }).collect(Collectors.toList());

	        List<User> persistedUsers = userRepo.saveAll(savedUsers);
	        updateTenantsAndRoles(persistedUsers, tenantMap, roleMap);
	    }
	    
	    savedUsers.forEach(user -> {
	        stripAuditDetails(user);
	    });

	    return BulkUsersResponseDto.builder()
	            .totalUsersSentForCreation(excelData.size())
	            .totalUsersCreated(validUsers.size())
	            .totalUsersNotCreated(invalidUsers.size())
	            .usersCreated(savedUsers)
	            .errorDescList(errorDescriptions)
	            .build();
	}

	private void updateTenantsAndRoles(List<User> userList, Map<String, List<Tenant>> tenantMap, Map<String, List<Role>> roleMap) {
		for (User user : userList) {
	        // Initialize or get existing mappings
	        List<User2TenantMap> existingTenantMaps = Optional.ofNullable(user.getUser2TenantMap()).orElse(new ArrayList<>());
	        List<User2RoleMap> existingRoleMaps = Optional.ofNullable(user.getUser2RoleMap()).orElse(new ArrayList<>());

	        Set<String> existingTenantIds = existingTenantMaps.stream()
	                .map(map -> map.getTenant().getId())
	                .collect(Collectors.toSet());

	        Set<String> existingRoleIds = existingRoleMaps.stream()
	                .map(map -> map.getRole().getId())
	                .collect(Collectors.toSet());

	        // Add only new tenant mappings
	        for (Tenant tenant : tenantMap.getOrDefault(user.getUsername(), Collections.emptyList())) {
	            if (!existingTenantIds.contains(tenant.getId())) {
	                existingTenantMaps.add(User2TenantMap.builder().user(user).tenant(tenant).build());
	            }
	        }

	        // Add only new role mappings
	        for (Role role : roleMap.getOrDefault(user.getUsername(), Collections.emptyList())) {
	            if (!existingRoleIds.contains(role.getId())) {
	                existingRoleMaps.add(User2RoleMap.builder().user(user).role(role).build());
	            }
	        }

	        user.setUser2TenantMap(existingTenantMaps);
	        user.setUser2RoleMap(existingRoleMaps);
	    }

	    userRepo.saveAll(userList);
	}

	private boolean isBlank(String str) {
	    return str == null || str.trim().isEmpty();
	}

	private String trim(String str) {
	    return str == null ? null : str.trim();
	}


	@SuppressWarnings("unchecked")
	private <T> List<T> parseExcelFile(MultipartFile file, ExcelDataType excelDataType)
			throws IOException, InvalidDataException {
		List<T> resultList = new ArrayList<>();

		try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
			Sheet sheet = workbook.getSheetAt(0);
			Row headerRow = sheet.getRow(0);

			if (headerRow == null) {
				throw new InvalidDataException("Header row is missing.");
			}

			List<String> expectedHeaders = commonUtils.getHeaders(excelDataType);
			Map<String, Integer> headerMap = commonUtils.buildHeaderIndexMap(headerRow, expectedHeaders);

			for (Row row : sheet) {
				if (row.getRowNum() == 0 || commonUtils.isRowEmpty(row))
					continue;

				T dto = switch (excelDataType) {
				case USER_DATA -> (T) mapRowToUserDto(row, headerMap);
				default -> throw new InvalidDataException("Unknown Excel type: " + excelDataType);
				};
				resultList.add(dto);
			}
		}
		return resultList;
	}
	
	// Mapping methods using utility class
	private UserDto mapRowToUserDto(Row row, Map<String, Integer> headerMap) {
	    return UserDto.builder()
	            .firstName(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "firstName")))
	            .middleName(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "middleName")))
	            .lastName(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "lastName")))
	            //.phoneNo(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "phoneNo")))
	            .altPhoneNo(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "altPhoneNo")))
	            .emailId(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "emailId")))
	            .username(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "username")))
	            .password(passwordEncoder.encode(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "password"))))
	            .gender(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "gender")))
	            .address1(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "address1")))
	            .address2(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "address2")))
	            .city(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "city")))
	            .zip(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "zip")))
	            .state(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "state")))
	            .userStatusNote(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "userStatusNote")))
	            .tenantNames(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "tenant_names")))
	            .rolePaths(commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "role_paths")))
	            .build();
	}
	
	private void stripAuditDetails(User existUser) {
		existUser.setAuditDetails(null);

		// Nullify audit details in user-tenant mappings
		if (existUser.getUser2TenantMap() != null) {
		    existUser.getUser2TenantMap().forEach(tenantMap -> {
		        if (tenantMap.getTenant() != null) {
		            tenantMap.getTenant().setAuditDetails(null);
		        }
		    });
		}

		// Nullify audit details in user-role mappings
		if (existUser.getUser2RoleMap() != null) {
		    existUser.getUser2RoleMap().forEach(roleMap -> {
		        if (roleMap.getRole() != null) {
		            roleMap.getRole().setAuditDetails(null);

		            // Also nullify auditDetails in parent role if present
		            if (roleMap.getRole().getParentRole() != null) {
		                roleMap.getRole().getParentRole().setAuditDetails(null);
		            }
		        }
		    });
		}
	}

	//Admin panel Related

	public PaginatedUserResponse getMyReportingAndPeerUsersAtTenantLevel(UserPaginationSearchDto userPaginationSearchDto) {
		UUID userUuid = userPaginationSearchDto.getRequestInfo().getUserInfo().getUserDetails().getUuid();
		List<String> userRoles = user2roleRepo.getUserRoles(userUuid);
		List<String> userTenants = user2tenantRepo.getUserTenants(userUuid); // Changed to return List

		if (userRoles.isEmpty() || userTenants.isEmpty()) {
			throw new org.bel.census.employee.util.CustomException("INVALID_USER", "The user details are invalid, no user exists");
		}

		// Extract pagination and filters
		PaginationRequest pagination = userPaginationSearchDto.getPagination();
		if (pagination == null) {
			pagination = new PaginationRequest();
		}

		UserFilterRequest filters = userPaginationSearchDto.getFilters();
		if (filters == null) {
			filters = new UserFilterRequest();
		}

		// Create Pageable object
		Sort sort = Sort.by(
				"DESC".equalsIgnoreCase(pagination.getSortOrder())
						? Sort.Direction.DESC
						: Sort.Direction.ASC,
				pagination.getSortBy()
		);
		Pageable pageable = PageRequest.of(
				pagination.getPage() - 1,
				pagination.getLimit(),
				sort
		);

		Page<UserDtlsProjection> resultPage;

		//Check if user has admin privileges to carry out operation
		if(RoleUtil.hasAdminRole(userRoles)){
			if (userPaginationSearchDto.isSameTenant()) {
				resultPage = userRepo.findAllUsersByTenantExcludingSelfPaginated(
						userTenants, // Pass list instead of single string
						userUuid,
						filters.getName(),
						filters.getUsername(),
						filters.getRole(),
						pageable
				);
			} else {
				resultPage = userRepo.findUsersInChildTenantsOfParentPaginated(
						userTenants, // Pass list instead of single string
						filters.getName(),
						filters.getUsername(),
						filters.getRole(),
						filters.getTenant(),
						pageable
				);
			}
		}else{
			resultPage = Page.empty();
		}

		return new PaginatedUserResponse(
				resultPage.getContent(),
				resultPage.getTotalElements(),
				pagination.getPage(),
				pagination.getLimit()
		);
	}

	public UserSearchResponseDto getMyReportingOrPeerUser(UserSearchDto userSearchDto) {

		UUID requestingUserUuid = userSearchDto.getRequestInfo().getUserInfo().getUserDetails().getUuid();
		UUID targetUserUuid = userSearchDto.getUuid();
		List<String> requestingUserTenantIds = user2tenantRepo.getUserTenants(requestingUserUuid);
		List<String> requestingUserRoleIds = user2roleRepo.getUserRoles(requestingUserUuid);
		if (requestingUserTenantIds == null || requestingUserTenantIds.isEmpty()) {
			throw new org.bel.census.employee.util.CustomException("INVALID_USER", "User tenant doesn't exist");
		}

		// VALIDATION: Check if requesting user is authorized to view target user

		// 1. User cannot view their own details through this endpoint
		if (requestingUserUuid.equals(targetUserUuid)) {
			throw new utility.CustomException("UNAUTHORIZED", "Cannot retrieve your own details through this endpoint");
		}

		// 2. Check if requesting user's tenant is same or parent of target user's tenant
		boolean isAuthorizedTenant = user2tenantRepo.isUserInSameTenantOrParentTenant(
				targetUserUuid,
				requestingUserTenantIds
		);

		if (!isAuthorizedTenant) {
			throw new utility.CustomException("UNAUTHORIZED", "Target user does not belong to your tenant or subordinate tenants");
		}

		// If all validations pass, retrieve the user
		Optional<User> userOptional = userRepo.findByUserUuid(targetUserUuid);
		if (userOptional.isPresent()) {
			User user = userOptional.get();
			UserSearchResponseDto userDto = modelMapper.map(user, UserSearchResponseDto.class);
			userDto.setPassword(null);

			// Fetch and set all role IDs for the user
			List<String> roleIds = user2roleRepo.getUserRoles(targetUserUuid);
			userDto.setRoleIds(roleIds);

			// Fetch and set all tenant IDs for the user
			List<String> tenantIds = user2tenantRepo.getUserTenants(targetUserUuid);
			userDto.setTenantIds(tenantIds);


			//Fetch all the Valid assignable roleIds if the requesting user is an admin:
			if(RoleUtil.hasAdminRole(requestingUserRoleIds)){
				List<String> validAddignableRoleIds = getValidAssignableRoles(userSearchDto);
				userDto.setAssignableRoleIds(validAddignableRoleIds);
			}


			return userDto;
		} else {
			throw new utility.CustomException("USER_NOT_FOUND", "User not found with UUID: " + targetUserUuid);
		}
	}

	private List<String> getValidAssignableRoles(UserSearchDto userSearchDto){

		/**
		 * CALLED FROM THE getMyReportingOrPeerUser SERVICE
		 * Get the requesting uuid from the request info
		 * Validate the Requesting user by any means and modes
		 * For the user provided, get the existing roles and the tenants
		 * At the given tenant level (combination of all) for the user, get all valid roles
		 * Return the list of valid roles for the given user
		 */

		List<String> validRoleIds = roleRepo.getAllValidRoles(userSearchDto.getUuid());
		return validRoleIds;
	}

	private boolean softDeleteUser(UserUpdateRequestDto userUpdateRequestDto) {
		UUID userUuid = userUpdateRequestDto.getUserUpdatesDto().getUuid();
		UUID requestingUserUuid = userUpdateRequestDto.getRequestInfo().getUserInfo().getUserDetails().getUuid();

		Optional<User> userOptional = userRepo.findByUserUuid(userUuid);

		if (userOptional.isEmpty()) {
			throw new org.bel.census.employee.util.CustomException("NOT_FOUND", "User not found with given UUID: " + userUuid);
		}

		User user = userOptional.get();

		// Update audit details for soft delete
		org.bel.userservice.entity.AuditDetails auditDetails = user.getAuditDetails();
		if (auditDetails == null) {
			auditDetails = new org.bel.userservice.entity.AuditDetails();
		}
		auditDetails.setLastModifiedBy(requestingUserUuid.toString());
		auditDetails.setLastModifiedTime(System.currentTimeMillis());

		// Mark user as deleted (soft delete)
		user.setIsDeleted(true);
		user.setDeletedAt(LocalDateTime.now());
		user.setIsActive(false);
		user.setAuditDetails(auditDetails);

		// Save the soft-deleted user
		userRepo.save(user);

		return true;
	}

	public UserSearchResponseDto updateUserByAdmin(UserUpdateRequestDto userUpdateRequestDto) {
		UUID requestingUserUuid = userUpdateRequestDto.getRequestInfo().getUserInfo().getUserDetails().getUuid();
		UserUpdatesDto userUpdatesDto = userUpdateRequestDto.getUserUpdatesDto();
		System.out.println("ROLES SENT: " + userUpdatesDto.getRoleIds() + " <-");
		System.out.println("TENANTS SENT: " + userUpdatesDto.getTenantIds() + " <-");

		// Handle force delete if requested
		if (userUpdateRequestDto.isForceDelete()) {


			//TODO:ADD VALIDATIONS


			boolean deleted = softDeleteUser(userUpdateRequestDto);

			if (!deleted) {
				throw new org.bel.census.employee.util.CustomException("DELETE_FAILED", "Failed to delete user with UUID: " + userUpdatesDto.getUuid());
			}

			// Return empty response indicating user was deleted
			return UserSearchResponseDto.builder()
					.uuid(userUpdatesDto.getUuid())
					.build();
		}

		// Find the existing user
		Optional<User> unupdatedUserOptional = userRepo.findByUserUuid(userUpdatesDto.getUuid());

		if (unupdatedUserOptional.isEmpty()) {
			throw new org.bel.census.employee.util.CustomException("NOT_FOUND", "User not found with given UUID: " + userUpdatesDto.getUuid());
		}

		User existingUser = unupdatedUserOptional.get();

		// Use mapper to update user fields from DTO (excluding null values and collections)
		modelMapper.map(userUpdatesDto, existingUser);

		// Update audit details
		org.bel.userservice.entity.AuditDetails auditDetails = existingUser.getAuditDetails();
		if (auditDetails == null) {
			auditDetails = Pf_Util.generateAuditDetails(requestingUserUuid.toString(), false);
		} else {
			auditDetails.setLastModifiedBy(requestingUserUuid.toString());
			auditDetails.setLastModifiedTime(System.currentTimeMillis());
		}
		existingUser.setAuditDetails(auditDetails);

		// Handle Role updates and Tenant updates if provided
		updateUserRoles(existingUser, userUpdatesDto.getRoleIds());
		updateUserTenants(existingUser, userUpdatesDto.getTenantIds());

		// Save the updated user (cascade will handle role and tenant mappings)
		User updatedUser = userRepo.save(existingUser);
		updatedUser.setPassword(null);

		// Convert updated user entity to response DTO
		UserSearchResponseDto responseDto = convertUserToResponseDto(updatedUser);

		return responseDto;
	}

	@jakarta.transaction.Transactional
	private void updateUserRoles(User user, List<String> newRoleIds) {

		if (newRoleIds == null || newRoleIds.isEmpty()) {
			System.out.println("DELETING ALL THE ROLES BRAH!");
			user2roleRepo.deleteAllByUser(user.getUuid());
			return;
		}

		List<User2RoleMap> existing = user2roleRepo.findByUser(user.getUuid());
		Set<String> newRoleSet = new HashSet<>(newRoleIds);
		Set<String> existingRoleSet = existing.stream()
				.map(r -> r.getRole().getId())
				.collect(Collectors.toSet());

		// 1. DELETE removed roles
		Set<String> rolesToDelete = existingRoleSet.stream()
				.filter(roleId -> !newRoleSet.contains(roleId))
				.collect(Collectors.toSet());

		if (!rolesToDelete.isEmpty()) {
			user2roleRepo.deleteByUserAndRoleIds(user.getUuid(), rolesToDelete);
			System.out.println("Deleted " + rolesToDelete.size() + " role mappings");
		}

		// 2. ADD new roles
		List<User2RoleMap> toAdd = new ArrayList<>();
		for (String roleId : newRoleSet) {
			if (!existingRoleSet.contains(roleId)) {
				Role role = roleRepo.findById(roleId)
						.orElseThrow(() -> new org.bel.census.employee.util.CustomException("NOT_FOUND",
								"Role not found with ID: " + roleId));

				User2RoleMap newMapping = User2RoleMap.builder()
						.user(user)
						.role(role)
						.build();
				toAdd.add(newMapping);
			}
		}

		if (!toAdd.isEmpty()) {
			user2roleRepo.saveAll(toAdd);
			System.out.println("Added " + toAdd.size() + " new role mappings");
		}
	}

	@jakarta.transaction.Transactional
	private void updateUserTenants(User user, List<String> newTenantIds) {

		if (newTenantIds == null || newTenantIds.isEmpty()) {
			// If null or empty, remove all existing tenants
			System.out.println("DELETING ALL THE TENANTS!");
			user2tenantRepo.deleteAllByUser(user.getUuid());
			return;
		}

		// Fetch existing tenant mappings for this user
		List<User2TenantMap> existing = user2tenantRepo.findByUser(user.getUuid());

		// Convert to sets for efficient comparison
		Set<String> newTenantSet = new HashSet<>(newTenantIds);
		Set<String> existingTenantSet = existing.stream()
				.map(t -> t.getTenant().getId())
				.collect(Collectors.toSet());

		System.out.println("EXISTING TENANT SET: " + existingTenantSet + " <-");

		// 1. DELETE removed tenants
		Set<String> tenantsToDelete = existingTenantSet.stream()
				.filter(tenantId -> !newTenantSet.contains(tenantId))
				.collect(Collectors.toSet());

		if (!tenantsToDelete.isEmpty()) {
			user2tenantRepo.deleteByUserAndTenantIds(user.getUuid(), tenantsToDelete);
			System.out.println("Deleted " + tenantsToDelete.size() + " tenant mappings");
		}

		// 2. ADD new tenants
		List<User2TenantMap> toAdd = new ArrayList<>();
		for (String tenantId : newTenantSet) {
			if (!existingTenantSet.contains(tenantId)) {
				Tenant tenant = tenantRepo.findById(tenantId)
						.orElseThrow(() -> new org.bel.census.employee.util.CustomException("NOT_FOUND",
								"Tenant not found with ID: " + tenantId));

				User2TenantMap newMapping = User2TenantMap.builder()
						.user(user)
						.tenant(tenant)
						.build();

				toAdd.add(newMapping);
			}
		}

		if (!toAdd.isEmpty()) {
			user2tenantRepo.saveAll(toAdd);
			System.out.println("Added " + toAdd.size() + " new tenant mappings");
		}
	}

	// Helper method to convert User entity to UserSearchResponseDto
	private UserSearchResponseDto convertUserToResponseDto(User user) {
		// Extract role IDs from user2RoleMap
		List<String> roleIds = user2roleRepo.getUserRoles(user.getUuid());

		// Extract tenant IDs from user2TenantMap
		List<String> tenantIds = user2tenantRepo.getUserTenants(user.getUuid());

		// Build and return the response DTO
		UserSearchResponseDto userSearchResponseDto = modelMapper.map(user,UserSearchResponseDto.class);
		userSearchResponseDto.setRoleIds(roleIds);
		userSearchResponseDto.setTenantIds(tenantIds);

		// Return the built DTO
		return userSearchResponseDto;
	}

	public String unLockUser(UserSearchDto userSearchDto) throws Exception {
		try {
			List<User> users = findUsers(userSearchDto);

			if (users == null || users.isEmpty()) {
				log.warn("User not found with given info {} to unlock.", userSearchDto);
				throw new RuntimeException("User not found for the given search information to unlock.");
			}

			User user = userRepo.findByUsername(users.getFirst().getUsername());
			if (user == null) {
				throw new RuntimeException("User not found in DB: " + users.getFirst().getUsername());
			}

			invalidateUserSession(user.getUuid(),user.getUsername());

			user.setIsLocked(false);
			user.setFailedAttempts(0);
			user.setUnlockedAt(LocalDateTime.now());
			user.setUnlockedBy(
					Optional.ofNullable(userSearchDto.getRequestInfo())
							.map(RequestInfo::getUserInfo)
							.map(UserInfo::getUserDetails)
							.map(User::getUuid)
							.map(String::valueOf)
							.orElse("SYSTEM")
			);
			userRepo.save(user);

			log.info("User '{}' unlocked successfully", user.getUsername());
			return "User '" + user.getUsername() + "' unlocked successfully";

		} catch (Throwable e) {
			log.error("Unlock failed for user: {}", userSearchDto);
			throw e;
		}
	}

	private String toPostgresArray(List<String> list) {
		if (list == null || list.isEmpty()) return "{}";
		return "{" + String.join(",", list) + "}";
	}

	private void invalidateUserSession(UUID userId, String username) {
		String userIdKey = userIdPrefix + userId.toString();
		ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
		String token = valueOps.get(userIdKey);
		if (token != null) {
			stringRedisTemplate.delete(userIdKey);
			stringRedisTemplate.delete(pretenantselectPrefix + token);
			stringRedisTemplate.delete(tokenPrefix + token);
			stringRedisTemplate.delete(maxFailedAttemptsPrefix + username);
			log.info("Redis session invalidated for user '{}'", username);
		}else {
			log.info("No active Redis session found for user '{}', skipping invalidation", username);
		}
	}


	private List<User> findUsers(UserSearchDto userSearchDto) {
		return userRepo.findByParameters(
				userSearchDto.getUuid(),
				userSearchDto.getFirstName(),
				userSearchDto.getMiddleName(),
				userSearchDto.getLastName(),
				userSearchDto.getPhoneNo(),
				userSearchDto.getAltPhoneNo(),
				userSearchDto.getEmailId(),
				userSearchDto.getUsername(),
				toPostgresArray(userSearchDto.getRoleIds()),
				toPostgresArray(userSearchDto.getTenantIds()),
				userSearchDto.getRoleIds() != null && !userSearchDto.getRoleIds().isEmpty(),
				userSearchDto.getTenantIds() != null && !userSearchDto.getTenantIds().isEmpty(),
				userSearchDto.getCount() != null ? userSearchDto.getCount() : pageLimit,
				userSearchDto.getOffset() != null ? userSearchDto.getOffset() : 0,
				userSearchDto.getAadhaarNumber(),
				userSearchDto.getPanNumber()
		);
	}

	public String resetPassword(@Valid UserSearchDto userSearchDto) throws Exception {
		if (userSearchDto.getUsername() == null || userSearchDto.getUsername().isBlank()) {
			throw new CustomException("INVALID_REQUEST", "username is required to reset password.");
		}
		try {
			List<User> users = getUser(userSearchDto);

			if (users == null || users.isEmpty()) {
				log.warn("User not found with given info {} to reset password.", userSearchDto);
				throw new CustomException("USER_NOT_FOUND", "User not found for the given username.");
			}

			User user = userRepo.findByUsername(users.getFirst().getUsername());
			if (user == null) {
				throw new CustomException("USER_NOT_FOUND", "User not found for the given username.");
			}

			user.setPassChangeRequired(true);
			user.setPassword(passwordEncoder.encode(defaultPassword));
			userRepo.save(user);

			return "User with '" + user.getUsername() + "' password reset successfully completed.";

		} catch (CustomException e) {
			throw e;
		} catch (Throwable e) {
			log.error("Reset password failed for user: {}", userSearchDto.getUsername());
			throw new CustomException("RESET_PASSWORD_FAILED", "Password reset failed. Please try again.");
		}
    }

	public String lockUser(UserSearchDto userSearchDto) throws Exception {
		try {
			List<User> users = findUsers(userSearchDto);

			if (users == null || users.isEmpty()) {
				log.warn("User not found with given info {} to lock.", userSearchDto);
				throw new CustomException("USER_NOT_FOUND", "User not found for the given search information to lock.");
			}

			User user = userRepo.findByUsername(users.getFirst().getUsername());
			if (user == null) {
				throw new CustomException("USER_NOT_FOUND", "User not found in DB: " + users.getFirst().getUsername());
			}

			if (Boolean.TRUE.equals(user.getIsLocked())) {
				throw new CustomException("ALREADY_LOCKED", "User '" + user.getUsername() + "' is already locked.");
			}

			invalidateUserSession(user.getUuid(),user.getUsername());

			user.setIsLocked(true);
			user.setLockedBy(
					Optional.ofNullable(userSearchDto.getRequestInfo())
							.map(RequestInfo::getUserInfo)
							.map(UserInfo::getUserDetails)
							.map(User::getUuid)
							.map(String::valueOf)
							.orElse("SYSTEM")
			);
			user.setLockedAt(LocalDateTime.now());
			userRepo.save(user);

			log.info("User '{}' locked successfully", user.getUsername());
			return "User '" + user.getUsername() + "' locked successfully";

		} catch (CustomException e) {
			throw e;
		} catch (Throwable e) {
			log.error("Lock failed for user: {}", userSearchDto);
			throw e;
		}
	}
}