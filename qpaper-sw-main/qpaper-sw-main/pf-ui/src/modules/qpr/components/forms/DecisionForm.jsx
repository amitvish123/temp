/**
 * DecisionForm Component
 * A highly reusable, standardized form for capturing Expert and Approver decisions.
 * Supports file uploads, character limits, conditional fields, and pre-filling 
 * existing draft/submitted data.
 * @component
 */
import React, { useState, useEffect, useRef } from 'react';
import { Button } from 'primereact/button';
import { InputTextarea } from 'primereact/inputtextarea';
import { SelectButton } from 'primereact/selectbutton';
import { Dropdown } from 'primereact/dropdown';
import { Checkbox } from 'primereact/checkbox';
import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';

// Component Imports (Adjust paths as necessary)
import AttachmentButton from '@/common/components/AttachmentButton/AttachmentButton';
import FileViewerDialog from '@/common/components/FileViewerDialog';

import './DecisionForm.scss';
import { uploadAttachmentFile, deleteAdminFile } from '@/modules/qpr/utils/adminApi';
import { downloadFile } from '@/modules/qpr/utils/sharedApi'; // Add this for download/view
import ConfirmDialog from '@/common/components/ConfirmDialog';

// Helper to prevent browsers from auto-downloading files in iframes
const getMimeType = (fileName) => {
    if (!fileName) return 'application/pdf'; // safe fallback
    const ext = fileName.split('.').pop()?.toLowerCase();
    const map = { pdf: 'application/pdf', jpg: 'image/jpeg', jpeg: 'image/jpeg', png: 'image/png' };
    return map[ext] || 'application/pdf';
};

const ALLOWED_FILE_TYPES = ['application/pdf', 'image/jpeg', 'image/png'];
const ALLOWED_EXTENSIONS = ['.pdf', '.jpg', '.jpeg', '.png'];
const MAX_FILE_SIZE = 1 * 1024 * 1024; // 1 MB

const hasValidFileType = (file) => {
    if (!file) return false;
    const ext = '.' + (file.name || '').split('.').pop()?.toLowerCase();
    return ALLOWED_FILE_TYPES.includes(file.type) || ALLOWED_EXTENSIONS.includes(ext);
};

const getDownloadFileName = (fileName, blob) => {
    const base = (fileName && fileName !== 'Attached Document') ? fileName : 'attachment';
    if (fileName && fileName.includes('.')) return fileName;
    const ext = blob?.type === 'application/pdf' ? '.pdf'
        : blob?.type === 'image/jpeg' ? '.jpg'
        : blob?.type === 'image/png' ? '.png'
        : '';
    return base.replace(/\.[^.]+$/, '') + (ext || '');
};

