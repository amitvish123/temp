import { useEffect, useMemo, useRef } from 'react';
import { useAuthActions, useAuthState } from '@/common/store/jotai/auth';

const DEFAULT_IDLE_SECONDS = 900;
const MIN_IDLE_SECONDS = 30;

const getIdleSeconds = () => {
  const raw = import.meta.env.VITE_MAX_IDLE_TIME_SECONDS;
  console.warn("[IdleTimeout] raw value:", raw);
  const parsed = Number(raw);
  if (!Number.isFinite(parsed) || parsed <= 0) return DEFAULT_IDLE_SECONDS;
  return Math.max(parsed, MIN_IDLE_SECONDS);
};

/**
 * Logs out the user after a configured idle time.
 * Uses a single timeout that is reset on user activity.
 */
const IdleSessionTimeout = () => {
  const { user } = useAuthState();
  const { logout } = useAuthActions();

  const idleMs = useMemo(() => getIdleSeconds() * 1000, []);
  const timerRef = useRef(null);
  const countdownRef = useRef(null);
  const lastResetRef = useRef(0);
  const didLogoutRef = useRef(false);

  useEffect(() => {
    if (!user) return undefined;

    // Store the expiry timestamp — survives browser throttling
    const expiresAtRef = { value: Date.now() + idleMs };

    const clearTimer = () => {
      if (timerRef.current) {
        clearTimeout(timerRef.current);
        timerRef.current = null;
      }
      if (countdownRef.current) {
        clearInterval(countdownRef.current);
        countdownRef.current = null;
      }
    };

    const triggerLogout = () => {
      if (didLogoutRef.current) return;
      didLogoutRef.current = true;
      console.log('[IdleTimeout] Session expired. Logging out.');
      logout();
    };

    // Check if expired (called on visibility change & interval)
    const checkExpiry = () => {
      if (Date.now() >= expiresAtRef.value) {
        triggerLogout();
      }
    };

    const reset = () => {
      // Throttle resets to avoid excessive work on mousemove
      const now = Date.now();
      if (now - lastResetRef.current < 500) return;
      lastResetRef.current = now;

      didLogoutRef.current = false;
      clearTimer();
      expiresAtRef.value = Date.now() + idleMs;

      countdownRef.current = setInterval(() => {
        const remaining = Math.max(0, Math.round((expiresAtRef.value - Date.now()) / 1000));
        console.warn(`[IdleTimeout] Time remaining: ${remaining}s`);
        if (remaining <= 0) {
          clearInterval(countdownRef.current);
          checkExpiry();
        }
      }, 10000);

      timerRef.current = setTimeout(triggerLogout, idleMs);
    };

    // Start timer immediately when mounted / user changes
    reset();

    const events = [
      'mousemove',
      'mousedown',
      'click',
      'keydown',
      'scroll',
      'touchstart',
      'pointerdown',
      'wheel',
    ];

    events.forEach((evt) => window.addEventListener(evt, reset, { passive: true }));

    // When tab becomes visible, check if session already expired
    const onVisibility = () => {
      if (document.visibilityState === 'visible') {
        checkExpiry();
      }
    };
    document.addEventListener('visibilitychange', onVisibility);

    return () => {
      clearTimer();
      events.forEach((evt) => window.removeEventListener(evt, reset));
      document.removeEventListener('visibilitychange', onVisibility);
    };
  }, [user, logout, idleMs]);

  return null;
};

export default IdleSessionTimeout;

