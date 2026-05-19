import { useState, useCallback } from 'react';
import { apiGet, apiPost, apiPut, apiDelete, ApiError } from '@/common/utils/api';

/**
 * Common API Hook for GET and POST requests
 * Provides loading state, error handling, and data management
 * 
 * @returns {Object} - { data, loading, error, executeGet, executePost, executePut, executeDelete, reset }
 */
export const useApi = () => {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  /**
   * Execute GET request
   * @param {string} endpoint - API endpoint
   * @param {Object} params - Query parameters
   * @param {Object} options - Additional options (onSuccess, onError, etc.)
   * @returns {Promise<any>} - Response data
   */
  const executeGet = useCallback(async (endpoint, params = {}, options = {}) => {
    setLoading(true);
    setError(null);

    try {
      const response = await apiGet(endpoint, params);
      setData(response);
      
      if (options.onSuccess) {
        options.onSuccess(response);
      }
      
      return response;
    } catch (err) {
      const errorMessage = err instanceof ApiError 
        ? err.message 
        : 'An unexpected error occurred';
      
      setError(errorMessage);
      
      if (options.onError) {
        options.onError(err);
      }
      
      throw err;
    } finally {
      setLoading(false);
    }
  }, []);

  /**
   * Execute POST request
   * @param {string} endpoint - API endpoint
   * @param {Object} body - Request body
   * @param {Object} options - Additional options (onSuccess, onError, etc.)
   * @returns {Promise<any>} - Response data
   */
  const executePost = useCallback(async (endpoint, body = {}, options = {}) => {
    setLoading(true);
    setError(null);

    try {
      const response = await apiPost(endpoint, body);
      setData(response);
      
      if (options.onSuccess) {
        options.onSuccess(response);
      }
      
      return response;
    } catch (err) {
      const errorMessage = err instanceof ApiError 
        ? err.message 
        : 'An unexpected error occurred';
      
      setError(errorMessage);
      
      if (options.onError) {
        options.onError(err);
      }
      
      throw err;
    } finally {
      setLoading(false);
    }
  }, []);

  /**
   * Execute PUT request
   * @param {string} endpoint - API endpoint
   * @param {Object} body - Request body
   * @param {Object} options - Additional options (onSuccess, onError, etc.)
   * @returns {Promise<any>} - Response data
   */
  const executePut = useCallback(async (endpoint, body = {}, options = {}) => {
    setLoading(true);
    setError(null);

    try {
      const response = await apiPut(endpoint, body);
      setData(response);
      
      if (options.onSuccess) {
        options.onSuccess(response);
      }
      
      return response;
    } catch (err) {
      const errorMessage = err instanceof ApiError 
        ? err.message 
        : 'An unexpected error occurred';
      
      setError(errorMessage);
      
      if (options.onError) {
        options.onError(err);
      }
      
      throw err;
    } finally {
      setLoading(false);
    }
  }, []);

  /**
   * Execute DELETE request
   * @param {string} endpoint - API endpoint
   * @param {Object} options - Additional options (onSuccess, onError, etc.)
   * @returns {Promise<any>} - Response data
   */
  const executeDelete = useCallback(async (endpoint, options = {}) => {
    setLoading(true);
    setError(null);

    try {
      const response = await apiDelete(endpoint);
      setData(response);
      
      if (options.onSuccess) {
        options.onSuccess(response);
      }
      
      return response;
    } catch (err) {
      const errorMessage = err instanceof ApiError 
        ? err.message 
        : 'An unexpected error occurred';
      
      setError(errorMessage);
      
      if (options.onError) {
        options.onError(err);
      }
      
      throw err;
    } finally {
      setLoading(false);
    }
  }, []);

  /**
   * Reset hook state
   */
  const reset = useCallback(() => {
    setData(null);
    setError(null);
    setLoading(false);
  }, []);

  return {
    data,
    loading,
    error,
    executeGet,
    executePost,
    executePut,
    executeDelete,
    reset,
  };
};

