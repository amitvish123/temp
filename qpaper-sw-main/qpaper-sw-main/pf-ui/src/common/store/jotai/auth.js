/**
 * Authentication Store (Jotai)
 * Manages user authentication state and actions
 */
import { atom, useAtomValue, useSetAtom } from 'jotai';
import { STORAGE_KEYS, CANDIDATE_LOGOUT_REDIRECT_URL } from '@/common/constants/app';
import { authenticateUser, staffLogout } from '@/common/utils/authApi';
import { candidateLogout } from '@/modules/qpr/utils/candidateApi';
import { clearAuthStorageOnly } from '@/common/utils/sessionLogout';

// Atoms
export const userAtom = atom(null);
export const authLoadingAtom = atom(true);
/** When backend returns password_change_required: true, we log the user in but set this so Layout shows change-password dialog. */
export const pendingPasswordChangeAtom = atom(null); // { token, password_change_token } or null

// Initialize from localStorage on first use
const initAtom = atom(null, (_get, set) => {
  const storedUser = localStorage.getItem(STORAGE_KEYS.USER);
  const storedToken = localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN);
  const storedUserDetails = localStorage.getItem(STORAGE_KEYS.USER_DETAILS);
  
  if (storedToken && storedUser) {
    try {
      const user = JSON.parse(storedUser);
      set(userAtom, user);
      // Restore pending password change so reload still forces change-password modal
      const pending = sessionStorage.getItem(STORAGE_KEYS.PENDING_PASSWORD_CHANGE);
      if (pending) {
        try {
          const payload = JSON.parse(pending);
          if (payload?.token && payload?.password_change_token) {
            set(pendingPasswordChangeAtom, payload);
          }
        } catch {
          sessionStorage.removeItem(STORAGE_KEYS.PENDING_PASSWORD_CHANGE);
        }
      }
    } catch {
      // Clear invalid data
      localStorage.removeItem(STORAGE_KEYS.USER);
      localStorage.removeItem(STORAGE_KEYS.AUTH_TOKEN);
      localStorage.removeItem(STORAGE_KEYS.USER_DETAILS);
      sessionStorage.removeItem(STORAGE_KEYS.PENDING_PASSWORD_CHANGE);
    }
  }
  set(authLoadingAtom, false);
});

export const initAuthAtom = initAtom;

// Login action
export const loginAtom = atom(null, async (_get, set, { username, password, role, captchaText, captchaToken }) => {
  set(authLoadingAtom, true);
  try {
    const response = await authenticateUser(username, password, captchaText, captchaToken);

    // If backend requires password change: still log the user in (store token + user) and set pending so Layout shows change-password dialog after login
    if (response.password_change_required && response.password_change_token) {
      if (response.token) {
        localStorage.setItem(STORAGE_KEYS.AUTH_TOKEN, response.token);
      }
      if (response.userDetails) {
        localStorage.setItem(STORAGE_KEYS.USER_DETAILS, JSON.stringify(response.userDetails));
      }
      const selectedRoleIds = response.selectedRoleIds || [];
      const roleIdToName = {
        'BOARD.SUPER_ADMIN': 'super_admin',
        'BOARD.APPROVER': 'approver',
        'BOARD.ADMIN': 'admin',
        'BOARD.EXPERT': 'expert',
        'BOARD.VIEWER': 'viewer',
      };
      const userRole = roleIdToName[selectedRoleIds[0]] || 'user';
      const user = {
        username: response.userDetails?.username || username,
        fullName: `${response.userDetails?.firstName || ''} ${response.userDetails?.lastName || ''}`.trim(),
        email: response.userDetails?.email || '',
        role: userRole,
        roleIds: selectedRoleIds,
        tenantId: response.selectedTenantId,
        loginTime: new Date().toISOString(),
      };
      set(userAtom, user);
      localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(user));
      const payload = {
        token: response.token,
        password_change_token: response.password_change_token,
      };
      set(pendingPasswordChangeAtom, payload);
      sessionStorage.setItem(STORAGE_KEYS.PENDING_PASSWORD_CHANGE, JSON.stringify(payload));
      localStorage.setItem(STORAGE_KEYS.IS_CANDIDATE, 'false');
      set(authLoadingAtom, false);
      return user;
    }

    // Store token
    if (response.token) {
      localStorage.setItem(STORAGE_KEYS.AUTH_TOKEN, response.token);
    }

    if (response.userDetails) {
      localStorage.setItem(STORAGE_KEYS.USER_DETAILS, JSON.stringify(response.userDetails));
    }

    const selectedRoleIds = response.selectedRoleIds || [];
    const roleIdToName = {
      'BOARD.SUPER_ADMIN': 'super_admin',
      'BOARD.APPROVER': 'approver',
      'BOARD.ADMIN': 'admin',
      'BOARD.EXPERT': 'expert',
      'BOARD.VIEWER': 'viewer',
    };
    const userRole = roleIdToName[selectedRoleIds[0]] || 'user';

    const user = {
      username: response.userDetails?.username || username,
      fullName: `${response.userDetails?.firstName || ''} ${response.userDetails?.lastName || ''}`.trim(),
      email: response.userDetails?.email || '',
      role: userRole,
      roleIds: selectedRoleIds,
      tenantId: response.selectedTenantId,
      loginTime: new Date().toISOString(),
    };

    set(userAtom, user);
    localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(user));
    localStorage.setItem(STORAGE_KEYS.IS_CANDIDATE, 'false');

    return user;
  } catch (error) {
    // Re-throw the error so the Login component can handle it
    throw error;
  } finally {
    set(authLoadingAtom, false);
  }
});

