"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { ArrowLeft, ArrowRight, BedDouble, MapPin } from "lucide-react";
import { imagePath, money } from "@/lib/format";
import { useStayViet } from "@/components/layout/StayVietProvider";
import { Pagination } from "@/components/ui/Pagination";
import { SearchForm } from "@/components/room/SearchForm";

export function SearchResults() {
  const { t, locale, text } = useLanguage();
  const { amenities, busy, city, error, filters, find, hotelCount, hotels, navigate, openHotel, searchPage, setFilters } = useStayViet();
  return (<section className="shell page-gap">
      <button className="back" onClick={()=>navigate("home")}><ArrowLeft size={17}/> {t("Trang chủ")}</button>
      <h1 className="page-title">{t("Chỗ nghỉ tại")} {city}</h1><SearchForm/>
      <form className="filterbar" onSubmit={event=>{event.preventDefault();void find();}}>
        <label>{t("Khách mỗi phòng")}<select value={filters.guests} onChange={e=>setFilters({...filters,guests:e.target.value})}>{Array.from({length:12},(_,index)=>index+1).map(guests=><option key={guests}>{guests}</option>)}</select></label>
        <label>{t("Giá từ (₫/kỳ)")}<input type="number" min={0} value={filters.minPrice} onChange={e=>setFilters({...filters,minPrice:e.target.value})}/></label>
        <label>{t("Giá đến (₫/kỳ)")}<input type="number" min={0} value={filters.maxPrice} onChange={e=>setFilters({...filters,maxPrice:e.target.value})}/></label>
        <label>{t("Tiện nghi")}<select value={filters.amenity} onChange={e=>setFilters({...filters,amenity:e.target.value})}><option value="">{t("Tất cả")}</option>{amenities.map(item=><option key={item} value={item}>{text(item)}</option>)}</select></label>
        <button className="outline" disabled={busy}>{t("Áp dụng bộ lọc")}</button>
      </form>
      <div className="section-head"><h2>{t("Kết quả tìm kiếm")}</h2><span>{busy?t("Đang tìm…"):locale === "en-US" && hotelCount === 1 ? "1 hotel available" : hotelCount + " " + t("khách sạn còn phòng")}</span></div>
      <div className="hotel-grid">{hotels.map(item=><button className="hotel-card" key={item.id} onClick={()=>openHotel(item)}>
        <div className="hotel-photo" style={{backgroundImage:"url("+imagePath(item.image_url)+")"}}/>
        <div className="hotel-card-body"><small><MapPin size={14}/>{item.city}</small><h3>{item.name}</h3><p>{item.address}</p>
        <div className="card-bottom"><span>{t("Từ")} <b>{money(Math.min(...item.types.map(type=>type.priceFrom)), locale)}</b> {t("/ kỳ")}</span><ArrowRight size={19}/></div></div>
      </button>)}</div>
      <Pagination page={searchPage} total={hotelCount} size={12} disabled={busy} onSelect={page=>void find(city,page)}/>
      {!busy&&!hotels.length&&!error&&<div className="empty"><BedDouble size={32}/><h3>{t("Chưa có phòng trống")}</h3><p>{t("Thử đổi ngày hoặc chọn một điểm đến khác.")}</p></div>}
    </section>
  );
}
