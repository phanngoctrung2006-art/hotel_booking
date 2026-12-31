"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import Link from "next/link";
import { useEffect, useRef, useState, type FormEvent } from "react";
import { request, RequestError } from "@/lib/api/client";
import { PASSWORD_MAX_BYTES, validateNewPassword, type AuthErrors } from "@/lib/auth/validation";
import { authPaths } from "@/lib/routes";
import type { Session } from "@/lib/types/stayviet";
import { PasswordInput } from "./PasswordInput";
import styles from "./AccountForm.module.css";

type Props = { session: Session; onDismiss: () => void };
type Field = "currentPassword" | "password" | "confirmPassword";
const initialValues = { currentPassword: "", password: "", confirmPassword: "" };

export function ChangePasswordDialog({ session, onDismiss }: Props) {
  const { t, text } = useLanguage();
  const dialog = useRef<HTMLDialogElement>(null);
  const [values, setValues] = useState(initialValues);
  const [errors, setErrors] = useState<AuthErrors & { currentPassword?: string }>({});
  const [message, setMessage] = useState("");
  const [hasPassword, setHasPassword] = useState<boolean>();
  const [saving, setSaving] = useState(false);
  const [success, setSuccess] = useState(false);

  useEffect(() => {
    const element = dialog.current;
    if (!element?.open) element?.showModal();
    const controller = new AbortController();
    request<boolean>("/api/auth/password", session, { signal: controller.signal })
      .then(value => {
        if (controller.signal.aborted) return;
        setHasPassword(value);
        if (value) window.requestAnimationFrame(() => document.getElementById("auth-currentPassword")?.focus());
      })
      .catch(error => {
        if (!controller.signal.aborted) setMessage(error.message);
      });
    return () => controller.abort();
  }, [session]);

  function update(field: Field, value: string) {
    setValues(previous => ({ ...previous, [field]: value }));
    setErrors(previous => ({ ...previous, [field]: undefined }));
    setMessage("");
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (saving) return;
    const issues: typeof errors = validateNewPassword(values.password, values.confirmPassword);
    if (!values.currentPassword) issues.currentPassword = "Nhập mật khẩu hiện tại.";
    else if (new TextEncoder().encode(values.currentPassword).length > PASSWORD_MAX_BYTES) {
      issues.currentPassword = "Mật khẩu hiện tại không được vượt quá 72 byte.";
    } else if (values.currentPassword === values.password) {
      issues.password = "Mật khẩu mới phải khác mật khẩu hiện tại.";
    }
    setErrors(issues);
    const first = Object.keys(initialValues).find(field => issues[field as Field]);
    if (first) {
      document.getElementById("auth-" + first)?.focus();
      return;
    }
    setSaving(true);
    setMessage("");
    try {
      await request<void>("/api/auth/password", session, { method: "POST", body: JSON.stringify(values) });
      setValues(initialValues);
      setSuccess(true);
    } catch (error) {
      if (error instanceof RequestError && error.details?.[0]?.field) {
        const { field, message } = error.details[0];
        setErrors({ [field!]: message || error.message });
        document.getElementById("auth-" + field)?.focus();
      } else {
        setMessage(error instanceof Error ? error.message : "Vui lòng thử lại.");
      }
    } finally {
      setSaving(false);
    }
  }

  return <dialog ref={dialog} className={styles.verificationDialog} aria-labelledby="change-password-title"
    onClose={onDismiss} onCancel={event => { if (saving) event.preventDefault(); }}>
    <h2 id="change-password-title">{t("Đổi mật khẩu")}</h2>
    {message && <p role="alert" className={styles.formError}>{text(message)}</p>}
    {success ? <p role="status">{t("Đã đổi mật khẩu. Hãy dùng mật khẩu mới cho lần đăng nhập tiếp theo.")}</p>
      : hasPassword === false ? <p>{t("Tài khoản này chưa có mật khẩu.")} <Link href={authPaths.forgot} onClick={onDismiss}>
        {t("Đặt mật khẩu bằng mã OTP qua email")}</Link>.</p>
      : hasPassword ? <form className={styles.form} onSubmit={submit} noValidate>
        <PasswordInput field="currentPassword" label={t("Mật khẩu hiện tại")} value={values.currentPassword}
          error={errors.currentPassword} newPassword={false} onChange={value => update("currentPassword", value)}/>
        <PasswordInput field="password" label={t("Mật khẩu mới")} value={values.password}
          error={errors.password} newPassword onChange={value => update("password", value)}/>
        <PasswordInput field="confirmPassword" label={t("Xác nhận mật khẩu mới")} value={values.confirmPassword}
          error={errors.confirmPassword} newPassword onChange={value => update("confirmPassword", value)}/>
        <div className={styles.dialogActions}>
          <button type="button" className="outline" disabled={saving} onClick={() => dialog.current?.close()}>{t("Hủy")}</button>
          <button type="submit" className="primary" disabled={saving}>{saving ? t("Đang lưu…") : t("Lưu mật khẩu")}</button>
        </div>
      </form> : !message && <p role="status">{t("Đang kiểm tra tài khoản…")}</p>}
    {(success || !hasPassword) && <div className={styles.dialogActions}>
      <button className="outline" type="button" onClick={() => dialog.current?.close()}>{t("Đóng")}</button>
    </div>}
  </dialog>;
}
