/**
 * Candidate API - API calls for candidate-related operations
 */
import { apiGet, apiPost } from '@/common/utils/api';
import { DEV_CANDIDATE_TOKEN, ENABLE_DEV_TOKENS } from '@/common/constants/tokens';

// Base URL (host) and API endpoints from environment variables with fallbacks
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '';
const CANDIDATE_API_BASE =
  import.meta.env.VITE_API_CANDIDATE_BASE || '/qpaper-contest-service/candidate';
const ENDPOINT_PROFILE = import.meta.env.VITE_API_ENDPOINT_PROFILE || '/profile';
const ENDPOINT_KEY_ANSWERS = import.meta.env.VITE_API_ENDPOINT_KEY_ANSWERS || '/key-answers';
const ENDPOINT_SAVE_DRAFT = import.meta.env.VITE_API_ENDPOINT_SAVE_DRAFT || '/contests/draft';
const ENDPOINT_DRAFT_LIST = import.meta.env.VITE_API_ENDPOINT_LIST_CONTESTS || '/contests/list';
const ENDPOINT_SUBMIT_CONTEST = import.meta.env.VITE_API_ENDPOINT_SUBMIT_ALL_CONTESTS ||'/contests/submit';
const ENDPOINT_DELETE_CONTEST =
  import.meta.env.VITE_API_ENDPOINT_DELETE_CONTEST || '/contests/delete';
const ENDPOINT_ACK_DETAILS =
  import.meta.env.VITE_API_ENDPOINT_ACK_DETAILS || '/ack-details';
/** Candidate download: POST /qpaper-contest-service/candidate/download with body { fileStoreId } */
const ENDPOINT_CANDIDATE_DOWNLOAD = import.meta.env.VITE_API_ENDPOINT_CANDIDATE_DOWNLOAD || '/download';
const ENDPOINT_CANDIDATE_UPLOAD_FILE =
  import.meta.env.VITE_API_ENDPOINT_CANDIDATE_FILE_UPLOAD || '/uploadFile';
const ENDPOINT_CANDIDATE_DELETE =
  import.meta.env.VITE_API_ENDPOINT_CANDIDATE_DELETE || '/delete';
const ENDPOINT_CONTEST_DETAIL =
  import.meta.env.VITE_API_ENDPOINT_CONTEST_DETAIL || '/contests/detail';
const ENDPOINT_VALIDATE_NONCE =
  import.meta.env.VITE_API_ENDPOINT_VALIDATE_NONCE || '/validate-nonce';

/**
 * Shared helper to get auth token
 * Priority: localStorage > dev token (if enabled) > null
 */
const getAuthToken = () => {
  try {
    const token = localStorage.getItem('authToken');
    if (token) return token;
  } catch (e) {
    console.warn('Could not get token from localStorage:', e);
  }
  
  // Fallback to dev token only if enabled
  if (ENABLE_DEV_TOKENS) {
    return DEV_CANDIDATE_TOKEN;
  }
  
  return null;
};

/**
 * Get candidate profile using authentication token
 * @param {string} token - Bearer token for authentication (optional, falls back to hardcoded token for local testing)
 * @returns {Promise<Object>} - Candidate profile data from backend
 */
export const getCandidateProfile = async (token) => {
  const authToken = token || getAuthToken();

  return apiGet(`${CANDIDATE_API_BASE}${ENDPOINT_PROFILE}`, {}, {
    headers: {
      'Authorization': `Bearer ${authToken}`,
    },
  });
};

/**
 * Validate nonce and get session token
 * POST /candidate/validate-nonce with { nonce }
 * @param {string} nonce - Nonce from URL callback
 * @returns {Promise<Object>} - { token: "session-id" }
 */
export const validateNonce = async (nonce) => {
  return apiPost(`${CANDIDATE_API_BASE}${ENDPOINT_VALIDATE_NONCE}`, { nonce });
};

/**
 * Candidate logout - notify contest service and invalidate session.
 * POST .../qpaper-contest-service/candidate/logout with Authorization Bearer token.
 * @param {string} token - Current auth token (optional; falls back to localStorage)
 */
export const candidateLogout = async (token) => {
  const authToken = token || getAuthToken();
  if (!authToken) return;

  await apiPost(
    `${CANDIDATE_API_BASE}/qpr/logout`,
    {},
    {
      headers: {
        Authorization: `Bearer ${authToken}`,
      },
    },
  );
};

/**
 * Get key answers for a specific set
 * @param {string} set - Paper set (e.g., "A", "B", "C", "D")
 * @param {string} subject - Subject name (optional, from profile)
 * @returns {Promise<Array>} - Array of question objects with qnNo, keyAnswer, masterQnCode, contestStatus, hasContest
 */
