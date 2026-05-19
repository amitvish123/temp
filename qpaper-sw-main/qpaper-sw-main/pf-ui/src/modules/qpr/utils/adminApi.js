/**
 * Admin API - API calls for admin-related operations
 */
import { apiPost } from '@/common/utils/api';

// API endpoints from environment variables with fallbacks
const ADMIN_API_BASE = import.meta.env.VITE_API_BASE_URL || '';
const ADMIN_API_BASE_PATH = import.meta.env.VITE_API_ADMIN_BASE || '/qpaper-contest-service/admin';
const ENDPOINT_QUESTIONS_LIST = import.meta.env.VITE_API_QUESTION_LIST || '/questions/list';
const ENDPOINT_QUESTIONS_UPLOAD = import.meta.env.VITE_API_QUESTION_UPLOAD || '/key-answers/upload';
const ENDPOINT_GET_ALL_EXAMS = import.meta.env.VITE_API_ADMIN_GET_ALL_EXAMS || '/getAllExams';
const ENDPOINT_GET_USERS_BY_ROLE = import.meta.env.VITE_API_ADMIN_GET_USER_BY_ROLE || '/getUserByRole';
const ENDPOINT_ASSIGN_EXPERT = import.meta.env.VITE_API_ADMIN_ASSIGN_EXPERT || '/assignExpert';
const ENDPOINT_ASSIGN_EXPERT_BULK = import.meta.env.VITE_API_ADMIN_ASSIGN_EXPERT_BULK || '/assignExpertsBulk';
const ENDPOINT_GET_ADMIN_EXAMS = import.meta.env.VITE_API_ADMIN_GET_ADMIN_EXAMS || '/getAdminExams';
const ENDPOINT_ASSIGN_APPROVER = import.meta.env.VITE_API_ADMIN_ASSIGN_APPROVER || '/assignApprover';
const ENDPOINT_ASSIGN_APPROVER_BULK = import.meta.env.VITE_API_ADMIN_ASSIGN_APPROVER_BULK || '/assignApproverBulk';
const ENDPOINT_BULK_CREATE_EXPERT = import.meta.env.VITE_API_BULK_CREATE_EXPERT || '/bulkCreateExpert';
const ENDPOINT_BULK_CREATE_APPROVER = import.meta.env.VITE_API_BULK_CREATE_APPROVER || '/bulkCreateApprover';
const ENDPOINT_QUESTION_FILE_LINK = import.meta.env.VITE_API_ADMIN_QUESTION_FILE_LINK || '/questions/file-upload';
const ENDPOINT_ADMIN_UPLOAD_IMAGE = import.meta.env.VITE_API_ADMIN_UPLOAD_IMAGE || '/uploadImage';
const ENDPOINT_FILESTORE_CREATE = import.meta.env.VITE_API_FILESTORE_CREATE || '/pf-filestore-service/filestore/_create';

// Expert path (used for attachment upload from admin pages)
const EXPERT_API_BASE_PATH = import.meta.env.VITE_API_EXPERT_BASE || '/qpaper-contest-service/expert';
const ENDPOINT_EXPERT_UPLOAD_FILE = import.meta.env.VITE_API_EXPERT_UPLOAD_FILE || '/uploadFile';

// Super-admin uploads (used from admin mapping page)
const SUPER_ADMIN_BASE_PATH = import.meta.env.VITE_API_SUPER_ADMIN_BASE || '/qpaper-contest-service/super-admin';
const ENDPOINT_PROVISIONAL_KEY_UPLOAD = import.meta.env.VITE_API_PROVISIONAL_KEY_UPLOAD || '/provisional-key/upload';
const ENDPOINT_MASTER_QUESTION_MAP = import.meta.env.VITE_API_MASTER_QUESTION_MAP || '/master-question/map';
const ENDPOINT_GENERATE_REPORT = import.meta.env.VITE_ENDPOINT_GENERATE_REPORT || '/objections/pdf';
const ADMIN_API_REPORT_BASE = import.meta.env.VITE_API_REPORT_ADMIN_BASE || "/pf-reports-service";
const ENDPOINT_GENERATE_ATTACHMENTS = import.meta.env.VITE_ENDPOINT_GENERATE_ATTACHEMENTS  || '/objections/attachements'
/**
 * Map raw admin question response item to UI-friendly shape
 * API response fields: id, masterQnCode, examName, examYear, questionText, keyAnswer,
 * setANo, setBNo, setCNo, setDNo, subjectName, subjectId, assignedExperts, approverName, etc.
 */

