"use client";

import { ArrowLeft, ArrowRight, Compass, Eye, EyeOff, MapPin, ShieldCheck } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { clearOtp, loadOtp, saveOtp, type OtpDelivery, type OtpSession } from "@/lib/auth/otp";
import { useEffect, useRef, useState, type FormEvent, type InputHTMLAttributes } from "react";
import { useStayViet } from "@/components/layout/StayVietProvider";
import { request, RequestError } from "@/lib/api/client";
import { authFields, authPayload, passwordStrength, validateAuth, validatesNewPassword,
  type AuthErrors, type AuthField, type AuthMode, type AuthValues } from "@/lib/auth/validation";
import { authPaths } from "@/lib/routes";
import styles from "./AccountForm.module.css";

const content: Record<AuthMode, { step: string; heading: string; description: string; submit: string }> = {
  login: { step: "Chào mừng trở lại", heading: "Đăng nhập", description: "Xem lại đặt phòng và lên kế hoạch cho chuyến đi tiếp theo.", submit: "Đăng nhập" },
  register: { step: "Bắt đầu hành trình", heading: "Tạo tài khoản", description: "Tạo tài khoản để đặt phòng và quản lý kỳ nghỉ ở một nơi.", submit: "Tạo tài khoản" },
  verify: { step: "Một bước nữa thôi", heading: "Xác minh email", description: "Kiểm tra hộp thư của bạn, kể cả thư rác, rồi nhập mã 6 chữ số.", submit: "Xác minh email" },
  forgot: { step: "Khôi phục tài khoản", heading: "Quên mật khẩu?", description: "Nhập email đã đăng ký để yêu cầu mã đặt lại mật khẩu.", submit: "Gửi mã OTP" },
  reset: { step: "Khôi phục tài khoản", heading: "Đặt lại mật khẩu", description: "Nhập mã trong email và chọn mật khẩu mới cho tài khoản.", submit: "Đặt lại mật khẩu" },
};

const strengthLabels = { weak: "Yếu", normal: "Bình thường", strong: "Mạnh" };

function fieldId(field: AuthField) { return "auth-" + field; }

function focusField(errors: AuthErrors) {
  const first = authFields.find(key => errors[key]);
  if (first) window.requestAnimationFrame(() => document.getElementById(fieldId(first))?.focus());
}

function AuthInput({ field, label, error, hintId, ...props }: InputHTMLAttributes<HTMLInputElement> & {
  field: AuthField; label: string; error?: string; hintId?: string;
}) {
  const id = fieldId(field);
  return <div className={styles.field}>
    <label htmlFor={id}>{label}</label>
    <input {...props} id={id} name={field} aria-invalid={!!error}
      aria-describedby={[hintId, error && id + "-error"].filter(Boolean).join(" ") || undefined} />
    {error && <p id={id + "-error"} className={styles.fieldError}>{error}</p>}
  </div>;
}

function PasswordInput({ field, label, value, error, newPassword, onChange, onBlur }: {
  field: "password" | "confirmPassword"; label: string; value: string; error?: string;
  newPassword: boolean; onChange: (value: string) => void; onBlur: () => void;
}) {
  const [visible, setVisible] = useState(false);
  const id = fieldId(field);
  const hintId = field === "password" && newPassword ? "auth-password-hint" : undefined;
  return <div className={styles.field}>
    <label htmlFor={id}>{label}</label>
    <div className={styles.passwordControl}>
      <input id={id} name={field} type={visible ? "text" : "password"} autoComplete={newPassword ? "new-password" : "current-password"}
        required value={value} onChange={event => onChange(event.target.value)} onBlur={onBlur}
        aria-invalid={!!error} aria-describedby={[hintId, error && id + "-error"].filter(Boolean).join(" ") || undefined} />
      <button type="button" className={styles.reveal} aria-controls={id}
        aria-label={(visible ? "Ẩn " : "Hiện ") + label.toLocaleLowerCase("vi-VN")} onClick={() => setVisible(!visible)}>
        {visible ? <EyeOff size={19} aria-hidden="true"/> : <Eye size={19} aria-hidden="true"/>}
      </button>
    </div>
    {hintId && <small id={hintId} className={styles.fieldHint}>Ít nhất 8 ký tự, không vượt quá 72 byte.</small>}
    {error && <p id={id + "-error"} className={styles.fieldError}>{error}</p>}
  </div>;
}

