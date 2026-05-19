import JSEncrypt from 'jsencrypt';

const AUTH_API_BASE_URL = import.meta.env.VITE_AUTH_API_BASE_URL || '';
const PUBLIC_KEY_ENDPOINT = import.meta.env.VITE_AUTH_PUBLIC_KEY_ENDPOINT || '/pf-user-service/auth/_getPublicKey';

let cachedPublicKey = null;

const fetchPublicKey = async () => {
  if (cachedPublicKey) return cachedPublicKey;

  const url = `${AUTH_API_BASE_URL}${PUBLIC_KEY_ENDPOINT}`;
  const response = await fetch(url);

  if (!response.ok) {
    throw new Error('Failed to fetch public key');
  }

  const data = await response.json();
  cachedPublicKey = data.publicKey;
  return cachedPublicKey;
};

export const encryptPassword = async (password) => {
  const publicKey = await fetchPublicKey();
  const encrypt = new JSEncrypt();
  encrypt.setPublicKey(publicKey);
  const encrypted = encrypt.encrypt(password);

  if (!encrypted) {
    throw new Error('Password encryption failed');
  }

  return encrypted;
};

export const clearCachedPublicKey = () => {
  cachedPublicKey = null;
};
