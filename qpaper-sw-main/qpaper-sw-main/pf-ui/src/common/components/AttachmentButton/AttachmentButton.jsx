import React from 'react';
import { Button } from 'primereact/button';
import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';
import './AttachmentButton.scss';

const AttachmentButton = ({ file, isDownloading, onView, onDownload }) => {
    const viewTooltip = useTooltipTrigger('View in new tab', { position: 'bottom', offset: 23 });
    const downloadTooltip = useTooltipTrigger('Download', { position: 'bottom', offset: 23 });

    if (!file || !file.fileStoreId) return null;

    return (
        <span className="attachment-actions">
            <Button
                type="button"
                icon={isDownloading ? "pi pi-spin pi-spinner" : "pi pi-eye"}
                className="p-button-rounded p-button-text p-button-sm btn-attachment btn-view"
                onClick={(e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    viewTooltip.hide();
                    if (!isDownloading && onView) onView(file.fileStoreId, file.fileName);
                }}
                onMouseEnter={viewTooltip.show}
                onMouseLeave={viewTooltip.hide}
            />
            <Button
                type="button"
                icon="pi pi-download"
                className="p-button-rounded p-button-text p-button-sm btn-attachment btn-download"
                onClick={(e) => {
                    e.preventDefault();
                    e.stopPropagation();
                    downloadTooltip.hide();
                    if (!isDownloading && onDownload) onDownload(file.fileStoreId, file.fileName);
                }}
                onMouseEnter={downloadTooltip.show}
                onMouseLeave={downloadTooltip.hide}
            />
        </span>
    );
};

export default AttachmentButton;