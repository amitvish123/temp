import React, { useState, useMemo } from 'react';
import { Image } from 'primereact/image';
import { Skeleton } from 'primereact/skeleton';
import { useWorkspaceImages } from './useWorkspaceImages';
import './ContestReviewWorkspace.scss';

// Helper to extract question number from format like UPSC_2024_E-1-2024_001 -> 1
const formatQuestionNumber = (id) => {
    if (!id) return 'N/A';

    const parts = id.split('_');
    const lastPart = parts[parts.length - 1];

    // parseInt automatically removes leading zeros (e.g., "001" -> 1)
    const parsedNum = parseInt(lastPart, 10);

    // Fallback to the original ID if the last part isn't a valid number
    return isNaN(parsedNum) ? id : parsedNum.toString();
};

/**
 * @param {Object} question - { questionId, subject, englishFileStoreId, hindiFileStoreId, contests: [] }
 * @param {Array} tabs - Array of objects: { id, label, icon, badge, content: ReactNode }
 */
const ContestReviewWorkspace = ({ question, tabs }) => {
    // State
    const [activeTabId, setActiveTabId] = useState(tabs[0]?.id);
    const [isQuestionOpen, setIsQuestionOpen] = useState(false);

    // Logic Layer Integration (Hook handles fetching & fallbacks)
    const { images, loading, error } = useWorkspaceImages(question);

    // Optimization: Memoize content to prevent re-render flicker during parent updates
    const activeTabContent = useMemo(() =>
        tabs.find(t => t.id === activeTabId)?.content,
        [tabs, activeTabId]);

    return (
        <div className="contest-review-workspace h-full flex flex-column bg-white border-right-1 border-gray-200">
            {/* 1. COLLAPSIBLE QUESTION SECTION */}
            <div className="question-collapsible-section">
                <div
                    className="question-header"
                    onClick={() => setIsQuestionOpen(!isQuestionOpen)}
                    role="button"
                    tabIndex={0}
                >
                    <div className="header-info">
                        <span className="label">Question No. :</span>
                        <span className="value">{formatQuestionNumber(question?.questionId)}</span>
                        <span className="divider">|</span>
                        <span className="label">Subject:</span>
                        <span className="value">{question?.subject || 'N/A'}</span>
                        <span className="divider">|</span>
                        <span className="label">Series:</span>
                        <span className="value">A</span>
                    </div>

                    <button className="toggle-btn p-button p-component p-button-text p-button-rounded p-button-secondary">
                        <span className={`pi ${isQuestionOpen ? 'pi-chevron-up' : 'pi-chevron-down'} mr-2`}></span>
                        {isQuestionOpen ? "Hide Question" : "Show Question"}
                    </button>
                </div>

                <div className={`question-content ${isQuestionOpen ? 'open' : ''}`}>
                    {error && <div className="p-3 text-red-500 text-center">{error}</div>}

                    <div className="qp-grid">
                        {/* English Image */}
                        <div className="qp-item">
                            <span className="lang-badge">English</span>
                            <div className="img-wrapper">
                                {loading && !images.english ? (
                                    <Skeleton width="100%" height="200px" />
                                ) : (
                                    <Image
                                        src={images.english}
                                        alt="English Question"
                                        preview={!!images.english}
                                    />
                                )}
                            </div>
                        </div>

                        {/* Hindi Image */}
                        <div className="qp-item">
                            <span className="lang-badge">Hindi</span>
                            <div className="img-wrapper">
                                {loading && !images.hindi ? (
                                    <Skeleton width="100%" height="200px" />
                                ) : (
                                    <Image
                                        src={images.hindi}
                                        alt="Hindi Question"
                                        preview={!!images.hindi}
                                    />
                                )}
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            {/* 2. TAB NAVIGATION */}
            <div className="panel-tabs">
                {tabs.map((tab) => (
                    <button
                        key={tab.id}
                        className={`tab-item ${activeTabId === tab.id ? 'active' : ''}`}
                        onClick={() => setActiveTabId(tab.id)}
                    >
                        {tab.icon && <i className={`${tab.icon} mr-2`}></i>}
                        {tab.label}
                        {tab.badge !== undefined && (
                            <span className="tab-badge">{tab.badge}</span>
                        )}
                    </button>
                ))}
            </div>

            {/* 3. TAB CONTENT AREA */}
            <div className="panel-content-area">
                <div className="tab-pane scrollable-pane fade-in">
                    {activeTabContent}
                </div>
            </div>
        </div>
    );
};

export default React.memo(ContestReviewWorkspace);