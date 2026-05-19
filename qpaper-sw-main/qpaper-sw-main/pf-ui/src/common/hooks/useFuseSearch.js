import { useMemo, useState } from 'react';
import Fuse from 'fuse.js';
import { useDebounce } from 'use-debounce';

/**
 * Enterprise-grade client-side search hook.
 * Features: Fuzzy matching, Weighted keys, Debouncing, Memoized Indexing.
 * * @param {Array} data - The raw list of data objects to search.
 * @param {Array} keys - Configuration for Fuse.js keys (e.g., ['name', {name: 'code', weight: 2}]).
 * @param {Object} options - Optional Fuse.js overrides (threshold, etc.).
 * @returns {Object} { results, searchTerm, setSearchTerm }
 */
export const useFuseSearch = (data, keys, options = {}) => {
    const [searchTerm, setSearchTerm] = useState('');
    
    // 1. Debounce the input: Wait 300ms after user stops typing before processing
    // This prevents UI stuttering on large datasets.
    const [debouncedTerm] = useDebounce(searchTerm, 300);

    // 2. Memoize the Search Index
    // We only rebuild the Fuse index if the source DATA changes, not on every render.
    const fuse = useMemo(() => {
        return new Fuse(data, {
            keys: keys,
            // 0.0 = perfect match, 1.0 = match anything. 
            // 0.3 is the enterprise sweet spot for typo tolerance without false positives.
            threshold: 0.3, 
            ignoreLocation: true, // Search anywhere in the string, not just the start
            minMatchCharLength: 2, // Performance: Don't search single chars
            ...options
        });
    }, [data, keys, options]);

    // 3. Compute Results
    const results = useMemo(() => {
        // Optimization: return raw data immediately if search is empty
        if (!debouncedTerm || debouncedTerm.trim().length === 0) {
            return data;
        }

        // Perform search
        const searchResults = fuse.search(debouncedTerm);
        
        // Fuse returns { item, refIndex, score }. We map back to the original data structure.
        return searchResults.map(result => result.item);
    }, [fuse, debouncedTerm, data]);

    return {
        results,
        searchTerm,
        setSearchTerm
    };
};