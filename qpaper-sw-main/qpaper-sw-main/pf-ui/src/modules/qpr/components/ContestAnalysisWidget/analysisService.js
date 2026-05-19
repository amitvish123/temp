export const fetchAnalysisSummary = async (masterQnCode, config) => {
    const options = ['A', 'B', 'C', 'D', 'N'];
    const results = await Promise.all(
        options.map(async (opt) => {
            const rawGroups = await config.summaryApi(masterQnCode, opt);
            const mappedGroups = config.mapSummary(rawGroups);
            const totalCount = mappedGroups.reduce((acc, curr) => acc + (curr.contestCount || 0), 0);
            return { option: opt, totalCount, groups: mappedGroups };
        })
    );
    return results.filter(item => item.totalCount > 0).sort((a, b) => b.totalCount - a.totalCount);
};

// --- ADDED page AND size ---
export const fetchGroupDetails = async (masterQnCode, groupId, option, config, page, size) => {
    
    // 1. Pass page and size down to your actual API call strategy
    const response = await config.detailApi(masterQnCode, groupId, option, page, size);
    
    // 2. Handle the new API response structure. 
    // If the backend is paginated, it probably returns an object (e.g., response.contests) instead of a direct array.
    const rawData = Array.isArray(response) ? response : (response?.contests || response?.items || []);

    const mappedItems = rawData.map((c) => ({
        contestID: c.id?.toString(),
        candidateId: c.candidateName,
        claimedAnswer: c.candidateOption,
        remark: c.reason || '',
        files: c.files || [],
        groupId: groupId
    }));

    // 3. Return the exact object structure that CompactContestList expects
    return {
        items: mappedItems,
        // Grab the total count from the backend response, fallback to length if missing
        totalRecords: response?.totalContests || response?.totalRecords || mappedItems.length 
    };
};