import React, { useState, useEffect, useRef } from 'react';
import { Dialog } from 'primereact/dialog';
import { Dropdown } from 'primereact/dropdown';
import { MultiSelect } from 'primereact/multiselect';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';

import { getUsersByRole, assignExpertsBulk, assignApproverBulk } from '@qpr/utils/adminApi';
import '../styles/AssignmentDialog.scss';

const extractUserId = (u) => u && (u.id || u.userId || u.uuid || u.expertId);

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

const mapToExpertOption = (user) => {
    const id = extractUserId(user);
    if (!id) return null;
    return {
        label: `${user.firstName || ''} ${user.lastName || ''}`.trim() || user.username,
        expertName: user.username,
        expertId: id,
        firstName: user.firstName,
        lastName: user.lastName,
        email: user.email,
    };
};

const mapToApproverOption = (user) => {
    const id = extractUserId(user);
    if (!id) return null;
    return {
        label: `${user.firstName || ''} ${user.lastName || ''}`.trim() || user.username,
        value: user.username,
        id,
        firstName: user.firstName,
        lastName: user.lastName,
        email: user.email,
    };
};

/**
 * BulkAssignmentDialog
 *
 * Lets an admin assign the same set of experts and/or one approver to a block
 * of selected questions in a single action. Each underlying per-question call
 * runs in its own backend transaction, so partial failures (e.g. an approver
 * has already finalised one question) do not abort the rest — the result
 * summary surfaces successes and failures separately.
 *
 * AMBIGUOUS questions are processed via the same flow as normal questions
 * here; the "assign more experts" UX from the per-question dialog is
 * intentionally not shown for bulk.
 */
