import {
    getExpertQuestionsList,
    getExpertContestsDetails,
    submitExpertReview,
    getExpertIdFromStorage
    // TODO: Import the new paginated API call from your API definitions
    // getExpertContestsListPaginated 
} from '@/modules/qpr/utils/expertApi';

/**
 * Fetches the master question details (without contests).
 */
export const fetchExpertQuestionDetails = async (questionId) => {
    // NOTE: Backend should ideally have a lightweight endpoint that just returns question details
    const data = await getExpertContestsDetails(questionId);

    return {
        id: data.masterQnCode,
        masterQnCode: data.masterQnCode,
        questionId: data.masterQnCode,
        subject: data.subject,
        officialAnswer: data.currentKeyAnswer || null,
        text: '',
        stats: data.candidateOptionCounts || { A: 0, B: 0, C: 0, D: 0 },
        expertReviews: data.expertReviews || null,
        englishFileStoreId: data.englishQnFileStoreId,
        hindiFileStoreId: data.hindiQnFileStoreId,
        reviewText: data.reviewText || '', 
        recommendedOption: data.recommendedOption || null,
        recommendedDecision: data.recommendedDecision || null,
        fileStoreId: data.fileStoreId || null,
        fileName: data.fileName || null,

        // Removed: 'contests' and 'totalContests' mapping, as they are now handled separately
    };
};

/**
 * Fetches paginated contests for a specific question.
 * @param {string} questionId 
 * @param {number} page - Current page number
 * @param {number} size - Number of records per page
 */
export const fetchPaginatedContests = async (questionId, page, size) => {
    // --- FUTURE API CALL ---
    // Example: await getExpertContestsListPaginated(questionId, { page, size });
    
    // TEMPORARY MOCK: Fetching the old way just to get some data
    const data = await getExpertContestsDetails(questionId, page, size) 

    const normalizedContests = (data.contests || []).map(item => ({
        contestID: item.id?.toString(),
        candidateId: item.candidateName || item.id?.toString(),
        claimedAnswer: item.candidateOption,
        remark: item.reason || '',
        files: item.files || [],
        groupId: item.userGroupId || item.groupId
    }));

    return {
        items: normalizedContests, 
        totalRecords: data?.totalContests || 0,
        currentPage: page,
        pageSize: size
    };
};

/**
 * Handles the submission logic, including injecting the Expert ID.
 */
export const submitExpertDecision = async (payload) => {
    const { decision, recommendedOption, remarks, masterQnCode } = payload;

    const expertId = getExpertIdFromStorage();
    if (!expertId) {
        throw new Error('Expert ID (UUID) not found. Please login again.');
    }

    return await submitExpertReview({
        masterQnCode,
        reviewText: remarks,
        recommendedDecision: decision,
        recommendedOption: recommendedOption ?? null,
    });
};

/**
 * Fetches and normalizes the list of assigned questions for the expert dashboard.
 */
export const fetchExpertDashboardList = async () => {
    const apiData = await getExpertQuestionsList();

    // Map Backend DTO to UI Model
    const mapped = (apiData || []).map(item => ({
        id: item.masterQnCode || item.id,
        masterQnCode: item.masterQnCode,
        displayId: item.setANum || '-',
        questionText: item.questionText || 'No text available',
        subjectName: item.subjectName || 'General',
        contestCount: item.contestCount || 0,
        isReviewed: !!item.isReviewed,
        statusLabel: item.isReviewed ? 'Reviewed' : 'Pending',
        statusIcon: item.isReviewed ? 'pi-check-circle' : 'pi-clock',
        statusClass: item.isReviewed ? 'reviewed' : 'pending'
    }));

    // Sort: group by subject (A→Z), then by question number (ascending) within each subject
    return mapped.sort((a, b) => {
        const subjectDiff = (a.subjectName || '').localeCompare(b.subjectName || '');
        if (subjectDiff !== 0) return subjectDiff;
        return (Number(a.displayId) || 0) - (Number(b.displayId) || 0);
    });
};