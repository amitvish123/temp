// service/ExamExportService.java
package com.examcontest.qpc.service;

import com.examcontest.qpc.dto.export.*;
import com.examcontest.qpc.entity.*;
import com.examcontest.qpc.exception.ResourceNotFoundException;
import com.examcontest.qpc.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExamExportService {

    private final ExamDataRepository examDataRepository;
    private final MasterQuestionRepository masterQuestionRepository;
    private final ContestRepository contestRepository;
    private final FinalSubmissionRepository finalSubmissionRepository;

    @Transactional(readOnly = true)
    public ExamExportPayload exportExam(Integer examYear, String examIdentifier, String exportedBy,
                                        String fromDateStr, String toDateStr, String subjectFilter) {

        log.info("Starting export for examIdentifier={}, examYear={}", examIdentifier, examYear);

        // 1. Fetch ExamData (single source of truth for exam config)
        ExamData examData = examDataRepository.findByExamIdentifier(examIdentifier)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "ExamData not found for examIdentifier: " + examIdentifier));

        // 2. Fetch MasterQuestions
        List<MasterQuestion> masterQuestions = masterQuestionRepository
                .findByExamIdentifier(examIdentifier);

        // 3. Collect all masterQnCodes — needed to fetch mappings
        List<String> masterQnCodes = masterQuestions.stream()
                .map(MasterQuestion::getMasterQnCode)
                .collect(Collectors.toList());

        // 4. Fetch Contests (non-draft, i.e. submitted by candidates)
        List<Contest> contests = contestRepository
                .findByExamYearAndExamIdentifier(examYear, examIdentifier);

        // Apply optional filters: date range on submittedAt and subject
        java.time.LocalDateTime fromDate = parseExportDate(fromDateStr, false);
        java.time.LocalDateTime toDate   = parseExportDate(toDateStr,   true);

        if ((fromDate != null || toDate != null) || (subjectFilter != null && !subjectFilter.isBlank())) {
            final java.time.LocalDateTime f = fromDate;
            final java.time.LocalDateTime t = toDate;
            final String subj = subjectFilter != null ? subjectFilter.trim().toLowerCase() : null;
            contests = contests.stream().filter(c -> {
                // subject filter
                if (subj != null && !subj.isEmpty()) {
                    if (c.getSubject() == null || !c.getSubject().toLowerCase().contains(subj)) {
                        return false;
                    }
                }
                // date filter: only include contests with non-null submittedAt that fall in range
                if (f != null || t != null) {
                    if (c.getSubmittedAt() == null) return false;
                    if (f != null && c.getSubmittedAt().isBefore(f)) return false;
                    if (t != null && c.getSubmittedAt().isAfter(t)) return false;
                }
                return true;
            }).collect(Collectors.toList());
        }

        // 5. Prepare finalSubmissions list (convert examYear string -> Integer)
        List<FinalSubmissionExport> finalSubmissionsList;
        try {
            Integer ey = Integer.parseInt(examData.getExamYear());
            final LocalDateTime f = fromDate;
            final LocalDateTime t = toDate;
            finalSubmissionsList = finalSubmissionRepository.findByExamIdentifierAndExamYear(examData.getExamIdentifier(), ey)
                    .stream()
                    .filter(fs -> {
                        if (f != null || t != null) {
                            LocalDateTime createdAt = fs.getAuditDetails() != null ? fs.getAuditDetails().getCreatedAt() : null;
                            if (createdAt == null) return false;
                            if (f != null && createdAt.isBefore(f)) return false;
                            if (t != null && createdAt.isAfter(t)) return false;
                        }
                        return true;
                    })
                    .map(this::mapFinalSubmission).collect(Collectors.toList());
        } catch (Exception ex) {
            log.warn("Unable to parse examYear '{}' for final submissions export, skipping finalSubmissions", examData.getExamYear());
            finalSubmissionsList = List.of();
        }

        // 6. Map and build payload
        ExamExportPayload payload = ExamExportPayload.builder()
                .exportVersion("1.0")
                .exportedAt(LocalDateTime.now())
                .exportedBy(exportedBy)
                .examData(mapExamData(examData))
                .masterQuestions(masterQuestions.stream().map(this::mapMasterQuestion).collect(Collectors.toList()))
                .contests(contests.stream().map(this::mapContest).collect(Collectors.toList()))
                .finalSubmissions(finalSubmissionsList)
                .summary(buildSummary(masterQuestions, contests))
                .build();

        log.info("Export complete: {} contests, {} masterQuestions",
                contests.size(), masterQuestions.size());

        return payload;
    }

    // ─── Mappers ────────────────────────────────────────────────────────────────

    private ExamDataExport mapExamData(ExamData e) {
        return ExamDataExport.builder()
                .id(e.getId())
                .examName(e.getExamName())
                .examYear(e.getExamYear())
                .examIdentifier(e.getExamIdentifier())
                .examDate(e.getExamDate())
                .examContestStartTime(e.getExamContestStartTime())
                .examContestEndTime(e.getExamContestEndTime())
                .examCode(e.getExamCode())
                .createdByUserStamp(e.getCreatedByUserStamp())
                .updatedByUserStamp(e.getUpdatedByUserStamp())
                .auditDetails(e.getAuditDetails())
                .subjects(e.getSubjects().stream().map(this::mapSubject).collect(Collectors.toList()))
                .build();
    }

    private SubjectExport mapSubject(Subject s) {
        return SubjectExport.builder()
                .id(s.getId())
                .name(s.getName())
                .subjectCode(s.getSubjectCode())
                .totalNoOfQuestions(s.getTotalNoOfQuestions())
                .minExpertsToBeAssigned(s.getMinExpertsToBeAssigned())
                .maximumExpertsAllowed(s.getMaximumExpertsAllowed())
                .createdByUserStamp(s.getCreatedByUserStamp())
                .updatedByUserStamp(s.getUpdatedByUserStamp())
                .auditDetails(s.getAuditDetails())
                .build();
    }

    private MasterQuestionExport mapMasterQuestion(MasterQuestion mq) {
        return MasterQuestionExport.builder()
                .id(mq.getId())
                .masterQnCode(mq.getMasterQnCode())
                .examName(mq.getExamName())
                .examYear(mq.getExamYear())
                .examIdentifier(mq.getExamIdentifier())
                .setANo(mq.getSetANo())
                .setBNo(mq.getSetBNo())
                .setCNo(mq.getSetCNo())
                .setDNo(mq.getSetDNo())
                .keyAnswer(mq.getKeyAnswer())
                .questionText(mq.getQuestionText())
                .subjectId(mq.getSubject() != null ? mq.getSubject().getId() : null)
                .subjectName(mq.getSubject() != null ? mq.getSubject().getName() : null)
                .englishQnFileStoreId(mq.getEnglishQnFileStoreId())
                .englishQnFileName(mq.getEnglishQnFileName())
                .hindiQnFileStoreId(mq.getHindiQnFileStoreId())
                .hindiQnFileName(mq.getHindiQnFileName())
                .subSubject(mq.getSubSubject())
                .isFinalized(mq.getIsFinalized())
                .recommendedOption(mq.getRecommendedOption())
                .recommendedDecision(mq.getRecommendedDecision())
                .createdByUserStamp(mq.getCreatedByUserStamp())
                .updatedByUserStamp(mq.getUpdatedByUserStamp())
                .auditDetails(mq.getAuditDetails())
                .build();
    }

    private ContestExport mapContest(Contest c) {
        List<ContestFileExport> fileExports = c.getFiles().stream()
                .map(this::mapContestFile)
                .collect(Collectors.toList());

        return ContestExport.builder()
                .id(c.getId())
                .masterQnCode(c.getMasterQnCode())
                .candidateName(c.getCandidateName())
                .candidatePhNum(c.getCandidatePhNum())
                .candidateUrn(c.getCandidateUrn())
                .candidateApplnNum(c.getCandidateApplnNum())
                .candidateRollNum(c.getCandidateRollNum())
                .candidateEmail(c.getCandidateEmail())
                .qnNum(c.getQnNum())
                .set(c.getSet())
                .keyAnswer(c.getKeyAnswer())
                .candidateOption(c.getCandidateOption())
                .reason(c.getReason())
                .examName(c.getExamName())
                .examYear(c.getExamYear())
                .examIdentifier(c.getExamIdentifier())
                .examDate(c.getExamDate())
                .subject(c.getSubject())
                .isDraft(c.getIsDraft())
                .status(c.getStatus())
                .submittedAt(c.getSubmittedAt())
                .resolvedAt(c.getResolvedAt())
                .files(fileExports)
                .auditDetails(c.getAuditDetails())
                .build();
    }

    private ContestFileExport mapContestFile(ContestFile cf) {
        return ContestFileExport.builder()
                .id(cf.getId())
                .fileName(cf.getFileName())
                .fileStoreId(cf.getFileStoreId())
                .fileSize(cf.getFileSize())
                .fileType(cf.getFileType())
                .source(cf.getSource())
                .author(cf.getAuthor())
                .pageNum(cf.getPageNum())
                .uploadedAt(cf.getUploadedAt())
                .auditDetails(cf.getAuditDetails())
                .build();
    }

    private FinalSubmissionExport mapFinalSubmission(FinalSubmission f) {
        return FinalSubmissionExport.builder()
                .id(f.getId())
                .acknowledgementNo(f.getAcknowledgementNo())
                .candidateName(f.getCandidateName())
                .candidateEmail(f.getCandidateEmail())
                .candidateUrn(f.getCandidateUrn())
                .examName(f.getExamName())
                .examIdentifier(f.getExamIdentifier())
                .examYear(f.getExamYear())
                .subject(f.getSubject())
                .set(f.getSet())
                .totalContestsSubmitted(f.getTotalContestsSubmitted())
                .submittedAt(f.getSubmittedAt())
                .auditDetails(f.getAuditDetails())
                .build();
    }

    /**
     * Parses an optional date string in any of: yyyy-MM-dd, yyyy-MM-ddTHH:mm:ss, dd-MM-yyyy.
     * Returns start-of-day when endOfDay=false, end-of-day (23:59:59) when true.
     * Returns null if the input is blank or unparseable (warning logged).
     */
    private LocalDateTime parseExportDate(String dateStr, boolean endOfDay) {
        if (dateStr == null || dateStr.isBlank()) return null;
        String v = dateStr.trim();
        try {
            return LocalDateTime.parse(v); // yyyy-MM-ddTHH:mm:ss
        } catch (Exception ignored) { }
        try {
            LocalDate d = LocalDate.parse(v); // yyyy-MM-dd
            return endOfDay ? d.atTime(23, 59, 59) : d.atStartOfDay();
        } catch (Exception ignored) { }
        try {
            LocalDate d = LocalDate.parse(v, DateTimeFormatter.ofPattern("dd-MM-yyyy"));
            return endOfDay ? d.atTime(23, 59, 59) : d.atStartOfDay();
        } catch (Exception ignored) { }
        log.warn("Unable to parse date '{}', ignoring filter", dateStr);
        return null;
    }

    private ExamExportPayload.ExportSummary buildSummary(
            List<MasterQuestion> mqs,
            List<Contest> contests) {

        int totalFiles = contests.stream().mapToInt(c -> c.getFiles().size()).sum();

        return ExamExportPayload.ExportSummary.builder()
                .totalMasterQuestions(mqs.size())
                .totalContests(contests.size())
                .totalContestFiles(totalFiles)
                .totalFileStoreDetails(0)
                .totalFileStoreAccessTenantUserRoles(0)
                .build();
    }
}