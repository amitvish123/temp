import React, { useRef, useState } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';

import { FullPageSpinner } from '@/common/components/FullPageSpinner';
import { useApproverDashboard } from '@/modules/qpr/screens/approver/hooks/useApproverDashboard';
import { EmptyState } from '@/common/components/EmptyState/EmptyState';
import '../styles/ApproverDashboard.scss';

// --- Sub-Component for Action Button ---
const ActionCell = ({ rowData, onClick }) => {
    return (
        <Button
            label={rowData.actionLabel}
            icon={rowData.actionIcon}
            className={`action-btn ${rowData.actionBtnClass}`}
            outlined={rowData.isOutlined}
            onClick={() => onClick(rowData)}
        />
    );
};

const ApproverDashboard = () => {
    const toast = useRef(null);
    const [first, setFirst] = useState(0);
    const [rows, setRows] = useState(150);

    const {
        questions,
        isLoading,
        handleActionClick,
        totalAssigned,
        totalApproved,
        totalPending
    } = useApproverDashboard(toast);

    // --- TEMPLATES ---
    const idTemplate = (rowData) => <span className="q-no">{rowData.displayId}</span>;

    const questionTemplate = (rowData) => (
        <div className="question-text-cell">
            <span title={rowData.questionText}>{rowData.questionText}</span>
        </div>
    );

    const expertStatsTemplate = (rowData) => (
        <div className="stats-cell">
            <span className="stats-value">{rowData.expertReviewCount}</span>
            <span className="stats-label">Reviews</span>
        </div>
    );

    const contestStatsTemplate = (rowData) => (
        <div className="contest-badge">
            <span>{rowData.contestCount} Representations</span>
        </div>
    );

    const statusTemplate = (rowData) => (
        <div className={`status-badge ${rowData.statusClass}`}>
            <i className={`pi ${rowData.statusIcon}`}></i>
            <span>{rowData.statusLabel}</span>
        </div>
    );

    const actionTemplate = (rowData) => (
        <ActionCell rowData={rowData} onClick={handleActionClick} />
    );

    if (isLoading) return <FullPageSpinner />;

    return (
        <div className="dashboard-container">
            <Toast ref={toast} />

            {/* Header */}
            <div className="dashboard-header">
                <div className="header-left">
                    <h2>Approver Console</h2>
                    <span className="subtitle">Final Validation & Approval</span>
                </div>
                <div className="header-right">
                    <div className="exam-info-strip">
                        <div className="info-item">
                            <span className="label">Total Assigned</span>
                            <span className="value">{totalAssigned}</span>
                        </div>
                        <div className="info-divider" />
                        <div className="info-item">
                            <span className="label">Approved</span>
                            <span className="value approved">{totalApproved}</span>
                        </div>
                        <div className="info-divider" />
                        <div className="info-item">
                            <span className="label">Pending</span>
                            <span className="value pending">{totalPending}</span>
                        </div>
                    </div>
                </div>
            </div>

            {/* Table Card */}
            <div className="table-card">
                <DataTable
                    value={questions}
                    className="question-table"
                    stripedRows
                    removableSort
                    filterDisplay="menu"
                    paginator
                    rows={rows}
                    first={first}
                    onPage={(e) => { setFirst(e.first); setRows(e.rows); }}
                    rowsPerPageOptions={[10, 25, 50, 100, 150]}
                    paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown"
                    size="small"
                    showGridlines
                    scrollable
                    scrollHeight="flex"
                    tableStyle={{ minWidth: '820px' }}
                    emptyMessage={
                        <EmptyState
                            mainIcon="pi-shield"
                            decoIcons={['pi-check-circle', 'pi-file-edit', 'pi-star']}
                            title="All Caught Up!"
                            description="No questions are currently pending your approval. Check back later once experts complete their reviews."
                            chips={[
                                { icon: 'pi-clock', label: 'Awaiting Expert Reviews', type: 'info' },
                                { icon: 'pi-check', label: 'No Pending Actions', type: 'success' }
                            ]}
                        />
                    }
                >
                    <Column field="displayId" header="Q. No." body={idTemplate} className="col-id" filter filterPlaceholder="Search Q. No." style={{ width: '5%' }} />
                    <Column field="questionText" header="Question" body={questionTemplate} className="col-text" style={{ width: '41%' }} />
                    <Column field="subjectName" header="Subject" className="col-subject" sortable filter filterPlaceholder="Search subject" style={{ width: '15%' }} />
                    <Column header="Expert Activity" body={expertStatsTemplate} className="col-stats" style={{ width: '10%' }} />
                    <Column field="contestCount" header="Total Representations" body={contestStatsTemplate} className="col-stats" sortable style={{ width: '14%', minWidth: '170px' }} />
                    <Column field="statusLabel" header="Status" body={statusTemplate} className="col-stats" sortable style={{ width: '10%' }} />
                    <Column header="Action" body={actionTemplate} className="col-action" style={{ width: '9%' }} />
                </DataTable>
            </div>
        </div>
    );
};

export default ApproverDashboard;