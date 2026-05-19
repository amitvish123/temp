import { Navigate, useLocation } from 'react-router-dom';
import { useRef } from 'react';
import { classNames } from 'primereact/utils';
import { Toast } from 'primereact/toast';

import { AppTopbar } from './AppTopbar';
import { AppFooter } from './AppFooter';
import MainContentWrapper from './MainContentWrapper';
import ChangePasswordModal from '@/common/components/ChangePasswordModal';
import IdleSessionTimeout from '@/common/components/IdleSessionTimeout/IdleSessionTimeout';
import { useAuthState, useAuthActions } from '@/common/store/jotai/auth';
import { ROUTES, ROLES } from '@/common/constants/app';

import '@/common/styles/layout/layout.scss';

export const Layout = () => {
  const { user, isLoading, pendingPasswordChange } = useAuthState();
  const { logout, clearPendingPasswordChange } = useAuthActions();
  const toast = useRef(null);
  const location = useLocation();

  // Show loading state while checking authentication
  if (isLoading) {
    return (
      <div style={{ 
        display: 'flex', 
        justifyContent: 'center', 
        alignItems: 'center', 
        minHeight: '100vh' 
      }}>
        <div style={{ textAlign: 'center' }}>
          <i className="pi pi-spin pi-spinner" style={{ fontSize: '3rem', color: '#07739C' }}></i>
          <p style={{ marginTop: '1rem', color: '#666' }}>Loading...</p>
        </div>
      </div>
    );
  }

  // Redirect to login if not authenticated
  if (!user) {
    return <Navigate to={ROUTES.LOGIN} replace />;
  }

  // Role-based route protection
  // Check if current route matches user's role
  const currentPath = location.pathname;
  
  // Define route patterns for each role
  // Super admin can also access admin routes (e.g. /admin/reports)
  const roleRoutePatterns = {
    [ROLES.CANDIDATE]: [/^\/candidate/],
    [ROLES.ADMIN]: [/^\/admin/],
    [ROLES.EXPERT]: [/^\/expert/],
    [ROLES.APPROVER]: [/^\/approver/],
    [ROLES.SUPER_ADMIN]: [/^\/super-admin/, /^\/admin/],
    [ROLES.VIEWER]: [/^\/viewer/],
  };

  // Check if user is trying to access a route that doesn't match their role
  const userPatterns = roleRoutePatterns[user.role] || [];
  const isAccessingOwnRoute = userPatterns.some((p) => p.test(currentPath));

  // Check if user is accessing a route that belongs to another role but NOT allowed for their role
  const isAccessingOtherRoleRoute = Object.entries(roleRoutePatterns).some(
    ([role, patterns]) => role !== user.role && patterns.some((p) => p.test(currentPath))
  ) && !isAccessingOwnRoute;

  // If user is accessing another role's route, redirect to their own dashboard
  if (isAccessingOtherRoleRoute) {
    const userDashboard = {
      [ROLES.CANDIDATE]: ROUTES.CANDIDATE_DASHBOARD,
      [ROLES.ADMIN]: ROUTES.ADMIN,
      [ROLES.EXPERT]: ROUTES.EXPERT_DASHBOARD,
      [ROLES.APPROVER]: ROUTES.APPROVER_DASHBOARD,
      [ROLES.SUPER_ADMIN]: ROUTES.SUPER_ADMIN,
      [ROLES.VIEWER]: ROUTES.VIEWER_REPRESENTATION_STATUS,
    };
    
    const redirectRoute = userDashboard[user.role] || ROUTES.LOGIN;
    return <Navigate to={redirectRoute} replace />;
  }

  // Static container class (no dynamic logic)
  const containerClass = classNames('layout-wrapper', {
    'layout-overlay': true,
    'layout-static': true,
    'layout-static-inactive': false,
    'layout-overlay-active': false,
    'layout-mobile-active': false,
    'p-input-filled': false,
    'p-ripple-disabled': false,
  });

 return (
  <div className={containerClass}>
    <Toast ref={toast} />
    <IdleSessionTimeout />
    <ChangePasswordModal
      visible={!!pendingPasswordChange}
      payload={pendingPasswordChange}
      onSuccess={() => {
        clearPendingPasswordChange();
        logout();
        toast.current?.show({
          severity: 'success',
          summary: 'Password changed',
          detail: 'Please login with your new password.',
        });
      }}
      onCancel={() => {
        clearPendingPasswordChange();
        logout();
      }}
    />
    <AppTopbar />
    {/* Use <main> for the primary content area */}
    <main className="layout-main-container">
      <div className="layout-main">
        <MainContentWrapper />
      </div>
    </main>
          {/* Use <footer> for the footer */}
    <footer className="layout-footer-wrapper">
         <AppFooter />
      </footer>
    <div className="layout-mask"></div>
  </div>
);
};

