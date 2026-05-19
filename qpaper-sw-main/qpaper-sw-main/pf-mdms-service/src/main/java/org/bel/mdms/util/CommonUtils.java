package org.bel.mdms.util;

import org.apache.poi.ss.usermodel.*;
import org.bel.mdms.dto.ExcelDataType;
import org.bel.mdms.entity.*;
import org.bel.mdms.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Component
@Slf4j
public class CommonUtils {
	@Value("${role.template.header}")
    private String roleTemplate;
	
	@Value("${tenant.template.header}")
    private String tenantTemplate;
	
	@Value("${resource.template.header}")
	private String resourceTemplate;
	
	@Value("${resource.access.template.header}")
	private String resourceAccessTemplate;
	
	@Value("${module.template.header}")
	private String moduleTemplate;
	
	@Value("${role.template.sheet}")
    private String roleSheet;
	
	@Value("${tenant.template.sheet}")
    private String tenantSheet;
	
	@Value("${resource.template.sheet}")
    private String resourceSheet;
	
	@Value("${module.template.sheet}")
    private String moduleSheet;
	
	@Value("${dept.template.header}")
	private String deptTemplate;
	
	@Value("${dept.template.sheet}")
    private String deptSheet;
	
	@Autowired
	private TenantRepo tenantRepo;

	@Autowired
	private UserRepo userRepo;
	
    public List<String> getHeaders(ExcelDataType excelDataType) {
        String template = switch (excelDataType) {
        	case ROLE_DATA -> roleTemplate;
            case TENANT_DATA -> tenantTemplate;
            case RESOURCE_DATA -> resourceTemplate;
            case RESOURCE_ACCESS_DATA -> resourceAccessTemplate;
            case MODULE_DATA -> moduleTemplate;
            case DEPARTMENT_DATA -> deptTemplate;
            default -> throw new IllegalArgumentException("Invalid template type: " + excelDataType);
        };
        return parseHeaders(template);
    }
    
    public String getDefaultSheetName(ExcelDataType type) {
        return switch (type) {
            case ROLE_DATA -> roleSheet;
            case TENANT_DATA -> tenantSheet;
            case RESOURCE_DATA -> resourceSheet;
            case RESOURCE_ACCESS_DATA -> resourceSheet;
            case MODULE_DATA -> moduleSheet;
            case DEPARTMENT_DATA -> deptSheet;
            // Add other cases as needed
            default -> throw new IllegalArgumentException("Invalid Sheet Names.");
        };
    }

    /**
     * Parse headers from template string
     */
    public List<String> parseHeaders(String template) {
        return Arrays.stream(template.replaceAll("^\"|\"$", "").split(","))
                .map(String::trim)
                .collect(Collectors.toList());
    }

    /**
     * Build header index map from Excel row
     */
    public Map<String, Integer> buildHeaderIndexMap(Row headerRow, List<String> expectedHeaders) 
            throws InvalidDataException {
        Map<String, Integer> headerIndexMap = new HashMap<>();
        Set<String> foundHeaders = new HashSet<>();

        // Build map of header names to their index
        for (Cell cell : headerRow) {
            String cellValue = cell.getStringCellValue().trim().replace('\u00A0', ' ');
            headerIndexMap.put(cellValue, cell.getColumnIndex());
            foundHeaders.add(cellValue);
        }

        // Validate all expected headers are present
        for (String expected : expectedHeaders) {
            String cleanExpected = expected.trim().replace('\u00A0', ' ');
            if (!foundHeaders.contains(cleanExpected)) {
                throw new InvalidDataException("Missing expected header: " + cleanExpected);
            }
        }

        // Return only expected headers
        Map<String, Integer> result = new HashMap<>();
        for (String header : expectedHeaders) {
            result.put(header, headerIndexMap.get(header));
        }
        return result;
    }

