package org.bel.userservice.service;

import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.lang3.RandomStringUtils;
import org.bel.userservice.dto.*;
import org.bel.userservice.entity.*;
import org.bel.userservice.repository.*;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import utility.CustomException;

@Service
@Slf4j
public class AuthService {

//	@Autowired
//	private RedisTemplate<String, Object> redisTemplateObj;

	@Autowired
	private StringRedisTemplate stringRedisTemplate;

	ObjectMapper objectMapper = new ObjectMapper();

	@Autowired
	private UserRepo userRepo;

	@Autowired
	private RoleRepo roleRepo;

	@Autowired
	private TenantRepo tenantRepo;

	@Autowired
	private User2TenantRepo user2TenantRepo;

	@Autowired
	private Tenant2RoleMapRepo tenant2RoleRepo;

	@Value("${redis.token.prefix}")
	private String tokenPrefix;

	@Value("${otp.length}")
	private int otpLength;

	@Value("${2fa.token.prefix}")
	private String prefix2fa;

	@Value("${redis.userId.prefix}")
	private String userIdPrefix;

	@Value("${redis.preTenantSelectToken.prefix}")
	private String pretenantselectPrefix;

	@Value("${jwt.secret.key}")
	private String jwtSecretKey;

	@Value("${jwt.short.expiration.time}")
	private long jwtExpirationTime;

	@Value("${preTenantSelectJwt.short.expiration.time}")
	private long pretenantselectJwtExpirationTime;

	@Value("${otp.useDefaultOtpForTesting}")
	private boolean default2FAOtp;

	@Value("${2fa.otp.mobileEnabled}")
	private boolean mobileOtpEnabled;

	@Value("${2fa.otp.emailEnabled}")
	private boolean emailOtpEnabled;

	@Value("${otp.default}")
	String otpDefault;

	@Value("${register.token.prefix}")
	private String register_prefix;

	@Value("${sameOtpForMobileAndEmail}")
	private boolean sameOtpEmailAndMobile;

	@Value("${max.failed.attempts}")
	private long maxFailedAttempts;

	@Value("${max.failed.attempts.token.duration}")
	private long maxFailedAttemptsDuration;

	@Value("${max.failed.attempts.prefix}")
	private String maxFailedAttemptsPrefix;
	
	@Value("${auth.allowMultipleLogin:true}")
	private boolean allowMultipleLogin;
	
	@Value("${auth.idleTimeout}")
	private long idleTimeout;
	
	@Value("${auth.enableAdminPasswordReset:false}")
	private boolean enableAdminPasswordReset;
	
	@Value("${auth.defaultPassword}")
	private String defaultPassword;
	
	@Value("${auth.adminResetPassword.token.prefix}")
	private String adminResetPwd_prefix;

	@Value("${passChangeToken.prefix}")
	private String passChangeTokenPrefix;

	@Value("${passChangeToken.expiration.time}")
	private long passChangeTokenExpirationTime;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private Key key;

	public AuthService() {
	}

	public String generateToken(String username) {
		try {
			key = Keys.hmacShaKeyFor(jwtSecretKey.getBytes());
			String token = Jwts.builder().setSubject(username).setIssuedAt(new Date(Instant.now().toEpochMilli()))
					.setExpiration(new Date(Instant.now().plusSeconds(jwtExpirationTime).toEpochMilli()))
					.signWith(key, SignatureAlgorithm.HS512).compact();

			log.info("Generated token for user: {}", username);
			return token;
		} catch (Exception e) {
			log.error("Error generating token for user: {}", username, e);
			throw new CustomException("TOKEN_GENERATION_ERROR", "Error generating token.");
		}
	}

	/**
	 * If user has pass_change_required true, generates a temp token, stores it in Redis
	 * with key passChageToken_&lt;userUuid&gt;, and returns the token. Otherwise returns null.
	 */
	private String storePassChangeTokenIfRequired(User user) {
		if (!Boolean.TRUE.equals(user.getPassChangeRequired())) {
			return null;
		}
		String token = UUID.randomUUID().toString();
		String key = passChangeTokenPrefix + user.getUuid();
		stringRedisTemplate.opsForValue().set(key, token, Duration.ofSeconds(passChangeTokenExpirationTime));
		log.debug("Stored pass-change token for user: {}", user.getUuid());
		return token;
	}

//	public String replaceToken(String username) {
//		log.info("Replacing token for user: {}", username);
//
//		UUID userId = userRepo.findByUsername(username).getUuid();
//		String userIdString = userId.toString();
//		String tokenKey = TOKEN_PREFIX + userIdString;
//		String userKey = userIdString + TOKEN_PREFIX;
//		ValueOperations<String, Object> valueOps = redisTemplateObj.opsForValue();
//
//		// Generate and return a new token
//		String newToken = generateToken(username);
//
//		// Store the new token and user details in Redis, overwriting the old ones
//		valueOps.set(tokenKey, newToken, Duration.ofSeconds(JWT_EXPIRATION_TIME));
//		valueOps.set(userKey, userRepo.findByUsername(username), Duration.ofDays(1));
//
//		return newToken;
//	}

