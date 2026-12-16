"use client";

import { ArrowLeft, ArrowRight, BedDouble, MapPin } from "lucide-react";
import { imagePath, money } from "@/lib/format";
import { useStayViet } from "@/components/layout/StayVietProvider";
import { Pagination } from "@/components/ui/Pagination";
import { SearchForm } from "@/components/room/SearchForm";

export function SearchResults() {
  const { amenities, busy, city, error, filters, find, hotelCount, hotels, navigate, openHotel, searchPage, setFilters } = useStayViet();
  return (<section className="shell page-gap">
      <button className="back" onClick={()=>navigate("home")}><ArrowLeft size={17}/> Trang chủ</button>
      <h1 className="page-title">Chỗ nghỉ tại {city}</h1><SearchForm/>
      <form className="filterbar" onSubmit={event=>{event.preventDefault();void find();}}>
        <label>Khách mỗi phòng<select value={filters.guests} onChange={e=>setFilters({...filters,guests:e.target.value})}>{Array.from({length:12},(_,index)=>index+1).map(guests=><option key={guests}>{guests}</option>)}</select></label>
        <label>Giá từ (₫/kỳ)<input type="number" min={0} value={filters.minPrice} onChange={e=>setFilters({...filters,minPrice:e.target.value})}/></label>
        <label>Giá đến (₫/kỳ)<input type="number" min={0} value={filters.maxPrice} onChange={e=>setFilters({...filters,maxPrice:e.target.value})}/></label>
        <label>Tiện nghi<select value={filters.amenity} onChange={e=>setFilters({...filters,amenity:e.target.value})}><option value="">Tất cả</option>{amenities.map(item=><option key={item}>{item}</option>)}</select></label>
        <button className="outline" disabled={busy}>Áp dụng bộ lọc</button>
      </form>
      <div className="section-head"><h2>Kết quả tìm kiếm</h2><span>{busy?"Đang tìm…":hotelCount+" khách sạn còn phòng"}</span></div>
      <div className="hotel-grid">{hotels.map(item=><button className="hotel-card" key={item.id} onClick={()=>openHotel(item)}>
        <div className="hotel-photo" style={{backgroundImage:"url("+imagePath(item.image_url)+")"}}/>
        <div className="hotel-card-body"><small><MapPin size={14}/>{item.city}</small><h3>{item.name}</h3><p>{item.address}</p>
        <div className="card-bottom"><span>Từ <b>{money(Math.min(...item.types.map(type=>type.priceFrom)))}</b> / kỳ</span><ArrowRight size={19}/></div></div>
      </button>)}</div>
      <Pagination page={searchPage} total={hotelCount} size={12} disabled={busy} onSelect={page=>void find(city,page)}/>
      {!busy&&!hotels.length&&!error&&<div className="empty"><BedDouble size={32}/><h3>Chưa có phòng trống</h3><p>Thử đổi ngày hoặc chọn một điểm đến khác.</p></div>}
    </section>
  );
}
