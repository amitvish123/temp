package com.examcontest.qpc.exception;

import com.examcontest.qpc.dto.response.ErrorResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(CustomException.class)
    public ResponseEntity<ErrorResponse> handleCustomException(
            CustomException ex,
            WebRequest request) {
        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                ex.getCode(),
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException ex,
            WebRequest request) {

        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Validation failed");

        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Validation Error",
                message,
                request.getDescription(false).replace("uri=", "")
        );
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(DuplicateDraftContestException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateDraftContest(
            DuplicateDraftContestException ex,
            WebRequest request) {
        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                "Duplicate Draft Contest",
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(ContestAlreadySubmittedException.class)
    public ResponseEntity<ErrorResponse> handleContestAlreadySubmitted(
            ContestAlreadySubmittedException ex,
            WebRequest request) {
        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                "Contest Already Submitted",
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(
            ResourceNotFoundException ex,
            WebRequest request) {
        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                "Resource Not Found",
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(InvalidContestStateException.class)
    public ResponseEntity<ErrorResponse> handleInvalidContestState(
            InvalidContestStateException ex,
            WebRequest request) {
        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Invalid Contest State",
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }



    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEntityNotFound(
            EntityNotFoundException ex,
            WebRequest request) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                "Resource Not Found",
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(
            DataIntegrityViolationException ex,
            WebRequest request) {

        String detail = ex.getMostSpecificCause() != null
                ? ex.getMostSpecificCause().getMessage()
                : ex.getMessage();


        String userFriendlyMessage = "Invalid or conflicting data";

        if (detail != null && (detail.toLowerCase().contains("unique") || detail.contains("duplicate"))) {
            userFriendlyMessage = resolveConstraintMessage(detail);
        }

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                userFriendlyMessage,
                userFriendlyMessage,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    private static final String ALREADY_EXISTS = "' already exists.";

    private String resolveConstraintMessage(String detail) {
        // Extract the duplicate value from: Key (field)=(value) already exists.
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("Key \\(.*?\\)=\\((.*?)\\) already exists")
                .matcher(detail);
        String value = matcher.find() ? matcher.group(1) : null;

        if (detail.contains("subject_code")) {
            return value != null
                    ? "Subject with code '" + value + ALREADY_EXISTS
                    : "A subject with this code already exists.";
        }
        if (detail.contains("subject_name") || detail.contains("subjects_name")) {
            return value != null
                    ? "Subject with name '" + value + ALREADY_EXISTS
                    : "A subject with this name already exists.";
        }
        if (detail.contains("exam_identifier")) {
            return value != null
                    ? "Exam with identifier '" + value + ALREADY_EXISTS
                    : "An exam with this identifier already exists.";
        }
        return "A record with this identifier already exists.";
    }

    @ExceptionHandler(ValidationNumberOfExperts.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(
            ValidationNumberOfExperts ex,
            WebRequest request) {

        Map<String, Object> body = new HashMap<>();
        body.put("error", "VALIDATION_ERROR");
        body.put("message", ex.getMessage());
        body.put("timestamp", LocalDateTime.now());

        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }


    @ExceptionHandler(ExamNotInWindowException.class)
    public ResponseEntity<Map<String, String>> handleExamNotInWindow(ExamNotInWindowException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of(
                        "error", "EXAM_WINDOW_VIOLATION",
                        "message", ex.getMessage(),
                        "timestamp", LocalDateTime.now().toString()
                ));
    }

    /**
     * Handles security-related errors (invalid/expired token, session not initialized, etc.).
     * Adds a machine-readable 'code' field to help the frontend distinguish token issues.
     */
    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<Map<String, Object>> handleSecurityException(
            SecurityException ex,
            WebRequest request) {

        String message = ex.getMessage() != null ? ex.getMessage() : "Unauthorized";
        String code = "UNAUTHORIZED";

        // Specific case: session not initialized / token invalid or expired
        if (message.contains("Session not initialized")) {
            code = "TOKEN_INVALID_OR_EXPIRED";
        }

        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.UNAUTHORIZED.value());
        body.put("error", "Unauthorized");
        body.put("message", message);
        body.put("path", request.getDescription(false).replace("uri=", ""));
        body.put("code", code);

        return new ResponseEntity<>(body, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            WebRequest request) {
        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "INVALID_INPUT",
                "Invalid request body: malformed JSON or missing required fields.",
                request.getDescription(false).replace("uri=", "")
        );
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGlobalException(
            Exception ex,
            WebRequest request) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Internal Server Error",
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );
        return new ResponseEntity<>(error, HttpStatus.INTERNAL_SERVER_ERROR);
    }


}
