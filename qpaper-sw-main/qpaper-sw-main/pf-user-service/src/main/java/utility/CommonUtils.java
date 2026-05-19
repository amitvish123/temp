package utility;


import org.apache.poi.ss.usermodel.*;
import org.bel.userservice.dto.ExcelDataType;
import org.bel.userservice.entity.User;
import org.bel.userservice.repository.UserRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.stream.Collectors;

@Component
@Slf4j
public class CommonUtils {
	
	@Value("${user.template.header}")
    private String userTemplate;

    @Value("${enuSup.template.header}")
    private String enuSupTemplate;
	
    public List<String> getHeaders(ExcelDataType excelDataType) {
        String template = switch (excelDataType) {
            case USER_DATA -> userTemplate;
            case ENU_SUP_DATA -> enuSupTemplate;
            default -> throw new IllegalArgumentException("Invalid template type: " + excelDataType);
        };
        return parseHeaders(template);
    }

    /**
     * Parse headers from template string
     */
    public List<String> parseHeaders(String template) {
        return Arrays.stream(template.split(","))
                .map(header -> header.trim().replaceAll("^\"|\"$", ""))  // Remove quotes per header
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
            if (cell == null || cell.getCellType() != CellType.STRING) continue;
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
     * Generic method to clear repository data with logging
     */
    public void clearRepositoryData(UserRepo userRepo, boolean deleteTestUsers) {
        try {
            long count = userRepo.count();
            if (count == 0) {
                log.info("No existing User records found to delete");
                return;
            }

            log.info("Preparing to clear User records. Total records: {}", count);

            if (deleteTestUsers) {
                // Delete all users
                userRepo.deleteAll();
                log.info("Successfully deleted all User records (including test users)");
            } else {
                // Delete only users NOT starting with "TEST_"
                List<User> usersToDelete = userRepo.findByUsernameNotStartingWith("TEST_");
                userRepo.deleteAll(usersToDelete);
                log.info("Deleted {} User records (excluding test users)", usersToDelete.size());
            }

        } catch (Exception e) {
            log.error("Failed to clear User records: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to clear User data", e);
        }
    }

    /**
     * Generic method to clear only enumerator and supervisor repository data with logging
     */
    public void clearRepositoryDataV1(UserRepo userRepo, boolean deleteTestUsers) {
        try {
            long count = userRepo.count();
            if (count == 0) {
                log.info("No existing User records found to delete");
                return;
            }

            log.info("Preparing to clear User records. Total records: {}", count);

            if (deleteTestUsers) {
                // Delete all users
                userRepo.deleteAll();
                log.info("Successfully deleted all User records (including test users)");
            } else {
                // Delete only the users NOT starting with "TEST_" and having 'ENUMERATOR' or 'SUPERVISOR' role
                List<User> userList = userRepo.findUsersByHavingEnumeratorOrSupervisorRoles("TEST_");
                List<UUID> uuidList = userList.stream()
                        .map(User::getUuid) // extract UUID from each User
                        .toList();           // collect into a List

                log.info("UUID LIST: {}", uuidList);

                userRepo.deleteAll(userList);
            }

        } catch (Exception e) {
            log.error("Failed to clear User records: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to clear User data", e);
        }
    }

}