import { create } from 'zustand';

const STORAGE_KEY = 'sp_auth_session_v1';

function loadStoredSession() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return {};
    return JSON.parse(raw);
  } catch {
    return {};
  }
}

const initial = loadStoredSession();

export const useAuthStore = create((set) => ({
  accessToken: initial.accessToken || null,
  refreshToken: initial.refreshToken || null,
  accountId: initial.accountId || null,
  username: initial.username || null,
  role: initial.role || null,
  profile: null,

  setSession: (auth) => {
    const session = {
      accessToken: auth.accessToken,
      refreshToken: auth.refreshToken,
      accountId: auth.accountId,
      username: auth.username,
      role: auth.role
    };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    set(session);
  },

  setProfile: (profile) => set({ profile }),

  clearSession: () => {
    localStorage.removeItem(STORAGE_KEY);
    set({
      accessToken: null,
      refreshToken: null,
      accountId: null,
      username: null,
      role: null,
      profile: null
    });
  }
}));
