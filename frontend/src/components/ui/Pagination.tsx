import { useLanguage } from "@/lib/i18n/LanguageProvider";
export function Pagination({page,total,size,disabled,onSelect}:{page:number;total:number;size:number;disabled:boolean;onSelect:(page:number)=>void}) {
  const { t } = useLanguage();
  const pages=Math.ceil(total/size);
  if(pages<=1)return null;
  return <nav className="pagination" aria-label={t("Phân trang")}><button className="outline" disabled={disabled||page===0} onClick={()=>onSelect(page-1)}>{t("Trang trước")}</button>
    <span>{page+1} / {pages}</span><button className="outline" disabled={disabled||page+1>=pages} onClick={()=>onSelect(page+1)}>{t("Trang sau")}</button></nav>;
}
