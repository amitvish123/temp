package org.bel.census.employee.service;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.bel.census.employee.dto.*;
import org.bel.census.employee.dto.RequestInfo;
import org.bel.census.employee.dto.UserDto;
import org.bel.census.employee.entity.*;
import org.bel.census.employee.repository.EmployeeRepository;
import org.bel.census.employee.repository.IdentificationParticularRepo;
import org.bel.census.employee.util.*;
import org.bel.userservice.dto.*;
import org.bel.userservice.dto.UserMessageDto;
import org.bel.userservice.entity.*;
import org.bel.userservice.entity.Role;
import org.bel.userservice.entity.Tenant;
import org.bel.userservice.repository.*;
import org.bel.userservice.service.UserService;
import org.bel.userservice.util.SensitiveDataUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import utility.CommonUtils;

@Service
@Slf4j
public class EmployeeService {

	@Autowired
	private EmployeeRepository employeeRepository;

	@Autowired
	private IdentificationParticularRepo identificationRepo;

//	@Autowired
//	private RestTemplate restTemplate;

	@Autowired
	private ObjectMapper objectMapper;

//	@Value("${pf.user.host}")
//	private String userHost;
//
//	@Value("${pf.user.ctx}")
//	private String userCtx;
//
//	@Value("${pf.user.update}")
//	private String user_update;
//
//	@Value("${pf.user.create}")
//	private String user_create;

	@Value("${template.header}")
	private String template;

	@Value("${network.level.call}")
	private boolean networkCall;
	
//	@Value("${pf.user.activation.activate}")
//	private String activate;
//	
//	@Value("${pf.user.activation.activateVerifyOtp}")
//	private String activateVerifyOtp;
	
	@Value("${page.limit}")
	private int pageLimit;

//	@Autowired
//	private UserController userController;
	
	@Autowired
	private UserService userService;
	
//	@Autowired
//	private UserRepo userRepo;

	@Autowired
	private Validator validator;

//	@Autowired
//	private EntityManager entityManager;

	@Autowired
	private CommonUtils commonUtils;

	@Autowired
	private RoleRepo roleRepo;

	@Autowired
	private TenantRepo tenantRepo;

	@Autowired
	private UserRepo userRepo;

	@Autowired
	private User2RoleRepo user2RoleRepo;

	@Autowired
	private User2TenantRepo user2TenantRepo;

	@Value("${auth.defaultPassword}")
	private String defaultPassword;

	public List<String> getHeaders() {
		return Arrays.stream(template.split(",")).map(String::trim) // Trim spaces around each header
				.collect(Collectors.toList());
	}
	
	public EmployeeResponseDto createEmployee(RegistrationRequestDto registrationDto) {
		List<UserDto> users = registrationDto.getRegistrationDto().stream().map(this::convertToUserDto).collect(Collectors.toList());
		return processUserCreation(users, registrationDto.getRequestInfo().getUserInfo().getUserDetails().getUuid());
	}

	private UserDto convertToUserDto(RegistrationInputDto2 regDto) {
		return UserDto.builder().firstName(regDto.getFirstName()).lastName(regDto.getLastName())
				.emailId(regDto.getEmailId()).lgdCode(regDto.getLgdCode()).phoneNo(regDto.getPhoneNo()).build();
	}

	public EmployeeResponseDto createUsersAndEmployees(MultipartFile file, RequestInfo requestInfo, String actionType,
													   String deleteTestUsers) throws IOException, InvalidDataException {
		if ("DELETE_AND_UPDATE".equals(actionType)) {
			boolean shouldDeleteTestUsers = Boolean.parseBoolean(deleteTestUsers);
			commonUtils.clearRepositoryData(userRepo, shouldDeleteTestUsers);
		}
		List<UserDto> users = parseAndValidateExcelFile1(file, requestInfo.getUserInfo().getSelectedTenantId());
		return processUserCreation(users, requestInfo.getUserInfo().getUserDetails().getUuid());
	}

