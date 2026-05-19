package org.bel.mdms.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.bel.mdms.dto.*;
import org.bel.mdms.entity.*;
import org.bel.mdms.repository.*;
import org.bel.mdms.util.*;
import org.bel.mdms.util.CustomException;
import org.bel.mdms.util.InvalidDataException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class DepartmentService {
	
	@Autowired
	private RoleRepo roleRepo;
	
	@Autowired
	private DepartmentRepo deptRepo;
	
	@Autowired
    private CommonUtils commonUtils;

	public DeptBulkResponseDto createBulkDeptment(MultipartFile file, RequestInfo requestInfo, String actionType)
			throws InvalidDataException, IOException {
		// TODO Auto-generated method stub
		if ("DELETE_AND_UPDATE".equals(actionType)) {
			commonUtils.clearRepositoryData(deptRepo, "Department", true);
		}

		List<DepartmentDto> depts = parseExcelFile(file, ExcelDataType.DEPARTMENT_DATA);
		return processDeptCreation(requestInfo, depts);

	}

	@SuppressWarnings("unchecked")
	private <T> List<T> parseExcelFile(MultipartFile file, ExcelDataType excelDataType)
			throws IOException, InvalidDataException {
		List<T> resultList = new ArrayList<>();

		try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
			String defaultSheetName = commonUtils.getDefaultSheetName(excelDataType);
			Sheet sheet = workbook.getSheet(defaultSheetName);

			// Fallback to first sheet if named sheet is not found
			if (sheet == null) {
				sheet = workbook.getSheetAt(0);
			}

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
				case DEPARTMENT_DATA -> (T) mapRowToDeptDto(row, headerMap);
				default -> throw new InvalidDataException("Unknown Excel type: " + excelDataType);
				};
				resultList.add(dto);
			}
		}
		return resultList;
	}

	private DepartmentDto mapRowToDeptDto(Row row, Map<String, Integer> headerMap) {
		String code = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "code"));
		String desc = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "description"));
		String parentTenantRoleId = commonUtils.getCellValueAsString(commonUtils.getCell(row, headerMap, "parent_tenant_role"));

		return DepartmentDto.builder().id(parentTenantRoleId.toUpperCase() + "." + code.toUpperCase()).description(desc).parentTenantRole(parentTenantRoleId).build();
	}

	private DeptBulkResponseDto processDeptCreation(RequestInfo requestInfo, List<DepartmentDto> depts) {
		List<Department> createdDepartments = new ArrayList<>();
		List<String> errorDescList = new ArrayList<>();
		int totalDepartmentsSent = depts.size();
		int totalDepartmentsCreated = 0;
		int totalDepartmentsNotCreated = 0;
		int rowNo = 2;

		for (DepartmentDto dept : depts) {
			try {
				DepartmentRequestDto deptRequestDto = DepartmentRequestDto.builder().departmentDto(dept)
						.requestInfo(requestInfo).build();

				Department createdDepartment = createDepartment(deptRequestDto);
				createdDepartments.add(createdDepartment);
				totalDepartmentsCreated++;

			} catch (CustomException ce) {
				totalDepartmentsNotCreated++;
				errorDescList.add("Row: " + rowNo + " - " + ce.getMessage());
				log.warn("CustomException during department creation at row {}: {}", rowNo, ce.getMessage());
			} catch (Exception e) {
				totalDepartmentsNotCreated++;
				errorDescList.add("Row: " + rowNo + " - Unexpected error: " + e.getMessage());
				log.error("Unexpected error during department creation at row {}: {}", rowNo, e.getMessage(), e);
			}
			rowNo++;
		}

		return DeptBulkResponseDto.builder().totalDepartmentsSentForCreation(totalDepartmentsSent)
				.totalDepartmentsCreated(totalDepartmentsCreated).totalDepartmentsNotCreated(totalDepartmentsNotCreated)
				.departmentsCreated(createdDepartments).errorDescList(errorDescList).build();
	}

	private Department createDepartment(DepartmentRequestDto deptRequestDto) {
		// TODO Auto-generated method stub
		DepartmentDto dto = deptRequestDto.getDepartmentDto();
		Role parentTenantRole = null;

		if (dto.getId() == null) {
			throw new CustomException("INVALID_INPUT", "Department code must not be empty.");
		}

		if (dto.getParentTenantRole() != null) {
			parentTenantRole = roleRepo.findById(dto.getParentTenantRole())
					.orElseThrow(() -> new CustomException("NOT_FOUND", "Parent Tenant Role not found."));

			if ("USER".equals(parentTenantRole.getType())) {
				throw new CustomException("INVALID_TYPE", "Parent Tenant Role must be of type 'ORG'.");
			}
		} else {
			throw new CustomException("INVALID_INPUT", "Parent Tenant Role must not be empty.");
		}

		Department dept = Department.builder().id(dto.getId())
				.description(dto.getDescription()).parent_tenant_role(parentTenantRole)
				.auditDetails(PfUtil.generateAuditDetails(
						deptRequestDto.getRequestInfo().getUserInfo().getUserDetails(), true, null))
				.build();

		return deptRepo.save(dept);
	}
}
