import { STORAGE_KEYS, CANDIDATE_LOGOUT_REDIRECT_URL } from '@/common/constants/app';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '';
const AUTH_API_BASE_URL = import.meta.env.VITE_AUTH_API_BASE_URL || '';
const AUTH_LOGOUT_ENDPOINT =
  import.meta.env.VITE_AUTH_LOGOUT_ENDPOINT || '/pf-user-service/auth/_logout';
const CANDIDATE_API_BASE =
  import.meta.env.VITE_API_CANDIDATE_BASE || '/qpaper-contest-service/candidate';

const getLoginUrl = () => {
  const base = (import.meta.env.BASE_URL || '/').replace(/\/?$/, '/');
  return `${base}login`;
};

export const clearAuthStorageOnly = () => {
  sessionStorage.removeItem(STORAGE_KEYS.PENDING_PASSWORD_CHANGE);
  localStorage.removeItem(STORAGE_KEYS.AUTH_TOKEN);
  localStorage.removeItem(STORAGE_KEYS.USER);
  localStorage.removeItem(STORAGE_KEYS.USER_DETAILS);
  localStorage.removeItem(STORAGE_KEYS.CANDIDATE_PROFILE);
  localStorage.removeItem(STORAGE_KEYS.IS_CANDIDATE);
  localStorage.removeItem('selectedExam');
  localStorage.removeItem('selectedSubject');
  localStorage.removeItem('adminSelectedExamKey');
  localStorage.removeItem('adminSelectedExamName');
  localStorage.removeItem('adminSelectedExamYear');
  localStorage.removeItem('adminSelectedSubjectKey');
  localStorage.removeItem('adminSelectedSubjectName');
  localStorage.removeItem('adminSelectedSubjectId');
  localStorage.removeItem('adminSelectedSubjectCode');
  sessionStorage.removeItem('admin_exam_key');
  sessionStorage.removeItem('admin_subject_key');
  sessionStorage.removeItem('admin_subject_code');
};

const postJson = async (url, body, headers = {}) => {
  const res = await fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...headers,
    },
    body: JSON.stringify(body ?? {}),
  });
  return res;
};

const postNoBody = async (url, headers = {}) => {
  const res = await fetch(url, {
    method: 'POST',
    headers,
  });
  return res;
};

/**
 * Global forced logout on auth failures.
 * - Candidate: POST /qpaper-contest-service/candidate/logout (Bearer token) then redirect external.
 * - Staff: POST /pf-user-service/auth/_logout with requestInfo.authToken then redirect to app login.
 *
 * This function uses fetch directly (not apiPost) to avoid recursion via api.js error handler.
 */
export const logoutFromAuthFailure = async () => {
  const token = localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN);
  const isCandidate = localStorage.getItem(STORAGE_KEYS.IS_CANDIDATE) === 'true';

  let profile = null;
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.CANDIDATE_PROFILE);
    if (raw) profile = JSON.parse(raw);
  } catch {
    // ignore
  }

  const shouldRedirectCandidate = isCandidate && profile?.urn != null;

  try {
    if (shouldRedirectCandidate) {
      // Candidate logout expects Bearer token and no JSON body
      if (token) {
        await postNoBody(`${API_BASE_URL}${CANDIDATE_API_BASE}/logout`, {
          Authorization: `Bearer ${token}`,
        });
      }
      // Even if the API fails, candidate must be redirected externally
      clearAuthStorageOnly();
      window.location.replace(CANDIDATE_LOGOUT_REDIRECT_URL);
      return;
    }

    if (token) {
      await postJson(`${AUTH_API_BASE_URL}${AUTH_LOGOUT_ENDPOINT}`, {
        requestInfo: { authToken: token },
      });
    }
  } catch (e) {
    // Best-effort logout; still clear and redirect
    console.error('logoutFromAuthFailure error:', e);
  }

  if (shouldRedirectCandidate) {
    clearAuthStorageOnly();
    window.location.replace(CANDIDATE_LOGOUT_REDIRECT_URL);
    return;
  }

  clearAuthStorageOnly();
  window.location.replace(getLoginUrl());
};

