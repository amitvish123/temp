import { useState, useCallback, useRef, useEffect } from 'react';
import { importSuperAdminExam, getImportProgress, resetImportProgress, getAvailableExportFiles } from '@/modules/qpr/utils/superAdminApi';
import { validateImportForm } from '../utils/superAdminValidators';
import { useProgressPoll } from './useProgressPoll';

export const useImportDialog = (toastRef, refreshExamsAndSubjects, mode = 'browser') => {
    const isBrowserMode = mode === 'browser';

    const [importDialogVisible, setImportDialogVisible] = useState(false);
    const [importForm, setImportForm] = useState({ examIdentifier: '', examYear: '', file: null });
    const [importErrors, setImportErrors] = useState({});
    const [importTouched, setImportTouched] = useState({});
    const [isImporting, setIsImporting] = useState(false);
    const [uploadPercent, setUploadPercent] = useState(0);
    const [availableFiles, setAvailableFiles] = useState([]);
    const [isFetchingFiles, setIsFetchingFiles] = useState(false);

    // Identifiers used for backend progress polling once they're known. In
    // data-diode mode they come from the form; in browser mode they're not
    // available until the server parses the metadata, so we begin polling under
    // a "pending:pending" key that the controller writes to before the JSON is
    // read, then re-key once the user-visible identifiers are in scope.
    const pollIdsRef = useRef({ examIdentifier: 'pending', examYear: 'pending' });

    const importProgressFetcher = useCallback(async () => {
        const { examIdentifier, examYear } = pollIdsRef.current;
        return getImportProgress(examIdentifier, examYear);
    }, []);

    const {
        progress: serverImportProgress,
        start: startImportPolling,
        reset: resetImportPolling,
    } = useProgressPoll(importProgressFetcher, { intervalMs: 200 });

    useEffect(() => {
        if (!isBrowserMode && importDialogVisible) {
            setIsFetchingFiles(true);
            getAvailableExportFiles()
                .then(setAvailableFiles)
                .catch(() => setAvailableFiles([]))
                .finally(() => setIsFetchingFiles(false));
        }
    }, [isBrowserMode, importDialogVisible]);

    const openImportDialog = useCallback(() => {
        setImportForm({ examIdentifier: '', examYear: '', file: null, selectedFileName: '' });
        setImportErrors({});
        setImportTouched({});
        setUploadPercent(0);
        resetImportPolling();
        setImportDialogVisible(true);
    }, [resetImportPolling]);

    const handleImportFormChange = useCallback((field, value) => {
        setImportForm((prev) => {
            const updated = { ...prev, [field]: value };
            if (!isBrowserMode && importTouched[field]) setImportErrors(validateImportForm(updated));
            return updated;
        });
    }, [importTouched, isBrowserMode]);

    const handleImportFormBlur = useCallback((field) => {
        setImportTouched((prev) => ({ ...prev, [field]: true }));
        if (!isBrowserMode) setImportErrors(validateImportForm(importForm));
    }, [importForm, isBrowserMode]);

    const handleImportSubmit = useCallback(async () => {
        if (isBrowserMode) {
            if (!importForm.file) {
                setImportErrors({ file: 'Please select a ZIP file to import.' });
                return;
            }
        } else {
            if (!importForm.selectedFileName) {
                setImportErrors({ selectedFileName: 'Please select a file to import.' });
                return;
            }
        }

        setIsImporting(true);
        setUploadPercent(0);

        pollIdsRef.current = { examIdentifier: 'pending', examYear: 'pending' };

        await resetImportProgress('pending', 'pending');
        startImportPolling();

        try {
            const result = await importSuperAdminExam(
                isBrowserMode ? importForm.file : null,
                null,
                null,
                ({ percent }) => setUploadPercent(percent),
                !isBrowserMode ? importForm.selectedFileName : null,
            );
            const successDetail =
                result?.message || 'Import completed successfully.';
            toastRef?.current?.show({ severity: 'success', summary: 'Imported', detail: successDetail });
            setImportDialogVisible(false);
            await refreshExamsAndSubjects();
        } catch (error) {
            const msg = error?.message || 'Import failed';
            toastRef?.current?.show({ severity: 'error', summary: 'Import Failed', detail: msg });
        } finally {
            setIsImporting(false);
            // Stop polling shortly after; gives the UI a moment to show "100%"
            // for users watching the bar at the end.
            setTimeout(() => resetImportPolling(), 1000);
        }
    }, [importForm, toastRef, refreshExamsAndSubjects, isBrowserMode, startImportPolling, resetImportPolling]);

    return {
        importDialogVisible,
        setImportDialogVisible,
        importForm,
        importErrors,
        importTouched,
        isImporting,
        uploadPercent,
        serverImportProgress,
        availableFiles,
        isFetchingFiles,
        openImportDialog,
        handleImportFormChange,
        handleImportFormBlur,
        handleImportSubmit,
    };
};