const DecisionForm = ({
    officialAnswer,
    options,
    onSubmit,
    toastRef,
    // --- Configurable Props ---
    headerTitle = "Decision",
    decisionLabel = "Final Action",
    remarksLabel = "Remarks",
    remarksPlaceholder = "Provide a detailed explanation...",
    submitLabel = "Submit",
    showTerms = false,
    submitIcon = "pi pi-check-circle",
    // --- Data Hydration Prop ---
    initialData = null,
    // --- Upload context ---
    masterQnCode = null,
    // --- Immediate attachment update callback ---
    onAttachmentUpdate = null,
}) => {
    // ==========================================
    // STATE MANAGEMENT
    // ==========================================
    const [decision, setDecision] = useState(null);
    const [newKey, setNewKey] = useState(null);
    const [remarks, setRemarks] = useState('');
    const [fileData, setFileData] = useState(null);
    const [isUploading, setIsUploading] = useState(false);
    const [termsAccepted, setTermsAccepted] = useState(false);

    // Viewer & Download state
    const [fileViewDialog, setFileViewDialog] = useState({ visible: false, url: null, type: null, fileName: null });
    const [downloadingId, setDownloadingId] = useState(null);

    const [isDeleting, setIsDeleting] = useState(false);
    const [deleteConfirm, setDeleteConfirm] = useState({ visible: false, fileStoreId: null });

    const fileInputRef = useRef(null);
    const userClearedAttachmentRef = useRef(false);
    const userClearedFileStoreIdRef = useRef(null);

    // ==========================================
    // TOOLTIPS & CONSTANTS
    // ==========================================
    const removeFileTooltip = useTooltipTrigger('Remove file', { position: 'left', offset: 16 });

    const isUnsetKey = (officialAnswer || '').trim().toUpperCase() === 'X';
    const actionOptions = [
        ...(isUnsetKey ? [] : [{ label: 'No Change', value: 'NO_CHANGE', icon: 'pi pi-check' }]),
        { label: 'Incorrect Key', value: 'CHANGE_KEY', icon: 'pi pi-pencil' },
        { label: 'Drop Question', value: 'DROP', icon: 'pi pi-trash' }
    ];

    // ==========================================
    // EFFECTS & LIFECYCLE
    // ==========================================

    useEffect(() => {
        if (initialData) {
            if (initialData.decision) {
                setDecision(initialData.decision);
            } else if (initialData.recommendedOption) {
                setDecision('CHANGE_KEY');
            }

            if (initialData.recommendedOption) {
                setNewKey(initialData.recommendedOption);
            }

            if (initialData.remarks) {
                setRemarks(initialData.remarks);
            }

            const fileId = initialData.fileStoreId || initialData.filestoreId || initialData.filestore_id;
            const fileName = initialData.fileName || initialData.filename || 'Attached Document';

            if (fileId) {
                if (userClearedAttachmentRef.current && userClearedFileStoreIdRef.current === fileId) {
                    return;
                }
                if (userClearedAttachmentRef.current && userClearedFileStoreIdRef.current !== fileId) {
                    userClearedAttachmentRef.current = false;
                    userClearedFileStoreIdRef.current = null;
                }
                setFileData({
                    name: fileName,
                    fileStoreId: fileId
                });
            }
        }
    }, [initialData]);

    // ==========================================
    // HANDLERS
    // ==========================================

    const handleFileSelect = async (e) => {
        if (!e.target.files || e.target.files.length === 0) return;

        if (fileData) {
            toastRef.current?.show({ severity: 'warn', summary: 'Limit Reached', detail: 'Only one file allowed. Please remove existing file first.' });
            e.target.value = null;
            return;
        }

        const selectedFile = e.target.files[0];
        if (!hasValidFileType(selectedFile)) {
            toastRef.current?.show({
                severity: 'error',
                summary: 'Invalid File Type',
                detail: 'Only PDF, JPG, JPEG, and PNG files are allowed.'
            });
            e.target.value = null;
            return;
        }

        if (selectedFile.size > MAX_FILE_SIZE) {
            toastRef.current?.show({
                severity: 'error',
                summary: 'File Too Large',
                detail: 'Maximum allowed file size is 1 MB.'
            });
            e.target.value = null;
            return;
        }

        setIsUploading(true);

        try {
            const response = await uploadAttachmentFile(selectedFile, masterQnCode, 1);
            const uploadedId = response.filestore_id || response.fileStoreId;

            if (!uploadedId) throw new Error("Upload successful but no ID returned");

            setFileData({
                name: selectedFile.name,
                fileStoreId: uploadedId
            });

            // Immediately save attachment to DB
            if (onAttachmentUpdate) {
                await onAttachmentUpdate({ masterQnCode, fileStoreId: uploadedId, fileName: selectedFile.name });
            }

            toastRef.current?.show({ severity: 'success', summary: 'Upload Successful', detail: 'File uploaded and saved.' });
        } catch (error) {
            console.error("Upload error", error);
            toastRef.current?.show({ severity: 'error', summary: 'Upload Failed', detail: error.message || 'File failed to upload.' });
        } finally {
            setIsUploading(false);
            e.target.value = null;
        }
    };

    const promptRemoveFile = () => {
        setDeleteConfirm({ visible: true, fileStoreId: fileData?.fileStoreId ?? null });
    };

    const handleRemoveFileConfirmed = async () => {
        const { fileStoreId } = deleteConfirm;
        setDeleteConfirm({ visible: false, fileStoreId: null });

        if (fileStoreId && masterQnCode) {
            try {
                setIsDeleting(true);
                await deleteAdminFile(masterQnCode, fileStoreId);

                // Immediately clear attachment in DB
                if (onAttachmentUpdate) {
                    await onAttachmentUpdate({ masterQnCode, fileStoreId: null, fileName: null });
                }

                toastRef.current?.show({ severity: 'success', summary: 'Deleted', detail: 'Attachment deleted successfully.' });
            } catch (err) {
                console.error('Delete file error:', err);
                toastRef.current?.show({ severity: 'error', summary: 'Delete Failed', detail: err.message || 'Could not delete the file.' });
                return;
            } finally {
                setIsDeleting(false);
            }
        }

        userClearedAttachmentRef.current = true;
        userClearedFileStoreIdRef.current = fileStoreId;
        setFileData(null);
    };

    // --- Viewer & Downloader Handlers ---
    const handleViewAttachment = async (fileStoreId, fileName) => {
        if (!fileStoreId) return;
        try {
            setDownloadingId(fileStoreId);
            const blob = await downloadFile(fileStoreId);

            let detectedType = blob.type && blob.type !== 'application/octet-stream'
                ? blob.type
                : '';

            // If backend sent a generic binary type, try to sniff common signatures (PNG/JPEG/PDF)
            if (!detectedType) {
                try {
                    const headerSlice = blob.slice(0, 8);
                    const buffer = await headerSlice.arrayBuffer();
                    const bytes = new Uint8Array(buffer);

                    const isPng =
                        bytes[0] === 0x89 &&
                        bytes[1] === 0x50 && // 'P'
                        bytes[2] === 0x4E && // 'N'
                        bytes[3] === 0x47;   // 'G'

                    const isJpeg =
                        bytes[0] === 0xFF &&
                        bytes[1] === 0xD8 &&
                        bytes[2] === 0xFF;

                    const isPdf =
                        bytes[0] === 0x25 && // '%'
                        bytes[1] === 0x50 && // 'P'
                        bytes[2] === 0x44 && // 'D'
                        bytes[3] === 0x46;   // 'F';

                    if (isPng) {
                        detectedType = 'image/png';
                    } else if (isJpeg) {
                        detectedType = 'image/jpeg';
                    } else if (isPdf) {
                        detectedType = 'application/pdf';
                    }
                } catch (sigErr) {
                    console.warn('Failed to sniff file type, falling back to filename-based mime', sigErr);
                }
            }

            if (!detectedType) {
                detectedType = getMimeType(fileName);
            }

            const viewBlob = detectedType && detectedType !== blob.type
                ? new Blob([blob], { type: detectedType })
                : blob;

            const url = window.URL.createObjectURL(viewBlob);
            setFileViewDialog({ visible: true, url, type: viewBlob.type, fileName });
        } catch (e) {
            console.error('View error:', e);
            toastRef.current?.show({
                severity: 'error',
                summary: 'Preview failed',
                detail: 'This file could not be previewed. It may be in an unsupported format or corrupted. You can remove it and upload a valid PDF or image (PDF, JPG, PNG), or download it.'
            });
        } finally {
            setDownloadingId(null);
        }
    };

    const handleDownloadAttachment = async (fileStoreId, fileName) => {
        if (!fileStoreId) return;
        try {
            setDownloadingId(fileStoreId);
            const blob = await downloadFile(fileStoreId);
            const downloadName = getDownloadFileName(fileName, blob);
            const url = window.URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url;
            a.download = downloadName;
            document.body.appendChild(a);
            a.click();
            document.body.removeChild(a);
            window.URL.revokeObjectURL(url);
        } catch (e) {
            console.error('Download error:', e);
            toastRef.current?.show({ severity: 'error', summary: 'Download failed', detail: e.message });
        } finally {
            setDownloadingId(null);
        }
    };

    const handleCloseFileViewer = () => {
        if (fileViewDialog.url) {
            window.URL.revokeObjectURL(fileViewDialog.url);
        }
        setFileViewDialog({ visible: false, url: null, type: null, fileName: null });
    };

    const validateAndSubmit = () => {
        if (!decision || !remarks.trim()) return;

        onSubmit({
            decision,
            newKey: decision === 'CHANGE_KEY' ? newKey : null,
            remarks: remarks.trim(),
        });
    };

    // ==========================================
    // VALIDATION LOGIC
    // ==========================================
    const isSubmitDisabled =
        !decision ||                                    // Must have a decision
        !remarks.trim() ||                              // Must have remarks
        (decision === 'CHANGE_KEY' && !newKey) ||       // If changing key, must select new key
        (showTerms && !termsAccepted) ||                // If terms shown, must accept
        isUploading;                                    // Cannot submit while uploading

    // ==========================================
    // RENDER
    // ==========================================
    return (
        <div className="decision-form-card">
            <div className="form-header">
                {headerTitle}
            </div>

            <div className="current-key-display">
                <span className="label">Provisional Answer Key</span>
                <span className="key-badge">{officialAnswer || '-'}</span>
            </div>

            <div className="field">
                <label className="field-label">
                    <span>{decisionLabel} <span className="text-red-500">*</span></span>
                </label>
                <SelectButton
                    value={decision}
                    options={actionOptions}
                    onChange={(e) => {
                        setDecision(e.value);
                        if (e.value !== 'CHANGE_KEY') {
                            setNewKey(null);
                        }
                    }}
                    optionLabel="label"
                    className="action-select-button"
                />
            </div>

            {decision === 'CHANGE_KEY' && (
                <div className="field fade-in mt-large">
                    <label className="field-label">
                        <span>Select Correct Option <span className="text-red-500">*</span></span>
                    </label>
                    <Dropdown
                        value={newKey}
                        options={options}
                        onChange={(e) => setNewKey(e.value)}
                        optionLabel="label"
                        placeholder="Choose New Answer"
                        className="w-full new-key-dropdown"
                    />
                </div>
            )}

            <div className="field mt-large">
                <label className="field-label">
                    <span>{remarksLabel} <span className="text-red-500">*</span></span>
                    <span className={`char-counter ${remarks.length === 8000 ? 'limit-reached' : ''}`}>
                        {remarks.length}/8000
                    </span>
                </label>
                <InputTextarea
                    value={remarks}
                    onChange={(e) => setRemarks(e.target.value)}
                    rows={6}
                    maxLength={8000}
                    placeholder={remarksPlaceholder}
                    className="w-full custom-textarea"
                />
            </div>

            <div className="field mt-large">
                <label className="field-label">
                    <span>Attachment (Optional)</span>
                    <span className="text-xs text-500 font-normal">
                        {fileData ? '1' : '0'}/1
                    </span>
                </label>

                <input
                    type="file"
                    ref={fileInputRef}
                    style={{ display: 'none' }}
                    onChange={handleFileSelect}
                    accept=".pdf,.jpg,.jpeg,.png"
                />

                <div className="custom-file-upload">
                    {fileData ? (
                        <div className="selected-files-list mb-2">
                            <div className="selected-file-item">
                                <div className="file-info">
                                    <i className="pi pi-file text-primary mr-2" />
                                    <span className="file-name">{fileData.name}</span>
                                </div>
                                <div className="file-actions">
                                    {/* --- New Reusable Component --- */}
                                    <AttachmentButton
                                        file={{ fileStoreId: fileData.fileStoreId, fileName: fileData.name }}
                                        isDownloading={downloadingId === fileData.fileStoreId}
                                        onView={handleViewAttachment}
                                        onDownload={handleDownloadAttachment}
                                    />
                                    <Button
                                        type="button"
                                        icon="pi pi-trash"
                                        label="Remove"
                                        className="p-button-rounded p-button-text p-button-danger p-button-sm btn-remove-file m-0"
                                        onClick={(e) => {
                                            e.preventDefault();
                                            e.stopPropagation();
                                            removeFileTooltip.hide();
                                            promptRemoveFile();
                                        }}
                                        onMouseEnter={removeFileTooltip.show}
                                        onMouseLeave={removeFileTooltip.hide}
                                        disabled={isDeleting}
                                        aria-label="Remove attachment"
                                    />
                                </div>
                            </div>
                        </div>
                    ) : (
                        <div
                            className={`upload-drop-zone ${isUploading ? 'is-uploading' : ''}`}
                            onClick={() => !isUploading && fileInputRef.current.click()}
                        >
                            <i className={`pi ${isUploading ? 'pi-spin pi-spinner' : 'pi-cloud-upload'} drop-zone-icon`} />
                            <div className="drop-zone-text">
                                <span className="drop-zone-primary">
                                    {isUploading ? 'Uploading...' : 'Click to Upload Document'}
                                </span>
                                <span className="drop-zone-secondary">PDF, JPG, JPEG, PNG &middot; Max 1 MB</span>
                            </div>
                        </div>
                    )}
                </div>
            </div>

            {showTerms && (
                <div className="field checkbox-field">
                    <div className="terms-container">
                        <Checkbox
                            inputId="terms"
                            checked={termsAccepted}
                            onChange={e => setTermsAccepted(e.checked)}
                            className="custom-checkbox"
                        />
                        <label htmlFor="terms" className="terms-label">
                            I confirm that I have <strong>read all candidate submissions</strong> and supporting documents carefully before submitting this expert opinion.
                        </label>
                    </div>
                </div>
            )}

            <div className="form-footer">
                <Button
                    label={submitLabel}
                    icon={submitIcon}
                    onClick={validateAndSubmit}
                    disabled={isSubmitDisabled}
                    className="w-full p-button-lg btn-publish"
                />
            </div>

            {/* --- Reusable File Viewer --- */}
            <FileViewerDialog
                visible={fileViewDialog.visible}
                url={fileViewDialog.url}
                type={fileViewDialog.type}
                fileName={fileViewDialog.fileName}
                onHide={handleCloseFileViewer}
            />

            <ConfirmDialog
                visible={deleteConfirm.visible}
                onHide={() => setDeleteConfirm({ visible: false, fileStoreId: null })}
                title="Delete Attachment"
                message="Are you sure you want to delete this attachment? This action cannot be undone."
                confirmLabel="Delete"
                cancelLabel="Cancel"
                confirmButtonClassName="p-button-danger"
                onConfirm={handleRemoveFileConfirmed}
                loading={isDeleting}
            />
        </div>
    );
};

export default DecisionForm;