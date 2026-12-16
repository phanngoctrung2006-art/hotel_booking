import { signalSessionRejected } from "../auth/session";
import type { Session } from "../types/stayviet";

export class RequestError extends Error {
  constructor(message: string, readonly details?: { name?: string; available?: number; requested?: number; field?: string; message?: string }[],
    readonly httpStatus?: number, readonly code?: string, readonly sessionRejected = false) { super(message); }
}
export async function request<T>(path: string, session?: Session | null, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (session) headers.set("Authorization", "Bearer " + session.token);
  if (init.body && !(init.body instanceof FormData)) headers.set("Content-Type", "application/json");
  let response: Response;
  try { response = await fetch(path, { ...init, headers, cache: "no-store" }); }
  catch { throw new Error("Chưa kết nối được tới hệ thống. Vui lòng thử lại."); }
  const isJson = response.headers.get("content-type")?.includes("application/json");
  if (!response.ok) {
    const sessionRejected = !!session && response.status === 401;
    if (sessionRejected && !init.signal?.aborted) signalSessionRejected(session.token);
    const body = isJson ? await response.json().catch(() => ({})) : {};
    if (typeof body?.status === "string") return body as T;
    throw new RequestError(body?.message || "Hệ thống chưa xử lý được yêu cầu.", Array.isArray(body?.details) ? body.details : undefined,
      response.status, typeof body?.code === "string" ? body.code : undefined, sessionRejected);
  }
  if (response.status === 204 || !isJson) return undefined as T;
  return response.json();
}
