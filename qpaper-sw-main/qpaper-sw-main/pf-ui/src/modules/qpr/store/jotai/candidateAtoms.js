// src/store/atoms.js
import { atom } from 'jotai';

// Stores which paper set the user selected (A, B, C, D)
export const selectedSetAtom = atom(null);

// Stores the list of objections the user has created (The "Cart")
export const objectionCartAtom = atom([]);

