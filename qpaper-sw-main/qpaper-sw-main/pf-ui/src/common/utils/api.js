/**
 * Base API Configuration and Fetch Wrapper
 * Provides centralized API configuration and error handling
 */

// API Base URL - loaded from environment variables
// Set VITE_API_BASE_URL in .env file
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '';

import { logoutFromAuthFailure } from './sessionLogout';

let didTriggerAuthFailureLogout = false;

/**
 * Custom API Error class
 */
export class ApiError extends Error {
  constructor(message, status, data = null) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.data = data;
  }
}

/**
 * Get default headers for API requests
 */
const getDefaultHeaders = () => {
  const headers = {
    'Content-Type': 'application/json',
  };

  // Add auth token if available (for future implementation)
  const token = localStorage.getItem('authToken');
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  return headers;
};

/**
 * Handle API response
 */
const handleResponse = async (response) => {
  // Handle empty responses
  const contentType = response.headers.get('content-type');
  if (!contentType || !contentType.includes('application/json')) {
    if (response.ok) {
      return null;
    }
    throw new ApiError(
      `Unexpected response format. Status: ${response.status}`,
      response.status
    );
  }

  const data = await response.json();

  // Handle error responses
  if (!response.ok) {
    const code = data?.code || data?.errorCode;
    if (
      !didTriggerAuthFailureLogout &&
      (code === 'AUTH_TOKEN_REQUIRED' || code === 'TOKEN_INVALID_OR_EXPIRED')
    ) {
      didTriggerAuthFailureLogout = true;
      // Fire-and-forget: redirect is handled inside; avoid blocking error propagation
      logoutFromAuthFailure();
    }
    const errorMessage =
      data?.message ||
      data?.error ||
      `Request failed with status ${response.status}`;
    throw new ApiError(errorMessage, response.status, data);
  }

  return data;
};

/**
 * Base fetch wrapper with error handling
 * @param {string} endpoint - API endpoint (relative to base URL)
 * @param {RequestInit} options - Fetch options
 * @returns {Promise<any>} - Response data
 */
export const apiRequest = async (endpoint, options = {}) => {
  const url = endpoint.startsWith('http') ? endpoint : `${API_BASE_URL}${endpoint}`;

  const config = {
    ...options,
    headers: {
      ...getDefaultHeaders(),
      ...options.headers,
    },
  };

  try {
    const response = await fetch(url, config);
    return await handleResponse(response);
  } catch (error) {
    // Handle network errors
    if (error instanceof ApiError) {
      throw error;
    }

    // Handle fetch errors (network issues, CORS, etc.)
    throw new ApiError(
      error.message || 'Network error. Please check your connection.',
      0,
      { originalError: error.message }
    );
  }
};

/**
 * GET request helper
 * @param {string} endpoint - API endpoint
 * @param {Object} params - Query parameters
 * @param {RequestInit} options - Additional fetch options (can override headers)
 * @returns {Promise<any>} - Response data
 */
export const apiGet = async (endpoint, params = {}, options = {}) => {
  const queryString = new URLSearchParams(params).toString();
  const url = queryString ? `${endpoint}?${queryString}` : endpoint;

  return apiRequest(url, {
    method: 'GET',
    ...options,
  });
};

/**
 * POST request helper
 * @param {string} endpoint - API endpoint
 * @param {Object} body - Request body
 * @param {RequestInit} options - Additional fetch options
 * @returns {Promise<any>} - Response data
 */
export const apiPost = async (endpoint, body = {}, options = {}) => {
  return apiRequest(endpoint, {
    method: 'POST',
    body: JSON.stringify(body),
    ...options,
  });
};

/**
 * PUT request helper
 * @param {string} endpoint - API endpoint
 * @param {Object} body - Request body
 * @param {RequestInit} options - Additional fetch options
 * @returns {Promise<any>} - Response data
 */
export const apiPut = async (endpoint, body = {}, options = {}) => {
  return apiRequest(endpoint, {
    method: 'PUT',
    body: JSON.stringify(body),
    ...options,
  });
};

/**
 * DELETE request helper
 * @param {string} endpoint - API endpoint
 * @param {RequestInit} options - Additional fetch options
 * @returns {Promise<any>} - Response data
 */
export const apiDelete = async (endpoint, options = {}) => {
  return apiRequest(endpoint, {
    method: 'DELETE',
    ...options,
  });
};

