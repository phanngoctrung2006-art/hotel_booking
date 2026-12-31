export type AuthMode = "login" | "register" | "verify" | "forgot" | "reset";
export type AuthValues = { email: string; name: string; password: string; confirmPassword: string; code: string };
export type AuthField = keyof AuthValues;
export type AuthErrors = Partial<Record<AuthField, string>>;
export type AuthPayload = Pick<AuthValues, "email"> & Partial<Omit<AuthValues, "email">>;

export const authFields: AuthField[] = ["name", "email", "code", "password", "confirmPassword"];
export const PASSWORD_MIN = 8;
export const PASSWORD_MAX_BYTES = 72;
export type PasswordStrength = "weak" | "normal" | "strong";

export function passwordStrength(password: string): PasswordStrength {
  const length = Array.from(password).length;
  const groups = [/\p{Ll}/u, /\p{Lu}/u, /\p{Nd}/u, /[\p{P}\p{S}]/u]
    .filter(group => group.test(password)).length;
  if (length < PASSWORD_MIN || groups < 2) return "weak";
  if (length >= 12 && groups >= 3) return "strong";
  return "normal";
}

export function validatesNewPassword(mode: AuthMode) {
  return mode === "register" || mode === "reset";
}

export function validateNewPassword(password: string, confirmPassword: string): AuthErrors {
  const errors: AuthErrors = {};
  if (!password) errors.password = "Vui lòng nhập mật khẩu.";
  else if (Array.from(password).length < PASSWORD_MIN) errors.password = "Mật khẩu cần ít nhất 8 ký tự.";
  else if (new TextEncoder().encode(password).length > PASSWORD_MAX_BYTES) {
    errors.password = "Mật khẩu vượt giới hạn 72 byte. Hãy rút ngắn mật khẩu.";
  }
  if (!confirmPassword) errors.confirmPassword = "Vui lòng nhập lại mật khẩu.";
  else if (confirmPassword !== password) errors.confirmPassword = "Mật khẩu xác nhận không khớp.";
  return errors;
}

export function validateAuth(mode: AuthMode, fields: AuthValues, resumed = false): AuthErrors {
  const errors: AuthErrors = {};
  const email = fields.email.trim();
  if (mode === "register") {
    if (!fields.name.trim()) errors.name = "Vui lòng nhập họ và tên.";
    else if (fields.name.length > 120) errors.name = "Họ và tên không được dài quá 120 ký tự.";
  }
  if (!email) errors.email = "Vui lòng nhập email.";
  else if (email.length > 254 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errors.email = "Nhập email có ký tự @ và tên miền, ví dụ: ban@example.com.";
  }
  if (mode === "verify" || mode === "reset") {
    if (!fields.code) errors.code = "Vui lòng nhập mã OTP.";
    else if (!/^[0-9]{6}$/.test(fields.code)) errors.code = "Mã OTP phải có đúng 6 chữ số.";
  }
  if (mode === "login" && !fields.password) errors.password = "Vui lòng nhập mật khẩu.";
  if (validatesNewPassword(mode) || resumed) {
    Object.assign(errors, validateNewPassword(fields.password, fields.confirmPassword));
  }
  return errors;
}

export function authPayload(mode: AuthMode, fields: AuthValues, resumed = false): AuthPayload {
  const email = fields.email.trim();
  const { password, confirmPassword, code } = fields;
  switch (mode) {
    case "register": return { email, name: fields.name.trim(), password, confirmPassword };
    case "login": return { email, password };
    case "verify": return resumed ? { email, code, password, confirmPassword } : { email, code };
    case "forgot": return { email };
    case "reset": return { email, code, password, confirmPassword };
  }
}
