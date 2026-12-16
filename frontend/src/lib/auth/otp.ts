export type OtpMode = "verify" | "reset";
export type OtpDelivery = { sent: boolean; expiresAt?: string };
export type OtpSession = { email: string; expiresAt: string; resumed?: boolean; recovery?: boolean };

export function saveOtp(mode: OtpMode, email: string, expiresAt: string, resumed = false, recovery = false) {
  sessionStorage.setItem("stayviet-otp-" + mode, JSON.stringify({ email, expiresAt, resumed, recovery }));
}

export function loadOtp(mode: OtpMode): OtpSession | null {
  const value = sessionStorage.getItem("stayviet-otp-" + mode);
  return value ? JSON.parse(value) as OtpSession : null;
}

export function clearOtp(mode: OtpMode) {
  sessionStorage.removeItem("stayviet-otp-" + mode);
}