	public AuthResponseDto validateJwtToken(String token) throws CustomException {
		try {
			if (!StringUtils.hasLength(token)) {
				log.error("Token is missing.");
				throw new CustomException("MISSING_TOKEN", "Token is missing.");
			}

			Jws<Claims> claimsJws = Jwts.parserBuilder().setSigningKey(Keys.hmacShaKeyFor(jwtSecretKey.getBytes()))
					.build().parseClaimsJws(token);

			Claims claims = claimsJws.getBody();
			String username = claims.getSubject();
			log.info("Validating token for user: {}", username);

			// Retrieve the stored token from Redis using the token as the key
			String tokenKey = tokenPrefix + token;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			//AuthResponseDto storedUserDetails = (AuthResponseDto) valueOps.get(tokenKey);
			ObjectMapper objectMapper = new ObjectMapper();
			String s =  (String) valueOps.get(tokenKey);

			AuthResponseDto storedUserDetails = objectMapper.readValue(s,AuthResponseDto.class);

			if (storedUserDetails == null) {
				log.error("User details not found for token: {}", token);
				throw new CustomException("INVALID_TOKEN", "Token mismatch.");
			}

			if (claims.getExpiration().before(new Date())) {
				log.error("Token has expired for user: {}", username);
				throw new CustomException("TOKEN_EXPIRED", "Token has expired.");
			}
			
			// Prevent exposing sensitive fields by setting them to null
			//storedUserDetails.getUserDetails().setEmailId(null);
			//storedUserDetails.getUserDetails().setPhoneNo(null);
			
			storedUserDetails.setMessage("Token validated successfully");
	        storedUserDetails.setMessageCode("VALIDATION_SUCCESSFUL");

			log.info("Token validation successful for user: {}", username);
			return storedUserDetails;
		} catch (Exception e) {
			e.printStackTrace();
			log.error("Error validating token: {}", e.getMessage(), e);
			throw new CustomException("INVALID_TOKEN", "Error validating token.");
		}
	}
	
	public AuthResponseDto validateNormalToken(String token) throws CustomException {
	    try {
	        if (!StringUtils.hasLength(token)) {
	            log.error("Token is missing.");
	            throw new CustomException("MISSING_TOKEN", "Token is missing.");
	        }

	        String tokenKey = tokenPrefix + token;
	        ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
	        String s = valueOps.get(tokenKey);

	        if (s == null) {
	            log.error("Token not found or expired: {}", token);
	            throw new CustomException("TOKEN_EXPIRED", "Token has expired or is invalid.");
	        }

	        ObjectMapper objectMapper = new ObjectMapper();
	        AuthResponseDto storedUserDetails = objectMapper.readValue(s, AuthResponseDto.class);
	        
	        //Prevent exposing sensitive fields by setting them to null
	        //storedUserDetails.getUserDetails().setEmailId(null);
	        //storedUserDetails.getUserDetails().setPhoneNo(null);
	        
	        storedUserDetails.setMessage("Token validated successfully");
	        storedUserDetails.setMessageCode("VALIDATION_SUCCESSFUL");

	        log.info("Token validation successful for user: {}", storedUserDetails.getUserDetails().getUsername());
	        return storedUserDetails;

	    } catch (CustomException e) {
	        throw e;
	    } catch (Exception e) {
	        e.printStackTrace();
	        log.error("Error validating token: {}", e.getMessage(), e);
	        throw new CustomException("INVALID_TOKEN", "Error validating token.");
	    }
	}
	
	public Role getRoleWithParentRole(List<Role> roles, Role selectedTenantRole) {
		for (Role role : roles) {
			if (selectedTenantRole.equals(role.getParentRole())) {
				return role;
			}
		}
		return null;
	}
	public List<Role> getCommonRoles(List<Role> tenantRoles, List<Role> roles) {
		return tenantRoles.stream()
				.filter(roles::contains)
				.collect(Collectors.toList());
	}
	public List<Tenant> getCommonTenants(List<Tenant> roleTenants, List<Tenant> userTenants) {
		return roleTenants.stream()
				.filter(userTenants::contains)
				.collect(Collectors.toList());
	}

