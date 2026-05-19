/**
 * Super Admin form validation functions.
 * Pure functions; no side effects.
 */

export const validateExamForm = (form, isEdit) => {
    const errors = {};

    if (!form.examName?.trim()) {
        errors.examName = 'Exam name is required';
    } else if (form.examName.trim().length < 3) {
        errors.examName = 'Exam name must be at least 3 characters';
    } else if (form.examName.trim().length > 50) {
        errors.examName = 'Exam name cannot exceed 50 characters';
    } else if (!/^[A-Za-z0-9\- ]+$/.test(form.examName.trim())) {
        errors.examName = 'Only letters, numbers, spaces and hyphens allowed';
    }

    if (!isEdit) {
        if (!form.examIdentifier?.trim()) {
            errors.examIdentifier = 'Exam identifier is required';
        } else if (!/^[A-Z0-9-]+$/i.test(form.examIdentifier.trim())) {
            errors.examIdentifier = 'Only alphanumeric characters and hyphens allowed';
        } else if (form.examIdentifier.trim().length > 50) {
            errors.examIdentifier = 'Exam identifier cannot exceed 50 characters';
        }
    }

    if (!form.examYear?.trim()) {
        errors.examYear = 'Exam year is required';
    } else {
        const year = parseInt(form.examYear.trim());
        if (isNaN(year) || year < 1900 || year > 2100) {
            errors.examYear = 'Enter a valid year (1900-2100)';
        }
    }

    if (!form.examDate) {
        errors.examDate = 'Exam date is required';
    }

    const start = form.contestStartTime ? new Date(form.contestStartTime) : null;
    const end = form.contestEndTime ? new Date(form.contestEndTime) : null;

    if (!start) {
        errors.contestStartTime = 'Contest start date and time is required';
    } else if (isNaN(start.getTime())) {
        errors.contestStartTime = 'Invalid start date and time';
    } else if (form.examDate) {
        const examDateVal = new Date(form.examDate);
        if (!isNaN(examDateVal.getTime())) {
            const examDateOnly = new Date(examDateVal.getFullYear(), examDateVal.getMonth(), examDateVal.getDate());
            const startDateOnly = new Date(start.getFullYear(), start.getMonth(), start.getDate());
            const oneDayAfterExam = new Date(examDateOnly);
            oneDayAfterExam.setDate(oneDayAfterExam.getDate() + 1);
            if (startDateOnly.getTime() < oneDayAfterExam.getTime()) {
                errors.contestStartTime = 'Contest start date must be at least one day after the exam date';
            }
        }
    }

    if (!end) {
        errors.contestEndTime = 'Contest end date and time is required';
    } else if (isNaN(end.getTime())) {
        errors.contestEndTime = 'Invalid end date and time';
    } else if (start && !isNaN(start.getTime()) && end.getTime() <= start.getTime()) {
        errors.contestEndTime = 'End date and time must be after start date and time';
    }

    return errors;
};

export const validateSubjectForm = (form) => {
    const errors = {};

    if (!form.subjectName?.trim()) {
        errors.subjectName = 'Subject name is required';
    } else if (form.subjectName.trim().length < 3) {
        errors.subjectName = 'Subject name must be at least 3 characters';
    } else if (form.subjectName.trim().length > 50) {
        errors.subjectName = 'Subject name cannot exceed 50 characters';
    } else if (!/^[A-Za-z0-9\-()| ]+$/.test(form.subjectName.trim())) {
        errors.subjectName = 'Only letters, numbers, spaces, hyphens, parentheses and | allowed';
    }

    if (!form.subjectCode?.trim()) {
        errors.subjectCode = 'Subject code is required';
    } else if (!/^[A-Za-z0-9\-()| ]+$/.test(form.subjectCode.trim())) {
        errors.subjectCode = 'Only letters, numbers, spaces, hyphens, parentheses and | allowed';
    } else if (form.subjectCode.trim().length > 40) {
        errors.subjectCode = 'Subject code suffix cannot exceed 40 characters';
    }

    if (!form.totalQuestions?.trim()) {
        errors.totalQuestions = 'Total questions is required';
    } else {
        const val = parseInt(form.totalQuestions.trim());
        if (isNaN(val) || val < 1) errors.totalQuestions = 'Must be positive (1-999)';
        else if (val > 999) errors.totalQuestions = 'Cannot exceed 999';
    }

    if (!form.minExperts?.trim()) {
        errors.minExperts = 'Minimum experts is required';
    } else {
        const val = parseInt(form.minExperts.trim());
        if (isNaN(val) || val < 1) errors.minExperts = 'Must be positive (1-999)';
        else if (val > 999) errors.minExperts = 'Cannot exceed 999';
    }

    if (!form.maxExperts?.trim()) {
        errors.maxExperts = 'Maximum experts is required';
    } else {
        const val = parseInt(form.maxExperts.trim());
        if (isNaN(val) || val < 1) errors.maxExperts = 'Must be positive (1-999)';
        else if (val > 999) errors.maxExperts = 'Cannot exceed 999';
    }

    const min = parseInt(form.minExperts?.trim() || '0');
    const max = parseInt(form.maxExperts?.trim() || '0');
    if (min > 0 && max > 0 && min > max) {
        errors.maxExperts = 'Max must be >= Min';
    }

    return errors;
};

export const validateImportForm = (form) => {
    const errors = {};
    if (!form.examIdentifier?.trim()) errors.examIdentifier = 'Exam identifier is required';
    if (!form.examYear?.trim()) {
        errors.examYear = 'Exam year is required';
    } else {
        const y = parseInt(form.examYear.trim());
        if (isNaN(y) || y < 1900 || y > 2100) errors.examYear = 'Enter a valid year (1900-2100)';
    }
    return errors;
};
