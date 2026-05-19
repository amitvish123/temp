import React from 'react';
import { Button } from 'primereact/button';
import { Tag } from 'primereact/tag';

/**
 * ReadingPane - Presentational Component
 * UI and HTML structure preserved exactly from original implementation.
 */
const ReadingPane = ({ 
    visible, 
    content, 
    onHide, 
    onViewAttachment, 
    onDownloadAttachment,
    downloadingId,
    // // Tooltip refs passed from parent or handled via standard PrimeReact tooltips
    closeTooltip = { show: () => {}, hide: () => {} }
}) => {
    if (!visible || !content) return null;

    return (
        <div className="reading-pane-overlay">
            <div className="pane-header">
                <Button
                    icon="pi pi-arrow-left"
                    className="p-button-rounded p-button-text p-button-secondary btn-back"
                    onClick={() => {
                        onHide();
                        closeTooltip.hide();
                    }}
                    onMouseEnter={closeTooltip.show}
                    onMouseLeave={closeTooltip.hide}
                />

                <div className="pane-title">
                    Contest Details: #{content.contestID}
                </div>

                <Button
                    icon="pi pi-times"
                    className="p-button-rounded p-button-text p-button-secondary btn-close"
                    onClick={() => {
                        onHide();
                        closeTooltip.hide();
                    }}
                    onMouseEnter={closeTooltip.show}
                    onMouseLeave={closeTooltip.hide}
                />
            </div>

            <div className="pane-content">
                <div className="section-block">
                    <Tag severity="warning" value={`Claimed Option: ${content.claimedAnswer}`} />
                </div>

                <div className="section-block">
                    <div className="section-label">Explanation</div>
                    <div className="reason-box">
                        {content.remark || 'No explanation provided'}
                    </div>
                </div>

                <div className="section-block">
                    <div className="section-label">References</div>
                    <div className="ref-grid">
                        {content.files && content.files.length > 0 ? (
                            content.files.map((file, idx) => {
                                const isDuplicateAttachment = !!file.fileStoreId && content.files
                                    .slice(0, idx)
                                    .some((f) => f?.fileStoreId === file.fileStoreId);
                                return (
                                <div key={idx} className="ref-card">
                                    <div className="ref-header">
                                        <span className="ref-title">Reference {idx + 1}</span>
                                        {(file.fileStoreId || file.fileName) && !isDuplicateAttachment && (
                                            <span className="ref-card-actions">
                                                <Button
                                                    icon="pi pi-eye"
                                                    className="ref-card-view"
                                                    onClick={() => onViewAttachment(file.fileStoreId, file.fileName)}
                                                    loading={downloadingId === file.fileStoreId}
                                                    disabled={!!downloadingId}
                                                />
                                                <Button
                                                    icon="pi pi-download"
                                                    className="ref-card-download"
                                                    onClick={() => onDownloadAttachment(file.fileStoreId, file.fileName)}
                                                    loading={downloadingId === file.fileStoreId}
                                                    disabled={!!downloadingId}
                                                />
                                            </span>
                                        )}
                                    </div>
                                    <div className="ref-row">
                                        <span className="label"><i className="pi pi-bookmark"></i>Book</span>
                                        <span className="value" title={file.source}>{file.source || '-'}</span>
                                    </div>
                                    <div className="ref-row">
                                        <span className="label"><i className="pi pi-user"></i>Author</span>
                                        <span className="value" title={file.author}>{file.author || '-'}</span>
                                    </div>
                                    <div className="ref-row">
                                        <span className="label"><i className="pi pi-map-marker"></i>Page</span>
                                        <span className="value">{file.pageNum || '-'}</span>
                                    </div>
                                </div>
                                );
                            })
                        ) : (
                            <div className="empty-state">No references provided.</div>
                        )}
                    </div>
                </div>
            </div>
        </div>
    );
};

export default React.memo(ReadingPane);