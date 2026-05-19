import React, { useState, useRef, useEffect, useCallback } from 'react';
import { useNavigate, Navigate } from 'react-router-dom';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';
import { useAtom } from 'jotai';
import { useReactToPrint } from 'react-to-print';

// --- Custom Components & Hooks ---
import AssignmentDialog from './AssignmentDialog';
import BulkAssignmentDialog from './BulkAssignmentDialog';
import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';
import { FullPageSpinner } from '@/common/components/FullPageSpinner';
import { BulkUploadDialog } from '@/common/components/ConfirmDialog/BulkUploadDialog';

// --- Store ---
import { adminQuestionsListAtom, adminSelectedExamAtom, adminSelectedSubjectAtom, adminSelectedSubjectCodeAtom } from '@qpr/store/jotai/adminAtoms';

// --- API ---
import { 
    getAdminQuestionsList, 
    mapAdminQuestion, 
    bulkCreateExpert,
    bulkCreateApprover 
} from '@qpr/utils/adminApi';

import '../styles/AdminDashboard.scss';

/**
 * --- SUB-COMPONENT: ACTION CELL ---
 * Extracted to a separate component to adhere to React Rules of Hooks.
 * This allows `useTooltipTrigger` to be instantiated for every individual row.
 */
const ActionCell = ({ rowData, onAssign }) => {
    // Use assignedExpertsCount to determine if experts are assigned
    const isAssigned = rowData.assignedExpertsCount > 0;
    const tooltipLabel = isAssigned ? "Edit Assignment" : "Assign Expert";
    const actionTooltip = useTooltipTrigger(tooltipLabel, {
        position: "top",
        offset: 16
    });

    return (
        <Button
            label={isAssigned ? "Edit" : "Assign"}
            icon={isAssigned ? "pi pi-pencil" : "pi pi-user-plus"}
            className={`action-btn ${isAssigned ? 'btn-edit' : 'btn-assign'}`}
            outlined={isAssigned}
            onClick={() => {
                actionTooltip.hide();
                onAssign(rowData);
            }}
            onMouseEnter={actionTooltip.show}
            onMouseLeave={actionTooltip.hide}
        />
    );
};


const QuestionCell = ({ text }) => {
    const [expanded, setExpanded] = useState(false);

    if (!text) {
        return null;
    }

    return (
        <div className={`dynamic-question-cell ${expanded ? 'is-expanded' : 'is-collapsed'}`}>
            <div className="question-text-area">
                {text}
            </div>
            <button
                type="button"
                className="read-more-toggle"
                onClick={() => setExpanded((prev) => !prev)}
            >
                {expanded ? 'Read less' : 'Read full question'}
                <i className={expanded ? 'pi pi-chevron-up' : 'pi pi-arrow-right'} />
            </button>
        </div>
    );
};

const PrintView = React.forwardRef(({ data, examName, subjectName }, ref) => (
    <div ref={ref} className="print-view">
        <h2 className="print-view__title">Exam: {examName} &nbsp;|&nbsp; Subject: {subjectName}</h2>
        <p className="print-view__subtitle">
            Questions with Representation Count &gt;= 1 &nbsp;({data.length} records)
        </p>
        <table className="print-view__table">
            <thead>
                <tr>
                    <th>Q. No.</th>
                    <th>Representation Count</th>
                </tr>
            </thead>
            <tbody>
                {data.map((q) => (
                    <tr key={q.masterQnCode}>
                        <td>{q.setANo}</td>
                        <td>{q.totalContestsSubmitted}</td>
                    </tr>
                ))}
            </tbody>
        </table>
    </div>
));
PrintView.displayName = 'PrintView';

