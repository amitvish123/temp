package com.examcontest.qpc.utils;

import com.examcontest.qpc.exception.CustomException;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Slf4j
public class ExcelValidation {

    private ExcelValidation() {
        // utility class
    }

    private static final List<String> ALLOWED_EXTENSIONS = List.of(
            "xlsx", "xls", "xlsm"
    );

    private static final List<String> ALLOWED_MIME_TYPES = List.of(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", // .xlsx
            "application/vnd.ms-excel",                                           // .xls
            "application/vnd.ms-excel.sheet.macroEnabled.12",                    // .xlsm (some browsers)
            "application/vnd.ms-excel.sheet.macroenabled.12"                     // .xlsm (lowercase - most browsers)
    );

    // ============================================
    // Main validation method
    // ============================================
    public static void validateExcelFile(MultipartFile file, List<String> sheetsToValidate) {
        if (file == null || file.isEmpty()) {
            throw new CustomException("INVALID_FILE", "File is empty or not provided");
        }
        String originalFilename = file.getOriginalFilename();
        validateFileName(originalFilename);
        validateMimeType(file.getContentType());
        validateWorkbookSheets(file, originalFilename, sheetsToValidate);
    }

    private static final int MAX_FILENAME_LENGTH = 50;

    private static void validateFileName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new CustomException("INVALID_FILE", "File name is missing");
        }

        if (originalFilename.length() > MAX_FILENAME_LENGTH) {
            throw new CustomException(
                    "INVALID_FILE_NAME",
                    "File name is too long. Maximum allowed length is " + MAX_FILENAME_LENGTH + " characters"
            );
        }

        String baseFilename = originalFilename.contains(".")
                ? originalFilename.substring(0, originalFilename.lastIndexOf("."))
                : originalFilename;
        if (!baseFilename.matches("^[a-zA-Z0-9 _\\-]+$")) {
            throw new CustomException(
                    "INVALID_FILE_NAME",
                    "File name contains invalid characters. Only letters, numbers, spaces, hyphens, and underscores are allowed"
            );
        }

        int dotIndex = originalFilename.lastIndexOf(".");
        if (dotIndex == -1 || dotIndex == originalFilename.length() - 1) {
            throw new CustomException(
                    "INVALID_FILE_TYPE",
                    "File '" + originalFilename + "' has no extension. Only .xlsx, .xls and .xlsm files are allowed"
            );
        }

        String extension = originalFilename.substring(dotIndex + 1).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new CustomException(
                    "INVALID_FILE_TYPE",
                    "Invalid file type: '" + extension + "'. Only .xlsx, .xls and .xlsm files are allowed"
            );
        }
    }

    private static void validateMimeType(String contentType) {
        if (contentType == null || ALLOWED_MIME_TYPES.stream()
                .noneMatch(allowed -> allowed.equalsIgnoreCase(contentType.trim()))) {
            throw new CustomException(
                    "INVALID_FILE_TYPE",
                    "Invalid content type: '" + contentType + "'. Only Excel files are allowed"
            );
        }
    }

    private static void validateWorkbookSheets(MultipartFile file, String originalFilename, List<String> sheetsToValidate) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new CustomException("INVALID_FILE", "Excel file contains no sheets");
            }
            if (sheetsToValidate != null && !sheetsToValidate.isEmpty()) {
                validateRequestedSheets(workbook, sheetsToValidate);
            } else {
                for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                    Sheet sheet = workbook.getSheetAt(i);
                    validateSheetData(sheet, sheet.getSheetName());
                }
            }
            log.info("Excel file '{}' validated successfully", originalFilename);
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse Excel file: {}", e.getMessage(), e);
            throw new CustomException("INVALID_FILE", "Failed to read Excel file. Ensure it is a valid .xlsx, .xls or .xlsm file");
        }
    }

    private static void validateRequestedSheets(Workbook workbook, List<String> sheetsToValidate) {
        List<String> availableSheets = new ArrayList<>();
        for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
            availableSheets.add(workbook.getSheetAt(i).getSheetName());
        }
        List<String> missingSheets = sheetsToValidate.stream()
                .filter(s -> !availableSheets.contains(s))
                .toList();
        if (!missingSheets.isEmpty()) {
            throw new CustomException(
                    "SHEET_NOT_FOUND",
                    "Following sheets not found in Excel file: " + missingSheets + ". Available sheets: " + availableSheets
            );
        }
        for (String sheetName : sheetsToValidate) {
            validateSheetData(workbook.getSheet(sheetName), sheetName);
        }
    }

    // ============================================
    // Helper — validates single sheet
    // ============================================
    private static void validateSheetData(Sheet sheet, String sheetName) {
        int lastRowNum = sheet.getLastRowNum();

        if (lastRowNum < 0) {
            throw new CustomException("EMPTY_SHEET", "Sheet '" + sheetName + "' has no rows at all");
        }
        if (lastRowNum == 0) {
            throw new CustomException("EMPTY_SHEET", "Sheet '" + sheetName + "' has only a header row with no data");
        }

        boolean hasActualData = false;
        for (int rowIndex = 1; rowIndex <= lastRowNum && !hasActualData; rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row != null) {
                for (Cell cell : row) {
                    if (cell != null && cell.getCellType() != CellType.BLANK && !cell.toString().trim().isEmpty()) {
                        hasActualData = true;
                    }
                }
            }
        }

        if (!hasActualData) {
            throw new CustomException("EMPTY_SHEET", "Sheet '" + sheetName + "' has header but all data rows are empty");
        }

        log.info("Sheet '{}' validated — lastRowNum: {}", sheetName, lastRowNum);
    }
}
