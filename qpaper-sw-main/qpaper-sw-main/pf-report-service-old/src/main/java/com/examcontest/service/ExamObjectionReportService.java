package com.examcontest.service;
//import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.examcontest.entity.ExamObjection;
import com.examcontest.repository.ExamObjectionRepository;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.util.JRLoader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URL;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExamObjectionReportService {

    @Autowired
    private ExamObjectionRepository repository;

    public byte[] generateObjectionsReport(LocalDateTime startDate,
                                           LocalDateTime endDate,
                                           String examName,
                                           String subject) throws Exception {

        // Fetch data
        List<ExamObjection> data = repository.findObjections(
                Timestamp.valueOf(startDate),
                Timestamp.valueOf(endDate),
                examName,
                subject
        );
        System.out.println("Data from Backend: " + data);

        // Load .jrxml file and compile it
        InputStream jrxmlStream = getClass()
                .getResourceAsStream("/reports/exam_objections_report_studio.jrxml");

        if (jrxmlStream == null) {
            throw new RuntimeException("JRXML file not found in resources/reports/");
        }

        // Compile .jrxml to JasperReport
        JasperReport jasperReport = JasperCompileManager.compileReport(jrxmlStream);

        // Prepare parameters
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("START_DATE", Timestamp.valueOf(startDate));
        parameters.put("END_DATE", Timestamp.valueOf(endDate));
        parameters.put("EXAM_NAME", examName);
        parameters.put("SUBJECT", subject);
        parameters.put("REPORT_TITLE", "Exam Objections Report");

        // Data source
        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(data);

        // Fill the report
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource
        );

        // Export to PDF
        return JasperExportManager.exportReportToPdf(jasperPrint);
    }
}