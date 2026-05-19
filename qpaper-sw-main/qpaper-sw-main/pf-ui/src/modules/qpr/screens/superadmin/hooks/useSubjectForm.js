import { useState, useCallback } from 'react';
import { createOrUpdateSuperAdminExam } from '@/modules/qpr/utils/superAdminApi';
import { validateSubjectForm } from '../utils/superAdminValidators';
import { mapSubjectToApiFormat, subjectFormToCompareKey } from '../utils/superAdminDataMapper';

const INITIAL_SUBJECT_FORM = {
    subjectName: '',
    subjectCode: '',
    totalQuestions: '',
    minExperts: '',
    maxExperts: '',
};

const contestWindowForExam = (exam) => ({
    start: exam.examContestStartTime || exam.exam_contest_start_time || exam.contestWindowFrom || exam.contest_window_from || null,
    end: exam.examContestEndTime || exam.exam_contest_end_time || exam.contestWindowTo || exam.contest_window_to || null,
});

export const useSubjectForm = (toastRef, refreshExamsAndSubjects, exams, selectedExam, subjectsForSelectedExam, subjects) => {
    const [subjectDialogVisible, setSubjectDialogVisible] = useState(false);
    const [subjectForm, setSubjectForm] = useState(INITIAL_SUBJECT_FORM);
    const [editingSubjectId, setEditingSubjectId] = useState(null);
    const [initialSubjectFormSnapshot, setInitialSubjectFormSnapshot] = useState(null);
    const [subjectErrors, setSubjectErrors] = useState({});
    const [subjectTouched, setSubjectTouched] = useState({});
    const [examIdentifierForDialog, setExamIdentifierForDialog] = useState('');

    const hasSubjectFormChanges =
        initialSubjectFormSnapshot != null &&
        subjectFormToCompareKey(subjectForm) !== subjectFormToCompareKey(initialSubjectFormSnapshot);

    const handleSubjectChange = useCallback((field, value) => {
        setSubjectForm((prev) => {
            const updated = { ...prev, [field]: value };
            if (subjectTouched[field]) {
                setSubjectErrors(validateSubjectForm(updated));
            }
            return updated;
        });
    }, [subjectTouched]);

    const handleSubjectBlur = useCallback((field) => {
        setSubjectTouched((prev) => ({ ...prev, [field]: true }));
        setSubjectErrors(validateSubjectForm(subjectForm));
    }, [subjectForm]);

    const openAddSubject = useCallback(() => {
        if (!selectedExam) {
            toastRef?.current?.show({
                severity: 'warn',
                summary: 'Select exam',
                detail: 'Please select an exam first.',
            });
            return;
        }
        setExamIdentifierForDialog(selectedExam.examIdentifier || '');
        setEditingSubjectId(null);
        setInitialSubjectFormSnapshot(null);
        setSubjectForm(INITIAL_SUBJECT_FORM);
        setSubjectErrors({});
        setSubjectTouched({});
        setSubjectDialogVisible(true);
    }, [selectedExam, toastRef]);

    const openEditSubject = useCallback((row) => {
        const exam = exams.find((e) => e.id === row.examId);
        const identifier = exam?.examIdentifier || '';
        const prefix = identifier ? identifier + '-' : '';
        const rawCode = row.subjectCode || '';
        const codeSuffix = prefix && rawCode.startsWith(prefix) ? rawCode.slice(prefix.length) : rawCode;

        const formSnapshot = {
            subjectName: row.subjectName || '',
            subjectCode: codeSuffix,
            totalQuestions: String(row.totalQuestions || ''),
            minExperts: String(row.minExperts ?? ''),
            maxExperts: String(row.maxExperts ?? ''),
        };
        setExamIdentifierForDialog(identifier);
        setEditingSubjectId(row.id);
        setSubjectForm(formSnapshot);
        setInitialSubjectFormSnapshot(formSnapshot);
        setSubjectErrors({});
        setSubjectTouched({});
        setSubjectDialogVisible(true);
    }, [exams]);

    const saveSubject = useCallback(async () => {
        const validationErrors = validateSubjectForm(subjectForm);
        setSubjectErrors(validationErrors);
        setSubjectTouched({
            subjectName: true,
            subjectCode: true,
            totalQuestions: true,
            minExperts: true,
            maxExperts: true,
        });

        if (Object.keys(validationErrors).length > 0) {
            toastRef?.current?.show({
                severity: 'warn',
                summary: 'Validation',
                detail: 'Please fix the errors in the form.',
            });
            return;
        }

        const suffix = subjectForm.subjectCode?.trim() || '';
        const fullSubjectCode = examIdentifierForDialog ? `${examIdentifierForDialog}-${suffix}` : suffix;

        const newSubjectData = {
            subjectName: subjectForm.subjectName?.trim(),
            subjectCode: fullSubjectCode,
            totalQuestions: parseInt(subjectForm.totalQuestions, 10) || 0,
            minExperts: parseInt(subjectForm.minExperts, 10) ?? 0,
            maxExperts: parseInt(subjectForm.maxExperts, 10) ?? 0,
        };

        let targetExam = null;
        let subjectsToSend = [];

        if (editingSubjectId) {
            const subjectToEdit = subjects.find((s) => s.id === editingSubjectId);
            if (!subjectToEdit) return;
            targetExam = exams.find((e) => e.id === subjectToEdit.examId);
            if (!targetExam) return;
            subjectsToSend = subjects
                .filter((s) => s.examId === targetExam.id)
                .map((s) =>
                    s.id === editingSubjectId ? { ...newSubjectData, id: editingSubjectId } : s
                )
                .map(mapSubjectToApiFormat);
        } else {
            if (!selectedExam) return;
            targetExam = selectedExam;
            subjectsToSend = [
                ...subjectsForSelectedExam.map(mapSubjectToApiFormat),
                mapSubjectToApiFormat(newSubjectData),
            ];
        }

        const { start, end } = contestWindowForExam(targetExam);
        const payload = {
            examName: targetExam.examName,
            examYear: targetExam.examYear,
            examIdentifier: targetExam.examIdentifier,
            examDate: targetExam.examDate,
            examContestStartTime: start,
            examContestEndTime: end,
            examCode: targetExam.examCode,
            subjects: subjectsToSend,
        };
        if (targetExam.id != null) payload.id = targetExam.id;

        try {
            await createOrUpdateSuperAdminExam(payload);
            await refreshExamsAndSubjects();
            toastRef?.current?.show({
                severity: 'success',
                summary: editingSubjectId ? 'Updated' : 'Added',
                detail: editingSubjectId ? 'Subject updated.' : 'Subject added.',
            });
            setSubjectDialogVisible(false);
            setEditingSubjectId(null);
            setInitialSubjectFormSnapshot(null);
        } catch (error) {
            console.error('Failed to save subject:', error);
            toastRef?.current?.show({ severity: 'error', summary: 'Error', detail: error.message });
        }
    }, [
        subjectForm,
        editingSubjectId,
        exams,
        selectedExam,
        subjectsForSelectedExam,
        subjects,
        toastRef,
        refreshExamsAndSubjects,
    ]);

    const isSubjectFormValid = Object.keys(validateSubjectForm(subjectForm)).length === 0;

    const subjectSubmitLabel = editingSubjectId ? 'Update' : 'Save';
    const isSubjectSubmitDisabled = editingSubjectId
        ? !hasSubjectFormChanges || !isSubjectFormValid
        : !isSubjectFormValid && Object.keys(subjectTouched).length > 0;

    return {
        subjectDialogVisible,
        setSubjectDialogVisible,
        subjectForm,
        editingSubjectId,
        subjectErrors,
        subjectTouched,
        handleSubjectChange,
        handleSubjectBlur,
        openAddSubject,
        openEditSubject,
        saveSubject,
        isSubjectFormValid,
        subjectSubmitLabel,
        isSubjectSubmitDisabled,
        examIdentifierForDialog,
    };
};
