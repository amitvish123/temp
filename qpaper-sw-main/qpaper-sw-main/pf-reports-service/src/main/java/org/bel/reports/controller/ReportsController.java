package org.bel.reports.controller;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.List;
import org.bel.reports.dto.ContestReportDTO;

import lombok.extern.slf4j.Slf4j;
import org.bel.reports.dto.ExamObjectionDto;
import org.bel.reports.service.Report1Service;
import org.bel.reports.service.ReportsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import org.bel.reports.dto.ReportRequestDTO;
import org.bel.reports.dto.ReportDataDTO;
import java.util.List;

@RestController
@RequestMapping("")
@Slf4j
public class ReportsController {

	private static final String TIMESTAMP_PATTERN = "yyyyMMdd_HHmmss";
	private static final String INVALID_REQUEST_LOG = "Invalid request: {}";

	@Autowired
	private ReportsService reportsService;

	@Autowired
	private Report1Service report1Service;
	
	
	 @PostMapping("/_getReportsScreenConfig")
	    public ResponseEntity<Map<String, Object>> getScreenConfig(
	            @RequestParam String screenName) {
	        return ResponseEntity.ok(reportsService.getScreenConfig(screenName));
	    }

	    @PostMapping("/_getReportsData")
	    public ResponseEntity<Map<String, Object>> getData(
	            @RequestBody(required = false) Map<String, Object> requestBody,
	            @RequestParam String reportTitle) {
	        return ResponseEntity.ok(reportsService.getData(requestBody, reportTitle));
	    }

	    @GetMapping("/_health")
	    public ResponseEntity<String> healthCheck() {
	        return ResponseEntity.ok("OK");
	    }


	@PostMapping("/objections/pdf")
	public ResponseEntity<byte[]> generatePdfReport(@Valid @RequestBody ExamObjectionDto request) throws Exception {
		if (request.getReportType().equals("report1")) {
			return generateReport1Pdf(request);
		}
		return generateAnswerKeyPdf(request);
	}

