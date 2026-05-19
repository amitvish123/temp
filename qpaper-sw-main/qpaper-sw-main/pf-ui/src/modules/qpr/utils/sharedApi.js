/**
 * Shared QPR API - API calls shared between Expert and Approver modules
 */
import { apiPost } from '@/common/utils/api';

// API Configuration
const API_BASE = import.meta.env.VITE_API_BASE_URL || '';
const API_SERVICE_PATH = import.meta.env.VITE_API_QPR_SERVICE || '/qpaper-contest-service';
const ENDPOINT_GROUPED_SOURCE = import.meta.env.VITE_API_EXPERT_GROUPED_SOURCE || '/expert/contests/grouped-by-all-sources-no-dup';
const ENDPOINT_GROUPED_REASON = import.meta.env.VITE_API_EXPERT_GROUPED_REASON || '/expert/contests/grouped-by-reason';
const ENDPOINT_GROUP_DETAILS = import.meta.env.VITE_API_EXPERT_GROUP_DETAILS || '/expert/contests/group/details-by-all-sources-no-dup';
const ENDPOINT_REASON_GROUP_DETAILS = import.meta.env.VITE_API_EXPERT_REASON_GROUP_DETAILS || '/expert/contests/reason-group/details';
const ENDPOINT_FILE_DOWNLOAD = import.meta.env.VITE_API_FILESTORE_DOWNLOAD || '/pf-filestore-service/filestore/_download';

/**
 * Get contests grouped by first source for a specific option.
 * Used by both Expert and Approver widgets.
 * * @param {string} masterQnCode - Master question code (e.g., UPSC_2024_subject1_001)
 * @param {string} option - The option to fetch groups for (A, B, C, or D)
 * @returns {Promise<Array>} - Returns the list of groups
 */
export const getGroupedContests = async (masterQnCode, option) => {
  if (!masterQnCode) {
    throw new Error('Master question code is required');
  }
  if (!option) {
    throw new Error('Option is required');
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
    option: option,
  };

  try {
    const response = await apiPost(
      `${API_BASE}${API_SERVICE_PATH}${ENDPOINT_GROUPED_SOURCE}`,
      requestBody,
      {
        headers: {
          'Content-Type': 'application/json',
          'Accept': 'application/json'
        },
      }
    );

    // Return the groups array directly for easier consumption in UI
    return response?.groups || [];
    
  } catch (error) {
    console.error(`Error fetching groups for ${option}:`, error);
    // Return empty array on failure so UI doesn't break
    return [];
  }
};

/**
 * Get contests grouped by reason for a specific option.
 * @param {string} masterQnCode - Master question code (e.g., UPSC_2024_subject1_001)
 * @param {string} option - The option to fetch groups for (A, B, C, or D)
 * @returns {Promise<Array>} - Returns the list of groups
 */
export const getGroupedContestsByReason = async (masterQnCode, option) => {
  if (!masterQnCode) {
    throw new Error('Master question code is required');
  }
  if (!option) {
    throw new Error('Option is required');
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
    option: option,
  };

  try {
    const response = await apiPost(
      `${API_BASE}${API_SERVICE_PATH}${ENDPOINT_GROUPED_REASON}`,
      requestBody,
      {
        headers: {
          'Content-Type': 'application/json',
          'Accept': 'application/json'
        },
      }
    );

    // Return the groups array directly for easier consumption in UI
    return response?.groups || [];
    
  } catch (error) {
    console.error(`Error fetching groups by reason for ${option}:`, error);
    // Return empty array on failure so UI doesn't break
    return [];
  }
};

/**
 * Fetch detailed contests for a specific group.
 * @param {string} masterQnCode - e.g., UPSC_2024_subject1_001
 * @param {string} groupId - e.g., _ungrouped_ or a specific source ID
 * @param {string} option - The option (A, B, C, or D)
 */
export const getContestGroupDetails = async (masterQnCode, groupId, option, page = 0, size = 10) => {
  if (!masterQnCode || !groupId || !option) {
    throw new Error('Master question code, Group ID and Option are required');
  }
  const token = localStorage.getItem('authToken');
  if (!token) throw new Error('Authentication token not found. Please login again.');

  const requestBody = {
    requestInfo: { authToken: token },
    masterQnCode,
    groupId,
    option,
    page, // <-- Added pagination parameter
    size, // <-- Added pagination parameter
  };

  try {
    const response = await apiPost(
      `${API_BASE}${API_SERVICE_PATH}${ENDPOINT_GROUP_DETAILS}`,
      requestBody,
      { headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' } }
    );
    return response || [];
  } catch (error) {
    console.error(`Error fetching details for group ${groupId}:`, error);
    return [];
  }
};

/**
 * Fetch detailed contests for a specific reason group.
 * @param {string} masterQnCode - e.g., UPSC_2024_subject1_001
 * @param {string} groupId - e.g., reason_0
 * @param {string} option - The option (A, B, C, or D)
 */
export const getReasonGroupDetails = async (masterQnCode, groupId, option, page = 0, size = 10) => {
  if (!masterQnCode || !groupId || !option) {
    throw new Error('Master question code, Group ID and Option are required');
  }
  const token = localStorage.getItem('authToken');
  if (!token) throw new Error('Authentication token not found. Please login again.');

  const requestBody = {
    requestInfo: { authToken: token },
    masterQnCode,
    groupId,
    option,
    page, // <-- Added pagination parameter
    size, // <-- Added pagination parameter
  };

  try {
    const response = await apiPost(
      `${API_BASE}${API_SERVICE_PATH}${ENDPOINT_REASON_GROUP_DETAILS}`,
      requestBody,
      { headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' } }
    );
    return response || [];
  } catch (error) {
    console.error(`Error fetching reason group details for ${groupId}:`, error);
    return [];
  }
};

/**
 * Download/view a file from file store (shared by Expert and Approver).
 * POST /pf-filestore-service/filestore/_download with requestInfo.authToken and fileStoreId.
 * Response is binary (e.g. PDF). Use the returned Blob to view in new tab or trigger download.
 * @param {string} fileStoreId - The ID of the file to download
 * @returns {Promise<Blob>} - The file data as a Blob
 */
export const downloadFile = async (fileStoreId) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: { authToken: token },
    fileStoreId,
  };

  const response = await fetch(`${API_BASE}${ENDPOINT_FILE_DOWNLOAD}`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(requestBody),
  });

  if (!response.ok) {
    // Try to parse error message from response
    const contentType = response.headers.get('content-type');
    let errorMessage = `Download failed with status ${response.status}`;
    
    if (contentType && contentType.includes('application/json')) {
      try {
        const errorData = await response.json();
        errorMessage = errorData?.message || errorData?.error || errorData?.errorMessage || errorMessage;
      } catch (e) {
        // If JSON parsing fails, use default message
      }
    } else {
      try {
        const errorText = await response.text();
        if (errorText) {
          errorMessage = errorText;
        }
      } catch (e) {
        // If text parsing fails, use default message
      }
    }
    
    throw new Error(errorMessage);
  }

  return await response.blob();
};