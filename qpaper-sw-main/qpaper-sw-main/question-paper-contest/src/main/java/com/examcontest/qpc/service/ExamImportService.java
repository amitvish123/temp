// service/ExamImportService.java
package com.examcontest.qpc.service;

import com.examcontest.qpc.dto.export.*;
import com.examcontest.qpc.dto.response.ExamImportResult;
import com.examcontest.qpc.entity.*;
import com.examcontest.qpc.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExamImportService {

    private final ExamDataRepository examDataRepository;
    private final SubjectRepository subjectRepository;
    private final MasterQuestionRepository masterQuestionRepository;
    private final ContestRepository contestRepository;
    private final ContestFileRepository contestFileRepository;
    private final SequenceResetRepository sequenceResetRepository;
    private final FinalSubmissionRepository finalSubmissionRepository;

    @Transactional
    public ExamImportResult importExam(ExamExportPayload payload) {
        return importExam(payload, null);
    }

    /**
     * @param onPhase called after each major DB phase completes with a
     *                "phaseName:count" token (e.g. "masterQuestions:2500").
     *                Safe to call Redis from here — Redis writes are not part
     *                of the JPA transaction. Pass null to skip progress updates.
     */
    @Transactional
    public ExamImportResult importExam(ExamExportPayload payload, Consumer<String> onPhase) {
        Consumer<String> phase = onPhase != null ? onPhase : s -> {};

        log.info("Starting import for examIdentifier={}, exportVersion={}",
                payload.getExamData().getExamIdentifier(), payload.getExportVersion());

        List<String> warnings = new ArrayList<>();

        int examCreated = 0, examUpdated = 0;
        int subCreated  = 0, subUpdated  = 0;
        int mqCreated   = 0, mqUpdated   = 0;
        int conCreated  = 0, conUpdated  = 0, conSkipped = 0;
        int fileCreated = 0;

        // ── Step 1: ExamData ────────────────────────────────────────────────
        // Look up by natural key (examIdentifier is unique) rather than exported ID,
        // because IDs are not stable across environments and the table uses IDENTITY generation.
        ExamDataExport edExport = payload.getExamData();
        Optional<ExamData> existingExam = examDataRepository.findByExamIdentifier(edExport.getExamIdentifier());
        boolean examExists = existingExam.isPresent();

        // Fetch existing entity to preserve child collections (subjects)
        // that have orphanRemoval=true — creating a new object would cause JPA to delete them.
        ExamData examData = existingExam.orElseGet(ExamData::new);
        // Do NOT setId from export — let DB-generated ID stand (for new) or preserve existing ID.
        examData.setExamName(edExport.getExamName());
        examData.setExamYear(edExport.getExamYear());
        examData.setExamIdentifier(edExport.getExamIdentifier());
        examData.setExamDate(edExport.getExamDate());
        examData.setExamContestStartTime(edExport.getExamContestStartTime());
        examData.setExamContestEndTime(edExport.getExamContestEndTime());
        examData.setExamCode(edExport.getExamCode());
        if (examExists) {
            // Preserve local creation audit; only update modification stamp
            examData.setUpdatedByUserStamp(edExport.getUpdatedByUserStamp());
            if (examData.getAuditDetails() != null && edExport.getAuditDetails() != null) {
                examData.getAuditDetails().setUpdatedBy(edExport.getAuditDetails().getUpdatedBy());
                examData.getAuditDetails().setUpdatedAt(edExport.getAuditDetails().getUpdatedAt());
            }
        } else {
            examData.setCreatedByUserStamp(edExport.getCreatedByUserStamp());
            examData.setUpdatedByUserStamp(edExport.getUpdatedByUserStamp());
            examData.setAuditDetails(edExport.getAuditDetails());
        }

        examData = examDataRepository.save(examData);
        if (examExists) examUpdated++; else examCreated++;
        phase.accept("examData:1");

        // ── Step 2: Subjects (UPSERT by natural key: examIdentifier + subjectCode) ──
        // Maintain a mapping from exported subjectId -> saved Subject entity to resolve FKs for MasterQuestions.
        Map<Long, Subject> exportedSubjectIdMap = new java.util.HashMap<>();

        for (SubjectExport se : edExport.getSubjects()) {
            // Try to find existing subject by natural key
            Subject subject;
            boolean existed = false;

            if (se.getSubjectCode() != null) {
                subject = subjectRepository.findByExamData_ExamIdentifierAndSubjectCode(
                        edExport.getExamIdentifier(), se.getSubjectCode()
                ).orElse(null);
            } else {
                subject = subjectRepository.findByExamData_ExamIdentifierAndName(
                        edExport.getExamIdentifier(), se.getName()
                ).orElse(null);
            }

            if (subject != null) {
                // update mutable fields
                subject.setName(se.getName());
                subject.setTotalNoOfQuestions(se.getTotalNoOfQuestions());
                subject.setMinExpertsToBeAssigned(se.getMinExpertsToBeAssigned());
                subject.setMaximumExpertsAllowed(se.getMaximumExpertsAllowed());
                subUpdated++;
                existed = true;
            } else {
                // create new subject and link to the imported examData
                ExamData examDataRef = examDataRepository.getReferenceById(examData.getId());
                subject = new Subject();
                subject.setExamData(examDataRef);
                subject.setName(se.getName());
                subject.setSubjectCode(se.getSubjectCode());
                subject.setTotalNoOfQuestions(se.getTotalNoOfQuestions());
                subject.setMinExpertsToBeAssigned(se.getMinExpertsToBeAssigned());
                subject.setMaximumExpertsAllowed(se.getMaximumExpertsAllowed());
                subCreated++;
            }

            subject.setCreatedByUserStamp(se.getCreatedByUserStamp());
            subject.setUpdatedByUserStamp(se.getUpdatedByUserStamp());
            subject.setAuditDetails(se.getAuditDetails());

            Subject savedSubject = subjectRepository.save(subject);
            // map exported subject id -> saved subject for FK resolution later
            if (se.getId() != null) exportedSubjectIdMap.put(se.getId(), savedSubject);
            if (!existed) {
                // if newly created but export provided an id, still map it (above) but do not set DB id
            }
        }
        phase.accept("subjects:" + (subCreated + subUpdated));

        // ── Step 3: MasterQuestions (UPSERT by masterQnCode) ────────────────────
        for (MasterQuestionExport mqe : payload.getMasterQuestions()) {
            MasterQuestion mq = masterQuestionRepository.findByMasterQnCode(mqe.getMasterQnCode())
                    .orElseGet(MasterQuestion::new);

            boolean isNew = mq.getId() == null;

            // populate/update fields (do not force-set DB id from export to avoid conflicts)
            mq.setMasterQnCode(mqe.getMasterQnCode());
            mq.setExamName(mqe.getExamName());
            mq.setExamYear(mqe.getExamYear());
            mq.setExamIdentifier(mqe.getExamIdentifier());
            mq.setSetANo(mqe.getSetANo());
            // Only overwrite set B/C/D, keyAnswer, questionText when export has a value; preserve existing when import has null
            if (mqe.getSetBNo() != null) {
                mq.setSetBNo(mqe.getSetBNo());
            }
            if (mqe.getSetCNo() != null) {
                mq.setSetCNo(mqe.getSetCNo());
            }
            if (mqe.getSetDNo() != null) {
                mq.setSetDNo(mqe.getSetDNo());
            }
            if (mqe.getKeyAnswer() != null) {
                mq.setKeyAnswer(mqe.getKeyAnswer());
            }
            if (mqe.getQuestionText() != null) {
                mq.setQuestionText(mqe.getQuestionText());
            }
            // Only overwrite file store fields when export has a value; preserve existing when import has null
            if (mqe.getEnglishQnFileStoreId() != null) {
                mq.setEnglishQnFileStoreId(mqe.getEnglishQnFileStoreId());
            }
            if (mqe.getEnglishQnFileName() != null) {
                mq.setEnglishQnFileName(mqe.getEnglishQnFileName());
            }
            if (mqe.getHindiQnFileStoreId() != null) {
                mq.setHindiQnFileStoreId(mqe.getHindiQnFileStoreId());
            }
            if (mqe.getHindiQnFileName() != null) {
                mq.setHindiQnFileName(mqe.getHindiQnFileName());
            }
            mq.setSubSubject(mqe.getSubSubject());
            mq.setIsFinalized(mqe.getIsFinalized());
            if (mqe.getRecommendedOption() != null) {
                mq.setRecommendedOption(mqe.getRecommendedOption());
            }
            if (mqe.getRecommendedDecision() != null) {
                mq.setRecommendedDecision(mqe.getRecommendedDecision());
            }
            mq.setCreatedByUserStamp(mqe.getCreatedByUserStamp());
            mq.setUpdatedByUserStamp(mqe.getUpdatedByUserStamp());
            mq.setAuditDetails(mqe.getAuditDetails());

            // Resolve subject reference:
            Subject resolvedSubject = null;
            if (mqe.getSubjectId() != null) {
                resolvedSubject = exportedSubjectIdMap.get(mqe.getSubjectId());
            }
            // fallback: try resolve by examIdentifier+subjectName (if provided)
            if (resolvedSubject == null && mqe.getSubjectName() != null) {
                resolvedSubject = subjectRepository.findByExamData_ExamIdentifierAndName(
                        mqe.getExamIdentifier(), mqe.getSubjectName()
                ).orElse(null);
            }
            if (resolvedSubject != null) {
                mq.setSubject(resolvedSubject);
            } else if (mqe.getSubjectId() != null) {
                // Log a warning — subject not resolved. Leave null to avoid FK constraint errors.
                log.warn("Could not resolve subject for masterQnCode={} (exported subjectId={})",
                        mqe.getMasterQnCode(), mqe.getSubjectId());
            }

            masterQuestionRepository.save(mq);
            if (isNew) mqCreated++; else mqUpdated++;
        }
        phase.accept("masterQuestions:" + (mqCreated + mqUpdated));

        // ── Step 4: Contests + ContestFiles (UPSERT by natural key) ─────────────
        for (ContestExport ce : payload.getContests()) {

            if (Boolean.TRUE.equals(ce.getIsDraft())) {
                conSkipped++;
                continue;
            }

            // Try to resolve by a sequence of natural-key lookups to support idempotent imports:
            // 1) candidateUrn + masterQnCode + qnNum
            // 2) candidateEmail + masterQnCode + qnNum
            // 3) exported ID (if present)
            // 4) masterQnCode + qnNum
            Optional<Contest> maybeContest = Optional.empty();
            if (ce.getCandidateUrn() != null && ce.getMasterQnCode() != null && ce.getQnNum() != null) {
                maybeContest = contestRepository.findByCandidateUrnAndMasterQnCodeAndQnNum(
                        ce.getCandidateUrn(), ce.getMasterQnCode(), ce.getQnNum()
                );
            }

            if (maybeContest.isEmpty() && ce.getCandidateEmail() != null && ce.getMasterQnCode() != null && ce.getQnNum() != null) {
                maybeContest = contestRepository.findByCandidateEmailAndMasterQnCodeAndQnNum(
                        ce.getCandidateEmail(), ce.getMasterQnCode(), ce.getQnNum()
                );
            }

            // Removed: findById fallback — IDs are not stable across environments
            // and can match a completely different candidate's contest.

            // Removed: findByMasterQnCodeAndQnNum fallback was too broad —
            // it matched ANY candidate's contest for the same question,
            // causing one candidate's contest to overwrite another's during import.

            Contest contest;
            boolean existed = false;
            if (maybeContest.isPresent()) {
                contest = maybeContest.get();
                existed = true;
            } else {
                contest = new Contest();
            }

            // Populate/update fields
            contest.setMasterQnCode(ce.getMasterQnCode());
            contest.setCandidateName(ce.getCandidateName());
            contest.setCandidatePhNum(ce.getCandidatePhNum());
            contest.setCandidateUrn(ce.getCandidateUrn());
            contest.setCandidateApplnNum(ce.getCandidateApplnNum());
            contest.setCandidateRollNum(ce.getCandidateRollNum());
            contest.setCandidateEmail(ce.getCandidateEmail());
            contest.setQnNum(ce.getQnNum());
            contest.setSet(ce.getSet());
            contest.setKeyAnswer(ce.getKeyAnswer());
            contest.setCandidateOption(ce.getCandidateOption());
            contest.setReason(ce.getReason());
            contest.setExamName(ce.getExamName());
            contest.setExamYear(ce.getExamYear());
            contest.setExamIdentifier(ce.getExamIdentifier());
            contest.setExamDate(ce.getExamDate());
            contest.setSubject(ce.getSubject());
            contest.setIsDraft(ce.getIsDraft());
            contest.setStatus(ce.getStatus());
            contest.setSubmittedAt(ce.getSubmittedAt());
            contest.setResolvedAt(ce.getResolvedAt());
            contest.setAuditDetails(ce.getAuditDetails());

            Contest saved = contestRepository.save(contest);

            // ContestFiles: delete existing and re-insert (clean approach)
            contestFileRepository.deleteByContestId(saved.getId());

            for (ContestFileExport cfe : ce.getFiles()) {
                ContestFile file = new ContestFile();
                file.setFileName(cfe.getFileName());
                file.setFileStoreId(cfe.getFileStoreId());
                file.setFileSize(cfe.getFileSize());
                file.setFileType(cfe.getFileType());
                file.setSource(cfe.getSource());
                file.setAuthor(cfe.getAuthor());
                file.setPageNum(cfe.getPageNum());
                file.setAuditDetails(cfe.getAuditDetails());
                file.setContestId(saved.getId());
                contestFileRepository.save(file);
                fileCreated++;
            }

            if (existed) conUpdated++; else conCreated++;
        }
        phase.accept("contests:" + (conCreated + conUpdated));

        // ── Step 5: Final Submissions (UPSERT by candidateEmail + examIdentifier + examYear + subject) ─
        for (FinalSubmissionExport fe : payload.getFinalSubmissions() != null ? payload.getFinalSubmissions() : List.<FinalSubmissionExport>of()) {
            Optional<FinalSubmission> existing = finalSubmissionRepository.findByCandidateEmailAndExamIdentifierAndExamYearAndSubject(
                    fe.getCandidateEmail(), fe.getExamIdentifier(), fe.getExamYear(), fe.getSubject()
            );
            FinalSubmission fs;
            if (existing.isPresent()) {
                fs = existing.get();
                fs.setAcknowledgementNo(fe.getAcknowledgementNo());
                fs.setCandidateName(fe.getCandidateName());
                fs.setCandidateUrn(fe.getCandidateUrn());
                fs.setSet(fe.getSet());
                fs.setTotalContestsSubmitted(fe.getTotalContestsSubmitted());
                if (fe.getSubmittedAt() != null) {
                    fs.setSubmittedAt(fe.getSubmittedAt());
                }
            } else {
                fs = new FinalSubmission();
                fs.setAcknowledgementNo(fe.getAcknowledgementNo());
                fs.setCandidateName(fe.getCandidateName());
                fs.setCandidateEmail(fe.getCandidateEmail());
                fs.setCandidateUrn(fe.getCandidateUrn());
                fs.setExamName(fe.getExamName());
                fs.setExamIdentifier(fe.getExamIdentifier());
                fs.setExamYear(fe.getExamYear());
                fs.setSubject(fe.getSubject());
                fs.setSet(fe.getSet());
                fs.setTotalContestsSubmitted(fe.getTotalContestsSubmitted());
                if (fe.getSubmittedAt() != null) {
                    fs.setSubmittedAt(fe.getSubmittedAt());
                }
            }
            fs.setAuditDetails(fe.getAuditDetails());
            finalSubmissionRepository.save(fs);
        }
        phase.accept("finalSubmissions:" + (payload.getFinalSubmissions() != null ? payload.getFinalSubmissions().size() : 0));

        // ── Validate against export summary ─────────────────────────────────
        validateSummary(payload, warnings,
                mqCreated + mqUpdated,
                conCreated + conUpdated);

        log.info("Import done: examIdentifier={} created={}/{}/{}/{} updated={}/{}/{}/{}",
                edExport.getExamIdentifier(),
                examCreated, subCreated, mqCreated, conCreated,
                examUpdated, subUpdated, mqUpdated, conUpdated);

        return ExamImportResult.builder()
                .status(warnings.isEmpty() ? "SUCCESS" : "PARTIAL")
                .importedAt(LocalDateTime.now())
                .examIdentifier(edExport.getExamIdentifier())
                .examYear(Integer.parseInt(edExport.getExamYear()))
                .exportVersion(payload.getExportVersion())
                .created(ExamImportResult.ImportCounts.builder()
                        .examData(examCreated).subjects(subCreated)
                        .masterQuestions(mqCreated).contests(conCreated)
                        .contestFiles(fileCreated).build())
                .updated(ExamImportResult.ImportCounts.builder()
                        .examData(examUpdated).subjects(subUpdated)
                        .masterQuestions(mqUpdated).contests(conUpdated)
                        .build())
                .skipped(ExamImportResult.ImportCounts.builder()
                        .contests(conSkipped).build())
                .warnings(warnings)
                .build();
    }

    private void validateSummary(ExamExportPayload payload, List<String> warnings,
                                 int mqCount, int conCount) {
        if (payload.getSummary() == null) return;
        ExamExportPayload.ExportSummary s = payload.getSummary();
        if (s.getTotalMasterQuestions() != mqCount)
            warnings.add("MasterQuestion count mismatch: expected "
                    + s.getTotalMasterQuestions() + ", imported " + mqCount);
    }
}