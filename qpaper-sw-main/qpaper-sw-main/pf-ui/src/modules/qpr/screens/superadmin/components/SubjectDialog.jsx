import React from 'react';
import { Dialog } from 'primereact/dialog';
import { Button } from 'primereact/button';
import { InputText } from 'primereact/inputtext';

const SubjectDialog = ({
    visible,
    onHide,
    isEdit,
    subjectForm,
    subjectErrors,
    subjectTouched,
    onFieldChange,
    onFieldBlur,
    onSave,
    submitLabel,
    isSubmitDisabled,
    examIdentifier,
}) => (
    <Dialog
        header={isEdit ? 'Edit Subject' : 'Add Subject'}
        visible={visible}
        onHide={onHide}
        className="super-admin-dialog"
        style={{ width: '900px', maxWidth: '95vw' }}
        footer={
            <div className="dialog-footer-actions">
                <Button label="Cancel" className="btn-cancel" onClick={onHide} />
                <Button
                    label={submitLabel}
                    className="btn-confirm"
                    onClick={onSave}
                    disabled={isSubmitDisabled}
                />
            </div>
        }
    >
        <div className="dialog-form">
            <div className="form-row two-cols">
                <div className="form-field">
                    <label>Subject Name <span className="text-red-500">*</span></label>
                    <InputText
                        value={subjectForm.subjectName}
                        onChange={(e) => onFieldChange('subjectName', e.target.value)}
                        onBlur={() => onFieldBlur('subjectName')}
                        placeholder="e.g. General Studies Paper I"
                        className={`w-full ${subjectTouched.subjectName && subjectErrors.subjectName ? 'p-invalid' : ''}`}
                        maxLength={50}
                    />
                    {subjectTouched.subjectName && subjectErrors.subjectName && (
                        <small className="p-error">{subjectErrors.subjectName}</small>
                    )}
                    {/* <small className="flex items-center gap-1 mt-1" style={{ fontSize: '12px', color: 'coral' }}>
                        <i className="pi pi-info-circle" style={{ fontSize: '12px' }} />
                        SubjectName should match with the paper name as set in upsconline.nic.in SOAP application.
                    </small> */}
                </div>
                <div className="form-field">
                    <label>Subject Code <span className="text-red-500">*</span></label>
                    <div style={{ display: 'flex', alignItems: 'center', border: '1px solid #ced4da', borderRadius: '6px', overflow: 'hidden', background: '#fff' }}>
                        {examIdentifier && (
                            <span style={{ padding: '0.5rem 0.75rem', background: '#f8f9fa', color: '#495057', whiteSpace: 'nowrap', borderRight: '1px solid #ced4da', fontSize: '0.875rem' }}>
                                {examIdentifier}-
                            </span>
                        )}
                        <InputText
                            value={subjectForm.subjectCode}
                            onChange={(e) => onFieldChange('subjectCode', e.target.value)}
                            onBlur={() => onFieldBlur('subjectCode')}
                            placeholder="e.g. GS-1"
                            className={subjectTouched.subjectCode && subjectErrors.subjectCode ? 'p-invalid' : ''}
                            maxLength={40}
                            style={{ flex: 1, border: 'none', boxShadow: 'none', borderRadius: 0, width: '100%' }}
                        />
                    </div>
                    {subjectTouched.subjectCode && subjectErrors.subjectCode && (
                        <small className="p-error">{subjectErrors.subjectCode}</small>
                    )}
                </div>
            </div>

            <div className="form-row two-cols">
                <div className="form-field">
                    <label>Total Questions <span className="text-red-500">*</span></label>
                    <InputText
                        value={subjectForm.totalQuestions}
                        onChange={(e) => onFieldChange('totalQuestions', e.target.value)}
                        onBlur={() => onFieldBlur('totalQuestions')}
                        placeholder="e.g. 100"
                        className={`w-full ${subjectTouched.totalQuestions && subjectErrors.totalQuestions ? 'p-invalid' : ''}`}
                        keyfilter="int"
                        maxLength={3}
                    />
                    {subjectTouched.totalQuestions && subjectErrors.totalQuestions && (
                        <small className="p-error">{subjectErrors.totalQuestions}</small>
                    )}
                </div>
                <div className="form-field">
                    <label>Minimum Experts <span className="text-red-500">*</span></label>
                    <InputText
                        value={subjectForm.minExperts}
                        onChange={(e) => onFieldChange('minExperts', e.target.value)}
                        onBlur={() => onFieldBlur('minExperts')}
                        placeholder="e.g. 2"
                        className={`w-full ${subjectTouched.minExperts && subjectErrors.minExperts ? 'p-invalid' : ''}`}
                        keyfilter="int"
                        maxLength={3}
                    />
                    {subjectTouched.minExperts && subjectErrors.minExperts && (
                        <small className="p-error">{subjectErrors.minExperts}</small>
                    )}
                </div>
            </div>

            <div className="form-field">
                <label>Maximum Experts <span className="text-red-500">*</span></label>
                <InputText
                    value={subjectForm.maxExperts}
                    onChange={(e) => onFieldChange('maxExperts', e.target.value)}
                    onBlur={() => onFieldBlur('maxExperts')}
                    placeholder="e.g. 4"
                    className={`w-full ${subjectTouched.maxExperts && subjectErrors.maxExperts ? 'p-invalid' : ''}`}
                    keyfilter="int"
                    maxLength={3}
                />
                {subjectTouched.maxExperts && subjectErrors.maxExperts && (
                    <small className="p-error">{subjectErrors.maxExperts}</small>
                )}
            </div>
        </div>
    </Dialog>
);

export default SubjectDialog;
