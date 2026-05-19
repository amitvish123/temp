import { useQuery } from '@tanstack/react-query';
import { fetchAnalysisSummary, fetchGroupDetails } from './analysisService';

export const useAnalysisSummary = (masterQnCode, config) => {
    return useQuery({
        queryKey: ['analysisSummary', masterQnCode, config.type],
        queryFn: () => fetchAnalysisSummary(masterQnCode, config),
        enabled: !!masterQnCode,
        staleTime: 5 * 60 * 1000, // Cache for 5 mins
    });
};

// --- ADDED page AND size ---
export const useGroupDetails = (masterQnCode, groupId, option, config, isExpanded, page, size) => {
    return useQuery({
        // Add page and size to the queryKey dependency array
        queryKey: ['groupDetails', masterQnCode, groupId, option, page, size],
        queryFn: () => fetchGroupDetails(masterQnCode, groupId, option, config, page, size),
        enabled: !!isExpanded, // Only fetch when expanded
        staleTime: 10 * 60 * 1000,
        placeholderData: (prev) => prev, // Crucial: Keeps the table from flashing while next page loads
    });
};