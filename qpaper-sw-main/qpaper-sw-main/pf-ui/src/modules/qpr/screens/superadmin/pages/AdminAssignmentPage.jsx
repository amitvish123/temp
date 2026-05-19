import React, { useState, useEffect, useRef, useMemo, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { InputText } from 'primereact/inputtext';
import { Dropdown } from 'primereact/dropdown';
import { Toast } from 'primereact/toast';
import { FullPageSpinner } from '@/common/components/FullPageSpinner';
import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';
import { BulkUploadDialog } from '@/common/components/ConfirmDialog/BulkUploadDialog';
import '../styles/AdminAssignmentPage.scss';

// Import APIs
import {
    getSuperAdminExams,
    getBoardAdmins,
    assignAdminToExam,
    removeAdminFromExam,
    bulkCreateAdmin
} from '@/modules/qpr/utils/superAdminApi';

const userItemTemplate = (option) => {
    if (!option) return null;
    return (
        <div className="user-dropdown-item">
            <span className="user-name">
                {option.firstName} {option.lastName}
            </span>
            <small className="user-email">
                {option.email}
            </small>
        </div>
    );
};

// --- CELL COMPONENT ---
const AdminAssignmentCell = React.memo(({ rowData, adminList, onAssign, isListEnabled, isAdminsLoading }) => {
    const [selectedAdmin, setSelectedAdmin] = useState(rowData.assignedAdmin || null);
    const [isActionLoading, setIsActionLoading] = useState(false);

    useEffect(() => {
        setSelectedAdmin(rowData.assignedAdmin || null);
    }, [rowData.assignedAdmin]);

    const dropdownTooltip = useTooltipTrigger("No admins found. Please upload list first.", { position: 'top' });
    const confirmTooltip = useTooltipTrigger("Confirm Assignment", { position: 'top' });
    const deleteTooltip = useTooltipTrigger("Remove Assignment", { position: 'top' });

    const isDirty = selectedAdmin !== rowData.assignedAdmin;
    const isAssigned = !!rowData.assignedAdmin;
    const isDeleteMode = isAssigned && !isDirty;

    const handleAction = async () => {
        setIsActionLoading(true);
        try {
            if (isDeleteMode) {
                deleteTooltip.hide();
                await onAssign(rowData.examIdentifier, rowData.subjectName, null, rowData.assignedAdmin);
            } else {
                confirmTooltip.hide();
                await onAssign(rowData.examIdentifier, rowData.subjectName, selectedAdmin);
            }
        } finally {
            setIsActionLoading(false);
        }
    };

    return (
        <div className="assign-cell-wrapper">
            <div
                className="dropdown-wrapper"
                id={`tooltip-wrapper-${rowData.id}`}
                onMouseEnter={() => !isListEnabled && dropdownTooltip.show()}
                onMouseLeave={dropdownTooltip.hide}
            >
                <Dropdown
                    value={selectedAdmin}
                    options={adminList}
                    optionLabel="fullName"
                    itemTemplate={userItemTemplate}
                    optionValue="uuid"
                    onChange={(e) => setSelectedAdmin(e.value)}
                    placeholder={isListEnabled ? "Select Admin" : "Upload list first"}
                    disabled={!isListEnabled || isActionLoading}
                    loading={isAdminsLoading}
                    className="admin-dropdown"
                    appendTo="self"
                    filter
                    filterBy="fullName,email"
                />
            </div>

            <Button
                icon={isActionLoading ? "pi pi-spin pi-spinner" : (isDeleteMode ? "pi pi-trash" : "pi pi-check")}
                className={isDeleteMode ? "btn-delete-assignment" : "btn-confirm-assignment"}
                disabled={isActionLoading || !isListEnabled || (!isDeleteMode && (!selectedAdmin || !isDirty))}
                onClick={handleAction}
                onMouseEnter={isDeleteMode ? deleteTooltip.show : confirmTooltip.show}
                onMouseLeave={isDeleteMode ? deleteTooltip.hide : confirmTooltip.hide}
            />
        </div>
    );
});

// Format date for display: DD-MM-YYYY
const formatExamDate = (raw) => {
    if (!raw) return '-';
    if (typeof raw === 'string') {
        const [year, month, day] = raw.split('-');
        return `${day}-${month}-${year}`;
    }
    const d = new Date(raw);
    const day = String(d.getDate()).padStart(2, '0');
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const year = d.getFullYear();
    return `${day}-${month}-${year}`;
};

// --- MAIN PAGE COMPONENT ---
const AdminAssignmentPage = ({ embedded = false }) => {
    const navigate = useNavigate();
    const toastRef = useRef(null);
    const backTooltip = useTooltipTrigger('Back to Home', { position: 'bottom', offset: 16 });

    const [isInitialLoading, setIsInitialLoading] = useState(true);
    const [isAdminsLoading, setIsAdminsLoading] = useState(false);
    const [assignmentRows, setAssignmentRows] = useState([]);
    const [adminList, setAdminList] = useState([]);
    const [search, setSearch] = useState('');
    const [refreshKey, setRefreshKey] = useState(0);
    const [pageFirst, setPageFirst] = useState(0);
    const [pageRows, setPageRows] = useState(10);

    const fetchAdminList = useCallback(async () => {
        setIsAdminsLoading(true);
        try {
            const fetchedAdmins = await getBoardAdmins();
            const rawAdmins = Array.isArray(fetchedAdmins) ? fetchedAdmins : fetchedAdmins?.data || [];
            const mappedAdmins = rawAdmins.map(u => ({
                uuid: u.uuid,
                firstName: u.firstName || u.fullName || '',
                lastName: u.lastName || '',
                email: u.email || '',
                fullName: `${u.firstName || ''} ${u.lastName || ''}`.trim()
            }));
            setAdminList([...mappedAdmins]);
        } catch (error) {
            console.error("Failed to fetch admins", error);
        } finally {
            setIsAdminsLoading(false);
        }
    }, []);

    // Flattens exam × subject into one row per subject
    const flattenExamsToRows = useCallback((rawExams) => {
        const rows = [];
        let srNo = 1;
        rawExams.forEach((exam) => {
            const subjects = Array.isArray(exam.subjects) ? exam.subjects : [];
            subjects.forEach((subject) => {
                rows.push({
                    id: `${exam.id}-${subject.id}`,
                    srNo: srNo++,
                    examId: exam.id,
                    examName: exam.examName || '',
                    examIdentifier: exam.examIdentifier || '',
                    examYear: exam.examYear || '',
                    examDate: exam.examDate || null,
                    subjectId: subject.id,
                    subjectName: subject.name || '',
                    subjectCode: subject.subjectCode || '',
                    assignedAdmin: subject.assignedAdmin?.uuid || null,
                });
            });
        });
        return rows;
    }, []);

    useEffect(() => {
        const fetchInitialData = async () => {
            try {
                const [examResponse] = await Promise.all([
                    getSuperAdminExams(),
                    fetchAdminList()
                ]);

                const rawExams = Array.isArray(examResponse) ? examResponse : examResponse?.data || [];
                setAssignmentRows(flattenExamsToRows(rawExams));
            } catch (error) {
                toastRef.current?.show({ severity: 'error', summary: 'Error', detail: 'Failed to load exams.' });
            } finally {
                setIsInitialLoading(false);
            }
        };
        fetchInitialData();
    }, [fetchAdminList, flattenExamsToRows]);

    const filteredRows = useMemo(() => {
        const q = search.toLowerCase().trim();
        if (!q) return assignmentRows;
        return assignmentRows.filter(r =>
            r.examName.toLowerCase().includes(q) ||
            r.examIdentifier.toLowerCase().includes(q) ||
            r.subjectName.toLowerCase().includes(q)
        );
    }, [search, assignmentRows]);

    const handleAssignAdmin = async (examIdentifier, subjectName, newAdminUuid, currentAdminUuid = null) => {
        try {
            const isDelete = newAdminUuid === null;
            const response = isDelete
                ? await removeAdminFromExam(examIdentifier, subjectName, currentAdminUuid)
                : await assignAdminToExam(examIdentifier, subjectName, newAdminUuid);

            if (response && (response.success || response.status === 200 || response === true)) {
                setAssignmentRows(prev => prev.map(r =>
                    (r.examIdentifier === examIdentifier && r.subjectName === subjectName)
                        ? { ...r, assignedAdmin: newAdminUuid }
                        : r
                ));
                toastRef.current?.show({
                    severity: 'success',
                    summary: 'Success',
                    detail: isDelete ? 'Assignment removed successfully.' : 'Admin assigned successfully.'
                });
            } else {
                throw new Error(response?.message || 'Operation failed');
            }
        } catch (error) {
            toastRef.current?.show({ severity: 'error', summary: 'Error', detail: error.message || 'Action failed.' });
            throw error;
        }
    };

    const dateTemplate = (rowData) => formatExamDate(rowData.examDate);

    if (isInitialLoading) return <FullPageSpinner />;

    return (
        <div className={embedded ? 'dashboard-container dashboard-container--embedded' : 'dashboard-container'}>
            <Toast ref={toastRef} />

            {!embedded && (
                <div className="dashboard-header">
                    <div className="header-left-group">
                        <Button icon="pi pi-arrow-left" className="p-button-text btn-back" onClick={() => { navigate('/super-admin'); backTooltip.hide(); }}
                            onMouseEnter={backTooltip.show} onMouseLeave={backTooltip.hide} />
                        <div className="page-title-card"><span className="title-value">Subject Assignments</span></div>
                    </div>
                </div>
            )}

            <div className="upload-bar">
                <div className="upload-card">
                    <div className="upload-info">
                        <div className="upload-title">Upload Admin/Viewer List</div>
                        <div className="upload-sub">Update the master list of admins/viewers available for assignment.</div>
                    </div>
                    <div className="upload-actions">
                        <BulkUploadDialog
                            label="Upload Excel"
                            title="Admins/Viewers"
                            apiFunction={bulkCreateAdmin}
                            toastRef={toastRef}
                            onSuccess={async () => {
                                await fetchAdminList();
                                setRefreshKey(prev => prev + 1);
                            }}
                        />
                    </div>
                </div>
            </div>

            {/* Table Section */}
            <div className="table-card">
                <div className="table-header-toolbar">
                    <div className="toolbar-left">
                        <h3 className="table-title">Subject Assignments</h3>
                    </div>
                    <div className="toolbar-right">
                        <span className="p-input-icon-left custom-search">
                            <i className="pi pi-search" />
                            <InputText
                                value={search}
                                onChange={(e) => { setSearch(e.target.value); setPageFirst(0); }}
                                placeholder="Search by exam or subject..."
                            />
                        </span>
                    </div>
                </div>

                <DataTable value={filteredRows}
                    key={refreshKey}
                    dataKey="id"
                    className="clean-datatable"
                    stripedRows
                    emptyMessage="No subjects found."
                    scrollable
                    scrollHeight="flex"
                    sortMode="multiple"
                    removableSort
                    paginator
                    rows={pageRows}
                    first={pageFirst}
                    onPage={(e) => { setPageFirst(e.first); setPageRows(e.rows); }}
                    rowsPerPageOptions={[10, 50, 100]}
                    paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown">
                    <Column field="srNo" header="Sr. No." sortable style={{ width: '5%' }} />
                    <Column field="examName" header="Exam Name" sortable style={{ width: '20%' }} />
                    <Column field="examIdentifier" header="Identifier" sortable style={{ width: '12%' }} />
                    <Column field="examYear" header="Year" sortable style={{ width: '8%' }} />
                    <Column header="Exam Date" body={dateTemplate} sortable sortField="examDate" style={{ width: '11%' }} />
                    <Column field="subjectName" header="Subject Name" sortable style={{ width: '17%' }} />
                    <Column header="Assign Admin" style={{ width: '27%' }} body={(rowData) => (
                        <AdminAssignmentCell
                            rowData={rowData}
                            adminList={adminList}
                            onAssign={handleAssignAdmin}
                            isListEnabled={adminList.length > 0}
                            isAdminsLoading={isAdminsLoading}
                        />
                    )} />
                </DataTable>
            </div>
        </div>
    );
};

export default AdminAssignmentPage;
