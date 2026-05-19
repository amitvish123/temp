import React, { useState } from 'react';
import { useAtomValue } from 'jotai';
import { useNavigate, useLocation } from 'react-router-dom';
import { Button } from 'primereact/button';
import { Calendar } from 'primereact/calendar';
import { InputNumber } from 'primereact/inputnumber';
import { Chips } from 'primereact/chips';
import { SelectButton } from 'primereact/selectbutton';
import { generateReportPdf, generateAttachmentsPdf, generateAcknowledgementExcel, generateExpertReviewPdf } from '@qpr/utils/adminApi';
import { useTooltipTrigger } from '@/common/components/tooltip/useTooltipTrigger';
import {
    adminSelectedExamAtom,
    adminSelectedSubjectAtom,
} from '@qpr/store/jotai/adminAtoms';
import '../styles/ReportPage.scss';

// ─── Constants ────────────────────────────────────────────────────────────────
const REPORT_DEFS = [
    {
        id: 'report1',
        label: 'Report 1',
        title: 'Candidate Representation Report',
        description: 'Question-wise breakdown of candidate representation submissions',
        icon: 'pi pi-chart-bar',
    },
    {
        id: 'report2',
        label: 'Report 2',
        title: 'Expert Evaluation Report',
        description: "EVALUATION REPORT ON CANDIDATES' REPRESENTATION",
        icon: 'pi pi-users',
    },
    {
        id: 'report3',
        label: 'Report 3',
        title: 'Answer Key Report',
        description: 'Answer Key Report based on different sets',
        icon: 'pi pi-shield',
    },
    {
        id: 'report4',
        label: 'Report 4',
        title: 'Excel Report for Acknowledgement',
        description: 'Detailed acknowledgement status for candidate representations in Excel format.',
        icon: 'pi pi-file-excel', 
    },
];

const SELECTION_OPTIONS = [
    { label: 'All Questions', value: 'ALL' },
    { label: 'Single', value: 'SINGLE' },
    { label: 'Multiple', value: 'MULTIPLE' },
];

