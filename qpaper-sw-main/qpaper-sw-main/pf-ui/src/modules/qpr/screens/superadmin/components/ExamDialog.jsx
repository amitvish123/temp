import React from 'react';
import { Dialog } from 'primereact/dialog';
import { Button } from 'primereact/button';
import { InputText } from 'primereact/inputtext';
import { Calendar } from 'primereact/calendar';
import { Dropdown } from 'primereact/dropdown';

const EXPERT_REVIEW_STATUS_OPTIONS = [
    { label: 'Pending', value: 'PENDING' },
    { label: 'Completed', value: 'COMPLETED' },
];

const ExamDialog = ({
    visible,
    onHide,
    isEdit,
    examForm,
    examErrors,
    examTouched,
    onFieldChange,
    onFieldBlur,
    onSave,
    submitLabel,
    isSubmitDisabled,
}) => (
    <Dialog
        header={isEdit ? 'Edit Exam' : 'Add Exam'}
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
                    <label>Exam Name <span className="text-red-500">*</span></label>
                    <InputText
                        value={examForm.examName}
                        onChange={(e) => onFieldChange('examName', e.target.value)}
                        onBlur={() => onFieldBlur('examName')}
                        placeholder="Exam name"
                        className={`w-full ${examTouched.examName && examErrors.examName ? 'p-invalid' : ''}`}
                        maxLength={50}
                    />
                    {examTouched.examName && examErrors.examName && (
                        <small className="p-error">{examErrors.examName}</small>
                    )}
                </div>
                <div className="form-field">
                    <label>Exam Year <span className="text-red-500">*</span></label>
                    <InputText
                        value={examForm.examYear}
                        onChange={(e) => onFieldChange('examYear', e.target.value)}
                        onBlur={() => onFieldBlur('examYear')}
                        placeholder="e.g. 2024"
                        className={`w-full ${examTouched.examYear && examErrors.examYear ? 'p-invalid' : ''}`}
                        keyfilter="int"
                        maxLength={4}
                        disabled={!!isEdit}
                    />
                    {examTouched.examYear && examErrors.examYear && (
                        <small className="p-error">{examErrors.examYear}</small>
                    )}
                    {/* <small className="flex items-center gap-1 mt-1" style={{ fontSize: '12px', color: 'coral' }}>
                        <i className="pi pi-info-circle" style={{ fontSize: '12px' }} />
                        Exam Year should match with the exam year as set in upsconline.nic.in SOAP application.
                    </small> */}
                </div>
            </div>

            <div className="form-row two-cols">
                <div className="form-field">
                    <label>Exam Identifier <span className="text-red-500">*</span></label>
                    <InputText
                        value={examForm.examIdentifier}
                        onChange={(e) => onFieldChange('examIdentifier', e.target.value)}
                        onBlur={() => onFieldBlur('examIdentifier')}
                        placeholder="e.g. UPSC-2024"
                        className={`w-full ${examTouched.examIdentifier && examErrors.examIdentifier ? 'p-invalid' : ''}`}
                        disabled={!!isEdit}
                        maxLength={50}
                    />
                    {examTouched.examIdentifier && examErrors.examIdentifier && (
                        <small className="p-error">{examErrors.examIdentifier}</small>
                    )}
                    {/* <small className="flex items-center gap-1 mt-1" style={{ fontSize: '12px', color: 'coral' }}>
                        <i className="pi pi-info-circle" style={{ fontSize: '12px' }} />
                        Exam Identifier should match with the identifier as set in upsconline.nic.in SOAP application.
                    </small> */}
                </div>
                <div className="form-field">
                    <label>Exam Date <span className="text-red-500">*</span></label>
                    <Calendar
                        value={examForm.examDate}
                        onChange={(e) => onFieldChange('examDate', e.value)}
                        onBlur={() => onFieldBlur('examDate')}
                        showIcon
                        className={`w-full ${examTouched.examDate && examErrors.examDate ? 'p-invalid' : ''}`}
                        dateFormat="dd-mm-yy"
                        placeholder="Select Date"
                        readOnlyInput
                    />
                    {examTouched.examDate && examErrors.examDate && (
                        <small className="p-error">{examErrors.examDate}</small>
                    )}
                </div>
            </div>

            {isEdit && (
                <div className="form-row">
                    <div className="form-field">
                        <label>Expert Review Status <span className="text-red-500">*</span></label>
                        <Dropdown
                            value={examForm.expertReviewStatus}
                            options={EXPERT_REVIEW_STATUS_OPTIONS}
                            onChange={(e) => onFieldChange('expertReviewStatus', e.value)}
                            placeholder="Select status"
                            className="w-full"
                        />
                    </div>
                </div>
            )}

            <div className="form-row two-cols">
                <div className="form-field">
                    <label>Representation Start (Date &amp; Time) <span className="text-red-500">*</span></label>
                    <Calendar
                        value={examForm.contestStartTime}
                        onChange={(e) => onFieldChange('contestStartTime', e.value)}
                        onBlur={() => onFieldBlur('contestStartTime')}
                        showIcon
                        showTime
                        hourFormat="24"
                        className={`w-full ${examTouched.contestStartTime && examErrors.contestStartTime ? 'p-invalid' : ''}`}
                        dateFormat="dd-mm-yy"
                        placeholder="Select start date and time"
                    />
                    {examTouched.contestStartTime && examErrors.contestStartTime && (
                        <small className="p-error">{examErrors.contestStartTime}</small>
                    )}
                </div>
                <div className="form-field">
                    <label>Representation End (Date &amp; Time) <span className="text-red-500">*</span></label>
                    <Calendar
                        value={examForm.contestEndTime}
                        onChange={(e) => onFieldChange('contestEndTime', e.value)}
                        onBlur={() => onFieldBlur('contestEndTime')}
                        showIcon
                        showTime
                        hourFormat="24"
                        className={`w-full ${examTouched.contestEndTime && examErrors.contestEndTime ? 'p-invalid' : ''}`}
                        dateFormat="dd-mm-yy"
                        placeholder="Select end date and time"
                    />
                    {examTouched.contestEndTime && examErrors.contestEndTime && (
                        <small className="p-error">{examErrors.contestEndTime}</small>
                    )}
                </div>
            </div>
        </div>
    </Dialog>
);

export default ExamDialog;
