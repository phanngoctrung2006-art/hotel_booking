"use client";

import { useState } from "react";
import { request } from "@/lib/api/client";
import { useStayViet } from "@/components/layout/StayVietProvider";
import { ManageRooms } from "@/components/admin/ManageRooms";

export function AdminScreen() {
  const { busy, openBookings, session, setNotice, work } = useStayViet();
  const [hotelRevision, setHotelRevision] = useState(0);
  if (!session) return <section className="shell page-gap"><p>Chưa có thông tin để hiển thị.</p></section>;
  return (<section className="shell page-gap">
      <h1 className="page-title">{session.user.role==="ADMIN"?"Quản trị hệ thống":"Vận hành khách sạn"}</h1>
      <button className="outline" onClick={()=>void openBookings()}>Quản lý đơn</button>
      {session.user.role==="ADMIN"&&<div className="admin-grid">
      <form className="panel" onSubmit={e=>{e.preventDefault();const data=Object.fromEntries(new FormData(e.currentTarget));void work(async()=>{await request("/api/rooms/admin/hotels",session,{method:"POST",body:JSON.stringify(data)});setHotelRevision(value=>value+1);setNotice("Đã tạo khách sạn.");});}}>
        <h2>Tạo khách sạn</h2><label>Tên<input name="name" required maxLength={160}/></label><label>Tỉnh/thành phố<input name="city" required maxLength={100}/></label><label>Địa chỉ<input name="address" maxLength={255}/></label><label>Mô tả<textarea name="description"/></label><label>URL ảnh<input name="imageUrl"/></label><button className="primary" disabled={busy}>Tạo khách sạn</button>
      </form>
</div>}
      <ManageRooms session={session} busy={busy} onAction={work} hotelRevision={hotelRevision}/>
    </section>
  );
}
