import { useState, useCallback } from 'react';
import { createSuperAdminExam, createOrUpdateSuperAdminExam } from '@/modules/qpr/utils/superAdminApi';
import { validateExamForm } from '../utils/superAdminValidators';
import {
    formatDateTimeWithZeroTime,
    formatDateTimeForApi,
    mapSubjectToApiFormat,
    getExamFormFromRow,
    examFormToCompareKey,
} from '../utils/superAdminDataMapper';

const INITIAL_EXAM_FORM = {
    examName: '',
    examCode: '',
    examYear: '',
    examIdentifier: '',
    examDate: '',
    contestStartTime: null,
    contestEndTime: null,
    totalQuestions: '',
    expertReviewStatus: 'PENDING',
};

export const useExamForm = (toastRef, refreshExamsAndSubjects, subjects) => {
    const [examDialogVisible, setExamDialogVisible] = useState(false);
    const [examForm, setExamForm] = useState(INITIAL_EXAM_FORM);
    const [editingId, setEditingId] = useState(null);
    const [initialExamFormSnapshot, setInitialExamFormSnapshot] = useState(null);
    const [examErrors, setExamErrors] = useState({});
    const [examTouched, setExamTouched] = useState({});

    const isEdit = !!editingId;
    const hasExamFormChanges =
        initialExamFormSnapshot != null &&
        examFormToCompareKey(examForm) !== examFormToCompareKey(initialExamFormSnapshot);

    const handleExamChange = useCallback(
        (field, value) => {
            setExamForm((prev) => {
                const updated = { ...prev, [field]: value };

                const isContestField = field === 'contestStartTime' || field === 'contestEndTime';
                const shouldValidate =
                    field === 'examDate' ||
                    examTouched[field] ||
                    (isContestField && examTouched.examDate) ||
                    // Editing one end of the window should re-check the other.
                    (field === 'contestStartTime' && examTouched.contestEndTime) ||
                    (field === 'contestEndTime' && examTouched.contestStartTime);

                if (shouldValidate) {
                    setExamErrors(validateExamForm(updated, isEdit));
                }

                // If contest fields already have values, changing exam date can
                // invalidate them — mark them touched so errors surface.
                if (field === 'examDate') {
                    if (prev.contestStartTime || prev.contestEndTime) {
                        setExamTouched((prevTouched) => ({
                            ...prevTouched,
                            contestStartTime: prevTouched.contestStartTime || !!prev.contestStartTime,
                            contestEndTime: prevTouched.contestEndTime || !!prev.contestEndTime,
                        }));
                    }
                }

                return updated;
            });
        },
        [examTouched, isEdit]
    );

    const handleExamBlur = useCallback(
        (field) => {
            setExamTouched((prev) => ({ ...prev, [field]: true }));
            setExamErrors(validateExamForm(examForm, isEdit));
        },
        [examForm, isEdit]
    );

    const openAddExam = useCallback(() => {
        setEditingId(null);
        setInitialExamFormSnapshot(null);
        setExamForm(INITIAL_EXAM_FORM);
        setExamErrors({});
        setExamTouched({});
        setExamDialogVisible(true);
    }, []);

    const openEditExam = useCallback((row) => {
        const formSnapshot = getExamFormFromRow(row);
        setEditingId(row.id);
        setExamForm(formSnapshot);
        setInitialExamFormSnapshot(formSnapshot);
        setExamErrors({});
        setExamTouched({});
        setExamDialogVisible(true);
    }, []);

    const saveExam = useCallback(async () => {
        const validationErrors = validateExamForm(examForm, isEdit);
        setExamErrors(validationErrors);
        setExamTouched({
            examName: true,
            examIdentifier: true,
            examYear: true,
            examDate: true,
            contestStartTime: true,
            contestEndTime: true,
        });

        if (Object.keys(validationErrors).length > 0) {
            toastRef?.current?.show({
                severity: 'warn',
                summary: 'Validation',
                detail: 'Please fix the errors in the form.',
            });
            return;
        }

        const examContestStartTime = formatDateTimeForApi(examForm.contestStartTime);
        const examContestEndTime = formatDateTimeForApi(examForm.contestEndTime);

        const payload = {
            examName: examForm.examName?.trim(),
            examYear: examForm.examYear,
            examIdentifier: examForm.examIdentifier?.trim(),
            examDate: formatDateTimeWithZeroTime(examForm.examDate) || examForm.examDate,
            examCode: examForm.examCode,
            examContestStartTime,
            examContestEndTime,
            expertReviewStatus: examForm.expertReviewStatus || 'PENDING',
            subjects:
                editingId != null
                    ? subjects.filter((s) => s.examId === editingId).map(mapSubjectToApiFormat)
                    : [],
        };
        if (editingId != null) payload.id = editingId;

        try {
            if (editingId == null) {
                await createSuperAdminExam(payload);
            } else {
                await createOrUpdateSuperAdminExam(payload);
            }
            await refreshExamsAndSubjects();
            toastRef?.current?.show({
                severity: 'success',
                summary: editingId ? 'Updated' : 'Added',
                detail: editingId ? 'Exam updated.' : 'Exam added.',
            });
            setExamDialogVisible(false);
            setEditingId(null);
            setInitialExamFormSnapshot(null);
        } catch (error) {
            console.error('Failed to save exam:', error);
            toastRef?.current?.show({ severity: 'error', summary: 'Error', detail: error.message });
        }
    }, [
        examForm,
        isEdit,
        editingId,
        subjects,
        toastRef,
        refreshExamsAndSubjects,
    ]);

    const isExamFormValid =
        Object.keys(validateExamForm(examForm, isEdit)).length === 0;

    const examSubmitLabel = isEdit ? 'Update' : 'Save';
    const isExamSubmitDisabled = isEdit
        ? !hasExamFormChanges || !isExamFormValid
        : !isExamFormValid;

    return {
        examDialogVisible,
        setExamDialogVisible,
        examForm,
        editingExamId: editingId,
        examErrors,
        examTouched,
        handleExamChange,
        handleExamBlur,
        openAddExam,
        openEditExam,
        saveExam,
        isExamFormValid,
        examSubmitLabel,
        isExamSubmitDisabled,
    };
};
