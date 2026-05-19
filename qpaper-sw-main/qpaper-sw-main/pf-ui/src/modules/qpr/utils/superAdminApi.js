/**
 * Super Admin API - Exams & Subjects
 */
import { apiPost } from '@/common/utils/api';
import JSEncrypt from 'jsencrypt';

// Base configuration from env
const SUPER_ADMIN_API_BASE = import.meta.env.VITE_API_BASE_URL || '';
const SUPER_ADMIN_API_BASE_PATH = import.meta.env.VITE_API_SUPER_ADMIN_BASE || '/qpaper-contest-service/super-admin';
const ENDPOINT_EXAMS = import.meta.env.VITE_API_SUPER_ADMIN_EXAMS || '/exams';
const ENDPOINT_EXAMS_CREATE = import.meta.env.VITE_API_SUPER_ADMIN_EXAMS_CREATE || '/exams/create';
const ENDPOINT_EXAMS_LIST = import.meta.env.VITE_API_SUPER_ADMIN_EXAMS_LIST || '/exams/list';
const ADMIN_API_BASE_PATH = import.meta.env.VITE_API_ADMIN_BASE || '/qpaper-contest-service/admin';
const ENDPOINT_GET_USER_BY_ROLE = import.meta.env.VITE_API_ADMIN_GET_USER_BY_ROLE || '/getUserByRole';
const ENDPOINT_ASSIGN_ADMIN = import.meta.env.VITE_API_SUPER_ADMIN_ASSIGN_ADMIN || '/exams/assign-admin';
const ENDPOINT_REMOVE_ADMIN = import.meta.env.VITE_API_SUPER_ADMIN_REMOVE_ADMIN || '/exams/remove-admin';
const ENDPOINT_BULK_CREATE_ADMIN = import.meta.env.VITE_API_SUPER_ADMIN_BULK_CREATE_USER || '/bulkCreateAdmin';

// Export/Import mode: 'browser' or 'data_diode'.
// User-selectable at runtime via localStorage; defaults to 'browser'.
export const EXPORT_IMPORT_MODE_KEY = 'pf-ui:exportImportMode';
const DEFAULT_EXPORT_IMPORT_MODE = 'browser';

export const getExportImportMode = () => {
  try {
    const v = localStorage.getItem(EXPORT_IMPORT_MODE_KEY);
    return v === 'browser' || v === 'data_diode' ? v : DEFAULT_EXPORT_IMPORT_MODE;
  } catch {
    return DEFAULT_EXPORT_IMPORT_MODE;
  }
};

export const setExportImportMode = (mode) => {
  if (mode !== 'browser' && mode !== 'data_diode') return;
  try {
    localStorage.setItem(EXPORT_IMPORT_MODE_KEY, mode);
  } catch {
    // ignore (e.g. private mode where localStorage is restricted)
  }
};

// User management (BOARD.* users)
const USER_SERVICE_BASE_PATH = import.meta.env.VITE_API_USER_BASE || '/pf-user-service';
const ENDPOINT_USER_SEARCH = import.meta.env.VITE_API_USER_SEARCH || '/user/_search';
const ENDPOINT_USER_RESET_PASSWORD = import.meta.env.VITE_API_USER_RESET_PASSWORD || '/user/resetPassword';
const ENDPOINT_USER_LOCK_UNLOCK = import.meta.env.VITE_API_USER_LOCK_UNLOCK || '/user/lockUnlockUser';

/**
 * Fetch all exams with nested subjects for Super Admin console.
 * POST .../super-admin/exams/list with requestInfo.authToken
 */
export const getSuperAdminExams = async () => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
  };

  const response = await apiPost(
    `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}${ENDPOINT_EXAMS_LIST}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );

  // Backend contract: { success, message, data: [...], timestamp } or raw array
  if (Array.isArray(response)) return response;
  if (response?.data && Array.isArray(response.data)) return response.data;
  return [];
};

/**
 * Create a new exam (without subjects) for Super Admin.
 * POST .../super-admin/exams/create with requestInfo.authToken
 */
export const createSuperAdminExam = async (examPayload) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    ...examPayload,
    requestInfo: {
      authToken: token,
    },
  };

  return apiPost(
    `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}${ENDPOINT_EXAMS_CREATE}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Update exam (and its subjects) for Super Admin.
 * POST .../super-admin/exams with requestInfo.authToken
 */
