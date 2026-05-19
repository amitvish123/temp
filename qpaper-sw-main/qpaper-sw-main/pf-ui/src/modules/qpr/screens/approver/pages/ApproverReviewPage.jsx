import React, { useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';
import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';

// Components
import ContestReviewWorkspace from '@/modules/qpr/components/ContestTable/ContestReviewWorkspace';
import AnalysisWidget from '@/modules/qpr/components/ContestAnalysisWidget/AnalysisWidget';
import { ANALYSIS_CONFIG } from '@/modules/qpr/components/ContestAnalysisWidget/AnalysisStrategies';
import CompactContestList from '@/modules/qpr/components/ContestTable/CompactContestList';
import DecisionForm from '@/modules/qpr/components/forms/DecisionForm';
import { updateApproverAttachment } from '@/modules/qpr/utils/approverApi';

// Hook
import { useApproverReview } from '@/modules/qpr/screens/approver/hooks/useApproverReview';

import '../styles/ApproverReviewPage.scss';

// Sub-component for Expert Verdict Items
const ExpertVerdictItem = ({ verdict, index }) => (
    <div className="expert-card-vertical">
        <div className="expert-header">
            <span>{verdict.expertName || `Expert ${index + 1}`}</span>
            <div className={`status-pill ${verdict.decision !== 'NO_CHANGE' ? 'pill-warning' : 'pill-success'}`}>
                {verdict.decision !== 'NO_CHANGE' ? `Suggests ${verdict.newKey}` : 'No Change'}
            </div>
        </div>
        <div className="expert-remarks text-truncate-line">
            {verdict.remarks || "No remarks provided."}
        </div>
    </div>
);

const ApproverReviewPage = () => {
    const { questionId } = useParams();
    const navigate = useNavigate();
    const toast = useRef(null);

    // Use Custom Hook
    const {
        task,
        isLoading,
        isSubmitting,
        handleSubmit,
        layout,
        // --- NEW PAGINATION PROPS ---
        totalContests = 0,
        isContestsLoading = false,
        fetchContestsPage = () => { }
    } = useApproverReview(questionId, toast);

    // Tooltip
    const backTooltip = useTooltipTrigger('Back to dashboard', { position: 'bottom', offset: 16 });

    if (isLoading || !task) return <div className="loading-container">Loading...</div>;

    // Tabs Config
    const bottomTabs = [
        {
            id: 'all_contests',
            label: 'All Representations',
            icon: 'pi pi-list',
            // UPDATED: Use totalContests from the backend
            badge: totalContests,

            // UPDATED: Wired up the paginated CompactContestList
            content: totalContests > 0 ? (
                <div>
                    <CompactContestList
                        data={task?.contests || []}
                        loading={isContestsLoading}
                        totalRecords={totalContests}
                        onPageChange={(page, size) => fetchContestsPage(page, size)}
                    />
                </div>
            ) : (
                <div className="text-500 font-italic p-3 text-center border-1 border-dashed border-300">
                    No Representations recorded yet.
                </div>
            )
        },
        {
            id: 'grouped_contests',
            label: 'Grouped by Reference',
            icon: 'pi pi-book',
            content: <div className="section-card stats-card" style={{ border: 'none', padding: 0 }}><AnalysisWidget config={ANALYSIS_CONFIG.CLAIM} masterQnCode={task.masterQnCode} hideTopClaimPreview={true} /></div>
        },
        {
            id: 'reason_contests',
            label: 'Grouped By Reason',
            icon: 'pi pi-comments',
            content: <div className="section-card stats-card" style={{ border: 'none', padding: 0 }}><AnalysisWidget config={ANALYSIS_CONFIG.REASON} masterQnCode={task.masterQnCode} hideTopClaimPreview={true} /></div>
        }
    ];

    // Helper for Options
    const getOptions = () => ['A', 'B', 'C', 'D']
        .filter(opt => opt !== task.officialAnswer)
        .map(opt => ({ label: `Option ${opt}`, value: opt }));

    return (
        <div className="approver-review-page">
            <Toast ref={toast} />

            {/* Header */}
            <div className="review-header-bar">
                <Button
                    label="Back"
                    icon="pi pi-arrow-left"
                    className="btn-back p-button-text"
                    onClick={() => {
                        navigate('/approver/dashboard');
                        backTooltip.hide()
                    }}
                    onMouseEnter={backTooltip.show}
                    onMouseLeave={backTooltip.hide}
                />
                <div className="page-title">
                    Final Approval: <strong>{task.masterQnCode}</strong>
                </div>
            </div>

            {/* Layout Container */}
            <div className="review-layout" ref={layout.containerRef}>

                {/* --- Left Panel (Split Vertically) --- */}
                <div className="left-panel-split" ref={layout.leftPanelRef} style={{ width: `${layout.leftWidth}%` }}>

                    {/* Top Half: Expert Recommendations */}
                    <div className="top-half-expert" style={{ height: `calc(${layout.topHeight}% - 6px)` }}>
                        <div className="half-section-header">
                            <div className="section-label"><i className="pi pi-users icon-primary"></i> Expert Recommendations</div>
                            <div className="header-meta">Count: <span className="count-highlight">{task?.expertVerdicts?.length || 0}</span></div>
                        </div>
                        <div className="vertical-scroll-container">
                            {task?.expertVerdicts?.length > 0 ? (
                                task.expertVerdicts.map((verdict, index) => (
                                    <ExpertVerdictItem key={index} verdict={verdict} index={index} />
                                ))
                            ) : (
                                <div className="text-500 font-italic p-3 text-center border-1 border-dashed border-300">No expert reviews submitted yet.</div>
                            )}
                        </div>
                    </div>

                    {/* Vertical Resizer */}
                    <div
                        className={`resizer-handle-vertical ${layout.isResizingVertical ? 'active' : ''}`}
                        onMouseDown={layout.startResizingVertical}
                    >
                        <div className="resizer-visual"></div>
                    </div>

                    {/* Bottom Half: Workspaces */}
                    <div className="bottom-half-analysis" style={{ height: `calc(${100 - layout.topHeight}% - 6px)`, overflow: 'auto' }}>
                        <ContestReviewWorkspace question={task} tabs={bottomTabs} />
                    </div>
                </div>

                {/* Horizontal Resizer */}
                <div
                    className={`resizer-handle ${layout.isResizing ? 'active' : ''}`}
                    onMouseDown={layout.startResizing}
                >
                    <div className="resizer-line"></div>
                </div>

                {/* --- Right Panel: Decision Form --- */}
                <div className="right-panel" style={{ width: `${100 - layout.leftWidth}%` }}>
                    <DecisionForm
                        officialAnswer={task.officialAnswer}
                        options={getOptions()}
                        onSubmit={handleSubmit}
                        toastRef={toast}
                        headerTitle={<span><i className="pi pi-shield mr-2"></i>Approver Authority</span>}
                        decisionLabel="Final Action"
                        remarksLabel="Remark"
                        remarksPlaceholder="Enter final justification..."
                        submitLabel={isSubmitting ? "Publishing..." : "Publish Key"}
                        submitIcon="pi pi-check-square"
                        showTerms={false}
                        masterQnCode={task.masterQnCode}
                        onAttachmentUpdate={updateApproverAttachment}
                        initialData={{
                            decision: task.resolutionDecision,
                            recommendedOption: task.resolutionOption,
                            remarks: task.resolutionRemarks,
                            fileStoreId: task.resolutionFileStoreId,
                            fileName: task.resolutionFileName
                        }}
                    />
                </div>
            </div>
        </div>
    );
};

export default ApproverReviewPage;