export const mapAdminQuestion = (item) => ({
  id: item.id,
  masterQnCode: item.masterQnCode,
  text: item.questionText ?? item.text,
  recommendedOption: item.recommendedOption,
  englishFileStoreId: item.englishQnFileStoreId || null,
  hindiFileStoreId: item.hindiQnFileStoreId || null,
  expert:
    item.assignedExperts && item.assignedExperts.length > 0
      ? item.assignedExperts.map((ex) => ex.expertName)
      : [],
  approver:
    item.approvers && item.approvers.length > 0
      ? item.approvers.map((ap) => ap.approverName)
      : [],
  assignedExpertsCount: item.assignedExpertsCount || 0,
  assignedExperts: item.assignedExperts || [],
  assignedApproversCount: item.approvers?.length || 0,
  assignedApprovers: item.approvers || [],
  approverId: item.approverId || null,
  approverName: item.approverName || null, // Keep for backward compatibility
  examName: item.examName,
  examYear: item.examYear,
  subjectName: item.subjectName,
  subjectId: item.subjectId,
  keyAnswer: item.keyAnswer,
  setANo: item.setANo,
  setBNo: item.setBNo,
  setCNo: item.setCNo,
  setDNo: item.setDNo,
  totalContestsSubmitted: item.totalContestsSubmitted,
  totalDraftContests: item.totalDraftContests,
  totalExpertReviews: item.totalExpertReviews,
  totalPendingContests: item.totalPendingContests,
  totalResolvedContests: item.totalResolvedContests,
  isResolved: item.isResolved,
  resolutionStatus: item.resolutionStatus,
  finalAnswer: item.finalAnswer,
  resolutionRemarks: item.resolutionRemarks,
  createdAt: item.createdAt,
  updatedAt: item.updatedAt,
});

/**
 * Get admin questions list for the selected exam and subject
 * @param {string} examIdentifier - Exam identifier (e.g. "UPSC-2024") from admin selection
 * @param {string} subjectName - Subject name selected in the admin store
 * @returns {Promise<Array>} - List of questions with assignments
 */
