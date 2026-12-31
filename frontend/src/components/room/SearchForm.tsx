"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { CalendarDays, MapPin, Search } from "lucide-react";
import { dateOffset } from "@/lib/format";
import { useStayViet } from "@/components/layout/StayVietProvider";

export function SearchForm() {
  const { t } = useLanguage();
  const { busy, cities, city, dates, find, setCity, setDates } = useStayViet();
  return (<form className="searchbar" onSubmit={e=>{e.preventDefault();void find();}}>
    <label><MapPin size={19} aria-hidden="true"/><span>{t("Điểm đến")}<select name="city" value={city} onChange={e=>setCity(e.target.value)}>{cities.map(item=><option key={item}>{item}</option>)}</select></span></label>
    <label><CalendarDays size={19} aria-hidden="true"/><span>{t("Nhận phòng")}<input name="checkIn" aria-label={t("Nhận phòng")} type="date" value={dates.in} min={dateOffset(0)} onChange={e=>setDates({...dates,in:e.target.value})} required/></span></label>
    <label><CalendarDays size={19} aria-hidden="true"/><span>{t("Trả phòng")}<input name="checkOut" aria-label={t("Trả phòng")} type="date" value={dates.out} min={dates.in} onChange={e=>setDates({...dates,out:e.target.value})} required/></span></label>
    <button type="submit" className="primary" disabled={busy}><Search size={18} aria-hidden="true"/> {t("Tìm phòng")}</button>
  </form>
  );
}