function Strength({ password }: { password: string }) {
  const strength = password ? passwordStrength(password) : undefined;
  const filled = strength === "strong" ? 3 : strength === "normal" ? 2 : strength === "weak" ? 1 : 0;
  return <div className={styles.strength} data-password-strength={strength ?? "empty"}>
    <div className={styles.strengthCaption}>
      <span>Độ mạnh mật khẩu</span>
      <strong aria-live="polite">{strength ? strengthLabels[strength] : "Chưa nhập"}</strong>
    </div>
    <div className={styles.strengthBars} aria-hidden="true">
      {[0, 1, 2].map(bar => <span key={bar} data-active={bar < filled}/>)}
    </div>
    <details className={styles.strengthHelp}>
      <summary>Cách tính độ mạnh</summary>
      <p><strong>Yếu:</strong> dưới 8 ký tự hoặc có ít hơn 2 nhóm. <strong>Bình thường:</strong> từ 8 ký tự và có ít nhất 2 nhóm, chưa đạt mức mạnh. <strong>Mạnh:</strong> từ 12 ký tự và có ít nhất 3 nhóm.</p>
      <p>Nhóm gồm chữ thường, chữ hoa, chữ số và ký hiệu. Đây là gợi ý, không phải yêu cầu bắt buộc hay bảo đảm an toàn.</p>
    </details>
  </div>;
}

