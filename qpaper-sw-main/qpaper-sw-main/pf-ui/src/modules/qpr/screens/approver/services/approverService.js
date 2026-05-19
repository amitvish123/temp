import {
    getApproverContestsDetails,
    submitApproverDecision,
    getApproverQuestionsList
} from '@/modules/qpr/utils/approverApi';

/**
 * Fetches and normalizes the list of questions assigned to the Approver.
 */
export const fetchApproverDashboardList = async () => {
    const apiData = await getApproverQuestionsList();

    // Map Backend DTO to UI Model
    const mapped = (apiData || []).map(item => ({
        id: item.masterQnCode || item.id,
        masterQnCode: item.masterQnCode,
        displayId: item.setANum || '-',
        questionText: item.questionText || 'No text available',
        subjectName: item.subjectName || 'General',

        // Stats
        expertReviewCount: item.expertReviewCount || 0,
        contestCount: item.contestCount || 0,

        // Status Logic
        isResolved: !!item.isResolved,
        statusLabel: item.isResolved ? 'Approved' : 'Pending',
        statusIcon: item.isResolved ? 'pi-check-circle' : 'pi-clock',
        statusClass: item.isResolved ? 'resolved' : 'pending',

        // Action Logic
        actionLabel: item.isResolved ? "Edit" : "Validate",
        actionIcon: item.isResolved ? "pi pi-pen-to-square" : "pi pi-check-square",
        actionBtnClass: item.isResolved ? 'btn-view' : 'btn-approve',
        isOutlined: item.isResolved
    }));

    // Sort: group by subject (A→Z), then by question number (ascending) within each subject
    return mapped.sort((a, b) => {
        const subjectDiff = (a.subjectName || '').localeCompare(b.subjectName || '');
        if (subjectDiff !== 0) return subjectDiff;
        return (Number(a.displayId) || 0) - (Number(b.displayId) || 0);
    });
};

/**
 * Fetches the master question details and expert verdicts (WITHOUT contests).
 */
export const fetchApproverQuestionDetails = async (questionId) => {
    // NOTE: Ideally, the backend provides a lightweight endpoint for this.
    // For now, we use the same endpoint but ignore the contests array.
    const data = await getApproverContestsDetails(questionId);

    // Parse Approver resolution data.
    // Backend sends the final approver decision inside `data.resolution`:
    // {
    //   reviewText, recommendedDecision, recommendedOption, fileStoreId, fileName, ...
    // }
    const res = data.resolution || {};
    const parsedDecision = res.recommendedDecision || null;
    const parsedOption = res.recommendedOption || null;
    const parsedRemarks = res.reviewText || '';
    const parsedFileId = res.fileStoreId || null;
    const parsedFileName = res.fileName || null;

    return {
        id: data.masterQnCode,
        masterQnCode: data.masterQnCode,
        questionId: data.masterQnCode,
        subject: data.subject || 'General',
        officialAnswer: data.currentKeyAnswer || data.officialAnswer || null,

        // Map the expert verdicts
        expertVerdicts: (data.expertReviews || []).map(review => ({
            decision: review.recommendedOption ? 'ACCEPTED' : 'NO_CHANGE',
            newKey: review.recommendedOption,
            remarks: review.reviewText || '',
            expertId: review.expertId,
            expertName: review.expertName || '',
            createdAt: review.createdAt,
        })),

        englishFileStoreId: data.englishQnFileStoreId,
        hindiFileStoreId: data.hindiQnFileStoreId,

        resolutionDecision: parsedDecision,
        resolutionOption: parsedOption,
        resolutionRemarks: parsedRemarks,
        resolutionFileStoreId: parsedFileId,
        resolutionFileName: parsedFileName,

        // REMOVED: contests and totalContests
    };
};

/**
 *  Fetches paginated contests for a specific question (Approver View).
 * @param {string} questionId 
 * @param {number} page - Current page number
 * @param {number} size - Number of records per page
 */
export const fetchApproverPaginatedContests = async (questionId, page, size) => {
    // --- FUTURE API CALL ---
    // Example: await getApproverContestsListPaginated(questionId, { page, size });

    // TEMPORARY MOCK: Fetching the old way and injecting page/size
    // Make sure your getApproverContestsDetails in approverApi.js is updated 
    // to accept and send `page` and `size` just like the expert API!
    const data = await getApproverContestsDetails(questionId, page, size);

    const normalizedContests = (data?.contests || []).map(item => ({
        contestID: item.id?.toString(),
        candidateId: item.candidateName || item.id?.toString(),
        claimedAnswer: item.candidateOption,
        remark: item.reason || '',
        files: item.files || [],
        groupId: item.userGroupId || item.groupId
    }));

    return {
        items: normalizedContests,
        totalRecords: data?.totalContests || 0, // Ensure backend returns this
        currentPage: page,
        pageSize: size
    };
};

/**
 * Handles the approver decision submission.
 */
export const submitApproverAction = async (payload) => {
    const { decision, recommendedOption, remarks, masterQnCode } = payload;

    return await submitApproverDecision({
        masterQnCode,
        reviewText: remarks,
        recommendedDecision: decision,
        recommendedOption: recommendedOption ?? null,
    });
};