	private EmployeeResponseDto processUserCreation(List<UserDto> users, UUID userLogUuid) {
		List<UserDto> existingUsers = new ArrayList<>();
		List<UserDto> newUsers = new ArrayList<>();
		List<UserDto> creationFailedUsers = new ArrayList<>();

		Set<String> usersPan = users.stream()
				.map(UserDto::getPanNumber)
				.collect(Collectors.toSet());
		Set<String> usersAadhaar = users.stream()
				.map(UserDto::getAadhaarNumber)
				.collect(Collectors.toSet());
		Set<String> usersPhoneNo = users.stream()
				.map(UserDto::getPhoneNo)
				.collect(Collectors.toSet());
		boolean duplicateAadhaar = usersPan.size() != users.size();
		boolean duplicatePan = usersAadhaar.size() != users.size();
		boolean duplicatePhoneNo = usersPhoneNo.size() != users.size();

		for (UserDto user : users) {
			try {
				// to create the users
				if(userRepo.existsByUsername(user.getEmailId())){
					updateUser(user);
					existingUsers.add(user);
					continue;
				}
				User userDetails = createUser(user);

				JsonNode userJsonNode = objectMapper.valueToTree(userDetails);

				List<Role> selectedRoles = new ArrayList<>();
				List<Tenant> selectedTenants = new ArrayList<>();

				if(user.getRoleId() != null){
					Optional<Role> roleOpt = roleRepo.findById(user.getRoleId());
					roleOpt.ifPresent(selectedRoles::add);
				} else {
                    userRepo.delete(userDetails);
                    throw new CustomException("INVALID_INPUT", "Invalid Tenant ID or specified user role not found for the given Tenant ID.");
                }

				if(user.getTenantId() != null){
					Optional<Tenant> tenantOpt = tenantRepo.findById(user.getTenantId());
					tenantOpt.ifPresent(selectedTenants::add);
				}

				UserResponseDto requestDto = new UserResponseDto();
				requestDto.setUserDetails(userJsonNode);
				requestDto.setSelectedRoleDetails(selectedRoles);
				requestDto.setSelectedTenantDetails(selectedTenants);

				// to update the user roles and tenants
				userService.updateUser(requestDto);

				createAndSaveEmployee(user, userDetails, userLogUuid);
				user.setCreationDescription("Creation completed successfully.");
				newUsers.add(user);
			} catch (CustomException | utility.CustomException e) {
				handleCustomException(user, e, existingUsers, creationFailedUsers);
			} catch (Exception e) {
				handleGenericException(user, e, creationFailedUsers);
			}
		}

//		EmployeeResponseDto employeeResponseDto = buildEmployeeResponse(users.size(), newUsers, existingUsers, creationFailedUsers);
//		String finalMessage = employeeResponseDto.getFinalMessage();
//		String f_message = finalMessage + " ,Duplicate Aadhaar No.: " + duplicateAadhaar +
//				" ,Duplicate Pan No.: " + duplicatePan + " ,Duplicate Phone No. " + duplicatePhoneNo + ".";
//		employeeResponseDto.setFinalMessage(f_message);
		return buildEmployeeResponse(users.size(), newUsers, existingUsers, creationFailedUsers);
	}

	private void updateUser(UserDto user) {
		User existingUser = userRepo.findByUsername(user.getEmailId());

		// Update fields except emailId and username
		existingUser.setFirstName(user.getFirstName());
		existingUser.setLastName(user.getLastName());
		existingUser.setPhoneNo(user.getPhoneNo());
		existingUser.setAadhaarNumber(SensitiveDataUtil.hash(user.getAadhaarNumber()));
		existingUser.setPanNumber(SensitiveDataUtil.hash(user.getPanNumber()));


		// Same pattern as createUser flow
		JsonNode userJsonNode = objectMapper.valueToTree(existingUser);

		List<Role> selectedRoles = new ArrayList<>();
		List<Tenant> selectedTenants = new ArrayList<>();

		if (user.getRoleId() != null) {
			Optional<Role> roleOpt = roleRepo.findById(user.getRoleId());
			roleOpt.ifPresent(selectedRoles::add);
		} else {
			throw new CustomException("INVALID_INPUT", "Invalid Tenant ID or specified user role not found for the given Tenant ID.");
		}

		if (user.getTenantId() != null) {
			Optional<Tenant> tenantOpt = tenantRepo.findById(user.getTenantId());
			tenantOpt.ifPresent(selectedTenants::add);
		}

		UserResponseDto requestDto = new UserResponseDto();
		requestDto.setUserDetails(userJsonNode);
		requestDto.setSelectedRoleDetails(selectedRoles);
		requestDto.setSelectedTenantDetails(selectedTenants);

		userService.updateUser(requestDto);

		log.info("User updated successfully: {}", user.getEmailId());
	}

