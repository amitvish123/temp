import { useState, useCallback, useEffect, useRef } from 'react';

export const useResizableLayout = ({
    initialLeftWidth = 70,
    initialTopHeight = 50, // For vertical split
    minWidth = 25,
    maxWidth = 75,
    minHeight = 20,
    maxHeight = 80
} = {}) => {
    // --- Horizontal State ---
    const [leftWidth, setLeftWidth] = useState(initialLeftWidth);
    const [isResizing, setIsResizing] = useState(false);
    const containerRef = useRef(null);

    // --- Vertical State ---
    const [topHeight, setTopHeight] = useState(initialTopHeight);
    const [isResizingVertical, setIsResizingVertical] = useState(false);
    const leftPanelRef = useRef(null);

    // --- Handlers ---
    const startResizing = useCallback(() => setIsResizing(true), []);
    const stopResizing = useCallback(() => setIsResizing(false), []);
    const startResizingVertical = useCallback(() => setIsResizingVertical(true), []);
    const stopResizingVertical = useCallback(() => setIsResizingVertical(false), []);

    // --- Horizontal Calculation ---
    const resize = useCallback((e) => {
        if (isResizing && containerRef.current) {
            const bounds = containerRef.current.getBoundingClientRect();
            const newWidth = ((e.clientX - bounds.left) / bounds.width) * 100;
            if (newWidth > minWidth && newWidth < maxWidth) {
                setLeftWidth(newWidth);
            }
        }
    }, [isResizing, minWidth, maxWidth]);

    // --- Vertical Calculation ---
    const resizeVertical = useCallback((e) => {
        if (isResizingVertical && leftPanelRef.current) {
            const bounds = leftPanelRef.current.getBoundingClientRect();
            const newHeight = ((e.clientY - bounds.top) / bounds.height) * 100;
            if (newHeight > minHeight && newHeight < maxHeight) {
                setTopHeight(newHeight);
            }
        }
    }, [isResizingVertical, minHeight, maxHeight]);

    // --- Global Listeners ---
    useEffect(() => {
        if (isResizing || isResizingVertical) {
            window.addEventListener('mousemove', isResizing ? resize : resizeVertical);
            window.addEventListener('mouseup', isResizing ? stopResizing : stopResizingVertical);
            
            // UX: Lock selection and cursor
            document.body.style.userSelect = 'none';
            document.body.style.cursor = isResizing ? 'col-resize' : 'row-resize';
        } else {
            window.removeEventListener('mousemove', resize);
            window.removeEventListener('mousemove', resizeVertical);
            window.removeEventListener('mouseup', stopResizing);
            window.removeEventListener('mouseup', stopResizingVertical);
            
            document.body.style.userSelect = '';
            document.body.style.cursor = '';
        }

        return () => {
            window.removeEventListener('mousemove', resize);
            window.removeEventListener('mousemove', resizeVertical);
            window.removeEventListener('mouseup', stopResizing);
            window.removeEventListener('mouseup', stopResizingVertical);
        };
    }, [isResizing, isResizingVertical, resize, resizeVertical, stopResizing, stopResizingVertical]);

    return {
        // Horizontal Props
        containerRef,
        leftWidth,
        isResizing,
        startResizing,

        // Vertical Props
        leftPanelRef,
        topHeight,
        isResizingVertical,
        startResizingVertical
    };
};