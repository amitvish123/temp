import React, { useRef, useState, useEffect } from 'react';
import { useAtom, useAtomValue } from 'jotai';
import { useNavigate, Navigate } from 'react-router-dom';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { DataView } from 'primereact/dataview';
import { Toast } from 'primereact/toast';
import { Dialog } from 'primereact/dialog';
import ConfirmDialog from '@/common/components/ConfirmDialog';
import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';

// Services
import { getDraftContests, submitContests, downloadFile, deleteCandidateContest } from '@/modules/qpr/utils/candidateApi'; 

// Adjust paths
import { objectionCartAtom, selectedSetAtom } from '@/modules/qpr/store/jotai/candidateAtoms';
import { FullPageSpinner } from '@/common/components/FullPageSpinner';
import './ReviewSummary.scss';

// MIME type from filename so the browser displays in-tab instead of downloading
const getMimeType = (fileName) => {
    if (!fileName) return 'application/octet-stream';
    const ext = fileName.split('.').pop()?.toLowerCase();
    const map = { pdf: 'application/pdf', jpg: 'image/jpeg', jpeg: 'image/jpeg', png: 'image/png', gif: 'image/gif', webp: 'image/webp' };
    return map[ext] || 'application/octet-stream';
};

// --- SUB-COMPONENT: Attachment Button (View + optional Download) ---
const AttachmentButton = ({ file, isDownloading, onView, onDownload }) => {
    const viewTooltip = useTooltipTrigger('View in new tab', { position: 'bottom', offset: 23 });
    const downloadTooltip = useTooltipTrigger('Download', { position: 'bottom', offset: 23 });

    return (
        <span className="attachment-actions">
            <Button
                icon={isDownloading ? "pi pi-spin pi-spinner" : "pi pi-eye"}
                className="p-button-rounded p-button-text p-button-sm btn-attachment btn-view"
                onClick={(e) => {
                    e.stopPropagation();
                    viewTooltip.hide();
                    if (!isDownloading) onView(file.fileStoreId, file.fileName);
                }}
                onMouseEnter={viewTooltip.show}
                onMouseLeave={viewTooltip.hide}
            />
            <Button
                icon="pi pi-download"
                className="p-button-rounded p-button-text p-button-sm btn-attachment btn-download"
                onClick={(e) => {
                    e.stopPropagation();
                    downloadTooltip.hide();
                    if (!isDownloading) onDownload(file.fileStoreId, file.fileName);
                }}
                onMouseEnter={downloadTooltip.show}
                onMouseLeave={downloadTooltip.hide}
            />
        </span>
    );
};

