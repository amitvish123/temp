import React from 'react';
import { Dialog } from 'primereact/dialog';

const FileViewerDialog = ({ visible, url, type, fileName, onHide }) => {
    return (
        <Dialog
            visible={visible}
            onHide={onHide}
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
                    {fileName || 'File Preview'}
                </div>
            }
        >
            {url && (
                type?.startsWith('image/') ? (
                    <img
                        src={url}
                        alt={fileName || 'Preview'}
                        style={{ 
                            maxWidth: '100%', 
                            maxHeight: 'calc(100% - 1rem)',
                            objectFit: 'contain'
                        }}
                    />
                ) : (
                    <iframe
                        src={url}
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
    );
};

export default FileViewerDialog;