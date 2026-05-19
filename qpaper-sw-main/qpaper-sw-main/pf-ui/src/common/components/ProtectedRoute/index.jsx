import { Navigate, Outlet } from 'react-router-dom';
import { useAuthState } from '@/common/store/jotai/auth';
import { ROUTES } from '@/common/constants/app';

/**
 * ProtectedRoute Component  
 * Checks if user is authenticated before allowing access to protected routes.
 * Supports role-based access control with allowedRoles and blockedRoles.
 * 
 * @param {Object} props
 * @param {string[]} props.allowedRoles - Array of roles that are allowed to access (optional)
 * @param {string[]} props.blockedRoles - Array of roles that are blocked from accessing (optional)
 */
const ProtectedRoute = ({ allowedRoles, blockedRoles }) => {
  const { user, isLoading } = useAuthState();

  // Show loading state while checking auth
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

  // If no user, redirect to login
  if (!user) {
    return <Navigate to={ROUTES.LOGIN} replace />;
  }

  // Check if user's role is in blocked roles
  if (blockedRoles && blockedRoles.includes(user.role)) {
    // Redirect to their default dashboard
    const defaultRoute = ROUTES.CANDIDATE_DASHBOARD;
    return <Navigate to={defaultRoute} replace />;
  }

  // Check if user's role is in allowed roles (if specified)
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    // Redirect to their default dashboard
    const defaultRoute = ROUTES.CANDIDATE_DASHBOARD;
    return <Navigate to={defaultRoute} replace />;
  }

  // If authenticated and authorized, render child routes
  return <Outlet />;
};

export default ProtectedRoute;
