import { useRef, useState, useCallback } from 'react';
import { Dialog } from 'primereact/dialog';
import { Button } from 'primereact/button';
import { InputText } from 'primereact/inputtext';
import { ProgressBar } from 'primereact/progressbar';
import { SelectButton } from 'primereact/selectbutton';
import { Dropdown } from 'primereact/dropdown';

const STAGE_LABELS = {
    not_started: 'Waiting…',
    preparing: 'Preparing',
    'streaming-import': 'Reading uploaded archive',
    'importing-metadata': 'Upserting database rows',
    'uploading-files': 'Restoring files to filestore',
    'upserting-tables': 'Upserting filestore table data',
    done: 'Import complete',
    failed: 'Import failed',
};

const formatBytes = (n) => {
    if (n == null || isNaN(n)) return '—';
    if (n < 1024) return `${n} B`;
    const units = ['KB', 'MB', 'GB', 'TB'];
    let v = n / 1024;
    let i = 0;
    while (v >= 1024 && i < units.length - 1) { v /= 1024; i++; }
    return `${v.toFixed(v >= 100 ? 0 : 1)} ${units[i]}`;
};

const modeOptions = [
    { label: 'Browser (File Upload)', value: 'browser', icon: 'pi pi-upload' },
    { label: 'Data Diode', value: 'data_diode', icon: 'pi pi-server' },
];

const modeItemTemplate = (option) => (
    <span className="export-import-mode-option">
        <i className={option.icon} />
        <span>{option.label}</span>
    </span>
);

