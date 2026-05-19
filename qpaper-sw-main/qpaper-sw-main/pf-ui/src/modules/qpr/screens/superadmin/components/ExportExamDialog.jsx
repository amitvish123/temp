import { useState, useCallback, useMemo } from 'react';
import { Dialog } from 'primereact/dialog';
import { Button } from 'primereact/button';
import { SelectButton } from 'primereact/selectbutton';
import { Calendar } from 'primereact/calendar';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { InputText } from 'primereact/inputtext';
import { getAvailableExportFiles, downloadExportFile } from '@/modules/qpr/utils/superAdminApi';

const modeOptions = [
    { label: 'Browser(File Download)', value: 'browser', icon: 'pi pi-download' },
    { label: 'Data Diode', value: 'data_diode', icon: 'pi pi-server' },
];

const modeItemTemplate = (option) => (
    <span className="export-import-mode-option">
        <i className={option.icon} />
        <span>{option.label}</span>
    </span>
);


const ExportExamDialog = ({
    visible,
    onHide,
    exam,
    mode = 'browser',
    onModeChange,
    fromDate,
    toDate,
    onFromDateChange,
    onToDateChange,
    onConfirm,
    isExporting = false,
}) => {
    const [showServerFiles, setShowServerFiles] = useState(false);
    const [serverFiles, setServerFiles] = useState([]);
    const [isFetchingFiles, setIsFetchingFiles] = useState(false);
    const [downloadingFile, setDownloadingFile] = useState(null);
    const [downloadError, setDownloadError] = useState(null);
    const [searchTerm, setSearchTerm] = useState('');

    const filteredFiles = useMemo(() => {
        const q = searchTerm.trim().toLowerCase();
        const rows = serverFiles.map((f) => ({ name: f }));
        return q ? rows.filter((r) => r.name.toLowerCase().includes(q)) : rows;
    }, [serverFiles, searchTerm]);

    const handleBrowse = useCallback(async () => {
        if (showServerFiles) { setShowServerFiles(false); return; }
        setIsFetchingFiles(true);
        setDownloadError(null);
        try {
            const files = await getAvailableExportFiles();
            setServerFiles(files);
            setShowServerFiles(true);
        } catch {
            setServerFiles([]);
            setShowServerFiles(true);
        } finally {
            setIsFetchingFiles(false);
        }
    }, [showServerFiles]);

    const handleDownload = useCallback(async (fileName) => {
        setDownloadingFile(fileName);
        setDownloadError(null);
        try {
            await downloadExportFile(fileName);
        } catch {
            setDownloadError(fileName);
        } finally {
            setDownloadingFile(null);
        }
    }, []);

    const handleHide = () => {
        setShowServerFiles(false);
        setServerFiles([]);
        setSearchTerm('');
        setDownloadingFile(null);
        setDownloadError(null);
        onHide();
    };

    return (
        <Dialog
            header="Export Exam Data"
            visible={visible}
            onHide={() => !isExporting && handleHide()}
            className="super-admin-dialog export-exam-dialog"
            style={{ width: '620px', maxWidth: '95vw' }}
            footer={
                <div className="dialog-footer-actions">
                    <Button
                        label="Cancel"
                        className="btn-cancel"
                        onClick={handleHide}
                        disabled={isExporting}
                    />
                    <Button
                        label={isExporting ? 'Exporting…' : 'Export'}
                        icon={isExporting ? 'pi pi-spin pi-spinner' : 'pi pi-download'}
                        className="btn-confirm"
                        onClick={onConfirm}
                        disabled={isExporting}
                    />
                </div>
            }
        >
            <div className="dialog-form">
                <div className="export-import-mode-wrap">
                    <label className="export-import-mode-label">Mode</label>
                    <SelectButton
                        value={mode}
                        options={modeOptions}
                        onChange={(e) => e.value && onModeChange(e.value)}
                        allowEmpty={false}
                        itemTemplate={modeItemTemplate}
                        className="export-import-mode-toggle"
                        disabled={isExporting}
                        aria-label="Export/Import mode"
                    />
                </div>

                <div className="form-row two-cols">
                    <div className="form-field">
                        <label>From Date <span style={{ fontSize: '0.78rem', fontWeight: 400, color: '#94a3b8' }}>(optional)</span></label>
                        <Calendar
                            value={fromDate}
                            onChange={(e) => onFromDateChange(e.value)}
                            dateFormat="dd-mm-yy"
                            placeholder="DD-MM-YYYY"
                            showIcon
                            disabled={isExporting}
                            maxDate={toDate || undefined}
                        />
                    </div>
                    <div className="form-field">
                        <label>To Date <span style={{ fontSize: '0.78rem', fontWeight: 400, color: '#94a3b8' }}>(optional)</span></label>
                        <Calendar
                            value={toDate}
                            onChange={(e) => onToDateChange(e.value)}
                            dateFormat="dd-mm-yy"
                            placeholder="DD-MM-YYYY"
                            showIcon
                            disabled={isExporting}
                            minDate={fromDate || undefined}
                        />
                    </div>
                </div>

                {exam && (
                    <p className="import-dialog-info">
                        {mode === 'browser'
                            ? `Export "${exam.examName}" (${exam.examYear}) — the ZIP will be downloaded to your browser.`
                            : `Export "${exam.examName}" (${exam.examYear}) — the ZIP will be saved to the server's data diode folder.`}
                    </p>
                )}

                {/* Browse server files section */}
                <div style={{ marginTop: '0.75rem' }}>
                    <Button
                        type="button"
                        label={showServerFiles ? 'Hide Available Files' : 'Download from already available ready .zip files (Faster)'}
                        icon={isFetchingFiles ? 'pi pi-spin pi-spinner' : (showServerFiles ? 'pi pi-chevron-up' : 'pi pi-folder-open')}
                        className="p-button-outlined p-button-sm"
                        style={{ width: '100%', color: 'var(--primary-color)', borderColor: 'var(--primary-color)' }}
                        onClick={handleBrowse}
                        disabled={isFetchingFiles || !!downloadingFile}
                    />

                    {showServerFiles && (
                        <div style={{ marginTop: '0.6rem' }}>
                            <span className="p-input-icon-left w-full" style={{ marginBottom: '0.5rem', display: 'flex', alignItems: 'center', position: 'relative' }}>
                                <i className="pi pi-search" style={{ position: 'absolute', left: '0.75rem', color: '#94a3b8', zIndex: 1 }} />
                                <InputText
                                    value={searchTerm}
                                    onChange={(e) => setSearchTerm(e.target.value)}
                                    placeholder="Search files…"
                                    className="w-full"
                                    style={{ paddingLeft: '2.25rem' }}
                                />
                            </span>
                            <div style={{ maxHeight: '220px', overflowY: 'auto' }}>
                            <DataTable
                                value={filteredFiles}
                                dataKey="name"
                                className="console-datatable"
                                emptyMessage="No export files found."
                                size="small"
                            >
                                <Column
                                    field="name"
                                    header="File Name"
                                    sortable
                                    style={{ whiteSpace: 'normal', wordBreak: 'break-all', overflow: 'visible' }}
                                    body={(row) => (
                                        <span style={{ wordBreak: 'break-all', whiteSpace: 'normal' }}>{row.name}</span>
                                    )}
                                />
                                <Column
                                    header=""
                                    style={{ width: '60px', textAlign: 'center' }}
                                    body={(row) => (
                                        <Button
                                            type="button"
                                            icon={downloadingFile === row.name ? 'pi pi-spin pi-spinner' : 'pi pi-download'}
                                            className="p-button-text p-button-sm"
                                            style={{ color: 'var(--primary-color)', opacity: !!downloadingFile ? 0.5 : 1, cursor: !!downloadingFile ? 'not-allowed' : 'pointer' }}
                                            onClick={() => !downloadingFile && handleDownload(row.name)}
                                        />
                                    )}
                                />
                            </DataTable>
                            </div>

                            {downloadingFile && (
                                <div style={{ marginTop: '0.6rem', padding: '0.5rem 0.75rem', background: '#f0f9ff', border: '1px solid var(--primary-color)', borderRadius: '6px', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                                    <i className="pi pi-spin pi-spinner" style={{ color: 'var(--primary-color)', fontSize: '1rem' }} />
                                    <span style={{ fontSize: '0.82rem', color: '#334155', wordBreak: 'break-all' }}>
                                        Downloading <strong>{downloadingFile}</strong>…
                                    </span>
                                </div>
                            )}
                            {downloadError && !downloadingFile && (
                                <div style={{ marginTop: '0.5rem', fontSize: '0.82rem', color: '#dc2626' }}>
                                    <i className="pi pi-times-circle" style={{ marginRight: '0.4rem' }} />
                                    Download failed for <strong>{downloadError}</strong>. Try again.
                                </div>
                            )}
                        </div>
                    )}
                </div>
            </div>
        </Dialog>
    );
};

export default ExportExamDialog;
