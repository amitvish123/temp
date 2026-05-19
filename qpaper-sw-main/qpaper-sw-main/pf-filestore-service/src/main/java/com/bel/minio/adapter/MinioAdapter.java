package com.bel.minio.adapter;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import net.lingala.zip4j.io.inputstream.ZipInputStream;
import net.lingala.zip4j.io.outputstream.ZipOutputStream;
import net.lingala.zip4j.model.LocalFileHeader;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.AesKeyStrength;
import net.lingala.zip4j.model.enums.CompressionMethod;
import net.lingala.zip4j.model.enums.EncryptionMethod;

import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import com.bel.minio.dto.*;
import com.bel.minio.entity.*;
import com.bel.minio.errorhandler.CustomException;
import com.bel.minio.model.FilestoreResponse;
import com.bel.minio.repository.*;
import com.bel.minio.util.NonClosingInputStream;
import com.bel.minio.util.NonClosingOutputStream;
import com.bel.minio.util.PfUtil;
import com.google.gson.Gson;

import io.minio.*;
import io.minio.messages.Bucket;
import io.minio.messages.Item;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class MinioAdapter {

	@Autowired
	private MinioClient minioClient;

	@Autowired
	private FileStoreDetailsRepo fileStoreDetailsRepo;

	@Autowired
	private FileStoreAccessTenantRoleRepo fileStoreAccessTenantRoleRepo;

	@Autowired
	private FileStoreAccessUserInstRepo fileStoreAccessUserInstRepo;
	
	@Autowired
	private FileStoreAccessTenantUserRoleRepo fileStoreAccessTenantUserRoleRepo;
	
	@Value("${pf.user.host}")
	private String userHost;
	
	@Value("${pf.user.ctx}")
	private String contextPath;
	
	@Value("${pf.user.validateToken}")
	private String validateToken;
	
	@Autowired
	private RestTemplate restTemplate;

	@Value("${minio.bucket.name}")
	String defaultBucketName;

	@Value("${filestore.backup.password}")
	private String backupPassword;

	public List<Bucket> getAllBuckets() {
		try {
			return minioClient.listBuckets();
		} catch (Exception e) {
			throw new CustomException("INVALID_INPUT", "Unable to get buckets list.");
		}

	}

	public ObjectWriteResponse uploadFile(String name,  String bucketName) {
		File file = new File(name);
		file.canWrite();
		file.canRead();
		try {
			//FileOutputStream iofs = new FileOutputStream(file);
			//iofs.write(content);
			ObjectWriteResponse resp;
			if (null == bucketName) {
				if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(defaultBucketName).build())) {
					minioClient.makeBucket(MakeBucketArgs.builder().bucket(defaultBucketName).build());
				}

				//PutObjectArgs uploadObject = PutObjectArgs.builder().bucket(defaultBucketName)
				//.object(applicationno+"/"+name).stream(inputStream, inputStream.available(), -1).object(name).stream(inputStream, -1, size).build();
				//minioClient.presignedPutObject(defaultBucketName, defaultBaseFolder + name, file.getAbsolutePath());
				//resp = minioClient.putObject(uploadObject);
				//bucketName, defaultBaseFolder + name, file.getAbsolutePath()
				//UploadObjectArgs uploadObject = UploadObjectArgs.builder().bucket(defaultBucketName)
				//.object(name).filename(file.getAbsolutePath()).build();
				//resp = minioClient.uploadObject(uploadObject);
				PutObjectArgs put = PutObjectArgs.builder().bucket(defaultBucketName).object(name).build();
				resp = minioClient.putObject(put);
			} else {
				if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build())) {
					minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
				}
				UploadObjectArgs uploadObject = UploadObjectArgs.builder().bucket(bucketName)
						.object(name).filename(file.getAbsolutePath()).build();
				resp = minioClient.uploadObject(uploadObject);
			}
			System.out.println(resp.versionId()+" resp "+resp.etag()+" -- "+resp.toString());
			log.info(" resp "+resp.etag());
			return resp;
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("INVALID_INPUT", "Unable to upload file.");
		}
	}

	public byte[] getFile(String filename,String filepath, String bucketName) {
		try {
			InputStream obj = null;
			if (null == bucketName) {
				GetObjectArgs getObj = GetObjectArgs.builder().bucket(defaultBucketName).object(filepath+ "/" +filename).build();
				//obj = minioClient.getObject(defaultBucketName, defaultBaseFolder + "/" + key);
				obj = minioClient.getObject(getObj);
			} else {
				GetObjectArgs getObj = GetObjectArgs.builder().bucket(bucketName).object(filepath+ "/" +filename).build();
				obj = minioClient.getObject(getObj);
			}

			byte[] content = IOUtils.toByteArray(obj);
			obj.close();
			return content;
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("INVALID_INPUT", "Resource not found.");
		}
	}

	public void createBucket( String bucket) {
		try {
			minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
		} catch (Exception e) {
			throw new CustomException("INVALID_INPUT", "Unable to create bucket.");
		}

	}

	public void delete(String file, String bucketName) throws Exception {
		String filepath =  fileStoreDetailsRepo.findFilePathByUuid(UUID.fromString(file));
		if (null == bucketName) {
			RemoveObjectArgs remObj = RemoveObjectArgs.builder().bucket(defaultBucketName).object(filepath+ "/" + file).build();
			minioClient.removeObject(remObj);
			//minioClient.removeObject(defaultBucketName, file);
		} else {
			RemoveObjectArgs remObj = RemoveObjectArgs.builder().bucket(bucketName).object(filepath + "/" + file).build();
			minioClient.removeObject(remObj);
			//minioClient.removeObject(bucketName, file);
		}

	}

	public void deleteBucket(String bucket) {
		try {
			minioClient.removeBucket(RemoveBucketArgs.builder().bucket(bucket).build());
		} catch (Exception e) {
			throw new RuntimeException(e.getMessage());
		}
	}

	public FilestoreResponse saveFilestoreDtls(FileStoreDetailsDto fileStoreDetailsDto, FileStoreDetails fileStoreDetails, AuthResponseDto userInfo) {
		try {
			//saves filestore details
			FileStoreDetails savedFileStoreDetails = fileStoreDetailsRepo.save(fileStoreDetails);
			if(null!=fileStoreDetailsDto)
				saveFileStoreAccessData(fileStoreDetailsDto, savedFileStoreDetails.getUuid());
			
			return new FilestoreResponse(userInfo.getUserDetails().getUuid().toString(), savedFileStoreDetails.getTenantId().toString(), savedFileStoreDetails.getFilename(), savedFileStoreDetails.getUuid().toString(), null!=savedFileStoreDetails.getModuleId() ? savedFileStoreDetails.getModuleId() : "");
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("INVALID_INPUT", "Unable to save file details.");
		}
	}
	
	public void saveFileStoreAccessData(FileStoreDetailsDto fileStoreDetailsDto, UUID fileStoreId) {
		
		List<String> accessToTenantRoles = fileStoreDetailsDto.getAccessToTenantRoles();
		
		if(accessToTenantRoles!=null && accessToTenantRoles.size()!=0) {
			List<FileStoreAccessTenantRole> fileStoreAccessTenants = new ArrayList<>();
			for(String tenantRoleId : accessToTenantRoles) {
				boolean tenantRoleExist = fileStoreDetailsRepo.existsByTenantRoleId(tenantRoleId);
				if(tenantRoleExist) {
					FileStoreAccessTenantRole fileStoreAccessTenant = FileStoreAccessTenantRole.builder().filestoreId(fileStoreId).tenantRoleId(tenantRoleId).build();
					fileStoreAccessTenants.add(fileStoreAccessTenant);
				} else {
					throw new CustomException("INVALID_INPUT", "Check the parameter for tenantId: " + tenantRoleId);
				}
			}
			fileStoreAccessTenantRoleRepo.saveAll(fileStoreAccessTenants);
		}
		
		List<String> accessToUserInstances = fileStoreDetailsDto.getAccessToUserInstances();
		
		if(accessToUserInstances!=null && accessToUserInstances.size()!=0) {
			List<FileStoreAccessUserInst> fileStoreAccessUserInsts = new ArrayList<>();
			for(String userInstId : accessToUserInstances) {
				boolean userExist = fileStoreDetailsRepo.existsByUserId(UUID.fromString(userInstId));
				if (userExist) {
					FileStoreAccessUserInst fileStoreAccessUserInst = FileStoreAccessUserInst.builder().filestoreId(fileStoreId).userInstanceId(UUID.fromString(userInstId)).build();
					fileStoreAccessUserInsts.add(fileStoreAccessUserInst);
				} else {
					throw new CustomException("INVALID_INPUT", "Check the parameter for userId: " + userInstId);
				}
			}
			fileStoreAccessUserInstRepo.saveAll(fileStoreAccessUserInsts);
		}
		
		List<AccessToTenantUserRoles> accessToTenantUserRoles = fileStoreDetailsDto.getAccessToTenantUserRoles();
		
		if(accessToTenantUserRoles!=null && accessToTenantUserRoles.size()!=0) {
			List<FileStoreAccessTenantUserRole> fileStoreAccessTenantUserRoles = new ArrayList<>();
			for (AccessToTenantUserRoles access : accessToTenantUserRoles) {
				String roleId = access.getRoleId();
				String tenantId = access.getTenantId();
				boolean roleExist = fileStoreDetailsRepo.existsByRoleId(roleId);
				boolean tenantExist = fileStoreDetailsRepo.existsByTenantId(tenantId);
				
				boolean tenantRoleMapExist = fileStoreDetailsRepo.existsByTenantRoleMap(roleId, tenantId);
				
				if (roleExist && tenantExist && tenantRoleMapExist) {
					FileStoreAccessTenantUserRole fileStoreAccessTenantUserRole = FileStoreAccessTenantUserRole.builder().tenantId(tenantId)
							.roleId(roleId).filestoreId(fileStoreId).build();
					fileStoreAccessTenantUserRoles.add(fileStoreAccessTenantUserRole);
				} else {
					throw new CustomException("INVALID_INPUT", "Check the parameters for tenantId: "+ tenantId + " and roleId: " + roleId);
				}
			}
			fileStoreAccessTenantUserRoleRepo.saveAll(fileStoreAccessTenantUserRoles);
		}
		
	}	
	
	public FileStoreDetails uploadFiles(MultipartFile files, String bucketName, UploadFileDto uploadFileDto, AuthResponseDto userInfo) {
		FileStoreDetailsDto fileStoreDetailsDto = uploadFileDto.getFileStoreDetailsDto();
		AuthUserDto user = userInfo.getUserDetails();
		String tenantId = userInfo.getSelectedTenantId();
		String moduleId = fileStoreDetailsDto.getModuleId();
		
		try {

			String userIdMasterQnCode = uploadFileDto.getFileStoreDetailsDto().getMasterQnCode()+"_"+userInfo.getUserDetails().getUuid();
			Integer fileCount = fileStoreDetailsRepo.getTotalFileCountByUserIdMasterQnCode(userIdMasterQnCode);
			if(fileCount>uploadFileDto.getFileStoreDetailsDto().getMaxAllowedFileNumber() ||
					(uploadFileDto.getFileStoreDetailsDto().getFileCount()+fileCount)> uploadFileDto.getFileStoreDetailsDto().getMaxAllowedFileNumber()) {
				throw new CustomException("INVALID_INPUT",
						String.format("Maximum allowed file upload is %d.",
								uploadFileDto.getFileStoreDetailsDto().getMaxAllowedFileNumber()));
			}

			UUID uuid = UUID.randomUUID();
			String filestoreid=uuid.toString();
			SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy");
			String filePath = sdf.format(new Date());
			PutObjectArgs putobject = null;
			ByteArrayInputStream bias = new ByteArrayInputStream(files.getBytes());
			if (null == bucketName) {
				if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(defaultBucketName).build())) {
					minioClient.makeBucket(MakeBucketArgs.builder().bucket(defaultBucketName).build());
				}
				putobject = PutObjectArgs.builder().bucket(defaultBucketName).object(filePath+"/"+filestoreid)
						.stream(bias, bias.available(), -1).build();
				minioClient.putObject(putobject);
				return FileStoreDetails.builder().uuid(uuid).filename(files.getOriginalFilename()).
						tenantId(tenantId).moduleId(moduleId).accessType(fileStoreDetailsDto.getAccessType()).
						reason(fileStoreDetailsDto.getReason()).applicationNo(fileStoreDetailsDto.getApplicationNo()).bucketName(defaultBucketName).
						filePath(filePath).auditDetails(PfUtil.generateAuditDetails(() -> user.getUuid().toString(), true, null))
						.userIdMasterQnCode(userIdMasterQnCode)
						.fileCount(uploadFileDto.getFileStoreDetailsDto().getFileCount())
						.build();
			} else {
				if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build())) {
					minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
				}
				putobject = PutObjectArgs.builder().bucket(bucketName).object(filePath+"/"+filestoreid)
						.stream(bias, bias.available(), -1).build();
				minioClient.putObject(putobject);
				return FileStoreDetails.builder().uuid(uuid).filename(files.getOriginalFilename()).
						tenantId(tenantId).moduleId(moduleId).accessType(fileStoreDetailsDto.getAccessType()).
						reason(fileStoreDetailsDto.getReason()).applicationNo(fileStoreDetailsDto.getApplicationNo()).bucketName(bucketName).
						filePath(filePath).auditDetails(PfUtil.generateAuditDetails(() -> user.getUuid().toString(), true, null)).build();
			}
		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("INVALID_INPUT", "Unable to upload file.");
		}
	}

	public FileStoreDetails getfileStoreDetails(String filestoreId) {
		try {
			FileStoreDetails fileStoreDetailsOpt = fileStoreDetailsRepo.findByFilestoreId(UUID.fromString(filestoreId));
			return fileStoreDetailsOpt;
		}catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("INVALID_INPUT", "Unable to get file.");
		}
	}
	
	public boolean validateAccess(FileStoreDetails fileStoreDetails, RequestInfo requestInfo) {
		
		if(fileStoreDetails.getAccessType().equalsIgnoreCase("OPEN")) return true;
		
		if(fileStoreDetails.getAuditDetails().getCreatedBy().equalsIgnoreCase(requestInfo.getUserInfo().getUserDetails().getUuid().toString())) return true;
		
		
		Set<String> userRoleIdSet = new HashSet<>(requestInfo.getUserInfo().getSelectedRoleIds());
		String tenantId = requestInfo.getUserInfo().getSelectedTenantId();
		UUID userInstId = requestInfo.getUserInfo().getUserDetails().getUuid();
		
		
		if(fileStoreDetails.getFileStoreAccessTenantUserRoleList().stream()
				.anyMatch(inst->(inst.getTenantId().equals(tenantId) && userRoleIdSet.contains(inst.getRoleId())))) {
			System.out.println("############  tenantId  userRoleId");
			return true;
		}

		String tenantRoleId = fileStoreDetailsRepo.findTenantRoleIdUsingTenantId(tenantId);
		if(fileStoreDetails.getFileStoreAccessTenantRoleList().stream().anyMatch(inst->(inst.getTenantRoleId().equals(tenantRoleId)))) {
			System.out.println("################  ORG ROLE MATCHED");
			return true;
		}

		if(fileStoreDetails.getFileStoreAcessUserInstList().stream().anyMatch(inst->(inst.getUserInstanceId().equals(userInstId)))) {
			System.out.println("############   USE INST MATCHED ");
			return true;
		}

		return false;
	}
	
	
	public FilestoreResponse updateFileData(UploadFileDto uploadFileDto) {
		FileStoreDetailsDto fileStoreDetailsDto = uploadFileDto.getFileStoreDetailsDto();

		FileStoreDetails fileStoreDetails = getfileStoreDetails(fileStoreDetailsDto.getFileStoreId().toString());

		if(!fileStoreDetails.getAuditDetails().getCreatedBy().equalsIgnoreCase(uploadFileDto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString())) {
			log.error("The user attempting to update the filestore and its access details is different from the user who created the filestore.");
			throw new CustomException("UNAUTHORISED", "User not authorized to access the resource.");
		}

		if(fileStoreDetailsDto.getModuleId()!=null) {
			fileStoreDetails.setModuleId(fileStoreDetailsDto.getModuleId());
		}
		if(fileStoreDetailsDto.getReason()!=null) {
			fileStoreDetails.setReason(fileStoreDetailsDto.getReason());
		}
		if(fileStoreDetailsDto.getAccessType()!=null && (fileStoreDetailsDto.getAccessType().equalsIgnoreCase("OPEN") || fileStoreDetailsDto.getAccessType().equalsIgnoreCase("RESTRICTED"))) {
			fileStoreDetails.setAccessType(fileStoreDetailsDto.getAccessType());
		}
		if(fileStoreDetailsDto.getApplicationNo()!=null) {
			fileStoreDetails.setApplicationNo(fileStoreDetailsDto.getApplicationNo());
		}
		
		AuditDetails details1 = PfUtil.generateAuditDetails(() -> uploadFileDto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString(), false, fileStoreDetails.getAuditDetails());
		
		fileStoreDetails.setAuditDetails(details1);
		fileStoreDetailsRepo.save(fileStoreDetails);

		fileStoreAccessTenantRoleRepo.deleteByFileStoreId(fileStoreDetailsDto.getFileStoreId());
		fileStoreAccessUserInstRepo.deleteByFileStoreId(fileStoreDetailsDto.getFileStoreId());
		fileStoreAccessTenantUserRoleRepo.deleteByFileStoreId(fileStoreDetailsDto.getFileStoreId());

		saveFileStoreAccessData(fileStoreDetailsDto, fileStoreDetailsDto.getFileStoreId());
		log.info("Successfully updated the filestore with ID: {}", fileStoreDetailsDto.getFileStoreId());

		return new FilestoreResponse(uploadFileDto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString(), fileStoreDetails.getTenantId().toString(), fileStoreDetails.getFilename(), fileStoreDetails.getUuid().toString(), fileStoreDetails.getModuleId());
	}
	
	
	public void deleteFile(String fileStoreId,String bucketName) {
		try {
			delete(fileStoreId, bucketName);
			fileStoreDetailsRepo.deleteById(UUID.fromString(fileStoreId));
		}catch (Exception e) {
			throw new CustomException("INVALID_INPUT", "Unable to delete file");
		}
	}

	/** Export table data for pf_filestore_dtls and pf_filestore_acs_tenant_user_roles for the given bucket. */
	private static final String FOLDER_DATE_PATTERN = "dd-MM-yyyy";
	private static final DateTimeFormatter FOLDER_DATE_FORMATTER = DateTimeFormatter.ofPattern(FOLDER_DATE_PATTERN);

	/**
	 * Returns true if the given object/file path falls within the optional date range.
	 * Parses the leading dd-MM-yyyy folder from the path. When no filter is active
	 * (both null) every path passes. Paths without a parseable date folder are
	 * excluded whenever a filter is active.
	 */
	private boolean isInDateRange(String objectPath, LocalDate fromDate, LocalDate toDate) {
		if (fromDate == null && toDate == null) return true;
		if (objectPath == null || objectPath.isBlank()) return false;
		String folderPart = objectPath.contains("/") ? objectPath.split("/", 2)[0] : objectPath;
		try {
			LocalDate fileDate = LocalDate.parse(folderPart, FOLDER_DATE_FORMATTER);
			return (fromDate == null || !fileDate.isBefore(fromDate))
				&& (toDate == null || !fileDate.isAfter(toDate));
		} catch (DateTimeParseException e) {
			return false;
		}
	}

	public FilestoreExportDataDto exportData(String bucketName, LocalDate fromDate, LocalDate toDate) {
		if (bucketName == null || bucketName.isBlank()) {
			return FilestoreExportDataDto.builder()
					.fileStoreDetails(List.of())
					.fileStoreAccessTenantUserRoles(List.of())
					.build();
		}
		String bucket = bucketName.toLowerCase();
		List<FileStoreDetails> list = fileStoreDetailsRepo.findByBucketNameWithTenantUserRoles(bucket)
				.stream()
				.filter(fsd -> isInDateRange(fsd.getFilePath(), fromDate, toDate))
				.collect(Collectors.toList());
		List<FileStoreDetailsExportDto> detailsDtos = list.stream()
				.map(FileStoreDetailsExportDto::fromEntity)
				.collect(Collectors.toList());
		List<FileStoreAccessTenantUserRoleExportDto> rolesFlat = list.stream()
				.filter(fsd -> fsd.getFileStoreAccessTenantUserRoleList() != null)
				.flatMap(fsd -> fsd.getFileStoreAccessTenantUserRoleList().stream())
				.map(FileStoreAccessTenantUserRoleExportDto::fromEntity)
				.collect(java.util.stream.Collectors.toList());
		log.info("Exported {} file store details and {} tenant user roles for bucket '{}'",
				detailsDtos.size(), rolesFlat.size(), bucket);
		return FilestoreExportDataDto.builder()
				.fileStoreDetails(detailsDtos)
				.fileStoreAccessTenantUserRoles(rolesFlat)
				.build();
	}

	/** Upsert pf_filestore_dtls and pf_filestore_acs_tenant_user_roles from import payload. */
	public void importData(FilestoreImportRequestDto request) {
		if (request == null) return;
		List<FileStoreDetailsExportDto> detailsList = request.getFileStoreDetails() != null ? request.getFileStoreDetails() : List.of();
		List<FileStoreAccessTenantUserRoleExportDto> embeddedRolesList = detailsList.stream()
				.filter(dto -> dto.getFileStoreAccessTenantUserRoles() != null)
				.flatMap(dto -> dto.getFileStoreAccessTenantUserRoles().stream()
						.map(role -> {
							if (role.getFilestoreId() == null) {
								role.setFilestoreId(dto.getUuid());
							}
							return role;
						}))
				.collect(java.util.stream.Collectors.toList());
		List<FileStoreAccessTenantUserRoleExportDto> rolesList = !embeddedRolesList.isEmpty()
				? embeddedRolesList
				: request.getFileStoreAccessTenantUserRoles() != null ? request.getFileStoreAccessTenantUserRoles() : List.of();

		for (FileStoreDetailsExportDto dto : detailsList) {
			FileStoreDetails existing = dto.getUuid() != null ? fileStoreDetailsRepo.findById(dto.getUuid()).orElse(null) : null;
			FileStoreDetails entity;
			if (existing != null) {
				entity = existing;
				entity.setFilename(dto.getFilename());
				entity.setTenantId(dto.getTenantId());
				entity.setModuleId(dto.getModuleId());
				entity.setAccessType(dto.getAccessType());
				entity.setReason(dto.getReason());
				entity.setApplicationNo(dto.getApplicationNo());
				entity.setBucketName(dto.getBucketName());
				entity.setFilePath(dto.getFilePath());
				entity.setUserIdMasterQnCode(dto.getUserIdMasterQnCode());
				entity.setFileCount(dto.getFileCount());
				if (dto.getAuditDetails() != null) entity.setAuditDetails(dto.getAuditDetails());
			} else {
				entity = FileStoreDetails.builder()
						.uuid(dto.getUuid() != null ? dto.getUuid() : UUID.randomUUID())
						.filename(dto.getFilename())
						.tenantId(dto.getTenantId())
						.moduleId(dto.getModuleId())
						.accessType(dto.getAccessType())
						.reason(dto.getReason())
						.applicationNo(dto.getApplicationNo())
						.bucketName(dto.getBucketName())
						.filePath(dto.getFilePath())
						.userIdMasterQnCode(dto.getUserIdMasterQnCode())
						.fileCount(dto.getFileCount())
						.auditDetails(dto.getAuditDetails())
						.build();
			}
			fileStoreDetailsRepo.save(entity);
		}

		Set<UUID> filestoreIds = new HashSet<>();
		for (FileStoreAccessTenantUserRoleExportDto r : rolesList) {
			if (r.getFilestoreId() != null) filestoreIds.add(r.getFilestoreId());
		}
		for (UUID fsId : filestoreIds) {
			fileStoreAccessTenantUserRoleRepo.deleteByFileStoreId(fsId);
		}
		for (FileStoreAccessTenantUserRoleExportDto r : rolesList) {
			if (r.getFilestoreId() == null) continue;
			FileStoreAccessTenantUserRole role = FileStoreAccessTenantUserRole.builder()
					.tenantId(r.getTenantId())
					.roleId(r.getRoleId())
					.filestoreId(r.getFilestoreId())
					.build();
			fileStoreAccessTenantUserRoleRepo.save(role);
		}
		log.info("Imported {} file store details and {} tenant user roles", detailsList.size(), rolesList.size());
	}

	
	public AuthResponseDto getUserInfo(String authToken) {
		
		String url = userHost + contextPath + validateToken;
		
		RequestInfo requestInfo = RequestInfo.builder().authToken(authToken).build();
		ValidateTokenReq validateTokenReq = ValidateTokenReq.builder().requestInfo(requestInfo).build();

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);

		HttpEntity<ValidateTokenReq> requestEntity = new HttpEntity<>(validateTokenReq, headers);
		String userInfoStr = restTemplate.postForObject(url, requestEntity, String.class);
		

		Gson gson = new Gson();
		AuthResponseDto userInfo = gson.fromJson(userInfoStr, AuthResponseDto.class);
		
		return userInfo;
	}

	public FileStoreDetails uploadStaticFiles(MultipartFile files, AuthResponseDto userInfo) {
		AuthUserDto user = userInfo.getUserDetails();
		String tenantId = userInfo.getSelectedTenantId();
		try {
			UUID uuid = UUID.randomUUID();
			String filestoreid=uuid.toString();
			String filePath = "Static";
			PutObjectArgs putobject = null;
			ByteArrayInputStream bias = new ByteArrayInputStream(files.getBytes());
				if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(defaultBucketName).build())) {
					minioClient.makeBucket(MakeBucketArgs.builder().bucket(defaultBucketName).build());
				}
				putobject = PutObjectArgs.builder().bucket(defaultBucketName).object(filePath+"/"+filestoreid)
						.stream(bias, bias.available(), -1).build();
				minioClient.putObject(putobject);
				return FileStoreDetails.builder().uuid(uuid).filename(files.getOriginalFilename()).
						tenantId(tenantId).moduleId(null).accessType("OPEN").
						reason("Static files").applicationNo(null).bucketName(defaultBucketName).
						filePath(filePath).auditDetails(PfUtil.generateAuditDetails(() -> user.getUuid().toString(), true, null)).build();
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("INVALID_INPUT", "Unable to upload file.");
		}
	}

	public FileStoreDetails uploadFilesOpen(
			MultipartFile file,
			String bucketName,
			UploadRequestDto dto,
			String urn
	) {
		try {
			String userIdMasterQnCode = dto.getFileStoreDetailsDto().getMasterQnCode()+"_"+urn;
			Integer fileCount = fileStoreDetailsRepo.getTotalFileCountByUserIdMasterQnCode(userIdMasterQnCode);
			if(fileCount>=3 || (fileCount+dto.getFileStoreDetailsDto().getFileCount())>3){
				throw new CustomException("INVALID_INPUT","Maximum allowed file upload is 3.");
			}
			UUID uuid = UUID.randomUUID();
			String datePath =
					new SimpleDateFormat("dd-MM-yyyy").format(new Date());

			if (bucketName == null) {
				bucketName = defaultBucketName;
			}
			bucketName = bucketName.toLowerCase();

			if (!minioClient.bucketExists(
					BucketExistsArgs.builder().bucket(bucketName).build())) {
				minioClient.makeBucket(
						MakeBucketArgs.builder().bucket(bucketName).build());
			}

			minioClient.putObject(
					PutObjectArgs.builder()
							.bucket(bucketName)
							.object(datePath + "/" + uuid)
							.stream(
									new ByteArrayInputStream(file.getBytes()),
									file.getSize(),
									-1
							)
							.build()
			);

			// 🔥 URN in audit
			AuditDetails auditDetails = AuditDetails.builder()
					.createdBy(urn)
					.createdTime(System.currentTimeMillis())
					.lastModifiedBy(urn)
					.lastModifiedTime(System.currentTimeMillis())
					.build();

			return FileStoreDetails.builder()
					.uuid(uuid)
					.filename(file.getOriginalFilename())
					.tenantId(dto.getTenantId())
					.accessType(dto.getFileStoreDetailsDto().getAccessType())
					.bucketName(bucketName)
					.filePath(datePath)
					.auditDetails(auditDetails)
					.userIdMasterQnCode(userIdMasterQnCode)
					.fileCount(dto.getFileStoreDetailsDto().getFileCount())
					.build();

		}catch (CustomException e) {
			throw e;
		}
		catch (Exception e) {
			log.error("MinIO upload failed: {}", e.getMessage(), e);
			throw new CustomException("UPLOAD_FAILED", "Minio upload failed: " + e.getMessage());
		}
	}



	public FilestoreResponse saveFilestoreDtlsOpen(
			FileStoreDetailsDto fileStoreDetailsDto,
			FileStoreDetails fileStoreDetails,
			String urn
	) {
		try {
			FileStoreDetails savedFileStoreDetails =
					fileStoreDetailsRepo.save(fileStoreDetails);

			if (fileStoreDetailsDto != null) {
				saveFileStoreAccessDataOpen(
						fileStoreDetailsDto,
						savedFileStoreDetails.getUuid()
				);
			}

			// 🔥 URN returned in response
			return new FilestoreResponse(
					urn,                                 // user_uuid
					savedFileStoreDetails.getTenantId(),
					savedFileStoreDetails.getFilename(),
					savedFileStoreDetails.getUuid().toString(),
					null
			);

		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("INVALID_INPUT", "Unable to save file details.");
		}
	}


	public void saveFileStoreAccessDataOpen(
			FileStoreDetailsDto fileStoreDetailsDto,
			UUID fileStoreId
	) {

		/* ================= TENANT ROLES ================= */
		List<String> accessToTenantRoles =
				fileStoreDetailsDto.getAccessToTenantRoles();

		if (accessToTenantRoles != null && !accessToTenantRoles.isEmpty()) {
			List<FileStoreAccessTenantRole> fileStoreAccessTenants = new ArrayList<>();

			for (String tenantRoleId : accessToTenantRoles) {

				boolean tenantRoleExist =
						fileStoreDetailsRepo.existsByTenantRoleId(tenantRoleId);

				if (tenantRoleExist) {
					FileStoreAccessTenantRole fileStoreAccessTenant =
							FileStoreAccessTenantRole.builder()
									.filestoreId(fileStoreId)
									.tenantRoleId(tenantRoleId)
									.build();

					fileStoreAccessTenants.add(fileStoreAccessTenant);

				} else {
					throw new CustomException(
							"INVALID_INPUT",
							"Check the parameter for tenantRoleId: " + tenantRoleId
					);
				}
			}

			fileStoreAccessTenantRoleRepo.saveAll(fileStoreAccessTenants);
		}

		/* ================= USER INSTANCES ================= */
		List<String> accessToUserInstances =
				fileStoreDetailsDto.getAccessToUserInstances();

		if (accessToUserInstances != null && !accessToUserInstances.isEmpty()) {

			List<FileStoreAccessUserInst> fileStoreAccessUserInsts = new ArrayList<>();

			for (String userInstId : accessToUserInstances) {

				boolean userExist =
						fileStoreDetailsRepo.existsByUserId(UUID.fromString(userInstId));

				if (userExist) {
					FileStoreAccessUserInst fileStoreAccessUserInst =
							FileStoreAccessUserInst.builder()
									.filestoreId(fileStoreId)
									.userInstanceId(UUID.fromString(userInstId))
									.build();

					fileStoreAccessUserInsts.add(fileStoreAccessUserInst);

				} else {
					throw new CustomException(
							"INVALID_INPUT",
							"Check the parameter for userId: " + userInstId
					);
				}
			}

			fileStoreAccessUserInstRepo.saveAll(fileStoreAccessUserInsts);
		}

		/* ================= TENANT USER ROLES ================= */
		List<AccessToTenantUserRoles> accessToTenantUserRoles =
				fileStoreDetailsDto.getAccessToTenantUserRoles();

		if (accessToTenantUserRoles != null && !accessToTenantUserRoles.isEmpty()) {

			List<FileStoreAccessTenantUserRole> fileStoreAccessTenantUserRoles =
					new ArrayList<>();

			for (AccessToTenantUserRoles access : accessToTenantUserRoles) {

				String roleId = access.getRoleId();
				String tenantId = access.getTenantId();

				boolean roleExist =
						fileStoreDetailsRepo.existsByRoleId(roleId);
				boolean tenantExist =
						fileStoreDetailsRepo.existsByTenantId(tenantId);
				boolean tenantRoleMapExist =
						fileStoreDetailsRepo.existsByTenantRoleMap(roleId, tenantId);

				if (roleExist && tenantExist && tenantRoleMapExist) {

					FileStoreAccessTenantUserRole fileStoreAccessTenantUserRole =
							FileStoreAccessTenantUserRole.builder()
									.tenantId(tenantId)
									.roleId(roleId)
									.filestoreId(fileStoreId)
									.build();

					fileStoreAccessTenantUserRoles.add(fileStoreAccessTenantUserRole);

				} else {
					throw new CustomException(
							"INVALID_INPUT",
							"Check parameters for tenantId: "
									+ tenantId + " and roleId: " + roleId
					);
				}
			}

			fileStoreAccessTenantUserRoleRepo
					.saveAll(fileStoreAccessTenantUserRoles);
		}
	}

	public byte[] getFileOpen(String filename, String filepath, String bucketName) {
		try {
			InputStream obj;

			String objectPath = filepath + "/" + filename;

			if (bucketName == null) {
				obj = minioClient.getObject(
						GetObjectArgs.builder()
								.bucket(defaultBucketName)
								.object(objectPath)
								.build()
				);
			} else {
				obj = minioClient.getObject(
						GetObjectArgs.builder()
								.bucket(bucketName)
								.object(objectPath)
								.build()
				);
			}

			byte[] content = IOUtils.toByteArray(obj);
			obj.close();
			return content;

		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("INVALID_INPUT", "Resource not found.");
		}
	}


	public boolean validateAccessOpen(FileStoreDetails fileStoreDetails, String urn) {

		String createdBy = fileStoreDetails.getAuditDetails().getCreatedBy();

		return createdBy != null && createdBy.equalsIgnoreCase(urn);
	}

	public void streamBucketAsZip(String bucketName, OutputStream sink) {
		streamBucketAsZip(bucketName, null, null, sink);
	}

	/**
	 * Returns total byte size and object count for a bucket, optionally restricted
	 * to objects in the dd-MM-yyyy folder range that {@link #streamBucketAsZip}
	 * would include. Used by callers (e.g. the qpc export endpoint) to size
	 * progress bars before kicking off the actual ZIP stream.
	 *
	 * @return long[] { totalBytes, fileCount }
	 */
	public long[] getBucketSize(String bucketName, LocalDate fromDate, LocalDate toDate) {
		try {
			bucketName = bucketName.toLowerCase();
			if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build())) {
				return new long[] { 0L, 0L };
			}

			long totalBytes = 0L;
			long count = 0L;

			Iterable<Result<Item>> objects = minioClient.listObjects(
					ListObjectsArgs.builder().bucket(bucketName).recursive(true).build()
			);
			for (Result<Item> result : objects) {
				Item item = result.get();
				if (item.isDir()) continue;

				String objectName = item.objectName();
				if (!isInDateRange(objectName, fromDate, toDate)) continue;

				totalBytes += item.size();
				count++;
			}
			return new long[] { totalBytes, count };
		} catch (Exception e) {
			log.warn("Failed to compute bucket size for '{}': {}", bucketName, e.getMessage());
			return new long[] { 0L, 0L };
		}
	}

	/**
	 * Streams bucket contents as a password-protected ZIP directly into {@code sink}.
	 * Heap usage is bounded by the per-object copy buffer regardless of total bucket size,
	 * so this method scales to GB-class buckets.
	 *
	 * If fromDate and/or toDate are provided, only objects whose date-folder
	 * (dd-MM-yyyy from the object path prefix) falls within the range are included.
	 *
	 * The {@code sink} is NOT closed by this method; the caller owns its lifecycle.
	 *
	 * @param bucketName MinIO bucket name
	 * @param fromDate   optional start of date range (inclusive), or null for no lower bound
	 * @param toDate     optional end of date range (inclusive), or null for no upper bound
	 * @param sink       OutputStream the ZIP is written to
	 */
	public void streamBucketAsZip(String bucketName, LocalDate fromDate, LocalDate toDate, OutputStream sink) {
		try {
			bucketName = bucketName.toLowerCase();
			if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build())) {
				throw new CustomException("BUCKET_NOT_FOUND", "Bucket '" + bucketName + "' does not exist.");
			}

			ZipParameters zipParameters = new ZipParameters();
			zipParameters.setCompressionMethod(CompressionMethod.DEFLATE);
			zipParameters.setEncryptFiles(true);
			zipParameters.setEncryptionMethod(EncryptionMethod.AES);
			zipParameters.setAesKeyStrength(AesKeyStrength.KEY_STRENGTH_256);

			// Wrap sink so that closing the ZipOutputStream (which finalises the central
			// directory) does not also close the caller's stream — the controller's
			// StreamingResponseBody is responsible for that.
			try (ZipOutputStream zos = new ZipOutputStream(new NonClosingOutputStream(sink), backupPassword.toCharArray())) {
				Iterable<Result<Item>> objects = minioClient.listObjects(
						ListObjectsArgs.builder().bucket(bucketName).recursive(true).build()
				);

				for (Result<Item> result : objects) {
					Item item = result.get();
					if (item.isDir()) continue;

					String objectName = item.objectName();

					if (!isInDateRange(objectName, fromDate, toDate)) continue;

					try (InputStream inputStream = minioClient.getObject(
							GetObjectArgs.builder().bucket(bucketName).object(objectName).build())) {
						zipParameters.setFileNameInZip(objectName);
						zos.putNextEntry(zipParameters);
						IOUtils.copy(inputStream, zos);
						zos.closeEntry();
					}
				}
			}

			log.info("Password-protected ZIP streamed for bucket '{}'", bucketName);
		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			log.error("Streaming ZIP failed for bucket '{}': {}", bucketName, e.getMessage(), e);
			throw new CustomException("DOWNLOAD_FAILED", "Unable to download bucket as ZIP.");
		}
	}

	public int uploadZipToBucket(MultipartFile zipFile, String bucketName) {
		try {
			return streamUploadZipToBucket(zipFile.getInputStream(), bucketName);
		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			log.error("Multipart ZIP upload to bucket '{}' failed: {}", bucketName, e.getMessage(), e);
			throw new CustomException("UPLOAD_FAILED", "Unable to upload ZIP to bucket. Ensure the ZIP was created using the correct backup password.");
		}
	}

	/**
	 * Streams a password-protected ZIP body straight from {@code zipBody} into MinIO.
	 * Each ZIP entry is pushed to MinIO via a multipart-upload PutObject with a 10 MB
	 * part buffer, so heap usage is bounded regardless of total upload size or any
	 * single object's size.
	 *
	 * The {@code zipBody} stream is consumed and closed by this method.
	 *
	 * @return number of objects uploaded
	 */
	public int streamUploadZipToBucket(InputStream zipBody, String bucketName) {
		final long partSize = 10L * 1024 * 1024; // 10 MB — meets MinIO 5MB minimum, balances RTT vs memory
		try {
			bucketName = bucketName.toLowerCase();
			if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build())) {
				minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
			}

			int count = 0;
			try (ZipInputStream zis = new ZipInputStream(zipBody, backupPassword.toCharArray())) {
				LocalFileHeader entry;
				while ((entry = zis.getNextEntry()) != null) {
					if (entry.isDirectory()) continue;

					String objectName = entry.getFileName();
					// Wrap zis so MinIO's putObject does not close our outer
					// ZipInputStream — we still need to read the next entry.
					minioClient.putObject(
							PutObjectArgs.builder()
									.bucket(bucketName)
									.object(objectName)
									.stream(new NonClosingInputStream(zis), -1, partSize)
									.build()
					);
					count++;
				}
			}

			log.info("Streamed {} file(s) from password-protected ZIP to bucket '{}'", count, bucketName);
			return count;
		} catch (CustomException e) {
			throw e;
		} catch (Exception e) {
			log.error("Stream upload to bucket '{}' failed: {}", bucketName, e.getMessage(), e);
			throw new CustomException("UPLOAD_FAILED", "Unable to upload ZIP to bucket. Ensure the ZIP was created using the correct backup password.");
		}
	}

	@Transactional
	public void uploadFileCount(FileCountUpdateDto dto) {

		FileStoreDetails fileStoreDetails =
				fileStoreDetailsRepo.findByFilestoreId(dto.getFileStoreId());

		if (fileStoreDetails == null) {
			throw new CustomException("NOT_FOUND", "File store ID not found.");
		}

		if(!Objects.equals(fileStoreDetails.getUserIdMasterQnCode(), dto.getUserIdMasterQnCode())) {
			throw new CustomException("INVALID_ACCESS","You are not allowed to access this file.");
		}

		fileStoreDetails.setFileCount(dto.getFileCount());
		fileStoreDetailsRepo.save(fileStoreDetails);
	}


	public List<FilestoreResponse> getFileDetails(@Valid GetFilesDto getFilesDto) {
		List<FileStoreDetails> fileStoreDetailsList = fileStoreDetailsRepo.findAllByUserIdMasterQnCode(getFilesDto.getUserIdMasterQnCode());
		if(fileStoreDetailsList == null || fileStoreDetailsList.isEmpty()) {
			throw new CustomException("NO_FILE_FOUND", "No file details found.");
		}

		return fileStoreDetailsList.stream()
				.map(fileStoreDetails -> {
					FilestoreResponse filestoreResponse = new FilestoreResponse();
					filestoreResponse.setFilename(fileStoreDetails.getFilename());
					filestoreResponse.setFilestore_id(String.valueOf(fileStoreDetails.getUuid()));
					filestoreResponse.setUser_uuid(fileStoreDetails.getAuditDetails().getCreatedBy());
					filestoreResponse.setModule_id(null);
					filestoreResponse.setTenant_id(null);
					return filestoreResponse;
				    })
				.collect(Collectors.toList());

	}
}
