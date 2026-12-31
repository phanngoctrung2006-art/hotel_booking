"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { ArrowLeft, ShieldCheck, X } from "lucide-react";
import { dateLabel } from "@/lib/format";
import { newGuest, useStayViet } from "@/components/layout/StayVietProvider";
import { DocumentField } from "@/components/booking/DocumentField";

export function Checkout() {
  const { t, locale, text, rooms } = useLanguage();
  const { busy, confirm, dates, error, hotel, navigate, patchGuest, setSlots, slots, upload, uploadCount } = useStayViet();
  if (!hotel || !slots.length) return <section className="shell page-gap"><p>{t("Chưa có thông tin để hiển thị.")}</p></section>;
  return (<section className="shell page-gap">
      <button className="back" onClick={()=>navigate("hotel")}><ArrowLeft size={17}/> {t("Chọn phòng")}</button>
      <h1 className="page-title">{t("Thông tin đặt phòng")}</h1>
      <form className="checkout" onSubmit={confirm}><div className="stack">
        {slots.map((slot,index)=>{const type=hotel.types.find(t=>t.id===slot.roomTypeId);return <section className="panel" key={slot.slotId}>
          <h2>{t("Phòng")} {index+1} · {type?.name}</h2>
          {slot.guests.map((guest,guestIndex)=><div className="guest" key={guest.entryKey}>
            <label>{t("Họ và tên người lưu trú")} {guestIndex+1}<input value={guest.name} required maxLength={120} onChange={e=>patchGuest(slot.slotId,guest.entryKey,{name:e.target.value})}/></label>
            <DocumentField uploaded={!!guest.documentId} disabled={uploadCount>0} onClear={()=>patchGuest(slot.slotId,guest.entryKey,{documentId:""})}
              onUpload={(kind,file)=>void upload(slot.slotId,guest.entryKey,kind,file)}/>
            {guestIndex>0&&<button className="text-button" type="button" onClick={()=>setSlots(v=>v.map(item=>item.slotId===slot.slotId?{...item,guests:item.guests.filter((_,i)=>i!==guestIndex)}:item))}><X size={14}/> {t("Bỏ khách này")}</button>}
          </div>)}
          {Math.min(type?.capacity||1,12)>slot.guests.length&&<button className="outline" type="button" onClick={()=>{const guest=newGuest();setSlots(v=>v.map(item=>item.slotId===slot.slotId?{...item,guests:[...item.guests,guest]}:item));}}>{t("Thêm người lưu trú")}</button>}
        </section>})}
      </div><aside className="panel summary"><h2>{hotel.name}</h2><p>{dateLabel(dates.in, locale)} – {dateLabel(dates.out, locale)}</p><p>{slots.length} {rooms(slots.length)}</p><p className="inline"><ShieldCheck size={19}/> {t("Ảnh giấy tờ chỉ người có quyền được xem.")}</p>
        <button className="primary" disabled={busy||uploadCount>0}>{busy?t("Đang xác nhận…"):t("Xác nhận đặt phòng")}</button>
        {error&&<p className="checkout-error">{text(error)}</p>}
      </aside></form>
    </section>
  );
}
