import React, { useState, useEffect, useRef } from 'react';
import { Dialog } from 'primereact/dialog';
import { Dropdown } from 'primereact/dropdown';
import { MultiSelect } from 'primereact/multiselect';
import { Button } from 'primereact/button';
import { Image } from 'primereact/image';
import { Toast } from 'primereact/toast';
import '../styles/AssignmentDialog.scss';

// --- API ---
import { getUsersByRole, assignExpert, assignApprover, uploadAdminImage, deleteAdminFile, linkQuestionFile } from '@qpr/utils/adminApi';
import { downloadFile } from '@/modules/qpr/utils/sharedApi';
import ConfirmDialog from '@/common/components/ConfirmDialog';

/**
 * Helper to extract username from user object
 * Tries various possible fields for username
 */
const extractUsername = (user) => {
    if (!user) return null;
    // Try various possible fields for username
    return user.username || user.userName || user.name || user.email || user.loginId || null;
};

/**
 * Helper to extract user ID from user object
 * Tries various possible fields for ID
 */
const extractUserId = (user) => {
    if (!user) return null;
    return user.id || user.userId || user.uuid || user.expertId || null;
};
/**
 * Common Template for User Dropdown Items
 * Displays: Name (Bold)
 * Email (Below)
 */
const userItemTemplate = (option) => {
    if (!option) return null;
    return (
        <div className="user-dropdown-item">
            <div className="user-name">
                {option.firstName} {option.lastName}
            </div>
            <div className="user-email">{option.email}</div>
        </div>
    );
};

/**
 * Helper to map user object to expert option format
 */
const mapUserToExpertOption = (user) => {
    const userId = extractUserId(user);
    if (!userId) return null;

    return {
        label: `${user.firstName || ''} ${user.lastName || ''}`.trim() || user.username,
        expertName: user.username,
        expertId: userId,
        // Add these for the template
        firstName: user.firstName,
        lastName: user.lastName,
        email: user.email,
        originalUser: user
    };
};

/**
 * Component: AssignmentDialog
 * - Renders a modal that allows admins to assign a Subject Matter Expert (SME)
 * and a Final Approver to a specific contested question.
 * - Layout: Uses a split-pane grid (Left: Question Context, Right: Assignment Form)
 * to handle long real-world question text effectively.
 */
