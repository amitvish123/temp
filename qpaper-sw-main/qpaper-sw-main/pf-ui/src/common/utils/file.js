export const getFileIcon = (file) => {
    if (!file) return { iconClass: 'pi pi-file', isImage: false, previewUrl: null };

    // Handle both File objects (local) and API objects (server)
    const fileName = file.name || file.fileName || '';
    
    // Determine type based on extension
    const isImage = /\.(jpg|jpeg|png|gif|webp)$/i.test(fileName);
    const isPdf = /\.pdf$/i.test(fileName);

    let iconClass = 'pi pi-file';
    if (isImage) iconClass = 'pi pi-image';
    else if (isPdf) iconClass = 'pi pi-file-pdf';

    // CRITICAL FIX: Only create object URL if it is a real File or Blob
    let previewUrl = null;
    if (isImage && (file instanceof File || file instanceof Blob)) {
        previewUrl = URL.createObjectURL(file);
    } 
    // Optional: If you have a thumbnail URL from server, map it here
    // else if (isImage && file.fileStoreId) { 
    //    previewUrl = file.thumbnailUrl; 
    // }

    return { iconClass, isImage, isPdf, previewUrl };
};