const ReviewSummary = () => {
    // --- HOOKS ---
    const navigate = useNavigate();
    const [cart, setCart] = useAtom(objectionCartAtom);
    const selectedSet = useAtomValue(selectedSetAtom);
    const toast = useRef(null);

    // --- LOCAL STATE ---
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [isLoading, setIsLoading] = useState(true);
    const [downloadingId, setDownloadingId] = useState(null);
    const [expandedRows, setExpandedRows] = useState(null);
    const [rawDraftContests, setRawDraftContests] = useState([]);
    const [submitSuccessRedirecting, setSubmitSuccessRedirecting] = useState(false);
    const [showConfirmDialog, setShowConfirmDialog] = useState(false);
    const [confirmCheckboxChecked, setConfirmCheckboxChecked] = useState(false);
    const [fileViewDialog, setFileViewDialog] = useState({ visible: false, url: null, type: null });
    const [deleteConfirm, setDeleteConfirm] = useState({ visible: false, masterQnCode: null, questionNumber: null });

    // --- RESPONSIVE STATE ---
    const [isDesktop, setIsDesktop] = useState(window.innerWidth >= 1024);
    const [expandedMobileCards, setExpandedMobileCards] = useState({});

    useEffect(() => {
        const handleResize = () => setIsDesktop(window.innerWidth >= 1024);
        window.addEventListener('resize', handleResize);
        return () => window.removeEventListener('resize', handleResize);
    }, []);

    const toggleMobileExplanation = (id) => {
        setExpandedMobileCards(prev => ({ ...prev, [id]: !prev[id] }));
    };

    // Selected exam context from localStorage
    const selectedSubject = (() => {
        try { return localStorage.getItem('selectedSubject') || null; } catch { return null; }
    })();
    const selectedExamIdentifier = (() => {
        try { return localStorage.getItem('selectedExam') || null; } catch { return null; }
    })();
    const selectedExamYear = (() => {
        try { return localStorage.getItem('selectedExamYear') || null; } catch { return null; }
    })();

    // --- API INTEGRATION: FETCH DRAFTS ---
    useEffect(() => {
        const fetchDrafts = async () => {
            try {
                setIsLoading(true);
                const response = await getDraftContests(selectedSubject, selectedExamIdentifier, selectedExamYear);

                // Map Backend API Response
                const mappedData = response.map(item => ({
                    id: item.id,
                    questionId: item.masterQnCode,
                    questionNumber: item.qnNum || item.questionNo || '0',
                    set: item.set || '-',
                    officialAnswer: item.keyAnswer,
                    candidateAnswer: item.candidateOption,
                    explanation: item.reason,
                    subject: item.subject,

                    references: (item.files && item.files.length > 0)
                        ? item.files.map((f) => ({
                            title: f.source,
                            author: f.author,
                            page: f.pageNum,
                            fileStoreId: f.fileStoreId,
                            fileName: f.fileName,
                            fileSize: f.fileSize
                        }))
                        : []
                }));

                setCart(mappedData);
                setRawDraftContests(response);
            } catch (error) {
                console.error("Failed to fetch drafts", error);
                toast.current?.show({ severity: 'error', summary: 'Error', detail: 'Failed to load draft representations.' });
            } finally {
                setIsLoading(false);
            }
        };

        if (selectedSet) {
            fetchDrafts();
        }
    }, [selectedSet, selectedSubject, setCart]);

    // --- GUARD ---
    if (!selectedSet) {
        return <Navigate to="/candidate/dashboard" replace />;
    }

    // --- LOGIC ---
    const handleRemove = (masterQnCode, questionNumber = null) => {
        setDeleteConfirm({ visible: true, masterQnCode, questionNumber });
    };

    const handleConfirmDelete = async () => {
        const masterQnCode = deleteConfirm.masterQnCode;
        if (!masterQnCode) return;

        try {
            await deleteCandidateContest(masterQnCode);
            setCart((prev) => prev.filter(item => item.questionId !== masterQnCode));
            toast.current?.show({
                severity: 'success',
                summary: 'Deleted',
                detail: 'Representation deleted successfully.',
                life: 4000,
            });
            setDeleteConfirm({ visible: false, masterQnCode: null, questionNumber: null });
        } catch (error) {
            console.error('Delete contest failed', error);
            toast.current?.show({
                severity: 'error',
                summary: 'Delete Failed',
                detail: error.message || 'Failed to delete representation.',
                life: 5000,
            });
        }
    };

    const handleViewAttachment = async (fileStoreId, fileName) => {
        if (!fileStoreId) return;
        try {
            setDownloadingId(fileStoreId);
            const blob = await downloadFile(fileStoreId);
            const type = blob.type && blob.type !== 'application/octet-stream' ? blob.type : getMimeType(fileName);
            const viewBlob = type !== blob.type ? new Blob([blob], { type }) : blob;
            const url = window.URL.createObjectURL(viewBlob);
            
            // Show in dialog instead of new window
            setFileViewDialog({ visible: true, url, type, fileName });
        } catch (e) {
            console.error('View error:', e);
            toast.current?.show({ 
                severity: 'error', 
                summary: 'Failed to load attachment',
                detail: e.message || 'An error occurred',
                life: 5000
            });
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

    const handleDownloadAttachment = async (fileStoreId, fileName) => {
        if (!fileStoreId) return;
        try {
            setDownloadingId(fileStoreId);
            const blob = await downloadFile(fileStoreId);
            const url = window.URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url;
            a.download = fileName || 'attachment';
            document.body.appendChild(a);
            a.click();
            document.body.removeChild(a);
            window.URL.revokeObjectURL(url);
        } catch (e) {
            console.error('Download error:', e);
            toast.current?.show({ 
                severity: 'error', 
                summary: 'Download failed',
                detail: e.message || 'An error occurred',
                life: 5000
            });
        } finally {
            setDownloadingId(null);
        }
    };

    // --- SUBMISSION HANDLER ---
    const processSubmission = async () => {
        try {
            setIsSubmitting(true);
            const cartIds = new Set(cart.map((c) => c.id));
            const contestsToSubmit = rawDraftContests
                .filter((raw) => cartIds.has(raw.id))
                .map((item) => ({
                    ...item,
                    isDraft: false,
                    status: 'SUBMITTED',
                    submittedAt: new Date().toISOString(),
                }));

            const payload = {
                examIdentifier: selectedExamIdentifier,
                examYear: selectedExamYear,
                contests: contestsToSubmit,
            };
            await submitContests(payload);

            toast.current?.show({ severity: 'success', summary: 'Success', detail: 'Representation submitted successfully' });

            const summaryData = {
                examName: 'UPSC CSE 2024',
                set: selectedSet,
                totalQuestions: cart.length,
                submittedOn: new Date(),
                referenceId: `ACK-${Date.now().toString().slice(-6)}`
            };

            setSubmitSuccessRedirecting(true);

            setTimeout(() => {
                navigate('/candidate/success', { state: summaryData });
            }, 800);

        } catch (error) {
            console.error("Submission failed", error);
            toast.current?.show({ severity: 'error', summary: 'Error', detail: error.message || 'Failed to submit representations.' });
        } finally {
            setIsSubmitting(false);
        }
    };

    const handleSubmit = () => {
        setShowConfirmDialog(true);
    };

    // --- TEMPLATES ---

    // 1. Reference Column Template (Book + Author + Attachment Icon)
    const referenceColumnTemplate = (rowData, index) => {
        const ref = rowData.references && rowData.references[index];
        if (!ref || (!ref.title && !ref.author)) return <span className="text-gray-400">-</span>;

        const isDownloading = downloadingId === ref.fileStoreId;

        return (
            <div className="reference-cell">
                <div className="ref-info">
                    {ref.title && <span className="ref-source" title={ref.title}>{ref.title}</span>}
                    {(ref.author || ref.page) && (
                        <span className="ref-details">
                            {ref.author}{ref.page ? `, p.${ref.page}` : ''}
                        </span>
                    )}
                </div>

                {/* Attachment Button Component */}
                {ref.fileStoreId && (
                    <AttachmentButton
                        file={ref}
                        isDownloading={isDownloading}
                        onView={handleViewAttachment}
                        onDownload={handleDownloadAttachment}
                    />
                )}
            </div>
        );
    };

    const explTemplate = (rowData) => rowData.explanation ? (
        <div className="truncate-wrapper">
            <span className="text-content">{rowData.explanation}</span>
        </div>
    ) : <span className="text-gray-400 text-sm">None</span>;

    const seriesTemplate = (d) => <div className="badge-box text-700">{d.set || '-'}</div>;
    const keyTemplate = (d) => <div className="badge-box text-700">{d.officialAnswer}</div>;
    const claimTemplate = (d) => <div className="badge-box text-blue-600">{d.candidateAnswer}</div>;

    const actionTemplate = (d) => {
        const removeTooltip = useTooltipTrigger('Remove', { position: 'right', offset: 12 });
        return (
            <Button
                icon="pi pi-trash"
                rounded
                text
                severity="danger"
                disabled={isSubmitting}
                onClick={() => {
                    removeTooltip.hide();
                    handleRemove(d.questionId, d.questionNumber);
                }}
                onMouseEnter={removeTooltip.show}
                onMouseLeave={removeTooltip.hide}
            />
        );
    };

    // --- ROW EXPANSION TEMPLATE ---
    const rowExpansionTemplate = (data) => {
        const hasReferences = data.references && data.references.length > 0;

        return (
            <div className="expansion-content">
                <div className="expansion-card explanation-card">
                    <h5 className="expansion-header">Your Explanation</h5>
                    <p className="explanation-text">
                        {data.explanation || 'No explanation provided.'}
                    </p>
                </div>

                <div className="expansion-card references-card">
                    <h5 className="expansion-header">References &amp; Proofs</h5>
                    {hasReferences ? (
                        <div className="ref-card-list">
                            {data.references.map((ref, i) => {
                                const isDownloading = downloadingId === ref.fileStoreId;

                                const refLine = [
                                    ref.title || ref.fileName || 'Reference',
                                    ref.author ? `by ${ref.author}` : null,
                                    ref.page ? `p.${ref.page}` : null,
                                ]
                                    .filter(Boolean)
                                    .join(' · ');

                                return (
                                    <div key={i} className="ref-card">
                                        <span className="ref-card-index">{i + 1}.</span>
                                        <span className="ref-card-line" title={refLine}>
                                            {refLine}
                                        </span>
                                        <span className="ref-card-action">
                                            {ref.fileStoreId ? (
                                                <span className="ref-card-actions">
                                                    <button
                                                        type="button"
                                                        className="ref-card-view"
                                                        onClick={() =>
                                                            !isDownloading &&
                                                            handleViewAttachment(ref.fileStoreId, ref.fileName)
                                                        }
                                                        title="View in new tab"
                                                    >
                                                        {isDownloading ? (
                                                            <i className="pi pi-spin pi-spinner" />
                                                        ) : (
                                                            <i className="pi pi-eye" />
                                                        )}
                                                    </button>
                                                    <button
                                                        type="button"
                                                        className="ref-card-download"
                                                        onClick={() =>
                                                            !isDownloading &&
                                                            handleDownloadAttachment(ref.fileStoreId, ref.fileName)
                                                        }
                                                        title={`Download ${ref.fileName || 'attachment'}`}
                                                    >
                                                        <i className="pi pi-download" />
                                                    </button>
                                                </span>
                                            ) : (
                                                <span className="ref-card-placeholder" aria-hidden="true" />
                                            )}
                                        </span>
                                    </div>
                                );
                            })}
                        </div>
                    ) : (
                        <span className="no-ref-text">No references provided.</span>
                    )}
                </div>
            </div>
        );
    };

    // --- MOBILE DATA VIEW TEMPLATE ---
    const mobileItemTemplate = (data) => {
        const isExpanded = expandedMobileCards[data.questionId];

        return (
            <div className="mobile-card">
                <div className="mobile-card-header">
                    <span className="q-no">Q. {data.questionNumber}</span>
                    <Button
                        icon="pi pi-trash"
                        className="p-button-rounded p-button-text p-button-danger"
                        onClick={() => handleRemove(data.questionId)}
                        disabled={isSubmitting}
                    />
                </div>

                <div className="mobile-card-body">
                    <div className="mobile-row">
                        <span className="mobile-label">Series</span>
                        <div className="mobile-value"><div className="badge-box text-700">{data.set || '-'}</div></div>
                    </div>
                    <div className="mobile-row">
                        <span className="mobile-label">Key</span>
                        <div className="mobile-value">{keyTemplate(data)}</div>
                    </div>
                    <div className="mobile-row">
                        <span className="mobile-label">Claim</span>
                        <div className="mobile-value">{claimTemplate(data)}</div>
                    </div>

                    {[0, 1, 2].map(index => {
                        const ref = data.references && data.references[index];
                        if (!ref) return null; // Hide empty references in mobile view to save space
                        return (
                            <div className="mobile-row" key={`ref-${index}`}>
                                <span className="mobile-label">Ref {index + 1}</span>
                                <div className="mobile-value">{referenceColumnTemplate(data, index)}</div>
                            </div>
                        );
                    })}

                    <div className="mobile-explanation-section">
                        <div
                            className="explanation-toggle"
                            onClick={() => toggleMobileExplanation(data.questionId)}
                        >
                            <span>Explanation</span>
                            <i className={isExpanded ? "pi pi-chevron-up" : "pi pi-chevron-down"}></i>
                        </div>

                        {isExpanded && (
                            <div className="explanation-content">
                                {data.explanation || <span className="text-gray-400 italic">No explanation provided.</span>}
                            </div>
                        )}
                    </div>
                </div>
            </div>
        );
    };

    // --- RENDER ---
    if (isLoading) {
        return <div className="summary-container p-8"><FullPageSpinner /></div>;
    }

    if (submitSuccessRedirecting) {
        return (
            <div className="summary-container flex flex-column align-items-center justify-content-center gap-3 p-8">
                <FullPageSpinner />
                <span className="text-color-secondary">Submission successful. Redirecting...</span>
            </div>
        );
    }

    return (
        <div className="summary-container">
            <Toast ref={toast} />

            {/* Confirmation Dialog */}
            <ConfirmDialog
                visible={showConfirmDialog}
                onHide={() => {
                    if (!isSubmitting) {
                        setShowConfirmDialog(false);
                        setConfirmCheckboxChecked(false);
                    }
                }}
                title="Confirm Submission"
                message="By proceeding, I hereby confirm that:"
                notes={[
                    "I have carefully read, understood, and agreed to all the Terms and Conditions governing this examination/representation.",
                    "I am participating in this examination honestly and without any fraudulent, unlawful, or malicious intent.",
                    "I will not upload, submit, or transmit any content that is irrelevant, inappropriate, abusive, harmful, misleading, malicious, or unrelated to the question raised.",
                    "I understand that any submission made with intent that deviates from the purpose of the examination — including but not limited to uploading disruptive, fraudulent, or extraneous content — will result in strict action, which may include disqualification, cancellation of results, suspension, banning from future examinations, and/or other appropriate legal or disciplinary measures.",
                    "I understand that only one submission is permitted.",
                    "I understand that representations that include my own name, special symbols, or AI-generated content are liable to be rejected. I will provide correct explanations and justifications and will upload only authentic supporting documents from the cited reference sources.",
                    "I understand and accept that once the submission is completed and submitted, it cannot be modified, edited, or withdrawn under any circumstances."
                    
                ]}
                cancelLabel="Cancel"
                confirmLabel="Submit"
                onConfirm={processSubmission}
                loading={isSubmitting}
                confirmationCheckboxLabel="I confirm that the information and content submitted by me are genuine, relevant, and in accordance with the rules of this examination."
                confirmationChecked={confirmCheckboxChecked}
                onConfirmationCheckChange={(e) => setConfirmCheckboxChecked(e.checked)}
            />

            {/* Delete Confirmation Dialog */}
            <ConfirmDialog
                visible={deleteConfirm.visible}
                onHide={() => setDeleteConfirm({ visible: false, masterQnCode: null, questionNumber: null })}
                title="Confirm delete"
                message={`Are you sure you want to delete this representation${deleteConfirm.questionNumber ? ` for Question ${deleteConfirm.questionNumber}` : ''}?`}
                notes={[]}
                cancelLabel="Cancel"
                confirmLabel="Delete"
                onConfirm={handleConfirmDelete}
                loading={false}
                showCloseIcon={true}
                variant="danger"
            />

            {/* Header */}
            <div className="summary-header">
                <div className="header-left">
                    <h2>Review & Submit</h2>
                    <span className="subtitle">Representing <strong>{cart.length}</strong> questions</span>
                </div>
                <Button
                    label="Add New Representation"
                    icon="pi pi-plus"
                    text
                    onClick={() => navigate('/candidate/questions')}
                    disabled={isSubmitting}
                />
            </div>

            {/* Main Card */}
            <div className="summary-card">
                {isDesktop ? (
                    <DataTable
                        value={cart}
                        className="summary-table"
                        expandedRows={expandedRows}
                        onRowToggle={(e) => setExpandedRows(e.data)}
                        rowExpansionTemplate={rowExpansionTemplate}
                        dataKey="questionId"
                        scrollable
                        scrollHeight="flex"
                    >
                        <Column expander style={{ width: '3rem' }} frozen />
                        <Column field="questionNumber" header="No." className="col-id" frozen />
                        <Column header="Series" body={seriesTemplate} className="col-series col-center" />

                        <Column header="Key" body={keyTemplate} className="col-key col-center" />
                        <Column header="Claim" body={claimTemplate} className="col-claim col-center" />
                        <Column header="Explanation" body={explTemplate} className="col-expl " />

                        {/* 3 Reference Columns with Attachments */}
                        <Column header="Reference 1" body={(row) => referenceColumnTemplate(row, 0)} />
                        <Column header="Reference 2" body={(row) => referenceColumnTemplate(row, 1)} />
                        <Column header="Reference 3" body={(row) => referenceColumnTemplate(row, 2)} />

                        <Column header="Remove" body={actionTemplate} className="col-action col-center" alignFrozen="right" frozen />
                    </DataTable>
                ) : (
                    <DataView value={cart} itemTemplate={mobileItemTemplate} className="mobile-dataview" />
                )}

                <div className="action-bar">
                    <div className="total-info">
                        Total Representations: <strong>{cart.length}</strong>
                    </div>
                    <div className="buttons">
                        <Button
                            label="Cancel"
                            className="btn-cancel"
                            onClick={() => navigate('/candidate/questions')}
                            disabled={isSubmitting}
                        />
                        <Button
                            label={isSubmitting ? "Submitting..." : "Submit All"}
                            icon={isSubmitting ? "pi pi-spin pi-spinner" : "pi pi-check"}
                            className="btn-submit"
                            onClick={handleSubmit}
                            disabled={isSubmitting}
                            loading={isLoading}
                        />
                    </div>
                </div>
            </div>

            {/* File Viewer Dialog */}
            <Dialog
                visible={fileViewDialog.visible}
                onHide={handleCloseFileViewer}
                style={{ width: '90vw', height: '90vh' }}
                maximizable
                modal
                contentStyle={{ 
                    height: 'calc(90vh - 60px)', 
                    padding: 0, 
                    overflow: 'auto',
                    display: 'flex',
                    alignItems: 'flex-start',
                    justifyContent: 'center',
                    backgroundColor: '#f5f5f5',
                    paddingTop: '1rem'
                }}
                header={
                    <div style={{ textAlign: 'center', fontSize: '0.9rem', fontWeight: '500' }}>
                        {fileViewDialog.fileName || 'File Preview'}
                    </div>
                }
            >
                {fileViewDialog.url && (
                    fileViewDialog.type?.startsWith('image/') ? (
                        <img
                            src={fileViewDialog.url}
                            alt={fileViewDialog.fileName || 'Preview'}
                            style={{ 
                                maxWidth: '100%', 
                                maxHeight: 'calc(100% - 1rem)',
                                objectFit: 'contain'
                            }}
                        />
                    ) : (
                        <iframe
                            src={fileViewDialog.url}
                            style={{ 
                                width: '100%', 
                                height: '100%', 
                                border: 'none',
                                display: 'block'
                            }}
                            title="File Preview"
                        />
                    )
                )}
            </Dialog>
        </div>
    );
};

export default ReviewSummary;