	private void createAndSaveEmployee(UserDto user, User newUser, UUID userLogUuid) {
//		Optional<User> newUser = employeeRepository.findByUserUuid(userUuid);
		UserV1 userLog = UserV1.builder().uuid(userLogUuid).build();

		if (user.getLgdCodes() != null) {
			for (String lgdCode : user.getLgdCodes()){
				if (!identificationRepo.existByLgdCode(Long.valueOf(lgdCode))){
					userRepo.delete(newUser);
					throw new CustomException("INVALID_LGD_CODE", "Invalid Lgd code.");
				}
				UserAllotment userAllotment = UserAllotment.builder().userDetails(newUser).lgd_code(lgdCode)
						.auditDetails(PfUtil.generateAuditDetails(userLog, true, null)).build();
				employeeRepository.save(userAllotment);
			}
		}
	}

	private void handleCustomException(UserDto user, RuntimeException e, List<UserDto> existingUsers,
			List<UserDto> creationFailedUsers) {
		if (e instanceof CustomException) {
			CustomException ce = (CustomException) e;

			if ("Username already exists".equalsIgnoreCase(ce.getCode())) {
				log.warn("User already exists: {}", user.getFirstName());
				existingUsers.add(user);
			} else if (ce.getMessage() != null && !ce.getMessage().isEmpty()) {
				log.error("Specific error: {}", ce.getMessage());
				user.setCreationDescription(ce.getMessage());
				creationFailedUsers.add(user);
			}

		}
		if (e instanceof utility.CustomException) {
			utility.CustomException ce = (utility.CustomException) e;

			if ("Username already exists".equalsIgnoreCase(ce.getCode())) {
				log.warn("User already exists: {}", user.getFirstName());
				existingUsers.add(user);
			} else if (ce.getMessage() != null && !ce.getMessage().isEmpty()) {
				log.error("Specific error: {}", ce.getMessage());
				user.setCreationDescription(ce.getMessage());
				creationFailedUsers.add(user);
			}
		}
	}

	private void handleGenericException(UserDto user, Exception e, List<UserDto> creationFailedUsers) {
		log.error("Unexpected exception while creating user '{}': {}", user.getFirstName(), e.getMessage(), e);
		String message = extractUserFriendlyMessage(e);
		user.setCreationDescription(message);
		creationFailedUsers.add(user);
	}

	private String extractUserFriendlyMessage(Exception e) {
		String msg = e.getMessage();
		if (msg == null) return "An unexpected error occurred during user creation.";

		String msgLower = msg.toLowerCase();
		if (msgLower.contains("duplicate key") || msgLower.contains("unique constraint")) {
			if (msgLower.contains("pan_number") || msgLower.contains("pf_pan_number")) {
				return "PAN number already exists for another user.";
			}
			if (msgLower.contains("aadhaar_number") || msgLower.contains("pf_aadhaar_number")) {
				return "Aadhaar number already exists for another user.";
			}
			if (msgLower.contains("phone_no") || msgLower.contains("pf_phone_no")) {
				return "Phone number already exists for another user.";
			}
			if (msgLower.contains("email_id") || msgLower.contains("pf_email_id")) {
				return "Email ID already exists for another user.";
			}
			if (msgLower.contains("username")) {
				return "Username already exists for another user.";
			}
			return "A duplicate value was found. Please check the input data.";
		}
		return "An unexpected error occurred during user creation.";
	}

	private void maskSensitiveFields(List<UserDto> users) {
		for (UserDto u : users) {
			u.setAadhaarNumber(SensitiveDataUtil.maskAadhaar(u.getAadhaarNumber()));
			u.setPanNumber(SensitiveDataUtil.maskPan(u.getPanNumber()));
		}
	}

