"use client";

import { ArrowLeft, ArrowRight, BedDouble, MapPin, UsersRound } from "lucide-react";
import { dateLabel, imagePath, money } from "@/lib/format";
import { useStayViet } from "@/components/layout/StayVietProvider";

export function HotelDetail() {
  const { beginBooking, busy, dates, find, hotel, searchPage, quantities, selectedPhoto, selection, setQuantities, setSelectedPhoto } = useStayViet();
  if (!hotel) return <section className="shell page-gap"><p>Chưa có thông tin để hiển thị.</p></section>;
  return (<section className="shell page-gap">
      <button className="back" onClick={()=>void find(hotel.city, searchPage)}><ArrowLeft size={17}/> Kết quả tìm kiếm</button>
      <h1 className="page-title">{hotel.name}</h1><p className="inline"><MapPin size={17}/>{hotel.address}, {hotel.city}</p>
      <div className="detail-image" style={{backgroundImage:"url("+imagePath(selectedPhoto||hotel.image_url)+")"}}/>
      {(hotel.gallery?.length||0)>1&&<div className="gallery">{hotel.gallery?.map((photo,index)=>
        <button key={photo} aria-label={"Xem ảnh khách sạn "+(index+1)} aria-pressed={(selectedPhoto||hotel.image_url)===photo}
          onClick={()=>setSelectedPhoto(photo)} style={{backgroundImage:"url("+imagePath(photo)+")"}}/>)}</div>}
      <p className="intro">{hotel.description}</p>
      {!!hotel.amenities?.length&&<ul className="amenities">{hotel.amenities.map(item=><li key={item}>{item}</li>)}</ul>}
      <div className="section-head"><div><h2>Chọn loại phòng</h2><p>{dateLabel(dates.in)} – {dateLabel(dates.out)}</p></div></div>
      <div className="stack">{hotel.types.map(type=><div className="room-row" key={type.id}>
        <div className="room-symbol" style={type.imageUrl?{backgroundImage:"url("+imagePath(type.imageUrl)+")"}:{}}>{!type.imageUrl&&<BedDouble size={24}/>}</div><div><h3>{type.name}</h3><p className="inline"><UsersRound size={15}/> Tối đa {type.capacity} khách · Còn {type.available} phòng</p></div>
        <div className="room-price"><strong>{money(type.priceFrom)}</strong><small>Giá từ cho cả kỳ</small></div>
        <label>Số phòng<select aria-label={"Số phòng "+type.name} value={quantities[type.id]||0}
          onChange={e=>setQuantities({...quantities,[type.id]:Number(e.target.value)})}>{Array.from({length:Math.min(20,type.available)+1},(_,i)=><option key={i}>{i}</option>)}</select></label>
      </div>)}</div>
      {!busy&&!hotel.types.length&&<p>Khách sạn vừa hết phòng trong kỳ đã chọn.</p>}
      <div className="action-bar"><span>Đã chọn <strong>{selection} phòng</strong></span><button className="primary" disabled={busy||!selection||selection>20} onClick={beginBooking}>Tiếp tục đặt phòng <ArrowRight size={17}/></button></div>
    </section>
  );
}
