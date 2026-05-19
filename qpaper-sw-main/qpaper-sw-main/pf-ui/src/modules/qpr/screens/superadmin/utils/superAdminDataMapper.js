/**
 * Super Admin data mapping and formatting utilities.
 * Maps API responses to table/form shape and formats dates for API/display.
 */
import { format } from 'date-fns';

const API_DATETIME_FMT = "yyyy-MM-dd'T'HH:mm:ss";
const DISPLAY_DATE_FMT = 'dd-MM-yyyy';
const DISPLAY_DATETIME_FMT = 'dd-MM-yyyy HH:mm';

const contestWindowFields = (exam) => ({
    start: exam.examContestStartTime || exam.exam_contest_start_time || exam.contestWindowFrom || exam.contest_window_from || null,
    end: exam.examContestEndTime || exam.exam_contest_end_time || exam.contestWindowTo || exam.contest_window_to || null,
});

export const formatDateDisplay = (val) => {
    if (!val) return '-';
    const d = val instanceof Date ? val : new Date(val);
    if (isNaN(d.getTime())) return '-';
    return format(d, DISPLAY_DATE_FMT);
};

export const formatDateTimeDisplay = (val) => {
    if (!val) return '-';
    const d = val instanceof Date ? val : new Date(val);
    if (isNaN(d.getTime())) return '-';
    return format(d, DISPLAY_DATETIME_FMT);
};

export const formatDateTimeWithZeroTime = (date) => {
    if (!date) return null;
    if (!(date instanceof Date)) return date;
    const startOfDay = new Date(date);
    startOfDay.setHours(0, 0, 0, 0);
    return format(startOfDay, API_DATETIME_FMT);
};

export const formatDateTimeForApi = (date) => {
    if (!date) return null;
    if (!(date instanceof Date)) return date;
    return format(date, API_DATETIME_FMT);
};

export const mapApiExamsToTable = (apiExams) => {
    if (!Array.isArray(apiExams)) return [];
    return apiExams.map((exam, index) => {
        const subs = Array.isArray(exam.subjects) ? exam.subjects : [];
        const totalQuestions = subs.reduce((sum, s) => sum + (s.totalNoOfQuestions || 0), 0);
        const { start, end } = contestWindowFields(exam);
        return {
            id: exam.id,
            srNo: index + 1,
            examName: exam.examName || '',
            examCode: exam.examCode || '',
            examYear: exam.examYear,
            examIdentifier: exam.examIdentifier || '',
            examDate: exam.examDate || '',
            examContestStartTime: start,
            examContestEndTime: end,
            totalQuestions,
            expertReviewStatus: exam.expertReviewStatus || 'PENDING',
        };
    });
};

export const mapApiSubjectsToTable = (apiExams) => {
    const result = [];
    if (!Array.isArray(apiExams)) return result;
    apiExams.forEach((exam) => {
        const examSubjects = Array.isArray(exam.subjects) ? exam.subjects : [];
        examSubjects.forEach((subj, idx) => {
            result.push({
                id: subj.id,
                examId: exam.id,
                srNo: idx + 1,
                subjectName: subj.name || '',
                subjectCode: subj.subjectCode || '',
                totalQuestions: subj.totalNoOfQuestions || 0,
                minExperts: subj.minExpertsToBeAssigned || 0,
                maxExperts: subj.maximumExpertsAllowed || 0,
                totalContests: subj.totalContests || 0,
                questionsContested: subj.questionsContested || 0,
            });
        });
    });
    return result;
};

export const mapSubjectToApiFormat = (s) => {
    const base = {
        name: s.subjectName || '',
        subjectCode: s.subjectCode || '',
        totalNoOfQuestions: Number(s.totalQuestions) || 0,
        minExpertsToBeAssigned: Number(s.minExperts) ?? 0,
        maximumExpertsAllowed: Number(s.maxExperts) ?? 0,
    };
    if (s.id != null) base.id = s.id;
    return base;
};

export const getExamFormFromRow = (row) => {
    const startRaw = row.examContestStartTime || row.exam_contest_start_time || row.contestWindowFrom || row.contest_window_from;
    const endRaw = row.examContestEndTime || row.exam_contest_end_time || row.contestWindowTo || row.contest_window_to;
    return {
        examName: row.examName || '',
        examCode: row.examCode || '',
        examYear: row.examYear != null ? String(row.examYear) : '',
        examIdentifier: row.examIdentifier || '',
        examDate: row.examDate ? new Date(row.examDate) : null,
        contestStartTime: startRaw ? new Date(startRaw) : null,
        contestEndTime: endRaw ? new Date(endRaw) : null,
        totalQuestions: String(row.totalQuestions || ''),
        expertReviewStatus: row.expertReviewStatus || 'PENDING',
    };
};

/** Normalize exam form for equality check (dates as ISO strings). */
export const examFormToCompareKey = (form) => {
    if (!form) return '';
    const d = (v) => (v instanceof Date && !isNaN(v.getTime()) ? v.toISOString() : (v ?? ''));
    return JSON.stringify({
        examName: (form.examName || '').trim(),
        examCode: (form.examCode || '').trim(),
        examYear: (form.examYear || '').trim(),
        examIdentifier: (form.examIdentifier || '').trim(),
        examDate: d(form.examDate),
        contestStartTime: d(form.contestStartTime),
        contestEndTime: d(form.contestEndTime),
        totalQuestions: String(form.totalQuestions || '').trim(),
        expertReviewStatus: form.expertReviewStatus || 'PENDING',
    });
};

/** Normalize subject form for equality check. */
export const subjectFormToCompareKey = (form) => {
    if (!form) return '';
    return JSON.stringify({
        subjectName: (form.subjectName || '').trim(),
        subjectCode: (form.subjectCode || '').trim(),
        totalQuestions: String(form.totalQuestions || '').trim(),
        minExperts: String(form.minExperts ?? '').trim(),
        maxExperts: String(form.maxExperts ?? '').trim(),
    });
};

export const dateTemplate = (rowData) => {
    if (!rowData.examDate) return '-';
    return formatDateDisplay(rowData.examDate);
};

export const windowTemplate = (rowData) => {
    const fromRaw = rowData.examContestStartTime || rowData.exam_contest_start_time || rowData.contestWindowFrom || rowData.contest_window_from;
    const toRaw = rowData.examContestEndTime || rowData.exam_contest_end_time || rowData.contestWindowTo || rowData.contest_window_to;
    if (!fromRaw && !toRaw) return '-';
    return `${formatDateTimeDisplay(fromRaw)} to ${formatDateTimeDisplay(toRaw)}`;
};
