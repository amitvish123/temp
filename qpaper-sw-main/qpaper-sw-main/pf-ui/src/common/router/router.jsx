import React from 'react';
import { createBrowserRouter, Navigate } from 'react-router-dom';

// Common Layout
import { Layout } from '@/common/components/Layout';

// QPR Module Routes
import { qprRoutes } from '@/modules/qpr/router/routes';

// Import the Login Component (Adjust path to where you saved your Login.js)
import Login from '@/common/screens/auth/Login'; 

//added by sunil c. 
import RedirectPage from '@modules/qpr/screens/candidate/sso/RedirectPage';

/**
 * Main Application Router
 * Separates the public Login page (No Layout) from the internal App pages (With Layout)
 * 
 * Note: basename is set to support deployment at /qprep/web/ subdirectory
 * Set to '/' for root deployment or match the base in vite.config.js
 */
export const router = createBrowserRouter(
  [
    // 1. Login Route - No Layout
    // This renders only the Login page when the URL is /login
    {
      path: '/login',
      element: <Login />,
    },

    // 2. Root Redirect
    // Automatically redirects localhost:3000/ to localhost:3000/login
    {
      path: '/',
      element: <Navigate to="/login" replace />,
    },

    // 3. Application Routes - With Layout
    // This "pathless route" wraps all qprRoutes inside the Main Layout
    {
      element: <Layout />,
      children: qprRoutes, // This contains 'candidate', 'admin', 'expert', etc.
    },

    //added by sunil c.
    {
      path: '/bel-redirect-url',
      element: <RedirectPage />
    },
  ],
  {
    basename: '/qprep/web', // Match with base in vite.config.js
  }
);