export const getAdminQuestionsList = async (examIdentifier, subjectName) => {
  const token = localStorage.getItem('authToken');

  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  if (!examIdentifier) {
    throw new Error(
      'Exam not selected. Please go to the Exam & Subject selection page and choose an exam.',
    );
  }

  if (!subjectName) {
    throw new Error(
      'Subject not selected. Please go to the Exam & Subject selection page and choose a subject.',
    );
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    examIdentifier,
    subject: subjectName,
  };

  const response = await apiPost(
    `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_QUESTIONS_LIST}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );

  // API returns array directly, or possibly { data: [] }; normalize to array
  if (Array.isArray(response)) return response;
  if (response?.data && Array.isArray(response.data)) return response.data;
  return [];
};

/**
 * Save/upload mapped questions data
 * @param {Object} params - Request parameters
 * @param {string} params.examIdentifier - Exam identifier (e.g., "UPSC-2024")
 * @param {string} params.examName - Exam name (e.g., "UPSC")
 * @param {number} params.examYear - Exam year (e.g., 2024)
 * @param {string} params.subjectCode - Subject code (e.g., "SUB01")
 * @param {Array} params.questions - Array of question mapping objects with setANo, setBNo, setCNo, setDNo, keyAnswer
 * @returns {Promise<Object>} - Save response
 */
export const saveQuestionsMapping = async (params) => {
  const { examIdentifier, examName, examYear, subject, subjectCode, questions } = params;

  // Get token from localStorage
  const token = localStorage.getItem('authToken');
  
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  if (!examIdentifier) {
    throw new Error('Exam identifier is required.');
  }

  if (!subjectCode) {
    throw new Error('Subject code is required.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    examIdentifier,
    examName,
    examYear,
    subject,
    subjectCode,
    keyAnswers: questions,
  };

  return apiPost(`${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_QUESTIONS_UPLOAD}`, requestBody, {
    headers: {
      'Content-Type': 'application/json',
    },
  });
};

/**
 * Get all exams and their subjects for admin selection
 * API response: { success, message, data: [...exams], timestamp }
 * Each exam: { id, examName, examYear, examIdentifier, examDate, examCode, subjects }
 * Each subject: { id, name, subjectCode, totalNoOfQuestions, minExpertsToBeAssigned, maximumExpertsAllowed }
 * @returns {Promise<Array>} - List of exams with subjects
 */
export const getAllExams = async () => {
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
    `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_GET_ADMIN_EXAMS}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );

  // API returns { success, message, data, timestamp } – extract data array
  const exams = response?.data;
  if (!Array.isArray(exams)) {
    return [];
  }
  return exams;
};

/**
 * Get users by role (e.g., BOARD.EXPERT, BOARD.REVIEWER)
 * Used in Admin Dashboard assignment dialog to populate expert/approver lists.
 * @param {string} role - Role identifier from auth service (e.g., "BOARD.EXPERT")
 * @returns {Promise<Array>} - List of user objects for the given role
 */
export const getUsersByRole = async (role) => {
  if (!role) {
    throw new Error('Role is required to fetch users.');
  }

  const token = localStorage.getItem('authToken');

  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    role,
  };

  return apiPost(
    `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_GET_USERS_BY_ROLE}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Assign experts to a question
 * @param {Object} params - Assignment parameters
 * @param {string} params.masterQnCode - Master question code
 * @param {Array} params.expertsDtos - Array of expert objects with expertName and expertId
 * @param {string} [params.subjectCode] - Subject code for the question
 * @returns {Promise<Object>} - Assignment response
 */
export const assignExpert = async (params) => {
  const { masterQnCode, expertsDtos, subjectCode } = params;

  if (!masterQnCode) {
    throw new Error('Master question code is required.');
  }

  if (!expertsDtos || !Array.isArray(expertsDtos) || expertsDtos.length === 0) {
    throw new Error('At least one expert is required.');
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
    expertsDtos,
  };
  if (subjectCode != null && subjectCode !== '') {
    requestBody.subjectCode = subjectCode;
  }

  return apiPost(
    `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_ASSIGN_EXPERT}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Assign approver to a question
 * POST .../admin/assignExpert with approverDtos (same endpoint, different payload)
 * @param {Object} params - Assignment parameters
 * @param {string} params.masterQnCode - Master question code
 * @param {Array} params.approverDtos - Array of { expertName, expertId } for approver(s)
 * @returns {Promise<Object>}
 */
