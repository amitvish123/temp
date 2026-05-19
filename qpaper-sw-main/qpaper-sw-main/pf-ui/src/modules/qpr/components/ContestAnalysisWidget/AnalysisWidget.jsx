import React, { useState, useMemo } from 'react';
import { Button } from 'primereact/button';
import { Badge } from 'primereact/badge';
import { ProgressSpinner } from 'primereact/progressspinner';

// Logic Layer (Custom Hooks)
import { useAnalysisSummary, useGroupDetails } from './useAnalysisData';

// Shared Components
import CompactContestList from '@/modules/qpr/components/ContestTable/CompactContestList';

// Styles
import './ContestAnalysisWidget.scss';

/**
 * GroupItem: Sub-component to isolate re-renders. 
 * Expanding one group only fetches data for that specific group.
 */
const GroupItem = ({ grp, option, masterQnCode, config, isTopClaim }) => {
    const [isExpanded, setIsExpanded] = useState(false);
    
    // Pagination State for this specific group ---
    const [pagination, setPagination] = useState({ page: 0, size: 10 });
    
    // Pass page and size to the hook
    const { data: groupData, isLoading } = useGroupDetails(
        masterQnCode, 
        grp.groupId, 
        option, 
        config, 
        isExpanded,
        pagination.page,   // <-- NEW
        pagination.size    // <-- NEW
    );

    return (
        <div className={`group-item-container ${isExpanded ? 'expanded' : ''}`}>
            <div 
                className="group-header-chip" 
                onClick={() => setIsExpanded(!isExpanded)}
                role="button"
                tabIndex={0}
                onKeyDown={(e) => e.key === 'Enter' && setIsExpanded(!isExpanded)}
            >
                <div className="flex align-items-center flex-1 overflow-hidden">
                    <i className={`pi ${isExpanded ? 'pi-chevron-down' : 'pi-chevron-right'} mr-2 text-gray-400 text-xs`}></i>
                    <span className="group-name" title={grp.displayName}>{grp.displayName}</span>
                </div>
                <Badge value={grp.contestCount} severity={isTopClaim ? "danger" : "info"} />
            </div>
            
            {isExpanded && (
                <div className="group-content-body">
                    {/* Updated to use Server-Side Pagination */}
                    <CompactContestList 
                        // Expecting groupData to return { items: [], totalRecords: 0 }
                        data={groupData?.items || []} 
                        loading={isLoading} 
                        isEmbedded={true} 
                        
                        // --- NEW PROPS FOR PAGINATION ---
                        totalRecords={groupData?.totalRecords || grp.contestCount} 
                        onPageChange={(page, size) => setPagination({ page, size })}
                    />
                </div>
            )}
        </div>
    );
};

/**
 * AnalysisWidget: Main Orchestrator
 * Uses Strategy Pattern via the 'config' prop.
 */
const AnalysisWidget = ({ masterQnCode, config, hideTopClaimPreview = false }) => {
    // Layer 2: Service Orchestration via TanStack Query
    const { data: stats, isLoading, isError, refetch } = useAnalysisSummary(masterQnCode, config);
    const [expandedOptions, setExpandedOptions] = useState({});

    // Error State UI
    if (isError) {
        return (
            <div className="p-4 border-round bg-red-50 text-red-700 flex align-items-center justify-content-between">
                <span>Failed to load analysis summary.</span>
                <Button icon="pi pi-refresh" label="Retry" className="p-button-text p-button-sm" onClick={() => refetch()} />
            </div>
        );
    }

    // Loading State UI
    if (isLoading) {
        return (
            <div className="flex flex-column align-items-center justify-content-center p-8">
                <ProgressSpinner style={{ width: '40px', height: '40px' }} strokeWidth="4" />
                <span className="text-500 mt-3 font-medium">Analyzing Data...</span>
            </div>
        );
    }

    return (
        <div className={`claim-analysis-widget ${config.type === 'REASON' ? 'reason-widget' : ''}`}>
            {stats?.map((item, index) => {
                const isTopClaim = index === 0;
                const isOptionExpanded = expandedOptions[item.option];
                const PREVIEW_LIMIT = hideTopClaimPreview ? 0 : 3;
                
                // Determine visible group subset
                const visibleGroups = (isTopClaim && !isOptionExpanded) 
                    ? item.groups.slice(0, PREVIEW_LIMIT) 
                    : (isOptionExpanded ? item.groups : []);
                
                const hiddenCount = item.groups.length - visibleGroups.length;

                return (
                    <div key={item.option} className={`claim-option-card ${isTopClaim ? 'top-claim' : ''}`}>
                        <div className="card-header">
                            <div className="option-identity">
                                {config.labels.headerPrefix} 
                                <span className={`option-letter opt-${item.option}`}>
                                    {item.option === 'N' ? 'None' : item.option}
                                </span>
                                {config.type === 'CLAIM' && 'as right option'}
                                <div className="claim-count">
                                    <strong>({item.totalCount.toLocaleString()})</strong> Representations
                                </div>
                            </div>
                        </div>

                        <div className="groups-list">
                            {visibleGroups.map(grp => (
                                <GroupItem 
                                    key={`${item.option}-${grp.groupId}`} 
                                    grp={grp} 
                                    option={item.option} 
                                    masterQnCode={masterQnCode} 
                                    config={config} 
                                    isTopClaim={isTopClaim} 
                                />
                            ))}
                        </div>

                        <div className="card-actions">
                            {hiddenCount > 0 && !isOptionExpanded && (
                                <Button 
                                    label={`+ ${hiddenCount} more ${config.labels.footerMore}`} 
                                    link 
                                    onClick={() => setExpandedOptions(p => ({...p, [item.option]: true}))} 
                                    className="p-0 text-sm font-semibold"
                                />
                            )}
                            {isOptionExpanded && (
                                <Button 
                                    label="Show Less" 
                                    icon="pi pi-chevron-up"
                                    link 
                                    onClick={() => setExpandedOptions(p => ({...p, [item.option]: false}))} 
                                    className="p-0 text-sm text-gray-400"
                                />
                            )}
                        </div>
                    </div>
                );
            })}

            {stats?.length === 0 && (
                <div className="text-center p-3 border-1 border-dashed border-300 text-500 border-round">
                    No representations are available for this analysis type.
                </div>
            )}
        </div>
    );
};

export default React.memo(AnalysisWidget);