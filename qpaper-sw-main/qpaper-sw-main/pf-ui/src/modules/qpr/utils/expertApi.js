/**
 * Expert API - Network layer for expert-related operations
 */
import { apiPost } from '@/common/utils/api';

// --- Configuration ---
const EXPERT_API_BASE = import.meta.env.VITE_API_BASE_URL || '';
const EXPERT_API_BASE_PATH = import.meta.env.VITE_API_EXPERT_BASE || '/qpaper-contest-service/expert';

const ENDPOINTS = {
    QUESTIONS_LIST: '/questions/list',
    CONTESTS_DETAILS: '/contests/details',
    REVIEW_SUBMIT: '/review/submit',
    UPDATE_ATTACHMENT: '/updateAttachment',
};

// --- Helpers ---

/**
 * Constructs the full URL for the expert service
 */
const getExpertUrl = (endpoint) => `${EXPERT_API_BASE}${EXPERT_API_BASE_PATH}${endpoint}`;

/**
 * Standardizes the base payload required by the backend architecture.
 * (Even though api.js adds the Auth header, your backend still expects it in the body).
 */
const getBasePayload = () => {
    const token = localStorage.getItem('authToken');
    if (!token) {
        throw new Error('Authentication token not found. Please login again.');
    }
    return {
        requestInfo: { authToken: token }
    };
};

// --- Utilities ---

export const getExpertIdFromStorage = () => {
    try {
        const userDetailsStr = localStorage.getItem('userDetails');
        if (!userDetailsStr) return null;
        
        const userDetails = JSON.parse(userDetailsStr);
        return userDetails?.uuid || userDetails?.userId || userDetails?.id || null;
    } catch (error) {
        console.warn('Failed to parse userDetails for expertId:', error);
        return null;
    }
};

// --- API Methods ---

/**
 * Get expert questions list
 * @returns {Promise<Array>} List of assigned questions
 */
export const getExpertQuestionsList = async () => {
    // Notice how clean this is! No manual headers needed anymore.
    return apiPost(getExpertUrl(ENDPOINTS.QUESTIONS_LIST), getBasePayload());
};

/**
 * Get expert contests details for a specific question with pagination
 * @param {string} masterQnCode - Master question code
 * @param {number} page - Current page number (default: 0)
 * @param {number} size - Number of records per page (default: 10)
 * @returns {Promise<Object>} Contests details 
 */
export const getExpertContestsDetails = async (masterQnCode, page = 0, size = 10) => {
    if (!masterQnCode) throw new Error('Master question code is required');

    const requestBody = {
        ...getBasePayload(),
        masterQnCode,
        page,
        size,
    };

    return apiPost(getExpertUrl(ENDPOINTS.CONTESTS_DETAILS), requestBody);
};

/**
 * Submit expert review/verdict for a question
 * @param {Object} params - Review submission parameters
 * @param {string} params.masterQnCode - Master question code
 * @param {string} params.reviewText - Expert remarks/opinion text
 * @param {string|null} params.recommendedOption - Recommended key (if changing key)
 * @param {string} params.recommendedDecision - Recommended decision (e.g. NO change, CHANGE_KEY, DROP)
 * @param {string|null} params.fileStoreId - Optional filestore ID for attachment
 * @returns {Promise<Object>} Submit response
 */
export const submitExpertReview = async (params) => {
    const { masterQnCode, reviewText, recommendedOption, recommendedDecision } = params;

    if (!masterQnCode) throw new Error('Master question code is required');

    const requestBody = {
        ...getBasePayload(),
        masterQnCode,
        reviewText,
        recommendedOption,
        recommendedDecision,
    };

    // The manual { 'Authorization': `Bearer ${token}` } is gone!
    // api.js handles it globally now.
    return apiPost(getExpertUrl(ENDPOINTS.REVIEW_SUBMIT), requestBody);
};

/**
 * Update attachment on expert review immediately (without full submit)
 * @param {Object} params
 * @param {string} params.masterQnCode
 * @param {string|null} params.fileStoreId
 * @param {string|null} params.fileName
 */
export const updateExpertAttachment = async ({ masterQnCode, fileStoreId, fileName }) => {
    if (!masterQnCode) throw new Error('Master question code is required');

    const requestBody = {
        ...getBasePayload(),
        masterQnCode,
        fileStoreId: fileStoreId || null,
        fileName: fileName || null,
    };

    return apiPost(getExpertUrl(ENDPOINTS.UPDATE_ATTACHMENT), requestBody);
};