export const assignApprover = async (params) => {
  const { masterQnCode, approverDtos } = params;

  if (!masterQnCode) {
    throw new Error('Master question code is required.');
  }

  if (!approverDtos || !Array.isArray(approverDtos) || approverDtos.length === 0) {
    throw new Error('At least one approver is required.');
  }

  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: { authToken: token },
    masterQnCode,
    approverDtos,
  };

  return apiPost(
    `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_ASSIGN_APPROVER}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Bulk-assign the same set of experts to multiple master questions.
 * @param {Object} params
 * @param {string[]} params.masterQnCodes - Master question codes to assign to
 * @param {Array} params.expertsDtos - [{ expertName, expertId, expertEmail? }]
 * @param {string} [params.subjectCode] - Optional subject code
 * @returns {Promise<{totalRequested:number, successCount:number, failureCount:number, succeeded:string[], failures:Array<{masterQnCode:string, errorCode:string, message:string}>}>}
 */
export const assignExpertsBulk = async (params) => {
  const { masterQnCodes, expertsDtos, subjectCode } = params;

  if (!Array.isArray(masterQnCodes) || masterQnCodes.length === 0) {
    throw new Error('At least one master question code is required.');
  }
  if (!Array.isArray(expertsDtos) || expertsDtos.length === 0) {
    throw new Error('At least one expert is required.');
  }

  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: { authToken: token },
    masterQnCodes,
    expertsDtos,
  };
  if (subjectCode != null && subjectCode !== '') {
    requestBody.subjectCode = subjectCode;
  }

  return apiPost(
    `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_ASSIGN_EXPERT_BULK}`,
    requestBody,
    { headers: { 'Content-Type': 'application/json' } },
  );
};

/**
 * Bulk-assign the same approver(s) to multiple master questions.
 * @param {Object} params
 * @param {string[]} params.masterQnCodes
 * @param {Array} params.approverDtos - [{ expertName, expertId }]
 * @returns {Promise<Object>} same shape as assignExpertsBulk
 */
export const assignApproverBulk = async (params) => {
  const { masterQnCodes, approverDtos } = params;

  if (!Array.isArray(masterQnCodes) || masterQnCodes.length === 0) {
    throw new Error('At least one master question code is required.');
  }
  if (!Array.isArray(approverDtos) || approverDtos.length === 0) {
    throw new Error('At least one approver is required.');
  }

  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: { authToken: token },
    masterQnCodes,
    approverDtos,
  };

  return apiPost(
    `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_ASSIGN_APPROVER_BULK}`,
    requestBody,
    { headers: { 'Content-Type': 'application/json' } },
  );
};

/**
 * Upload provisional answer key Excel for the selected exam and subject.
 * POST multipart/form-data to super-admin/provisional-key/upload
 * @param {string} examCode - Exam identifier (from admin selection)
 * @param {string} subjectCode - Subject code (from admin selection; do not pass subject name)
 * @param {File} file - Excel file (.xlsx, .xls)
 * @returns {Promise<Object>}
 */
export const uploadProvisionalKey = async (examCode, subjectCode, file) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }
  if (!examCode || !subjectCode) {
    throw new Error('Exam and subject must be selected.');
  }
  if (!file) {
    throw new Error('Please select an Excel file to upload.');
  }

  const formData = new FormData();
  formData.append(
    'data',
    new Blob([JSON.stringify({ examCode, subjectCode })], { type: 'application/json' })
  );
  formData.append('file', file);

  const url = `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_PROVISIONAL_KEY_UPLOAD}`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
      // Do NOT set Content-Type; fetch sets multipart boundary automatically
    },
    body: formData,
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    const message = errorData?.message || errorData?.error || `Upload failed with status ${response.status}`;
    throw new Error(message);
  }

  return response.json().catch(() => ({}));
};

/**
 * Upload series mapping Excel for the selected exam and subject.
 * POST multipart/form-data to super-admin/master-question/map
 * @param {string} examCode - Exam identifier (from admin selection)
 * @param {string} subjectCode - Subject code (from admin selection; do not pass subject name)
 * @param {File} file - Excel file (.xlsx, .xls)
 * @returns {Promise<Object>}
 */
export const uploadSeriesMapping = async (examCode, subjectCode, file) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }
  if (!examCode || !subjectCode) {
    throw new Error('Exam and subject must be selected.');
  }
  if (!file) {
    throw new Error('Please select an Excel file to upload.');
  }

  const formData = new FormData();
  formData.append(
    'data',
    new Blob([JSON.stringify({ examCode, subjectCode })], { type: 'application/json' })
  );
  formData.append('file', file);

  const url = `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_MASTER_QUESTION_MAP}`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
    },
    body: formData,
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    const message = errorData?.message || errorData?.error || `Upload failed with status ${response.status}`;
    throw new Error(message);
  }

  return response.json().catch(() => ({}));
};

/**
 * Bulk create experts via Excel upload.
 * POST multipart/form-data to admin/bulkCreateExpert
 * @param {File} file - Excel file (.xlsx, .xls)
 * @param {string} actionType - Action type (e.g., "UPDATE")
 * @param {boolean} deleteTestUsers - Whether to delete test users
 * @returns {Promise<Object>}
 */
export const bulkCreateExpert = async (file, actionType = "UPDATE", deleteTestUsers = false) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }
  if (!file) {
    throw new Error('Please select an Excel file to upload.');
  }

  const formData = new FormData();
  formData.append('file', file);
  formData.append('actionType', actionType);
  formData.append('delete_test_users', deleteTestUsers);

  const url = `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_BULK_CREATE_EXPERT}`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
    },
    body: formData,
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    const message = errorData?.message || errorData?.error || `Upload failed with status ${response.status}`;
    throw new Error(message);
  }

  return response.json().catch(() => ({}));
};

/**
 * Bulk create approvers via Excel upload.
 * POST multipart/form-data to admin/bulkCreateApprover
 * @param {File} file - Excel file (.xlsx, .xls)
 * @param {string} actionType - Action type (e.g., "UPDATE")
 * @param {boolean} deleteTestUsers - Whether to delete test users
 * @returns {Promise<Object>}
 */
export const bulkCreateApprover = async (file, actionType = "UPDATE", deleteTestUsers = false) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }
  if (!file) {
    throw new Error('Please select an Excel file to upload.');
  }

  const formData = new FormData();
  formData.append('file', file);
  formData.append('actionType', actionType);
  formData.append('delete_test_users', deleteTestUsers);

  const url = `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_BULK_CREATE_APPROVER}`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
    },
    body: formData,
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    const message = errorData?.message || errorData?.error || `Upload failed with status ${response.status}`;
    throw new Error(message);
  }

  return response.json().catch(() => ({}));
};

/**
 * Upload image file for admin assignment question via /admin/uploadImage
 * Allows only jpg, jpeg, png — max 1MB.
 * @param {File} file - Image file to upload
 * @param {string} masterQnCode - Master question code
 * @param {string|number} fileCount - File count
 * @returns {Promise<Object>} - Upload response containing fileStoreId
 */
export const uploadAdminImage = async (file, masterQnCode, fileCount) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }
  if (!file) {
    throw new Error('Please select a file to upload.');
  }

  const formData = new FormData();
  formData.append('file', file);
  formData.append('masterQnCode', masterQnCode);
  formData.append('fileCount', String(fileCount));

  const url = `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_ADMIN_UPLOAD_IMAGE}`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
    },
    body: formData,
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    const message = errorData?.message || errorData?.error || `Upload failed with status ${response.status}`;
    throw new Error(message);
  }

  return response.json();
};

/**
 * Upload attachment file for expert/approver via qpaper-contest-service
 * Validates file type (.pdf, .jpg, .jpeg, .png), size (max 1MB), and filename on the server side.
 * @param {File} file - File to upload
 * @param {string} masterQnCode - Master question code
 * @param {string|number} fileCount - File count
 * @returns {Promise<Object>} - Upload response containing fileStoreId
 */
export const uploadAttachmentFile = async (file, masterQnCode, fileCount) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }
  if (!file) {
    throw new Error('Please select a file to upload.');
  }

  const formData = new FormData();
  formData.append('file', file);
  formData.append('masterQnCode', masterQnCode);
  formData.append('fileCount', String(fileCount));

  const url = `${ADMIN_API_BASE}${EXPERT_API_BASE_PATH}${ENDPOINT_EXPERT_UPLOAD_FILE}`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
    },
    body: formData,
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    const message = errorData?.message || errorData?.error || `Upload failed with status ${response.status}`;
    throw new Error(message);
  }

  return response.json();
};

/**
 * Upload file to filestore service
 * @param {File} file - File to upload
 * @returns {Promise<Object>} - Upload response containing fileStoreId
 */
export const uploadFileToFilestore = async (file) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }
  if (!file) {
    throw new Error('Please select a file to upload.');
  }

  const formData = new FormData();
  formData.append('file', file);
  
  const uploadFileDto = {
    requestInfo: {
      authToken: token
    },
    fileStoreDetailsDto: {
      accessType: 'OPEN'
    }
  };
  
  formData.append('uploadFileDtoStr', JSON.stringify(uploadFileDto));

  const url = `${ADMIN_API_BASE}${ENDPOINT_FILESTORE_CREATE}`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${token}`,
    },
    body: formData,
  });

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    const message = errorData?.message || errorData?.error || `Upload failed with status ${response.status}`;
    throw new Error(message);
  }

  return response.json();
};

