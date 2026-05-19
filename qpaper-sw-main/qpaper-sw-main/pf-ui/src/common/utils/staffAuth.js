/**
 * Staff Authentication Utility
 * Handles staff login logic (admin, expert, approver, super_admin)
 */
import { authenticateUser } from '@/common/utils/authApi';

/**
 * Validate staff credentials
 * @param {string} username - Username
 * @param {string} password - Password
 * @returns {boolean|string} True if valid, error message if invalid
 */
export const validateStaffCredentials = (username, password) => {
  if (!username || !password) {
    return 'Please enter both username and password';
  }
  return true;
};

/**
 * Perform staff authentication via API
 * @param {string} username - Username
 * @param {string} password - Password
 * @param {string} [captchaText] - Captcha text entered by user
 * @param {string} [captchaToken] - Captcha token returned by generate API
 * @returns {Promise<Object>} Authentication response
 * @throws {Error} If authentication fails
 */
export const authenticateStaff = async (username, password, captchaText, captchaToken) => {
  try {
    const response = await authenticateUser(username, password, captchaText, captchaToken);
    return response;
  } catch (error) {
    const errorMessage = error.message || 
      error.data?.message || 
      'Failed to authenticate. Please check your credentials.';
    throw new Error(errorMessage);
  }
};

/**
 * Complete staff login flow
 * @param {Function} loginAction - Login action from auth store
 * @param {Function} navigate - React Router navigate function
 * @param {string} username - Username
 * @param {string} password - Password
 * @param {string} roleRoute - Route to navigate after login
 */
export const performStaffLogin = async (loginAction, navigate, username, password, roleRoute) => {
  try {
    // Login using auth store (updates Jotai state + localStorage)
    const user = await loginAction({ username, password });
    
    // Navigate to role-specific dashboard
    navigate(roleRoute || '/admin');
  } catch (error) {
    console.error('Staff login error:', error);
    throw error;
  }
};
