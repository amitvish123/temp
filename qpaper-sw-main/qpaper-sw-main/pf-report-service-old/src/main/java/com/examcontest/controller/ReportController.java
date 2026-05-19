package com.examcontest.controller;

import com.examcontest.dto.ExamObjectionDto;
import com.examcontest.service.ExamObjectionReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * REST Controller for exam objection reports
 */
@RestController
@RequestMapping("/reports")
@CrossOrigin(origins = "*")
public class ReportController {

    @Autowired
    private ExamObjectionReportService reportService;

    @PostMapping("/objections/pdf")
    public ResponseEntity<byte[]> generatePdfReport(
            @RequestBody ExamObjectionDto request) {
        System.out.println("Hello"+request.getStartDate());
        try {
            LocalDateTime startDateTime = request.getStartDate().atStartOfDay();
            LocalDateTime endDateTime = request.getEndDate().atTime(23, 59, 59);

            byte[] pdfBytes = reportService.generateObjectionsReport(
                    startDateTime,
                    endDateTime,
                    request.getExamName(),
                    request.getSubject()
            );
            System.out.println("startdate "+ startDateTime+"endDateTime "+endDateTime);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);

            String filename = String.format("exam_objections_%s.pdf",
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
            headers.setContentDispositionFormData("attachment", filename);

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);

        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

}