/**
 * Delete a file from the filestore for a given question (Admin)
 * @param {string} masterQnCode - Master question code
 * @param {string} fileStoreId - File store ID to delete
 * @returns {Promise<Object>}
 */
export const deleteAdminFile = async (masterQnCode, fileStoreId) => {
  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    masterQnCode,
    fileStoreId,
  };

  return apiPost(
    `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}/deleteFile`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    }
  );
};

/**
 * Link uploaded file to a question (Admin)
 * @param {Object} params
 * @param {string} params.masterQnCode
 * @param {string} [params.englishFileStoreId]
 * @param {string} [params.hindiFileStoreId]
 * @returns {Promise<Object>}
 */
export const linkQuestionFile = async (params) => {
  const { masterQnCode, englishFileStoreId, hindiFileStoreId, clearEnglishFile, clearHindiFile } = params;

  const token = localStorage.getItem('authToken');
  if (!token) {
    throw new Error('Authentication token not found. Please login again.');
  }

  const requestBody = {
    requestInfo: {
      authToken: token,
    },
    masterQnCode,
    englishFileStoreId,
    hindiFileStoreId,
    clearEnglishFile: !!clearEnglishFile,
    clearHindiFile: !!clearHindiFile,
  };

  return apiPost(
    `${ADMIN_API_BASE}${ADMIN_API_BASE_PATH}${ENDPOINT_QUESTION_FILE_LINK}`,
    requestBody,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    }
  );
};