// ─── Shared PDF open/download helper ─────────────────────────────────────────
const openOrDownloadBlob = (blob, response) => {
    const disposition = response.headers.get('Content-Disposition');
    let filename = `report_${Date.now()}.pdf`;

    if (disposition) {
        const match = disposition.match(/filename[^;=\n]*=([^;\n]*)/);
        if (match?.[1]) {
            filename = match[1].trim().replace(/['"]/g, '');
        }
    }

    const url = URL.createObjectURL(blob);
    const newTab = window.open(url, '_blank');

    if (!newTab || newTab.closed || typeof newTab.closed === 'undefined') {
        const link = document.createElement('a');
        link.href = url;
        link.download = filename;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
    }

    setTimeout(() => URL.revokeObjectURL(url), 10_000);
};


//------ Download helper for Report 2
const forceDownloadBlob = (blob, response) => {

    const disposition = response.headers.get('Content-Disposition');

    let filename = `report_${Date.now()}.pdf`;

    if (disposition) {

        const match = disposition.match(/filename[^;=\n]*=([^;\n]*)/);

        if (match?.[1]) {
            filename = match[1].trim().replace(/['"]/g, '');
        }
    }

    const url = URL.createObjectURL(blob);

    const link = document.createElement('a');

    link.href = url;
    link.download = filename;

    document.body.appendChild(link);

    link.click();

    document.body.removeChild(link);

    setTimeout(() => URL.revokeObjectURL(url), 10000);
};

const extractBlob = async (response) => {
    const blob = response?.data ?? response;
    if (!blob || blob.type === 'application/json') {
        const text = await blob?.text?.();
        let message = 'Failed to generate report.';
        try {
            const json = JSON.parse(text);
            message = json?.message || json?.error || message;
        } catch {
            message = text || message;
        }
        throw new Error(message);
    }
    return blob;
};

// ─── API: Report PDF download ─────────────────────────────────────────────────
const downloadReportPdf = async (payload) => {
    const { blob, response } = await generateReportPdf(payload);
    openOrDownloadBlob(blob, response);
};

// ─── API: Attachments download ────────────────────────────────────────────────
// Returns 'empty' if backend signals no attachments (204 or zero-byte blob),
// returns 'downloaded' on success. Never throws for the empty case.
const downloadAttachments = async (payload) => {
    const { blob, response } = await generateAttachmentsPdf(payload);

    if (response.status === 204 || blob.size === 0) {
        return 'empty';
    }

    openOrDownloadBlob(blob, response);
    return 'downloaded';
};

// ─── Exam/Subject read-only context banner ────────────────────────────────────
const ExamContextBanner = ({ examIdentifier, subject }) => (
    <div className="rp-context-banner">
        <div className="rp-context-item">
            <span className="rp-context-label">
                <i className="pi pi-book" /> Exam
            </span>
            <span className="rp-context-value">{examIdentifier || '—'}</span>
        </div>
        <div className="rp-context-divider" />
        <div className="rp-context-item">
            <span className="rp-context-label">
                <i className="pi pi-tag" /> Subject
            </span>
            <span className="rp-context-value">{subject || '—'}</span>
        </div>
    </div>
);

// ─── Shared date fields ───────────────────────────────────────────────────────
const DateFields = ({ form, setForm }) => (
    <div className="rp-fields-grid">
        <div className="rp-field">
            <label>Start Date <span className="req">*</span></label>
            <Calendar
                value={form.startDate}
                onChange={(e) => setForm((p) => ({ ...p, startDate: e.value }))}
                dateFormat="yy-mm-dd"
                placeholder="YYYY-MM-DD"
                showIcon
                className="w-full"
                maxDate={form.endDate || undefined}
            />
        </div>
        <div className="rp-field">
            <label>End Date <span className="req">*</span></label>
            <Calendar
                value={form.endDate}
                onChange={(e) => setForm((p) => ({ ...p, endDate: e.value }))}
                dateFormat="yy-mm-dd"
                placeholder="YYYY-MM-DD"
                showIcon
                className="w-full"
                minDate={form.startDate || undefined}
            />
        </div>
    </div>
);

// ─── Question filter (ALL / SINGLE / MULTIPLE) ────────────────────────────────
const QuestionFilterFields = ({ form, setForm }) => (
    <div className="rp-question-filter">
        <div className="rp-field rp-field--full">
            <label>Question Filter</label>
            <SelectButton
                value={form.selectionType}
                options={SELECTION_OPTIONS}
                onChange={(e) =>
                    setForm((p) => ({
                        ...p,
                        selectionType: e.value || 'ALL',
                        singleQuestionNum: null,
                        questionNums: null,
                    }))
                }
                className="rp-sel-btn"
            />
        </div>

        {form.selectionType === 'SINGLE' && (
            <div className="rp-field">
                <label>Question Number <span className="req">*</span></label>
                <InputNumber
                    value={form.singleQuestionNum}
                    onValueChange={(e) => setForm((p) => ({ ...p, singleQuestionNum: e.value }))}
                    placeholder="e.g. 5"
                    min={1}
                    className="w-full"
                />
            </div>
        )}

        {form.selectionType === 'MULTIPLE' && (
            <div className="rp-field rp-field--full">
                <label>Question Numbers <span className="req">*</span></label>
                <Chips
                    value={form.questionNums?.map(String) || []}
                    onChange={(e) =>
                        setForm((p) => ({
                            ...p,
                            questionNums: (e.value || [])
                                .map((v) => parseInt(v, 10))
                                .filter((v) => !isNaN(v)),
                        }))
                    }
                    placeholder="Type a number and press Enter"
                    className="w-full"
                    allowDuplicate={false}
                />
                <span className="rp-hint">
                    <i className="pi pi-info-circle" /> Type each question number and press <kbd>Enter</kbd>
                </span>
            </div>
        )}
    </div>
);

// ─── Download Mode Options ────────────────────────────────────────────────────
const DOWNLOAD_MODE_OPTIONS = [
    {
        value: 'report-only',
        label: 'Report Only',
        desc: 'Download the report PDF without attachments',
        icon: 'pi pi-file-pdf',
    },
    {
        value: 'report-with-attachments',
        label: 'Report with Attachments',
        desc: 'Download the report PDF with attachments included',
        icon: 'pi pi-paperclip',
    },
];

// ─── Report 1 Form ────────────────────────────────────────────────────────────
const Report1Form = ({ examIdentifier, subject }) => {
    const [form, setForm] = useState({
        startDate: null,
        endDate: null,
        selectionType: 'ALL',
        singleQuestionNum: null,
        questionNums: null,
        downloadMode: 'report-only',
    });
    const [loadingReport, setLoadingReport]           = useState(false);
    const [loadingAttachments, setLoadingAttachments] = useState(false);
    const [error, setError]                           = useState('');
    // null | 'empty' | 'downloaded'
    const [attachmentStatus, setAttachmentStatus]     = useState(null);

    const fmt = (d) => {
    if (!d) return null;
    const year  = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day   = String(d.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
};

    const baseFields = () => ({
        reportType:        'report1',
        examIdentifier,
        subject,
        startDate:         fmt(form.startDate),
        endDate:           fmt(form.endDate),
        selectionType:     form.selectionType,
        singleQuestionNum: form.selectionType === 'SINGLE'   ? form.singleQuestionNum : null,
        questionNums:      form.selectionType === 'MULTIPLE' ? form.questionNums      : null,
    });

    // Wrap setForm to clear attachment status whenever filters change
    const handleFormChange = (updater) => {
        setAttachmentStatus(null);
        setForm(updater);
    };

    // POST /objections/pdf — attachAttachments: false | true
    const handleDownloadReport = async () => {
        setError('');
        setAttachmentStatus(null);
        setLoadingReport(true);
        try {
            await downloadReportPdf({
                ...baseFields(),
                attachAttachments: form.downloadMode === 'report-with-attachments',
            });
        } catch (err) {
            setError(err.message || 'Failed to generate report. Please try again.');
        } finally {
            setLoadingReport(false);
        }
    };

    // POST /objections/attachments — no attachAttachments field
    const handleDownloadAttachmentsOnly = async () => {
        setError('');
        setAttachmentStatus(null);
        setLoadingAttachments(true);
        try {
            const result = await downloadAttachments(baseFields());
            setAttachmentStatus(result); // 'empty' or 'downloaded'
        } catch (err) {
            setError(err.message || 'Failed to download attachments. Please try again.');
        } finally {
            setLoadingAttachments(false);
        }
    };

    const isValid =
        form.startDate &&
        form.endDate &&
        (form.selectionType === 'ALL' ||
            (form.selectionType === 'SINGLE' && form.singleQuestionNum) ||
            (form.selectionType === 'MULTIPLE' && form.questionNums?.length > 0));

    const isReportOnly = form.downloadMode === 'report-only';

    return (
        <div className="rp-form-body">
            <ExamContextBanner examIdentifier={examIdentifier} subject={subject} />
            <DateFields form={form} setForm={handleFormChange} />
            <QuestionFilterFields form={form} setForm={handleFormChange} />

            {/* ── Download Mode ── */}
            <div className="rp-download-mode">
                <span className="rp-download-mode__label">Download Option</span>
                <div className="rp-download-mode__options">
                    {DOWNLOAD_MODE_OPTIONS.map((opt) => (
                        <button
                            key={opt.value}
                            type="button"
                            className={`rp-mode-option ${form.downloadMode === opt.value ? 'rp-mode-option--active' : ''}`}
                            onClick={() => {
                                setAttachmentStatus(null);
                                setForm((p) => ({ ...p, downloadMode: opt.value }));
                            }}
                        >
                            <i className={opt.icon} />
                            <span className="rp-mode-option__title">{opt.label}</span>
                            <span className="rp-mode-option__desc">{opt.desc}</span>
                        </button>
                    ))}
                </div>
            </div>

            {/* ── Attachment status notices ── */}
            {attachmentStatus === 'empty' && (
                <div className="rp-attachment-notice rp-attachment-notice--empty">
                    <i className="pi pi-inbox" />
                    <div className="rp-attachment-notice__content">
                        <span className="rp-attachment-notice__title">No attachments found</span>
                        <span className="rp-attachment-notice__desc">
                            There are no representations found for the selected question.
                        </span>
                    </div>
                </div>
            )}

            {attachmentStatus === 'downloaded' && (
                <div className="rp-attachment-notice rp-attachment-notice--success">
                    <i className="pi pi-check-circle" />
                    <div className="rp-attachment-notice__content">
                        <span className="rp-attachment-notice__title">Attachments downloaded</span>
                        <span className="rp-attachment-notice__desc">
                            Attachments have been downloaded successfully.
                        </span>
                    </div>
                </div>
            )}

            {error && (
                <div className="rp-error-text">
                    <i className="pi pi-exclamation-circle" /> {error}
                </div>
            )}

            <div className="rp-form-footer">
                {isReportOnly && (
                    <Button
                        label="Download Attachments"
                        icon="pi pi-paperclip"
                        className="rp-btn-secondary"
                        onClick={handleDownloadAttachmentsOnly}
                        loading={loadingAttachments}
                        disabled={!isValid || loadingAttachments || loadingReport}
                    />
                )}
                <Button
                    label="Generate Report"
                    icon="pi pi-download"
                    className="rp-btn-generate"
                    onClick={handleDownloadReport}
                    loading={loadingReport}
                    disabled={!isValid || loadingReport || loadingAttachments}
                />
            </div>
        </div>
    );
};


// ─── Report 2 Form ────────────────────────────────────────────────────────────
const Report2Form = ({ examIdentifier, subject }) => {

    const [questionNums, setQuestionNums] = useState([]);
    const [generating, setGenerating] = useState(false);
    const [error, setError] = useState('');

    const handleGenerate = async () => {

        setError('');
        setGenerating(true);

        try {

            // generate separate PDF for each question
            for (const qNo of questionNums) {

                const { blob, response } = await generateExpertReviewPdf({
                    examIdentifier,
                    name: subject,
                    setANo: qNo,
                });

                forceDownloadBlob(blob, response);
            }

        } catch (err) {

            setError(err.message || 'Failed to generate report.');

        } finally {

            setGenerating(false);

        }
    };

    return (
        <div className="rp-form-body">

            <ExamContextBanner
                examIdentifier={examIdentifier}
                subject={subject}
            />

            <div className="rp-fields-grid">

                <div className="rp-field rp-field--full">

                    <label>
                        Question Numbers <span className="req">*</span>
                    </label>

                    <Chips
                        value={questionNums.map(String)}
                        onChange={(e) =>
                            setQuestionNums(
                                (e.value || [])
                                    .map((v) => parseInt(v, 10))
                                    .filter((v) => !isNaN(v))
                            )
                        }
                        placeholder="Type question number and press Enter"
                        className="w-full"
                        allowDuplicate={false}
                    />

                    <span className="rp-hint">
                        <i className="pi pi-info-circle" /> 
                        Type each question number and press <kbd>Enter</kbd>
                    </span>

                </div>

            </div>

            {/* Selected Questions Preview */}
            {questionNums.length > 0 && (
                <div className="rp-info-note">

                    <i className="pi pi-list" />

                    <span>
                        Selected Questions:
                        <strong> {questionNums.join(', ')} </strong>
                    </span>

                </div>
            )}

            {error && (
                <div className="rp-error-text">
                    <i className="pi pi-exclamation-circle" /> {error}
                </div>
            )}

            <div className="rp-form-footer">

                <Button
                    label="Generate Report"
                    icon="pi pi-download"
                    className="rp-btn-generate"
                    onClick={handleGenerate}
                    loading={generating}
                    disabled={questionNums.length === 0 || generating}
                />

            </div>

        </div>
    );
};

// ─── Report 3 Form ────────────────────────────────────────────────────────────
const Report3Form = ({ examIdentifier, subject }) => {
    const [loading, setLoading]   = useState(false);
    const [error, setError]       = useState('');
    const [maxMarks, setMaxMarks] = useState(null);

    const buildPayload = () => ({
        examIdentifier,
        subject,
        reportType: 'report3',
        maxMarks,
    });

    const handleGenerate = async () => {
        setError('');
        setLoading(true);
        try {
            await downloadReportPdf(buildPayload());
        } catch (err) {
            setError(err.message || 'Failed to generate report. Please try again.');
        } finally {
            setLoading(false);
        }
    };

    const isValid = !!examIdentifier && !!subject && maxMarks > 0;

    return (
        <div className="rp-form-body">
            <ExamContextBanner examIdentifier={examIdentifier} subject={subject} />

            <div className="rp-info-note">
                <i className="pi pi-info-circle" />
                <span>
                    This report generates the <strong>Answer Key</strong> for the selected
                    exam and subject. Enter the maximum marks below.
                </span>
            </div>

            <div className="rp-fields-grid rp-fields-grid--single">
                <div className="rp-field">
                    <label>Max Marks <span className="req">*</span></label>
                    <InputNumber
                    value={maxMarks}
                    onValueChange={(e) => setMaxMarks(e.value)}
                    onChange={(e) => {
                    // fires on every keystroke via the raw input
                    const raw = parseInt(e.originalEvent?.target?.value, 10);
                    if (!isNaN(raw) && raw > 0) setMaxMarks(raw);
    }}
    placeholder="e.g. 250"
    min={1}
    className="w-full"
/>
                </div>
            </div>

            {error && (
                <div className="rp-error-text">
                    <i className="pi pi-exclamation-circle" /> {error}
                </div>
            )}

            <div className="rp-form-footer">
                <Button
                    label="Generate Report"
                    icon="pi pi-download"
                    className="rp-btn-generate"
                    onClick={handleGenerate}
                    loading={loading}
                    disabled={!isValid || loading}
                />
            </div>
        </div>
    );
};

// ─── Report 4 Form (Excel Acknowledgement) ────────────────────────────────────
const Report4Form = ({ examIdentifier, subject }) => {
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');

    const handleGenerate = async () => {
        setError('');
        setLoading(true);
        try {
            // 1. Call the API function
            // This function now handles the naming AND the download internally
            const { blob, response } = await generateAcknowledgementExcel({
                examIdentifier,
                subject
            });

            // 2. DO NOT call openOrDownloadBlob(blob, response) here anymore!
            // That helper is what was creating the second file with the random name.
            console.log("Excel generated successfully via adminApi");

        } catch (err) {
            console.error("Download Error:", err);
            setError(err.message || 'Failed to generate excel report.');
        } finally {
            setLoading(false);
        }
    };

    const isValid = !!examIdentifier && !!subject;

    return (
        <div className="rp-form-body">
            <ExamContextBanner examIdentifier={examIdentifier} subject={subject} />

            <div className="rp-info-note" style={{ background: '#e8f5e9', borderLeft: '4px solid #4caf50', padding: '1rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                <i className="pi pi-file-excel" style={{ color: '#2e7d32', fontSize: '1.2rem' }} />
                <span>
                    This report generates the <strong>Acknowledgement Details</strong> in Excel format. 
                    No additional configuration is required.
                </span>
            </div>

            {error && (
                <div className="rp-error-text" style={{ color: 'red', marginTop: '1rem' }}>
                    <i className="pi pi-exclamation-circle" /> {error}
                </div>
            )}

            <div className="rp-form-footer" style={{ marginTop: '2rem' }}>
                <Button
                    label="Generate Excel Report"
                    icon="pi pi-download"
                    className="rp-btn-generate"
                    style={{ background: '#2e7d32', borderColor: '#2e7d32', color: 'white' }}
                    onClick={handleGenerate}
                    loading={loading}
                    disabled={!isValid || loading}
                />
            </div>
        </div>
    );
};
// ─── Report Card (selection tile) ────────────────────────────────────────────
const ReportCard = ({ def, selected, onClick }) => (
    <button
        className={`rp-report-card rp-report-card--${def.id} ${selected ? 'rp-report-card--selected' : ''}`}
        onClick={() => onClick(def.id)}
        type="button"
    >
        <div className="rp-card-icon-wrap">
            <i className={def.icon} />
        </div>
        <div className="rp-card-body">
            <span className="rp-card-label">{def.label}</span>
            <span className="rp-card-title">{def.title}</span>
            <span className="rp-card-desc">{def.description}</span>
        </div>
        <div className={`rp-card-check ${selected ? 'rp-card-check--visible' : ''}`}>
            <i className="pi pi-check" />
        </div>
    </button>
);

// ─── Main Page ────────────────────────────────────────────────────────────────
const FORM_MAP = {
    report1: Report1Form,
    report2: Report2Form,
    report3: Report3Form,
    report4: Report4Form,
};

const ReportPage = () => {
    const navigate = useNavigate();
    const location = useLocation();
    const fromSuperAdmin = location.state?.from === 'super-admin';
    const fromViewer = location.state?.from === 'viewer' || location.pathname.startsWith('/viewer');

    const examIdentifier = useAtomValue(adminSelectedExamAtom);
    const subject        = useAtomValue(adminSelectedSubjectAtom);
    const hasContext     = !!examIdentifier && !!subject;

    const [activeReport, setActiveReport] = useState(null);

    const backTooltipLabel = fromViewer
        ? 'Back to Representation Status'
        : fromSuperAdmin
            ? 'Back to Representation Details'
            : 'Home';
    const homeTooltip = useTooltipTrigger(backTooltipLabel, {
        position: 'bottom',
        offset: 22,
    });

    const backTarget = fromViewer
        ? { path: '/viewer/representation-status', state: undefined }
        : fromSuperAdmin
            ? { path: '/super-admin', state: { tab: 'contest-details' } }
            : { path: '/admin/', state: undefined };
    const backIcon = fromViewer || fromSuperAdmin ? 'pi pi-arrow-left' : 'pi pi-home';
    const backLabel = fromViewer || fromSuperAdmin ? 'Back' : 'Home';

    const handleCardClick = (id) =>
        setActiveReport((prev) => (prev === id ? null : id));

    const activeDef  = REPORT_DEFS.find((d) => d.id === activeReport);
    const ActiveForm = activeReport ? FORM_MAP[activeReport] : null;

    return (
        <div className="rp-page">
            <div className="rp-page-header">
                <div className="rp-page-header-left">
                    <h1><i className="pi pi-file-export" /> Reports</h1>
                    <p>Select a report to configure and generate.</p>
                </div>
                <div className="rp-page-header-actions">
                    <Button
                        icon={backIcon}
                        className="p-button-text btn-icon"
                        onClick={() => {
                            homeTooltip.hide();
                            navigate(backTarget.path, backTarget.state ? { state: backTarget.state } : undefined);
                        }}
                        onMouseEnter={homeTooltip.show}
                        onMouseLeave={homeTooltip.hide}
                        label={backLabel}
                    />
                </div>
            </div>

            {!hasContext && (
                <div className="rp-no-context-banner">
                    <i className="pi pi-info-circle" />
                    <span>
                        No exam or subject selected.{' '}
                        <button
                            type="button"
                            className="rp-link-btn"
                            onClick={() => navigate(backTarget.path, backTarget.state ? { state: backTarget.state } : undefined)}
                        >
                            {fromViewer ? 'Go back to Representation Status' : fromSuperAdmin ? 'Go back to Representation Details' : 'Go to Exam & Subject Selection'}
                        </button>{' '}
                        to set them first.
                    </span>
                </div>
            )}

            <div className="rp-step-label"><span>1</span> Select Report</div>
            <div className="rp-cards-grid">
                {REPORT_DEFS.map((def) => (
                    <ReportCard
                        key={def.id}
                        def={def}
                        selected={activeReport === def.id}
                        onClick={handleCardClick}
                    />
                ))}
            </div>

            <div className="rp-step-label"><span>2</span> Configure &amp; Generate</div>

            {!activeReport ? (
                <div className="rp-empty-state">
                    <i className="pi pi-arrow-up" />
                    <p>Select a report above to see its configuration options.</p>
                </div>
            ) : (
                <div className={`rp-form-panel rp-form-panel--${activeReport}`}>
                    <div className="rp-form-panel-header">
                        <div className="rp-form-panel-icon">
                            <i className={activeDef.icon} />
                        </div>
                        <div>
                            <div className="rp-form-panel-title">{activeDef.title}</div>
                            <div className="rp-form-panel-sub">{activeDef.description}</div>
                        </div>
                    </div>
                    <ActiveForm examIdentifier={examIdentifier || ''} subject={subject || ''} />
                </div>
            )}
        </div>
    );
};

export default ReportPage;