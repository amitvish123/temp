import { useState, useEffect } from 'react';
import { downloadFile } from '@/modules/qpr/utils/sharedApi';

export const useWorkspaceImages = (question) => {
    // 1. Initialize state based on whether IDs exist
    const [images, setImages] = useState({
        english: null,
        hindi: null
    });
    
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);

    useEffect(() => {
        console.log("1. Hook triggered. IDs - English:", question?.englishFileStoreId, "Hindi:", question?.hindiFileStoreId);

        // If no IDs to fetch, we are done
        if (!question?.englishFileStoreId && !question?.hindiFileStoreId) {
            console.log("2. No image IDs provided. Exiting early.");
            return;
        }

        console.log("2. IDs found, proceeding to fetch images...");

        let isMounted = true;
        const activeUrls = []; // Track URLs created in this specific effect

        const fetchImages = async () => {
            setLoading(true);
            setError(null);

            try {
                // Default to null instead of missing fallback variables
                const results = { english: null, hindi: null }; 
                const promises = [];

                // Fetch English
                if (question.englishFileStoreId) {
                    console.log("3a. Initiating English image fetch...");
                    promises.push(
                        downloadFile(question.englishFileStoreId)
                            .then(blob => {
                                const url = URL.createObjectURL(blob);
                                activeUrls.push(url);
                                results.english = url;
                                console.log("4a. Successfully loaded English image");
                            })
                            .catch(err => {
                                console.error("4a. Failed to load English Q-Image:", err);
                                results.english = null;
                            })
                    );
                }

                // Fetch Hindi
                if (question.hindiFileStoreId) {
                    console.log("3b. Initiating Hindi image fetch...");
                    promises.push(
                        downloadFile(question.hindiFileStoreId)
                            .then(blob => {
                                const url = URL.createObjectURL(blob);
                                activeUrls.push(url);
                                results.hindi = url;
                                console.log("4b. Successfully loaded Hindi image");
                            })
                            .catch(err => {
                                console.error("4b. Failed to load Hindi Q-Image:", err);
                                results.hindi = null;
                            })
                    );
                }

                await Promise.all(promises);

                if (isMounted) {
                    console.log("5. All fetches completed. Setting final image state:", results);
                    setImages(results);
                }
            } catch (err) {
                console.error("CRITICAL ERROR in fetchImages block:", err);
                if (isMounted) setError("Error loading question images.");
            } finally {
                if (isMounted) setLoading(false);
            }
        };

        fetchImages();

        // CLEANUP: Revoke only the Blob URLs created by this effect
        return () => {
            console.log("Cleanup: Revoking object URLs");
            isMounted = false;
            activeUrls.forEach(url => URL.revokeObjectURL(url));
        };
    }, [question?.englishFileStoreId, question?.hindiFileStoreId]);

    return { images, loading, error };
};