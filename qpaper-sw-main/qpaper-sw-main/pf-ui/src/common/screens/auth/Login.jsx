import React, { useState, useEffect } from 'react';
import { useNavigate, useSearchParams, Navigate } from 'react-router-dom';
import { InputText } from 'primereact/inputtext';
import { Password } from 'primereact/password';
import { Button } from 'primereact/button';
import { useAuthState, useAuthActions } from '@/common/store/jotai/auth';
import { ROUTES, ROLE_ROUTES } from '@/common/constants/app';
import { getCandidateNonce, validateCandidateNonce } from '@/common/utils/candidateAuth';
import { validateStaffCredentials } from '@/common/utils/staffAuth';
import { generateCaptcha } from '@/common/utils/authApi';
import './Login.scss';



// NOTE: Keep in sync with package.json \"version\" if it changes.
const SOFTWARE_VERSION = '1.6';
const UI_PROFILE = import.meta.env.VITE_UI_PROFILES_ACTIVE || 'prod';
const isUat = UI_PROFILE.toLowerCase() === 'uat';

const Login = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { user, isLoading: authLoading } = useAuthState();
  const { login, candidateLogin, logout, clearAuthState } = useAuthActions();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [selectedRole, setSelectedRole] = useState('expert');
  const [isLoading, setIsLoading] = useState(false);
  const [isVisible, setIsVisible] = useState(false);
  const [captchaImage, setCaptchaImage] = useState('');
  const [captchaToken, setCaptchaToken] = useState('');
  const [captchaText, setCaptchaText] = useState('');
  const [isCaptchaLoading, setIsCaptchaLoading] = useState(false);

  useEffect(() => {
    // Trigger entrance animation
    const timer = setTimeout(() => setIsVisible(true), 100);
    return () => clearTimeout(timer);
  }, []);

  const resetFormFields = () => {
    setUsername('');
    setPassword('');
    setCaptchaText('');
    setError('');
  };

  useEffect(() => {
    // Load initial captcha
    const init = async () => {
      await handleRefreshCaptcha();
    };
    init();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleRefreshCaptcha = async () => {
    try {
      setIsCaptchaLoading(true);
      setError('');
      const response = await generateCaptcha();
      setCaptchaImage(response.captchaImage || '');
      setCaptchaToken(response.captchaToken || '');
      setCaptchaText('');
    } catch (err) {
      console.error('Captcha generation error:', err);
      setError('Failed to load captcha. Please try again.');
      setCaptchaImage('');
      setCaptchaToken('');
    } finally {
      setIsCaptchaLoading(false);
    }
  };

  // Redirect if already logged in
  if (user) {
    const defaultRoute = ROLE_ROUTES[user.role] || ROUTES.CANDIDATE_DASHBOARD;
    return <Navigate to={defaultRoute} replace />;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    // Validate credentials
    const validation = validateStaffCredentials(username, password);
    if (validation !== true) {
      setError(validation);
      return;
    }

    // Validate captcha
    if (!captchaText.trim()) {
      setError('Please enter the captcha.');
      return;
    }
    if (!captchaToken) {
      setError('Captcha has expired. Please refresh and try again.');
      return;
    }

    setIsLoading(true);

    try {
      // Login using auth store (calls API internally)
      const user = await login({
        username,
        password,
        role: selectedRole,
        captchaText: captchaText.trim(),
        captchaToken,
      });

      // Enforce that the selected role matches the backend role
      if (user.role !== selectedRole) {
        logout();
        // Clear incorrect login state locally (avoid logout API + forced redirect)
        clearAuthState();

        
        setError('You are not authorized to login as this role.');
        return;
      }

      // Navigate to role-specific dashboard (replace history to prevent back button to login)
      const route = ROLE_ROUTES[user.role] || ROUTES.ADMIN;
      navigate(route, { replace: true });
    } catch (error) {
      console.error('Staff login error:', error);
      setError(error.message || 'Failed to authenticate. Please check your credentials.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleCandidateAccess = async () => {
    setError('');
    setIsLoading(true);

    try {
      // Get nonce from URL (?nonce=xxx) or dev token
      const nonce = getCandidateNonce(searchParams);

      // Validate nonce → get session token → fetch profile
      const { token, profile } = await validateCandidateNonce(nonce);

      // Login using auth store
      await candidateLogin({ token, profile });

      // Navigate to candidate dashboard
      navigate(ROUTES.CANDIDATE_DASHBOARD, { replace: true });
    } catch (error) {
      console.error('Candidate access error:', error);
      setError(error.message || 'Failed to access candidate dashboard.');
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="login-page-container">
      {/* Background Image */}
      <div className="background-image"></div>

      {/* Main Content Layout */}
      <div className="login-main-layout">
        {/* Left Side - Illustrative Image */}
        <div className="login-left-section">
          <img src={`${import.meta.env.BASE_URL}assets/login_image.svg`} alt="Online Representation Portal" className="left-illustration" />
        </div>

        {/* Right Side - Login Form */}
        <div className="login-right-section">
          <div className={`login-card ${isVisible ? 'visible' : ''}`}>
            {/* Logo + Title */}
            <div className="card-header">
              <img src={`${import.meta.env.BASE_URL}assets/UPSC.png`} alt="UPSC Logo" className="header-logo" />
              <h1 className="header-title">ONLINE REPRESENTATION PORTAL</h1>
              <p className="header-subtitle">FOR QUESTION PAPER &amp; PROVISIONAL ANSWER KEYS</p>
            </div>

            {/* Role Tabs */}
            <div className="role-tabs">
              <button
                type="button"
                className={`role-tab ${selectedRole === 'super_admin' ? 'active' : ''}`}
                onClick={() => {
                  resetFormFields();
                  setSelectedRole('super_admin');
                }}
              >
                Super Admin
              </button>
              <button
                type="button"
                className={`role-tab ${selectedRole === 'admin' ? 'active' : ''}`}
                onClick={() => {
                  resetFormFields();
                  setSelectedRole('admin');
                }}
              >
                Admin
              </button>
              <button
                type="button"
                className={`role-tab ${selectedRole === 'expert' ? 'active' : ''}`}
                onClick={() => {
                  resetFormFields();
                  setSelectedRole('expert');
                }}
              >
                Expert
              </button>
              <button
                type="button"
                className={`role-tab ${selectedRole === 'approver' ? 'active' : ''}`}
                onClick={() => {
                  resetFormFields();
                  setSelectedRole('approver');
                }}
              >
                Approver
              </button>
              <button
                type="button"
                className={`role-tab ${selectedRole === 'viewer' ? 'active' : ''}`}
                onClick={() => {
                  resetFormFields();
                  setSelectedRole('viewer');
                }}
              >
                Web-Cell
              </button>
            </div>

            <form onSubmit={handleSubmit} className="login-form">
              <div className="form-field">
                <label htmlFor="username" className="field-label">
                  User ID<span className="required-asterisk">*</span>
                </label>
                <InputText
                  id="username"
                  type="text"
                  value={username}
                  onChange={e => setUsername(e.target.value)}
                  placeholder="Email address"
                  className="login-input"
                  autoComplete="off"
                  maxLength={50}
                  disabled={isLoading}
                />
              </div>

              <div className="form-field">
                <label htmlFor="password" className="field-label">
                  Password<span className="required-asterisk">*</span>
                </label>
                <div className="password-wrapper">
                  <Password
                    id="password"
                    value={password}
                    onChange={e => setPassword(e.target.value)}
                    placeholder="Password"
                    className="login-password"
                    inputClassName="login-input"
                    feedback={false}
                    toggleMask
                    autoComplete="off"
                    maxLength={50}
                    disabled={isLoading}
                  />
                </div>
              </div>

              <div className="form-field captcha-field">
                <label htmlFor="captcha" className="field-label">
                  Enter Captcha<span className="required-asterisk">*</span>
                </label>
                <div className="captcha-row">
                  <InputText
                    id="captcha"
                    type="text"
                    value={captchaText}
                    onChange={e => setCaptchaText(e.target.value)}
                    placeholder="Enter the characters"
                    className="login-input captcha-input"
                    autoComplete="off"
                    maxLength={5}
                    disabled={isLoading || isCaptchaLoading}
                  />
                  <div className="captcha-visual">
                    {captchaImage ? (
                      <img
                        src={`data:image/png;base64,${captchaImage}`}
                        alt="Captcha"
                        className="captcha-image"
                      />
                    ) : (
                      <div className="captcha-placeholder">
                        {isCaptchaLoading ? 'Loading...' : 'Captcha'}
                      </div>
                    )}
                    <button
                      type="button"
                      className="captcha-refresh"
                      onClick={handleRefreshCaptcha}
                      disabled={isCaptchaLoading || isLoading}
                      aria-label="Refresh captcha"
                    >
                      <i className={`pi ${isCaptchaLoading ? 'pi-spinner pi-spin' : 'pi-refresh'}`} />
                    </button>
                  </div>
                </div>
              </div>

              {error && (
                <div className="error-message">
                  <i className="pi pi-exclamation-triangle"></i>
                  <span>{error}</span>
                </div>
              )}

              <Button
                type="submit"
                className="login-button"
                disabled={isLoading}
              >
                {isLoading ? (
                  <>
                    <i className="pi pi-spinner pi-spin"></i>
                    Logging in...
                  </>
                ) : (
                  'Login'
                )}
              </Button>
            </form>

            {/* Candidate Access Link - only visible in UAT */}
            {isUat && (
              <div className="candidate-access">
                <button
                  type="button"
                  className="candidate-link"
                  onClick={handleCandidateAccess}
                  disabled={isLoading}
                >
                  {isLoading ? 'Loading...' : 'Candidate Access >'}
                </button>
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Software version - bottom-left */}
      <div className="login-version-info">
        <span>Version&nbsp;{SOFTWARE_VERSION}</span>
      </div>

      {/* Powered by - bottom-center */}
      <div className="login-powered-by">
        <span>Powered by Bharat Electronics Limited</span>
      </div>
    </div>
  );
};

export default Login;