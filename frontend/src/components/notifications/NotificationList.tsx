"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { Bell } from "lucide-react";
import { dateLabel } from "@/lib/format";
import { request } from "@/lib/api/client";
import { useStayViet } from "@/components/layout/StayVietProvider";

export function NotificationList() {
  const { t, text, locale } = useLanguage();
  const { busy, error, notices, session, setNotices, work } = useStayViet();
  return (<section className="shell page-gap"><h1 className="page-title">{t("Thông báo")}</h1><div className="stack">{notices.map(item=><article className={"panel"+(!item.readAt?" unread":"")} key={item.id}>
      <h2>{text(item.title)}</h2><p>{text(item.message)}</p><small>{dateLabel(item.createdAt, locale)}</small>
      {!item.readAt&&<div><button className="outline" disabled={busy} onClick={()=>void work(async()=>{
        const result=await request<{readAt:string}>("/api/notifications/"+encodeURIComponent(item.id)+"/read",session,{method:"PATCH"});
        setNotices(current=>current.map(entry=>entry.id===item.id?{...entry,readAt:result.readAt}:entry));
      })}>{t("Đánh dấu đã đọc")}</button></div>}</article>)}</div>
      {!busy&&!notices.length&&!error&&<div className="empty"><Bell size={30}/><h3>{t("Chưa có thông báo")}</h3></div>}</section>
  );
}