export const createOrUpdateSuperAdminExam = async (examPayload) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    ...examPayload,
    requestInfo: {
      authToken: token,
    },
  };

  return apiPost(
    `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}${ENDPOINT_EXAMS}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Bulk create users via Excel upload.
 * POST .../super-admin/bulkCreateAdmin
 */
export const bulkCreateAdmin = async (file, actionType = "UPDATE", deleteTestUsers = false) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const formData = new FormData();
  formData.append('file', file);
  formData.append('actionType', actionType);
  formData.append('delete_test_users', deleteTestUsers);

  const response = await fetch(
    `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}${ENDPOINT_BULK_CREATE_ADMIN}`,
    {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${token}`,
      },
      body: formData,
    }
  );

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    throw new Error(errorData.message || `Bulk create failed with status ${response.status}`);
  }

  return response.json();
};

/**
 * Search users by roleIds for User Management tab.
 * POST .../pf-user-service/user/_search with requestInfo.authToken + roleIds.
 */
export const searchUsersByRoles = async (roleIds = ["BOARD.EXPERT", "BOARD.ADMIN", "BOARD.APPROVER", "BOARD.VIEWER", "BOARD.SUPER_ADMIN"]) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    roleIds,
  };

  const url = `${SUPER_ADMIN_API_BASE}${USER_SERVICE_BASE_PATH}${ENDPOINT_USER_SEARCH}`;

  const response = await apiPost(
    url,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );

  if (Array.isArray(response)) return response;
  if (response?.data && Array.isArray(response.data)) return response.data;
  return [];
};

/**
 * Lock or unlock a user by username.
 * POST .../pf-user-service/user/lockUnlockUser with requestInfo.authToken + username + lockUser.
 */
export const lockUnlockUser = async (username, lockUser) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: { authToken: token },
    username: username || '',
    lockUser: !!lockUser,
  };

  const url = `${SUPER_ADMIN_API_BASE}${USER_SERVICE_BASE_PATH}${ENDPOINT_USER_LOCK_UNLOCK}`;
  const response = await apiPost(url, requestBody, {
    headers: { 'Content-Type': 'application/json' },
  });

  return response;
};

/**
 * Reset password for a user by username.
 * POST .../pf-user-service/user/resetPassword with requestInfo.authToken + username.
 */
export const resetPassword = async (username) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: { authToken: token },
    username: username || '',
  };

  const url = `${SUPER_ADMIN_API_BASE}${USER_SERVICE_BASE_PATH}${ENDPOINT_USER_RESET_PASSWORD}`;
  const response = await apiPost(url, requestBody, {
    headers: { 'Content-Type': 'application/json' },
  });

  return response;
};

/**
 * Export exam data.
 * In 'browser' mode: downloads ZIP to browser.
 * In 'data_diode' mode: server saves ZIP to disk only.
 */
export const buildExportFileName = (examIdentifier, examYear, fromDate, toDate) => {
  const fmtPart = (d) => d ? `${d}-00-00-AM` : '00-00-0000-00-00-AM';
  const dateRange = (!fromDate && !toDate)
    ? 'FULL'
    : `${fmtPart(fromDate)}-${fmtPart(toDate)}`;
  return `${examIdentifier}-${examYear}-${dateRange}.zip`;
};

export const checkExportFileExists = async (fileName) => {
  const token = localStorage.getItem('authToken');
  if (!token) throw new Error('Authentication token not found. Please login again.');
  const params = new URLSearchParams({ fileName });
  const url = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/export/file-exists?${params}`;
  const response = await fetch(url, {
    method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` },
  });
  if (!response.ok) return { exists: false };
  return response.json();
};

