import React from 'react';
import { Dialog } from 'primereact/dialog';
import { Button } from 'primereact/button';
import { Checkbox } from 'primereact/checkbox';
import './ConfirmDialog.scss';

/**
 * Reusable Confirmation Dialog Component
 * 
 * @param {Object} props
 * @param {boolean} props.visible - Controls dialog visibility
 * @param {Function} props.onHide - Callback when dialog is closed (via X or backdrop)
 * @param {string} props.title - Dialog title (e.g., "Confirm submission")
 * @param {string} props.message - Main message text (e.g., "You are about to submit...")
 * @param {string[]} props.notes - Array of bullet point notes (e.g., ["they cannot be edited", "they will be forwarded"])
 * @param {string} props.cancelLabel - Cancel button label (default: "Cancel")
 * @param {string} props.confirmLabel - Confirm button label (default: "Submit")
 * @param {Function} props.onConfirm - Callback when confirm button is clicked
 * @param {Function} props.onCancel - Optional callback when cancel button is clicked (defaults to onHide)
 * @param {boolean} props.loading - Shows loading state on confirm button
 * @param {boolean} props.disabled - Disables both buttons
 * @param {string} props.confirmButtonClassName - Additional CSS class for confirm button
 * @param {boolean} props.showCloseIcon - Show/hide close icon (default: true)
 * @param {boolean} props.showCancelButton - Show/hide the cancel button (default: true)
 * @param {string} props.variant - 'default' (wide) or 'info' (narrow, for simple messages)
 * @param {boolean} props.showHeader - Show/hide the dialog header/title bar (default: true)
 * @param {string} props.confirmationCheckboxLabel - Optional label for confirmation checkbox (enables checkbox)
 * @param {boolean} props.confirmationChecked - Checked state for confirmation checkbox (when label is set)
 * @param {Function} props.onConfirmationCheckChange - Callback when checkbox changes (e) => void
 * @param {React.ReactNode} props.children - Optional custom content (rendered after message and notes)
 * @param {string} props.contentAlign - 'left' | 'center' – align header and content (default: from variant; 'info' uses center)
 */
const ConfirmDialog = ({
    visible,
    onHide,
    title,
    message,
    notes = [],
    cancelLabel = 'Cancel',
    confirmLabel = 'Submit',
    onConfirm,
    onCancel,
    loading = false,
    disabled = false,
    confirmButtonClassName = '',
    showCloseIcon = true,
    showCancelButton = true,
    variant = 'default',
    showHeader = true,
    confirmationCheckboxLabel,
    confirmationChecked = false,
    onConfirmationCheckChange,
    children,
    contentAlign,
}) => {
    const handleCancel = () => {
        if (onCancel) {
            onCancel();
        } else {
            onHide();
        }
    };

    const handleConfirm = () => {
        if (onConfirm && !loading && !disabled) {
            onConfirm();
        }
    };

    const canInteract = !loading && !disabled;
    const confirmDisabled = disabled || (confirmationCheckboxLabel && !confirmationChecked);

    return (
        <Dialog
            visible={visible}
            onHide={canInteract ? onHide : undefined}
            header={showHeader ? title : null}
            modal
            className={`confirm-dialog-component ${variant === 'info' ? 'confirm-dialog-component--info' : ''} ${!showHeader ? 'confirm-dialog-component--no-header' : ''} ${contentAlign === 'left' ? 'confirm-dialog-component--content-left' : ''}`}
            closable={showHeader && showCloseIcon && canInteract}
            dismissableMask={canInteract}
            style={
                contentAlign === 'left'
                    ? { width: '35vw', maxWidth: '95vw' }
                    : variant === 'info'
                        ? { width: '420px', maxWidth: '90vw' }
                        : { width: '750px', maxWidth: '90vw' }
            }
            footer={
                <div className={`confirm-dialog-footer ${!showCancelButton ? 'confirm-dialog-footer--single' : ''}`}>
                    {showCancelButton && (
                        <Button
                            label={cancelLabel}
                            className="p-button-outlined btn-cancel"
                            onClick={handleCancel}
                            disabled={!canInteract}
                        />
                    )}
                    <Button
                        label={confirmLabel}
                        className={`btn-confirm ${confirmButtonClassName}`}
                        onClick={handleConfirm}
                        autoFocus
                        loading={loading}
                        disabled={confirmDisabled}
                    />
                </div>
            }
        >
            <div className="confirm-dialog-content">
                {message && (
                    <p className="confirm-dialog-message">{message}</p>
                )}
                
                {notes.length > 0 && (
                    <ol className="confirm-dialog-notes">
                        {notes.map((note, index) => (
                            <li key={index}>{note}</li>
                        ))}
                    </ol>
                )}

                {confirmationCheckboxLabel && (
                    <div className="confirm-dialog-checkbox">
                        <Checkbox
                            inputId="confirm-objection-checkbox"
                            checked={confirmationChecked}
                            onChange={(e) => onConfirmationCheckChange?.(e)}
                        />
                        <label htmlFor="confirm-objection-checkbox">{confirmationCheckboxLabel}</label>
                    </div>
                )}

                {children}
            </div>
        </Dialog>
    );
};

export default ConfirmDialog;