const BulkAssignmentDialog = ({ visible, onHide, selectedQuestions, subjectCode, onSaved }) => {
    const [experts, setExperts] = useState([]);
    const [approver, setApprover] = useState('');

    const [expertOptions, setExpertOptions] = useState([]);
    const [approverOptions, setApproverOptions] = useState([]);
    const [isLoadingOptions, setIsLoadingOptions] = useState(false);
    const [isSaving, setIsSaving] = useState(false);

    const toast = useRef(null);

    useEffect(() => {
        if (!visible) {
            setExperts([]);
            setApprover('');
            setExpertOptions([]);
            setApproverOptions([]);
            return;
        }

        const fetchOptions = async () => {
            try {
                setIsLoadingOptions(true);
                const [expertsData, approversData] = await Promise.all([
                    getUsersByRole('BOARD.EXPERT'),
                    getUsersByRole('BOARD.APPROVER'),
                ]);

                const toArray = (data) => {
                    if (Array.isArray(data)) return data;
                    if (data && typeof data === 'object') {
                        return data.data || data.users || data.result || [];
                    }
                    return [];
                };

                const dedupeBy = (arr, keyFn) =>
                    arr.reduce((acc, item) => {
                        if (!acc.find((x) => keyFn(x) === keyFn(item))) acc.push(item);
                        return acc;
                    }, []);

                const expertList = dedupeBy(
                    toArray(expertsData).map(mapToExpertOption).filter(Boolean),
                    (x) => x.expertId,
                );
                const approverList = dedupeBy(
                    toArray(approversData).map(mapToApproverOption).filter(Boolean),
                    (x) => x.id,
                );

                setExpertOptions(expertList);
                setApproverOptions(approverList);
            } catch (err) {
                console.error('Failed to load experts/approvers:', err);
                setExpertOptions([]);
                setApproverOptions([]);
            } finally {
                setIsLoadingOptions(false);
            }
        };
        fetchOptions();
    }, [visible]);

    const masterQnCodes = (selectedQuestions || [])
        .map((q) => q?.masterQnCode)
        .filter(Boolean);

    const summarise = (label, result) => {
        if (!result) return null;
        const { successCount = 0, failureCount = 0, failures = [] } = result;
        if (failureCount === 0) {
            return { severity: 'success', summary: `${label} assigned`, detail: `Updated ${successCount} question(s).` };
        }
        const firstFew = failures
            .slice(0, 3)
            .map((f) => `${f.masterQnCode}: ${f.message}`)
            .join('\n');
        const more = failures.length > 3 ? `\n…and ${failures.length - 3} more.` : '';
        return {
            severity: 'warn',
            summary: `${label}: partial success`,
            detail: `Succeeded: ${successCount}, Failed: ${failureCount}.\n${firstFew}${more}`,
        };
    };

    const handleConfirm = async () => {
        if (masterQnCodes.length === 0) {
            toast.current?.show({ severity: 'warn', summary: 'No selection', detail: 'Select at least one question.' });
            return;
        }
        if (experts.length === 0 && !approver) {
            toast.current?.show({ severity: 'warn', summary: 'Nothing to assign', detail: 'Pick at least one expert or an approver.' });
            return;
        }

        try {
            setIsSaving(true);

            let expertResult = null;
            let approverResult = null;

            if (experts.length > 0) {
                const expertsDtos = experts
                    .filter((e) => e?.expertId && e?.expertName)
                    .map((e) => ({ expertName: e.expertName, expertId: e.expertId, expertEmail: e.email }));
                expertResult = await assignExpertsBulk({
                    masterQnCodes,
                    expertsDtos,
                    ...(subjectCode ? { subjectCode } : {}),
                });
            }

            if (approver) {
                const approverOpt = approverOptions.find((o) => o.label === approver || o.value === approver);
                if (approverOpt?.id) {
                    approverResult = await assignApproverBulk({
                        masterQnCodes,
                        approverDtos: [{ expertName: approverOpt.label || approver, expertId: approverOpt.id }],
                    });
                }
            }

            const messages = [
                summarise('Experts', expertResult),
                summarise('Approver', approverResult),
            ].filter(Boolean);

            messages.forEach((m) => toast.current?.show({ ...m, life: 8000 }));

            const hasFailures = [expertResult, approverResult].some(
                (r) => r && r.failureCount > 0
            );
            onSaved?.({ expertResult, approverResult });
            if (!hasFailures) onHide();
        } catch (err) {
            console.error('Bulk assignment failed:', err);
            // 400 with BulkAssignmentResponseDto body (all assignments failed)
            const bulkData = err.data;
            if (bulkData && typeof bulkData.failureCount === 'number') {
                const firstFew = (bulkData.failures || [])
                    .slice(0, 3)
                    .map((f) => f.message)
                    .join('\n');
                const more = bulkData.failures?.length > 3
                    ? `\n…and ${bulkData.failures.length - 3} more.`
                    : '';
                toast.current?.show({
                    severity: 'error',
                    summary: 'Bulk assignment failed',
                    detail: `All ${bulkData.failureCount} assignment(s) failed.\n${firstFew}${more}`,
                    life: 10000,
                });
            } else {
                toast.current?.show({
                    severity: 'error',
                    summary: 'Bulk assignment failed',
                    detail: err.message || 'An error occurred. Please try again.',
                    life: 10000,
                });
            }
        } finally {
            setIsSaving(false);
        }
    };

    const footer = (
        <div className="dialog-footer">
            <Button label="Cancel" className="btn-cancel" onClick={onHide} text disabled={isSaving} />
            <Button
                label="Assign to selected"
                icon="pi pi-check"
                className="btn-save"
                onClick={handleConfirm}
                disabled={isSaving || (experts.length === 0 && !approver) || masterQnCodes.length === 0}
                loading={isSaving}
            />
        </div>
    );

    return (
        <>
            <Toast ref={toast} />
            <Dialog
                header={`Bulk Assign — ${masterQnCodes.length} question(s)`}
                visible={visible}
                onHide={onHide}
                className="assignment-dialog"
                footer={footer}
                draggable={false}
                dismissableMask={false}
                style={{ width: '760px', maxWidth: '95vw', minHeight: '520px' }}
            >
                <div style={{ padding: '1.5rem 1.75rem', minHeight: '380px' }}>
                    <div className="action-panel">
                        <div className="panel-label">Assignment Details</div>

                        <div className="form-fields">
                            <div className="field">
                                <label>Subject Matter Expert</label>
                                <MultiSelect
                                    value={experts}
                                    onChange={(e) => setExperts(e.value || [])}
                                    options={expertOptions}
                                    itemTemplate={userItemTemplate}
                                    panelClassName="custom-user-dropdown-panel"
                                    optionLabel="label"
                                    dataKey="expertId"
                                    placeholder="Select expert(s)"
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

                            <div className="field">
                                <label>Final Approver</label>
                                <Dropdown
                                    value={approver}
                                    onChange={(e) => setApprover(e.value)}
                                    options={approverOptions}
                                    itemTemplate={userItemTemplate}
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
                        </div>

                        <p style={{ marginTop: '1rem', fontSize: '0.85rem', color: '#475569' }}>
                            The same selection will be applied to all {masterQnCodes.length} selected question(s).
                            Existing experts/approvers on those questions will be replaced.
                        </p>
                    </div>
                </div>
            </Dialog>
        </>
    );
};

export default BulkAssignmentDialog;