const AssignmentDialog = ({ visible, onHide, data, onSave, subjectCode }) => {
    // --- Local State for Form Fields ---
    const [expert, setExpert] = useState([]);
    const [additionalExperts, setAdditionalExperts] = useState([]); // for AMBIGUOUS - assign more experts
    const [approver, setApprover] = useState('');

    // --- State for Dropdown Options ---
    const [expertOptions, setExpertOptions] = useState([]);
    const [approverOptions, setApproverOptions] = useState([]);
    const [isLoadingOptions, setIsLoadingOptions] = useState(false);
    const [isSaving, setIsSaving] = useState(false);

    const toast = useRef(null);

    const [englishImg, setEnglishImg] = useState(null); // Store preview URL
    const [hindiImg, setHindiImg] = useState(null);     // Store preview URL

    const engInputRef = useRef(null);
    const hindiInputRef = useRef(null);

    const [englishFileStoreId, setEnglishFileStoreId] = useState(null);
    const [hindiFileStoreId, setHindiFileStoreId] = useState(null);
    const [isUploading, setIsUploading] = useState(false); // Track upload status
    const [isFetchingImages, setIsFetchingImages] = useState(false);
    const [isDeleting, setIsDeleting] = useState(false);
    // Track if files were removed (had value, now cleared) — to send null via linkQuestionFile
    const [engFileRemoved, setEngFileRemoved] = useState(false);
    const [hindiFileRemoved, setHindiFileRemoved] = useState(false);
    // Confirm dialog state for file removal
    const [deleteConfirm, setDeleteConfirm] = useState({ visible: false, lang: null, fileStoreId: null });

    /**
     * Effect: Fetch Dropdown Data
     * Loads the list of available experts when the dialog opens.
     */
    useEffect(() => {
        if (visible) {
            const fetchOptions = async () => {
                try {
                    setIsLoadingOptions(true);
                    // Fetch experts and approvers in parallel
                    const [expertsData, approversData] = await Promise.all([
                        getUsersByRole('BOARD.EXPERT'),
                        getUsersByRole('BOARD.APPROVER'),
                    ]);

                    // --- Experts ---
                    let expertOptionsList = [];
                    if (Array.isArray(expertsData)) {
                        expertOptionsList = expertsData
                            .map(mapUserToExpertOption)
                            .filter(Boolean);
                    } else if (expertsData && typeof expertsData === 'object') {
                        const dataArray =
                            expertsData.data || expertsData.users || expertsData.result || [];
                        expertOptionsList = Array.isArray(dataArray)
                            ? dataArray.map(mapUserToExpertOption).filter(Boolean)
                            : [];
                    }
                    const uniqueExpertOptions = expertOptionsList.reduce((acc, option) => {
                        if (!acc.find((item) => item.expertId === option.expertId)) {
                            acc.push(option);
                        }
                        return acc;
                    }, []);
                    setExpertOptions(uniqueExpertOptions);

                    // --- Approvers (BOARD.APPROVER) ---
                    let approverOptionsList = [];
                    const normalizeApproverUser = (user) => {
                        const id = extractUserId(user);
                        if (!id) return null;
                        return {
                            label: `${user.firstName || ''} ${user.lastName || ''}`.trim() || user.username,
                            value: user.username,
                            id: id,
                            firstName: user.firstName,
                            lastName: user.lastName,
                            email: user.email
                        };
                    };

                    if (Array.isArray(approversData)) {
                        approverOptionsList = approversData
                            .map(normalizeApproverUser)
                            .filter(Boolean);
                    } else if (approversData && typeof approversData === 'object') {
                        const dataArray =
                            approversData.data || approversData.users || approversData.result || [];
                        approverOptionsList = Array.isArray(dataArray)
                            ? dataArray.map(normalizeApproverUser).filter(Boolean)
                            : [];
                    }

                    // Merge in currently assigned approver(s) from this question so they appear in the dropdown
                    const assignedApprovers = data?.assignedApprovers || [];
                    if (assignedApprovers.length > 0) {
                        const existingIds = new Set(approverOptionsList.map((o) => String(o.id)));
                        const existingValues = new Set(approverOptionsList.map((o) => o.value));
                        for (const ap of assignedApprovers) {
                            const id = ap.approverId ?? ap.id;
                            const name = ap.approverName ?? ap.label ?? ap.value;
                            if (!name) continue;
                            const alreadyInList =
                                (id != null && existingIds.has(String(id))) ||
                                existingValues.has(name);
                            if (!alreadyInList && id != null) {
                                approverOptionsList = [
                                    ...approverOptionsList,
                                    { label: name, value: name, id, firstName: '', lastName: '', email: '' }
                                ];
                                existingIds.add(String(id));
                                existingValues.add(name);
                            }
                        }
                    }
                    // If question has approver name(s) but not in options yet (e.g. different API shape), add so dropdown can show it
                    const approverNames = Array.isArray(data?.approver) ? data.approver : (data?.approver ? [data.approver] : []);
                    const existingValuesAfterMerge = new Set(approverOptionsList.map((o) => String(o.value).toLowerCase()));
                    for (const name of approverNames) {
                        if (!name || existingValuesAfterMerge.has(String(name).toLowerCase())) continue;
                        const id = data?.approverId ?? null;
                        approverOptionsList = [
                            ...approverOptionsList,
                            { label: name, value: name, id: id ?? name, firstName: '', lastName: '', email: '' }
                        ];
                        existingValuesAfterMerge.add(String(name).toLowerCase());
                    }

                    setApproverOptions(approverOptionsList);
                } catch (err) {
                    console.error('Failed to load experts/approvers:', err);
                    setExpertOptions([]);
                    setApproverOptions([]);
                } finally {
                    setIsLoadingOptions(false);
                }
            };

            fetchOptions();
        } else {
            // Reset options when dialog closes
            setExpertOptions([]);
            setApproverOptions([]);
        }
    }, [visible, data]);

    useEffect(() => {
        const loadExistingFiles = async () => {
            // 1. Check if dialog is opening and data exists
            if (!visible || !data) return;

            // 2. Extract the IDs (using the mapped names from Step 1)
            const engId = data.englishFileStoreId;
            const hindiId = data.hindiFileStoreId;

            // 3. Only proceed if at least one ID is NOT null
            if (!engId && !hindiId) {
                console.log("No file IDs found for this question. Skipping download.");
                return;
            }

            try {
                setIsFetchingImages(true);

                // Helper to fetch and convert to URL
                const getImageUrl = async (id) => {
                    if (!id) return null;
                    console.log(`Fetching file for ID: ${id}`);
                    const blob = await downloadFile(id);
                    return URL.createObjectURL(blob);
                };

                // 4. Hit the endpoints in parallel
                const [engUrl, hindiUrl] = await Promise.all([
                    getImageUrl(engId),
                    getImageUrl(hindiId)
                ]);

                // 5. Update state for previews
                if (engUrl) setEnglishImg(engUrl);
                if (hindiUrl) setHindiImg(hindiUrl);

                // Keep the IDs in state so handleSave knows they exist
                setEnglishFileStoreId(engId);
                setHindiFileStoreId(hindiId);

            } catch (err) {
                console.error("Download Endpoint Error:", err);
                toast.current?.show({
                    severity: 'error',
                    summary: 'Download Failed',
                    detail: 'Could not retrieve question images from server.'
                });
            } finally {
                setIsFetchingImages(false);
            }
        };

        loadExistingFiles();

        // Cleanup URLs when component unmounts or dialog closes
        return () => {
            if (!visible) {
                setEnglishImg(null);
                setHindiImg(null);
                // Revoke object URLs would go here if stored in refs
            }
        };
    }, [visible, data]);

    /**
     * Effect: Synchronization
     * Pre-fills the form state when the dialog opens or the selected question data changes.
     */
    useEffect(() => {
        if (visible && data && expertOptions.length > 0) {
            // If data.expert is an array of strings (usernames), find matching options
            if (Array.isArray(data.expert) && data.expert.length > 0) {
                const matchedOptions = data.expert
                    .map(username => expertOptions.find(opt => opt.expertName === username))
                    .filter(Boolean);
                setExpert(matchedOptions.length > 0 ? matchedOptions : []);
            } else {
                setExpert([]);
            }
            // data.approver is an array of approver names from API; dropdown needs a single value (label or value)
            const initialApprover = Array.isArray(data.approver) ? data.approver[0] : (data.approver || '');
            setApprover(initialApprover || '');
            setAdditionalExperts([]);
        } else if (visible && !data) {
            // Reset when dialog opens without data
            setExpert([]);
            setApprover('');
            setAdditionalExperts([]);
        }
    }, [visible, data, expertOptions]);

    /**
     * Effect: Reset state when dialog closes
     */
    useEffect(() => {
        if (!visible) {
            setExpert([]);
            setApprover('');
            setEnglishImg(null);
            setHindiImg(null);
            setEnglishFileStoreId(null);
            setHindiFileStoreId(null);
            setEngFileRemoved(false);
            setHindiFileRemoved(false);
        }
    }, [visible]);

    /**
     * Handler: Save Assignment
     * Calls the assignExpert API endpoint and then triggers parent callback to refresh data.
     */
    const handleSave = async () => {
        const isAmbiguous = data?.recommendedOption === 'AMBIGUOUS';

        // 1. Basic Validation
        if (!data) {
            toast.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: 'Question data is missing.',
            });
            return;
        }

        if (!data.masterQnCode) {
            toast.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: 'Master question code is missing.',
            });
            return;
        }

        // 2. Logic Validation: Allow save if there are experts, an approver, OR new files being linked
        const hasExperts = isAmbiguous
            ? additionalExperts.length > 0
            : expert.length > 0;
        const hasApprover = !!approver;
        const hasNewFiles = !!(englishFileStoreId || hindiFileStoreId);
        const hasFileChanges = hasNewFiles || engFileRemoved || hindiFileRemoved;

        if (!hasExperts && !hasApprover && !hasFileChanges) {
            toast.current?.show({
                severity: 'warn',
                summary: 'No Changes',
                detail: 'Please select an assignment or upload a file before confirming.',
            });
            return;
        }

        try {
            setIsSaving(true);

            // --- File linking is now handled immediately on upload/delete ---

            // --- STEP 1: Process Expert Assignments ---
            const mapToDto = (exp) =>
                exp && exp.expertName && exp.expertId
                    ? { expertName: exp.expertName, expertId: exp.expertId }
                    : null;

            let expertsDtos = [];

            if (isAmbiguous) {
                const existingAssigned = Array.isArray(data.assignedExperts)
                    ? data.assignedExperts
                        .map((ex) => (ex && ex.expertName && (ex.expertId || ex.id))
                            ? { expertName: ex.expertName, expertId: ex.expertId || ex.id }
                            : null)
                        .filter(Boolean)
                    : [];

                const moreExpertsDtos = additionalExperts.map(mapToDto).filter(Boolean);

                // Merge and deduplicate
                const combined = [...existingAssigned, ...moreExpertsDtos];
                expertsDtos = combined.reduce((acc, item) => {
                    if (!acc.find((e) => String(e.expertId) === String(item.expertId))) {
                        acc.push(item);
                    }
                    return acc;
                }, []);
            } else {
                expertsDtos = expert
                    .map(mapToDto)
                    .filter(Boolean);
            }

            if (expertsDtos.length > 0) {
                await assignExpert({
                    masterQnCode: data.masterQnCode,
                    expertsDtos,
                    ...(subjectCode != null && subjectCode !== '' && { subjectCode }),
                });
            }

            // --- STEP 3: Process Approver Assignment ---
            if (approver) {
                const approverOpt = approverOptions.find(
                    (o) => o.label === approver || o.value === approver
                );
                if (approverOpt && approverOpt.id) {
                    await assignApprover({
                        masterQnCode: data.masterQnCode,
                        approverDtos: [
                            { expertName: approverOpt.label || approver, expertId: approverOpt.id },
                        ],
                    });
                }
            }

            // --- STEP 4: Success Feedback and Cleanup ---
            toast.current?.show({
                severity: 'success',
                summary: 'Success',
                detail: 'Assignments and files updated successfully.',
            });

            onSave(data.id, {
                expert: expertsDtos?.map((exp) => exp.expertName) || [],
                approver: approver || null,
                expertDetails: expertsDtos || [],
                // Include file status in callback if your parent component tracks it
                hasEnglishFile: !!englishFileStoreId,
                hasHindiFile: !!hindiFileStoreId
            });

            onHide();
        } catch (err) {
            console.error('Failed to complete assignment:', err);
            toast.current?.show({
                severity: 'error',
                summary: 'Action Failed',
                detail: err.message || 'An error occurred during save. Please try again.',
            });
        } finally {
            setIsSaving(false);
        }
    };

    const ALLOWED_IMAGE_TYPES = ['image/jpeg', 'image/png'];
    const ALLOWED_IMAGE_EXTENSIONS = ['.jpg', '.jpeg', '.png'];

    const handleImageUpload = async (e, lang) => {
        const file = e.target.files[0];
        if (!file) return;

        const ext = '.' + file.name.split('.').pop().toLowerCase();
        if (!ALLOWED_IMAGE_TYPES.includes(file.type) && !ALLOWED_IMAGE_EXTENSIONS.includes(ext)) {
            toast.current?.show({
                severity: 'error',
                summary: 'Invalid File Type',
                detail: 'Only JPG, JPEG, and PNG images are allowed.'
            });
            e.target.value = null;
            return;
        }

        try {
            setIsUploading(true);

            // 1. Hit the backend API first
            const response = await uploadAdminImage(file, data.masterQnCode, 1);

            // 2. If we reach here, upload was successful. 
            // Now it's safe to generate the preview and store the ID.
            const objectUrl = URL.createObjectURL(file);

            if (lang === 'eng') {
                setEnglishImg(objectUrl);
                setEnglishFileStoreId(response.filestore_id);
            } else {
                setHindiImg(objectUrl);
                setHindiFileStoreId(response.filestore_id);
            }

            // Immediately save to DB
            await linkQuestionFile({
                masterQnCode: data.masterQnCode,
                englishFileStoreId: lang === 'eng' ? response.filestore_id : (englishFileStoreId || null),
                hindiFileStoreId: lang === 'hindi' ? response.filestore_id : (hindiFileStoreId || null),
            });

            toast.current?.show({
                severity: 'success',
                summary: 'Upload Successful',
                detail: `${lang === 'eng' ? 'English' : 'Hindi'} image uploaded and saved.`
            });

        } catch (err) {
            // 3. If backend returns 400/500 or network fails, we land here.
            // No preview state is set, so the placeholder remains.
            console.error("Upload failed:", err);

            toast.current?.show({
                severity: 'error',
                summary: 'Upload Failed',
                detail: err.message || "Could not upload file to server."
            });

            // Optional: Clear the input so the user can try the same file again
            e.target.value = null;

        } finally {
            setIsUploading(false);
        }
    };

    /**
     * Handler: Prompt confirmation before removing an uploaded image
     */
    const promptImageRemove = (lang) => {
        const fileStoreId = lang === 'eng' ? englishFileStoreId : hindiFileStoreId;
        setDeleteConfirm({ visible: true, lang, fileStoreId });
    };

    /**
     * Handler: Confirmed image removal — delete from filestore and clear state
     */
    const handleImageRemoveConfirmed = async () => {
        const { lang, fileStoreId } = deleteConfirm;
        setDeleteConfirm({ visible: false, lang: null, fileStoreId: null });

        if (!fileStoreId || !data?.masterQnCode) {
            // No file in filestore — just clear the local preview
            if (lang === 'eng') {
                setEnglishImg(null);
                setEnglishFileStoreId(null);
            } else {
                setHindiImg(null);
                setHindiFileStoreId(null);
            }
            return;
        }

        try {
            setIsDeleting(true);
            await deleteAdminFile(data.masterQnCode, fileStoreId);

            // Immediately clear from DB
            await linkQuestionFile({
                masterQnCode: data.masterQnCode,
                englishFileStoreId: lang === 'eng' ? null : (englishFileStoreId || null),
                hindiFileStoreId: lang === 'hindi' ? null : (hindiFileStoreId || null),
                clearEnglishFile: lang === 'eng',
                clearHindiFile: lang === 'hindi',
            });

            if (lang === 'eng') {
                setEnglishImg(null);
                setEnglishFileStoreId(null);
                setEngFileRemoved(true);
            } else {
                setHindiImg(null);
                setHindiFileStoreId(null);
                setHindiFileRemoved(true);
            }

            toast.current?.show({
                severity: 'success',
                summary: 'File Deleted',
                detail: `${lang === 'eng' ? 'English' : 'Hindi'} image removed successfully.`
            });
        } catch (err) {
            console.error("Delete failed:", err);
            toast.current?.show({
                severity: 'error',
                summary: 'Delete Failed',
                detail: err.message || 'Could not delete file from server.'
            });
        } finally {
            setIsDeleting(false);
        }
    };

    // --- Footer JSX (Action Buttons) ---
    const footerContent = (
        <div className="dialog-footer">
            <Button label="Cancel" className="btn-cancel" onClick={onHide} text />
            <Button
                label="Confirm Assignment"
                icon="pi pi-check"
                className="btn-save"
                onClick={handleSave}
                // Disable if saving, uploading, or no fields selected
                disabled={isSaving || isUploading || (expert.length === 0 && !approver && !englishFileStoreId && !hindiFileStoreId && !engFileRemoved && !hindiFileRemoved)}
                loading={isSaving}
            />
        </div>
    );

    // Prevent rendering if no data is passed
    if (!data) return null;

    return (
        <>
            <Toast ref={toast} />
            <ConfirmDialog
                visible={deleteConfirm.visible}
                onHide={() => setDeleteConfirm({ visible: false, lang: null, fileStoreId: null })}
                title="Delete Image"
                message="Are you sure you want to delete this image? This action cannot be undone."
                confirmLabel="Delete"
                cancelLabel="Cancel"
                confirmButtonClassName="p-button-danger"
                onConfirm={handleImageRemoveConfirmed}
                loading={isDeleting}
            />
            <Dialog
                header={`Resource Allocation - ${data.masterQnCode || data.id || 'Question'}`}
                visible={visible}
                onHide={onHide}
                className="assignment-dialog"
                footer={footerContent}
                draggable={false}
                dismissableMask={false}
                // Width set to 900px to accommodate the split-view layout comfortably
                style={{ width: '900px', maxWidth: '95vw' }}
            >
                <div className="dialog-content-grid">

                    {/* --- LEFT PANEL: Context View --- */}
                    <div className="question-panel">
                        <div className="panel-label">
                            <i className="pi pi-images mr-2"></i> Question Images
                        </div>

                        <div className="upload-container">

                            {/* 1. English Image Section */}
                            <div className="image-upload-card">
                                <div className="card-header">
                                    <span className="lang-badge">English</span>
                                    {englishImg && (
                                        <Button
                                            icon="pi pi-times"
                                            className="p-button-rounded p-button-text p-button-danger p-button-sm btn-clear"
                                            onClick={() => promptImageRemove('eng')}
                                            disabled={isDeleting}
                                            tooltip="Remove"
                                        />
                                    )}
                                </div>

                                {/* Hidden Input */}
                                <input
                                    type="file"
                                    ref={engInputRef}
                                    style={{ display: 'none' }}
                                    accept=".jpg,.jpeg,.png"
                                    onChange={(e) => handleImageUpload(e, 'eng')}
                                />

                                {/* Preview / Upload Area */}
                                <div
                                    className={`preview-area ${!englishImg && !isFetchingImages ? 'clickable' : ''}`}
                                    onClick={() => !englishImg && !isFetchingImages && engInputRef.current.click()}
                                >
                                    {isFetchingImages ? (
                                        <div className="placeholder-content">
                                            <i className="pi pi-spin pi-spinner text-3xl mb-2 text-primary"></i>
                                            <span>Fetching image...</span>
                                        </div>
                                    ) : englishImg ? (
                                        <Image src={englishImg} alt="English Question" preview width="100%" />
                                    ) : (
                                        <div className="placeholder-content">
                                            <i className="pi pi-image text-3xl mb-2 text-400"></i>
                                            <span className="upload-text">Upload English Question</span>
                                            <span className="upload-hint">JPG, JPEG, PNG only</span>
                                        </div>
                                    )}
                                </div>
                            </div>

                            {/* 2. Hindi Image Section */}
                            <div className="image-upload-card">
                                <div className="card-header">
                                    <span className="lang-badge">Hindi</span>
                                    {hindiImg && (
                                        <Button
                                            icon="pi pi-times"
                                            className="p-button-rounded p-button-text p-button-danger p-button-sm btn-clear"
                                            onClick={() => promptImageRemove('hindi')}
                                            disabled={isDeleting}
                                            tooltip="Remove"
                                        />
                                    )}
                                </div>

                                {/* Hidden Input */}
                                <input
                                    type="file"
                                    ref={hindiInputRef}
                                    style={{ display: 'none' }}
                                    accept=".jpg,.jpeg,.png"
                                    onChange={(e) => handleImageUpload(e, 'hindi')}
                                />

                                <div
                                    className={`preview-area ${!hindiImg && !isFetchingImages ? 'clickable' : ''}`}
                                    onClick={() => !hindiImg && !isFetchingImages && hindiInputRef.current.click()}
                                >
                                    {isFetchingImages ? (
                                        <div className="placeholder-content">
                                            <i className="pi pi-spin pi-spinner text-3xl mb-2 text-primary"></i>
                                            <span className="upload-text">Fetching Hindi Question...</span>
                                        </div>
                                    ) : hindiImg ? (
                                        <Image src={hindiImg} alt="Hindi Question" preview width="100%" />
                                    ) : (
                                        <div className="placeholder-content">
                                            <i className="pi pi-image text-3xl mb-2 text-400"></i>
                                            <span className="upload-text">Upload Hindi Question</span>
                                            <span className="upload-hint">JPG, JPEG, PNG only</span>
                                        </div>
                                    )}
                                </div>
                            </div>

                        </div>
                    </div>

                    {/* --- RIGHT PANEL: Action Form --- */}
                    {/* Contains status metadata and assignment dropdowns */}
                    <div className="action-panel">
                        <div className="panel-label">Assignment Details</div>

                        {/* Metadata Box */}
                        <div className="stats-box">
                            <div className="stat-row">
                                <span>Status</span>
                                {/* Dynamic class based on assignedExpertsCount */}
                                <span className={`status-badge ${(data.assignedExpertsCount > 0) ? 'assigned' : 'pending'}`}>
                                    {(data.assignedExpertsCount > 0) ? 'ASSIGNED' : 'PENDING'}
                                </span>
                            </div>
                            {data.masterQnCode && (
                                <div className="stat-row">
                                    <span>Question Code</span>
                                    <span>{data.masterQnCode}</span>
                                </div>
                            )}
                        </div>

                        {/* Input Fields */}
                        <div className="form-fields">
                            <div className="field">
                                <label>Subject Matter Expert</label>
                                <MultiSelect
                                    value={expert}
                                    onChange={(e) => {
                                        const selected = e.value || [];
                                        const fullObjects = selected
                                            .map((val) => {
                                                if (
                                                    val &&
                                                    typeof val === 'object' &&
                                                    val.expertName &&
                                                    val.expertId
                                                ) {
                                                    return val;
                                                }
                                                const found = expertOptions.find((opt) => {
                                                    if (typeof val === 'string') {
                                                        return opt.expertName === val || opt.label === val;
                                                    }
                                                    if (val && typeof val === 'object') {
                                                        return (
                                                            String(opt.expertId) === String(val.expertId) ||
                                                            String(opt.expertId) === String(val.id)
                                                        );
                                                    }
                                                    return false;
                                                });
                                                return found || null;
                                            })
                                            .filter(Boolean);
                                        setExpert(fullObjects);
                                    }}
                                    options={expertOptions}
                                    itemTemplate={userItemTemplate} // Added this
                                    panelClassName="custom-user-dropdown-panel"
                                    optionLabel="label"
                                    dataKey="expertId"
                                    placeholder="Select Expert(s)"
                                    className="w-full"
                                    appendTo={document.body}
                                    loading={isLoadingOptions}
                                    disabled={isSaving || data?.recommendedOption === 'AMBIGUOUS'}
                                    filter
                                    filterBy="label,expertName,email,firstName,lastName"
                                    filterPlaceholder="Search by name or email"
                                    resetFilterOnHide
                                />
                            </div>

                            {data?.recommendedOption === 'AMBIGUOUS' && (
                                <>
                                    <div className="field">
                                        <label>Assign More Experts</label>
                                        <MultiSelect
                                            value={additionalExperts}
                                            onChange={(e) => {
                                                const selected = e.value || [];
                                                const assignedIds =
                                                    (data.assignedExperts || [])
                                                        .map((ex) => ex.expertId || ex.id)
                                                        .filter((id) => id != null)
                                                        .map((id) => String(id));

                                                const filtered = selected
                                                    .map((val) => {
                                                        if (
                                                            val &&
                                                            typeof val === 'object' &&
                                                            val.expertName &&
                                                            val.expertId
                                                        ) {
                                                            return val;
                                                        }
                                                        const found = expertOptions.find((opt) => {
                                                            if (typeof val === 'string') {
                                                                return (
                                                                    opt.expertName === val ||
                                                                    opt.label === val
                                                                );
                                                            }
                                                            if (val && typeof val === 'object') {
                                                                return (
                                                                    String(opt.expertId) ===
                                                                    String(val.expertId) ||
                                                                    String(opt.expertId) ===
                                                                    String(val.id)
                                                                );
                                                            }
                                                            return false;
                                                        });
                                                        return found || null;
                                                    })
                                                    .filter(Boolean)
                                                    // ensure we don't select already assigned experts
                                                    .filter((opt) =>
                                                        !assignedIds.includes(String(opt.expertId)),
                                                    );
                                                setAdditionalExperts(filtered);
                                            }}
                                            options={
                                                expertOptions.filter((opt) => {
                                                    const assignedIds =
                                                        (data.assignedExperts || [])
                                                            .map((ex) => ex.expertId || ex.id)
                                                            .filter((id) => id != null)
                                                            .map((id) => String(id));
                                                    return !assignedIds.includes(String(opt.expertId));
                                                }) || []
                                            }
                                            itemTemplate={userItemTemplate}
                                            panelClassName="custom-user-dropdown-panel"
                                            dataKey="expertId"
                                            placeholder="Select additional expert(s)"
                                            className="w-full"
                                            appendTo={document.body}
                                            loading={isLoadingOptions}
                                            disabled={isSaving}
                                            filter
                                            filterBy="label,expertName,email,firstName,lastName"
                                            filterPlaceholder="Search by name or email"
                                            resetFilterOnHide
                                        />
                                    </div>

                                    <div className="or-separator">OR</div>

                                    <div className="field">
                                        <label>Final Approver</label>
                                        <Dropdown
                                            value={approver}
                                            onChange={(e) => setApprover(e.value)}
                                            options={approverOptions}
                                            itemTemplate={userItemTemplate}  // This shows Name + Email in the list
                                            optionLabel="label"
                                            placeholder="Select Approver"
                                            className="w-full"
                                            appendTo={document.body}
                                            disabled={isSaving}
                                            loading={isLoadingOptions}
                                        />
                                    </div>
                                </>
                            )}

                            {data?.recommendedOption !== 'AMBIGUOUS' && (
                                <div className="field">
                                    <label>Final Approver</label>
                                    <Dropdown
                                        value={approver}
                                        onChange={(e) => setApprover(e.value)}
                                        options={approverOptions}
                                        itemTemplate={userItemTemplate}  // This shows Name + Email in the list
                                        panelClassName="custom-user-dropdown-panel"
                                        optionLabel="label"
                                        placeholder="Select Approver"
                                        className="w-full"
                                        appendTo={document.body}
                                        disabled={isSaving}
                                        loading={isLoadingOptions}
                                        filter
                                        filterBy="label,value,email,firstName,lastName"
                                        filterPlaceholder="Search by name or email"
                                        resetFilterOnHide
                                    />
                                </div>
                            )}
                        </div>
                    </div>
                </div>
            </Dialog>
        </>
    );
};

export default AssignmentDialog;