function AccountScreen({ mode }: { mode: AuthMode }) {
  const { account, busy, email, error, googleId, googleMount, notice, setEmail, setError, setNotice } = useStayViet();
  const [fields, setFields] = useState<Omit<AuthValues, "email">>({ name: "", code: "", password: "", confirmPassword: "" });
  const [touched, setTouched] = useState<Partial<Record<AuthField, boolean>>>({});
  const [submitted, setSubmitted] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [serverErrors, setServerErrors] = useState<AuthErrors>({});
  const [formError, setFormError] = useState("");
  const activeRequest = useRef<AbortController>(null);
  useEffect(() => () => activeRequest.current?.abort(), []);

  const router = useRouter();
  const otpMode = mode === "verify" || mode === "reset" ? mode : null;
  const [otp, setOtp] = useState<OtpSession | null>(null);
  const [now, setNow] = useState(0);
  const [resume, setResume] = useState<{ email: string; message: string } | null>(null);
  const dialog = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    if (!otpMode) return;
    const saved = loadOtp(otpMode);
    if (saved) {
      setOtp(saved);
      setEmail(saved.email);
    }
    setNow(Date.now());
    const timer = window.setInterval(() => setNow(Date.now()), 1000);
    return () => window.clearInterval(timer);
    // The OTP state is loaded when entering this screen.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [otpMode]);
  useEffect(() => {
    if (resume) dialog.current?.showModal();
  }, [resume]);

  const activeOtp = otp?.email === email.trim() ? otp : null;
  const recovery = mode === "verify" && !!activeOtp?.recovery;
  const resumed = mode === "verify" && !!activeOtp?.resumed && !recovery;
  const remaining = activeOtp ? Math.max(0, Math.ceil((Date.parse(activeOtp.expiresAt) - now) / 1000)) : 0;
  const displayTime = Math.floor(remaining / 60) + ":" + String(remaining % 60).padStart(2, "0");

  async function requestOtp(targetEmail: string, resuming: boolean) {
    if (activeRequest.current || busy) return;
    const targetMode = otpMode ?? "verify";
    const controller = new AbortController();
    activeRequest.current = controller;
    setSubmitting(true);
    setFormError("");
    setServerErrors({});
    try {
      const response = await request<OtpDelivery>("/api/auth/" + targetMode + (resuming ? "/resume" : "/resend"), null, {
        method: "POST", body: JSON.stringify({ email: targetEmail }), signal: controller.signal,
      });
      if (controller.signal.aborted) return;
      if (response.expiresAt) {
        const next = { email: targetEmail, expiresAt: response.expiresAt,
          resumed: resuming || !!activeOtp?.resumed, recovery: recovery || (resuming && mode === "forgot") };
        saveOtp(targetMode, next.email, next.expiresAt, next.resumed, next.recovery);
        setOtp(next);
        setNow(Date.now());
      }
      setFields(previous => ({ ...previous, code: "" }));
      if (resuming) {
        setEmail(targetEmail);
        dialog.current?.close();
        setResume(null);
        router.replace(authPaths.verify);
      }
    } catch (failure) {
      if (!controller.signal.aborted)
        setFormError(failure instanceof Error ? failure.message : "Chưa thể gửi mã. Vui lòng thử lại.");
    } finally {
      activeRequest.current = null;
      if (!controller.signal.aborted) setSubmitting(false);
    }
  }

  const page = content[mode];
  const newPassword = validatesNewPassword(mode) || resumed;
  const values = { ...fields, email };
  const errors = validateAuth(mode, values, resumed);
  function visibleError(field: AuthField) {
    return serverErrors[field] || ((submitted || touched[field]) ? errors[field] : undefined);
  }
  function touch(field: AuthField) {
    setTouched(previous => ({ ...previous, [field]: true }));
  }
  function change(field: AuthField, value: string) {
    if (field === "email") {
      if (otpMode && otp) {
        clearOtp(otpMode);
        setOtp(null);
      }
      setEmail(value);
    }
    else setFields(previous => ({ ...previous, [field]: value }));
    setServerErrors(previous => ({
      ...previous, [field]: undefined, ...(field === "password" ? { confirmPassword: undefined } : {}),
    }));
    if (formError) setFormError("");
    if (error) setError("");
  }
  function clearMessages() {
    setError("");
    setNotice("");
  }
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (activeRequest.current || busy) return;
    setSubmitted(true);
    setServerErrors({});
    setFormError("");
    clearMessages();
    if (Object.keys(errors).length) {
      focusField(errors);
      return;
    }
    const controller = new AbortController();
    activeRequest.current = controller;
    setSubmitting(true);
    try {
      if (recovery) {
        const result = await request<OtpDelivery>("/api/auth/verify/recovery", null, {
          method: "POST", body: JSON.stringify({ email: email.trim(), code: fields.code }), signal: controller.signal,
        });
        if (controller.signal.aborted || !result.expiresAt) return;
        clearOtp("verify");
        saveOtp("reset", email.trim(), result.expiresAt);
        setNotice("Email đã được xác thực. Kiểm tra hộp thư để lấy mã đặt lại mật khẩu.");
        router.replace(authPaths.reset);
      } else {
        await account(mode, authPayload(mode, values, resumed), controller.signal);
      }
    } catch (failure) {
      if (controller.signal.aborted) return;
      const matched: AuthErrors = {};
      const message = failure instanceof Error ? failure.message : "Chưa thể xử lý yêu cầu. Vui lòng thử lại.";
      if (failure instanceof RequestError) {
        if (["login", "register", "forgot"].includes(mode) && failure.code === "EMAIL_NOT_VERIFIED") {
          setResume({ email: values.email.trim(), message });
          return;
        }
        for (const detail of failure.details ?? []) {
          const field = authFields.find(key => key === detail.field);
          if (field && detail.message && !matched[field]) matched[field] = detail.message;
        }
        if (!Object.keys(matched).length) {
          if ((mode === "verify" || mode === "reset") && ["OTP_INVALID", "OTP_EXPIRED"].includes(failure.code ?? "")) matched.code = message;
          if (mode === "register" && ["ACCOUNT_EXISTS", "ACCOUNT_ALREADY_REGISTERED"].includes(failure.code ?? "")) matched.email = message;
        }
      }
      if (Object.keys(matched).length) {
        setServerErrors(matched);
        focusField(matched);
      } else setFormError(message);
    } finally {
      activeRequest.current = null;
      if (!controller.signal.aborted) setSubmitting(false);
    }
  }

  return <section className="shell" aria-labelledby="auth-heading">
    <dialog ref={dialog} className={styles.verificationDialog} aria-labelledby="resume-verification"
      onClose={() => setResume(null)} onCancel={event => { if (submitting) event.preventDefault(); }}>
      {resume && <>
        <h2 id="resume-verification">Tiếp tục xác thực email?</h2>
        <p>{resume.message}</p>
        {formError && <p role="alert" className={styles.formError}>{formError}</p>}
        <div className={styles.dialogActions}>
          <button type="button" className="outline" disabled={submitting} onClick={() => dialog.current?.close()}>Để sau</button>
          <button type="button" className="primary" disabled={submitting}
            onClick={() => void requestOtp(resume.email, true)}>
            {submitting ? "Đang yêu cầu mã…" : "Tiếp tục xác thực"}
          </button>
        </div>
      </>}
    </dialog>
    <div className={styles.layout}>
      <aside className={styles.travel} aria-label="Khám phá cùng StayViet">
        <div className={styles.travelMark}><Compass size={17} aria-hidden="true"/> StayViet <span>•</span> VIỆT NAM</div>
        <div className={styles.travelCopy}>
          <span className={styles.travelEyebrow}>KHỞI HÀNH THEO CÁCH CỦA BẠN</span>
          <p>Đi xa một chút.<br/>Ở lại thật thoải mái.</p>
          <span>Chọn một nơi dừng chân cho chuyến đi của bạn.</span>
        </div>
        <div className={styles.travelFooter}><MapPin size={16} aria-hidden="true"/> Những kỳ nghỉ tại Việt Nam</div>
      </aside>
      <div className={styles.content}>
        <Link href="/" className={styles.back} onClick={clearMessages}><ArrowLeft size={16} aria-hidden="true"/> Về trang chủ</Link>
        <div className={styles.intro}>
          <span className={styles.eyebrow}>{page.step}</span>
          <h1 id="auth-heading">{page.heading}</h1>
          <p>{page.description}</p>
        </div>

        {notice && <p className={styles.notice} role="status">{notice}</p>}
        {!resume && (formError || error) && <p className={styles.formError} role="alert">{formError || error}</p>}
        <form className={styles.form} data-auth-mode={mode} noValidate onSubmit={submit} aria-busy={submitting}>
          {mode === "register" && <AuthInput field="name" label="Họ và tên" autoComplete="name" maxLength={120} required
            value={fields.name} error={visibleError("name")} onChange={event => change("name", event.target.value)} onBlur={() => touch("name")} />}
          <AuthInput field="email" label="Email" type="email" autoComplete={mode === "login" ? "username" : "email"} autoCapitalize="none"
            spellCheck={false} required maxLength={254} placeholder="ban@example.com" value={email} error={visibleError("email")}
            readOnly={!!activeOtp} onChange={event => change("email", event.target.value)} onBlur={() => touch("email")} />
          {(mode === "verify" || mode === "reset") && <AuthInput field="code" label="Mã OTP" inputMode="numeric" autoComplete="one-time-code"
            placeholder="6 chữ số" required value={fields.code} error={visibleError("code")}
            onChange={event => change("code", event.target.value)} onBlur={() => touch("code")} />}
          {otpMode && <div className={styles.otpActions}>
            {activeOtp && <span>{remaining > 0 ? "Mã hết hạn sau " + displayTime : "Mã đã hết hạn."}</span>}
            <button type="button" className="outline" disabled={submitting || busy || remaining > 0 || !!errors.email}
              onClick={() => void requestOtp(email.trim(), mode === "verify" && !activeOtp)}>Gửi lại OTP</button>
          </div>}
          {(mode === "login" || newPassword) && <PasswordInput field="password" label={(mode === "reset" || resumed) ? "Mật khẩu mới" : "Mật khẩu"} newPassword={newPassword}
            value={fields.password} error={visibleError("password")} onChange={value => change("password", value)} onBlur={() => touch("password")} />}
          {newPassword && <>
            <Strength password={fields.password}/>
            <PasswordInput field="confirmPassword" label="Xác nhận mật khẩu" newPassword
              value={fields.confirmPassword} error={visibleError("confirmPassword")}
              onChange={value => change("confirmPassword", value)} onBlur={() => touch("confirmPassword")} />
          </>}
          {mode === "login" && <Link className={styles.forgot} href={authPaths.forgot} onClick={clearMessages}>Quên mật khẩu?</Link>}
          <button type="submit" className={"primary " + styles.submit} disabled={submitting || busy || (!!activeOtp && remaining === 0)}>
            {submitting ? "Đang xử lý…" : page.submit}
            {!submitting && <ArrowRight size={18} aria-hidden="true"/>}
          </button>
        </form>

        {mode === "login" && googleId && <div className={styles.google}>
          <div className={styles.divider}><span>Hoặc tiếp tục với</span></div>
          <div ref={googleMount}/>
        </div>}
        <p className={styles.switchMode}>
          {mode === "login" ? <>Chưa có tài khoản? <Link href={authPaths.register} onClick={clearMessages}>Tạo tài khoản</Link></>
            : mode === "register" ? <>Đã có tài khoản? <Link href={authPaths.login} onClick={clearMessages}>Đăng nhập</Link></>
            : mode === "reset" ? <>Chưa có mã? <Link href={authPaths.forgot} onClick={clearMessages}>Yêu cầu mã mới</Link></>
            : <Link href={authPaths.login} onClick={clearMessages}>Quay lại đăng nhập</Link>}
        </p>
        {mode === "reset" && <Link className={styles.resetBack} href={authPaths.login} onClick={clearMessages}>Quay lại đăng nhập</Link>}
        <div className={styles.note}><ShieldCheck size={16} aria-hidden="true"/><span>Không chia sẻ mật khẩu hoặc mã OTP với người khác.</span></div>
      </div>
    </div>
  </section>;
}

export function AccountForm() {
  const { mode } = useStayViet();
  const authMode = Object.hasOwn(content, mode) ? mode as AuthMode : "login";
  return <AccountScreen key={authMode} mode={authMode}/>;
}