// Candidate login action
export const candidateLoginAtom = atom(null, async (_get, set, { token, profile }) => {
  set(authLoadingAtom, true);
  try {
    // Store token and profile
    localStorage.setItem(STORAGE_KEYS.AUTH_TOKEN, token);
    localStorage.setItem(STORAGE_KEYS.CANDIDATE_PROFILE, JSON.stringify(profile));

    const user = {
      username: profile.email || profile.urn,
      fullName: profile.name,
      email: profile.email,
      role: 'candidate',
      urn: profile.urn,
      examIdentifer: profile.examIdentifer,
      loginTime: new Date().toISOString(),
    };

    set(userAtom, user);
    localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(user));
    localStorage.setItem(STORAGE_KEYS.IS_CANDIDATE, 'true');

    return user;
  } finally {
    set(authLoadingAtom, false);
  }
});

// Logout action
const clearAuthStorage = (set) => {
  set(userAtom, null);
  set(pendingPasswordChangeAtom, null);
  clearAuthStorageOnly();
};

export const logoutAtom = atom(null, async (_get, set) => {
  const token = localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN);
  const isCandidate = localStorage.getItem(STORAGE_KEYS.IS_CANDIDATE) === 'true';
  let profile = null;
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.CANDIDATE_PROFILE);
    if (raw) profile = JSON.parse(raw);
  } catch {
    // ignore
  }

  try {
    if (isCandidate && profile?.urn != null && token) {
      try {
        await candidateLogout(token);
      } catch (e) {
        console.error('Candidate logout API error:', e);
      }
      // Candidate must always be redirected externally (even if logout API fails)
      clearAuthStorageOnly();
      window.location.replace(CANDIDATE_LOGOUT_REDIRECT_URL);
      return;
    } else if (token) {
      await staffLogout(token);
    }
  } catch (err) {
    console.error('Logout API error:', err);
  }

  clearAuthStorage(set);
});

// Clear auth state locally (no API call, no redirect)
export const clearAuthStateAtom = atom(null, (_get, set) => {
  // logout();
  clearAuthStorage(set);
});

// Update user action
export const updateUserAtom = atom(null, (get, set, updates) => {
  const current = get(userAtom);
  if (!current) return;
  const updated = { ...current, ...updates };
  set(userAtom, updated);
  localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(updated));
});

// Clear pending password change (after user completes change or cancels)
const clearPendingPasswordChangeAtom = atom(null, (_get, set) => {
  set(pendingPasswordChangeAtom, null);
  sessionStorage.removeItem(STORAGE_KEYS.PENDING_PASSWORD_CHANGE);
});

// Convenience hooks
export function useAuthState() {
  return {
    user: useAtomValue(userAtom),
    isLoading: useAtomValue(authLoadingAtom),
    pendingPasswordChange: useAtomValue(pendingPasswordChangeAtom),
  };
}

export function useAuthActions() {
  const init = useSetAtom(initAuthAtom);
  const login = useSetAtom(loginAtom);
  const candidateLogin = useSetAtom(candidateLoginAtom);
  const logout = useSetAtom(logoutAtom);
  const clearAuthState = useSetAtom(clearAuthStateAtom);
  const updateUser = useSetAtom(updateUserAtom);
  const clearPendingPasswordChange = useSetAtom(clearPendingPasswordChangeAtom);
  return { init, login, candidateLogin, logout, clearAuthState, updateUser, clearPendingPasswordChange };
}
