package com.examcontest.qpc.controller;

import com.examcontest.qpc.dto.response.ExcelUploadResponse;
import com.examcontest.qpc.exception.CustomException;
import com.examcontest.qpc.service.MasterQuestionExcelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/data")
@RequiredArgsConstructor
@Slf4j
public class MasterQuestionController {

    private final MasterQuestionExcelService excelService;



    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ExcelUploadResponse> uploadExcelFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "skipDuplicates", defaultValue = "true") boolean skipDuplicates) {

        try {
            // Validate file
            if (file.isEmpty()) {
                ExcelUploadResponse errorResponse = new ExcelUploadResponse();
                errorResponse.setSuccess(false);
                errorResponse.setMessage("Please select a file to upload");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Validate file type
            String contentType = file.getContentType();
            if (!isValidExcelFile(contentType)) {
                ExcelUploadResponse errorResponse = new ExcelUploadResponse();
                errorResponse.setSuccess(false);
                errorResponse.setMessage("Only Excel files (.xlsx, .xls) are allowed");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // Process the file
            ExcelUploadResponse response = excelService.uploadExcelFile(file, skipDuplicates);

            if (response.isSuccess()) {
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT).body(response);
            }

        } catch (Exception e) {
            ExcelUploadResponse errorResponse = new ExcelUploadResponse();
            errorResponse.setSuccess(false);
            errorResponse.setMessage("Error processing file: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> getQuestionCount() {
        try {
            long count = excelService.getQuestionCount();
            Map<String, Long> response = new HashMap<>();
            response.put("count", count);
            return ResponseEntity.ok(response);
        }
        catch (CustomException e) {
            log.error("Error while fetching count of questions: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @DeleteMapping("/deleteAll")
    public ResponseEntity<Map<String, String>> deleteAllQuestions() {
        try {
            excelService.deleteAllQuestions();
            Map<String, String> response = new HashMap<>();
            response.put("message", "All master questions deleted successfully");
            return ResponseEntity.ok(response);
        }
        catch (CustomException e) {
            log.error("Error while deleting all questions: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    private boolean isValidExcelFile(String contentType) {
        return contentType != null &&
                (contentType.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") ||
                        contentType.equals("application/vnd.ms-excel"));
    }


}