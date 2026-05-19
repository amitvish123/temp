import { useState, useCallback } from 'react';
import {
    createOrUpdateSuperAdminExam,
    flushExamData,
} from '@/modules/qpr/utils/superAdminApi';
import { mapSubjectToApiFormat } from '../utils/superAdminDataMapper';

export const useDeleteConfirmations = (
    toastRef,
    refreshExamsAndSubjects,
    selectedExam,
    setSelectedExam,
    exams,
    subjects
) => {
    const [examToDelete, setExamToDelete] = useState(null);
    const [isDeletingExam, setIsDeletingExam] = useState(false);
    const [flushSecret, setFlushSecret] = useState('');
    const [subjectToDelete, setSubjectToDelete] = useState(null);
    const [isDeletingSubject, setIsDeletingSubject] = useState(false);

    const openDeleteExamConfirm = useCallback((row) => {
        setFlushSecret('');
        setExamToDelete(row);
    }, []);
    const openDeleteSubjectConfirm = useCallback((row) => setSubjectToDelete(row), []);

    const handleConfirmDeleteExam = useCallback(async () => {
        if (!examToDelete?.examIdentifier) return;
        if (!flushSecret.trim()) {
            toastRef?.current?.show({ severity: 'error', summary: 'Error', detail: 'Please enter the flush secret.' });
            return;
        }
        setIsDeletingExam(true);
        try {
            await flushExamData(examToDelete.examIdentifier, flushSecret.trim());
            await refreshExamsAndSubjects();
            if (selectedExam?.id === examToDelete.id) setSelectedExam(null);
            toastRef?.current?.show({
                severity: 'success',
                summary: 'Deleted',
                detail: 'Exam removed successfully.',
            });
            setExamToDelete(null);
            setFlushSecret('');
        } catch (error) {
            toastRef?.current?.show({ severity: 'error', summary: 'Error', detail: error.message });
        } finally {
            setIsDeletingExam(false);
        }
    }, [examToDelete, flushSecret, selectedExam, setSelectedExam, toastRef, refreshExamsAndSubjects]);

    const handleConfirmDeleteSubject = useCallback(async () => {
        if (!subjectToDelete) return;
        const targetExam = exams.find((e) => e.id === subjectToDelete.examId);
        if (!targetExam) return;

        const examContestStartTime =
            targetExam.examContestStartTime ||
            targetExam.exam_contest_start_time ||
            targetExam.contestWindowFrom ||
            targetExam.contest_window_from ||
            null;
        const examContestEndTime =
            targetExam.examContestEndTime ||
            targetExam.exam_contest_end_time ||
            targetExam.contestWindowTo ||
            targetExam.contest_window_to ||
            null;

        const subjectsToSend = subjects
            .filter((s) => s.examId === targetExam.id && s.id !== subjectToDelete.id)
            .map(mapSubjectToApiFormat);

        const payload = {
            examName: targetExam.examName,
            examYear: targetExam.examYear,
            examIdentifier: targetExam.examIdentifier,
            examDate: targetExam.examDate,
            examContestStartTime,
            examContestEndTime,
            examCode: targetExam.examCode,
            subjects: subjectsToSend,
        };
        if (targetExam.id != null) payload.id = targetExam.id;

        setIsDeletingSubject(true);
        try {
            await createOrUpdateSuperAdminExam(payload);
            await refreshExamsAndSubjects();
            toastRef?.current?.show({
                severity: 'success',
                summary: 'Deleted',
                detail: 'Subject removed successfully.',
            });
            setSubjectToDelete(null);
        } catch (error) {
            toastRef?.current?.show({ severity: 'error', summary: 'Error', detail: error.message });
        } finally {
            setIsDeletingSubject(false);
        }
    }, [subjectToDelete, exams, subjects, toastRef, refreshExamsAndSubjects]);

    return {
        examToDelete,
        setExamToDelete,
        isDeletingExam,
        flushSecret,
        setFlushSecret,
        subjectToDelete,
        setSubjectToDelete,
        isDeletingSubject,
        openDeleteExamConfirm,
        openDeleteSubjectConfirm,
        handleConfirmDeleteExam,
        handleConfirmDeleteSubject,
    };
};
