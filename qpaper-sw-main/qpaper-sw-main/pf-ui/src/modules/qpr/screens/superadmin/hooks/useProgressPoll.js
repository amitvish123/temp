import { useEffect, useRef, useState, useCallback } from 'react';

/**
 * Generic polling hook for the qpc /export/progress and /import/progress
 * endpoints. Caller passes a fetcher (already bound to its examIdentifier/year)
 * and starts/stops polling explicitly.
 *
 * The hook stops polling automatically when the server reports stage="done"
 * or stage="failed" so callers don't have to debounce that themselves.
 *
 * @param {Function} fetcher  () => Promise<ProgressDto>
 * @param {Object}   options  { intervalMs?: number }
 * @returns {{ progress, isPolling, start, stop, reset }}
 */
export const useProgressPoll = (fetcher, { intervalMs = 1500 } = {}) => {
    const [progress, setProgress] = useState(null);
    const [isPolling, setIsPolling] = useState(false);
    const timerRef = useRef(null);
    const fetcherRef = useRef(fetcher);
    fetcherRef.current = fetcher;

    const clearTimer = () => {
        if (timerRef.current) {
            clearTimeout(timerRef.current);
            timerRef.current = null;
        }
    };

    const tick = useCallback(async () => {
        try {
            const snapshot = await fetcherRef.current();
            setProgress(snapshot);
            const stage = snapshot?.stage;
            if (stage === 'done' || stage === 'failed') {
                setIsPolling(false);
                clearTimer();
                return;
            }
        } catch {
            // swallow — polling continues; transient network errors shouldn't kill the bar
        }
        timerRef.current = setTimeout(tick, intervalMs);
    }, [intervalMs]);

    const start = useCallback(() => {
        clearTimer();
        setIsPolling(true);
        // Delay the first tick by 1 s so the backend has time to overwrite any
        // stale "done" state from a previous run before the first poll fires.
        // (The backend receives the import/export request and calls
        // progressTracker.start() in ~50–100 ms; 1 s is a safe margin.)
        timerRef.current = setTimeout(tick, 1000);
    }, [tick]);

    const stop = useCallback(() => {
        setIsPolling(false);
        clearTimer();
    }, []);

    const reset = useCallback(() => {
        stop();
        setProgress(null);
    }, [stop]);

    // Cleanup on unmount
    useEffect(() => () => clearTimer(), []);

    return { progress, isPolling, start, stop, reset };
};
