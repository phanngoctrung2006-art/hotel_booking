"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { useEffect, useState } from "react";
import { ArrowLeft } from "lucide-react";
import { bookingStatusCode, bookingStatusText } from "@/lib/booking-status";
import { dateLabel, dateOffset, money } from "@/lib/format";
import { request } from "@/lib/api/client";
import type { Booking } from "@/lib/types/stayviet";
import { useStayViet } from "@/components/layout/StayVietProvider";
import { ConfirmDialog } from "@/components/ui/ConfirmDialog";

export function BookingDetail() {
  const { t, text, locale } = useLanguage();
  const { booking, busy, openBookings, session, setBooking, viewDocument, work } = useStayViet();
  const [now, setNow] = useState(0);
  const [confirmation, setConfirmation] = useState<{ id: number; action: "approve" | "cancel" }>();
  const deadline = booking?.approvalDeadlineAt;
  useEffect(() => {
    if (!deadline) return;
    const tick = () => setNow(Date.now());
    tick();
    const timer = window.setInterval(tick, 1000);
    return () => window.clearInterval(timer);
  }, [deadline]);
  if (!booking) return <section className="shell page-gap"><p>{t("Chưa có thông tin để hiển thị.")}</p></section>;
  const status = bookingStatusCode(booking.status);
  const seconds = deadline ? Math.max(0, Math.ceil((Date.parse(deadline) - now) / 1000)) : 0;
  const holdTime = Math.floor(seconds / 60) + ":" + String(seconds % 60).padStart(2, "0");
  const bookingPath = "/bookings/" + booking.id;
  const canApprove = session?.user.role === "STAFF" && status === "AWAITING_APPROVAL" && now > 0 && seconds > 0;
  const canCancel = session?.user.role === "CUSTOMER" && booking.canCancel;
  const canConfirm = confirmation?.action === "approve" ? canApprove : canCancel;
  const isCurrentBooking = () => window.location.pathname === bookingPath;
  function patchBooking(action: string, data?: object) {
    if (!session || !isCurrentBooking()) return;
    void work(async () => setBooking(await request<Booking>("/api" + bookingPath + "/" + action, session, {
      method: "PATCH", body: data === undefined ? undefined : JSON.stringify(data),
    })));
  }
  return (<section className="shell page-gap"><button className="back" onClick={()=>void openBookings()}><ArrowLeft size={17}/> {t("Danh sách đơn")}</button>
      <div className="section-head"><h1 className="page-title">{t("Đơn #")}{booking.id}</h1><span className="status">{text(bookingStatusText(booking.status))}</span></div>
      <div className="panel booking-detail"><h2>{booking.hotelName||t("Thông tin lưu trú")}</h2><p>{dateLabel(booking.checkIn, locale)} – {dateLabel(booking.checkOut, locale)}</p>
      {booking.customerName && <p>{t("Người đặt:")} <strong>{booking.customerName}</strong></p>}
      {status === "AWAITING_APPROVAL" && now > 0 && <p>{seconds > 0 ? t("Thời gian giữ phòng còn") + " " + holdTime : t("Đã hết thời gian giữ phòng.")}</p>}
      {booking.failure&&<p role="alert">{text(booking.failure.message)}</p>}
      {booking.cancelDeadlineAt&&<p>{t("Hạn hủy:")} <strong>{new Date(booking.cancelDeadlineAt).toLocaleString(locale,{timeZone:"Asia/Ho_Chi_Minh"})}</strong></p>}
      {booking.allocation?.rooms.map(room=>{
        const stay=booking.stays?.find(item=>item.room_id===room.roomId);
        return <div className="booking-line" key={room.slotId}><strong>{room.type} {t("· Phòng")} {room.number}</strong><span>{money(room.subtotal, locale)}</span>
        {session?.user.role==="STAFF"&&(status==="CONFIRMED"||status==="CHECKED_IN")&&!stay?.actual_check_out&&
          <button className="outline" disabled={busy} onClick={()=>patchBooking("stay",{roomId:String(room.roomId),action:stay?.actual_check_in?"check-out":"check-in"})}>{stay?.actual_check_in?"Check-out":"Check-in"}</button>}</div>;
      })}
      {booking.request?.slots.map((slot,index)=><div className="booking-line" key={slot.slotId}><strong>{t("Người lưu trú phòng")} {index+1}</strong><div>{slot.guests.map(guest=><div key={guest.documentId}>{guest.name}{session?.user.role!=="ADMIN"&&<button className="text-button" type="button" onClick={()=>{if(isCurrentBooking()) void viewDocument(guest.documentId);}}>{t("Xem ảnh giấy tờ")}</button>}</div>)}</div></div>)}
      {typeof booking.total==="number"&&<div className="booking-line"><strong>{t("Tổng giá lưu trú")}</strong><strong>{money(booking.total, locale)}</strong></div>}
      {!!booking.history?.length&&<details><summary>{t("Lịch sử trạng thái")}</summary><ol className="booking-history">{booking.history.map((item,index)=>
        <li key={item.occurredAt+"-"+index}><strong>{text(bookingStatusText(item.status))}</strong> · {new Date(item.occurredAt).toLocaleString(locale,{timeZone:"Asia/Ho_Chi_Minh"})}</li>)}</ol></details>}
      {canApprove && <button type="button" className="primary" disabled={busy}
        onClick={() => setConfirmation({ id: booking.id, action: "approve" })}>{t("Xác nhận đơn")}</button>}
      {canCancel && <button type="button" className="danger" disabled={busy}
        onClick={() => setConfirmation({ id: booking.id, action: "cancel" })}>{t("Hủy đơn")}</button>}
      {confirmation?.id === booking.id && <ConfirmDialog
        title={confirmation.action === "approve" ? t("Xác nhận đơn đặt phòng") : t("Hủy đơn đặt phòng")}
        message={!canConfirm ? t("Đơn hiện không còn đủ điều kiện cho thao tác này.") :
          confirmation.action === "approve" ? t("Bạn đã kiểm tra giấy tờ của tất cả người lưu trú?") : t("Bạn muốn hủy toàn bộ đơn này?")}
        confirmLabel={confirmation.action === "approve" ? t("Xác nhận đơn") : t("Hủy đơn")}
        destructive={confirmation.action === "cancel"} disabled={busy || !canConfirm}
        onDismiss={() => setConfirmation(undefined)}
        onConfirm={() => { if (canConfirm && !busy) patchBooking(confirmation.action); }}
      />}
      {session?.user.role==="CUSTOMER"&&status==="CONFIRMED"&&<details>
        <summary>{t("Đổi ngày lưu trú")}</summary>
        <form className="date-change" onSubmit={e=>{e.preventDefault();const values=Object.fromEntries(new FormData(e.currentTarget));patchBooking("dates",values);}}>
          <label>{t("Ngày nhận phòng mới")}<input type="date" name="checkIn" required defaultValue={booking.checkIn} min={dateOffset(0)}/></label>
          <label>{t("Ngày trả phòng mới")}<input type="date" name="checkOut" required defaultValue={booking.checkOut} min={dateOffset(1)}/></label>
          <button className="outline" disabled={busy}>{t("Yêu cầu đổi ngày")}</button>
        </form>
      </details>}
      </div>
    </section>
  );
}