//added by sunil c.
// ─── API: Generate Report PDF ─────────────────────────────────────────────────
/**
 * POST /objections/pdf
 * For report1: attachAttachments true|false controls whether the
 * backend embeds attachments in the returned PDF.
 */
export const generateReportPdf = async (payload) => {
    const {
        reportType,
        examIdentifier,
        subject,
        // report1 specific
        startDate,
        endDate,
        selectionType,
        singleQuestionNum,
        questionNums,
        attachAttachments, // ← forwarded to backend

        //report3specific
        maxMarks
    } = payload;

    const token = localStorage.getItem('authToken');
    if (!token) {
        throw new Error('Authentication token not found. Please login again.');
    }

    const requestBody = {
        requestInfo: { authToken: token },
        reportType,
        examIdentifier,
        subject,
    };

    if (reportType === 'report1') {
        requestBody.startDate         = startDate;
        requestBody.endDate           = endDate;
        requestBody.selectionType     = selectionType;
        requestBody.singleQuestionNum = selectionType === 'SINGLE'   ? singleQuestionNum : null;
        requestBody.questionNums      = selectionType === 'MULTIPLE' ? questionNums      : null;
        requestBody.attachAttachments = attachAttachments; 
    }
    if (reportType === 'report3') {
        requestBody.maxMarks = maxMarks; 
    }

    const response = await fetch(
        `${ADMIN_API_BASE}${ADMIN_API_REPORT_BASE}${ENDPOINT_GENERATE_REPORT}`,
        {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(requestBody),
        },
    );

    if (!response.ok) {
        const text = await response.text();
        let message = `Request failed with status ${response.status}.`;
        try {
            const json = JSON.parse(text);
            message = json?.message || json?.error || message;
        } catch {
            message = text || message;
        }
        throw new Error(message);
    }

    const blob = await response.blob();
    return { blob, response };
};

