import React, { useRef, useState, useCallback, useMemo } from 'react';
import { useLocation } from 'react-router-dom';
import { Button } from 'primereact/button';
import { InputText } from 'primereact/inputtext';
import { Toast } from 'primereact/toast';

import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';
import ConfirmDialog from '@/common/components/ConfirmDialog';
import { exportSuperAdminExam, flushExportData, getExportProgress, checkExportFileExists, buildExportFileName } from '@/modules/qpr/utils/superAdminApi';
import { dateTemplate, windowTemplate } from '../utils/superAdminDataMapper';

import { useSuperAdminData } from '../hooks/useSuperAdminData';
import { useExamForm } from '../hooks/useExamForm';
import { useSubjectForm } from '../hooks/useSubjectForm';
import { useImportDialog } from '../hooks/useImportDialog';
import { useExportImportMode } from '../hooks/useExportImportMode';
import { useDeleteConfirmations } from '../hooks/useDeleteConfirmations';
import { useProgressPoll } from '../hooks/useProgressPoll';

import ConsoleCardTable from '../components/ConsoleCardTable';
import ExamDialog from '../components/ExamDialog';
import SubjectDialog from '../components/SubjectDialog';
import ImportExamDialog from '../components/ImportExamDialog';
import ExportProgressDialog from '../components/ExportProgressDialog';
import ExportExamDialog from '../components/ExportExamDialog';
import AdminAssignmentPage from './AdminAssignmentPage';
import UserManagementPage from './UserManagementPage';
import ContestDetailsPage from './ContestDetailsPage';

import '../styles/SuperAdminConsole.scss';

const TAB_EXAM_DETAILS = 'exam-details';
const TAB_ADMIN_ASSIGNMENTS = 'admin-assignments';
const TAB_USER_MANAGEMENT = 'user-management';
const TAB_CONTEST_DETAILS = 'contest-details';

// Shared percentage widths for key columns (keep layout responsive)
const SR_NO_WIDTH_PCT   = '6%';
const ACTION_WIDTH_PCT  = '8%';
const EXPORT_WIDTH_PCT  = '5%';

