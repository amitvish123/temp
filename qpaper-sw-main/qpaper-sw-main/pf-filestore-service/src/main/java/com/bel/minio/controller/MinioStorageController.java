package com.bel.minio.controller;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;
import javax.imageio.ImageIO;

import com.bel.minio.dto.*;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.PDFTextStripperByArea;
import org.apache.tika.Tika;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import com.bel.minio.adapter.MinioAdapter;
import com.bel.minio.config.FileStoreConfig;
import com.bel.minio.entity.FileStoreDetails;
import com.bel.minio.errorhandler.CustomException;
import com.bel.minio.model.FilestoreResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.minio.messages.Bucket;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/filestore")
@Slf4j
public class MinioStorageController {
	@Autowired
	private MinioAdapter minioAdapter;

	@Autowired
	private FileStoreConfig fileStoreConfig;

	@GetMapping("/buckets")
	public ResponseEntity<List<Bucket>> listBuckets() {

		List<Bucket> buckets = minioAdapter.getAllBuckets();
		System.out.println(buckets.get(0).name());
		return new ResponseEntity<>(buckets, HttpStatus.OK);
		// return buckets;
	}

	@PostMapping(path = "/createbucket")
	public List<Bucket> createBucket(@RequestBody String bucket) throws IOException {
		minioAdapter.createBucket(bucket);
		return minioAdapter.getAllBuckets();
	}