    /**
     * Check if Excel row is empty
     */
    public boolean isRowEmpty(Row row) {
        if (row == null) return true;
        for (Cell cell : row) {
            if (cell != null && cell.getCellType() != CellType.BLANK && 
                !cell.toString().trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Get cell from row using header map
     */
    public Cell getCell(Row row, Map<String, Integer> headerMap, String headerName) {
        Integer colIndex = headerMap.get(headerName);
        return colIndex != null ? row.getCell(colIndex) : null;
    }

    /**
     * Convert cell value to string
     */
    public String getCellValueAsString(Cell cell) {
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? cell.getDateCellValue().toString()
                    : String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    /**
     * Parse date from cell
     */
    public Long parseDate(Cell cell) {
        if (cell == null) return null;

        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue().toInstant().toEpochMilli();
        }

        if (cell.getCellType() == CellType.STRING) {
            String dateStr = cell.getStringCellValue().trim();
            if (dateStr.isEmpty()) return null;
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
                LocalDate localDate = LocalDate.parse(dateStr, formatter);
                return localDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
            } catch (DateTimeParseException e) {
                System.err.println("Invalid date string: " + dateStr);
            }
        }
        return null;
    }

    /**
     * Parse double from cell
     */
    public Double parseDouble(Cell cell) {
        if (cell == null || cell.getCellType() != CellType.NUMERIC) return null;
        return cell.getNumericCellValue();
    }

    /**
     * Parse integer from cell
     */
    public Integer parseInteger(Cell cell) {
        if (cell == null || cell.getCellType() != CellType.NUMERIC) return null;
        return (int) cell.getNumericCellValue();
    }

    /**
     * Parse long from cell
     */
    public Long parseLong(Cell cell) {
        if (cell == null || cell.getCellType() != CellType.NUMERIC) return null;
        return (long) cell.getNumericCellValue();
    }
    
    /**
     * Parse Big Decimal from cell
     */
    public BigDecimal parseBigDecimal(Cell cell) {
	    if (cell == null || cell.getCellType() != CellType.NUMERIC) return null;
	    return BigDecimal.valueOf(cell.getNumericCellValue());
	}

    /**
     * Validate unique field in list
     */
    public <T> List<String> validateUniqueField(List<T> items, 
            java.util.function.Function<T, Object> fieldExtractor, String fieldName) {
        List<String> errors = new ArrayList<>();
        Set<Object> seenValues = new HashSet<>();
        int rowNumber = 1;

        for (T item : items) {
            Object value = fieldExtractor.apply(item);
            if (value == null || (value instanceof String && ((String) value).trim().isEmpty())) {
                errors.add("Row " + rowNumber + ": " + fieldName + " is null or empty");
            } else if (!seenValues.add(value)) {
                errors.add("Row " + rowNumber + ": Duplicate " + fieldName + " found: " + value);
            }
            rowNumber++;
        }
        return errors;
    }

    /**
     * Generic method to clear repository data with logging
     */
    public <T> void clearRepositoryData(org.springframework.data.jpa.repository.JpaRepository<T, ?> repository,
            String entityName, boolean deleteTestInstances) {
        try {
            long count = repository.count();
            if (count > 0) {
				if (deleteTestInstances) {
					log.info("Clearing all existing {} records. Total records to delete: {}", entityName, count);
					repository.deleteAll();
					log.info("Successfully cleared all existing {} records", entityName);
				} else {
					deleteOtherInstances(entityName);
				}
            } else {
                log.info("No existing {} records found to delete", entityName);
            }
        } catch (Exception e) {
            log.error("Failed to clear existing {} records: {}", entityName, e.getMessage(), e);
            throw new RuntimeException("Failed to clear existing " + entityName + " data", e);
        }
    }
    
    private void deleteOtherInstances(String entityName) {
		// TODO Auto-generated method stub
		if(entityName.equals("User")) {
			// Delete only users NOT starting with "TEST_"
            List<User> usersToDelete = userRepo.findByUsernameNotStartingWith("TEST_");
            userRepo.deleteAll(usersToDelete);
            log.info("Deleted {} User records (excluding test users)", usersToDelete.size());
		}
		if(entityName.equals("Tenant")) {
			List<Tenant> tenantsToDelete = tenantRepo.findByDescriptionNotHaving("test");
			tenantRepo.deleteAll(tenantsToDelete);
            log.info("Deleted {} Tenant instance records (excluding test tenant instance)", tenantsToDelete.size());
		}
	}

	public LocalDateTime epochToLocalDateTime(Long epochMillis) {
        if (epochMillis == null) {
            return null;
        }
        return Instant.ofEpochMilli(epochMillis)
                      .atZone(ZoneId.of("Asia/Kolkata")) // IST timezone
                      .toLocalDateTime();
    }

}