// contestService.js

/**
 * Normalizes MIME types for common file extensions.
 */
export const getMimeType = (fileName) => {
    if (!fileName) return 'application/octet-stream';
    const ext = fileName.split('.').pop()?.toLowerCase();
    const mimeTypes = {
        pdf: 'application/pdf',
        jpg: 'image/jpeg',
        jpeg: 'image/jpeg',
        png: 'image/png',
        webp: 'image/webp',
        docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        xlsx: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
    };
    return mimeTypes[ext] || 'application/octet-stream';
};

/**
 * Creates a Blob URL for viewing files.
 */
export const handleBlobView = (blob, fileName) => {
    const type = blob.type && blob.type !== 'application/octet-stream' ? blob.type : getMimeType(fileName);
    const viewBlob = new Blob([blob], { type });
    return window.URL.createObjectURL(viewBlob);
};

/**
 * Triggers a native browser download and cleans up memory.
 */
export const triggerFileDownload = (blob, fileName) => {
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', fileName || 'attachment');
    document.body.appendChild(link);
    link.click();
    
    // Cleanup: Crucial for enterprise apps to prevent memory leaks
    document.body.removeChild(link);
    window.URL.revokeObjectURL(url);
};