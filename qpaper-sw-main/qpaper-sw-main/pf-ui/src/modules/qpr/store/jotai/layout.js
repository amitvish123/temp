import { atom } from 'jotai';

// Very simple layout atom to keep structure consistent
export const layoutAtom = atom({
  theme: 'light',
});

// Simple hook-like helpers (optional but harmless)
export const isMobileAtom = atom(false);

