import React, { useState, useRef, useEffect } from 'react';
import { useLocation, useNavigate, Navigate } from 'react-router-dom';
import { useSetAtom, useAtomValue } from 'jotai';
import { Dropdown } from 'primereact/dropdown';
import { InputText } from 'primereact/inputtext';
import { InputTextarea } from 'primereact/inputtextarea';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';
import { Checkbox } from 'primereact/checkbox'; // Added Checkbox import

import { objectionCartAtom, selectedSetAtom } from '@qpr/store/jotai/candidateAtoms';
import { getFileIcon } from '@/common/utils/file';
import { saveDraftObjection, uploadFileToStore, deleteFileFromStore, getContestDetail } from '@qpr/utils/candidateApi';
import './ObjectionForm.scss';

const ObjectionForm = () => {
    const navigate = useNavigate();
    const location = useLocation();
    const addToCart = useSetAtom(objectionCartAtom);
    const selectedSet = useAtomValue(selectedSetAtom);
    const toast = useRef(null);

    const question = location.state?.question;

    const selectedSubjectFromStorage = (() => {
        try { return localStorage.getItem('selectedSubject') || null; }
        catch { return null; }
    })();
    const selectedExamIdentifier = (() => {
        try { return localStorage.getItem('selectedExam') || null; }
        catch { return null; }
    })();
    const selectedExamYear = (() => {
        try { return localStorage.getItem('selectedExamYear') || null; }
        catch { return null; }
    })();

    // State - added 'sameAs' property
    const [selectedAnswer, setSelectedAnswer] = useState(null);
    const [explanation, setExplanation] = useState('');
    const [referenceSources, setReferenceSources] = useState([
        { id: 'ref-1', source: '', author: '', pageNum: '', file: null, fileName: '', fileStoreId: null, status: 'idle', isExpanded: true, sameAs: null },
        { id: 'ref-2', source: '', author: '', pageNum: '', file: null, fileName: '', fileStoreId: null, status: 'idle', isExpanded: true, sameAs: null },
        { id: 'ref-3', source: '', author: '', pageNum: '', file: null, fileName: '', fileStoreId: null, status: 'idle', isExpanded: true, sameAs: null }
    ]);
    const [isSaving, setIsSaving] = useState(false);
    const [isLoading, setIsLoading] = useState(false);

    // Fetch existing contest detail on mount and pre-fill form
    useEffect(() => {
        if (!question?.masterQnCode) return;

        const fetchContestDetail = async () => {
            setIsLoading(true);
            try {
                const data = await getContestDetail(question.masterQnCode, selectedExamIdentifier);

                // Pre-fill candidate option
                if (data.candidateOption) {
                    setSelectedAnswer(data.candidateOption);
                }

                // Pre-fill explanation/reason
                if (data.reason) {
                    setExplanation(data.reason);
                }

                // Pre-fill reference sources from files array
                if (data.files && data.files.length > 0) {
                    setReferenceSources(prev => prev.map((ref, index) => {
                        const fileData = data.files[index];
                        if (!fileData) return ref;

                        return {
                            ...ref,
                            source: fileData.source || '',
                            author: fileData.author || '',
                            pageNum: fileData.pageNum != null ? String(fileData.pageNum) : '',
                            fileName: fileData.fileName || '',
                            fileStoreId: fileData.fileStoreId || null,
                            status: fileData.fileStoreId ? 'success' : 'idle',
                        };
                    }));
                }
            } catch (error) {
                console.error('Error fetching contest detail:', error);
            } finally {
                setIsLoading(false);
            }
        };

        fetchContestDetail();
    }, [question?.masterQnCode]);

    // Config
    const MAX_CHARACTERS  = 1500;
    const MAX_REFERENCES = 3;
    const MAX_FILE_SIZE = 1048576; // 1MB
    const FILE_SIZE_LABEL = `${MAX_FILE_SIZE / 1048576}MB`;

    // Answer options - exclude official answer if it exists
    const baseOptions = [
        { label: 'Option A', value: 'A' },
        { label: 'Option B', value: 'B' },
        { label: 'Option C', value: 'C' },
        { label: 'Option D', value: 'D' },
        { label: 'None of these', value: 'N' },
    ];

    const hasOfficialAnswer = question?.officialAnswer && question.officialAnswer.trim() !== '';
    const answerOptions = hasOfficialAnswer 
        ? baseOptions.filter(opt => opt.value !== question.officialAnswer) 
        : baseOptions;

    const handleExplanationChange = (e) => {
        const val = e.target.value;
        if (val.length <= MAX_CHARACTERS || val.length < explanation.length) {
            setExplanation(val);
        }
    };

    const handleToggleExpand = (id) => {
        setReferenceSources(prev => prev.map(ref => 
            ref.id === id ? { ...ref, isExpanded: !ref.isExpanded } : ref
        ));
    };

    const handleReferenceChange = (id, field, value) => {
        setReferenceSources(prev => prev.map(ref => 
            ref.id === id ? { ...ref, [field]: value } : ref
        ));
    };

    const handleSameAsChange = (currentId, targetId) => {
        setReferenceSources(prev => prev.map(ref => 
            ref.id === currentId ? { ...ref, sameAs: targetId } : ref
        ));
    };

    // Helper to resolve the actual reference data if "same as" is checked
    // This supports chaining (e.g. Ref 3 -> Ref 2 -> Ref 1) automatically
    const getActualRef = (ref) => {
        if (!ref.sameAs) return ref;
        const target = referenceSources.find(r => r.id === ref.sameAs);
        return target ? getActualRef(target) : ref;
    };

    const ALLOWED_EXTENSIONS = ['.pdf', '.png', '.jpg', '.jpeg'];
    const ALLOWED_MIME_TYPES = ['application/pdf', 'image/png', 'image/jpeg'];

    const handleFileUpload = async (id, file) => {
        const ref = referenceSources.find(r => r.id === id);
        if (!ref) return;
        const actualRef = getActualRef(ref);

        const ext = '.' + file.name.split('.').pop().toLowerCase();
        if (!ALLOWED_EXTENSIONS.includes(ext) || !ALLOWED_MIME_TYPES.includes(file.type)) {
            toast.current?.show({ severity: 'error', summary: 'Invalid File Type', detail: `Only ${ALLOWED_EXTENSIONS.join(', ')} files are allowed.` });
            return;
        }

        if (file.size > MAX_FILE_SIZE) {
            toast.current?.show({ severity: 'error', summary: 'File Too Large', detail: `Maximum file size is ${FILE_SIZE_LABEL}.` });
            return;
        }

        if (!actualRef.source.trim() || !actualRef.author.trim()) {
            toast.current?.show({ severity: 'warn', summary: 'Reference Required', detail: 'Please enter source and author before uploading attachment.' });
            return;
        }

        setReferenceSources(prev => prev.map(r => 
            r.id === id ? { ...r, status: 'uploading', file: file, fileName: file.name } : r
        ));

        try {
            const response = await uploadFileToStore(file, selectedExamIdentifier, question.masterQnCode, 1);
            const filestoreId = response.filestore_id || response.filestoreId || null;
            const filename = response.filename || null;
            
            setReferenceSources(prev => prev.map(r => 
                r.id === id 
                    ? { ...r, fileStoreId: filestoreId, fileName: filename, status: 'success' }
                    : r
            ));
            toast.current?.show({ severity: 'success', summary: 'Uploaded', detail: 'File uploaded successfully.' });
        } catch (error) {
            console.error('Upload error:', error);
            setReferenceSources(prev => prev.map(r => 
                r.id === id 
                    ? { ...r, status: 'error', file: null, fileName: null, fileStoreId: null }
                    : r
            ));
            toast.current?.show({ severity: 'error', summary: 'Upload Failed', detail: error.message || 'Failed to upload file.' });
        }
    };

    const handleRemoveFile = async (id) => {
        const ref = referenceSources.find(r => r.id === id);
        if (ref && ref.status === 'uploading') return;

        const fileStoreId = ref?.fileStoreId;

        if (fileStoreId && selectedExamIdentifier) {
            try {
                await deleteFileFromStore(fileStoreId, selectedExamIdentifier);
                toast.current?.show({ severity: 'success', summary: 'Removed', detail: 'Attachment deleted successfully.' });
            } catch (error) {
                console.error('Delete attachment error:', error);
                toast.current?.show({
                    severity: 'error',
                    summary: 'Delete Failed',
                    detail: error.message || 'Failed to delete attachment. Please try again.',
                });
                return;
            }
        }

        handleReferenceChange(id, 'file', null);
        handleReferenceChange(id, 'fileName', null);
        handleReferenceChange(id, 'fileStoreId', null);
        handleReferenceChange(id, 'status', 'idle');
    };

    const handleSave = async () => {
        // Validation
        if (!selectedAnswer) {
            toast.current?.show({
                severity: 'error',
                summary: 'Preferred Option Required',
                detail: 'Please select your preferred option before submitting.'
            });
            return;
        }

        if (!explanation.trim()) {
            toast.current?.show({
                severity: 'error',
                summary: 'Explanation Required',
                detail: 'Please provide an explanation and justification before submitting.'
            });
            return;
        }

        // Validate using the resolved "actual" data
        const hasIncompleteReference = referenceSources.some(ref => {
            const actualRef = getActualRef(ref);
            return !actualRef.source || !actualRef.source.trim() || !actualRef.author || !actualRef.author.trim();
        });

        if (hasIncompleteReference) {
            toast.current?.show({
                severity: 'error',
                summary: 'Reference Details Missing',
                detail: `Book name and Author name are mandatory for all ${MAX_REFERENCES} reference sources. All attachments are required.`
            });
            return;
        }

        // All references must have an attachment (resolve sameAs to get actual ref)
        const missingAttachments = referenceSources.filter(ref => {
            const actualRef = getActualRef(ref);
            return !(actualRef.fileStoreId || actualRef.file);
        });
        if (missingAttachments.length > 0) {
            toast.current?.show({
                severity: 'error',
                summary: 'Attachments Required',
                detail: 'All 3 reference sources must have an attachment. Please upload a file for each reference source.'
            });
            return;
        }

        if (referenceSources.some(ref => ref.status === 'uploading')) {
            toast.current?.show({
                severity: 'info',
                summary: 'Please Wait',
                detail: 'Files are still uploading.'
            });
            return;
        }

        if (!question.masterQnCode) {
            toast.current?.show({ severity: 'error', summary: 'Error', detail: 'Question data is incomplete. Please go back and try again.' });
            return;
        }

        if (!selectedSet) {
            toast.current?.show({ severity: 'error', summary: 'Error', detail: 'Paper set not selected. Please go back and select a set.' });
            return;
        }

        setIsSaving(true);

        try {
            // Build API payload resolving any "sameAs" relationships
            const referenceSourcesForAPI = referenceSources.map(ref => {
                const actualRef = getActualRef(ref);
                return {
                    source: (actualRef.source || '').trim(),
                    author: (actualRef.author || '').trim(),
                    pageNum: actualRef.pageNum && String(actualRef.pageNum).trim()
                        ? (typeof actualRef.pageNum === 'string'
                            ? parseInt(actualRef.pageNum.trim(), 10) || actualRef.pageNum.trim()
                            : actualRef.pageNum)
                        : undefined,
                    fileName: actualRef.fileName || null,
                    fileStoreId: actualRef.fileStoreId || null,
                };
            });

            // Call API to save objection draft
            await saveDraftObjection({
                    masterQnCode: question.masterQnCode,
                    qnNum: question.qnNo ?? question.questionNumber ?? null,
                    set: selectedSet,
                    subject: selectedSubjectFromStorage || null,
                    examIdentifier: selectedExamIdentifier,
                    examYear: selectedExamYear,
                    candidateOption: selectedAnswer,
                    keyAnswer: question.officialAnswer || question.keyAnswer || '',
                    reason: explanation.trim(),
                    referenceSources: referenceSourcesForAPI,
                });

            const newObjection = {
                questionId: question.id,
                questionNumber: question.questionNumber,
                qnNum: question.qnNo ?? question.questionNumber ?? null,
                officialAnswer: question.officialAnswer,
                candidateAnswer: selectedAnswer,
                explanation: explanation,
                reference: referenceSourcesForAPI,
                masterQnCode: question.masterQnCode,
            };

            addToCart((prev) => {
                const filtered = prev.filter(item => item.questionId !== question.id);
                return [...filtered, newObjection];
            });

            toast.current?.show({
                severity: 'success',
                summary: 'Saved',
                detail: 'representation saved as draft successfully.'
            });

            setTimeout(() => navigate('/candidate/questions', {
                replace: true,
                state: { refresh: true, timestamp: Date.now() }
            }), 600);

        } catch (error) {
            const errorMessage = error.message || 'Failed to save representation. Please try again.';
            toast.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: errorMessage,
                life: 5000,
            });
            console.error('Error saving representation:', error);
        } finally {
            setIsSaving(false);
        }
    };

    if (!question) return <Navigate to="/candidate/dashboard" replace />;

    return (
        <div className="objection-page">
            <Toast ref={toast} />

            <div className="objection-card animate-fade-in">
                {/* 1. HEADER */}
                <div className="page-header">
                    <div className="header-left">
                        <Button icon="pi pi-arrow-left" className="p-button-rounded p-button-text p-button-plain mr-2" onClick={() => navigate(-1)} />
                        <h1>Represent Question</h1>
                    </div>
                </div>

                {/* 2. MAIN CONTENT */}
                {isLoading ? (
                    <div className="page-content" style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', padding: '3rem' }}>
                        <i className="pi pi-spin pi-spinner" style={{ fontSize: '2rem', marginRight: '0.75rem' }}></i>
                        <span>Loading representation details...</span>
                    </div>
                ) : (
                <div className="page-content">
                    <div className="question-section">
                        <h2 className="question-heading">Question No. {question.questionNumber}</h2>
                        {question.text || question.questionText ? (
                            <p className="question-text">{question.text || question.questionText}</p>
                        ) : null}
                        {hasOfficialAnswer && (
                            <div className="official-key-section">
                                <span className="key-label">Provisional Answer Key</span>
                                <span className="key-value">{question.officialAnswer}</span>
                            </div>
                        )}
                    </div>

                    <div className="form-section">
                        <label className="section-label">
                            Select your preferred Option
                            <span className="required-asterisk">*</span>
                        </label>
                        <div className="option-radio-group">
                            {answerOptions.map(opt => (
                                <label key={opt.value} className="radio-option">
                                    <input
                                        type="radio"
                                        name="candidateOption"
                                        value={opt.value}
                                        checked={selectedAnswer === opt.value}
                                        onChange={(e) => setSelectedAnswer(e.target.value)}
                                    />
                                    <span className="radio-label">{opt.label}</span>
                                </label>
                            ))}
                        </div>
                    </div>

                    <div className="upload-disclaimer" role="alert">
                        <i className="pi pi-exclamation-triangle disclaimer-icon"></i>
                        <div className="disclaimer-text">
                            <strong>Important:</strong> Representations that include your own name,
                            special symbols, or AI-generated content are
                            <strong> liable to be rejected</strong>. Please enter correct explanation and justification and upload only authentic
                            supporting documents from the cited reference source.
                        </div>
                    </div>

                    <div className="form-section">
                        <div className="section-header">
                            <label className="section-label">
                                Explanation & Justification
                                <span className="required-asterisk">*</span>
                            </label>
                            <span className="word-counter">
                                {explanation.length} / {MAX_CHARACTERS} chars
                            </span>
                        </div>

                        <InputTextarea
                            value={explanation}
                            onChange={handleExplanationChange}
                            placeholder="Write your message here..."
                            className="form-textarea"
                            rows={6}
                            autoResize
                        />
                    </div>

                    <div className="form-section">
                        <div className="section-header">
                            <div>
                                <label className="section-label">
                                    Reference Source
                                    <span className="required-asterisk">*</span>
                                </label>
                                <p className="section-subtitle">
                                    Please provide details for the references. 
                                    <span>
                                        (All {MAX_REFERENCES} references and attachments are mandatory)
                                    </span>
                                </p>
                            </div>
                        </div>

                        {referenceSources.map((ref, index) => {
                            // Resolve the actual reference data to display based on the 'sameAs' state
                            const actualRef = getActualRef(ref);
                            const isDisabled = !!ref.sameAs;

                            return (
                                <div key={ref.id} className="reference-source-item">
                                    <div 
                                        className="reference-header" 
                                        onClick={() => handleToggleExpand(ref.id)}
                                    >
                                        <div className="reference-title">
                                            <i 
                                                className={`pi ${ref.isExpanded ? 'pi-chevron-down' : 'pi-chevron-right'}`} 
                                            />
                                            <span>Reference source {index + 1}</span>
                                        </div>
                                    </div>

                                    {ref.isExpanded && (
                                        <div className="reference-content">
                                            
                                            {/* --- SAME AS SELECTIONS --- */}
                                            {index === 1 && (
                                                <div className="same-as-options flex align-items-center mb-3">
                                                    <Checkbox 
                                                        inputId={`same-as-ref1-${ref.id}`} 
                                                        checked={ref.sameAs === 'ref-1'} 
                                                        onChange={(e) => handleSameAsChange(ref.id, e.checked ? 'ref-1' : null)} 
                                                    />
                                                    <label htmlFor={`same-as-ref1-${ref.id}`} className="ml-2 cursor-pointer font-semibold text-color-secondary">Same as Reference 1</label>
                                                </div>
                                            )}
                                            {index === 2 && (
                                                <div className="same-as-options flex align-items-center mb-3">
                                                    <Checkbox 
                                                        inputId={`same-as-ref1-2-${ref.id}`} 
                                                        checked={ref.sameAs === 'ref-1'} 
                                                        onChange={(e) => handleSameAsChange(ref.id, e.checked ? 'ref-1' : null)} 
                                                    />
                                                    <label htmlFor={`same-as-ref1-2-${ref.id}`} className="ml-2 cursor-pointer font-semibold text-color-secondary">Same as Reference 1/2</label>
                                                </div>
                                            )}

                                            <div className="reference-fields">
                                                <div className="input-group">
                                                    <div className="input-label-row">
                                                        <label>Book name <span className="required-asterisk">*</span></label>
                                                        <span className="field-hint">{actualRef.source.length} / 50 chars</span>
                                                    </div>
                                                    <InputText
                                                        value={actualRef.source}
                                                        onChange={(e) => handleReferenceChange(ref.id, 'source', e.target.value)}
                                                        placeholder="Enter book or source name"
                                                        className="input-field"
                                                        maxLength={50}
                                                        disabled={isDisabled}
                                                    />
                                                </div>
                                                <div className="input-group">
                                                    <div className="input-label-row">
                                                        <label>Author Name <span className="required-asterisk">*</span></label>
                                                        <span className="field-hint">{actualRef.author.length} / 50 chars</span>
                                                    </div>
                                                    <InputText
                                                        value={actualRef.author}
                                                        onChange={(e) => handleReferenceChange(ref.id, 'author', e.target.value)}
                                                        placeholder="Enter author name"
                                                        className="input-field"
                                                        maxLength={50}
                                                        disabled={isDisabled}
                                                    />
                                                </div>
                                                <div className="input-group">
                                                    <div className="input-label-row">
                                                        <label>Page No.</label>
                                                        <span className="field-hint">Numeric</span>
                                                    </div>
                                                    <InputText
                                                        value={actualRef.pageNum}
                                                        onChange={(e) => {
                                                            const val = e.target.value;
                                                            if (val === '' || /^\d+$/.test(val)) {
                                                                handleReferenceChange(ref.id, 'pageNum', val);
                                                            }
                                                        }}
                                                        onKeyDown={(e) => {
                                                            if (!/[\d]/.test(e.key) && !['Backspace', 'Delete', 'ArrowLeft', 'ArrowRight', 'Tab'].includes(e.key)) {
                                                                e.preventDefault();
                                                            }
                                                        }}
                                                        placeholder="Enter page number"
                                                        className="input-field"
                                                        inputMode="numeric"
                                                        maxLength={10}
                                                        disabled={isDisabled}
                                                    />
                                                </div>
                                            </div>

                                            <div className="attachment-section">
                                                <label className="attachment-label">Attachments <span className="required-asterisk">*</span></label>
                                                {!(actualRef.fileStoreId || actualRef.fileName || actualRef.file) ? (
                                                    <div
                                                        className={`drop-zone ${actualRef.status === 'uploading' ? 'uploading' : ''}`}
                                                        style={{ 
                                                            opacity: isDisabled ? 0.6 : 1, 
                                                            cursor: isDisabled ? 'not-allowed' : 'pointer' 
                                                        }}
                                                        onClick={() => {
                                                            if (isDisabled) return;
                                                            if (!actualRef.source.trim() || !actualRef.author.trim()) {
                                                                toast.current?.show({ severity: 'warn', summary: 'Reference Required', detail: 'Enter source details first.' });
                                                                return;
                                                            }
                                                            document.getElementById(`file-input-${ref.id}`).click();
                                                        }}
                                                    >
                                                        <input 
                                                            id={`file-input-${ref.id}`} 
                                                            type="file" 
                                                            accept=".pdf,.png,.jpg,.jpeg" 
                                                            style={{ display: 'none' }}
                                                            onChange={(e) => e.target.files?.[0] && handleFileUpload(ref.id, e.target.files[0])}
                                                            disabled={isDisabled}
                                                        />
                                                        <div className="icon-wrapper"><i className="pi pi-cloud-upload"></i></div>
                                                        <div className="text-content">
                                                            <span className="primary-text">Click to Upload Proof</span>
                                                            <span className="secondary-text">Supported: .pdf, .png, .jpg, .jpeg (Max {FILE_SIZE_LABEL})</span>
                                                        </div>
                                                    </div>
                                                ) : (
                                                    <div className="file-attachment-item">
                                                        {(() => {
                                                            const fileName = actualRef.fileName || actualRef.file?.name || '';
                                                            const { iconClass, isImage, isPdf } = getFileIcon({ name: fileName });
                                                            const iconVariantClass = isPdf ? 'is-pdf' : isImage ? 'is-image' : 'is-generic';
                                                            
                                                            return (
                                                                <>
                                                                    <div className={`file-icon ${iconVariantClass}`}>
                                                                        <i className={iconClass}></i>
                                                                    </div>
                                                                    <div className="file-info">
                                                                        <span className="file-name">{fileName}</span>
                                                                        {actualRef.status === 'success' && (
                                                                            <span className="upload-status text-green-600">
                                                                                <i className="pi pi-check-circle" style={{ marginRight: '0.25rem' }}></i>
                                                                                Uploaded
                                                                            </span>
                                                                        )}
                                                                    </div>
                                                                    <div className="file-actions">
                                                                        {actualRef.status === 'uploading' ? (
                                                                            <i className="pi pi-spin pi-spinner text-primary"></i>
                                                                        ) : (
                                                                            !isDisabled && (
                                                                                <Button
                                                                                    icon="pi pi-trash"
                                                                                    className="p-button-rounded p-button-text p-button-danger btn-remove-file"
                                                                                    onClick={() => handleRemoveFile(ref.id)}
                                                                                />
                                                                            )
                                                                        )}
                                                                    </div>
                                                                </>
                                                            );
                                                        })()}
                                                    </div>
                                                )}
                                            </div>
                                        </div>
                                    )}
                                </div>
                            );
                        })}
                    </div>
                </div>
                )}

                {/* 3. FOOTER */}
                <div className="page-footer">
                    <Button
                        label="Cancel"
                        className="p-button-text btn-cancel"
                        onClick={() => navigate(-1)}
                        disabled={isSaving}
                    />
                    <Button
                        label={isSaving ? 'Saving...' : 'Save Draft'}
                        icon={isSaving ? 'pi pi-spinner pi-spin' : 'pi pi-check'}
                        className="btn-save"
                        onClick={handleSave}
                        disabled={isSaving || referenceSources.some(ref => ref.status === 'uploading')}
                    />
                </div>
            </div>
        </div>
    );
};

export default ObjectionForm;