export const exportSuperAdminExam = async (examIdentifier, examYear, fromDate = null, toDate = null) => {
  const token = localStorage.getItem('authToken');
  if (!token) throw new Error('Authentication token not found. Please login again.');

  const requestBody = {
    requestInfo: { authToken: token },
    examIdentifier,
    examYear,
    ...(fromDate && { fromDate }),
    ...(toDate && { toDate }),
  };

  const url = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/export`;
  const response = await fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`,
    },
    body: JSON.stringify(requestBody),
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    throw new Error(errorData.message || `Export failed with status ${response.status}`);
  }

  const blob = await response.blob();

  if (getExportImportMode() === 'browser') {
    const a = document.createElement('a');
    a.href = window.URL.createObjectURL(blob);
    a.download = buildExportFileName(examIdentifier, examYear, fromDate, toDate);
    document.body.appendChild(a);
    a.click();
    a.remove();
  }
};

/**
 * Import exam data (ZIP).
 * POST .../super-admin/import with multipart form data: file + (optional) examIdentifier/examYear
 *
 * Uses XMLHttpRequest (instead of fetch) so the caller can wire native upload
 * progress events — fetch does not expose request-body progress in browsers yet.
 * onUploadProgress is invoked with { loaded, total, percent } on every upload tick.
 */
/**
 * List ZIP files available in the server's export storage folder (data diode mode).
 * GET .../super-admin/export/files
 */
/**
 * Download a previously exported ZIP from the server's storage folder.
 * Uses XHR so onProgress can track download bytes for the progress bar.
 */
export const downloadExportFile = (fileName, onProgress = null) => {
  const token = localStorage.getItem('authToken');
  if (!token) return Promise.reject(new Error('Authentication token not found. Please login again.'));
  const params = new URLSearchParams({ fileName });
  const url = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/export/download?${params}`;

  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open('GET', url);
    xhr.setRequestHeader('Authorization', `Bearer ${token}`);
    xhr.responseType = 'blob';

    if (typeof onProgress === 'function') {
      xhr.onprogress = (e) => {
        if (e.lengthComputable) {
          onProgress({ loaded: e.loaded, total: e.total, percent: Math.round((e.loaded / e.total) * 100) });
        }
      };
    }

    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        const a = document.createElement('a');
        a.href = URL.createObjectURL(xhr.response);
        a.download = fileName;
        document.body.appendChild(a);
        a.click();
        a.remove();
        resolve();
      } else {
        reject(new Error(`Download failed with status ${xhr.status}`));
      }
    };
    xhr.onerror = () => reject(new Error('Network error during download.'));
    xhr.onabort = () => reject(new Error('Download was aborted.'));
    xhr.send();
  });
};

export const getAvailableExportFiles = async () => {
  const token = localStorage.getItem('authToken');
  if (!token) throw new Error('Authentication token not found. Please login again.');
  const url = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/export/files`;
  const response = await fetch(url, {
    method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` },
  });
  if (!response.ok) throw new Error(`Failed to list export files: ${response.status}`);
  return response.json();
};

export const importSuperAdminExam = (file, examIdentifier = null, examYear = null, onUploadProgress = null, fileName = null) => {
  const token = localStorage.getItem('authToken');
  if (!token) return Promise.reject(new Error('Authentication token not found. Please login again.'));

  const url = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/import`;
  const formData = new FormData();
  if (file) formData.append('file', file);
  if (examIdentifier) formData.append('examIdentifier', examIdentifier);
  if (examYear) formData.append('examYear', examYear);
  if (fileName) formData.append('fileName', fileName);

  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open('POST', url);
    xhr.setRequestHeader('Authorization', `Bearer ${token}`);

    if (typeof onUploadProgress === 'function') {
      xhr.upload.onprogress = (event) => {
        if (event.lengthComputable) {
          onUploadProgress({
            loaded: event.loaded,
            total: event.total,
            percent: Math.round((event.loaded / event.total) * 100),
          });
        }
      };
    }

    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        try {
          resolve(JSON.parse(xhr.responseText));
        } catch {
          resolve({});
        }
      } else {
        let message = `Import failed with status ${xhr.status}`;
        try {
          const body = JSON.parse(xhr.responseText);
          if (body?.message) message = body.message;
        } catch { /* keep default message */ }
        reject(new Error(message));
      }
    };
    xhr.onerror = () => reject(new Error('Network error during import upload.'));
    xhr.onabort = () => reject(new Error('Import upload was aborted.'));

    xhr.send(formData);
  });
};

