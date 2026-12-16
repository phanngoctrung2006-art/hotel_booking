"use client";
import { Building2 } from "lucide-react";
import { FormEvent, useEffect, useState } from "react";
import type { Hotel, Session } from "../../lib/types/stayviet";
import { request } from "../../lib/api/client";
import { imagePath } from "../../lib/format";
import { ConfirmDialog } from "@/components/ui/ConfirmDialog";
export type ManagedHotel = Omit<Hotel,"types"> & { photos:string[]; types: { id:number; name:string; capacity:number; base_price:number; rooms:{id:number;number:string;active:boolean;photos:string[]}[] }[] };
export function ManageRooms({session,busy,onAction,hotelRevision}:{session:Session;busy:boolean;onAction:(task:()=>Promise<void>)=>Promise<void>;hotelRevision:number}) {
  const [hotels,setHotels]=useState<ManagedHotel[]>([]);
  const [photoToDelete, setPhotoToDelete] = useState<string>();
  const refresh=async()=>setHotels(await request<ManagedHotel[]>("/api/rooms/admin/hotels",session));
  useEffect(()=>{void refresh().catch(()=>{});},[session,hotelRevision]);
  function mutate(e:FormEvent<HTMLFormElement>,path:string,method:string,numberFields:string[]=[]){
    e.preventDefault();
    const values=Object.fromEntries(new FormData(e.currentTarget)) as Record<string,string|number>;
    numberFields.forEach(key=>{values[key]=Number(values[key]);});
    void onAction(async()=>{await request(path,session,{method,body:JSON.stringify(values)});await refresh();});
  }
  function photos(path:string,ids:string[],roomId?:number){
    return <div className="stack"><div className="gallery">{ids.map(id=><div key={id}><div className="gallery-photo" style={{backgroundImage:"url("+imagePath("/api/rooms/photos/"+id)+")"}}/>
      <button className="text-button" disabled={busy} onClick={() => setPhotoToDelete(path + "/photos/" + id)}>Xóa ảnh</button></div>)}</div>
      <form className="management-form" onSubmit={e=>{
        e.preventDefault();const form=e.currentTarget;const data=new FormData(form);
        if(roomId)data.set("roomId",String(roomId));
        void onAction(async()=>{await request(path+"/photos",session,{method:"POST",body:data});form.reset();await refresh();});
      }}><label>{roomId?"Ảnh phòng":"Ảnh khách sạn"}<input name="file" type="file" accept="image/png,image/jpeg" required/></label><button className="outline" disabled={busy}>Tải ảnh</button></form></div>;
  }
  return <section className="stack management">
    {photoToDelete && <ConfirmDialog title="Xóa ảnh" message="Bạn muốn xóa ảnh này khỏi thư viện?"
      confirmLabel="Xóa ảnh" destructive disabled={busy} onDismiss={() => setPhotoToDelete(undefined)}
      onConfirm={() => void onAction(async () => {
        await request(photoToDelete, session, { method: "DELETE" });
        await refresh();
      })}/>}
    <div className="section-head"><h2>Khách sạn và phòng</h2><button className="outline" onClick={()=>void onAction(refresh)}>Tải lại</button></div>
    {hotels.map(hotel=>{const path="/api/rooms/admin/hotels/"+hotel.id;return <article className="panel" key={hotel.id}>
      <h3 className="inline"><Building2 size={19}/>{hotel.name} · #{hotel.id}</h3>
      <details><summary>Chỉnh thông tin và ảnh</summary><form className="management-form" key={JSON.stringify([hotel.name,hotel.city,hotel.address,hotel.description,hotel.image_url])} onSubmit={e=>mutate(e,path,"PUT")}>
        <label>Tên<input name="name" required defaultValue={hotel.name}/></label><label>Tỉnh/thành<input name="city" required defaultValue={hotel.city}/></label>
        <label>Địa chỉ<input name="address" defaultValue={hotel.address}/></label><label>URL ảnh<input name="imageUrl" defaultValue={hotel.image_url}/></label>
        <label>Mô tả<textarea name="description" defaultValue={hotel.description}/></label><label>Tiện nghi (cách nhau bằng dấu phẩy)<input name="amenities" defaultValue={hotel.amenities?.join(", ")}/></label><button className="outline" disabled={busy}>Lưu khách sạn</button>
      </form></details>
      <details><summary>Thư viện ảnh khách sạn</summary>{photos(path,hotel.photos)}</details>
      <details><summary>Thêm loại phòng</summary><form className="management-form" onSubmit={e=>mutate(e,path+"/types","POST",["capacity","basePrice"])}>
        <label>Tên loại<input name="name" required/></label><label>Sức chứa<input name="capacity" type="number" required min={1}/></label><label>Giá cơ bản<input name="basePrice" type="number" min={0} required/></label><button className="outline" disabled={busy}>Thêm loại</button>
      </form></details>
      {hotel.types.map(type=><details key={type.id}><summary>{type.name} · {type.rooms.length} phòng</summary>
        <form className="management-form" onSubmit={e=>mutate(e,path+"/types/"+type.id+"/rooms","POST")}>
          <label>Số phòng mới<input name="number" required/></label><button className="outline" disabled={busy}>Thêm phòng</button>
        </form>
        {type.rooms.map(room=><div className="panel" key={room.id}><div className="section-head"><strong>Phòng {room.number} · {room.active?"Đang bán":"Tạm dừng"}</strong>
          <button className="outline" disabled={busy} onClick={()=>void onAction(async()=>{await request(path+"/rooms/"+room.id,session,{method:"PATCH",body:JSON.stringify({active:!room.active})});await refresh();})}>{room.active?"Tạm dừng":"Mở bán"}</button></div>
          <form className="management-form" onSubmit={e=>mutate(e,path+"/rooms/"+room.id+"/price","PUT",["amount"])}><label>Ngày áp dụng<input name="date" type="date" required/></label><label>Giá ngày<input name="amount" type="number" min={0} required/></label><button className="outline" disabled={busy}>Lưu giá</button></form>
          {photos(path,room.photos,room.id)}
        </div>)}
      </details>)}
    </article>;})}
    {!hotels.length&&<p>Chưa có khách sạn được phân công hoặc danh sách chưa tải được.</p>}
  </section>;
}
