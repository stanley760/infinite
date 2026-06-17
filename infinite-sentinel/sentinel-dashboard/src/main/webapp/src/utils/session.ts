const SESSION_KEY = 'session_sentinel_admin';

export interface SessionData {
  username: string;
  nickname?: string;
}

export function getSession(): SessionData | null {
  const raw = localStorage.getItem(SESSION_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

export function setSession(data: SessionData) {
  localStorage.setItem(SESSION_KEY, JSON.stringify(data));
}

export function removeSession() {
  localStorage.removeItem(SESSION_KEY);
}