	private EmployeeResponseDto buildEmployeeResponse(int totalUsers, List<UserDto> newUsers,
			List<UserDto> existingUsers, List<UserDto> creationFailedUsers) {
		// Mask sensitive data before returning in response
		maskSensitiveFields(newUsers);
		maskSensitiveFields(existingUsers);
		maskSensitiveFields(creationFailedUsers);

		String message = "Total Users : " + totalUsers + " ,new Users : " + newUsers.size() + " ,existingUsers : "
				+ existingUsers.size() + " ,creationFailedUsers : " + creationFailedUsers.size();
		if (!creationFailedUsers.isEmpty() && creationFailedUsers.get(0).getCreationDescription() != null) {
			message += " ,Failed Email: " + creationFailedUsers.get(0).getEmailId()
					+ " ,Reason: " + creationFailedUsers.get(0).getCreationDescription();
		}
		return EmployeeResponseDto.builder()
				.totalUsersSentForCreation(totalUsers)
				.totalUsersNotCreated(creationFailedUsers.size())
				.totalUsersCreated(newUsers.size())
				.usersCreated(newUsers)
				.usersCreationFailed(creationFailedUsers)
				.totalExistingUsers(existingUsers.size())
				.existingUserDetails(existingUsers)
				.finalMessage(message)
				.build();
	}

	private User createUser(UserDto userDetails) throws Exception {
		try {
			RegistrationInputDto registrationData = createRegistrationDto(userDetails);
			return networkCall ? null : createUserViaController(registrationData);
		} catch (HttpClientErrorException | HttpServerErrorException e) {
			throw handleHttpException(e);
		} catch (CustomException | utility.CustomException e) {
			throw e;
		}catch (Exception e) {
			log.error("An unexpected error occurred: {}", e.getMessage(), e);
			throw e;
		}
	}

//	private UUID createUserViaRestTemplate(RegistrationInputDto2 registrationData) throws Exception {
//		String url = userHost + userCtx + user_create;
//
//		HttpHeaders headers = new HttpHeaders();
//		headers.setContentType(MediaType.APPLICATION_JSON);
//		HttpEntity<RegistrationInputDto2> requestEntity = new HttpEntity<>(registrationData, headers);
//
//		ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity,
//				String.class);
//
//		if (responseEntity.getStatusCode() != HttpStatus.CREATED) {
//			log.warn("User creation failed.");
//			throw new CustomException("INVALID_INPUT", "User creation failed.");
//		}
//
//		UserMessageDto userMessage = objectMapper.readValue(responseEntity.getBody(), UserMessageDto.class);
//		return userMessage.getUser().getUuid();
//	}

	private User createUserViaController(RegistrationInputDto registrationData) throws Exception {
		if (!validateUser(registrationData)) {
			log.error("Invalid Input Data: {}", registrationData);
		}

		UserMessageDto responseEntity = userService.createUser(registrationData);
//		entityManager.detach(((UserMessageDto) responseEntity.getBody()).getUserV1());
//		return ((UserMessageDto) responseEntity.getBody()).getUserV1().getUuid();
		return responseEntity.getUser();
	}

	private CustomException handleHttpException(HttpStatusCodeException e) throws IOException {
		try {
			JsonNode jsonNode = objectMapper.readTree(e.getResponseBodyAsString());
			String code = jsonNode.get("code").asText();
			String message = jsonNode.get("message").asText();
			Map<String, String> errors = parseErrors(jsonNode);

			log.error("Parsed error from user service: code={}, message={}, errors={}", code, message, errors);
			throw new CustomException(code, message, errors);
		} catch (IOException ioException) {
			log.error("Failed to parse custom exception from user service response: {}", e.getResponseBodyAsString(),
					ioException);
			throw new CustomException("USER_SERVICE_ERROR", "Error response from user service: " + e.getMessage());
		}
	}

	private Map<String, String> parseErrors(JsonNode jsonNode) {
		Map<String, String> errors = new HashMap<>();
		if (jsonNode.has("errors")) {
			JsonNode errorsNode = jsonNode.get("errors");
			errorsNode.fields().forEachRemaining(entry -> errors.put(entry.getKey(), entry.getValue().asText()));
		}
		return errors;
	}

	private RegistrationInputDto createRegistrationDto(UserDto userDetails) {
		// Common registration data
		String firstName = userDetails.getFirstName();
		String lastName = userDetails.getLastName();
		String phoneNo = userDetails.getPhoneNo();
		String emailId = userDetails.getEmailId();

		// Create RegistrationInputDto2 for REST template approach
		return RegistrationInputDto.builder()
				.firstName(firstName)
				.lastName(lastName)
				.phoneNo(phoneNo)
				.username(emailId)
				.emailId(emailId)
				.aadhaarNumber(userDetails.getAadhaarNumber())
				.panNumber(userDetails.getPanNumber())
				.designation(userDetails.getDesignation())
				.organisation(userDetails.getOrganisation())
				.password(defaultPassword)
				.build();

	}


