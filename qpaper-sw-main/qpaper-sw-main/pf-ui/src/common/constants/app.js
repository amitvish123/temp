/**
 * Application Constants
 */

export const APP_NAME = 'Online Representation Portal';

export const ROUTES = {
  LOGIN: '/login',
  
  // Candidate routes
  CANDIDATE_DASHBOARD: '/candidate/dashboard',
  CANDIDATE_QUESTIONS: '/candidate/questions',
  CANDIDATE_REVIEW: '/candidate/review',
  CANDIDATE_SUCCESS: '/candidate/success',
  
  // Admin routes
  ADMIN: '/admin',
  ADMIN_DASHBOARD: '/admin/dashboard',
  ADMIN_MAPPING: '/admin/mapping',
  
  // Expert routes
  EXPERT_DASHBOARD: '/expert/dashboard',
  
  // Approver routes
  APPROVER_DASHBOARD: '/approver/dashboard',
  APPROVER_SUMMARY: '/approver/summary',
  
  // Super Admin routes
  SUPER_ADMIN: '/super-admin',
  SUPER_ADMIN_ASSIGNMENTS: '/super-admin/assignments',

  // Viewer routes
  VIEWER: '/viewer',
  VIEWER_REPRESENTATION_STATUS: '/viewer/representation-status',
  VIEWER_CONTEST_SUMMARY: '/viewer/contest-summary',
  VIEWER_REPORTS: '/viewer/reports',
};

export const STORAGE_KEYS = {
  AUTH_TOKEN: 'authToken',
  USER: 'user',
  USER_DETAILS: 'userDetails',
  CANDIDATE_PROFILE: 'candidateProfile',
  PENDING_PASSWORD_CHANGE: 'pendingPasswordChange', // sessionStorage: { token, password_change_token }
  IS_CANDIDATE: 'isCandidate',
};

/** Redirect URL after candidate logout (e.g. UPSC portal).
 *  Configurable via VITE_CANDIDATE_LOGOUT_REDIRECT_URL in .env. */
export const CANDIDATE_LOGOUT_REDIRECT_URL =
  import.meta.env.VITE_CANDIDATE_LOGOUT_REDIRECT_URL || 'https://upsconline.nic.in/';

// Role mapping
export const ROLES = {
  SUPER_ADMIN: 'super_admin',
  ADMIN: 'admin',
  EXPERT: 'expert',
  APPROVER: 'approver',
  CANDIDATE: 'candidate',
  VIEWER: 'viewer',
};

// Role to route mapping
export const ROLE_ROUTES = {
  [ROLES.SUPER_ADMIN]: ROUTES.SUPER_ADMIN,
  [ROLES.ADMIN]: ROUTES.ADMIN,
  [ROLES.EXPERT]: ROUTES.EXPERT_DASHBOARD,
  [ROLES.APPROVER]: ROUTES.APPROVER_DASHBOARD,
  [ROLES.CANDIDATE]: ROUTES.CANDIDATE_DASHBOARD,
  [ROLES.VIEWER]: ROUTES.VIEWER_REPRESENTATION_STATUS,
};