	@PostMapping(path = "/_create", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
	public FilestoreResponse uploadFile(@RequestHeader(name = "Authorization") String token,
			@RequestPart(value = "file", required = true) MultipartFile files,
			@RequestPart(value = "uploadFileDtoStr", required = true) @Valid String uploadFileDtoStr) {

		UploadFileDto uploadFileDto = null;
		ObjectMapper objectMapper = new ObjectMapper();
		try {
			uploadFileDto = objectMapper.readValue(uploadFileDtoStr, UploadFileDto.class);
		} catch (JsonProcessingException e) {
			e.printStackTrace();
		}

		String authToken = token.replace("Bearer ", "");
		AuthResponseDto userInfo = minioAdapter.getUserInfo(authToken);

//		use if checking locally
//		UserInfo userInfo = uploadFileDto.getRequestInfo().getUserInfo();

		//String accessType = uploadFileDto.getFileStoreDetailsDto().getAccessType();

//		if (!accessType.equalsIgnoreCase("OPEN") && !accessType.equalsIgnoreCase("RESTRICTED")) {
//			throw new CustomException("INVALID_ACCESS_TYPE", "Access Permission data is not proper.");
//		}
		String accessType = Optional.ofNullable(
				uploadFileDto.getFileStoreDetailsDto().getAccessType()
		).orElse("").trim();

		if (!List.of("OPEN", "RESTRICTED").contains(accessType.toUpperCase())) {
			throw new CustomException("INVALID_ACCESS_TYPE", "Access Permission data is not proper.");
		}

		if (validateFile(files)) {
			// minioAdapter.uploadFile(filepath, inputStream, files.getSize(), null);
			if(userInfo != null && userInfo.getSelectedRoleIds().contains("BOARD.ADMIN")) {
                uploadFileDto.getFileStoreDetailsDto().setMaxAllowedFileNumber(2);
			}
			else{
				uploadFileDto.getFileStoreDetailsDto().setMaxAllowedFileNumber(1);
			}
			FileStoreDetails fileStoreDetails = minioAdapter.uploadFiles(files, null, uploadFileDto, userInfo);
			FilestoreResponse filestoreResponse = minioAdapter.saveFilestoreDtls(uploadFileDto.getFileStoreDetailsDto(),
					fileStoreDetails, userInfo);
			// result.put("key", files.getOriginalFilename());
			return filestoreResponse;
		}
		throw new CustomException("INVALID_INPUT", "Please upload valid file");
	}

	@PostMapping(path = "/_staticCreate", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
	public FilestoreResponse _staticCreate(@RequestHeader(name = "Authorization") String token,
			@RequestPart(value = "file", required = true) MultipartFile files) {

		String authToken = token.replace("Bearer ", "");
		AuthResponseDto userInfo = minioAdapter.getUserInfo(authToken);

		if (validateFile(files)) {
			FileStoreDetails fileStoreDetails = minioAdapter.uploadStaticFiles(files, userInfo);
			FilestoreResponse filestoreResponse = minioAdapter.saveFilestoreDtls(null, fileStoreDetails, userInfo);
			// result.put("key", files.getOriginalFilename());
			return filestoreResponse;
		}
		throw new CustomException("INVALID_INPUT", "Please upload valid file");
	}

	@PostMapping(path = "/_update")
	public FilestoreResponse updateFileStoreData(@RequestBody UploadFileDto uploadFileDto) {
		return minioAdapter.updateFileData(uploadFileDto);
	}

	private boolean validateFile(MultipartFile files) {
		InputStream inputStream = null;
		try {
			inputStream = files.getInputStream();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		Map<String, List<String>> allowedFormatsMap = fileStoreConfig.getAllowedFormatsMap();
		// Set<String> keySet = fileStoreConfig.getAllowedKeySet();
		// String inputStreamAsString = null;
		String inputFormat = null;
		String extension = FilenameUtils.getExtension(files.getOriginalFilename()).toLowerCase();
		// System.out.println("filename is " + files.getOriginalFilename());
		// System.out.println("extension is " + extension);
		try {
			if (!allowedFormatsMap.containsKey(extension)) {
				// result.put("error", "Inalvid input provided for file : " + extension
				// + ", please upload any of the allowed formats : " + keySet);
				inputStream.close();
				throw new CustomException("INVALID_INPUT", "Please upload any of the allowed formats");
			}
			Tika tika = new Tika();

			inputFormat = tika.detect(inputStream);
			System.out.println(" the file format is : " + inputFormat);

			if (!allowedFormatsMap.get(extension).contains(inputFormat)) {
				// result.put("error", "Inalvid input provided for file, the extension does not
				// match the file format."
				// + " Please upload any of the allowed formats : " + keySet);
				inputStream.close();
				throw new CustomException("INVALID_INPUT", "Extension does not match the file format.");
			}

			PDDocument document = null;
			BufferedImage image = null;

			if (files.getSize() > fileStoreConfig.getMaxFileSize()) {
				System.out.println("File size is exceeds the allowed limit.");
				inputStream.close();
				throw new CustomException("INVALID_INPUT", "File size is exceeds the allowed limit.");
			}
			if (extension.equalsIgnoreCase("png") || extension.equalsIgnoreCase("jpg")
					|| extension.equalsIgnoreCase("jpeg")) {
				image = ImageIO.read(files.getInputStream());
				if (image == null) {
					inputStream.close();
					throw new CustomException("INVALID_INPUT", "Invalid image content");
				}
			} else if (extension.equalsIgnoreCase("pdf")) {
				document = Loader.loadPDF(files.getBytes());
				if (document == null) {
					inputStream.close();
					throw new CustomException("INVALID_INPUT", "Invalid document content");
				}
				if (!document.isEncrypted()) {
					PDFTextStripperByArea stripper = new PDFTextStripperByArea();
					stripper.setSortByPosition(true);
					PDFTextStripper tStripper = new PDFTextStripper();
					String pdfFileInText = tStripper.getText(document);

					if (pdfFileInText.contains("malware") || pdfFileInText.contains("virus")) {
						inputStream.close();
						throw new CustomException("INVALID_INPUT", "Potential malicious content detected!");
					}

					if (pdfFileInText.matches(".*(https?|ftp)://.*")) {
						inputStream.close();
						throw new CustomException("INVALID_INPUT", "Potential malicious URL detected!");
					}
				}

			}
		} catch (Exception e) {
			e.printStackTrace();
			throw new CustomException("INVALID_INPUT", "Unable to upload file.");
		}
		return true;
	}

	@GetMapping(path = "/_get")
	public ResponseEntity<ByteArrayResource> downloadFile(@RequestParam(value = "file", required = true) String file)
			throws IOException {
		FileStoreDetails dtls = minioAdapter.getfileStoreDetails(file);

		byte[] data = minioAdapter.getFile(dtls.getUuid().toString(), dtls.getFilePath(), dtls.getBucketName());
		ByteArrayResource resource = new ByteArrayResource(data);

		return ResponseEntity.ok().contentLength(data.length).header("Content-type", "application/octet-stream")
				// .header("Content-disposition", "attachment; filename=\"" + file + "\"")
				.body(resource);

	}

	@PostMapping(path = "/_download")
	public ResponseEntity<?> getFile(@RequestBody FileStoreIdDto fileStoreSearchDto) throws IOException {
		FileStoreDetails dtls = minioAdapter.getfileStoreDetails(fileStoreSearchDto.getFileStoreId());

		if (!minioAdapter.validateAccess(dtls, fileStoreSearchDto.getRequestInfo())) {
			throw new CustomException("UNAUTHORISED", "User not authorized to access the resource.");
		}

		byte[] data = minioAdapter.getFile(dtls.getUuid().toString(), dtls.getFilePath(), dtls.getBucketName());
		ByteArrayResource resource = new ByteArrayResource(data);

		return ResponseEntity.ok().contentLength(data.length).header("Content-type", "application/octet-stream")
				.header("Content-disposition", "attachment; filename=\"" + dtls.getFilename() + "\"").body(resource);

	}

	@PostMapping(path = "{bucket}/upload", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
	public Map<String, String> uploadFile(@PathVariable("bucket") final String bucket,
			@RequestPart(value = "file", required = false) MultipartFile files) throws IOException {
		Map<String, String> result = new HashMap<>();
		if (validateFile(files)) {
			// minioAdapter.uploadFile(files.getOriginalFilename(), inputStream, user_uuid,
			// bucket);
			result.put("key", files.getOriginalFilename());
		}
		return result;
	}

	@GetMapping(path = "{bucket}/download")
	public ResponseEntity<ByteArrayResource> downloadFile(@PathVariable("bucket") final String bucket,
			@RequestParam(value = "file") String file) throws IOException {
		byte[] data = minioAdapter.getFile(file, null, bucket);
		ByteArrayResource resource = new ByteArrayResource(data);

		return ResponseEntity.ok().contentLength(data.length).header("Content-type", "application/octet-stream")
				.header("Content-disposition", "attachment; filename=\"" + file + "\"").body(resource);

	}

	@GetMapping(path = "/_getMyFileDetails")
	public FileStoreDetailsDto getMyFileStoreDetails(@RequestBody FileStoreIdDto fileStoreIdDto) {

		FileStoreDetails fd = minioAdapter.getfileStoreDetails(fileStoreIdDto.getFileStoreId());

		if (!fd.getAuditDetails().getCreatedBy().equalsIgnoreCase(
				fileStoreIdDto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString())) {
			throw new CustomException("UNAUTHORISED", "User not authorized to access the resource.");
		}

		List<String> accessToTenantRoles = fd.getFileStoreAccessTenantRoleList().stream()
				.map(accessTenantRole -> accessTenantRole.getTenantRoleId().toString()).collect(Collectors.toList());
		List<String> accessToUserInstances = fd.getFileStoreAcessUserInstList().stream()
				.map(accessUser -> accessUser.getUserInstanceId().toString()).collect(Collectors.toList());
		List<AccessToTenantUserRoles> accessToTenantUserRoles = fd.getFileStoreAccessTenantUserRoleList().stream()
				.map(accessTenantUserRole -> AccessToTenantUserRoles.builder()
						.tenantId(accessTenantUserRole.getTenantId())
						.roleId(accessTenantUserRole.getRoleId()).build())
				.collect(Collectors.toList());

		FileStoreDetailsDto fileStoreDetailsDto = FileStoreDetailsDto.builder().fileStoreId(fd.getUuid())
				.moduleId(fd.getModuleId()).accessType(fd.getAccessType()).reason(fd.getReason())
				.applicationNo(fd.getApplicationNo()).accessToTenantRoles(accessToTenantRoles)
				.accessToUserInstances(accessToUserInstances)
				.accessToTenantUserRoles(accessToTenantUserRoles).build();

		return fileStoreDetailsDto;
	}

	@PostMapping("/_delete")
	public FileDeleteResponse deleteFile(@RequestBody FileStoreIdDto fileStoreIdDto) {
		FileStoreDetails fd = minioAdapter.getfileStoreDetails(fileStoreIdDto.getFileStoreId());
		if (!isUUID(fd.getAuditDetails().getCreatedBy())) {
			throw new CustomException("UNAUTHORISED", "User not authorized to delete resource.");
		}
		if(!Objects.equals(fd.getAuditDetails().getCreatedBy(), fileStoreIdDto.getRequestInfo().getUserInfo().getUserDetails().getUuid().toString())) {
			throw new CustomException("UNAUTHORISED", "User not authorized to delete resource.");
		}
		minioAdapter.deleteFile(fileStoreIdDto.getFileStoreId(),null);
		return FileDeleteResponse.builder().message("Deleted Successfully").messageCode("FILE_DELETE_SUCCESS")
				.success(true).build();
	}

	public boolean isUUID(String value) {
		if (value == null || value.isBlank()) return false;
		try {
			UUID.fromString(value);
			return true;
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	@PostMapping(
			path = "/open/{bucket}/_create",
			consumes = MediaType.MULTIPART_FORM_DATA_VALUE
	)
	public FilestoreResponse uploadFileOpen(
			@PathVariable("bucket") String bucket,
			@RequestPart("file") MultipartFile file,
			@RequestPart("request") String requestStr,
			@RequestPart("urn") String urnStr
	) {

		UploadRequestDto dto;
		try {
			dto = new ObjectMapper().readValue(requestStr, UploadRequestDto.class);
		} catch (Exception e) {
			throw new CustomException("INVALID_REQUEST", "Invalid JSON");
		}

		String urn = extractUrn(urnStr);

		if (validateFile(file)) {

			FileStoreDetails fileStoreDetails =
					minioAdapter.uploadFilesOpen(file, bucket, dto, urn);

			return minioAdapter.saveFilestoreDtlsOpen(
					dto.getFileStoreDetailsDto(),
					fileStoreDetails,
					urn
			);
		}

		throw new CustomException("INVALID_INPUT", "Invalid file");
	}

	private String extractUrn(String urnStr) {
		try {
			// plain URN
			if (!urnStr.trim().startsWith("{")) {
				return urnStr.trim();
			}

			// JSON: {"urn":"URN:2024UPSC10102238"}
			ObjectMapper mapper = new ObjectMapper();
			JsonNode node = mapper.readTree(urnStr);
			return node.get("urn").asText();

		} catch (Exception e) {
			return urnStr.trim();
		}
	}

	@PostMapping(value = "/open/_delete",consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public FileDeleteResponse deleteFileOpen(
			@RequestPart("urn") String urnStr,
			@RequestPart("bucket") String bucket,
			@RequestPart("fileStoreId") String fileStoreId) {
		String normalizedBucket = bucket.toLowerCase().trim();

		FileStoreDetails fileStoreDetails = minioAdapter.getfileStoreDetails(fileStoreId);
		if(fileStoreDetails == null){
			throw new CustomException("INVALID_INPUT", "File already deleted. Please refresh the page.");
		}
		if(!fileStoreDetails.getAuditDetails().getCreatedBy().equalsIgnoreCase(extractUrn(urnStr))){
			throw new CustomException("UNAUTHORISED", "User not authorized to delete resource.");
		}

		minioAdapter.deleteFile(fileStoreId,normalizedBucket);

		return FileDeleteResponse.builder()
				.message("Deleted Successfully")
				.messageCode("FILE_DELETE_SUCCESS")
				.success(true)
				.build();
	}

	@PostMapping("/open/updateRefCount")
	public FileDeleteResponse updateRefCount(@Valid @RequestBody FileCountUpdateDto dto) {

		try {
			log.info("Updating file count for fileStoreId: {}", dto.getFileStoreId());

			minioAdapter.uploadFileCount(dto);

			return FileDeleteResponse.builder()
					.message("File count updated successfully.")
					.messageCode("FILE_COUNT_UPDATE_SUCCESS")
					.success(true)
					.build();

		} catch (CustomException e) {
			log.warn("Update error: {}", e.getMessage());
			throw e;

		} catch (Exception e) {
			log.error("Unexpected error while updating file count", e);
			throw new CustomException("INTERNAL_SERVER_ERROR",
					"Something went wrong while updating file count.");
		}
	}


	/**
	 * Returns total byte size and object count for a bucket (with the same date
	 * filtering rules as /downloadAll). Used by clients to drive progress bars.
	 */
	@GetMapping(path = "/{bucket}/size")
	public ResponseEntity<Map<String, Object>> getBucketSize(
			@PathVariable("bucket") String bucket,
			@RequestParam(value = "fromDate", required = false) String fromDateStr,
			@RequestParam(value = "toDate", required = false) String toDateStr) {

		LocalDate fromDate = parseOptionalLocalDate(fromDateStr);
		LocalDate toDate = parseOptionalLocalDate(toDateStr);

		long[] info = minioAdapter.getBucketSize(bucket, fromDate, toDate);
		Map<String, Object> response = new HashMap<>();
		response.put("bucket", bucket);
		response.put("totalBytes", info[0]);
		response.put("fileCount", info[1]);
		return ResponseEntity.ok(response);
	}

	@GetMapping(path = "/{bucket}/downloadAll")
	public ResponseEntity<StreamingResponseBody> downloadBucketAsZip(
			@PathVariable("bucket") String bucket,
			@RequestParam(value = "fromDate", required = false) String fromDateStr,
			@RequestParam(value = "toDate", required = false) String toDateStr) {

		LocalDate fromDate = parseOptionalLocalDate(fromDateStr);
		LocalDate toDate = parseOptionalLocalDate(toDateStr);

		// Stream the password-protected ZIP straight from MinIO into the response so
		// neither this service nor the caller needs to buffer GB-class buckets in heap.
		// Content-Length is unknown — Spring uses Transfer-Encoding: chunked.
		StreamingResponseBody body = sink -> minioAdapter.streamBucketAsZip(bucket, fromDate, toDate, sink);

		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_TYPE, "application/zip")
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + bucket + ".zip\"")
				.body(body);
	}

	@PostMapping(path = "/{bucket}/uploadZip", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
	public ResponseEntity<Map<String, Object>> uploadZipToBucket(
			@PathVariable("bucket") String bucket,
			@RequestPart(value = "file", required = true) MultipartFile zipFile) {

		int uploadedCount = minioAdapter.uploadZipToBucket(zipFile, bucket);

		Map<String, Object> response = new HashMap<>();
		response.put("bucket", bucket);
		response.put("uploadedFiles", uploadedCount);
		response.put("message", "Successfully uploaded " + uploadedCount + " file(s) to bucket '" + bucket + "'");

		return ResponseEntity.ok(response);
	}

	/**
	 * Streaming variant of /uploadZip: accepts the password-protected ZIP as a
	 * raw application/zip body so the entire archive never needs to be buffered
	 * (no multipart, no MultipartFile, no temp file). Used by the qpc /import
	 * endpoint to push GB-class file backups straight from the client → qpc → here
	 * → MinIO with O(1) heap usage along the chain.
	 */
	@PostMapping(path = "/{bucket}/uploadZipStream", consumes = "application/zip")
	public ResponseEntity<Map<String, Object>> uploadZipStreamToBucket(
			@PathVariable("bucket") String bucket,
			HttpServletRequest request) throws IOException {

		int uploadedCount = minioAdapter.streamUploadZipToBucket(request.getInputStream(), bucket);

		Map<String, Object> response = new HashMap<>();
		response.put("bucket", bucket);
		response.put("uploadedFiles", uploadedCount);
		response.put("message", "Successfully uploaded " + uploadedCount + " file(s) to bucket '" + bucket + "'");

		return ResponseEntity.ok(response);
	}

	/** Export table data (pf_filestore_dtls, pf_filestore_acs_tenant_user_roles) for the bucket. */
	@GetMapping(path = "/exportData")
	public ResponseEntity<FilestoreExportDataDto> exportData(
			@RequestParam(value = "bucket") String bucket,
			@RequestParam(value = "fromDate", required = false) String fromDateStr,
			@RequestParam(value = "toDate", required = false) String toDateStr) {
		LocalDate fromDate = parseOptionalLocalDate(fromDateStr);
		LocalDate toDate = parseOptionalLocalDate(toDateStr);
		FilestoreExportDataDto data = minioAdapter.exportData(bucket, fromDate, toDate);
		return ResponseEntity.ok(data);
	}

	/** Upsert table data (pf_filestore_dtls, pf_filestore_acs_tenant_user_roles) from import payload. */
	@PostMapping(path = "/importData")
	public ResponseEntity<Map<String, Object>> importData(@RequestBody FilestoreImportRequestDto request) {
		minioAdapter.importData(request);
		Map<String, Object> response = new HashMap<>();
		response.put("message", "Import successful");
		int details = request.getFileStoreDetails() != null ? request.getFileStoreDetails().size() : 0;
		int embeddedRoles = request.getFileStoreDetails() != null
				? request.getFileStoreDetails().stream()
						.mapToInt(detail -> detail.getFileStoreAccessTenantUserRoles() != null
								? detail.getFileStoreAccessTenantUserRoles().size()
								: 0)
						.sum()
				: 0;
		int roles = embeddedRoles > 0
				? embeddedRoles
				: request.getFileStoreAccessTenantUserRoles() != null ? request.getFileStoreAccessTenantUserRoles().size() : 0;
		response.put("fileStoreDetailsUpserted", details);
		response.put("fileStoreAccessTenantUserRolesUpserted", roles);
		return ResponseEntity.ok(response);
	}

	@PostMapping(path = "/open/_download")
	public ResponseEntity<?> getFile(
			@RequestParam("urn") String urn,
			@RequestParam("fileStoreId") String fileStoreId
	) throws IOException {

		// 🔥 Clean + parse UUID safely
		UUID fsId;
		try {
			fsId = UUID.fromString(fileStoreId.trim());
		} catch (IllegalArgumentException e) {
			throw new CustomException("INVALID_INPUT", "Invalid fileStoreId UUID format");
		}

		FileStoreDetails dtls =
				minioAdapter.getfileStoreDetails(String.valueOf(fsId));

		// 🔐 URN-only access check
		if (!minioAdapter.validateAccessOpen(dtls, urn)) {
			throw new CustomException("UNAUTHORISED", "User not authorized to access the resource.");
		}

		byte[] data = minioAdapter.getFileOpen(
				dtls.getUuid().toString(),
				dtls.getFilePath(),
				dtls.getBucketName()
		);

		ByteArrayResource resource = new ByteArrayResource(data);

		return ResponseEntity.ok()
				.contentLength(data.length)
				.header(HttpHeaders.CONTENT_TYPE, "application/octet-stream")
				.header(
						HttpHeaders.CONTENT_DISPOSITION,
						"attachment; filename=\"" + dtls.getFilename() + "\""
				)
				.body(resource);
	}

	@PostMapping("/open/getFiles")
	public ResponseEntity<?> getFileDetails(@RequestBody @Valid GetFilesDto getFilesDto){
		try{
			List<FilestoreResponse> filestoreResponse = minioAdapter.getFileDetails(getFilesDto);
			return ResponseEntity.ok(filestoreResponse);
		}catch (CustomException e) {
			log.warn("Fetch error: {}", e.getMessage());
			throw e;

		} catch (Exception e) {
			log.error("Unexpected error while fetching file Details", e);
			throw new CustomException("INTERNAL_SERVER_ERROR",
					"Something went wrong while updating file count.");
		}
	}

private static final DateTimeFormatter ISO_LOCAL_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
private static final DateTimeFormatter ISO_LOCAL_DATE_TIME = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
private static final DateTimeFormatter FILEPATH_DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");

	/**
	 * Parses an optional date string into LocalDate.
	 * Supports:
	 * - ISO-8601 date: yyyy-MM-dd
	 * - ISO-8601 local datetime: yyyy-MM-ddTHH:mm:ss
	 * - dd-MM-yyyy (matching the bucket folder pattern)
	 */
	private LocalDate parseOptionalLocalDate(String value) {
		if (value == null || value.isBlank()) return null;
		String v = value.trim();
		try {
			// first try ISO yyyy-MM-dd
			return LocalDate.parse(v, ISO_LOCAL_DATE);
		} catch (DateTimeParseException e) {
			try {
				// then try ISO local date-time and take only the date part
				return LocalDateTime.parse(v, ISO_LOCAL_DATE_TIME).toLocalDate();
			} catch (DateTimeParseException e1) {
				try {
					// finally try dd-MM-yyyy (same as MinIO folder path)
					return LocalDate.parse(v, FILEPATH_DATE);
				} catch (DateTimeParseException e2) {
					throw new CustomException("INVALID_DATE",
							"Invalid date format: " + value + ". Use yyyy-MM-dd, yyyy-MM-ddTHH:mm:ss or dd-MM-yyyy.");
				}
			}
		}
	}
}