const ImportExamDialog = ({
    visible,
    onHide,
    importForm,
    importErrors,
    isImporting,
    uploadPercent = 0,
    serverProgress = null,
    onFieldChange,
    onSubmit,
    mode = 'browser',
    onModeChange,
    availableFiles = [],
    isFetchingFiles = false,
}) => {
    const isBrowserMode = mode === 'browser';
    const fileInputRef = useRef(null);
    const readerRef = useRef(null);
    const [fileLoadPercent, setFileLoadPercent] = useState(null);

    const handleFileSelect = useCallback((file) => {
        if (!file) {
            if (readerRef.current) { readerRef.current.abort(); readerRef.current = null; }
            setFileLoadPercent(null);
            onFieldChange('file', null);
            return;
        }

        // Files > 500 MB: reading into memory is too costly — accept directly
        const MAX_READ = 500 * 1024 * 1024;
        if (file.size > MAX_READ) {
            onFieldChange('file', file);
            return;
        }

        setFileLoadPercent(0);
        const reader = new FileReader();
        readerRef.current = reader;

        reader.onprogress = (e) => {
            if (e.lengthComputable) {
                setFileLoadPercent(Math.round((e.loaded / e.total) * 100));
            }
        };
        reader.onload = () => {
            setFileLoadPercent(100);
            onFieldChange('file', file);
            readerRef.current = null;
            setTimeout(() => setFileLoadPercent(null), 600);
        };
        reader.onerror = () => {
            setFileLoadPercent(null);
            onFieldChange('file', file);
            readerRef.current = null;
        };

        reader.readAsArrayBuffer(file);
    }, [onFieldChange]);

    // Composite progress: while the upload is in flight (uploadPercent < 100) the
    // backend hasn't seen the file yet, so the bar tracks upload bytes alone. Once
    // the upload completes, the bar follows ProgressTracker's stage progression.
    const uploadDone = uploadPercent >= 100;
    const stage = serverProgress?.stage || (isImporting ? (uploadDone ? 'preparing' : 'uploading') : 'not_started');
    const stageLabel = STAGE_LABELS[stage] || (stage === 'uploading' ? 'Uploading archive' : stage);
    const compositePercent = !uploadDone ? uploadPercent : (serverProgress?.percent ?? 0);
    const failed = stage === 'failed';

    return (
    <Dialog
        header="Import Exam Data"
        visible={visible}
        onHide={() => !isImporting && onHide()}
        className="super-admin-dialog import-exam-dialog"
        style={{ width: '480px', maxWidth: '95vw' }}
        footer={
            <div className="dialog-footer-actions">
                <Button
                    label="Cancel"
                    className="btn-cancel"
                    onClick={onHide}
                    disabled={isImporting}
                />
                <Button
                    label={isImporting ? 'Importing...' : 'Import'}
                    icon={isImporting ? 'pi pi-spin pi-spinner' : 'pi pi-upload'}
                    className="btn-confirm"
                    onClick={onSubmit}
                    disabled={isImporting}
                />
            </div>
        }
    >
        <div className="dialog-form">
            {onModeChange && (
                <div className="export-import-mode-wrap">
                    <label className="export-import-mode-label">Mode</label>
                    <SelectButton
                        value={mode}
                        options={modeOptions}
                        onChange={(e) => e.value && onModeChange(e.value)}
                        allowEmpty={false}
                        itemTemplate={modeItemTemplate}
                        className="export-import-mode-toggle"
                        disabled={isImporting}
                        aria-label="Export/Import mode"
                    />
                </div>
            )}
            <p className="import-dialog-info">
                {isBrowserMode
                    ? 'Upload the exported ZIP file to import exam data.'
                    : 'Enter the exam details to import from the server.'}
            </p>

            {isImporting && (
                <div
                    className="import-progress-panel"
                    style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem', marginBottom: '0.75rem' }}
                >
                    <div style={{ fontWeight: 500 }}>{stageLabel}</div>
                    <ProgressBar
                        value={Math.max(0, Math.min(100, compositePercent))}
                        showValue
                        color={failed ? '#dc2626' : undefined}
                    />
                    {/* Browser → qpc upload (XHR native bytes) */}
                    {!uploadDone && (
                        <div style={{ fontSize: '0.85rem', color: '#666' }}>
                            Uploading file to server… {uploadPercent}%
                        </div>
                    )}

                    {/* DB upsert phase — no byte counter (no bytes flowing).
                        serverProgress.message already carries the detail like
                        "Master questions upserted (2500)". */}
                    {uploadDone && stage === 'importing-metadata' && (
                        <div style={{ fontSize: '0.85rem', color: '#666', fontStyle: 'italic' }}>
                            This may take a few minutes for large exams…
                        </div>
                    )}

                    {/* qpc → filestore file upload — dedicated sub-bar with live bytes */}
                    {uploadDone && stage === 'uploading-files' && (
                        <div
                            className="filestore-upload-sub"
                            style={{
                                marginTop: '0.25rem',
                                paddingTop: '0.5rem',
                                borderTop: '1px dashed #ddd',
                                display: 'flex',
                                flexDirection: 'column',
                                gap: '0.35rem',
                            }}
                        >
                            <div style={{ fontSize: '0.85rem', color: '#444', fontWeight: 500 }}>
                                Uploading files to filestore
                            </div>
                            {serverProgress?.totalBytes > 0 ? (
                                <>
                                    <ProgressBar
                                        value={Math.max(0, Math.min(100, Math.round(
                                            (serverProgress.processedBytes / serverProgress.totalBytes) * 100
                                        )))}
                                        showValue
                                    />
                                    <div style={{ fontSize: '0.8rem', color: '#666' }}>
                                        {formatBytes(serverProgress.processedBytes)} of {formatBytes(serverProgress.totalBytes)} uploaded
                                    </div>
                                </>
                            ) : (
                                <>
                                    <ProgressBar mode="indeterminate" style={{ height: '6px' }} />
                                    <div style={{ fontSize: '0.8rem', color: '#666' }}>
                                        {formatBytes(serverProgress?.processedBytes)} uploaded
                                    </div>
                                </>
                            )}
                        </div>
                    )}

                    {serverProgress?.message && (
                        <div style={{ fontSize: '0.85rem', color: '#666' }}>{serverProgress.message}</div>
                    )}
                </div>
            )}
            {isBrowserMode ? (
                <div className="form-row">
                    <div className="form-field" style={{ width: '100%' }}>
                        <label>Import ZIP File <span className="text-red-500">*</span></label>
                        <div className="file-upload-row">
                            <InputText
                                value={importForm.file ? importForm.file.name : ''}
                                placeholder="No file selected"
                                className="w-full"
                                readOnly
                                disabled={isImporting}
                            />
                            <input
                                ref={fileInputRef}
                                type="file"
                                accept=".zip"
                                style={{ display: 'none' }}
                                onChange={(e) => handleFileSelect(e.target.files[0] || null)}
                            />
                            <Button
                                type="button"
                                icon={importForm.file ? 'pi pi-times' : 'pi pi-upload'}
                                className="btn-file-upload"
                                onClick={() => {
                                    if (importForm.file) {
                                        handleFileSelect(null);
                                        fileInputRef.current.value = '';
                                    } else {
                                        fileInputRef.current.click();
                                    }
                                }}
                                disabled={isImporting}
                            />
                        </div>
                        {fileLoadPercent !== null && (
                            <div style={{ marginTop: '0.5rem' }}>
                                <ProgressBar value={fileLoadPercent} showValue style={{ height: '10px' }} />
                                <div style={{ fontSize: '0.82rem', color: '#666', marginTop: '0.25rem' }}>
                                    {fileLoadPercent < 100 ? `Reading file… ${fileLoadPercent}%` : 'File ready'}
                                </div>
                            </div>
                        )}
                    </div>
                </div>
            ) : (
                <div className="form-row">
                    <div className="form-field" style={{ width: '100%' }}>
                        <label>Select Export File <span className="text-red-500">*</span></label>
                        <Dropdown
                            value={importForm.selectedFileName || null}
                            options={availableFiles.map((f) => ({ label: f, value: f }))}
                            onChange={(e) => onFieldChange('selectedFileName', e.value)}
                            placeholder={isFetchingFiles ? 'Loading available files…' : availableFiles.length === 0 ? 'No export files found on server' : 'Select a file'}
                            className={`w-full ${importErrors.selectedFileName ? 'p-invalid' : ''}`}
                            disabled={isImporting || isFetchingFiles || availableFiles.length === 0}
                            filter
                            filterPlaceholder="Search files…"
                            emptyMessage="No export files found"
                        />
                        {importErrors.selectedFileName && (
                            <small className="p-error">{importErrors.selectedFileName}</small>
                        )}
                    </div>
                </div>
            )}
        </div>
    </Dialog>
    );
};

export default ImportExamDialog;