// ─── API: Generate Attachments Only ──────────────────────────────────────────
/**
 * POST /objections/attachments
 * No attachAttachments field — not applicable for this endpoint.
 */
export const generateAttachmentsPdf = async (payload) => {
    const {
        reportType,
        examIdentifier,
        subject,
        startDate,
        endDate,
        selectionType,
        singleQuestionNum,
        questionNums,
    } = payload;

    const token = localStorage.getItem('authToken');
    if (!token) {
        throw new Error('Authentication token not found. Please login again.');
    }

    const requestBody = {
        requestInfo: { authToken: token },
        reportType,
        examIdentifier,
        subject,
        startDate,
        endDate,
        selectionType,
        singleQuestionNum: selectionType === 'SINGLE'   ? singleQuestionNum : null,
        questionNums:      selectionType === 'MULTIPLE' ? questionNums      : null,
    };

    const response = await fetch(
        `${ADMIN_API_BASE}${ADMIN_API_REPORT_BASE}${ENDPOINT_GENERATE_ATTACHMENTS}`,
        {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(requestBody),
        },
    );

    if (!response.ok) {
        const text = await response.text();
        let message = `Attachments request failed with status ${response.status}.`;
        try {
            const json = JSON.parse(text);
            message = json?.message || json?.error || message;
        } catch {
            message = text || message;
        }
        throw new Error(message);
    }

    const blob = await response.blob();
    return { blob, response };
};

//report4
export const generateAcknowledgementExcel = async (payload) => {
  const token = localStorage.getItem('authToken');
  const requestBody = {
    requestInfo: { authToken: token },
    examIdentifier: payload.examIdentifier,
    subject: payload.subject,
  };

  const response = await fetch(`${ADMIN_API_BASE}${ADMIN_API_REPORT_BASE}/contests/export`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(requestBody),
  });

  if (!response.ok) throw new Error("Export failed");

  const blob = await response.blob();
  const fileName = `Report_${payload.examIdentifier}_${payload.subject.replace(/\s+/g, '_')}.xlsx`;

  // --- TRIGGER 1: This handles the correct naming ---
  const url = window.URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', fileName);
  document.body.appendChild(link);
  link.click();
  
  document.body.removeChild(link);
  window.URL.revokeObjectURL(url);

  // Return everything so UI components don't break/crash
  return { blob, response };
};



export const generateExpertReviewPdf = async (payload) => {
    const token = localStorage.getItem('authToken');
    if (!token) {
        throw new Error('Authentication token not found. Please login again.');
    }

    const response = await fetch(
        `${ADMIN_API_BASE}${ADMIN_API_REPORT_BASE}/expert-review/pdf`,
        {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`,
            },
            body: JSON.stringify({
                requestInfo: { authToken: token },
                examIdentifier: payload.examIdentifier,
                name: payload.name,
                setANo: payload.setANo,
            }),
        }
    );

    if (!response.ok) {
        const text = await response.text();
        let message = `Request failed with status ${response.status}.`;
        try {
            const json = JSON.parse(text);
            message = json?.message || json?.error || message;
        } catch {
            message = text || message;
        }
        throw new Error(message);
    }

    const blob = await response.blob();
    return { blob, response };
};