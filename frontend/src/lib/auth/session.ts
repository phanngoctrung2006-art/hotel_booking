import type { Session } from "../types/stayviet";

const sessionKey = "stayviet-session";
const expiryNoticeKey = "stayviet-session-expired-notice";
const rejectedListeners = new Set<(token: string) => void>();

export function onSessionRejected(listener: (token: string) => void): () => void {
  rejectedListeners.add(listener);
  return () => { rejectedListeners.delete(listener); };
}

export function signalSessionRejected(token: string): void {
  rejectedListeners.forEach(listener => listener(token));
}

export function rememberExpiryNotice(): void {
  try { sessionStorage.setItem(expiryNoticeKey, "1"); } catch {}
}

export function takeExpiryNotice(): boolean {
  try {
    const present = sessionStorage.getItem(expiryNoticeKey) === "1";
    if (present) sessionStorage.removeItem(expiryNoticeKey);
    return present;
  } catch {
    return false;
  }
}

export function sessionExpiresAt(session: Session): number | null {
  try {
    // For the UI timer only. The server remains authoritative about token validity.
    const claims = session.token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const exp: unknown = JSON.parse(atob(claims)).exp;
    const timestamp = typeof exp === "number" ? exp * 1000 : NaN;
    return Number.isSafeInteger(timestamp) ? timestamp : null;
  } catch {
    return null;
  }
}

export function loadSession(): Session | null {
  try {
    const value = sessionStorage.getItem(sessionKey);
    return value ? JSON.parse(value) as Session : null;
  } catch {
    return null;
  }
}

export function storeSession(session: Session | null) {
  if (session) sessionStorage.setItem(sessionKey, JSON.stringify(session));
  else sessionStorage.removeItem(sessionKey);
}