const SuperAdminConsole = () => {
    const location = useLocation();
    const toastRef = useRef(null);
    const [activeTab, setActiveTab] = useState(
        location.state?.tab === 'contest-details' ? TAB_CONTEST_DETAILS : TAB_EXAM_DETAILS
    );

    const {
        exams,
        subjects,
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
    } = useSuperAdminData(toastRef);

    const {
        examDialogVisible,
        setExamDialogVisible,
        examForm: examFormState,
        editingExamId,
        examErrors,
        examTouched,
        handleExamChange,
        handleExamBlur,
        openAddExam,
        openEditExam,
        saveExam,
        examSubmitLabel,
        isExamSubmitDisabled,
    } = useExamForm(toastRef, refreshExamsAndSubjects, subjects);

    const {
        subjectDialogVisible,
        setSubjectDialogVisible,
        subjectForm: subjectFormState,
        editingSubjectId,
        subjectErrors,
        subjectTouched,
        handleSubjectChange,
        handleSubjectBlur,
        openAddSubject,
        openEditSubject,
        saveSubject,
        subjectSubmitLabel,
        isSubjectSubmitDisabled,
        examIdentifierForDialog,
    } = useSubjectForm(
        toastRef,
        refreshExamsAndSubjects,
        exams,
        selectedExam,
        subjectsForSelectedExam,
        subjects
    );

    const [exportImportMode, setExportImportMode] = useExportImportMode();

    const {
        importDialogVisible,
        setImportDialogVisible,
        importForm,
        importErrors,
        importTouched,
        isImporting,
        uploadPercent,
        serverImportProgress,
        availableFiles,
        isFetchingFiles,
        openImportDialog,
        handleImportFormChange,
        handleImportFormBlur,
        handleImportSubmit,
    } = useImportDialog(toastRef, refreshExamsAndSubjects, exportImportMode);

    const {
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
    } = useDeleteConfirmations(
        toastRef,
        refreshExamsAndSubjects,
        selectedExam,
        setSelectedExam,
        exams,
        subjects
    );

    const [flushExportExam, setFlushExportExam] = useState(null); // specific exam or { _flushAll: true }
    const [isFlushingExport, setIsFlushingExport] = useState(false);

    const handleFlushExportData = useCallback(async () => {
        if (!flushExportExam) return;
        setIsFlushingExport(true);
        try {
            const isAll = flushExportExam._flushAll;
            const result = await flushExportData(
                isAll ? 'all' : flushExportExam.examIdentifier,
                isAll ? 0 : flushExportExam.examYear,
            );
            toastRef.current?.show({
                severity: 'success',
                summary: 'Data Diode Flushed',
                detail: result.message || 'Export file(s) deleted successfully.',
            });
            setFlushExportExam(null);
        } catch (error) {
            toastRef.current?.show({
                severity: 'error',
                summary: 'Flush Failed',
                detail: error?.message || 'Failed to flush export data.',
            });
        } finally {
            setIsFlushingExport(false);
        }
    }, [flushExportExam]);

    const editTooltip   = useTooltipTrigger('Edit',   { position: 'top' });
    const deleteTooltip = useTooltipTrigger('Delete', { position: 'top' });
    const exportTooltip = useTooltipTrigger('Export', { position: 'top' });

    const [exportDialogExam, setExportDialogExam] = useState(null);
    const [exportFromDate, setExportFromDate] = useState(null);
    const [exportToDate, setExportToDate] = useState(null);
    const [exportingExamId, setExportingExamId] = useState(null);
    const [exportingRow, setExportingRow] = useState(null);

    const exportProgressFetcher = useCallback(async () => {
        if (!exportingRow) return null;
        return getExportProgress(exportingRow.examIdentifier, exportingRow.examYear);
    }, [exportingRow]);

    const {
        progress: exportProgress,
        start: startExportPolling,
        reset: resetExportPolling,
    } = useProgressPoll(exportProgressFetcher, { intervalMs: 500 });

    const [overwriteConfirmVisible, setOverwriteConfirmVisible] = useState(false);
    const pendingExportRef = useRef(null);

    const formatDateParam = (date) => {
        if (!date) return null;
        const d = String(date.getDate()).padStart(2, '0');
        const m = String(date.getMonth() + 1).padStart(2, '0');
        const y = date.getFullYear();
        return `${d}-${m}-${y}`;
    };

    const doExport = useCallback(async (row, fromDate, toDate) => {
        setExportingExamId(row.id);
        setExportingRow(row);
        startExportPolling();
        try {
            await exportSuperAdminExam(row.examIdentifier, row.examYear, fromDate, toDate);
            toastRef.current?.show({ severity: 'success', summary: 'Export completed', detail: 'Export completed.' });
        } catch (error) {
            console.error('Export failed:', error);
            toastRef.current?.show({
                severity: 'error',
                summary: 'Export Failed',
                detail: error?.message || (error && String(error)) || 'Export failed',
            });
        } finally {
            setExportingExamId(null);
            setTimeout(() => { setExportingRow(null); resetExportPolling(); }, 1000);
        }
    }, [startExportPolling, resetExportPolling]);

    const handleConfirmExport = useCallback(async () => {
        if (!exportDialogExam) return;
        const row = exportDialogExam;
        const fromDate = formatDateParam(exportFromDate);
        const toDate = formatDateParam(exportToDate);
        setExportDialogExam(null);

        const fileName = buildExportFileName(row.examIdentifier, row.examYear, fromDate, toDate);
        try {
            const { exists } = await checkExportFileExists(fileName);
            if (exists) {
                pendingExportRef.current = () => doExport(row, fromDate, toDate);
                setOverwriteConfirmVisible(true);
                return;
            }
        } catch {
            // check failed — proceed without blocking
        }
        doExport(row, fromDate, toDate);
    }, [exportDialogExam, exportFromDate, exportToDate, doExport]);

    const flushTooltip = useTooltipTrigger('Flush Export', { position: 'top' });

    const flushExportBody = useCallback((row) => (
        <div className="action-cell">
            <Button
                icon="pi pi-eraser"
                className="p-button-text p-button-rounded p-button-plain action-btn-delete"
                onClick={() => { setFlushExportExam(row); flushTooltip.hide(); }}
                onMouseEnter={flushTooltip.show}
                onMouseLeave={flushTooltip.hide}
                aria-label="Flush export data"
            />
        </div>
    ), [flushTooltip]);

    const exportBody = useCallback((row) => {
        const isThisRowExporting = !!row._isExporting;
        const isAnyRowExporting = !!row._isAnyExporting;
        return (
            <div className="action-cell">
                <Button
                    icon="pi pi-download"
                    loading={isThisRowExporting}
                    className="p-button-text p-button-rounded p-button-plain action-btn-export"
                    onClick={() => { setExportDialogExam(row); exportTooltip.hide(); }}
                    onMouseEnter={exportTooltip.show}
                    onMouseLeave={exportTooltip.hide}
                    disabled={isAnyRowExporting && !isThisRowExporting}
                    aria-label="Export exam"
                    aria-busy={isThisRowExporting}
                />
            </div>
        );
    }, [setExportDialogExam, exportTooltip]);

    const examActionBody = useCallback((row) => (
        <div className="action-cell">
            <Button
                icon="pi pi-pencil"
                className="p-button-text p-button-rounded p-button-plain action-btn-edit"
                onClick={() => { openEditExam(row); editTooltip.hide(); }}
                onMouseEnter={editTooltip.show}
                onMouseLeave={editTooltip.hide}
                aria-label="Edit exam"
            />
            <Button
                icon="pi pi-trash"
                className="p-button-text p-button-rounded p-button-plain action-btn-delete"
                onClick={() => { openDeleteExamConfirm(row); deleteTooltip.hide(); }}
                onMouseEnter={deleteTooltip.show}
                onMouseLeave={deleteTooltip.hide}
                aria-label="Delete exam"
            />
        </div>
    ), [openEditExam, openDeleteExamConfirm, editTooltip, deleteTooltip]);

    const subjectActionBody = useCallback((row) => (
        <div className="action-cell">
            <Button
                icon="pi pi-pencil"
                className="p-button-text p-button-rounded p-button-plain action-btn-edit"
                onClick={() => { openEditSubject(row); editTooltip.hide(); }}
                onMouseEnter={editTooltip.show}
                onMouseLeave={editTooltip.hide}
                aria-label="Edit subject"
            />
            <Button
                icon="pi pi-trash"
                className="p-button-text p-button-rounded p-button-plain action-btn-delete"
                onClick={() => { openDeleteSubjectConfirm(row); deleteTooltip.hide(); }}
                onMouseEnter={deleteTooltip.show}
                onMouseLeave={deleteTooltip.hide}
                aria-label="Delete subject"
            />
        </div>
    ), [openEditSubject, openDeleteSubjectConfirm, editTooltip, deleteTooltip]);

    const examColumns = useMemo(
        () => [
            {
                field: 'srNo',
                header: 'Sr. No.',
                sortable: true,
                style: { width: SR_NO_WIDTH_PCT },
                className: 'col-sr-no',
            },
            {
                field: 'examName',
                header: 'Exam Name',
                sortable: true,
                style: { width: '25%' },
            },
            {
                field: 'examYear',
                header: 'Exam Year',
                sortable: true,
                style: { width: '9%' },
            },
            {
                field: 'examIdentifier',
                header: 'Exam Identifier',
                sortable: true,
                style: { width: '18%' },
            },
            {
                header: 'Exam Date',
                body: dateTemplate,
                sortable: true,
                style: { width: '10%' },
            },
            {
                header: 'Representation Window',
                body: windowTemplate,
                sortable: false,
                style: { width: '19%' },
            },
            {
                header: 'Export',
                body: exportBody,
                sortable: false,
                style: { width: EXPORT_WIDTH_PCT },
                className: 'col-action',
            },
            {
                header: 'Flush',
                body: flushExportBody,
                sortable: false,
                style: { width: EXPORT_WIDTH_PCT },
                className: 'col-action',
            },
            {
                header: 'Action',
                body: examActionBody,
                sortable: false,
                style: { width: ACTION_WIDTH_PCT },
                className: 'col-action',
            },
        ],
        [exportBody, flushExportBody, examActionBody]
    );

    const subjectColumns = useMemo(
        () => [
            {
                field: 'srNo',
                header: 'Sr. No.',
                sortable: true,
                style: { width: SR_NO_WIDTH_PCT },
                className: 'col-sr-no',
            },
            {
                field: 'subjectName',
                header: 'Subject Name',
                sortable: true,
                style: { width: '28%' },
            },
            {
                field: 'subjectCode',
                header: 'Subject Code',
                sortable: true,
                style: { width: '15%' },
            },
            {
                field: 'totalQuestions',
                header: 'Total Questions',
                sortable: true,
                style: { width: '13%' },
            },
            {
                field: 'minExperts',
                header: 'Min Experts',
                sortable: true,
                style: { width: '14%' },
            },
            {
                field: 'maxExperts',
                header: 'Max Experts',
                sortable: true,
                style: { width: '16%' },
            },
            {
                header: 'Action',
                body: subjectActionBody,
                sortable: false,
                style: { width: ACTION_WIDTH_PCT },
                className: 'col-action',
            },
        ],
        [subjectActionBody]
    );

    const selectedExamName = selectedExam?.examName || '';
    const hasExams = Array.isArray(filteredExams) && filteredExams.length > 0;

    // Inject the export-progress flag into rows so the DataTable re-renders
    // when exportingExamId changes (PrimeReact caches rows on `value` reference).
    const examRows = useMemo(() => {
        if (!hasExams) return [];
        return filteredExams.map((e) => ({
            ...e,
            _isExporting: exportingExamId === e.id,
            _isAnyExporting: exportingExamId !== null,
        }));
    }, [filteredExams, hasExams, exportingExamId]);
    const hasSubjectsForSelectedExam =
        selectedExam && Array.isArray(filteredSubjects) && filteredSubjects.length > 0;

    return (
        <div className="super-admin-console-wrapper">
            <Toast ref={toastRef} />
            <div className="super-admin-console">
                <div className="dashboard-header">
                    <h2 className="console-page-title">Super Admin Console</h2>
                </div>

                <nav className="console-tabs" aria-label="Console sections">
                    <button
                        type="button"
                        className={`console-tab ${activeTab === TAB_EXAM_DETAILS ? 'active' : ''}`}
                        onClick={() => setActiveTab(TAB_EXAM_DETAILS)}
                    >
                        Exam Details
                    </button>
                    <button
                        type="button"
                        className={`console-tab ${activeTab === TAB_ADMIN_ASSIGNMENTS ? 'active' : ''}`}
                        onClick={() => setActiveTab(TAB_ADMIN_ASSIGNMENTS)}
                    >
                        Admin Assignments
                    </button>
                    <button
                        type="button"
                        className={`console-tab ${activeTab === TAB_USER_MANAGEMENT ? 'active' : ''}`}
                        onClick={() => setActiveTab(TAB_USER_MANAGEMENT)}
                    >
                        User Management
                    </button>
                    <button
                        type="button"
                        className={`console-tab ${activeTab === TAB_CONTEST_DETAILS ? 'active' : ''}`}
                        onClick={() => setActiveTab(TAB_CONTEST_DETAILS)}
                    >
                        Representation Status
                    </button>
                </nav>

                <div className="console-body">
                    {activeTab === TAB_EXAM_DETAILS && (
                        <>
                            <ConsoleCardTable
                                cardClassName="exam-section"
                                tableClassName="exam-datatable"
                                title="Exam Details"
                                searchValue={examSearch}
                                onSearchChange={setExamSearch}
                                searchPlaceholder="Search by exam name, year or identifier"
                                toolbar={
                                    <>
                                            <Button
                                            label="Flush Diode Data"
                                            icon="pi pi-eraser"
                                            className="btn-import-exam"
                                            onClick={() => setFlushExportExam({ _flushAll: true })}
                                        />
                                        <Button
                                            label="Import Exam Data"
                                            icon="pi pi-upload"
                                            className="btn-import-exam"
                                            onClick={openImportDialog}
                                        />
                                        <Button
                                            label="Add Exam"
                                            icon="pi pi-plus"
                                            className="btn-add-exam"
                                            onClick={openAddExam}
                                        />
                                    </>
                                }
                                columns={examColumns}
                                value={examRows}
                                emptyContent={
                                    !hasExams ? (
                                        <div className="table-empty-state">
                                            <i className="pi pi-info-circle" />
                                            <p>No exams configured yet. Use \"Add Exam\" to create one.</p>
                                        </div>
                                    ) : undefined
                                }
                                onRowClick={(e) => setSelectedExam(e.data)}
                                rowClassName={(row) => (row.id === selectedExam?.id ? 'row-selected' : '')}
                            />

                            <ConsoleCardTable
                                cardClassName="subject-section"
                                tableClassName="subject-datatable"
                                title="Subject Configuration"
                                titleSuffix={selectedExamName ? `- ${selectedExamName}` : ''}
                                searchValue={subjectSearch}
                                onSearchChange={selectedExam ? setSubjectSearch : undefined}
                                searchPlaceholder="Search by subject name or code"
                                toolbar={
                                    selectedExam && (
                                        <Button
                                            label="Add Subject"
                                            icon="pi pi-plus"
                                            className="btn-add-subject"
                                            onClick={openAddSubject}
                                        />
                                    )
                                }
                                columns={subjectColumns}
                                value={hasSubjectsForSelectedExam ? filteredSubjects : []}
                                emptyContent={
                                    !selectedExam ? (
                                        <div className="subject-empty-state">
                                            <i className="pi pi-info-circle" />
                                            <p>Select an exam above to view and manage subjects.</p>
                                        </div>
                                    ) : !hasSubjectsForSelectedExam ? (
                                        <div className="table-empty-state">
                                            <i className="pi pi-info-circle" />
                                            <p>No subjects for this exam yet.</p>
                                        </div>
                                    ) : undefined
                                }
                            />
                        </>
                    )}

                    {activeTab === TAB_ADMIN_ASSIGNMENTS && (
                        <div className="console-tab-content admin-assignments-tab">
                            <AdminAssignmentPage embedded />
                        </div>
                    )}

                    {activeTab === TAB_USER_MANAGEMENT && (
                        <div className="console-tab-content user-management-tab">
                            <UserManagementPage embedded toastRef={toastRef} />
                        </div>
                    )}

                    {activeTab === TAB_CONTEST_DETAILS && (
                        <div className="console-tab-content contest-details-tab">
                            <ContestDetailsPage exams={exams} subjects={subjects} />
                        </div>
                    )}
                </div>
            </div>

            <ExamDialog
                visible={examDialogVisible}
                onHide={() => setExamDialogVisible(false)}
                isEdit={!!editingExamId}
                examForm={examFormState}
                examErrors={examErrors}
                examTouched={examTouched}
                onFieldChange={handleExamChange}
                onFieldBlur={handleExamBlur}
                onSave={saveExam}
                submitLabel={examSubmitLabel}
                isSubmitDisabled={isExamSubmitDisabled}
            />

            <ImportExamDialog
                visible={importDialogVisible}
                onHide={() => setImportDialogVisible(false)}
                importForm={importForm}
                importErrors={importErrors}
                importTouched={importTouched}
                isImporting={isImporting}
                uploadPercent={uploadPercent}
                serverProgress={serverImportProgress}
                availableFiles={availableFiles}
                isFetchingFiles={isFetchingFiles}
                onFieldChange={handleImportFormChange}
                onFieldBlur={handleImportFormBlur}
                onSubmit={handleImportSubmit}
                mode={exportImportMode}
                onModeChange={setExportImportMode}
            />

            <ExportExamDialog
                visible={!!exportDialogExam}
                onHide={() => { setExportDialogExam(null); setExportFromDate(null); setExportToDate(null); }}
                exam={exportDialogExam}
                mode={exportImportMode}
                onModeChange={setExportImportMode}
                fromDate={exportFromDate}
                toDate={exportToDate}
                onFromDateChange={setExportFromDate}
                onToDateChange={setExportToDate}
                onConfirm={handleConfirmExport}
                isExporting={false}
            />

            <ConfirmDialog
                visible={overwriteConfirmVisible}
                onHide={() => setOverwriteConfirmVisible(false)}
                title="File Already Exists"
                message="An export file with the same name already exists on the server and will be overwritten. Do you want to continue?"
                confirmLabel="Yes, Overwrite"
                cancelLabel="Cancel"
                variant="info"
                onConfirm={() => {
                    setOverwriteConfirmVisible(false);
                    pendingExportRef.current?.();
                    pendingExportRef.current = null;
                }}
                onCancel={() => {
                    setOverwriteConfirmVisible(false);
                    pendingExportRef.current = null;
                }}
            />

            <ExportProgressDialog
                visible={!!exportingRow}
                examLabel={exportingRow ? `${exportingRow.examIdentifier} ${exportingRow.examYear}` : ''}
                progress={exportProgress}
            />

            <SubjectDialog
                visible={subjectDialogVisible}
                onHide={() => setSubjectDialogVisible(false)}
                isEdit={!!editingSubjectId}
                subjectForm={subjectFormState}
                subjectErrors={subjectErrors}
                subjectTouched={subjectTouched}
                onFieldChange={handleSubjectChange}
                onFieldBlur={handleSubjectBlur}
                onSave={saveSubject}
                submitLabel={subjectSubmitLabel}
                isSubmitDisabled={isSubjectSubmitDisabled}
                examIdentifier={examIdentifierForDialog}
            />

            <ConfirmDialog
                visible={!!flushExportExam}
                onHide={() => { if (!isFlushingExport) setFlushExportExam(null); }}
                title="Flush Data Diode"
                message={
                    flushExportExam?._flushAll
                        ? 'Are you sure you want to delete all exported ZIP files from the data diode folder? This action cannot be undone.'
                        : flushExportExam
                            ? `Are you sure you want to delete the exported ZIP file for "${flushExportExam.examName}" (${flushExportExam.examIdentifier}, ${flushExportExam.examYear})? This action cannot be undone.`
                            : ''
                }
                notes={[
                    flushExportExam?._flushAll
                        ? 'All exported exam data files on the server will be permanently deleted.'
                        : 'The exported file on the server will be permanently deleted.',
                ]}
                cancelLabel="Cancel"
                confirmLabel="Flush"
                onConfirm={handleFlushExportData}
                loading={isFlushingExport}
            />

            <ConfirmDialog
                visible={!!examToDelete}
                onHide={() => { if (!isDeletingExam) { setExamToDelete(null); setFlushSecret(''); } }}
                title="Delete Exam"
                message={
                    examToDelete
                        ? `Are you sure you want to delete the exam "${examToDelete.examName}" (${examToDelete.examIdentifier})? This will also remove all associated subjects.`
                        : ''
                }
                notes={['This action cannot be undone.']}
                cancelLabel="Cancel"
                confirmLabel="Delete"
                onConfirm={handleConfirmDeleteExam}
                loading={isDeletingExam}
            >
                <div className="form-field" style={{ marginTop: '1rem' }}>
                    <label htmlFor="flushSecret" style={{ display: 'block', marginBottom: '0.4rem', fontWeight: 600 }}>
                        Flush Secret<span style={{ color: '#dc2626', marginLeft: '2px' }}>*</span>
                    </label>
                    <InputText
                        id="flushSecret"
                        type="password"
                        value={flushSecret}
                        onChange={(e) => setFlushSecret(e.target.value)}
                        placeholder="Enter flush secret"
                        style={{ width: '100%' }}
                        disabled={isDeletingExam}
                    />
                </div>
            </ConfirmDialog>

            <ConfirmDialog
                visible={!!subjectToDelete}
                onHide={() => !isDeletingSubject && setSubjectToDelete(null)}
                title="Delete Subject"
                message={
                    subjectToDelete
                        ? `Are you sure you want to delete the subject "${subjectToDelete.subjectName}"?`
                        : ''
                }
                notes={['This action cannot be undone.']}
                cancelLabel="Cancel"
                confirmLabel="Delete"
                onConfirm={handleConfirmDeleteSubject}
                loading={isDeletingSubject}
            />
        </div>
    );
};

export default SuperAdminConsole;
