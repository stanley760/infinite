import type { AuthLoginResp } from '@/types/api';

const STORAGE_KEY = 'infinite-admin-auth';

export function saveAuth(auth: AuthLoginResp) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(auth));
}

export function getToken(): AuthLoginResp | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as AuthLoginResp;
    return parsed?.accessToken ? parsed : null;
  } catch {
    return null;
  }
}

export function updateTokens(auth: Pick<AuthLoginResp, 'accessToken' | 'refreshToken' | 'expiresTime'>) {
  const current = getToken();
  if (current) {
    saveAuth({ ...current, ...auth });
  }
}

export function clearAuth() {
  localStorage.removeItem(STORAGE_KEY);
}
