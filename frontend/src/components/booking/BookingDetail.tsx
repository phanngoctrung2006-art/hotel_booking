"use client";

import { useEffect, useState } from "react";
import { ArrowLeft } from "lucide-react";
import { bookingStatusCode, bookingStatusText } from "@/lib/booking-status";
import { dateLabel, dateOffset, money } from "@/lib/format";
import { request } from "@/lib/api/client";
import type { Booking } from "@/lib/types/stayviet";
import { useStayViet } from "@/components/layout/StayVietProvider";
import { ConfirmDialog } from "@/components/ui/ConfirmDialog";

export function BookingDetail() {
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
  if (!booking) return <section className="shell page-gap"><p>Chưa có thông tin để hiển thị.</p></section>;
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
  return (<section className="shell page-gap"><button className="back" onClick={()=>void openBookings()}><ArrowLeft size={17}/> Danh sách đơn</button>
      <div className="section-head"><h1 className="page-title">Đơn #{booking.id}</h1><span className="status">{bookingStatusText(booking.status)}</span></div>
      <div className="panel booking-detail"><h2>{booking.hotelName||"Thông tin lưu trú"}</h2><p>{dateLabel(booking.checkIn)} – {dateLabel(booking.checkOut)}</p>
      {booking.customerName && <p>Người đặt: <strong>{booking.customerName}</strong></p>}
      {status === "AWAITING_APPROVAL" && now > 0 && <p>{seconds > 0 ? "Thời gian giữ phòng còn " + holdTime : "Đã hết thời gian giữ phòng."}</p>}
      {booking.failure&&<p role="alert">{booking.failure.message}</p>}
      {booking.cancelDeadlineAt&&<p>Hạn hủy: <strong>{new Date(booking.cancelDeadlineAt).toLocaleString("vi-VN",{timeZone:"Asia/Ho_Chi_Minh"})}</strong></p>}
      {booking.allocation?.rooms.map(room=>{
        const stay=booking.stays?.find(item=>item.room_id===room.roomId);
        return <div className="booking-line" key={room.slotId}><strong>{room.type} · Phòng {room.number}</strong><span>{money(room.subtotal)}</span>
        {session?.user.role==="STAFF"&&(status==="CONFIRMED"||status==="CHECKED_IN")&&!stay?.actual_check_out&&
          <button className="outline" disabled={busy} onClick={()=>patchBooking("stay",{roomId:String(room.roomId),action:stay?.actual_check_in?"check-out":"check-in"})}>{stay?.actual_check_in?"Check-out":"Check-in"}</button>}</div>;
      })}
      {booking.request?.slots.map((slot,index)=><div className="booking-line" key={slot.slotId}><strong>Người lưu trú phòng {index+1}</strong><div>{slot.guests.map(guest=><div key={guest.documentId}>{guest.name}{session?.user.role!=="ADMIN"&&<button className="text-button" type="button" onClick={()=>{if(isCurrentBooking()) void viewDocument(guest.documentId);}}>Xem ảnh giấy tờ</button>}</div>)}</div></div>)}
      {typeof booking.total==="number"&&<div className="booking-line"><strong>Tổng giá lưu trú</strong><strong>{money(booking.total)}</strong></div>}
      {!!booking.history?.length&&<details><summary>Lịch sử trạng thái</summary><ol className="booking-history">{booking.history.map((item,index)=>
        <li key={item.occurredAt+"-"+index}><strong>{bookingStatusText(item.status)}</strong> · {new Date(item.occurredAt).toLocaleString("vi-VN",{timeZone:"Asia/Ho_Chi_Minh"})}</li>)}</ol></details>}
      {canApprove && <button type="button" className="primary" disabled={busy}
        onClick={() => setConfirmation({ id: booking.id, action: "approve" })}>Xác nhận đơn</button>}
      {canCancel && <button type="button" className="danger" disabled={busy}
        onClick={() => setConfirmation({ id: booking.id, action: "cancel" })}>Hủy đơn</button>}
      {confirmation?.id === booking.id && <ConfirmDialog
        title={confirmation.action === "approve" ? "Xác nhận đơn đặt phòng" : "Hủy đơn đặt phòng"}
        message={!canConfirm ? "Đơn hiện không còn đủ điều kiện cho thao tác này." :
          confirmation.action === "approve" ? "Bạn đã kiểm tra giấy tờ của tất cả người lưu trú?" : "Bạn muốn hủy toàn bộ đơn này?"}
        confirmLabel={confirmation.action === "approve" ? "Xác nhận đơn" : "Hủy đơn"}
        destructive={confirmation.action === "cancel"} disabled={busy || !canConfirm}
        onDismiss={() => setConfirmation(undefined)}
        onConfirm={() => { if (canConfirm && !busy) patchBooking(confirmation.action); }}
      />}
      {session?.user.role==="CUSTOMER"&&status==="CONFIRMED"&&<details>
        <summary>Đổi ngày lưu trú</summary>
        <form className="date-change" onSubmit={e=>{e.preventDefault();const values=Object.fromEntries(new FormData(e.currentTarget));patchBooking("dates",values);}}>
          <label>Ngày nhận phòng mới<input type="date" name="checkIn" required defaultValue={booking.checkIn} min={dateOffset(0)}/></label>
          <label>Ngày trả phòng mới<input type="date" name="checkOut" required defaultValue={booking.checkOut} min={dateOffset(1)}/></label>
          <button className="outline" disabled={busy}>Yêu cầu đổi ngày</button>
        </form>
      </details>}
      </div>
    </section>
  );
}