export const getKeyAnswers = async (set, subject = null, examIdentifier = null, examYear = null) => {
  if (!set) {
    throw new Error('Set parameter is required');
  }

  const authToken = getAuthToken();

  const requestBody = { set };

  if (subject) requestBody.subject = subject;
  if (examIdentifier) requestBody.examIdentifier = examIdentifier;
  if (examYear) requestBody.examYear = examYear;

  return apiPost(`${CANDIDATE_API_BASE}${ENDPOINT_KEY_ANSWERS}`, requestBody, {
    headers: {
      'Authorization': `Bearer ${authToken}`,
    },
  });
};

/**
 * Save objection as draft
 * @param {Object} params - Request parameters
 * @param {string} params.masterQnCode - Master question code (e.g., "UPSC_2024_002")
 * @param {number|string} [params.qnNo] - Legacy question number (from getKeyAnswers)
 * @param {number|string} [params.qnNum] - Question number key to send in payload (preferred)
 * @param {string} params.set - Paper set (e.g., "A", "B", "C", "D")
 * @param {string} params.subject - Subject name (from profile)
 * @param {string} params.candidateOption - Candidate's contested answer (e.g., "C")
 * @param {string} params.keyAnswer - Official key answer from key-answers endpoint (e.g., "A")
 * @param {string} params.reason - Explanation/reason for objection
 * @param {Array} params.referenceSources - Array of reference source objects with source, author, pageNum, fileName, fileStoreId
 * @returns {Promise<Object>} - Saved objection response
 */
export const saveDraftObjection = async (params) => {
  const {
    masterQnCode,
    qnNo,
    qnNum,
    set,
    subject,
    examIdentifier,
    examYear,
    candidateOption,
    keyAnswer,
    reason,
    referenceSources = [],
  } = params;

  const authToken = getAuthToken();

  // Prepare files array - each reference source becomes a file entry
  // Include all reference sources, even without attachments (fileName and fileStoreId will be null)
  const filesArray = referenceSources
    .filter(ref => ref.source || ref.author) // Only include if has at least source or author
    .map(ref => ({
      source: ref.source || '',
      author: ref.author || '',
      pageNum: ref.pageNum ? (typeof ref.pageNum === 'string' ? parseInt(ref.pageNum, 10) || ref.pageNum : ref.pageNum) : undefined,
      fileName: ref.fileName || null,
      fileStoreId: ref.fileStoreId || null,
    }));

  // Request body matching the new API format
  // Request body matching the API format. qnNum must be passed from the caller (accept qnNo for legacy)
  const requestBody = {
    set: set,
    masterQnCode: masterQnCode,
    reason: reason || '',
    candidateOption: candidateOption,
    keyAnswer: keyAnswer || '',
    files: filesArray,
  };
  // Prefer qnNum, fall back to qnNo for older callers
  const resolvedQn = qnNum !== undefined && qnNum !== null ? qnNum : qnNo;
  if (resolvedQn !== undefined && resolvedQn !== null) {
    requestBody.qnNum = resolvedQn;
  }

  if (subject) requestBody.subject = subject;
  if (examIdentifier) requestBody.examIdentifier = examIdentifier;
  if (examYear) requestBody.examYear = examYear;

  return apiPost(`${CANDIDATE_API_BASE}${ENDPOINT_SAVE_DRAFT}`, requestBody, {
    headers: {
      'Authorization': `Bearer ${authToken}`,
    },
  });
};

/**
 * Fetch list of draft contests
 * @param {string} [subject] - Selected subject to filter contests (from candidate dashboard selection)
 * @returns {Promise<Array>} - List of draft objections
 */
export const getDraftContests = async (subject = null, examIdentifier = null, examYear = null) => {
  const authToken = getAuthToken();

  const requestBody = {};
  if (subject) requestBody.subject = subject;
  if (examIdentifier) requestBody.examIdentifier = examIdentifier;
  if (examYear) requestBody.examYear = examYear;

  return apiPost(`${CANDIDATE_API_BASE}${ENDPOINT_DRAFT_LIST}`, requestBody, {
    headers: {
      'Authorization': `Bearer ${authToken}`,
    },
  });
};

/**
 * Submit final contests
 * @param {Object} payload - The wrapper object { contests: [...] }
 * @returns {Promise<Object>} - Submission response
 */
export const submitContests = async (payload) => {
  const authToken = getAuthToken();

  return apiPost(`${CANDIDATE_API_BASE}${ENDPOINT_SUBMIT_CONTEST}`, payload, {
    headers: {
      'Authorization': `Bearer ${authToken}`,
      'Content-Type': 'application/json'
    },
  });
};

/**
 * Delete a candidate contest/draft for a question.
 * POST /qpaper-contest-service/candidate/contests/delete with Bearer token and body { masterQnCode }.
 * @param {string} masterQnCode
 */
