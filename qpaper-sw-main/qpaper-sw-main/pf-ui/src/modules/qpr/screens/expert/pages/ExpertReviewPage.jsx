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
import { updateExpertAttachment } from '@/modules/qpr/utils/expertApi';

// Hook
import { useExpertReview } from '@/modules/qpr/screens/expert/hooks/useExpertReview';

import '../styles/ExpertReviewPage.scss';

const ExpertReviewPage = () => {
    const { questionId } = useParams();
    const navigate = useNavigate();
    const toast = useRef(null);

    // Use the Custom Hook
    const {
        question,
        isLoading,
        isSubmitting,
        handleSubmit,
        layout,
        // Pagination Props
        totalContests = 0,             // Total rows in DB
        isContestsLoading = false,     // Loading state for specific page fetches
        fetchContestsPage = () => { }  // Function to fetch the next page
    } = useExpertReview(questionId, toast);

    // Tooltip
    const backTooltip = useTooltipTrigger('Back to dashboard', { position: 'bottom', offset: 16 });

    // Loading State
    if (isLoading || !question) return <div className="loading-container">Loading...</div>;

    // Config for Workspace Tabs
    const workspaceTabs = [
        {
            id: 'all_contests',
            label: 'All Representations',
            icon: 'pi pi-list',
            badge: totalContests, 
            content: totalContests > 0 ? (
                <div>
                    <CompactContestList
                        data={question?.contests || []}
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
            content: <AnalysisWidget config={ANALYSIS_CONFIG.CLAIM} masterQnCode={question.masterQnCode} />
        },
        {
            id: 'reason_contests',
            label: 'Grouped by Reason',
            icon: 'pi pi-comments',
            content: <AnalysisWidget config={ANALYSIS_CONFIG.REASON} masterQnCode={question.masterQnCode} />
        }
    ];

    // Helper for Form Options
    const getOptions = () => [
        { label: 'Option A', value: 'A' },
        { label: 'Option B', value: 'B' },
        { label: 'Option C', value: 'C' },
        { label: 'Option D', value: 'D' },
    ].filter(opt => opt.value !== question.officialAnswer);

    return (
        <div className="expert-review-page">
            <Toast ref={toast} />

            {/* Header */}
            <div className="review-header-bar">
                <Button
                    label="Back"
                    icon="pi pi-arrow-left"
                    className="p-button-text btn-back"
                    onClick={() => { navigate('/expert/dashboard'); backTooltip.hide() }}
                    onMouseEnter={backTooltip.show}
                    onMouseLeave={backTooltip.hide}
                />
                <div className="page-title">
                    Expert Opinion for <strong>{question.masterQnCode}</strong>
                </div>
            </div>

            {/* Resizable Layout */}
            <div className="review-layout" ref={layout.containerRef}>

                {/* Left Panel: Analysis Workspace */}
                <div className="left-panel" style={{ width: `${layout.leftWidth}%` }}>
                    <ContestReviewWorkspace
                        question={question}
                        tabs={workspaceTabs}
                    />
                </div>

                {/* Resizer Handle */}
                <div
                    className={`resizer-handle ${layout.isResizing ? 'active' : ''}`}
                    onMouseDown={layout.startResizing}
                >
                    <div className="resizer-line"></div>
                </div>

                {/* Right Panel: Decision Form */}
                <div className="right-panel" style={{ width: `${100 - layout.leftWidth}%` }}>
                    <DecisionForm
                        officialAnswer={question.officialAnswer}
                        options={getOptions()}
                        onSubmit={handleSubmit}
                        toastRef={toast}
                        headerTitle="Expert Opinion"
                        decisionLabel="Recommendation"
                        remarksLabel="Remark"
                        remarksPlaceholder="Provide a detailed explanation "
                        submitLabel={isSubmitting ? "Submitting..." : "Submit"}
                        showTerms={true}
                        masterQnCode={question.masterQnCode}
                        onAttachmentUpdate={updateExpertAttachment}
                        initialData={{
                            remarks: question.reviewText,
                            recommendedOption: question.recommendedOption,
                            decision: question.recommendedDecision,
                            fileStoreId: question.fileStoreId,
                            fileName: question.fileName
                        }}
                    />
                </div>
            </div>
        </div>
    );
};

export default ExpertReviewPage;