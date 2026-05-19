/**
 * Candidate Authentication Utility
 * Handles candidate-specific login logic (nonce-based authentication)
 */
import { getCandidateProfile, validateNonce } from '@/modules/qpr/utils/candidateApi';
import { DEV_CANDIDATE_TOKEN, ENABLE_DEV_TOKENS } from '@/common/constants/tokens';

/**
 * Get nonce from URL search params
 * In UAT: also falls back to dev token for testing
 * @param {URLSearchParams} searchParams - URL search params
 * @returns {string} Nonce or empty string
 */
export const getCandidateNonce = (searchParams) => {
  const nonceFromUrl = searchParams.get('nonce');
  const devToken = ENABLE_DEV_TOKENS ? DEV_CANDIDATE_TOKEN : '';
  return nonceFromUrl || devToken;
};

/**
 * Validate nonce, get session token, then fetch candidate profile
 * Flow: nonce → POST /validate-nonce → token → GET /profile → profile data
 * @param {string} nonce - Nonce from URL or dev config
 * @returns {Promise<Object>} Profile data
 * @throws {Error} If nonce is invalid or profile fetch fails
 */
export const validateCandidateNonce = async (nonce) => {
  if (!nonce) {
    throw new Error('No nonce provided. Please use a valid candidate access link.');
  }

  try {
    // Step 1: Validate nonce and get session token
    const nonceResponse = await validateNonce(nonce);
    const sessionToken = nonceResponse.token;

    if (!sessionToken) {
      throw new Error('Failed to get session token from nonce validation.');
    }

    // Step 2: Use session token to fetch candidate profile
    const profile = await getCandidateProfile(sessionToken);

    return {
      token: sessionToken,
      profile: {
        name: profile.name,
        email: profile.email,
        urn: profile.urn,
        applicationNumber: profile.applicationNumber,
        rollNumber: profile.rollNumber,
        phoneNumber: profile.phoneNumber,
        examDetails: profile.examDetails || [],
      },
    };
  } catch (error) {
    const errorMessage = error.message ||
      error.data?.message ||
      'Failed to verify candidate. Please check your access link or try again later.';
    throw new Error(errorMessage);
  }
};
