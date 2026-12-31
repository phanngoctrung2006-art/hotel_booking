"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { useEffect, useState, type FormEvent } from "react";
import { useStayViet } from "@/components/layout/StayVietProvider";
import { ConfirmDialog } from "@/components/ui/ConfirmDialog";
import { Pagination } from "@/components/ui/Pagination";
import { request } from "@/lib/api/client";
import type { Session } from "@/lib/types/stayviet";

type Staff = { id: number; name: string; email: string; hotelId: number };
type HotelOption = { id: number; name: string };
const staffPageSize = 10;

function searchKey(value: string) {
  return value.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase().replaceAll("đ", "d");
}

export function StaffScreen() {
  const { t } = useLanguage();
  const { session } = useStayViet();
  if (!session) return <section className="shell page-gap"><p>{t("Đăng nhập bằng tài khoản quản trị để xem nhân viên.")}</p></section>;
  if (session.user.role !== "ADMIN")
    return <section className="shell page-gap"><p>{t("Màn hình này dành cho quản trị viên.")}</p></section>;
  return <StaffManagement key={session.token} session={session} />;
}

function StaffManagement({ session }: { session: Session }) {
  const { t, text } = useLanguage();
  const { busy, setNotice, work } = useStayViet();
  const [staff, setStaff] = useState<Staff[] | null>(null);
  const [hotels, setHotels] = useState<HotelOption[]>([]);
  const [loadError, setLoadError] = useState("");
  const [selected, setSelected] = useState<Staff>();
  const [email, setEmail] = useState("");
  const [hotelId, setHotelId] = useState("");
  const [search, setSearch] = useState("");
  const [hotelFilter, setHotelFilter] = useState("");
  const [page, setPage] = useState(0);
  const needle = searchKey(search.trim());
  const visibleStaff = staff?.filter(member =>
    (!hotelFilter || String(member.hotelId) === hotelFilter) &&
    (searchKey(member.name).includes(needle) || searchKey(member.email).includes(needle))) ?? [];
  const currentPage = Math.min(page, Math.max(0, Math.ceil(visibleStaff.length / staffPageSize) - 1));
  const pageStaff = visibleStaff.slice(currentPage * staffPageSize, (currentPage + 1) * staffPageSize);

  useEffect(() => {
    const controller = new AbortController();
    const options = { signal: controller.signal };
    void Promise.all([
      request<Staff[]>("/api/auth/staff", session, options),
      request<HotelOption[]>("/api/rooms/admin/hotels", session, options),
    ]).then(([accounts, destinations]) => {
      if (!controller.signal.aborted) {
        setStaff(accounts);
        setHotels(destinations);
      }
    }).catch(failure => {
      if (!controller.signal.aborted) setLoadError(failure.message);
    });
    return () => controller.abort();
  }, [session]);

  function assign(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    void work(async () => {
      await request("/api/auth/staff", session, {
        method: "PATCH", body: JSON.stringify({ email, hotelId: Number(hotelId) }),
      });
      setStaff(await request<Staff[]>("/api/auth/staff", session));
      setEmail("");
      setHotelId("");
      setNotice("Đã lưu phân công nhân viên.");
    });
  }

  return <section className="shell page-gap stack">
    <h1 className="page-title">{t("Quản lý nhân viên")}</h1>
    {loadError && <p role="alert">{text(loadError)}</p>}
    <form className="panel management-form" onSubmit={assign}>
      <label>{t("Email tài khoản đã xác thực")}
        <input type="email" required value={email} onChange={event => setEmail(event.target.value)}/>
      </label>
      <label>{t("Khách sạn")}
        <select required value={hotelId} onChange={event => setHotelId(event.target.value)}>
          <option value="">{t("Chọn khách sạn")}</option>
          {hotels.map(hotel => <option key={hotel.id} value={hotel.id}>{hotel.name}</option>)}
        </select>
      </label>
      <button type="submit" className="primary" disabled={busy || !hotels.length}>{t("Lưu phân công")}</button>
    </form>
    <div className="panel management-form" role="search" aria-label={t("Tìm nhân viên")}>
      <label>{t("Tên hoặc email")}
        <input type="search" value={search} onChange={event => {
          setSearch(event.target.value);
          setPage(0);
        }}/>
      </label>
      <label>{t("Lọc theo khách sạn")}
        <select value={hotelFilter} onChange={event => {
          setHotelFilter(event.target.value);
          setPage(0);
        }}>
          <option value="">{t("Tất cả khách sạn")}</option>
          {hotels.map(hotel => <option key={hotel.id} value={hotel.id}>{hotel.name}</option>)}
        </select>
      </label>
    </div>
    {staff === null && !loadError && <p role="status">{t("Đang tải danh sách nhân viên…")}</p>}
    {staff?.length === 0 && <p>{t("Chưa có nhân viên được phân công.")}</p>}
    {!!staff?.length && visibleStaff.length === 0 && <p role="status">{t("Không tìm thấy nhân viên phù hợp.")}</p>}
    {pageStaff.map(member => <article key={member.id} className="panel section-head">
      <div>
        <h2>{member.name}</h2>
        <p>{member.email}</p>
        <p>{hotels.find(hotel => hotel.id === member.hotelId)?.name || t("Khách sạn #") + member.hotelId}</p>
      </div>
      <div className="stack">
        <button type="button" className="outline" disabled={busy} onClick={() => {
          setEmail(member.email);
          setHotelId(String(member.hotelId));
        }}>{t("Đổi phân công")}</button>
        <button type="button" className="danger" disabled={busy} onClick={() => setSelected(member)}>{t("Thu hồi quyền")}</button>
      </div>
    </article>)}
    <Pagination page={currentPage} total={visibleStaff.length} size={staffPageSize} disabled={busy} onSelect={setPage}/>
    {selected && <ConfirmDialog title={t("Thu hồi quyền nhân viên")}
      message={selected.name + " " + t("sẽ trở về vai trò khách hàng và mất quyền vận hành khách sạn.")}
      confirmLabel={t("Thu hồi quyền")} destructive disabled={busy} onDismiss={() => setSelected(undefined)}
      onConfirm={() => void work(async () => {
        await request("/api/auth/staff/" + selected.id, session, { method: "DELETE" });
        setStaff(previous => previous?.filter(member => member.id !== selected.id) ?? null);
        setNotice("Đã thu hồi quyền nhân viên.");
      })}/>}
  </section>;
}