	public ResponseEntity<?> authenticateResponse(@Valid UserAuthDto userauthdto, String authType) throws CustomException {
		try {
			String username = userauthdto.getUsername();
			log.info("Authenticating user: {}", username);
			
			User userDetails = userRepo.findByUsername(username);
			
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			
			String token = null;
			if(authType.equals("JWT")) {
				token = generateToken(username);
			} else {
				token = UUID.randomUUID().toString();
			}
			
			
			if(!Boolean.TRUE.equals(userDetails.getPwdResetByAdmin())) {
				String prefix = maxFailedAttemptsPrefix + userauthdto.getUsername();
				String failedAttempts = (String) valueOps.get(prefix);
				if(failedAttempts != null){
					long totalAttempts = Long.parseLong(failedAttempts);
					if(totalAttempts > maxFailedAttempts){
						throw new CustomException("MAX_FAILED_ATTEMPTS", "Max failed attempts exceeded "+ totalAttempts);
					}
				}
				
				// Force logout existing session if multiple login not allowed
				if (!allowMultipleLogin) {
					String userIdString = userDetails.getUuid().toString();
					String userIdKey = userIdPrefix + userIdString;
					String existingToken = valueOps.get(userIdKey);
					if (existingToken != null) {
						stringRedisTemplate.delete(tokenPrefix + existingToken);
						stringRedisTemplate.delete(pretenantselectPrefix + existingToken);
						stringRedisTemplate.delete(userIdKey);
						log.info("Force-logged out existing session for user: {}", username);
					}
				}
		        
				
				
				AuthUserDto authUserDto = new AuthUserDto();
				BeanUtils.copyProperties(userDetails, authUserDto);
				authUserDto.setOrganization(userDetails.getOrganisation());
				// Don't expose hashed sensitive data in auth response
				authUserDto.setAadhaarNumber(null);
				authUserDto.setPanNumber(null);
				
				ObjectMapper mapper = new ObjectMapper();
				JsonNode jsonNode = mapper.valueToTree(userDetails);
	
				List<Role> roles = roleRepo.getRolesByUuid(userDetails.getUuid());
				List<Tenant> tenants = tenantRepo.getTenantsByUuid(userDetails.getUuid());
				AuthResponseDto authResponseDto;
				String tenantName = userauthdto.getSelectedTenantRoleName();
				if(tenantName != null){
					Role selectedTenantRole = roleRepo.findByName(tenantName);
					if(selectedTenantRole == null){
						throw new CustomException("AUTHENTICATION_FAILED", "Given role not exists");
					}
					Role roleWithParentRole = getRoleWithParentRole(roles, selectedTenantRole);
					if(roleWithParentRole == null){
						throw new CustomException("AUTHENTICATION_FAILED", "Roles not exists for given parent role");
					}
					List<Tenant> roleTenants = tenant2RoleRepo.findTenantByRole(selectedTenantRole);
					List<Tenant> userTenants = user2TenantRepo.findTenantsByUser(userDetails);
	//				Optional<User2TenantMap> user2TenantMapOpt = user2TenantRepo.findByUserAndTenant(userDetails,selectedTenant);
	//				if(!user2TenantMapOpt.isPresent()){
	//					throw new CustomException("AUTHENTICATION_FAILED", "Authentication failed.");
	//				}
					List<Tenant> commonTenant = getCommonTenants(roleTenants,userTenants);
					log.info("Tenant name was specified");
					List<Role> tenantRoles = roleRepo.findRolesByParentRole(selectedTenantRole);
					List<Role> givenRoles = getCommonRoles(roles,tenantRoles);
					List<String> roleIds = givenRoles.stream().map(Role::getId).collect(Collectors.toList());
					
					boolean passChangeRequired = Boolean.TRUE.equals(userDetails.getPassChangeRequired());
					String passChangeToken = storePassChangeTokenIfRequired(userDetails);
					authResponseDto = AuthResponseDto.builder()
									.token(token)
									.userDetails(authUserDto)
									.selectedTenantId(commonTenant.get(0).getId())
									.selectedRoleIds(roleIds)
									.emailOtpRequired(false)
									.mobileOtpRequired(false)
									.message("User authenticated successfully")
									.messageCode("AUTHENTICATION_SUCCESSFUL")
									.idleTimeout(idleTimeout)
									.passwordChangeRequired(passChangeRequired)
									.passwordChangeToken(passChangeToken)
									.build();
					storeTokenAndUserDetails2(userDetails.getUuid(), token, authResponseDto);
	
				}
	
				else{
					log.info("SelectedTenantRoleName not specified in the request.");

                    //If the user does not belong to any tenant
                    if(userDetails.getUser2TenantMap().isEmpty()){
                        throw new CustomException("ERR_NO_TENANT_ASSOCIATION", "User not associated with any tenant");
                    }
	
					//If user belongs to only one tenant send the response with selectedTenantUuId info.
					if(userDetails.getUser2TenantMap().size()==1){
						Tenant tenant = userDetails.getUser2TenantMap().get(0).getTenant();
						Role parentRole = tenant2RoleRepo.findRoleByTenant(tenant);
						List<Role> tenantRoles = roleRepo.findRolesByParentRole(parentRole);
						List<Role> givenRoles = getCommonRoles(roles,tenantRoles);
						List<String> roleIds = givenRoles.stream().map(Role::getId).collect(Collectors.toList());

						boolean passChangeRequired = Boolean.TRUE.equals(userDetails.getPassChangeRequired());
						String passChangeToken = storePassChangeTokenIfRequired(userDetails);
						authResponseDto = AuthResponseDto.builder()
								.token(token)
								.userDetails(authUserDto)
								.selectedTenantId(tenant.getId())
								.selectedRoleIds(roleIds)
								.emailOtpRequired(false)
								.mobileOtpRequired(false)
								.message("User authenticated successfully")
								.messageCode("AUTHENTICATION_SUCCESSFUL")
								.idleTimeout(idleTimeout)
								.passwordChangeRequired(passChangeRequired)
								.passwordChangeToken(passChangeToken)
								.build(); //.usertenantDetails(userDetails.getUser2TenantMap()).userroleDetails(userDetails.getUser2RoleMap()).build(); //.roleDetails(roles).tenantDetails(tenants).build();
						storeTokenAndUserDetails2(userDetails.getUuid(), token, authResponseDto);
					} else {
//						// If user belongs to multiple tenants
                        throw new CustomException("ERR_MISSING_REQUIRED_FIELD", "selectedTenantRoleName expected in the request. User belongs to multiple tenants at different levels");
					}
				}
				
				//Prevent exposing sensitive fields by setting them to null
				authResponseDto.getUserDetails().setEmailId(null);
				//authResponseDto.getUserDetails().setPhoneNo(null);
				authResponseDto.getUserDetails().setAddress1(userDetails.getAddress1());
				authResponseDto.getUserDetails().setAddress2(userDetails.getAddress2());
				authResponseDto.getUserDetails().setCity(userDetails.getCity());
				authResponseDto.getUserDetails().setState(userDetails.getState());
				authResponseDto.getUserDetails().setZip(userDetails.getZip());

//				log.info("Authentication successful for user: {}", username);
//				System.out.println(authResponseDto.getUserDetails().toString());
				return ResponseEntity.ok(authResponseDto);
			}
			if (enableAdminPasswordReset && userDetails.getPwdResetByAdmin()) {
				valueOps.set(adminResetPwd_prefix + token, userDetails.getUuid().toString(),
						Duration.ofSeconds(maxFailedAttemptsDuration));
				PwdResetResponseDto responseDto = PwdResetResponseDto.builder().token(token).adminResetPassword(true)
						.message("Admin has reset your password. Please update your password to continue.")
						.messageCode("PASSWORD_UPDATE_REQUIRED").build();
				return ResponseEntity.ok(responseDto);
			}
			throw new CustomException("PASSWORD_RESET_REQUIRED",
					"Your password has not been reset by the ADMIN yet. Please try again later.");

		} catch (CustomException e) {
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String prefix = maxFailedAttemptsPrefix + userauthdto.getUsername();
			String failedAttempts = (String) valueOps.get(prefix);
			if(failedAttempts == null){
				valueOps.set(prefix, "1", Duration.ofSeconds(maxFailedAttemptsDuration));
			}else {
				try{
					long totalAttempts = Long.parseLong(failedAttempts) + 1;
					String s = objectMapper.writeValueAsString(totalAttempts);
					valueOps.set(prefix, s, Duration.ofSeconds(maxFailedAttemptsDuration));
				}
				catch (Exception n)
				{
					throw new CustomException("SERVER_ERROR","Server Error. Please try again later");
				}
			}

			throw e;
		} catch ( Exception e){
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String prefix = maxFailedAttemptsPrefix + userauthdto.getUsername();
			String failedAttempts = (String) valueOps.get(prefix);
			if(failedAttempts == null){
				valueOps.set(prefix, "1", Duration.ofSeconds(maxFailedAttemptsDuration));
			}else {
				try{
					long totalAttempts = Long.parseLong(failedAttempts) + 1;
					String s = objectMapper.writeValueAsString(totalAttempts);
					valueOps.set(prefix, s, Duration.ofSeconds(maxFailedAttemptsDuration));
				}
				catch (Exception n)
				{
					throw new CustomException("SERVER_ERROR","Server Error. Please try again later");
				}
			}
			e.printStackTrace();
			throw new CustomException("AUTHENTICATION_FAILED", "Authentication failed.");

		}
	}

