import React, { useRef, useMemo, useState } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';
import { Dialog } from 'primereact/dialog';

import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';
import ReadingPane from './ReadingPane';
import { useContestTable } from './useContestTable';
import './CompactContestList.scss';

// NEW PROPS added for pagination: totalRecords and onPageChange
const CompactContestList = ({
    data = [],
    loading = false,
    isEmbedded = false,
    totalRecords = 0,
    onPageChange = () => { }
}) => {
    const toast = useRef(null);
    const {
        downloadingId, readingPane, setReadingPane,
        fileView, viewAttachment, handleDownloadAttachment, closeFileViewer
    } = useContestTable(data, toast);

    // --- Pagination State ---
    const [lazyParams, setLazyParams] = useState({
        first: 0,   // PrimeReact uses 'first' (index) to calculate the active page visually
        rows: 10,   // Hardcoded to 10 as per backend requirement
        page: 0     // Current page (0-indexed in PrimeReact)

        // --- PLACEHOLDERS FOR FUTURE ENTERPRISE FEATURES ---
        // size: 10,
        // sortField: null,
        // sortOrder: null,
        // filters: null
    });

    // Inside CompactContestList.jsx, update your onPage function:
    const onPage = (event) => {
        // event contains: { first: 0, rows: 10, page: 0, pageCount: 3 }
        console.log("PAGE EVENT:", event);
        setLazyParams(event);

        // Pass BOTH page and size up to the parent/hook
        onPageChange(event.page, event.rows);
    };

    // --- Tooltips ---
    const viewRefTooltip = useTooltipTrigger('View Reference', { position: 'top', offset: 16 });
    const downloadRefTooltip = useTooltipTrigger('Download', { position: 'top', offset: 16 });
    const readMoreTooltip = useTooltipTrigger('Read Explanation', { position: 'top', offset: 16 });
    const closeTooltip = useTooltipTrigger('Close', { position: 'bottom', offset: 20 });

    // Helper: Reference Cell Template
    const referenceBodyTemplate = (rowData, fileIndex) => {
        const file = rowData.files?.[fileIndex];
        if (!file || (!file.source && !file.fileStoreId)) return <span className="empty-state">-</span>;

        // Find the first occurrence index of this fileStoreId among previous refs
        const firstOccurrenceIndex = !!file.fileStoreId
            ? (rowData.files || []).slice(0, fileIndex).findIndex((f) => f?.fileStoreId === file.fileStoreId)
            : -1;
        const isDuplicateAttachment = firstOccurrenceIndex !== -1;

        return (
            <div className="reference-cell">
                <div className="ref-info">
                    {file.source && <span className="ref-source" title={file.source}>{file.source}</span>}
                    {file.author && <span className="ref-author">{file.author}</span>}
                    {!file.source && file.fileStoreId && <span className="ref-attachment-only">Attachment only</span>}
                </div>
                {file.fileStoreId && (
                    isDuplicateAttachment ? (
                        <span
                            className="attachment-duplicate-info"
                            title={`Same attachment as Ref ${firstOccurrenceIndex + 1}`}
                        >
                            <i className="pi pi-info-circle" />
                        </span>
                    ) : (
                        <span className="attachment-actions">
                            <Button
                                icon={downloadingId === file.fileStoreId ? "pi pi-spin pi-spinner" : "pi pi-eye"}
                                className="btn-attachment btn-attachment-view"
                                onClick={(e) => {
                                    e.stopPropagation();
                                    viewAttachment(file.fileStoreId, file.fileName);
                                    viewRefTooltip.hide();
                                }}
                                onMouseEnter={viewRefTooltip.show}
                                onMouseLeave={viewRefTooltip.hide}
                                disabled={!!downloadingId}
                            />
                        </span>
                    )
                )}
            </div>
        );
    };

    return (
        <div className={`compact-contest-list ${isEmbedded ? 'embedded-mode' : ''}`}>
            <Toast ref={toast} />

            <DataTable
                value={data}
                loading={loading}

                // --- PAGINATION PROPS ---
                lazy // Tells PrimeReact not to paginate locally, wait for server
                paginator
                first={lazyParams.first} // Tracks current page UI
                rows={lazyParams.rows}   // Fixed to 10
                totalRecords={totalRecords} // CRITICAL: Backend must provide total items to draw page numbers
                onPage={onPage} // Triggers when user clicks next/prev page

                rowsPerPageOptions={[10, 20, 50, 100]}
                paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
                // currentPageReportTemplate="Showing {first} to {last} of {totalRecords}"


                dataKey="contestID"
                onRowClick={(e) => setReadingPane({ visible: true, content: e.data })}
                className="contest-datatable"
                rowHover
                size="small"
            >
                <Column header="Sl. No." body={(_, options) => options.rowIndex + 1} style={{ width: '60px' }} align="center" frozen />
                <Column
                    header="Claimed Option"
                    body={(row) => (
                        <span className="claim-text">
                            {row.claimedAnswer === 'N' ? 'None of these' : row.claimedAnswer}
                        </span>
                    )}
                    style={{ width: '80px' }}
                    align="center"
                />
                <Column
                    header="Explanation"
                    body={(row) => (
                        <span className="reason-text" title={row.remark || ''}>
                            {row.remark || <span className="empty-state">-</span>}
                        </span>
                    )}
                    style={{ minWidth: '220px', maxWidth: '320px' }}
                />
                <Column header="Ref 1" body={(row) => referenceBodyTemplate(row, 0)} />
                <Column header="Ref 2" body={(row) => referenceBodyTemplate(row, 1)} />
                <Column header="Ref 3" body={(row) => referenceBodyTemplate(row, 2)} />
                <Column
                    style={{ width: '50px' }}
                    frozen
                    alignFrozen="right"
                    body={(row) => (
                        <Button
                            icon="pi pi-chevron-right"
                            className="btn-read-more"
                            onClick={() => {
                                setReadingPane({ visible: true, content: row });
                                readMoreTooltip.hide()
                            }}
                            onMouseEnter={readMoreTooltip.show}
                            onMouseLeave={readMoreTooltip.hide}
                        />
                    )}
                />
            </DataTable>

            {/* Sub-component: ReadingPane Overlay */}
            <ReadingPane
                visible={readingPane.visible}
                content={readingPane.content}
                onHide={() => setReadingPane({ visible: false, content: null })}
                onViewAttachment={viewAttachment}
                onDownloadAttachment={handleDownloadAttachment}
                downloadingId={downloadingId}
                closeTooltip={closeTooltip}
            />

            {/* File Preview Dialog */}
            <Dialog
                visible={fileView.visible}
                onHide={closeFileViewer}
                header={fileView.fileName || "Preview"}
                style={{ width: '80vw', height: '80vh' }}
                maximizable
                modal
            >
                {fileView.type?.startsWith('image/') ? (
                    <img src={fileView.url} alt="Preview" style={{ width: '100%', height: 'auto' }} />
                ) : (
                    <iframe src={fileView.url} style={{ width: '100%', height: '100%', border: 'none' }} title="Doc Preview" />
                )}
            </Dialog>
        </div>
    );
};

export default React.memo(CompactContestList);