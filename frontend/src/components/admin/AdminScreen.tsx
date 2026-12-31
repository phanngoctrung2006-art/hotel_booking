"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { useState } from "react";
import { request } from "@/lib/api/client";
import { useStayViet } from "@/components/layout/StayVietProvider";
import { ManageRooms } from "@/components/admin/ManageRooms";

export function AdminScreen() {
  const { t } = useLanguage();
  const { busy, openBookings, session, setNotice, work } = useStayViet();
  const [hotelRevision, setHotelRevision] = useState(0);
  if (!session) return <section className="shell page-gap"><p>{t("Chưa có thông tin để hiển thị.")}</p></section>;
  return (<section className="shell page-gap">
      <h1 className="page-title">{session.user.role==="ADMIN"?t("Quản trị hệ thống"):t("Vận hành khách sạn")}</h1>
      <button className="outline" onClick={()=>void openBookings()}>{t("Quản lý đơn")}</button>
      {session.user.role==="ADMIN"&&<div className="admin-grid">
      <form className="panel" onSubmit={e=>{e.preventDefault();const data=Object.fromEntries(new FormData(e.currentTarget));void work(async()=>{await request("/api/rooms/admin/hotels",session,{method:"POST",body:JSON.stringify(data)});setHotelRevision(value=>value+1);setNotice("Đã tạo khách sạn.");});}}>
        <h2>{t("Tạo khách sạn")}</h2><label>{t("Tên")}<input name="name" required maxLength={160}/></label><label>{t("Tỉnh/thành phố")}<input name="city" required maxLength={100}/></label><label>{t("Địa chỉ")}<input name="address" maxLength={255}/></label><label>{t("Mô tả")}<textarea name="description"/></label><label>{t("URL ảnh")}<input name="imageUrl"/></label><button className="primary" disabled={busy}>{t("Tạo khách sạn")}</button>
      </form>
</div>}
      <ManageRooms session={session} busy={busy} onAction={work} hotelRevision={hotelRevision}/>
    </section>
  );
}
