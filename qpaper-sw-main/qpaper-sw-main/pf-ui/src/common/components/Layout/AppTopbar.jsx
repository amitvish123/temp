import { forwardRef, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Avatar } from "primereact/avatar";
import { Button } from "primereact/button";
import { Menu } from "primereact/menu";
import { Toast } from "primereact/toast";
import ChangePasswordModal from '@/common/components/ChangePasswordModal';
import { useAuthState, useAuthActions } from '@/common/store/jotai/auth';
import { ROUTES, STORAGE_KEYS } from '@/common/constants/app';
import { useQueryClient } from '@tanstack/react-query';

export const AppTopbar = forwardRef((_props, _ref) => {
  const navigate = useNavigate();
  const { user } = useAuthState();
  const { logout } = useAuthActions();
  const queryClient = useQueryClient();
  const menuRef = useRef(null);
  const toastRef = useRef(null);
  const [showChangePassword, setShowChangePassword] = useState(false);

  const handleLogout = () => {
    queryClient.clear();
    if (user?.role === 'candidate') {
      logout();
      return;
    }
    logout();
    navigate(ROUTES.LOGIN, { replace: true });
  };

  const userMenuItems = [
    {
      label: user?.fullName || user?.username || 'User',
      icon: 'pi pi-user',
      className: 'user-menu-header',
      disabled: true,
    },
    { separator: true },
    {
      label: 'Change Password',
      icon: 'pi pi-key',
      command: () => setShowChangePassword(true),
    },
  ];

  return (
    <div className="layout-topbar">
      <Toast ref={toastRef} />
      <ChangePasswordModal
        visible={showChangePassword}
        mode="self"
        authToken={localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN)}
        onSuccess={() => {
          setShowChangePassword(false);
          toastRef.current?.show({
            severity: 'success',
            summary: 'Password changed',
            detail: 'Please login with your new password.',
            life: 5000,
          });
          // Invalidate the session so the user re-authenticates with the new password.
          // Small delay so the toast renders before this component unmounts on navigate.
          setTimeout(() => handleLogout(), 800);
        }}
        onCancel={() => setShowChangePassword(false)}
      />

      <div className="layout-topbar-logo">
        <img
          src={`${import.meta.env.BASE_URL}assets/UPSC.png`}
          alt="UPSC Logo"
        />
      </div>

      {/* TITLE CONTAINER */}
      <div className="layout-topbar-title">
        <span className="title-full">Online Representation Portal</span>
        <span className="title-short">ORP</span>
      </div>

      <div className="layout-topbar-menu">
        <span className="topbar-username desktop-only">{user?.fullName || user?.username || 'User'}</span>

        {/* AVATAR: Always toggles the user menu so the Change Password
            option is reachable on every screen size. */}
        <div
          className="layout-topbar-button2"
          onClick={(e) => menuRef.current?.toggle(e)}
        >
          <Avatar
            label={(user?.fullName || user?.username || 'U').charAt(0).toUpperCase()}
            shape="circle"
            size="normal"
          />
        </div>

        <Menu model={userMenuItems} popup ref={menuRef} id="popup_menu" />

        {/* LOGOUT BUTTON: Removed 'desktop-only' class so it stays visible */}
        <Button
          icon="pi pi-sign-out"
          label="Logout"
          className="logout-button"
          onClick={handleLogout}
          text
        />
      </div>
    </div>
  );
});

AppTopbar.displayName = "AppTopbar";