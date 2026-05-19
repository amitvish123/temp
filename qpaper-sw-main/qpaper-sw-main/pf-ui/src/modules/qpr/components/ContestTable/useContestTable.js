import { useState, useCallback } from 'react';
import { downloadFile } from '@/modules/qpr/utils/sharedApi';
import { handleBlobView, triggerFileDownload } from './contestService';

export const useContestTable = (toast) => {
    const [downloadingId, setDownloadingId] = useState(null);
    const [readingPane, setReadingPane] = useState({ visible: false, content: null });
    const [fileView, setFileView] = useState({ visible: false, url: null, type: null, fileName: null });

    // View Action
    const viewAttachment = useCallback(async (fileStoreId, fileName) => {
        if (!fileStoreId) return;
        setDownloadingId(fileStoreId);
        try {
            const blob = await downloadFile(fileStoreId);
            const url = handleBlobView(blob, fileName);
            setFileView({ visible: true, url, type: blob.type, fileName });
        } catch (e) {
            toast.current?.show({ severity: 'error', summary: 'Preview Failed', detail: e.message });
        } finally {
            setDownloadingId(null);
        }
    }, [toast]);

    // Download Action
    const handleDownloadAttachment = useCallback(async (fileStoreId, fileName) => {
        if (!fileStoreId) return;
        setDownloadingId(fileStoreId);
        try {
            const blob = await downloadFile(fileStoreId);
            triggerFileDownload(blob, fileName);
            toast.current?.show({ severity: 'success', summary: 'Success', detail: 'Download started' });
        } catch (e) {
            toast.current?.show({ severity: 'error', summary: 'Download Failed', detail: e.message });
        } finally {
            setDownloadingId(null);
        }
    }, [toast]);

    const closeFileViewer = () => {
        if (fileView.url) window.URL.revokeObjectURL(fileView.url);
        setFileView({ visible: false, url: null, type: null, fileName: null });
    };

    return {
        downloadingId,
        readingPane,
        setReadingPane,
        fileView,
        viewAttachment,
        handleDownloadAttachment,
        closeFileViewer
    };
};