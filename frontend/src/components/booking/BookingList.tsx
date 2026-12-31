"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { CalendarDays, ChevronRight } from "lucide-react";
import { bookingFilterStatuses, bookingStatusLabels, bookingStatusText } from "@/lib/booking-status";
import { dateLabel, money } from "@/lib/format";
import { useStayViet } from "@/components/layout/StayVietProvider";
import { Pagination } from "@/components/ui/Pagination";

export function BookingList() {
  const { t, text, locale } = useLanguage();
  const { bookingCount, bookings, busy, error, navigate, openBooking, openBookings, orderPage, orderStatus, session } = useStayViet();
  return (<section className="shell page-gap"><h1 className="page-title">{session?.user.role==="CUSTOMER"?t("Đơn của tôi"):t("Quản lý đơn đặt phòng")}</h1>
      <div className="order-tools"><label>{t("Trạng thái")}<select value={orderStatus} onChange={e=>void openBookings(0,e.target.value)}><option value="">{t("Tất cả")}</option>
        {bookingFilterStatuses.map(key=><option key={key} value={key}>{text(bookingStatusLabels[key])}</option>)}</select></label></div>
      <div className="stack">{bookings.map(item=><button key={item.id} className="booking-row" onClick={()=>void openBooking(item.id)}>
        <span><h3>{item.customerName || t("Đơn #") + item.id}</h3><p>{item.hotelName && item.hotelName + " · "}#{item.id} · {dateLabel(item.checkIn, locale)} – {dateLabel(item.checkOut, locale)}{typeof item.total==="number"?" · "+money(item.total, locale):""}</p></span><span className="status">{text(bookingStatusText(item.status))}</span><ChevronRight size={18}/>
      </button>)}</div><Pagination page={orderPage} total={bookingCount} size={12} disabled={busy} onSelect={page=>void openBookings(page,orderStatus)}/>
      {!busy&&!bookings.length&&!error&&<div className="empty"><CalendarDays size={30}/><h3>{t("Chưa có đơn phù hợp")}</h3>{session?.user.role==="CUSTOMER"&&<button className="outline" onClick={()=>navigate("home")}>{t("Tìm chỗ nghỉ")}</button>}</div>}</section>
  );
}
