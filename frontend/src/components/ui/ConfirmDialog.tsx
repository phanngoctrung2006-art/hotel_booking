"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { useEffect, useId, useRef } from "react";
import styles from "./ConfirmDialog.module.css";

type Props = {
  title: string;
  message: string;
  confirmLabel: string;
  destructive?: boolean;
  disabled?: boolean;
  onDismiss: () => void;
  onConfirm: () => void;
};

export function ConfirmDialog({ title, message, confirmLabel, destructive, disabled, onDismiss, onConfirm }: Props) {
  const { text, t } = useLanguage();
  const dialog = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const messageId = useId();

  useEffect(() => {
    const element = dialog.current;
    if (element && !element.open) element.showModal();
  }, []);

  return <dialog ref={dialog} className={styles.dialog} aria-labelledby={titleId}
    aria-describedby={messageId} onClose={onDismiss}>
    <h2 id={titleId}>{title}</h2>
    <p id={messageId}>{text(message)}</p>
    <div className={styles.actions}>
      <button type="button" className="outline" autoFocus onClick={() => dialog.current?.close()}>{t("Quay lại")}</button>
      <button type="button" className={destructive ? "danger" : "primary"} disabled={disabled} onClick={() => {
        dialog.current?.close();
        onConfirm();
      }}>{confirmLabel}</button>
    </div>
  </dialog>;
}