const AdminDashboard = () => {
    // --- State Management ---
    const [questions, setQuestions] = useAtom(adminQuestionsListAtom);
    const navigate = useNavigate();
    const toast = useRef(null);

    const [selectedQuestion, setSelectedQuestion] = useState(null);
    const [isDialogVisible, setDialogVisible] = useState(false);
    const [fetchStatus, setFetchStatus] = useState('idle');
    const [isRefreshing, setIsRefreshing] = useState(false);

    // Controlled sort — keeps the sort applied across data refreshes (e.g. after
    // assigning an expert) so the order doesn't reset to server order.
    const [sortField, setSortField] = useState(null);
    const [sortOrder, setSortOrder] = useState(null);

    // Bulk-assign selection state
    const [selectedRows, setSelectedRows] = useState([]);
    const [isBulkDialogVisible, setBulkDialogVisible] = useState(false);
    
    // REMOVED: Manual upload states (approversFile, expertsFile, refs, etc.)

    const [selectedExam] = useAtom(adminSelectedExamAtom);
    const [selectedSubject] = useAtom(adminSelectedSubjectAtom);
    const [selectedSubjectCode] = useAtom(adminSelectedSubjectCodeAtom);

    const homeTooltip = useTooltipTrigger('Home', { position: 'bottom', offset: 22 });
    const mappingTooltip = useTooltipTrigger('Set Mapping', { position: 'bottom', offset: 22 });
    const pendingCount = questions.filter(q => !q.assignedExpertsCount || q.assignedExpertsCount === 0).length;

    const printRef = useRef(null);
    const printData = questions.filter(q => (q.totalContestsSubmitted ?? 0) >= 1);
    const handlePrint = useReactToPrint({
        contentRef: printRef,
        pageStyle: `
            @page { margin: 1.5cm; }
            html, body { height: auto !important; overflow: visible !important; margin: 0; }
            table { page-break-inside: auto; border-collapse: collapse; }
            thead { display: table-header-group; }
            tr { page-break-inside: avoid; page-break-after: auto; }
        `,
    });

    // Load questions (same pattern as Set Mapping - always sets status when done)
    const loadQuestions = useCallback(async () => {
        if (!selectedExam || !selectedSubject) {
            setQuestions([]);
            setFetchStatus('empty');
            return;
        }

        setFetchStatus('loading');

        try {
            const apiData = await getAdminQuestionsList(selectedExam, selectedSubject);
            const mappedQuestions = Array.isArray(apiData) ? apiData.map(item => ({
                ...mapAdminQuestion(item),
            })) : [];

            setQuestions(mappedQuestions);
            setFetchStatus(mappedQuestions.length > 0 ? 'success' : 'empty');
        } catch (error) {
            console.error('Error fetching admin questions:', error);
            setQuestions([]);
            setFetchStatus('error');
            toast.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: error.message || 'Failed to load questions. Please try again.',
            });
        }
    }, [selectedExam, selectedSubject, setQuestions]);

    useEffect(() => {
        loadQuestions();
    }, [loadQuestions]);

    // --- Handlers ---

    // Opens the assignment dialog for a specific question
    const handleAssignClick = (question) => {
        console.log("Setting selectedQuestion to:", question);
        setSelectedQuestion(question);
        setDialogVisible(true);
    };

    // Updates the state with new assignment details coming from the Dialog
    // Note: The API call is now handled in AssignmentDialog, this just refreshes the list
    const handleAssignmentSave = async (id, assignmentData) => {
        try {
            setIsRefreshing(true);

            if (selectedExam && selectedSubject) {
                const apiData = await getAdminQuestionsList(selectedExam, selectedSubject);
                const mappedQuestions = Array.isArray(apiData) ? apiData.map(mapAdminQuestion) : [];
                setQuestions(mappedQuestions);
            }

            toast.current?.show({
                severity: 'success',
                summary: 'Assigned',
                detail: 'Experts assigned successfully',
            });
        } catch (error) {
            console.error('Error refreshing questions after assignment:', error);
            toast.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: error.message || 'Failed to refresh questions list. Please refresh the page.',
            });
        } finally {
            setIsRefreshing(false);
        }
    };
    const idTemplate = (rowData) => <span className="q-no">{rowData.setANo}</span>;

    const questionTemplate = (rowData) => <QuestionCell text={rowData.text} />;

    const keyAnswerTemplate = (rowData) => (
        <span className="answer-pill">{rowData.keyAnswer || '-'}</span>
    );

    const recommendedTemplate = (rowData) => {
        const value = rowData.recommendedOption;

        if (!value) {
            return <span className="answer-pill alt">-</span>;
        }

        if (value === 'AMBIGUOUS') {
            return (
                <div className="recommendation-cell-wrapper">
                    <span className="answer-pill alt status-badge" title="AMBIGUOUS">
                        AMBIGUOUS
                    </span>
                    <Button icon="pi pi-eye" className="p-button-text p-button-rounded p-button-sm btn-edit-recommendation" onClick={() => handleAssignClick(rowData)} />
                </div>
            );
        }

        return (
            <span className="answer-pill alt" title={value}>
                {value}
            </span>
        );
    };

    const resourceTemplate = (rowData, type) => {
        if (type === 'expert') {
            const experts = rowData.expert;

            return Array.isArray(experts) && experts.length > 0 ? (
                <div className="resource-cell">
                    <span>{experts.join(', ')}</span>
                </div>
            ) : (
                <span className="resource-empty">-</span>
            );
        }

        if (type === 'approver') {
            const approvers = rowData.approver;

            return Array.isArray(approvers) && approvers.length > 0 ? (
                <div className="resource-cell">
                    <span>{approvers.join(', ')}</span>
                </div>
            ) : (
                <span className="resource-empty">-</span>
            );
        }

        return <span className="resource-empty">-</span>;
    };

    const totalContestsTemplate = (rowData) => {
        const count = rowData.totalContestsSubmitted ?? 0;
        return (
            <div className="contests-count-cell">
                <span className="count-badge">{count}</span>
            </div>
        );
    };

    // Renders the ActionCell component for row-specific interactions
    const actionTemplate = (rowData) => {
        return <ActionCell rowData={rowData} onAssign={handleAssignClick} />;
    };

    // If no exam/subject is selected (e.g. direct URL access or first visit),
    // send the user back to the selection page instead of showing a blurred shell.
    if (!selectedExam || !selectedSubject) {
        return <Navigate to="/admin" replace />;
    }

    const isLoadingQuestions =
        fetchStatus === 'loading' ||
        (fetchStatus === 'idle' && !!selectedExam && !!selectedSubject);

    if (isLoadingQuestions) {
        return (
            <div className="dashboard-container">
                <Toast ref={toast} />
                <FullPageSpinner />
            </div>
        );
    }
    const hasNoData = questions.length === 0 && selectedExam && selectedSubject;

    return (
        <div className="dashboard-container">
            <Toast ref={toast} />

            {/* Header Section */}
            <div className="dashboard-header">
                <div className="header-left-group">
                    <div className="exam-info-card">
                        <div className="info-item">
                            <span className="label">Exam</span>
                            <span className="value">{selectedExam || 'Not selected'}</span>
                        </div>
                        <div className="info-item subject">
                            <span className="label">Subject</span>
                            <span className="value">{selectedSubject || 'Not selected'}</span>
                        </div>
                        <div className="info-item subject">
                            <span className="label">Series</span>
                            <span className="value">A</span>
                        </div>
                    </div>
                </div>

                <div className="header-right-group">
                    <Button
                        icon="pi pi-home"
                        className="p-button-text btn-icon"
                        onClick={() => {
                            homeTooltip.hide();
                            navigate('/admin/');
                        }}
                        onMouseEnter={homeTooltip.show}
                        onMouseLeave={homeTooltip.hide}
                        label='Home'
                    />
                    <Button
                        icon="pi pi-sitemap"
                        className="p-button-text btn-icon"
                        onClick={() => {
                            mappingTooltip.hide();
                            navigate('/admin/mapping');
                        }}
                        onMouseEnter={mappingTooltip.show}
                        onMouseLeave={mappingTooltip.hide}
                        label='Mapping'
                    />
                    <Button
                        icon="pi pi-print"
                        className="p-button-text btn-icon"
                        onClick={handlePrint}
                        disabled={printData.length === 0}
                        label="Print"
                    />
                </div>
            </div>

            {/* Upload Section using Reusable Component */}
            <div className={`upload-bar ${!selectedExam || !selectedSubject ? 'blurred' : ''}`}>

                {/* Experts Upload Card */}
                <div className="upload-card">
                    <div className="upload-info">
                        <div className="upload-title">Upload Experts List</div>
                        <div className="upload-sub">Upload Excel for experts master list.</div>
                    </div>
                    <div className="upload-actions">
                        <BulkUploadDialog
                            label="Upload Excel"
                            title="Experts"
                            apiFunction={bulkCreateExpert}
                            toastRef={toast}
                        />
                    </div>
                </div>

                {/* Approvers Upload Card */}
                <div className="upload-card">
                    <div className="upload-info">
                        <div className="upload-title">Upload Approvers List</div>
                        <div className="upload-sub">Upload Excel for approvers master list.</div>
                    </div>
                    <div className="upload-actions">
                        <BulkUploadDialog
                            label="Upload Excel"
                            title="Approvers"
                            apiFunction={bulkCreateApprover}
                            toastRef={toast}
                        />
                    </div>
                </div>

                {/* Bulk Assign Card */}
                <div className="upload-card bulk-assign-card">
                    <div className="upload-info">
                        <div className="upload-title">Bulk Assign</div>
                        <div className="upload-sub">
                            {selectedRows.length > 0 ? `${selectedRows.length} question(s) selected` : 'Select questions to assign'}
                        </div>
                    </div>
                    <div className="upload-actions">
                        <Button
                            label="Bulk Assign"
                            icon="pi pi-users"
                            className="p-button-sm"
                            onClick={() => setBulkDialogVisible(true)}
                            disabled={selectedRows.length === 0}
                        />
                    </div>
                </div>
            </div>

            <div className="table-card">
                {hasNoData ? (
                    <div
                        className="admin-empty-state"
                        style={{
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'center',
                            minHeight: '200px',
                        }}
                    >
                        <span className="p-text-secondary">No data found</span>
                    </div>
                ) : (
                    <DataTable
                        value={questions}
                        className="question-table"
                        stripedRows
                        paginator
                        removableSort
                        sortField={sortField}
                        sortOrder={sortOrder}
                        onSort={(e) => {
                            setSortField(e.sortField);
                            setSortOrder(e.sortOrder);
                        }}
                        selection={selectedRows}
                        onSelectionChange={(e) => setSelectedRows(e.value)}
                        dataKey="masterQnCode"
                        rows={25}
                        rowsPerPageOptions={[25, 50, 100, 150]}
                        paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown"
                        size="small"
                        showGridlines
                        scrollable
                        scrollHeight="flex"
                        emptyMessage="No data found"
                    >
                        <Column selectionMode="multiple" headerStyle={{ width: '3rem' }} className="col-select" />
                        <Column field="id" header="Q. No." body={idTemplate} className="col-id" style={{ width: '4%' }} />
                        <Column header="Question" body={questionTemplate} className="col-text" style={{ width: '40%', minWidth: '300px' }}/>
                        <Column header="Provisional Key" body={keyAnswerTemplate} className="col-answer" style={{ width: '7%' }} />
                        <Column field="recommendedOption" header="Recommendation" body={recommendedTemplate} className="col-recommendation" style={{ width: '7%' }} />
                        <Column header="Assigned Expert" body={(row) => resourceTemplate(row, 'expert')} className="col-resource" style={{ width: '15%' }} />
                        <Column header="Assigned Approver" body={(row) => resourceTemplate(row, 'approver')} className="col-resource" style={{ width: '10%' }} />
                        <Column field="totalContestsSubmitted" header="Representation count" body={totalContestsTemplate} sortable className="col-contests" style={{ width: '8%' }} />
                        <Column header="Action" body={actionTemplate} className="col-action" style={{ width: '9%' }} />
                    </DataTable>
                )}
            </div>

            <AssignmentDialog
                visible={isDialogVisible}
                onHide={() => {
                    setDialogVisible(false);
                    if (selectedExam && selectedSubject) {
                        loadQuestions(selectedExam, selectedSubject);
                    }
                }}
                data={selectedQuestion}
                onSave={handleAssignmentSave}
                subjectCode={selectedSubjectCode}
            />

            <BulkAssignmentDialog
                visible={isBulkDialogVisible}
                onHide={() => setBulkDialogVisible(false)}
                selectedQuestions={selectedRows}
                subjectCode={selectedSubjectCode}
                onSaved={async () => {
                    setSelectedRows([]);
                    if (selectedExam && selectedSubject) {
                        await loadQuestions();
                    }
                }}
            />

            <PrintView
                ref={printRef}
                data={printData}
                examName={selectedExam}
                subjectName={selectedSubject}
            />
        </div>
    );
};

export default AdminDashboard;