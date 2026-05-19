import { useMemo, useState, useCallback } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { useSetAtom } from 'jotai';
import { Button } from 'primereact/button';

import { adminSelectedExamAtom, adminSelectedSubjectAtom } from '@qpr/store/jotai/adminAtoms';
import ConsoleCardTable from '../components/ConsoleCardTable';

const ContestDetailsPage = ({ exams, subjects }) => {
    const navigate = useNavigate();
    const location = useLocation();
    const isAdminContext = location.pathname.startsWith('/admin');
    const isViewerContext = location.pathname.startsWith('/viewer');
    const setAdminExam = useSetAtom(adminSelectedExamAtom);
    const setAdminSubject = useSetAtom(adminSelectedSubjectAtom);
    const [search, setSearch] = useState('');
    const [first, setFirst] = useState(0);
    const [rows, setRows] = useState(10);

    // Flatten exams x subjects into one row per subject
    const contestRows = useMemo(() => {
        const rows = [];
        let srNo = 1;
        exams.forEach((exam) => {
            const examSubjects = subjects.filter((s) => s.examId === exam.id);
            examSubjects.forEach((subject) => {
                rows.push({
                    id: `${exam.id}-${subject.id}`,
                    srNo: srNo++,
                    examName: exam.examName,
                    examIdentifier: exam.examIdentifier,
                    examYear: exam.examYear,
                    subjectName: subject.subjectName,
                    subjectCode: subject.subjectCode,
                    totalContests: subject.totalContests,
                    questionsContested: subject.questionsContested,
                });
            });
        });
        return rows;
    }, [exams, subjects]);

    const filteredRows = useMemo(() => {
        if (!search.trim()) return contestRows;
        const q = search.toLowerCase();
        return contestRows.filter(
            (r) =>
                r.examName?.toLowerCase().includes(q) ||
                r.examIdentifier?.toLowerCase().includes(q) ||
                r.subjectName?.toLowerCase().includes(q)
        );
    }, [contestRows, search]);

    const handleViewReport = useCallback(
        (row) => {
            setAdminExam(row.examIdentifier);
            setAdminSubject(row.subjectName);
            const reportsPath = isViewerContext ? '/viewer/reports' : '/admin/reports';
            const fromState = isViewerContext ? 'viewer' : 'super-admin';
            navigate(reportsPath, { state: { from: fromState } });
        },
        [navigate, setAdminExam, setAdminSubject, isViewerContext]
    );

    const handleViewDetails = useCallback(
        (row) => {
            let path = '/super-admin/contest-summary';
            if (isViewerContext) path = '/viewer/contest-summary';
            else if (isAdminContext) path = '/admin/contest-summary';
            navigate(path, {
                state: {
                    examIdentifier: row.examIdentifier,
                    subjectName: row.subjectName,
                    examName: row.examName,
                },
            });
        },
        [navigate, isAdminContext, isViewerContext]
    );

    const actionsBody = useCallback(
        (row) => (
            <div className="contest-actions-cell">
                <Button
                    label="Details"
                    icon="pi pi-chart-bar"
                    className="p-button-sm btn-view-details"
                    onClick={() => handleViewDetails(row)}
                />
                <Button
                    label="Report"
                    icon="pi pi-external-link"
                    className="p-button-sm btn-view-report"
                    onClick={() => handleViewReport(row)}
                />
            </div>
        ),
        [handleViewDetails, handleViewReport]
    );

    const columns = useMemo(
        () => [
            {
                field: 'srNo',
                header: 'Sr. No.',
                sortable: true,
                style: { width: '6%' },
                className: 'col-sr-no',
            },
            {
                field: 'examName',
                header: 'Exam Name',
                sortable: true,
                style: { width: '18%' },
            },
            {
                field: 'examIdentifier',
                header: 'Exam Identifier',
                sortable: true,
                style: { width: '14%' },
            },
            {
                field: 'examYear',
                header: 'Exam Year',
                sortable: true,
                style: { width: '9%' },
            },
            {
                field: 'subjectName',
                header: 'Subject Name',
                sortable: true,
                style: { width: '14%' },
            },
            {
                field: 'questionsContested',
                header: 'Questions Represented',
                sortable: true,
                style: { width: '12%' },
            },
            {
                field: 'totalContests',
                header: 'Total Representations',
                sortable: true,
                style: { width: '10%' },
            },
            {
                header: 'Actions',
                body: actionsBody,
                sortable: false,
                style: { width: '16%' },
                className: 'col-action',
            },
        ],
        [actionsBody]
    );

    const hasData = filteredRows.length > 0;

    return (
        <ConsoleCardTable
            cardClassName="contest-section"
            tableClassName="contest-datatable"
            title="Representation Status"
            searchValue={search}
            onSearchChange={(val) => { setSearch(val); setFirst(0); }}
            searchPlaceholder="Search by exam name, identifier or subject"
            columns={columns}
            value={hasData ? filteredRows : []}
            paginator
            rows={rows}
            first={first}
            onPage={(e) => { setFirst(e.first); setRows(e.rows); }}
            rowsPerPageOptions={[10, 50, 100]}
            paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown"
            emptyContent={
                !hasData ? (
                    <div className="table-empty-state">
                        <i className="pi pi-info-circle" />
                        <p>No representation data available. Configure exams and subjects first.</p>
                    </div>
                ) : undefined
            }
        />
    );
};

export default ContestDetailsPage;