	private void storeTokenAndUserDetails2(UUID userId, String token,  AuthResponseDto userDetails1) {
		try {
			// Data to be stored in Redis
			DataInRedis redisData = DataInRedis.builder().token(userDetails1.getToken())
					.userDetails(userDetails1.getUserDetails()).selectedTenantId(userDetails1.getSelectedTenantId())
					.selectedRoleIds(userDetails1.getSelectedRoleIds()).build();
			String userIdString = userId.toString();
			//		userDetails1.getUserDetails().setUser2TenantMap(new ArrayList<>());
			//		userDetails1.getUserDetails().setUser2RoleMap(new ArrayList<>());
			// Store userId as key and token as value
			String userIdKey = userIdPrefix + userIdString;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			valueOps.set(userIdKey, token, Duration.ofSeconds(jwtExpirationTime));

			// Store token as key and userDetails as value
			String tokenKey = tokenPrefix + token;
			ObjectMapper objectMapper = new ObjectMapper();
			String s = objectMapper.writeValueAsString(redisData);
			valueOps.set(tokenKey, s, Duration.ofSeconds(jwtExpirationTime));

			log.debug("Stored token and user details for user: {}", userIdString);
		}
		catch (Exception e)
		{
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR","Server Error. Please try again later");
		}
	}

	private void storeTokenAndUserDetails(UUID userId, String token,  UserResponseDto userDetails1) {
		try {
			String userIdString = userId.toString();
//		userDetails1.getUserDetails().setUser2TenantMap(new ArrayList<>());
//		userDetails1.getUserDetails().setUser2RoleMap(new ArrayList<>());
			// Store userId as key and token as value
			String userIdKey = userIdPrefix + userIdString;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			valueOps.set(userIdKey, token, Duration.ofSeconds(jwtExpirationTime));

			// Store token as key and userDetails as value
			String tokenKey = tokenPrefix + token;
			String s = objectMapper.writeValueAsString(userDetails1);
			valueOps.set(tokenKey, s, Duration.ofSeconds(jwtExpirationTime));

			log.debug("Stored token and user details for user: {}", userIdString);
		}
		catch (Exception e)
		{
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR","Server Error. Please try again later");
		}
	}
	//
	private void storePreSelectTenantTokenDetails2(String token, AuthResponseDto userDetails) {
		try {
			// Data to be stored in Redis
			DataInRedis redisData = DataInRedis.builder().token(userDetails.getToken())
					.userDetails(userDetails.getUserDetails()).selectedTenantId(userDetails.getSelectedTenantId())
					.selectedRoleIds(userDetails.getSelectedRoleIds()).build();
			
			ObjectMapper mapper = new ObjectMapper();
			// Store userId as key and token as value
			String tempTokenKey = pretenantselectPrefix + token;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String s = objectMapper.writeValueAsString(redisData);
			valueOps.set(tempTokenKey, s, Duration.ofSeconds(pretenantselectJwtExpirationTime));
			//UserResponseDto value = (UserResponseDto) valueOps.get(tempTokenKey);
			//log.info("token",  (UserResponseDto) valueOps.get(tempTokenKey));
			//System.out.println("Value "+ value.getUserDetails());
		}
		catch (Exception e)
		{
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR","Server Error. Please try again later");
		}
	}
	private void storePreSelectTenantTokenDetails(String token, UserResponseDto userDetails) throws JsonProcessingException {
		try {
			ObjectMapper mapper = new ObjectMapper();
			// Store userId as key and token as value
			String tempTokenKey = pretenantselectPrefix + token;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String s = objectMapper.writeValueAsString(userDetails);
			valueOps.set(tempTokenKey, s, Duration.ofSeconds(pretenantselectJwtExpirationTime));
			//UserResponseDto value = (UserResponseDto) valueOps.get(tempTokenKey);
			//log.info("token",  (UserResponseDto) valueOps.get(tempTokenKey));
			//System.out.println("Value "+ value.getUserDetails());
		}
		catch (Exception e)
		{
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR","Server Error. Please try again later");
		}
	}

