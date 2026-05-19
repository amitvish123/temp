import React, { useState, useEffect, useRef, useMemo, useCallback } from 'react';
import { useAtom, useAtomValue, useSetAtom } from 'jotai';
import { useNavigate, Navigate } from 'react-router-dom';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';
import { ProgressBar } from 'primereact/progressbar';
import { OverlayPanel } from 'primereact/overlaypanel';

import { adminQuestionsListAtom, adminSelectedExamAtom, adminSelectedSubjectAtom, adminSelectedSubjectCodeAtom } from '@qpr/store/jotai/adminAtoms';
import { saveQuestionsMapping, getAdminQuestionsList, mapAdminQuestion, uploadProvisionalKey, uploadSeriesMapping } from '@qpr/utils/adminApi';
import { BulkUploadDialog } from '@/common/components/ConfirmDialog/BulkUploadDialog';
import { FullPageSpinner } from '@/common/components/FullPageSpinner';
import ConfirmDialog from '@/common/components/ConfirmDialog';
import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';
import '../styles/SetMapping.scss';

const SetMapping = () => {
    const navigate = useNavigate();
    const toast = useRef(null);
    const op = useRef(null); // Reference for the single OverlayPanel

    const homeTooltip = useTooltipTrigger('Home', {
        position: 'bottom',
        offset: 22
    });
    const dashboardTooltip = useTooltipTrigger('Dashboard', {
        position: 'bottom',
        offset: 22
    });

    // --- STORE ---
    const questions = useAtomValue(adminQuestionsListAtom);
    const setQuestionsAtom = useSetAtom(adminQuestionsListAtom);

    // --- STATE ---
    const [gridData, setGridData] = useState([]);
    const [showConfirm, setShowConfirm] = useState(false);
    const [errors, setErrors] = useState({});
    const [isSaving, setIsSaving] = useState(false);
    const [fetchStatus, setFetchStatus] = useState('idle'); // 'idle' | 'loading' | 'success' | 'empty' | 'error'
    const [fetchError, setFetchError] = useState('');
    const [isLoading, setIsLoading] = useState(false);

    // --- Shared selection (read-only here, set on landing page) ---
    const [selectedExam] = useAtom(adminSelectedExamAtom);
    const [selectedSubject] = useAtom(adminSelectedSubjectAtom);
    const [selectedSubjectCode] = useAtom(adminSelectedSubjectCodeAtom);

    console.log(selectedSubjectCode);

    // Track which cell is currently being edited to populate the overlay correctly
    const [activeCell, setActiveCell] = useState({ id: null, field: null, currentVal: null });

    const loadQuestions = useCallback(async () => {
        if (!selectedExam || !selectedSubject) {
            setQuestionsAtom([]);
            setFetchError('');
            setFetchStatus('empty');
            toast.current?.show({
                severity: 'warn',
                summary: 'Selection Required',
                detail: 'Please select exam and subject on the Exam & Subject selection page.',
            });
            return;
        }

        setFetchStatus('loading');
        setFetchError('');

        try {
            const apiData = await getAdminQuestionsList(selectedExam, selectedSubject);
            const mappedQuestions = (Array.isArray(apiData) ? apiData : []).map(mapAdminQuestion);
            setQuestionsAtom(mappedQuestions);
            setFetchStatus(mappedQuestions.length > 0 ? 'success' : 'empty');
        } catch (error) {
            console.error('Error loading questions for Set Mapping:', error);
            const message = error?.message || 'Failed to load questions. Please try again.';
            setQuestionsAtom([]);
            setFetchError(message);
            setFetchStatus('error');
            toast.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: message,
            });
        }
    }, [selectedExam, selectedSubject, setQuestionsAtom]);

    // --- FETCH QUESTIONS WHEN SELECTION CHANGES OR ON LOAD ---
    useEffect(() => {
        loadQuestions();
    }, [loadQuestions]);

    // --- INITIALIZATION FROM ADMIN QUESTIONS LIST ---
    useEffect(() => {
        if (!questions || questions.length === 0) {
            setGridData([]);
            return;
        }

        const mapped = questions.map((q, idx) => ({
            id: q.id ?? idx + 1,
            masterQnCode: q.masterQnCode,
            qA: q.setANo != null ? q.setANo : idx + 1, // Series A number
            ans: q.keyAnswer || '',
            qB: q.setBNo != null ? String(q.setBNo) : '',
            qC: q.setCNo != null ? String(q.setCNo) : '',
            qD: q.setDNo != null ? String(q.setDNo) : '',
            questionText: q.questionText || q.text || '',
            subjectName: q.subjectName || '',
            examName: q.examName || '',
            examYear: q.examYear || '',
        }));

        setGridData(mapped);
    }, [questions]);

    // --- SPLIT VIEW HELPERS ---
    const partSize = Math.ceil(gridData.length / 3);
    const part1 = gridData.slice(0, partSize);
    const part2 = gridData.slice(partSize, partSize * 2);
    const part3 = gridData.slice(partSize * 2);

    // --- PROGRESS ---
    const progress = useMemo(() => {
        if (gridData.length === 0) return 0;
        let filledCount = 0;
        gridData.forEach(row => {
            if (row.qB) filledCount++;
            if (row.qC) filledCount++;
            if (row.qD) filledCount++;
        });
        return Math.floor((filledCount / (gridData.length * 3)) * 100);
    }, [gridData]);

    // --- VALIDATION (Duplicate Check Only) ---
    const validateColumn = (field, currentData) => {
        const newErrors = { ...errors };

        // Skip validation for answer field - answers can be duplicated (A, B, C, D, or empty)
        if (field === 'ans') {
            // Clear any existing errors for answer field
            currentData.forEach(row => {
                delete newErrors[`${row.id}-ans`];
            });
            setErrors(newErrors);
            return;
        }

        // 1. Clear existing errors for this specific column
        currentData.forEach(row => {
            delete newErrors[`${row.id}-${field}`];
        });

        // 2. Map values to track duplicates
        const valueMap = {};
        currentData.forEach(row => {
            const val = row[field];
            if (!val) return; // Skip empty cells
            if (!valueMap[val]) valueMap[val] = [];
            valueMap[val].push(row.id);
        });

        // 3. Mark duplicates
        Object.keys(valueMap).forEach(val => {
            if (valueMap[val].length > 1) {
                // Duplicate found! Mark all rows sharing this value
                valueMap[val].forEach(id => {
                    newErrors[`${id}-${field}`] = 'Duplicate';
                });
            }
        });

        setErrors(newErrors);
    };

    // --- INTERACTION HANDLERS ---

    // 1. Handle clicking a cell to open the picker
    const onCellClick = (e, rowData, field) => {
        // Set state for the popup to know what we are editing
        setActiveCell({
            id: rowData.id,
            qA: rowData.qA,
            field: field,
            currentVal: rowData[field]
        });
        // Toggle the overlay at the click target
        op.current.toggle(e);
    };

    // 2. Handle selecting a number from the grid
    const onNumberSelect = (num) => {
        const { id, field } = activeCell;
        const newVal = num.toString();

        // Update Grid Data
        const nextGridData = gridData.map(row => {
            if (row.id === id) return { ...row, [field]: newVal };
            return row;
        });

        setGridData(nextGridData);
        validateColumn(field, nextGridData);
        op.current.hide(); // Close popup
    };

    // 3. Handle clearing a cell
    const onClearCell = () => {
        const { id, field } = activeCell;
        const nextGridData = gridData.map(row => {
            if (row.id === id) return { ...row, [field]: '' };
            return row;
        });
        setGridData(nextGridData);
        validateColumn(field, nextGridData);
        op.current.hide();
    };

    // --- HELPER: Get available numbers for the dropdown ---
    const getAvailableNumbers = () => {
        if (!activeCell.field) return [];

        // Get all values currently used in this column
        const usedValues = new Set(
            gridData
                .filter(row => row.id !== activeCell.id) // Ignore current cell (allow keeping own value)
                .map(row => row[activeCell.field])
                .filter(val => val !== '')
        );

        // Generate 1-100, filtering out used ones
        const options = [];
        const maxNumber = gridData.length || 100;
        for (let i = 1; i <= maxNumber; i++) {
            const strVal = i.toString();
            // Only add if not used
            if (!usedValues.has(strVal)) {
                options.push(strVal);
            }
        }
        return options;
    };

    const handleSubmit = () => {
        if (fetchStatus !== 'success' || !gridData || gridData.length === 0) {
            toast.current?.show({
                severity: 'warn',
                summary: 'Nothing to save',
                detail: 'There are no questions available to map.',
            });
            return;
        }

        // Filter out any errors related to answer field (ans) - those are allowed
        const relevantErrors = Object.keys(errors).filter(key => !key.endsWith('-ans'));

        if (relevantErrors.length > 0) {
            toast.current.show({ severity: 'error', summary: 'Validation Error', detail: 'Please resolve highlighted duplicate entries in set mappings.' });
            return;
        }
        setShowConfirm(true);
    };

    // Handle actual save to API
    const handleConfirmSave = async () => {
        if (!questions || questions.length === 0) {
            toast.current.show({ severity: 'error', summary: 'Error', detail: 'No questions data available.' });
            return;
        }

        if (!selectedExam) {
            toast.current.show({ severity: 'error', summary: 'Error', detail: 'Exam identifier is missing.' });
            return;
        }

        // Get examName and examYear from first question (all should have same exam)
        const firstQuestion = questions[0];
        const examName = firstQuestion.examName || '';
        const examYear = firstQuestion.examYear || null;

        if (!examName || !examYear) {
            toast.current.show({ severity: 'error', summary: 'Error', detail: 'Exam information is missing.' });
            return;
        }

        // Map gridData to API format
        const questionsPayload = gridData.map((row) => ({
            setANo: row.qA != null ? parseInt(row.qA, 10) : null,
            setBNo: row.qB ? parseInt(row.qB, 10) : null,
            setCNo: row.qC ? parseInt(row.qC, 10) : null,
            setDNo: row.qD ? parseInt(row.qD, 10) : null,
            keyAnswer: row.ans || '',
        }));

        try {
            setIsSaving(true);
            await saveQuestionsMapping({
                examIdentifier: selectedExam,
                examName,
                examYear,
                subject: selectedSubject,
                subjectCode: selectedSubjectCode,
                questions: questionsPayload,
            });

            // Refresh the questions list before navigating to avoid flash
            try {
                if (selectedExam && selectedSubject) {
                    const apiData = await getAdminQuestionsList(selectedExam, selectedSubject);

                    // Map API response to component format (shared helper)
                    const mappedQuestions = apiData.map(mapAdminQuestion);

                    // Update the atom with fresh data
                    setQuestionsAtom(mappedQuestions);
                }
            } catch (refreshError) {
                console.error('Error refreshing questions after save:', refreshError);
                // Don't block navigation if refresh fails
            }

            toast.current.show({ severity: 'success', summary: 'Success', detail: 'Mapping saved successfully!' });
            setShowConfirm(false);
        } catch (error) {
            console.error('Error saving mapping:', error);
            toast.current.show({
                severity: 'error',
                summary: 'Save Failed',
                detail: error.message || 'Failed to save mapping. Please try again.'
            });
        } finally {
            setIsSaving(false);
        }
    };

    // --- RENDERERS ---

    // The "Input" is now just a clickable div
    const cellTemplate = (rowData, options) => {
        const field = options.field;
        const cellKey = `${rowData.id}-${field}`;
        // Don't show errors for answer field - answers can be duplicated or empty
        const hasError = field !== 'ans' && !!errors[cellKey];
        const value = rowData[field];

        return (
            <div
                className={`compact-cell interactive ${hasError ? 'error' : ''} ${value ? 'has-value' : ''}`}
                onClick={(e) => onCellClick(e, rowData, field)}
            >
                {value || '-'}
            </div>
        );
    };

    const referenceTemplate = (rowData) => (
        <div className="ref-cell">
            <span className="val">{rowData.qA}</span>
        </div>
    );

    const renderTable = (data) => (
        <DataTable
            value={data}
            scrollable
            scrollHeight="100%"
            className="compact-mapping-table"
            stripedRows
            showGridlines
            size="small"
            emptyMessage={null} // Hide default "No records" text
        >
            <Column field="qA" header="Series A" body={referenceTemplate} className="col-frozen-ref" />

            {/* CHANGED: Use 'cellTemplate' to make it interactive */}
            <Column
                field="ans"
                header="Ans"
                body={cellTemplate}
            />

            <Column field="qB" header="Series B" body={cellTemplate} />
            <Column field="qC" header="Series C" body={cellTemplate} />
            <Column field="qD" header="Series D" body={cellTemplate} />
        </DataTable>
    );

    // If no exam/subject is selected (e.g. direct URL access or first visit),
    // send the user back to the selection page instead of showing a blurred shell.
    if (!selectedExam || !selectedSubject) {
        return <Navigate to="/admin" replace />;
    }

    const isLoadingQuestions = fetchStatus === 'loading';
    const isError = fetchStatus === 'error';
    const isEmpty = fetchStatus === 'empty';
    const hasGridData = gridData.length > 0;

    if (isLoadingQuestions) {
        return (
            <div className="mapping-container">
                <Toast ref={toast} />
                <FullPageSpinner />
            </div>
        );
    }

    return (
        <div className="mapping-container">
            <Toast ref={toast} />

            {/* --- HEADER --- */}
            <div className="mapping-header">
                {/* LEFT: Read-only selection summary */}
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
                    </div>
                </div>

                {/* RIGHT: Dashboard Button */}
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
                        icon="pi pi-th-large"
                        className="p-button-text btn-icon"
                        onClick={() => {
                            dashboardTooltip.hide();
                            navigate('/admin/dashboard');
                        }}
                        onMouseEnter={dashboardTooltip.show}
                        onMouseLeave={dashboardTooltip.hide}
                        label='Dashboard'
                    />
                </div>
            </div>

            {/* --- UPLOADS --- */}
            <div className="mapping-upload-bar">

                {/* Series Mapping Card */}
                <div className="upload-card">
                    <div className="upload-info">
                        <div className="upload-title">Series Mapping</div>
                        <div className="upload-sub">Upload Excel for Series A/B/C/D mapping.</div>
                    </div>
                    <div className="upload-actions">
                        <BulkUploadDialog
                            label="Upload Excel"
                            title="Series Mapping"
                            // Pass a wrapper function because your API needs extra params
                            apiFunction={(file) => uploadSeriesMapping(selectedExam, selectedSubjectCode, file)}
                            toastRef={toast}
                            onSuccess={loadQuestions} // Refresh grid after upload
                        />
                    </div>
                </div>

                {/* Provisional Answer Key Card */}
                <div className="upload-card">
                    <div className="upload-info">
                        <div className="upload-title">Provisional Answer Key</div>
                        <div className="upload-sub">Upload Excel with provisional answers.</div>
                    </div>
                    <div className="upload-actions">
                        <BulkUploadDialog
                            label="Upload Excel"
                            title="Provisional Answer Key"
                            apiFunction={(file) => uploadProvisionalKey(selectedExam, selectedSubjectCode, file)}
                            toastRef={toast}
                            onSuccess={loadQuestions} // Refresh grid after upload
                        />
                    </div>
                </div>
            </div>

            {/* --- SPLIT VIEW / STATES --- */}
            {isError ? (
                <div className="split-view-wrapper" style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', minHeight: '200px' }}>
                    <div className="empty-state text-center">
                        <span className="p-text-secondary">{fetchError || 'Failed to load data.'}</span>
                        <div style={{ marginTop: '1rem' }}>
                            <Button label="Retry" icon="pi pi-refresh" onClick={loadQuestions} />
                        </div>
                    </div>
                </div>
            ) : isEmpty ? (
                <div className="split-view-wrapper" style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', minHeight: '200px' }}>
                    <span className="p-text-secondary">No data found</span>
                </div>
            ) : (
                <div className="split-view-wrapper">
                    <div className="table-pane">
                        <div className="pane-label">Q. 1 - {part1[part1.length - 1]?.qA}</div>
                        {renderTable(part1)}
                    </div>
                    {/* <div className="vertical-split-line"></div> */}
                    <div className="table-pane">
                        <div className="pane-label">Q. {part2[0]?.qA} - {part2[part2.length - 1]?.qA}</div>
                        {renderTable(part2)}
                    </div>
                    {/* <div className="vertical-split-line"></div> */}
                    <div className="table-pane">
                        <div className="pane-label">Q. {part3[0]?.qA} - {part3[part3.length - 1]?.qA}</div>
                        {renderTable(part3)}
                    </div>
                </div>
            )}

            {/* --- FOOTER --- */}
            <div className="mapping-footer">
                <div className="footer-note">* Resolve duplicate entries before saving.</div>
                <div className="footer-progress">
                    <div className="footer-progress-labels">
                        <span>Progress</span>
                        <span>{progress}%</span>
                    </div>
                    <ProgressBar
                        value={progress}
                        showValue={false}
                        className="footer-progress-bar"
                        color="var(--primary-color)"
                    />
                </div>
                <div className="footer-actions">
                    <Button label="Cancel" className="btn-cancel" onClick={() => navigate(-1)} />
                    <Button
                        label="Save"
                        icon="pi pi-check"
                        className="btn-save"
                        onClick={handleSubmit}
                        loading={isSaving}
                        disabled={!hasGridData || isError || isEmpty}
                    />
                </div>
            </div>

            {/* --- OVERLAY PANEL --- */}
            <OverlayPanel ref={op} className="number-picker-overlay" showCloseIcon={false} dismissable>
                <div className="picker-header">
                    <span className="picker-title">
                        {activeCell.field === 'ans' ? `Select Answer (Q.${activeCell.qA})` : `Assign to Q.${activeCell.qA}`}
                    </span>
                    <Button label="Clear" className="btn-clear-selection" onClick={onClearCell} />
                </div>

                <div className="number-grid">
                    {/* CHANGED: Logic to toggle between Options (A-D) and Numbers */}
                    {(activeCell.field === 'ans' ? ['A', 'B', 'C', 'D', 'X'] : getAvailableNumbers()).map((opt) => {
                        const isSelected = gridData.find(r => r.id === activeCell.id)?.[activeCell.field] === opt;
                        return (
                            <div
                                key={opt}
                                className={`num-item ${isSelected ? 'selected' : ''}`}
                                onClick={() => onNumberSelect(opt)} // Reusing existing handler
                            >
                                {opt}
                            </div>
                        );
                    })}
                </div>
            </OverlayPanel>

            {/* --- CONFIRM DIALOG --- */}
            <ConfirmDialog
                visible={showConfirm}
                onHide={() => !isSaving && setShowConfirm(false)}
                title="Confirm Mapping Submission"
                message={`You are about to finalize mapping for ${gridData.length} questions.`}
                notes={[
                    'This will save all questions (mapped and unmapped)',
                    'Changes will be forwarded to the expert'
                ]}
                cancelLabel="Cancel"
                confirmLabel="Submit Mapping"
                onConfirm={handleConfirmSave}
                loading={isSaving}
            />
        </div>
    );
};

export default SetMapping;