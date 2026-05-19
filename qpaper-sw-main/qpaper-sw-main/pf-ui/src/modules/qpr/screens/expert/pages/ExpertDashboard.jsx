import { useRef, useState } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';

import { FullPageSpinner } from '@/common/components/FullPageSpinner';
import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';
import { useExpertDashboard } from '@/modules/qpr/screens/expert/hooks/useExpertDashboard';
import { EmptyState } from '@/common/components/EmptyState/EmptyState';

import '../styles/ExpertDashboard.scss';

const ActionCell = ({ rowData, onReview }) => {
    const tooltip = useTooltipTrigger(
        rowData.isReviewed ? "Modify your opinion" : "Submit expert opinion",
        { position: 'top' }
    );

    return (
        <Button
            label={rowData.isReviewed ? "Edit" : "Review"}
            icon={rowData.isReviewed ? "pi pi-pencil" : "pi pi-file-edit"}
            className={`action-btn ${rowData.isReviewed ? 'btn-view' : 'btn-review'}`}
            outlined={rowData.isReviewed}
            onClick={() => { onReview(rowData); tooltip.hide(); }}
            onMouseEnter={tooltip.show}
            onMouseLeave={tooltip.hide}
        />
    );
};

const ExpertDashboard = () => {
    const toast = useRef(null);
    const [first, setFirst] = useState(0);
    const [rows, setRows] = useState(150);

    const {
        questions,
        isLoading,
        handleReviewClick,
        totalAssigned,
        totalReviewed,
        totalPending
    } = useExpertDashboard(toast);

    const idTemplate = (rowData) => <span className="q-no">{rowData.displayId}</span>;

    const questionTemplate = (rowData) => (
        <div className="question-text-cell">
            <span title={rowData.questionText}>{rowData.questionText}</span>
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
        <ActionCell rowData={rowData} onReview={handleReviewClick} />
    );

    if (isLoading) return <FullPageSpinner />;

    return (
        <div className="dashboard-container">
            <Toast ref={toast} />

            <div className="dashboard-header">
                <div className="header-left">
                    <h2>Expert Console</h2>
                    <span className="subtitle">My Assignments</span>
                </div>
                <div className="header-right">
                    <div className="exam-info-strip">
                        <div className="info-item">
                            <span className="label">Total Assigned</span>
                            <span className="value">{totalAssigned}</span>
                        </div>
                        <div className="info-divider" />
                        <div className="info-item">
                            <span className="label">Reviewed</span>
                            <span className="value reviewed">{totalReviewed}</span>
                        </div>
                        <div className="info-divider" />
                        <div className="info-item">
                            <span className="label">Pending</span>
                            <span className="value pending">{totalPending}</span>
                        </div>
                    </div>
                </div>
            </div>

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
                    emptyMessage={
                        <EmptyState
                            mainIcon="pi-eye"
                            decoIcons={['pi-file-edit', 'pi-clock', 'pi-bookmark']}
                            title="No Assignments Yet!"
                            description="You have no questions assigned for review at the moment. Check back later or reach out to your admin."
                            chips={[
                                { icon: 'pi-user', label: 'Awaiting Admin Assignment', type: 'info' },
                                { icon: 'pi-check', label: 'No Pending Reviews', type: 'success' }
                            ]}
                        />
                    }
                >
                    <Column
                        field="displayId"
                        header="Q. No."
                        body={idTemplate}
                        className="col-id"
                        filter
                        filterPlaceholder="Search Q. No."
                        style={{ width: '5%', minWidth: '70px' }}
                    />
                    <Column
                        header="Question"
                        body={questionTemplate}
                        className="col-text"
                        style={{ width: '45%', minWidth: '350px' }}
                    />
                    <Column
                        field="subjectName"
                        header="Subject"
                        className="col-subject"
                        sortable
                        filter
                        filterPlaceholder="Search subject"
                        style={{ width: '20%', minWidth: '180px' }}
                    />
                    <Column
                        field="contestCount"
                        header="Total Representations"
                        body={contestStatsTemplate}
                        className="col-stats"
                        sortable
                        style={{ width: '10%', minWidth: '140px' }}
                    />
                    <Column
                        field="statusLabel"
                        header="Status"
                        body={statusTemplate}
                        className="col-stats"
                        sortable
                        style={{ width: '10%', minWidth: '120px' }}
                    />
                    <Column
                        header="Action"
                        body={actionTemplate}
                        className="col-action"
                        style={{ width: '10%', minWidth: '130px' }}
                    />
                </DataTable>
            </div>
        </div>
    );
};

export default ExpertDashboard;