	public ResponseEntity<?> validateTenantSelectionJWTToken(UserTenantSelectionAuthDto userTenantSelectionAuthDto) throws CustomException{
		try {
			String token = userTenantSelectionAuthDto.getToken();
			String selectedTenantId = userTenantSelectionAuthDto.getTenantId();

			Jws<Claims> claimsJws = Jwts.parserBuilder().setSigningKey(Keys.hmacShaKeyFor(jwtSecretKey.getBytes()))
					.build().parseClaimsJws(token);

			Claims claims = claimsJws.getBody();
			String username = claims.getSubject();
			log.info("Validating preTenantSelect token for user: {}", username);

			// Retrieve the stored token from Redis using the token as the key
			String tokenKey = pretenantselectPrefix +token;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String s = valueOps.get(tokenKey);
			AuthResponseDto storedUserDetails = objectMapper.readValue(s,AuthResponseDto.class);
			//AuthResponseDto storedUserDetails = (AuthResponseDto) valueOps.get(tokenKey);

			if (storedUserDetails == null) {
				log.error("User details not found for temp token: {}", token);
				throw new CustomException("INVALID_TOKEN", "Token invalid.");
			}

			if (claims.getExpiration().before(new Date())) {
				log.error("Token has expired for user: {}", username);
				throw new CustomException("TOKEN_EXPIRED", "Token has expired.");
			}

			//storedUserDetails.setSelectedTenantUuid(selectedTenantUuid);

			//Remove the key from preTenantSelect store after successful verification.
			stringRedisTemplate.delete(tokenKey);

			//Create a new token and store with the full tenant details that has selectedTenantId Info
			String postTenantSelectToken = generateToken(username);
			storedUserDetails.setToken(postTenantSelectToken);
			UUID uuid = storedUserDetails.getUserDetails().getUuid();
			//UUID uuid = UUID.fromString(uid.asText());
			User user = userRepo.findByUuid(uuid);
			List<Role> roles = roleRepo.getRolesByUuid(uuid);
			Role parentRole = roleRepo.findById(selectedTenantId).get();
			List<Role> tenantRoles = roleRepo.findRolesByParentRole(parentRole);
			List<Role> givenRoles = getCommonRoles(roles,tenantRoles);
			List<String> roleIds = givenRoles.stream().map(Role::getId).collect(Collectors.toList());
			storedUserDetails.setSelectedRoleIds(roleIds);
			List<Tenant> userTenants = user2TenantRepo.findTenantsByUser(user);
			List<Tenant> roleTenants = tenant2RoleRepo.findTenantByRole(parentRole);
			storedUserDetails.setSelectedTenantId(roleTenants.get(0).getId());
//
//			List<Tenant> tenants = tenantRepo.getTenantsByUuid(uuid);
//			Optional<Tenant> matchingTenant = tenants.stream()
//					.filter(tenant -> tenant.getUuid().equals(selectedTenantUuid))
//					.findFirst();
//			if (matchingTenant.isPresent()) {
//				Tenant tenantDetails = matchingTenant.get();
//				storedUserDetails.setSelectedTenant(tenantDetails);
//			}
			
			storedUserDetails.getUserDetails().setEmailId(null);
			storedUserDetails.getUserDetails().setPhoneNo(null);

			//Store the newly generated token.
			storeTokenAndUserDetails2(uuid, postTenantSelectToken, storedUserDetails);
			storedUserDetails.setMessage("Tenant selection was successful");
			storedUserDetails.setMessageCode("TENANT_SELECTED");
			log.info("Post TenantSelection Token validation successful for user: {}", username);
			return ResponseEntity.ok(storedUserDetails);
		} catch (Exception e) {
			log.error("Error validating token: {}", e.getMessage(), e);
			throw new CustomException("INVALID_TOKEN", "Error validating token.");
		}
	}

	public MessageResponseDto logout(UUID userId) {
		User user = userRepo.findByUuid(userId);
		log.info("Logging out user: {}", user.getUsername());

		String userIdString = userId.toString();

		// Retrieve the token from Redis using the userId as the key
		String userIdKey = userIdPrefix + userIdString;
		ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
		String token = (String) valueOps.get(userIdKey);
		MessageResponseDto messageResponseDto = new MessageResponseDto();
		if (token != null) {
			// Delete the token and user details from Redis
			stringRedisTemplate.delete(userIdKey);
			stringRedisTemplate.delete(pretenantselectPrefix + token);
			stringRedisTemplate.delete(tokenPrefix + token);
			log.debug("Logged out user: {}", userIdString);
			messageResponseDto = MessageResponseDto.builder().success(true).messageCode("LOG_OUT_SUCCESSFULLY").message("User was logged out successfully").build();
			return messageResponseDto;

		} else {
			log.warn("No token found for user: {}", userIdString);
			throw new CustomException("INVALID_TOKEN", "Token expired or invalid");
		}

	}

	/**
	 * Change password using password_change_token (from auth response when password_change_required is true).
	 * Validates token against Redis, verifies old password, updates to new password, then removes token from Redis.
	 */
	private static final String PASSWORD_PATTERN = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@$!%*?&_#^()\\-]).{8,}$";

