/**
 * Authentication API - Login for Admin, Expert, and Reviewer roles
 */
import { apiPost } from './api';
import { encryptPassword } from './crypto';

// Auth API Base URL and Endpoint - from environment variables
const AUTH_API_BASE_URL = import.meta.env.VITE_AUTH_API_BASE_URL || '';
const AUTH_ENDPOINT = import.meta.env.VITE_AUTH_ENDPOINT || '/pf-user-service/auth/_authenticate';
const AUTH_LOGOUT_ENDPOINT = import.meta.env.VITE_AUTH_LOGOUT_ENDPOINT || '/pf-user-service/auth/_logout';
const CAPTCHA_ENDPOINT = import.meta.env.VITE_CAPTCHA_ENDPOINT || '/pf-user-service/captcha/generate';
const CHANGE_PASSWORD_ENDPOINT = import.meta.env.VITE_CHANGE_PASSWORD_ENDPOINT || '/pf-user-service/auth/change_password';
const CHANGE_PASSWORD_SELF_ENDPOINT = import.meta.env.VITE_CHANGE_PASSWORD_SELF_ENDPOINT || '/pf-user-service/auth/change_password_self';

/**
 * Authenticate user (Admin, Expert, Reviewer)
 * @param {string} username - Username
 * @param {string} password - Password
 * @param {string} [captchaText] - Captcha text entered by user
 * @param {string} [captchaToken] - Captcha token returned by generate API
 * @returns {Promise<Object>} - Authentication response with token and user details
 */
export const authenticateUser = async (username, password, captchaText, captchaToken) => {
  if (!username || !password) {
    throw new Error('Username and password are required');
  }

  const url = `${AUTH_API_BASE_URL}${AUTH_ENDPOINT}`;
  const encryptedPassword = await encryptPassword(password);

  const body = {
    username,
    password: encryptedPassword,
  };

  if (captchaText && captchaToken) {
    body.captchaText = captchaText;
    body.captchaToken = captchaToken;
  }

  return apiPost(
    url,
    body,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Staff logout - invalidate session on server.
 * POST .../pf-user-service/auth/_logout with requestInfo.authToken
 * @param {string} authToken - Current auth token
 */
export const staffLogout = async (authToken) => {
  if (!authToken) return;

  const url = `${AUTH_API_BASE_URL}${AUTH_LOGOUT_ENDPOINT}`;

  await apiPost(
    url,
    {
      requestInfo: {
        authToken,
      },
    },
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Generate captcha (image + token)
 * @returns {Promise<{captchaImage: string, captchaToken: string}>}
 */
export const generateCaptcha = async () => {
  const url = `${AUTH_API_BASE_URL}${CAPTCHA_ENDPOINT}`;

  return apiPost(
    url,
    {},
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Change password (when password_change_required is true from _authenticate)
 * @param {string} authToken - Token from authenticate response
 * @param {string} passwordChangeToken - password_change_token from authenticate response
 * @param {string} oldPassword - Current password
 * @param {string} newPassword - New password
 * @returns {Promise<Object>}
 */
export const changePassword = async (authToken, passwordChangeToken, oldPassword, newPassword) => {
  if (!authToken || !passwordChangeToken) {
    throw new Error('Session expired. Please login again.');
  }
  if (!oldPassword || !newPassword) {
    throw new Error('Old password and new password are required.');
  }

  const url = `${AUTH_API_BASE_URL}${CHANGE_PASSWORD_ENDPOINT}`;
  const encryptedOldPassword = await encryptPassword(oldPassword);
  const encryptedNewPassword = await encryptPassword(newPassword);

  const body = {
    requestInfo: {
      authToken,
    },
    password_change_token: passwordChangeToken,
    old_password: encryptedOldPassword,
    new_password: encryptedNewPassword,
  };

  return apiPost(
    url,
    body,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

/**
 * Self-service change password for an already-authenticated user.
 * Posts to /auth/change_password_self — does NOT require a password_change_token.
 * @param {string} authToken - Current session auth token
 * @param {string} oldPassword - Current password (plain text; encrypted before send)
 * @param {string} newPassword - New password (plain text; encrypted before send)
 * @returns {Promise<Object>}
 */
export const changeOwnPassword = async (authToken, oldPassword, newPassword) => {
  if (!authToken) {
    throw new Error('Session expired. Please login again.');
  }
  if (!oldPassword || !newPassword) {
    throw new Error('Old password and new password are required.');
  }

  const url = `${AUTH_API_BASE_URL}${CHANGE_PASSWORD_SELF_ENDPOINT}`;
  const encryptedOldPassword = await encryptPassword(oldPassword);
  const encryptedNewPassword = await encryptPassword(newPassword);

  const body = {
    requestInfo: {
      authToken,
    },
    old_password: encryptedOldPassword,
    new_password: encryptedNewPassword,
  };

  return apiPost(
    url,
    body,
    {
      headers: {
        'Content-Type': 'application/json',
      },
    },
  );
};