/**
 * Clears a stale import progress key BEFORE starting a new import.
 * Without this, the first poll can read a "done:100%" key left by the previous
 * run and stop polling immediately, making the bar jump to 100% on first tick.
 * Best-effort — errors are swallowed.
 */
export const resetImportProgress = async (examIdentifier = 'pending', examYear = 'pending') => {
  const token = localStorage.getItem('authToken');
  if (!token) return;
  const params = new URLSearchParams({ examIdentifier, examYear: String(examYear) });
  const url = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/import/progress?${params}`;
  try {
    await fetch(url, {
      method: 'DELETE',
      headers: { 'Authorization': `Bearer ${token}` },
    });
  } catch { /* best-effort, don't block import */ }
};

/**
 * Poll progress for an in-flight export.
 * GET .../super-admin/export/progress?examIdentifier=X&examYear=Y
 * Returns { stage, percent, processedBytes, totalBytes, message, startedAt, updatedAt }.
 */
export const getExportProgress = async (examIdentifier, examYear) => {
  const token = localStorage.getItem('authToken');
  if (!token) throw new Error('Authentication token not found. Please login again.');
  const params = new URLSearchParams({ examIdentifier, examYear: String(examYear) });
  const url = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/export/progress?${params}`;
  const response = await fetch(url, {
    method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` },
  });
  if (!response.ok) throw new Error(`Export progress fetch failed: ${response.status}`);
  return response.json();
};

/**
 * Poll progress for an in-flight import.
 * GET .../super-admin/import/progress?examIdentifier=X&examYear=Y
 */
export const getImportProgress = async (examIdentifier, examYear) => {
  const token = localStorage.getItem('authToken');
  if (!token) throw new Error('Authentication token not found. Please login again.');
  const params = new URLSearchParams({ examIdentifier, examYear: String(examYear) });
  const url = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/import/progress?${params}`;
  const response = await fetch(url, {
    method: 'GET',
    headers: { 'Authorization': `Bearer ${token}` },
  });
  if (!response.ok) throw new Error(`Import progress fetch failed: ${response.status}`);
  return response.json();
};

/**
 * Trigger import on the server side by sending examIdentifier and examYear.
 * Backend will pick file from configured server folder.
 */
/**
 * (Use importSuperAdminExam with null file to trigger server-side import by identifier)
 */

/**
 * Flush (hard-delete) all exam data by examIdentifier.
 * POST .../super-admin/flushData
 */
export const flushExamData = async (examIdentifier, flushSecret) => {
  const token = localStorage.getItem('authToken');
  if (!token) throw new Error('Authentication token not found. Please login again.');

  if (!flushSecret) throw new Error('Flush secret is required.');

  // Fetch public key from question-paper-contest service
  const pkUrl = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/_getPublicKey`;
  const pkResponse = await fetch(pkUrl);
  if (!pkResponse.ok) throw new Error('Failed to fetch public key.');
  const pkData = await pkResponse.json();

  const encrypt = new JSEncrypt();
  encrypt.setPublicKey(pkData.publicKey);
  const encryptedSecret = encrypt.encrypt(flushSecret);
  if (!encryptedSecret) throw new Error('Encryption failed.');

  const confirmationPhrase = `CONFIRM-DELETE-${examIdentifier}`;

  const url = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/flushData`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-Flush-Secret': encryptedSecret,
    },
    body: JSON.stringify({
      requestInfo: { authToken: token },
      examIdentifier,
      confirmationPhrase,
    }),
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    throw new Error(errorData.message || `Flush failed with status ${response.status}`);
  }

  return response.json().catch(() => ({}));
};


