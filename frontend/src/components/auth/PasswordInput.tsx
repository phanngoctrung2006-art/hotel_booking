"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { Eye, EyeOff } from "lucide-react";
import { useState } from "react";
import styles from "./AccountForm.module.css";

export function PasswordInput({ field, label, value, error, newPassword, onChange, onBlur }: {
  field: "currentPassword" | "password" | "confirmPassword"; label: string; value: string; error?: string;
  newPassword: boolean; onChange: (value: string) => void; onBlur?: () => void;
}) {
  const { t, locale, text } = useLanguage();
  const [visible, setVisible] = useState(false);
  const id = "auth-" + field;
  const hintId = field === "password" && newPassword ? "auth-password-hint" : undefined;
  return <div className={styles.field}>
    <label htmlFor={id}>{label}</label>
    <div className={styles.passwordControl}>
      <input id={id} name={field} type={visible ? "text" : "password"} autoComplete={newPassword ? "new-password" : "current-password"}
        required value={value} onChange={event => onChange(event.target.value)} onBlur={onBlur}
        aria-invalid={!!error} aria-describedby={[hintId, error && id + "-error"].filter(Boolean).join(" ") || undefined} />
      <button type="button" className={styles.reveal} aria-controls={id}
        aria-label={(visible ? t("Ẩn") + " " : t("Hiện") + " ") + label.toLocaleLowerCase(locale)} onClick={() => setVisible(!visible)}>
        {visible ? <EyeOff size={19} aria-hidden="true"/> : <Eye size={19} aria-hidden="true"/>}
      </button>
    </div>
    {hintId && <small id={hintId} className={styles.fieldHint}>{t("Ít nhất 8 ký tự, không vượt quá 72 byte.")}</small>}
    {error && <p id={id + "-error"} className={styles.fieldError}>{text(error)}</p>}
  </div>;
}
