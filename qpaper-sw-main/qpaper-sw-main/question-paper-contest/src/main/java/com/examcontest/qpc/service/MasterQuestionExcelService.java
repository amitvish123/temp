package com.examcontest.qpc.service;

import com.examcontest.qpc.dto.response.ExcelUploadResponse;
import com.examcontest.qpc.entity.MasterQuestion;
import com.examcontest.qpc.entity.Subject;
import com.examcontest.qpc.entity.SubSubject;
import com.examcontest.qpc.repository.MasterQuestionRepository;
import com.examcontest.qpc.repository.SubjectRepository;
import com.examcontest.qpc.repository.SubSubjectRepository;
import com.examcontest.qpc.utils.AuditUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class MasterQuestionExcelService {

    private final MasterQuestionRepository masterQuestionRepository;
    private final SubjectRepository subjectRepository;
    private final SubSubjectRepository subSubjectRepository;

    @Transactional
    public ExcelUploadResponse uploadExcelFile(MultipartFile file, boolean skipDuplicates) throws IOException {
        ExcelUploadResponse response = new ExcelUploadResponse();

        // Maps to cache subjects and subsubjects during processing
        Map<String, Subject> subjectCache = new HashMap<>();
        Map<String, SubSubject> subSubjectCache = new HashMap<>();

        List<MasterQuestion> questions = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            int totalRows = sheet.getLastRowNum();
            response.setTotalRows(totalRows);

            // Skip header row (row 0)
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);

                if (row == null || isRowEmpty(row)) {
                    continue;
                }

                try {
                    MasterQuestion question = parseRowToQuestion(row, i, subjectCache, subSubjectCache);

                    // Check for duplicates
                    if (question.getMasterQnCode() != null &&
                            masterQuestionRepository.existsByMasterQnCode(question.getMasterQnCode())) {

                        if (skipDuplicates) {
                            response.addError("Row " + (i + 1) + ": Duplicate masterQnCode '" +
                                    question.getMasterQnCode() + "' - Skipped");
                            response.setFailureCount(response.getFailureCount() + 1);
                            continue;
                        } else {
                            response.addError("Row " + (i + 1) + ": Duplicate masterQnCode '" +
                                    question.getMasterQnCode() + "'");
                            response.setFailureCount(response.getFailureCount() + 1);
                            continue;
                        }
                    }

                    questions.add(question);
                    response.setSuccessCount(response.getSuccessCount() + 1);

                } catch (Exception e) {
                    response.addError("Row " + (i + 1) + ": " + e.getMessage());
                    response.setFailureCount(response.getFailureCount() + 1);
                    log.error("Error parsing row {}: {}", i + 1, e.getMessage());
                }
            }

            // Save all valid questions
            if (!questions.isEmpty()) {
                masterQuestionRepository.saveAll(questions);
            }

            response.setSuccess(true);
            response.setMessage("Excel file processed successfully. " +
                    "Created " + subjectCache.size() + " subjects and " +
                    subSubjectCache.size() + " sub-subjects.");

            log.info("Upload complete - Subjects created: {}, SubSubjects created: {}, Questions inserted: {}",
                    subjectCache.size(), subSubjectCache.size(), questions.size());

        } catch (Exception e) {
            response.setSuccess(false);
            response.setMessage("Error processing Excel file: " + e.getMessage());
            log.error("Error processing Excel file", e);
        }

        return response;
    }

    private MasterQuestion parseRowToQuestion(Row row, int rowIndex,
                                              Map<String, Subject> subjectCache,
                                              Map<String, SubSubject> subSubjectCache) throws Exception {
        MasterQuestion question = new MasterQuestion();

        // Column mapping:
        // 0: masterQnCode
        // 1: examName
        // 2: examYear
        // 3: setANo
        // 4: setBNo
        // 5: setCNo
        // 6: setDNo
        // 7: keyAnswer
        // 8: questionText
        // 9: subject (paper number: 1 or 2)
        // 10: subSubject (subject name string like "History", "Geography")

        question.setMasterQnCode(getCellValueAsString(row.getCell(0)));


        String examName = getCellValueAsString(row.getCell(1));
        if (examName == null || examName.trim().isEmpty()) {
            throw new Exception("Exam name is required");
        }
        question.setExamName(examName);

        Integer examYear = getCellValueAsInteger(row.getCell(2));
        if (examYear == null) {
            throw new Exception("Exam year is required");
        }
        question.setExamYear(examYear);

        question.setSetANo(getCellValueAsInteger(row.getCell(3)));
        question.setSetBNo(getCellValueAsInteger(row.getCell(4)));
        question.setSetCNo(getCellValueAsInteger(row.getCell(5)));
        question.setSetDNo(getCellValueAsInteger(row.getCell(6)));

        String keyAnswer = getCellValueAsString(row.getCell(7));
        if (keyAnswer != null && keyAnswer.length() > 1) {
            keyAnswer = keyAnswer.substring(0, 1);
        }
        question.setKeyAnswer(keyAnswer);

        question.setQuestionText(getCellValueAsString(row.getCell(8)));

        // Handle Subject (column 9) - Paper number (1 or 2)
        Integer paperNumber = getCellValueAsInteger(row.getCell(9));
        if (paperNumber == null) {
            throw new Exception("Subject (paper number) is required");
        }

        // FIXED: Use "Subject1" and "Subject2" instead of "Paper 1" and "Paper 2"
        String subjectName = "Subject" + paperNumber;
        Subject subject = findOrCreateSubject(subjectName, subjectCache);
        question.setSubject(subject);

        // Handle SubSubject (column 10) - Subject name like "History", "Geography"
        String subSubjectName = getCellValueAsString(row.getCell(10));
        if (subSubjectName == null || subSubjectName.trim().isEmpty()) {
            throw new Exception("SubSubject is required");
        }

        // Create cache key combining subject and subsubject
        String cacheKey = subjectName + ":" + subSubjectName;
        SubSubject subSubject = findOrCreateSubSubject(subSubjectName, subject, cacheKey, subSubjectCache);

        // Store the SubSubject ID in the Integer field
        question.setSubSubject(subSubject.getId().intValue());

        return question;
    }

    /**
     * Find or create Subject, with caching to avoid multiple DB calls
     */
    private Subject findOrCreateSubject(String subjectName, Map<String, Subject> cache) {
        // Check cache first
        if (cache.containsKey(subjectName)) {
            return cache.get(subjectName);
        }

        // Check database
        Subject subject = subjectRepository.findByName(subjectName)
                .orElseGet(() -> {
                    Subject newSubject = new Subject();
                    newSubject.setName(subjectName);
                    Subject saved = subjectRepository.save(newSubject);
                    log.info("Created new subject: {}", subjectName);
                    return saved;
                });

        // Add to cache
        cache.put(subjectName, subject);
        return subject;
    }

    /**
     * Find or create SubSubject, with caching to avoid multiple DB calls
     */
    private SubSubject findOrCreateSubSubject(String subSubjectName, Subject subject,
                                              String cacheKey, Map<String, SubSubject> cache) {
        // Check cache first
        if (cache.containsKey(cacheKey)) {
            return cache.get(cacheKey);
        }

        // Check database
        SubSubject subSubject = subSubjectRepository.findByNameAndSubject(subSubjectName, subject)
                .orElseGet(() -> {
                    SubSubject newSubSubject = new SubSubject();
                    newSubSubject.setName(subSubjectName);
                    newSubSubject.setSubject(subject);
                    SubSubject saved = subSubjectRepository.save(newSubSubject);
                    log.info("Created new sub-subject: {} under {}", subSubjectName, subject.getName());
                    return saved;
                });

        // Add to cache
        cache.put(cacheKey, subSubject);
        return subSubject;
    }

    private boolean isRowEmpty(Row row) {
        if (row == null) {
            return true;
        }

        for (int cellNum = row.getFirstCellNum(); cellNum < row.getLastCellNum(); cellNum++) {
            Cell cell = row.getCell(cellNum);
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                return false;
            }
        }
        return true;
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return null;
        }

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toString();
                }
                return String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return null;
        }
    }

    private Integer getCellValueAsInteger(Cell cell) {
        if (cell == null) {
            return null;
        }

        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return (int) cell.getNumericCellValue();
            } else if (cell.getCellType() == CellType.STRING) {
                String value = cell.getStringCellValue().trim();
                if (!value.isEmpty()) {
                    return Integer.parseInt(value);
                }
            }
        } catch (Exception e) {
            log.warn("Could not parse integer value from cell", e);
        }
        return null;
    }

    public List<MasterQuestion> getAllQuestions() {
        return masterQuestionRepository.findAll();
    }

    public long getQuestionCount() {
        return masterQuestionRepository.count();
    }

    @Transactional
    public void deleteAllQuestions() {
        masterQuestionRepository.deleteAll();
    }
}