	private List<UserDto> parseAndValidateExcelFile1(MultipartFile file, String tenantId) throws IOException, InvalidDataException {
		List<UserDto> users = new ArrayList<>();

		Set<String> uniqueEmails    = new HashSet<>();
		Map<String, String> uniquePhones  = new HashMap<>();
		Map<String, String> uniqueAadhaar = new HashMap<>();
		Map<String, String> uniquePan     = new HashMap<>();

		List<String> validationErrors = new ArrayList<>();
		Set<Integer> errorRows        = new HashSet<>();

		try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
			Sheet sheet = workbook.getSheetAt(0);


			Row headerRow = sheet.getRow(0);
			if (headerRow == null) {
				throw new InvalidDataException("Header row is missing.");
			}
			validateHeaders(headerRow);

			List<String> expectedHeaders = getHeaders();
			Map<String, Integer> headerMap = commonUtils.buildHeaderIndexMap(headerRow, expectedHeaders);

			// Parse rows
			for (Row row : sheet) {
				if (row.getRowNum() == 0) continue;

				int rowNum = row.getRowNum() + 1;

				UserDto user = parseRowToUser(row, headerMap, tenantId);

				// Check if user has a valid email — unchanged
				if (user == null || isNullOrEmpty(user.getEmailId())) {
					log.warn("User has null or empty email, skipping: {}", user);
					continue;
				}

				String email   = user.getEmailId();
				String phone   = user.getPhoneNo();
				String aadhaar = user.getAadhaarNumber();
				String pan     = user.getPanNumber();

				// Name validation — reject special characters
				String namePattern = "^[A-Za-z0-9\\s_.'-]+$";
				if (!isNullOrEmpty(user.getFirstName()) && !user.getFirstName().matches(namePattern)) {
					validationErrors.add(
							"Row " + rowNum + ": First Name '" + user.getFirstName()
									+ "' contains invalid special characters."
					);
					errorRows.add(rowNum);
				}
				if (!isNullOrEmpty(user.getLastName()) && !user.getLastName().matches(namePattern)) {
					validationErrors.add(
							"Row " + rowNum + ": Last Name '" + user.getLastName()
									+ "' contains invalid special characters."
					);
					errorRows.add(rowNum);
				}

				//duplicate email check
				if (uniqueEmails.contains(email)) {
					validationErrors.add(
							"Duplicate Email ID '" + email + "'."
					);
					errorRows.add(rowNum);
					continue;
				}

				//duplicate phone check
				if (!isNullOrEmpty(phone) && uniquePhones.containsKey(phone)) {
					validationErrors.add(
							"User '" + email + "' has duplicate Phone No '" + phone
									+ "' — already used by user '" + uniquePhones.get(phone) + "'."
					);
					errorRows.add(rowNum);
				}

				//duplicate aadhaar check
				if (!isNullOrEmpty(aadhaar) && uniqueAadhaar.containsKey(aadhaar)) {
					validationErrors.add(
							"User '" + email + "' has duplicate Aadhaar No '" + aadhaar
									+ "' — already used by user '" + uniqueAadhaar.get(aadhaar) + "'."
					);
					errorRows.add(rowNum);
				}

				//duplicate pan check
				if (!isNullOrEmpty(pan) && uniquePan.containsKey(pan)) {
					validationErrors.add(
							"User '" + email + "' has duplicate PAN No '" + pan
									+ "' — already used by user '" + uniquePan.get(pan) + "'."
					);
					errorRows.add(rowNum);
				}

				// only add if no errors for this row
				if (!errorRows.contains(rowNum)) {
					uniqueEmails.add(email);
					if (!isNullOrEmpty(phone))   uniquePhones.put(phone, email);
					if (!isNullOrEmpty(aadhaar)) uniqueAadhaar.put(aadhaar, email);
					if (!isNullOrEmpty(pan))     uniquePan.put(pan, email);
					users.add(user);
				}
			}
		}



		if (!validationErrors.isEmpty()) {
			throw new CustomException("DUPLICATE_USER", String.join(" | ", validationErrors));
		}

