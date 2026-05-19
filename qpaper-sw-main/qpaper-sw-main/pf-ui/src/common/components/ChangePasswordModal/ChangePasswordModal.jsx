import React, { useState } from 'react';
import { Password } from 'primereact/password';
import ConfirmDialog from '@/common/components/ConfirmDialog';
import { changePassword, changeOwnPassword } from '@/common/utils/authApi';
import './ChangePasswordModal.scss';

/**
 * Change Password Modal — supports two flows:
 *   mode="forced" (default): post-login when backend returns password_change_required.
 *     Requires `payload` with both `token` and `password_change_token`. On success the
 *     parent typically logs the user out so they re-authenticate with the new password.
 *   mode="self": user-initiated change from their profile.
 *     Requires `authToken`. On success the user stays logged in.
 */
const ChangePasswordModal = ({
  visible,
  payload,
  authToken,
  mode = 'forced',
  title,
  message,
  onSuccess,
  onCancel,
}) => {
  const [oldPassword, setOldPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmNewPassword, setConfirmNewPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const isSelfMode = mode === 'self';

  const dialogTitle = title ?? 'Change Password';
  const dialogMessage =
    message ??
    (isSelfMode
      ? 'Update your account password. You will be logged out and asked to login with the new password.'
      : 'You are required to change your password before continuing.');

  const handleConfirm = async () => {
    setError('');
    if (!oldPassword.trim()) {
      setError('Please enter your current password.');
      return;
    }
    if (!newPassword.trim()) {
      setError('Please enter a new password.');
      return;
    }
    const passwordPattern = /^(?=.*[A-Z])(?=.*[a-z])(?=.*\d)(?=.*[@$!%*?&_#^()-]).{8,}$/;
    if (!passwordPattern.test(newPassword)) {
      setError('Password must be at least 8 characters with one uppercase letter, one lowercase letter, one number, and one special character (@$!%*?&_#^()-).');
      return;
    }
    if (newPassword !== confirmNewPassword) {
      setError('New password and confirm password do not match.');
      return;
    }
    if (oldPassword === newPassword) {
      setError('New password must be different from your current password.');
      return;
    }

    setLoading(true);
    try {
      if (isSelfMode) {
        if (!authToken) {
          setError('Session expired. Please login again.');
          return;
        }
        await changeOwnPassword(authToken, oldPassword, newPassword);
      } else {
        if (!payload?.token || !payload?.password_change_token) {
          setError('Session expired. Please login again.');
          return;
        }
        await changePassword(
          payload.token,
          payload.password_change_token,
          oldPassword,
          newPassword
        );
      }
      onSuccess?.();
    } catch (err) {
      setError(err.message || 'Failed to change password. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  const handleHide = () => {
    setOldPassword('');
    setNewPassword('');
    setConfirmNewPassword('');
    setError('');
    onCancel?.();
  };

  return (
    <ConfirmDialog
      visible={visible}
      onHide={handleHide}
      title={dialogTitle}
      message={dialogMessage}
      cancelLabel="Cancel"
      confirmLabel="Change Password"
      onConfirm={handleConfirm}
      onCancel={handleHide}
      loading={loading}
      disabled={loading}
      showCloseIcon={!loading}
      variant="info"
      contentAlign="left"
    >
      <div className="change-password-form">
        <div className="form-field">
          <label htmlFor="change-pwd-old" className="field-label">
            Current password<span className="required-asterisk">*</span>
          </label>
          <Password
            id="change-pwd-old"
            value={oldPassword}
            onChange={(e) => setOldPassword(e.target.value)}
            placeholder="Enter current password"
            className="w-full"
            inputClassName="p-inputtext p-component w-full"
            feedback={false}
            toggleMask
            disabled={loading}
            maxLength={50}
          />
        </div>
        <div className="form-field">
          <label htmlFor="change-pwd-new" className="field-label">
            New password<span className="required-asterisk">*</span>
          </label>
          <Password
            id="change-pwd-new"
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            placeholder="Enter new password"
            className="w-full"
            inputClassName="p-inputtext p-component w-full"
            feedback={false}
            toggleMask
            disabled={loading}
            maxLength={50}
          />
        </div>
        <div className="form-field">
          <label htmlFor="change-pwd-confirm" className="field-label">
            Confirm new password<span className="required-asterisk">*</span>
          </label>
          <Password
            id="change-pwd-confirm"
            value={confirmNewPassword}
            onChange={(e) => setConfirmNewPassword(e.target.value)}
            placeholder="Confirm new password"
            className="w-full"
            inputClassName="p-inputtext p-component w-full"
            feedback={false}
            toggleMask
            disabled={loading}
            maxLength={50}
          />
        </div>
        {error && (
          <div className="error-message">
            <i className="pi pi-exclamation-triangle" />
            <span>{error}</span>
          </div>
        )}
      </div>
    </ConfirmDialog>
  );
};

export default ChangePasswordModal;
