import { create } from 'zustand';
import { login as apiLogin, logout as apiLogout, check as apiCheck } from '@/api/auth';
import { getSession, setSession, removeSession, type SessionData } from '@/utils/session';
import { isApiSuccess } from '@/types/api';

interface AuthState {
  session: SessionData | null;
  loading: boolean;
  login: (username: string, password: string) => Promise<boolean>;
  logout: () => Promise<void>;
  checkAuth: () => Promise<boolean>;
  loadSession: () => void;
  clearSession: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  session: null,
  loading: false,

  login: async (username, password) => {
    set({ loading: true });
    try {
      const res = await apiLogin(username, password);
      const data = res.data;
      if (isApiSuccess(data)) {
        const sessionData = { username: data.data.username };
        setSession(sessionData);
        set({ session: sessionData, loading: false });
        return true;
      } else {
        set({ loading: false });
        return false;
      }
    } catch {
      set({ loading: false });
      return false;
    }
  },

  logout: async () => {
    try {
      await apiLogout();
    } finally {
      removeSession();
      set({ session: null });
    }
  },

  checkAuth: async () => {
    try {
      const res = await apiCheck();
      const data = res.data;
      if (isApiSuccess(data)) {
        const sessionData = { username: data.data.username };
        setSession(sessionData);
        set({ session: sessionData });
        return true;
      } else {
        removeSession();
        set({ session: null });
        return false;
      }
    } catch {
      removeSession();
      set({ session: null });
      return false;
    }
  },

  loadSession: () => {
    const session = getSession();
    set({ session });
  },

  clearSession: () => {
    removeSession();
    set({ session: null });
  },
}));
