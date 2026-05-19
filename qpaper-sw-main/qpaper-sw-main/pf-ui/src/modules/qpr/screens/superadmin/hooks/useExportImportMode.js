import { useCallback, useEffect, useState } from 'react';
import {
    getExportImportMode,
    setExportImportMode,
    EXPORT_IMPORT_MODE_KEY,
} from '@/modules/qpr/utils/superAdminApi';

/**
 * React hook for the Super Admin Export/Import mode.
 * Reads from localStorage, syncs across tabs via the `storage` event,
 * and provides a setter that persists the choice.
 *
 * @returns {[string, (mode: string) => void]} [mode, setMode]
 */
export const useExportImportMode = () => {
    const [mode, setModeState] = useState(getExportImportMode);

    useEffect(() => {
        const onStorage = (e) => {
            if (e.key === EXPORT_IMPORT_MODE_KEY) {
                setModeState(getExportImportMode());
            }
        };
        window.addEventListener('storage', onStorage);
        return () => window.removeEventListener('storage', onStorage);
    }, []);

    const setMode = useCallback((nextMode) => {
        setExportImportMode(nextMode);
        setModeState(getExportImportMode());
    }, []);

    return [mode, setMode];
};
