"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";
import { Bell, Compass, Globe2, LogIn } from "lucide-react";
import Script from "next/script";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";
import { request } from "@/lib/api/client";
import { useStayViet } from "./StayVietProvider";
import { authPaths } from "../../lib/routes";
import { ChangePasswordDialog } from "../auth/ChangePasswordDialog";

export function SiteFrame({children}:{children:ReactNode}) {
  const { language, changeLanguage, t, text } = useLanguage();
  const {googleId,setGoogleReady,screen,bookingLogin,navigate,openBookings,session,openNotices,logout,error,notice} = useStayViet();
  const path = usePathname();
  const [changingPassword, setChangingPassword] = useState(false);
  const inBookings = bookingLogin || screen === "bookings" || screen === "booking" || screen === "checkout";
  const [pending, setPending] = useState<{ token: string; total: number }>();
  useEffect(() => {
    if (session?.user.role !== "STAFF") return;
    const controller = new AbortController();
    let timer: number;
    const active = session;
    async function refresh() {
      try {
        const page = await request<{ total: number }>("/api/bookings?status=AWAITING_APPROVAL&size=1",
          active, { signal: controller.signal });
        if (!controller.signal.aborted) setPending({ token: active.token, total: page.total });
      } catch {
        // Retry when the booking service is reachable again.
      }
      if (!controller.signal.aborted) timer = window.setTimeout(refresh, 10_000);
    }
    void refresh();
    return () => { controller.abort(); window.clearTimeout(timer); };
  }, [session]);
  const approvalCount = session?.user.role === "STAFF" && pending?.token === session.token ? pending.total : 0;
  return <>
    {googleId&&<Script src="https://accounts.google.com/gsi/client" strategy="afterInteractive" onReady={()=>setGoogleReady(true)}/>}
    <header className="top"><div className="shell nav">
      <button className="brand" onClick={()=>navigate("home")}><span className="brandmark"><Compass size={23}/></span>StayViet<span className="dot">.</span></button>
      <nav aria-label={t("Điều hướng chính")}>
        <button className={screen==="home"||screen==="results"?"active":""} onClick={()=>navigate("home")}>{t("Khám phá")}</button>
        <button className={inBookings ? "active" : ""} aria-current={inBookings ? "page" : undefined}
          onClick={() => openBookings()}>{t("Đơn đặt phòng")}</button>
        {session&&session.user.role!=="CUSTOMER"&&<button className={path === "/admin" ? "active" : ""}
          aria-current={path === "/admin" ? "page" : undefined} onClick={()=>navigate("admin")}>{t("Vận hành")}</button>}
        {session?.user.role === "ADMIN" && <Link href="/admin/staff"
          aria-current={path === "/admin/staff" ? "page" : undefined}>{t("Nhân viên")}</Link>}
      </nav>
      <div className="navaccount">
        <button className="language-switch" type="button" lang={language === "vi" ? "en" : "vi"}
          title={language === "vi" ? "English" : "Tiếng Việt"} aria-label={language === "vi" ? "Switch to English" : "Chuyển sang tiếng Việt"}
          onClick={() => changeLanguage(language === "vi" ? "en" : "vi")}>
          <Globe2 size={16} aria-hidden="true"/>{language === "vi" ? "EN" : "VI"}
        </button>
        {session ? <>
          <button className="icon" aria-label={t("Thông báo")} onClick={() => openNotices()}><Bell size={19}/></button>
          <button className="text-button" aria-haspopup="dialog" onClick={() => setChangingPassword(true)}>{t("Đổi mật khẩu")}</button>
          <button className="outline" onClick={logout}>{t("Đăng xuất")}</button>
        </> : <button className="outline" onClick={() => navigate("account", authPaths.login)}><LogIn size={17}/> {t("Đăng nhập")}</button>}
      </div>
    </div></header>
    {session && changingPassword && <ChangePasswordDialog session={session} onDismiss={() => setChangingPassword(false)}/>}
    {screen!=="account"&&error&&<div className="shell feedback error" role="alert">{text(error)}</div>}
    {screen!=="account"&&notice&&<div className="shell feedback success" role="status">{text(notice)}</div>}
    {approvalCount > 0 && <div className="shell feedback" role="status">
      <button className="outline" onClick={() => openBookings(0, "AWAITING_APPROVAL")}>
        <Bell size={17} aria-hidden="true"/> {approvalCount} {t("đơn chờ xác nhận")}
      </button>
    </div>}
    <main>{children}</main>
    <footer className="footer"><div className="shell"><span className="brand"><Compass size={20}/> StayViet<span className="dot">.</span></span><span>{t("Đặt phòng khách sạn tại Việt Nam")}</span></div></footer>
  </>;
}