		return users;
	}


	private List<UserDto> parseAndValidateExcelFile(MultipartFile file, String tenantId) throws IOException, InvalidDataException {
		List<UserDto> users = new ArrayList<>();
		Set<String> uniqueIdentifiers = new HashSet<>(); // To track unique email/phone

		try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
			Sheet sheet = workbook.getSheetAt(0);

			// Validate headers
			Row headerRow = sheet.getRow(0);
			if (headerRow == null) {
				throw new InvalidDataException("Header row is missing.");
			}
			validateHeaders(headerRow);

			List<String> expectedHeaders = getHeaders();
			Map<String, Integer> headerMap = commonUtils.buildHeaderIndexMap(headerRow, expectedHeaders);

			// Parse rows
			for (Row row : sheet) {
				if (row.getRowNum() == 0)
					continue; // Skip header row
				UserDto user = parseRowToUser(row, headerMap, tenantId);
				
				// Check if user has a valid email
	            if (user == null || isNullOrEmpty(user.getEmailId())) {
	                log.warn("User has null or empty email, skipping: {}", user);
	                continue; // Skip invalid user data
	            }

				// Check for duplicates (using email or phone number as the identifier)
				//String identifier = user.getPhoneNo(); // Use email as a unique identifier
				String identifier = user.getEmailId(); // Use email as a unique identifier
				if (uniqueIdentifiers.contains(identifier)) {
					log.warn("Duplicate user found: {}", user);
					throw new CustomException("DUPLICATE_USER",
							//"Duplicate user detected with the Phone No: " + identifier);
					        "Duplicate user detected with the Email Id: " + identifier);
//                    continue; // Skip this row
				}
				uniqueIdentifiers.add(identifier); // Mark as processed

				users.add(user);
			}
		}
		return users;
	}
	
	// Helper method to check if a string is null or empty
	private boolean isNullOrEmpty(String str) {
	    return str == null || str.trim().isEmpty();
	}

	private void validateHeaders(Row headerRow) throws InvalidDataException {
		for (int i = 0; i < getHeaders().size(); i++) {
			Cell cell = headerRow.getCell(i);
			if (cell == null) {
				throw new InvalidDataException("Missing header column at position " + (i + 1)
						+ ". Expected: " + getHeaders().get(i) + ". Required headers: " + getHeaders());
			}
			String header = cell.getStringCellValue().trim();
			if (!header.equalsIgnoreCase(getHeaders().get(i))) {
				throw new InvalidDataException("Invalid Excel template. Expected headers: " + getHeaders());
			}
		}
	}

	private UserDto parseRowToUser(Row row, Map<String, Integer> headerMap, String tenantId) {
		String firstName = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "First Name"));
		String lastName = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Last Name"));
		String phoneNo = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Phone No"));
		String emailId = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Email ID"));
		String roleName = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "RoleId"));
		String aadhaarNumber = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Aadhaar No"));
		String panNumber  = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Pan No"));
		String organisation =  commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Organization"));
		String designation =  commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Designation"));


        String roleId = roleRepo.getRoleIdByTenantId(roleName, tenantId);

        return UserDto.builder()
				.firstName(firstName)
				.lastName(lastName)
				.phoneNo(phoneNo)
                .emailId(emailId)
				.tenantId(tenantId)
				.roleId(roleId)
				.aadhaarNumber(aadhaarNumber)
				.panNumber(panNumber)
				.organisation(organisation)
				.designation(designation)
				.build();
	}

	public boolean validateUser(RegistrationInputDto registrationData1) {
		Set<ConstraintViolation<RegistrationInputDto>> violations = validator.validate(registrationData1);
		if (!violations.isEmpty()) {
			StringBuilder errorMessage = new StringBuilder();
			for (ConstraintViolation<RegistrationInputDto> violation : violations) {
				errorMessage.append(violation.getMessage()).append("; ");
			}
			throw new IllegalArgumentException(errorMessage.toString());
		}
		return true;
	}
	
