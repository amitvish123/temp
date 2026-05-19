import { atom } from 'jotai';
import { atomWithStorage, createJSONStorage } from 'jotai/utils';


/**
 * Session-scoped storage adapter.
 * Data survives page refreshes within the same browser tab
 * but is automatically cleared when the tab/session closes.
 */
const sessionStorageAdapter = createJSONStorage(() => sessionStorage);

// Questions list — in-memory only, re-fetched on every mount
export const adminQuestionsListAtom = atom([]);

// Selection atoms — persisted in sessionStorage so refreshes don't lose context
export const adminSelectedExamAtom = atomWithStorage('admin_exam_key', null, sessionStorageAdapter);
export const adminSelectedSubjectAtom = atomWithStorage('admin_subject_key', null, sessionStorageAdapter);
export const adminSelectedSubjectCodeAtom = atomWithStorage('admin_subject_code', null, sessionStorageAdapter);
