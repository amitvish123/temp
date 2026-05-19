import React, { useState, useRef } from 'react';
import { Dialog } from 'primereact/dialog';
import { Button } from 'primereact/button';
import './BulkUploadDialog.scss';

export const BulkUploadDialog = ({ 
    label = "Upload Excel", 
    title, 
    apiFunction, 
    toastRef,
    onSuccess 
}) => {
    const [file, setFile] = useState(null);
    const [showDialog, setShowDialog] = useState(false);
    const [isUploading, setIsUploading] = useState(false);
    const fileInputRef = useRef(null);

    // 1. Handle File Selection (Triggers Dialog)
    const handleFileSelect = (event) => {
        const selected = event.target.files?.[0];
        if (!selected) return;
        
        setFile(selected);
        setShowDialog(true);
        event.target.value = null; // Reset to allow re-selection
    };

    // 2. Handle API Call
    const handleConfirmUpload = async () => {
        setIsUploading(true);
        try {
            const response = await apiFunction(file);
            
            toastRef.current?.show({ 
                severity: 'success', 
                summary: 'Upload Successful', 
                detail: response?.finalMessage || `${title} list updated successfully.`,
                life: 6000,
            });
            
            if (onSuccess) onSuccess();
            
            // Close and Cleanup
            setShowDialog(false);
            setFile(null);
        } catch (error) {
            console.error("Upload failed", error);
            toastRef.current?.show({
                severity: 'error',
                summary: 'Upload Failed',
                detail: error.message || 'An unknown error occurred.',
                life: 20000,
            });
            // Keep dialog open on error for retry
        } finally {
            setIsUploading(false);
        }
    };

    const dialogFooter = (
        <div className="upload-dialog-footer">
            <Button 
                label="Cancel" 
                icon="pi pi-times" 
                onClick={() => {
                    setShowDialog(false);
                    setFile(null);
                }} 
                className="p-button-text btn-cancel" 
                disabled={isUploading}
            />
            <Button 
                label={isUploading ? "Uploading..." : "Upload"} 
                icon={isUploading ? "pi pi-spin pi-spinner" : "pi pi-check"} 
                onClick={handleConfirmUpload} 
                className="btn-upload-confirm" 
                disabled={isUploading}
                autoFocus 
            />
        </div>
    );

    return (
        <>
            {/* Trigger Button & Hidden Input */}
            <input 
                ref={fileInputRef} 
                type="file" 
                accept=".xlsx,.xls,.xlsm" 
                style={{ display: 'none' }} 
                onChange={handleFileSelect} 
            />
            <Button 
                label={label} 
                icon="pi pi-upload" 
                className="btn-upload" 
                onClick={() => fileInputRef.current?.click()} 
            />

            {/* Confirmation Dialog */}
            <Dialog
                header="Confirm Upload"
                visible={showDialog}
                style={{ width: '450px' }}
                footer={dialogFooter}
                onHide={() => {
                    if (!isUploading) {
                        setShowDialog(false);
                        setFile(null);
                    }
                }}
                className="upload-confirm-dialog"
                closable={!isUploading}
            >
                <div className="dialog-body-content">
                    <p className="confirm-message">Upload <strong>{file?.name}</strong>?</p>
                    <div className="confirm-notes">
                        <ul>
                            <li>This will update the master list of <strong>{title}</strong>.</li>
                        </ul>
                    </div>
                </div>
            </Dialog>
        </>
    );
};