/**
 * Flush (delete) exported ZIP files from the server's data diode export folder.
 * POST .../super-admin/flush-export-data
 */
export const flushExportData = async (examIdentifier = 'all', examYear = 0) => {
  const token = localStorage.getItem('authToken');
  if (!token) throw new Error('Authentication token not found. Please login again.');

  const url = `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/flush-export-data`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`,
    },
    body: JSON.stringify({
      requestInfo: { authToken: token },
      examIdentifier,
      examYear,
    }),
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    throw new Error(errorData.message || `Flush export data failed with status ${response.status}`);
  }

  return response.json();
};

/**
 * Fetch contest summary for a specific exam + subject.
 * POST .../super-admin/contest-summary with requestInfo.authToken + examIdentifier + subject
 */
export const getContestSummary = async (examIdentifier, subject) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: { authToken: token },
    examIdentifier,
    subject,
  };

  const response = await apiPost(
    `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}/contest-summary`,
    requestBody,
    { headers: { 'Content-Type': 'application/json' } },
  );

  if (response?.data) return response.data;
  return response;
};

// ─── Contest grouped endpoints (super admin bypasses assignment check) ─────

const saContestPost = async (endpoint, body) => {
  const token = localStorage.getItem('authToken');
  if (!token) throw new Error('Authentication token not found. Please login again.');
  const requestBody = { requestInfo: { authToken: token }, ...body };
  try {
    return await apiPost(
      `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}${endpoint}`,
      requestBody,
      { headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' } },
    );
  } catch (error) {
    console.error(`Error calling ${endpoint}:`, error);
    return [];
  }
};

export const getSAGroupedContests = async (masterQnCode, option) => {
  const res = await saContestPost('/contests/grouped-by-all-sources-no-dup', { masterQnCode, option });
  return res?.groups || [];
};

export const getSAGroupedContestsByReason = async (masterQnCode, option) => {
  const res = await saContestPost('/contests/grouped-by-reason', { masterQnCode, option });
  return res?.groups || [];
};

export const getSAContestGroupDetails = async (masterQnCode, groupId, option, page = 0, size = 10) => {
  return saContestPost('/contests/group/details-by-all-sources-no-dup', { masterQnCode, groupId, option, page, size });
};

export const getSAReasonGroupDetails = async (masterQnCode, groupId, option, page = 0, size = 10) => {
  return saContestPost('/contests/reason-group/details', { masterQnCode, groupId, option, page, size });
};

/**
 * Fetch Board Admins.
 * Uses the /admin/getUserByRole endpoint but called within Super Admin workflow.
 */
export const getBoardAdmins = async () => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    role: "BOARD.ADMIN"
  };

  // Construct URL: Base + ADMIN Path + Endpoint
  const url = `${SUPER_ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_GET_USER_BY_ROLE}`;

  const response = await apiPost(
    url,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );

  if (Array.isArray(response)) return response;
  if (response?.data) return response.data;
  return [];
};

/**
 * Assign an Admin to a Subject within an Exam.
 * POST .../super-admin/exams/assign-admin
 */
export const assignAdminToExam = async (examIdentifier, subjectName, adminUuid) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    examIdentifier,
    subjectName,
    adminUuid
  };

  return apiPost(
    `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}${ENDPOINT_ASSIGN_ADMIN}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Remove the Admin from a Subject within an Exam.
 * POST .../super-admin/exams/remove-admin
 */
export const removeAdminFromExam = async (examIdentifier, subjectName, adminUuid) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    examIdentifier,
    subjectName,
    adminUuid
  };

  return apiPost(
    `${SUPER_ADMIN_API_BASE}${SUPER_ADMIN_API_BASE_PATH}${ENDPOINT_REMOVE_ADMIN}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};