//	public OtpResponse userRegistration(ActivateDto activateDto) throws Exception {
//		// TODO Auto-generated method stub
//		try {
//
//			String url = userHost + userCtx + activate;
//
//			HttpHeaders headers = new HttpHeaders();
//			headers.setContentType(MediaType.APPLICATION_JSON);
//			HttpEntity<ActivateDto> requestEntity = new HttpEntity<>(activateDto, headers);
//
//			ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity,
//					String.class);
//
//			if (responseEntity.getStatusCode() != HttpStatus.OK) {
//				log.warn("User activation failed.");
//				throw new CustomException("INVALID_INPUT", "User activation failed.");
//			}
//
//			OtpResponse response = objectMapper.readValue(responseEntity.getBody(), OtpResponse.class);
//			return response;
//		} catch (HttpClientErrorException | HttpServerErrorException e) {
//			throw handleHttpException(e);
//		} catch (CustomException e) {
//			throw e;
//		} catch (Exception e) {
//			log.error("An unexpected error occurred: {}", e.getMessage(), e);
//			throw e;
//		}
//	}
	
//	public OtpResponse activateOtpCheck(OtpRequest otpRequest) throws IOException {
//		// TODO Auto-generated method stub
//		try {
//
//			String url = userHost + userCtx + activateVerifyOtp;
//
//			HttpHeaders headers = new HttpHeaders();
//			headers.setContentType(MediaType.APPLICATION_JSON);
//			HttpEntity<OtpRequest> requestEntity = new HttpEntity<>(otpRequest, headers);
//
//			ResponseEntity<String> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity,
//					String.class);
//
//			if (responseEntity.getStatusCode() != HttpStatus.OK) {
//				log.warn("User Otp verification failed.");
//				throw new CustomException("INVALID_INPUT", "User Otp verification failed.");
//			}
//
//			OtpResponse response = objectMapper.readValue(responseEntity.getBody(), OtpResponse.class);
//			return response;
//		} catch (HttpClientErrorException | HttpServerErrorException e) {
//			throw handleHttpException(e);
//		} catch (CustomException e) {
//			throw e;
//		} catch (Exception e) {
//			log.error("An unexpected error occurred: {}", e.getMessage(), e);
//			throw e;
//		}
//	}

	public List<UserAllotment> employeeSearch(SearchDto searchDto) {
		// TODO Auto-generated method stub
//		Specification<Employee> specification = Specification.where(null);
//
//		// Add search criteria based on fields in the User entity (mapped via Employee)
//		if (searchDto.getSearchDto().getFirstName() != null && !searchDto.getSearchDto().getFirstName().isEmpty()) {
//			specification = specification.and((root, query, criteriaBuilder) -> criteriaBuilder
//					.equal(root.join("userDetails").get("firstName"), searchDto.getSearchDto().getFirstName()));
//		}
//		if (searchDto.getSearchDto().getLastName() != null && !searchDto.getSearchDto().getLastName().isEmpty()) {
//			specification = specification.and((root, query, criteriaBuilder) -> criteriaBuilder
//					.equal(root.join("userDetails").get("lastName"), searchDto.getSearchDto().getLastName()));
//		}
//		if (searchDto.getSearchDto().getPhoneNo() != null && !searchDto.getSearchDto().getPhoneNo().isEmpty()) {
//			specification = specification.and((root, query, criteriaBuilder) -> criteriaBuilder
//					.equal(root.join("userDetails").get("phoneNo"), searchDto.getSearchDto().getPhoneNo()));
//		}
//		if (searchDto.getSearchDto().getEmailId() != null && !searchDto.getSearchDto().getEmailId().isEmpty()) {
//			specification = specification.and((root, query, criteriaBuilder) -> criteriaBuilder
//					.equal(root.join("userDetails").get("emailId"), searchDto.getSearchDto().getEmailId()));
//		}
//		if (searchDto.getSearchDto().getLgdCode() != null && !searchDto.getSearchDto().getLgdCode().isEmpty()) {
//			specification = specification.and((root, query, criteriaBuilder) -> criteriaBuilder
//					.equal(root.get("lgd_code"), searchDto.getSearchDto().getLgdCode()));
//		}

		// Set default limit and offset if not provided
		int limit = searchDto.getSearchDto().getLimit() > 0 ? searchDto.getSearchDto().getLimit() : pageLimit;
		int offset = searchDto.getSearchDto().getOffset() >= 0 ? searchDto.getSearchDto().getOffset() : 0;

		// Create a PageRequest using the limit and offset
		PageRequest pageRequest = PageRequest.of(offset, limit);
		
//		return employeeRepository.findAll(specification, pageRequest).getContent();
		
		// Measure time taken for database query
	    List<UserAllotment> userAllotments = // Perform search with a single query
	             employeeRepository.searchEmployeesWithCriteria(
	                    searchDto.getSearchDto().getFirstName(),
	                    searchDto.getSearchDto().getLastName(),
	                    searchDto.getSearchDto().getPhoneNo(),
	                    searchDto.getSearchDto().getEmailId(),
	                    searchDto.getSearchDto().getLgdCode(),
	                    pageRequest
	                ).getContent();
	    for(UserAllotment u: userAllotments) {
	    	u.getUserDetails().setPassword(null);
	    	u.getUserDetails().setUser2TenantMap(null);
	    	u.getUserDetails().setUser2RoleMap(null);
	    }
	    return userAllotments;
	}

	public EmployeeResponseDto createEnumeratorAndSupervisor(MultipartFile file, RequestInfo requestInfo, String actionType,
															 String deleteTestUsers) throws IOException, InvalidDataException {
		if ("DELETE_AND_UPDATE".equals(actionType)) {
			boolean shouldDeleteTestUsers = Boolean.parseBoolean(deleteTestUsers);
			commonUtils.clearRepositoryDataV1(userRepo, shouldDeleteTestUsers);
		}

		List<UserDto> users = parseExcelFile(file, ExcelDataType.ENU_SUP_DATA, requestInfo.getUserInfo().getSelectedTenantId());
		return processUserCreation(users, requestInfo.getUserInfo().getUserDetails().getUuid());
	}

	@SuppressWarnings("unchecked")
	private <T> List<T> parseExcelFile(MultipartFile file, ExcelDataType excelDataType, String tenantId)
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
					case ENU_SUP_DATA -> (T) mapRowToEnuSupDto(row, headerMap, tenantId);
					default -> throw new InvalidDataException("Unknown Excel type: " + excelDataType);
				};
				resultList.add(dto);
			}
		}
		return resultList;
	}

	private UserDto mapRowToEnuSupDto(Row row, Map<String, Integer> headerMap, String tenantId) {
		String firstName = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "First Name"));
		String lastName = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Last Name"));
		String phoneNo = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Phone No"));
		String emailId = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Email ID"));
		String lgdCode = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "Enumeration Block Allotment"));
		String roleName = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "RoleId"));


		// Convert comma-separated string to List<String>
		List<String> lgdCodeList = Arrays.stream(lgdCode.split(","))
				.map(String::trim)       // Remove any leading/trailing spaces
				.filter(s -> !s.isEmpty()) // Remove empty strings if any
				.collect(Collectors.toList());

		String roleId = roleRepo.getRoleIdByTenantId(roleName, tenantId);

		return UserDto.builder().firstName(firstName).lastName(lastName).phoneNo(phoneNo)
				.emailId(emailId).lgdCodes(lgdCodeList).tenantId(tenantId).roleId(roleId).build();
	}

	public UserAllotment employeeUpdate(UpdateDto updateDto) {
		UserAllotmentDto empUpdateDto = updateDto.getAllotmentDto();
		UserAllotment existEmpAllotment = employeeRepository.findById(empUpdateDto.getUuid())
				.orElseThrow(() -> new CustomException("NOT_FOUND", "UserAllotment not found with given UUID: " + empUpdateDto.getUuid()));

		UserV1 userLog = UserV1.builder().uuid(updateDto.getRequestInfo().getUserInfo().getUserDetails().getUuid()).build();

		User existUser = employeeRepository.findByUserUuid(empUpdateDto.getUserUuid())
				.orElseThrow(() -> new CustomException("NOT_FOUND", "Employee not found with given UUID: " + empUpdateDto.getUserUuid()));

		if(!existEmpAllotment.getUserDetails().getUuid().equals(existUser.getUuid())){
			throw new CustomException("USER_MISMATCHED", "User uuid is mismatched with the provided allotment data.");
		}

		if (!identificationRepo.existByLgdCode(Long.valueOf(empUpdateDto.getLgdCode()))){
			throw new CustomException("INVALID_LGD_CODE", "Invalid Lgd code.");
		}

		existEmpAllotment.setUserDetails(existUser);
		existEmpAllotment.setLgd_code(empUpdateDto.getLgdCode());
		existEmpAllotment.setAuditDetails(PfUtil.generateAuditDetails(userLog, false, existEmpAllotment.getAuditDetails()));
		return employeeRepository.save(existEmpAllotment);
	}


}