	private ResponseEntity<byte[]> generateReport1Pdf(ExamObjectionDto request) throws Exception {
		ResponseEntity<byte[]> validationError = validateDateRange(request);
		if (validationError != null) return validationError;

		try {
			LocalDateTime startDateTime = request.getStartDate().atStartOfDay();
			LocalDateTime endDateTime = request.getEndDate().atTime(23, 59, 59);

			byte[] pdfBytes = request.isAttachAttachments()
					? report1Service.generateObjectionsReport(startDateTime, endDateTime,
							request.getExamIdentifier(), request.getSubject(),
							request.getSelectionType(), request.getSingleQuestionNum(), request.getQuestionNums())
					: reportsService.generateObjectionsReportwithoutAttachements(startDateTime, endDateTime,
							request.getExamIdentifier(), request.getSubject(),
							request.getSelectionType(), request.getSingleQuestionNum(), request.getQuestionNums());

			String filename = String.format("exam_objections_%s.pdf",
					LocalDateTime.now().format(DateTimeFormatter.ofPattern(TIMESTAMP_PATTERN)));
			return pdfResponse(pdfBytes, filename);

		} catch (IllegalArgumentException e) {
			log.error(INVALID_REQUEST_LOG, e.getMessage());
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		} catch (Exception e) {
			log.error("Report1 generation failed", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	private ResponseEntity<byte[]> generateAnswerKeyPdf(ExamObjectionDto request) throws Exception {
		try {
			byte[] pdfBytes = reportsService.generateAnswerKeyReport(
					request.getExamIdentifier(),
					request.getSubject(),
					request.getMaxMarks() != null ? request.getMaxMarks() : 0f
			);
			String filename = String.format("answer_key_%s_%s.pdf",
					request.getExamIdentifier(),
					LocalDateTime.now().format(DateTimeFormatter.ofPattern(TIMESTAMP_PATTERN)));
			return pdfResponse(pdfBytes, filename);

		} catch (IllegalArgumentException e) {
			log.error(INVALID_REQUEST_LOG, e.getMessage());
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.contentType(MediaType.APPLICATION_JSON)
					.body(("{\"error\": \"" + e.getMessage() + "\"}").getBytes());
		}
	}

	private ResponseEntity<byte[]> validateDateRange(ExamObjectionDto request) {
		if (request.getStartDate() == null || request.getEndDate() == null) {
			return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON)
					.body("{\"error\": \"VALIDATION_ERROR\", \"message\": \"startDate and endDate are required\"}".getBytes());
		}
		if (request.getEndDate().isBefore(request.getStartDate())) {
			return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON)
					.body("{\"error\": \"VALIDATION_ERROR\", \"message\": \"endDate must not be before startDate\"}".getBytes());
		}
		return null;
	}

	private ResponseEntity<byte[]> pdfResponse(byte[] pdfBytes, String filename) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_PDF);
		headers.setContentDispositionFormData("attachment", filename);
		return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
	}

	@PostMapping("/objections/attachements")
	public ResponseEntity<byte[]> downloadAttachmentsOnly(
			@Valid @RequestBody ExamObjectionDto request) throws Exception {

		if (!request.getReportType().equals("report1")) {
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		}

		try {
			LocalDateTime startDateTime = request.getStartDate().atStartOfDay();
			LocalDateTime endDateTime   = request.getEndDate().atTime(23, 59, 59);

			byte[] pdfBytes = report1Service.generateAttachmentsOnly(
					startDateTime,
					endDateTime,
					request.getExamIdentifier(),
					request.getSubject(),
					request.getSelectionType(),
					request.getSingleQuestionNum(),
					request.getQuestionNums()
			);

			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_PDF);

			String filename = String.format("attachments_only_%s.pdf",
					LocalDateTime.now().format(DateTimeFormatter.ofPattern(TIMESTAMP_PATTERN)));

			headers.setContentDispositionFormData("attachment", filename);
			return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);

		} catch (IllegalStateException e) {
			log.warn("Attachments-only request failed: {}", e.getMessage());
			return new ResponseEntity<>(HttpStatus.NO_CONTENT);
		} catch (IllegalArgumentException e) {
			log.error(INVALID_REQUEST_LOG, e.getMessage());
			return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
		} catch (Exception e) {
			log.error("Attachments-only download failed", e);
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PostMapping("/contests/export")
	public ResponseEntity<InputStreamResource> downloadExcel(@RequestBody ExamObjectionDto request) throws IOException {

		InputStreamResource file = new InputStreamResource(
				reportsService.exportContestsToExcel(request.getExamIdentifier(), request.getSubject())
		);

		// Return ONLY the content type. No filename, no disposition.
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
				.body(file);
	}

	@PostMapping("/report/data")
	public ResponseEntity<?> getReportData(@RequestBody ReportRequestDTO request) {
		try {
			ReportDataDTO reportData = reportsService.getReportData(request);
			return ResponseEntity.ok(reportData);
		} catch (IllegalArgumentException e) {
			log.error(INVALID_REQUEST_LOG, e.getMessage());
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body(Map.of("error", e.getMessage()));
		}
	}

	@PostMapping("/expert-review/pdf")
	public ResponseEntity<?> generateExpertReviewReport(@RequestBody ReportRequestDTO request) {
		try {
			byte[] pdfBytes = reportsService.generateExpertReviewReport(request);
			String filename = String.format("expert_review_%s_%s.pdf",
					request.getExamIdentifier(),
					LocalDateTime.now().format(DateTimeFormatter.ofPattern(TIMESTAMP_PATTERN)));
			return pdfResponse(pdfBytes, filename);
		} catch (IllegalStateException e) {
			log.warn("Expert review report blocked: {}", e.getMessage());
			return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
					.body(Map.of("error", "AMBIGUOUS", "message", e.getMessage()));
		} catch (IllegalArgumentException e) {
			log.error(INVALID_REQUEST_LOG, e.getMessage());
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body(Map.of("error", e.getMessage()));
		} catch (Exception e) {
			log.error("Expert review report generation failed", e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(Map.of("error", e.getMessage()));
		}
	}

	@GetMapping("/question-numbers")
	public ResponseEntity<?> getQuestionNumbers(
			@RequestParam String examIdentifier,
			@RequestParam String name) {
		try {
			List<Integer> questionNumbers = reportsService.getQuestionNumbers(examIdentifier, name);
			return ResponseEntity.ok(Map.of("questionNumbers", questionNumbers));
		} catch (IllegalArgumentException e) {
			log.error(INVALID_REQUEST_LOG, e.getMessage());
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body(Map.of("error", e.getMessage()));
		}
	}

	@PostMapping("/contests/export-representations")
	public ResponseEntity<InputStreamResource> downloadRepresentationsExcel(@RequestBody ExamObjectionDto request) throws IOException {
		InputStreamResource file = new InputStreamResource(
				reportsService.exportCandidateRepresentationsToExcel(
						request.getExamIdentifier(),
						request.getSubject(),
						request.getSingleQuestionNum()
				)
		);

		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
				.body(file);
	}

}
