/**
 * AppInitializer Component
 * Initializes authentication state from localStorage on app startup
 */
import { useEffect } from 'react';
import { useAuthActions } from '@/common/store/jotai/auth';

export const AppInitializer = () => {
  const { init } = useAuthActions();

  useEffect(() => {
    // Initialize auth state from localStorage
    init();
  }, [init]);

  return null; // This component doesn't render anything
};