export const deleteCandidateContest = async (masterQnCode) => {
  const authToken = getAuthToken();
  if (!authToken) throw new Error('Authentication token not found.');
  if (!masterQnCode) throw new Error('masterQnCode is required');

  return apiPost(
    `${CANDIDATE_API_BASE}${ENDPOINT_DELETE_CONTEST}`,
    { masterQnCode },
    {
      headers: {
        Authorization: `Bearer ${authToken}`,
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Get acknowledgement details for the latest submission
 * @param {string} subject - Selected subject (e.g. "CSAT (General Studies Paper II)")
 * @returns {Promise<Object>} - Acknowledgement details
 */
export const getAckDetails = async (subject, examIdentifier = null, examYear = null) => {
  const authToken = getAuthToken();

  const requestBody = {};
  if (subject) requestBody.subject = subject;
  if (examIdentifier) requestBody.examIdentifier = examIdentifier;
  if (examYear) requestBody.examYear = examYear;

  return apiPost(`${CANDIDATE_API_BASE}${ENDPOINT_ACK_DETAILS}`, requestBody, {
    headers: {
      'Authorization': `Bearer ${authToken}`,
      'Content-Type': 'application/json',
    },
  });
};

/**
 * Get contest detail for a specific question (pre-fill existing draft)
 * @param {string} masterQnCode - Master question code (e.g., "UPSC_2025_sub-01_001")
 * @returns {Promise<Object>} - Contest detail with files array
 */
export const getContestDetail = async (masterQnCode, examIdentifier = null) => {
  const authToken = getAuthToken();

  const requestBody = { masterQnCode };
  if (examIdentifier) requestBody.examIdentifier = examIdentifier;

  return apiPost(`${CANDIDATE_API_BASE}${ENDPOINT_CONTEST_DETAIL}`, requestBody, {
    headers: {
      'Authorization': `Bearer ${authToken}`,
      'Content-Type': 'application/json',
    },
  });
};

export const uploadFileToStore = async (file, examIdentifier, masterQnCode, fileCount) => {
    const authToken = getAuthToken();

    // Create FormData with the file and examIdentifier
    const formData = new FormData();
    formData.append('file', file);
    if (examIdentifier) {
        formData.append('examIdentifier', examIdentifier);
    }
    if (masterQnCode) {
        formData.append('masterQnCode', masterQnCode);
    }
    if (fileCount) {
        formData.append('fileCount', String(fileCount));
    }

    // Call the candidate upload endpoint using base URL from env
    try {
        const response = await fetch(
          `${API_BASE_URL}${CANDIDATE_API_BASE}${ENDPOINT_CANDIDATE_UPLOAD_FILE}`,
          {
            method: 'POST',
            headers: {
                'Authorization': `Bearer ${authToken}`
                // Do NOT set Content-Type header here; fetch sets it automatically for FormData
            },
            body: formData
        });

        if (!response.ok) {
            const errorData = await response.json().catch(() => ({}));
            throw new Error(errorData.message || `Upload failed with status ${response.status}`);
        }

        const data = await response.json();
        console.log('Upload API response:', data);
        
        // Return in the format expected by the component
        // Response format: { user_uuid, tenant_id, filename, filestore_id, module_id }
        return {
            filestore_id: data.filestore_id || null,
            filename: data.filename || null
        };
    } catch (error) {
        throw error;
    }
};

/**
 * Download/view a file from candidate file store.
 * POST /qpaper-contest-service/candidate/download with body { fileStoreId }.
 * Response is binary (e.g. PDF). Use the returned Blob to view in new tab or trigger download.
 * @param {string} fileStoreId - The ID of the file to download
 * @returns {Promise<Blob>} - The file data as a Blob
 */
export const downloadFile = async (fileStoreId) => {
  const authToken = getAuthToken();
  const url = `${API_BASE_URL}${CANDIDATE_API_BASE}${ENDPOINT_CANDIDATE_DOWNLOAD}`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      'Authorization': `Bearer ${authToken}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({ fileStoreId }),
  });

  if (!response.ok) {
    throw new Error('Download failed');
  }

  return await response.blob();
};

/**
 * Delete an uploaded file from candidate file store.
 * POST /qpaper-contest-service/candidate/delete with Bearer token and body { fileStoreId, examIdentifier }.
 * @param {string} fileStoreId - The ID of the file to delete
 * @param {string} examIdentifier - Exam identifier (e.g. "UPSC-2025")
 * @returns {Promise<void>}
 */
export const deleteFileFromStore = async (fileStoreId, examIdentifier) => {
  const authToken = getAuthToken();
  if (!authToken) throw new Error('Authentication token not found.');

  const url = `${API_BASE_URL}${CANDIDATE_API_BASE}${ENDPOINT_CANDIDATE_DELETE}`;
  const response = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${authToken}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({ fileStoreId, examIdentifier }),
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    throw new Error(errorData.message || `Delete failed with status ${response.status}`);
  }
};