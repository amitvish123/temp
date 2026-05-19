/**
 * Approver API - API calls for approver-related operations
 */
import { apiPost } from '@/common/utils/api';

// API endpoints from environment variables with fallbacks
const APPROVER_API_BASE = import.meta.env.VITE_API_BASE_URL || '';
const APPROVER_API_BASE_PATH = import.meta.env.VITE_API_APPROVER_BASE || '/qpaper-contest-service/approver';
const ENDPOINT_QUESTIONS_LIST = import.meta.env.VITE_API_APPROVER_QUESTIONS_LIST || '/questions/list';
const ENDPOINT_CONTESTS_DETAILS = import.meta.env.VITE_API_APPROVER_CONTESTS_DETAILS || '/contests/details';
const ENDPOINT_CONTESTS_RESOLVE = import.meta.env.VITE_API_APPROVER_CONTESTS_RESOLVE || '/contests/resolve';
const ENDPOINT_UPDATE_ATTACHMENT = import.meta.env.VITE_API_APPROVER_UPDATE_ATTACHMENT || '/updateAttachment';

/**
 * Get approver questions list
 * @returns {Promise<Array>} - List of questions for approver review
 */
export const getApproverQuestionsList = async () => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
  };

  return apiPost(
    `${APPROVER_API_BASE}${APPROVER_API_BASE_PATH}${ENDPOINT_QUESTIONS_LIST}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Get approver contests details for a specific question
 * @param {string} masterQnCode - Master question code
 * @returns {Promise<Object>} - Contests details with candidate claims and expert reviews
 */
export const getApproverContestsDetails = async (masterQnCode, page = 0, size = 10) => {
  if (!masterQnCode) {
    throw new Error('Master question code is required');
  }
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    masterQnCode: masterQnCode,
    page: page,
    size: size,
  };

  return apiPost(
    `${APPROVER_API_BASE}${APPROVER_API_BASE_PATH}${ENDPOINT_CONTESTS_DETAILS}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Submit approver decision/resolution for a question
 * Payload shape aligned with expert submit:
 * {
 *   requestInfo: { authToken },
 *   masterQnCode,
 *   reviewText,
 *   recommendedDecision,
 *   recommendedOption,
 *   fileStoreId
 * }
 * @param {Object} params
 * @param {string} params.masterQnCode
 * @param {string} params.reviewText
 * @param {string} params.recommendedDecision
 * @param {string|null} params.recommendedOption
 * @param {string|null} params.fileStoreId
 * @returns {Promise<Object>}
 */
export const submitApproverDecision = async (params) => {
  const { masterQnCode, reviewText, recommendedDecision, recommendedOption } = params;

  if (!masterQnCode) {
    throw new Error('Master question code is required');
  }
  if (!recommendedDecision) {
    throw new Error('recommendedDecision is required');
  }

  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    masterQnCode,
    reviewText: reviewText || '',
    recommendedDecision,
    recommendedOption: recommendedOption || null,
  };

  return apiPost(
    `${APPROVER_API_BASE}${APPROVER_API_BASE_PATH}${ENDPOINT_CONTESTS_RESOLVE}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Update attachment on approver resolution immediately (without full submit)
 * @param {Object} params
 * @param {string} params.masterQnCode
 * @param {string|null} params.fileStoreId
 * @param {string|null} params.fileName
 */
export const updateApproverAttachment = async ({ masterQnCode, fileStoreId, fileName }) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }
  if (!masterQnCode) {
    throw new Error('Master question code is required');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    masterQnCode,
    fileStoreId: fileStoreId || null,
    fileName: fileName || null,
  };

  return apiPost(
    `${APPROVER_API_BASE}${APPROVER_API_BASE_PATH}${ENDPOINT_UPDATE_ATTACHMENT}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

