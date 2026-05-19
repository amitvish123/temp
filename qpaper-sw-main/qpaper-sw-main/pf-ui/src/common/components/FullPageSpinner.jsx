import React from 'react';
import { ProgressSpinner } from 'primereact/progressspinner';

/**
 * A centralized loading spinner component that centers itself 
 * relative to the viewport height. 
 * Used primarily for Route Suspense fallbacks.
 */
export const FullPageSpinner = () => {
    return (
        <div className="flex align-items-center justify-content-center w-full" style={{ minHeight: '80vh' }}>
            <ProgressSpinner 
                style={{ width: '50px', height: '50px' }} 
                strokeWidth="4" 
                animationDuration=".5s" 
            />
        </div>
    );
};