	public MessageResponseDto changePassword(ChangePasswordRequestDto request) {
		if (!request.getNewPassword().matches(PASSWORD_PATTERN)) {
			throw new CustomException("INVALID_PASSWORD", "new_password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character");
		}
		UUID userUuid = request.getRequestInfo().getUserInfo().getUserDetails().getUuid();
		if (userUuid == null) {
			throw new CustomException("INVALID_REQUEST", "User details with uuid are required in requestInfo.");
		}
		String key = passChangeTokenPrefix + userUuid;
		String storedToken = stringRedisTemplate.opsForValue().get(key);
		if (storedToken == null || !storedToken.equals(request.getPasswordChangeToken())) {
			log.warn("Invalid or expired password_change_token for user: {}", userUuid);
			throw new CustomException("INVALID_PASSWORD_CHANGE_TOKEN", "Invalid or expired password change token.");
		}
		User user = userRepo.findByUuid(userUuid);
		if (user == null) {
			throw new CustomException("USER_NOT_FOUND", "User not found.");
		}
		if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
			log.warn("Old password mismatch for user: {}", userUuid);
			throw new CustomException("INVALID_OLD_PASSWORD", "Old password does not match.");
		}
		if (request.getOldPassword().equals(request.getNewPassword())) {
			log.warn("New password same as old password for user: {}", userUuid);
			throw new CustomException("NEW_PASSWORD_SAME_AS_OLD", "New password should not be same as old password.");
		}
		user.setPassword(passwordEncoder.encode(request.getNewPassword()));
		user.setPassChangeRequired(false);
		userRepo.save(user);
		stringRedisTemplate.delete(key);
		log.info("Password changed successfully for user: {}", userUuid);
		return MessageResponseDto.builder()
				.success(true)
				.message("Password changed successfully.")
				.messageCode("PASSWORD_CHANGED_SUCCESSFULLY")
				.build();
	}

	/**
	 * Self-service change password for an already-authenticated user.
	 * Identifies the user from requestInfo (populated by the auth filter from the bearer token),
	 * verifies the old password, then updates to the new password. No password_change_token is
	 * required — that gate is only used for the forced first-login flow in {@link #changePassword}.
	 */
	public MessageResponseDto changeOwnPassword(ChangeOwnPasswordRequestDto request) {
		if (!request.getNewPassword().matches(PASSWORD_PATTERN)) {
			throw new CustomException("INVALID_PASSWORD", "new_password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character");
		}
		UUID userUuid = request.getRequestInfo().getUserInfo().getUserDetails().getUuid();
		if (userUuid == null) {
			throw new CustomException("INVALID_REQUEST", "User details with uuid are required in requestInfo.");
		}
		User user = userRepo.findByUuid(userUuid);
		if (user == null) {
			throw new CustomException("USER_NOT_FOUND", "User not found.");
		}
		if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
			log.warn("Old password mismatch for user: {}", userUuid);
			throw new CustomException("INVALID_OLD_PASSWORD", "Old password does not match.");
		}
		if (request.getOldPassword().equals(request.getNewPassword())) {
			log.warn("New password same as old password for user: {}", userUuid);
			throw new CustomException("NEW_PASSWORD_SAME_AS_OLD", "New password should not be same as old password.");
		}
		user.setPassword(passwordEncoder.encode(request.getNewPassword()));
		user.setPassChangeRequired(false);
		userRepo.save(user);
		log.info("Password self-changed successfully for user: {}", userUuid);
		return MessageResponseDto.builder()
				.success(true)
				.message("Password changed successfully.")
				.messageCode("PASSWORD_CHANGED_SUCCESSFULLY")
				.build();
	}

	public ResponseEntity<?> authenticate2FA(@Valid UserAuthDto userauthdto) {
		String username = userauthdto.getUsername();
		String mobileOtp;
		String emailOtp;
		if(default2FAOtp){
			mobileOtp = otpDefault;
			emailOtp = otpDefault;
		}
		else{
			String Otp = RandomStringUtils.randomNumeric(otpLength);
			mobileOtp =Otp;
			emailOtp = Otp;
		}
		String token = generateToken(username);
		User user = userRepo.findByUsername(username);
		String tenantName = userauthdto.getSelectedTenantRoleName();
		String tenantId = null;
		if(tenantName != null){
			Tenant selectedTenant = tenantRepo.findByName(tenantName);
			Optional<User2TenantMap> user2TenantMapOpt = user2TenantRepo.findByUserAndTenant(user,selectedTenant);
			if(!user2TenantMapOpt.isPresent()){
				throw new CustomException("AUTHENTICATION_FAILED", "Authentication failed.");
			}
			if(selectedTenant != null){
				tenantId = selectedTenant.getId();
			}
			else {
				throw new CustomException("AUTHENTICATION_FAILED", "Authentication failed.");
			}

		}

		RegistrationInputDto inputDto = new RegistrationInputDto();
		BeanUtils.copyProperties(user, inputDto);
		inputDto.setUser_uuid(user.getUuid());
		List<Role> roles = roleRepo.getRolesByUuid(user.getUuid());
		inputDto.setRoleDetails(roles);
		List<Tenant> tenantlist = tenantRepo.getTenantsByUuid(user.getUuid());
		inputDto.setTenantDetails(tenantlist);
		RegistrationResponseDto response;
		response = RegistrationResponseDto.builder().token(token).mobileOtp(mobileOtp).emailOtp(emailOtp).emailOtpVerified(false).
				mobileOtpVerified(false).userDetails(inputDto).selectedTenantId(tenantId).build();
		store2FAOtpandUserDetails(token,response);
		OtpResponse otpResponse = OtpResponse.builder().emailOtpVerified(false).mobileOtpVerified(false).token(token).message("Otp sent successfully").messageCode("OTP_SENT").build();
		return ResponseEntity.ok(otpResponse);
	}

	private void store2FAOtpandUserDetails(String token, RegistrationResponseDto userDetails) {
		try {
			String tempTokenKey =  prefix2fa + token;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String s = objectMapper.writeValueAsString(userDetails);
			valueOps.set(tempTokenKey, s, Duration.ofSeconds(jwtExpirationTime));
		}
		catch (Exception e)
		{
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR","Server Error. Please try again later");
		}

	}
	public ResponseEntity<?> verify2FAOtp(OtpRequest otpRequest) {
		try {
			OtpResponse otpResponse = new OtpResponse();
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String tempToken = prefix2fa + otpRequest.getToken();
			String s = (String) valueOps.get(tempToken);
			RegistrationResponseDto response = objectMapper.readValue(s,RegistrationResponseDto.class);
			//RegistrationResponseDto response = (RegistrationResponseDto) valueOps.get(tempToken);
			if(response == null){
				throw new CustomException("INVALID_TOKEN", "Captcha Token is invalid .Please refresh captcha image");
			}
			ResponseEntity res = new ResponseEntity<>(HttpStatus.OK);

			if(mobileOtpEnabled && !emailOtpEnabled){
				if(otpRequest.getMobileOtp() != null){
					log.info("Only Mobile Otp is Enabled");
					String mobileOtp = otpRequest.getMobileOtp();

					if(mobileOtp.equals(response.getMobileOtp())){
						response.setMobileOtpVerified(true);
						store2FAOtpandUserDetails(otpRequest.getToken(),response);
						otpResponse.setMobileOtpVerified(true);
						res = userDtoResponse(response);
						stringRedisTemplate.delete(tempToken);
					}
					else{
						throw new CustomException("INVALID_MOBILE_OTP", "Incorrect mobile otp entered");
					}
				}
				return res;
			}
			else if(emailOtpEnabled && !mobileOtpEnabled){
				if(otpRequest.getEmailOtp() != null){
					log.info("Only Email Otp is Enabled");
					String emailOtp = otpRequest.getEmailOtp();

					if(emailOtp.equals(response.getEmailOtp())){
						response.setEmailOtpVerified(true);
						store2FAOtpandUserDetails(otpRequest.getToken(),response);
						otpResponse.setEmailOtpVerified(true);
						res = userDtoResponse(response);
						stringRedisTemplate.delete(tempToken);

					}
					else{
						throw new CustomException("INVALID_EMAIL_OTP", "Incorrect email otp entered");
					}

				}
				return res;
			} else if (emailOtpEnabled && mobileOtpEnabled) {

				if(otpRequest.getMobileOtp() != null){
					String mobileOtp = otpRequest.getMobileOtp();

					if(mobileOtp.equals(response.getMobileOtp())){
						response.setMobileOtpVerified(true);
						store2FAOtpandUserDetails(otpRequest.getToken(),response);
						otpResponse.setMobileOtpVerified(true);
					}
					else{
						throw new CustomException("INVALID_MOBILE_OTP", "Incorrect mobile otp entered");
					}
				}
				if(otpRequest.getEmailOtp() != null){
					String emailOtp = otpRequest.getEmailOtp();

					if(emailOtp.equals(response.getEmailOtp())){
						response.setEmailOtpVerified(true);
						store2FAOtpandUserDetails(otpRequest.getToken(),response);
						otpResponse.setEmailOtpVerified(true);

					}
					else{
						throw new CustomException("INVALID_EMAIL_OTP", "Incorrect email otp entered");
					}

				}

				if(response.isEmailOtpVerified() && response.isMobileOtpVerified()) {
					System.out.println("Both are verified");
					res =  userDtoResponse(response);
					stringRedisTemplate.delete(tempToken);
					return res;
				}
				else {
					return ResponseEntity.ok(otpResponse);
				}


			}
			else{
				throw new CustomException("OTP_NOT_ENABLED", "Both the otp as disabled");
			}
		}
		catch (Exception e)
		{
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR","Server Error. Please try again later");
		}


	}

	public ResponseEntity<?> userDtoResponse(RegistrationResponseDto response) {
		try {
			RegistrationInputDto userDto = response.getUserDetails();
			String username = userDto.getUsername();
			User userDetails = userRepo.findByUsername(username);
			AuthUserDto authUserDto = new AuthUserDto();
			BeanUtils.copyProperties(userDetails, authUserDto);
			// Don't expose hashed sensitive data
			authUserDto.setAadhaarNumber(null);
			authUserDto.setPanNumber(null);
			ObjectMapper mapper = new ObjectMapper();
			JsonNode jsonNode = mapper.valueToTree(userDetails);
			//UserResponseDto userDtoresponse;
			String tenantID = response.getSelectedTenantId();
			List<Tenant> tenants = tenantRepo.getTenantsByUuid(userDto.getUser_uuid());
			AuthResponseDto authResponseDto;
			if(tenantID != null){
				log.info("Tenant Name already specified");
				List<Role> tenantRoles = roleRepo.getRolesByUserAndTenant(userDetails.getUuid(),tenantID);
				List<String> roleIds = tenantRoles.stream().map(Role::getId).collect(Collectors.toList());
				Tenant tenant = tenantRepo.findById(tenantID).get();
				List<Role> roles = roleRepo.getRolesByUuid(userDto.getUser_uuid());

				boolean passChangeRequired = Boolean.TRUE.equals(userDetails.getPassChangeRequired());
				String passChangeToken = storePassChangeTokenIfRequired(userDetails);
				authResponseDto = AuthResponseDto.builder().token(response.getToken()).userDetails(authUserDto).
						selectedTenantId(tenant.getId()).selectedRoleIds(roleIds).emailOtpRequired(false).mobileOtpRequired(false).message("User authenticated successfully").messageCode("AUTHENTICATION_SUCCESSFUL").passwordChangeRequired(passChangeRequired).passwordChangeToken(passChangeToken).build();
				storeTokenAndUserDetails2(userDetails.getUuid(), response.getToken(), authResponseDto);

			}
			else{
				log.info("Tenant name not specified");
				List<Role> roles = roleRepo.getRolesByUuid(userDto.getUser_uuid());
				//If user belongs to only one tenantanization send the response with selectedTenantUuId info.
				if(userDetails.getUser2TenantMap().size()==1){
					List<Role> tenantRoles = roleRepo.getRolesByUserAndTenant(userDetails.getUuid(),userDetails.getUser2TenantMap().get(0).getTenant().getId());
					List<String> roleIds = tenantRoles.stream().map(Role::getId).collect(Collectors.toList());
					boolean passChangeRequired = Boolean.TRUE.equals(userDetails.getPassChangeRequired());
					String passChangeToken = storePassChangeTokenIfRequired(userDetails);
					authResponseDto = AuthResponseDto.builder().token(response.getToken()).userDetails(authUserDto).
							selectedTenantId(userDetails.getUser2TenantMap().get(0).getTenant().getId()).
							selectedRoleIds(roleIds).emailOtpRequired(false).mobileOtpRequired(false).message("User authenticated successfully").messageCode("AUTHENTICATION_SUCCESSFUL").passwordChangeRequired(passChangeRequired).passwordChangeToken(passChangeToken).build(); //.usertenantDetails(userDetails.getUser2TenantMap()).userroleDetails(userDetails.getUser2RoleMap()).build(); //.roleDetails(roles).tenantDetails(tenants).build();
					storeTokenAndUserDetails2(userDetails.getUuid(), response.getToken(), authResponseDto);

				} else {
					// If user belongs to multiple tenants
					List<String> roleIds = roles.stream().map(Role::getId).collect(Collectors.toList());
					boolean passChangeRequired = Boolean.TRUE.equals(userDetails.getPassChangeRequired());
					String passChangeToken = storePassChangeTokenIfRequired(userDetails);
					authResponseDto = AuthResponseDto.builder().token(response.getToken()).userDetails(authUserDto).emailOtpRequired(false).mobileOtpRequired(false).selectedRoleIds(roleIds).message("User authenticated successfully").messageCode("AUTHENTICATION_SUCCESSFUL").passwordChangeRequired(passChangeRequired).passwordChangeToken(passChangeToken).build();

					//Store the token in a temporary store in redis. Later use this token to accept the correct tenant selection.
					storePreSelectTenantTokenDetails2(response.getToken(),authResponseDto);
				}
			}
			log.info("Authentication successful for user: {}", username);
			return ResponseEntity.ok(authResponseDto);
		}
		catch (Exception e)
		{
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR","Server Error. Please try again later");
		}
	}

	public OtpResponse resendOtp(Map<String,String> token){
		try {
			String tokenName = token.get("token");
			String tempTokenKey =  register_prefix + tokenName;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String s = (String) valueOps.get(tempTokenKey);
			RegistrationResponseDto storedUserDetails = objectMapper.readValue(s, RegistrationResponseDto.class);
			String mobileOtp = storedUserDetails.getMobileOtp();
			String emailOtp = storedUserDetails.getEmailOtp();
			//Send OTP

//			if (default2FAOtp) {
//				mobileOtp = otpDefault;
//				emailOtp = otpDefault;
//				if(sameOtpEmailAndMobile){
//					emailOtp = mobileOtp;
//				}
//			} else {
//				mobileOtp = RandomStringUtils.randomNumeric(otpLength);
//				emailOtp = RandomStringUtils.randomNumeric(otpLength);
//				if(sameOtpEmailAndMobile){
//					emailOtp = mobileOtp;
//				}
//				//send the otp
//
//			}
			String newToken = generateToken("NEWTOKEN");
			RegistrationResponseDto response;
			response = RegistrationResponseDto.builder().token(newToken).mobileOtp(mobileOtp).emailOtp(emailOtp).emailOtpVerified(false).
					mobileOtpVerified(false).userDetails(storedUserDetails.getUserDetails()).build();
			stringRedisTemplate.delete(tempTokenKey);
			storeOtpandUserDetails(newToken, response);
			OtpResponse register = OtpResponse.builder().emailOtpVerified(false).mobileOtpVerified(false).token(newToken).messageCode("OTP_SENT").message("Otp sent successfully").build();
			return register;

		}catch (Exception e){
			throw new CustomException("OTP_NOT_SENT", "Invalid credentials. plz try again");
		}

	}

	private void storeOtpandUserDetails(String token, RegistrationResponseDto userDetails) {
		try {
			String tempTokenKey =  register_prefix + token;
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String s = objectMapper.writeValueAsString(userDetails);
			valueOps.set(tempTokenKey, s, Duration.ofSeconds(jwtExpirationTime));
		}
		catch (Exception e)
		{
			e.printStackTrace();
			throw new CustomException("SERVER_ERROR","Server Error. Please try again later");
		}
	}

	/*
	 * This method resets the password to the default.
	 */
	public UserMessageDto adminResetPassword(AuthUserDto userDto) {
		String username = userDto.getUsername();
	    if (username == null || username.trim().isEmpty()) {
	        throw new CustomException("USERNAME_REQUIRED", "Username is mandatory.");
	    }

	    User existUser = Optional.ofNullable(userRepo.findByUsername(username))
	        .orElseThrow(() -> new CustomException("INVALID_USERNAME", "Please check the username."));

	    existUser.setPassword(passwordEncoder.encode(defaultPassword));
	    existUser.setPwdResetByAdmin(true);
	    userRepo.save(existUser);

	    return UserMessageDto.builder()
	        .messageCode("PASSWORD_RESET_SUCCESSFUL")
	        .message("Password reset successfully")
	        .build();
	}

	/*
	 * This method updates the password when the admin has reset it to the default.
	 */
	public ResponseUpdatePasswordV2 passwordUpdate(UpdatePassword updatePassword) {
		try {
			String newpasswod = updatePassword.getNewPassword();
			String confirmNewpasswod = updatePassword.getConfirmPassword();
			ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
			String tempTokenKey = adminResetPwd_prefix + updatePassword.getToken();

			String s = (String) valueOps.get(tempTokenKey);

			if (s == null || s.isEmpty()) {
				throw new CustomException("INVALID_TOKEN", "Token was invalid or expired");
			}

			if (!newpasswod.equals(confirmNewpasswod)) {
				throw new CustomException("PASSWORD_MISMATCHED", "Entered Password Not Matched");
			}

			User user = userRepo.findByUuid(UUID.fromString(s));

			String updatedPassword = passwordEncoder.encode(newpasswod);
			user.setPassword(updatedPassword);
			user.setPwdResetByAdmin(false);
			
			userRepo.save(user);
			stringRedisTemplate.delete(tempTokenKey);
			ResponseUpdatePasswordV2 responseDto = ResponseUpdatePasswordV2.builder().success(true)
					.message("Password Updated Successfully").messageCode("PASSWORD_UPDATED").build();
			return responseDto;

		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw new CustomException("SERVER_ERROR", "Server error occured while creation. please try again");

		}
	}

}
