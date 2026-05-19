import { useState, useMemo, useEffect, useCallback } from 'react';
import { getSuperAdminExams } from '@/modules/qpr/utils/superAdminApi';
import { mapApiExamsToTable, mapApiSubjectsToTable } from '../utils/superAdminDataMapper';

/**
 * Loads and manages exams/subjects list, selection, search, and refresh.
 */
export const useSuperAdminData = (toastRef) => {
    const [exams, setExams] = useState([]);
    const [subjects, setSubjects] = useState([]);
    const [selectedExam, setSelectedExam] = useState(null);
    const [examSearch, setExamSearch] = useState('');
    const [subjectSearch, setSubjectSearch] = useState('');

    const refreshExamsAndSubjects = useCallback(async () => {
        const apiExams = await getSuperAdminExams();
        setExams(mapApiExamsToTable(apiExams));
        setSubjects(mapApiSubjectsToTable(apiExams));
    }, []);

    useEffect(() => {
        let cancelled = false;
        const load = async () => {
            try {
                const apiExams = await getSuperAdminExams();
                if (cancelled) return;
                setExams(mapApiExamsToTable(apiExams));
                setSubjects(mapApiSubjectsToTable(apiExams));
            } catch (error) {
                console.error('Failed to load super-admin exams:', error);
                toastRef?.current?.show({
                    severity: 'error',
                    summary: 'Error',
                    detail: error.message || 'Failed to load exams. Please try again.',
                });
            }
        };
        load();
        return () => { cancelled = true; };
    }, [toastRef]);

    const filteredExams = useMemo(() => {
        if (!examSearch.trim()) return exams;
        const q = examSearch.toLowerCase();
        return exams.filter(
            (e) =>
                (e.examName?.toLowerCase().includes(q)) ||
                (e.examIdentifier?.toLowerCase().includes(q)) ||
                (String(e.examYear).toLowerCase().includes(q))
        );
    }, [exams, examSearch]);

    const subjectsForSelectedExam = useMemo(() => {
        if (!selectedExam) return [];
        return subjects.filter((s) => s.examId === selectedExam.id);
    }, [subjects, selectedExam]);

    const filteredSubjects = useMemo(() => {
        if (!subjectSearch.trim()) return subjectsForSelectedExam;
        const q = subjectSearch.toLowerCase();
        return subjectsForSelectedExam.filter(
            (s) =>
                s.subjectName?.toLowerCase().includes(q) ||
                s.subjectCode?.toLowerCase().includes(q)
        );
    }, [subjectsForSelectedExam, subjectSearch]);

    return {
        exams,
        setExams,
        subjects,
        setSubjects,
        selectedExam,
        setSelectedExam,
        examSearch,
        setExamSearch,
        subjectSearch,
        setSubjectSearch,
        refreshExamsAndSubjects,
        filteredExams,
        filteredSubjects,
        subjectsForSelectedExam,
    };
};
