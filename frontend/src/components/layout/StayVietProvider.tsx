"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";
import { createContext, Suspense, useContext, useEffect, useRef, useState, type FormEvent, type ReactNode } from "react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { clearOtp, saveOtp, type OtpDelivery } from "@/lib/auth/otp";
import { request, RequestError } from "../../lib/api/client";
import type { Booking, GoogleApi, Guest, Hotel, Notice, Screen, Session, Slot } from "../../lib/types/stayviet";
import { bookingStatusCode } from "../../lib/booking-status";
import { dateOffset } from "../../lib/format";
import { suggestedCities } from "../../lib/destinations";
import { authPaths, modeForPath, screenForPath, screenPaths } from "../../lib/routes";
import { loadSession, onSessionRejected, rememberExpiryNotice, sessionExpiresAt, signalSessionRejected, storeSession, takeExpiryNotice } from "../../lib/auth/session";
import type { AuthMode, AuthPayload } from "../../lib/auth/validation";

type RouteLocation = { path: string; query: string };
type Dates = { in: string; out: string };

const sessionExpiredNotice = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.";
const needsSession = (screen: Screen) => ["checkout", "booking", "bookings", "notifications", "admin"].includes(screen);

function ObserveRouteQuery({ onChange }: { onChange: (value: RouteLocation) => void }) {
  const path = usePathname();
  const query = useSearchParams().toString();
  useEffect(() => onChange({ path, query }), [path, query, onChange]);
  return null;
}

export const newGuest = (): Guest => ({ name:"", documentId:"", entryKey:crypto.randomUUID() });

function useStayVietState() {
  const { language, text, rooms } = useLanguage();
  const path = usePathname();
  const router = useRouter();
  const screen = screenForPath(path);
  const [session, setSession] = useState<Session | null>(null);
  const [city, setCity] = useState("Đà Nẵng");
  const [dates, setDates] = useState<Dates>({ in: "", out: "" });
  const [cities, setCities] = useState(suggestedCities);
  const [routeLocation, setRouteLocation] = useState<RouteLocation>();
  const routeQuery = routeLocation?.path === path ? routeLocation.query : undefined;
  const bookingLogin = path === authPaths.login && new URLSearchParams(routeQuery).get("next") === "bookings";
  const routeKey = routeQuery === undefined ? undefined : path + "?" + routeQuery;
  const [searchResults, setSearchResults] = useState<{ key: string; items: Hotel[]; total: number }>();
  const [searchRevision, setSearchRevision] = useState(0);
  const visibleSearch = routeKey && searchResults?.key === routeKey ? searchResults : undefined;
  const hotels = visibleSearch?.items ?? [];
  const hotelCount = visibleSearch?.total ?? 0;
  const [searchPage, setSearchPage] = useState(0);
  const [amenities, setAmenities] = useState<string[]>([]);
  const [filters,setFilters] = useState({guests:"1",minPrice:"",maxPrice:"",amenity:""});
  const [hotelDetail, setHotelDetail] = useState<{ key: string; item?: Hotel }>();
  const hotelSelectionKey = useRef<string>(undefined);
  const [checkout, setCheckout] = useState<{ hotel: Hotel; dates: Dates; hotelUrl: string }>();
  const hotel = screen === "hotel"
    ? (routeKey && hotelDetail?.key === routeKey ? hotelDetail.item : undefined)
    : checkout?.hotel;
  const [selectedPhoto,setSelectedPhoto]=useState("");
  const [quantities, setQuantities] = useState<Record<number, number>>({});
  const [slots, setSlots] = useState<Slot[]>([]);
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [bookingCount,setBookingCount] = useState(0);
  const [orderPage,setOrderPage] = useState(0);
  const [orderStatus,setOrderStatus] = useState("");
  const bookingId = screen === "booking" ? path.split("/").at(-1) : undefined;
  const [bookingDetail, setBookingDetail] = useState<{ item: Booking; token: string }>();
  const booking = bookingDetail && session?.token === bookingDetail.token
    && String(bookingDetail.item.id) === bookingId ? bookingDetail.item : undefined;
  const [notices, setNotices] = useState<Notice[]>([]);
  const [requestedMode, setRequestedMode] = useState("login");
  const mode = screen==="account" ? modeForPath(path) : requestedMode;
  function setMode(next: string) {
    setRequestedMode(next);
    if (screen === "account") router.push(authPaths[next] || authPaths.login);
  }
  const [email, setEmail] = useState("");
  const [failure, setError] = useState<string | RequestError>("");
  const error = typeof failure === "string" ? failure : failure.details?.map(detail => {
    if (detail.field) return detail.field + ": " + text(detail.message || failure.message);
    const { name, available, requested } = detail;
    if (!name || available == null || requested == null) return text(failure.message);
    return language === "en"
      ? `${name}: ${available} ${rooms(available)} available. You selected ${requested}.`
      : `${name} còn ${available} phòng, bạn đã chọn ${requested}.`;
  }).join(" ") || failure.message;
  const [notice, setNotice] = useState("");
  const [workCount, setWorkCount] = useState(0);
  const busy = workCount > 0;
  const [uploadCount, setUploadCount] = useState(0);
  const [googleReady, setGoogleReady] = useState(false);
  const googleMount = useRef<HTMLDivElement>(null);
  const retries = useRef(new Map<string, string>());
  const checkoutAttempts = useRef(new Map<number, { payload: string; key: string }>());
  const nextAfterLogin = useRef<Screen | null>(null);
  const expiredCheckoutOwner = useRef<number | null>(null);

  useEffect(() => {
    const unsubscribe = onSessionRejected(expireSession);
    if (takeExpiryNotice()) setNotice(sessionExpiredNotice);
    setDates({ in: dateOffset(2), out: dateOffset(4) });
    const current = loadSession();
    const expiration = current && sessionExpiresAt(current);
    if (current && expiration !== null && expiration <= Date.now()) expireSession(current.token);
    else setSession(current);
    request<string[]>("/api/rooms/destinations").then(items => { if (items?.length) setCities([...new Set([...suggestedCities, ...items])]); }).catch(() => {});
    request<string[]>("/api/rooms/amenities").then(setAmenities).catch(() => {});
    return unsubscribe;
  }, []);

  useEffect(() => {
    if (!session) return;
    const expiration = sessionExpiresAt(session);
    if (expiration === null) return;
    const token = session.token;
    let timer: number | undefined;
    const checkExpiration = () => {
      if (timer !== undefined) window.clearTimeout(timer);
      const delay = expiration - Date.now();
      if (delay <= 0) signalSessionRejected(token);
      else timer = window.setTimeout(checkExpiration, Math.min(delay, 2_147_483_647));
    };
    checkExpiration();
    window.addEventListener("focus", checkExpiration);
    return () => {
      window.removeEventListener("focus", checkExpiration);
      if (timer !== undefined) window.clearTimeout(timer);
    };
  }, [session]);

  useEffect(() => {
    if ((screen !== "results" && screen !== "hotel") || routeQuery === undefined || !routeKey) return;
    const query = new URLSearchParams(routeQuery);
    const destination = query.get("city");
    const stay = { in: query.get("checkIn") || dateOffset(2), out: query.get("checkOut") || dateOffset(4) };
    const selected = {
      guests: query.get("guests") || "1",
      minPrice: query.get("minPrice") || "",
      maxPrice: query.get("maxPrice") || "",
      amenity: query.get("amenity") || "",
    };
    setDates(stay);
    setFilters(selected);
    if (!destination) return;
    setCity(destination);
    const page = Number(query.get("page") || 0);
    const requestQuery = searchQuery(destination, page, stay, selected);
    const controller = new AbortController();
    const { signal } = controller;
    if (screen === "results") {
      setSearchPage(page);
      void work(async () => {
        const result = await request<{ items: Hotel[]; total: number }>("/api/rooms?" + requestQuery, null, { signal });
        if (!signal.aborted) setSearchResults({ key: routeKey, ...result });
      }, signal);
    } else {
      const hotelId = path.split("/").at(-1);
      if (!hotelId) return;
      if (hotelSelectionKey.current !== routeKey) {
        hotelSelectionKey.current = routeKey;
        setQuantities({});
        setSelectedPhoto("");
      }
      requestQuery.set("hotelId", hotelId);
      requestQuery.delete("page");
      void work(async () => {
        const result = await request<{ items: Hotel[] }>("/api/rooms?" + requestQuery, null, { signal });
        if (!signal.aborted) setHotelDetail({ key: routeKey, item: result.items.find(item => String(item.id) === hotelId) });
      }, signal);
    }
    return () => controller.abort();
  }, [path, screen, routeKey, routeQuery, searchRevision]);

  useEffect(() => {
    if (!bookingId || !session) return;
    const controller = new AbortController();
    const { signal } = controller;
    void work(async () => {
      const item = await request<Booking>("/api/bookings/" + encodeURIComponent(bookingId), session, { signal });
      if (!signal.aborted && String(item.id) === bookingId) setBookingDetail({ item, token: session.token });
    }, signal);
    return () => controller.abort();
  }, [bookingId, session]);

  useEffect(() => {
    if (screen !== "bookings" || !session) return;
    const controller = new AbortController();
    const { signal } = controller;
    const query = new URLSearchParams({ page: String(orderPage), status: orderStatus });
    void work(async () => {
      const result = await request<{ items: Booking[]; total: number }>("/api/bookings?" + query, session, { signal });
      if (!signal.aborted) {
        setBookings(result.items);
        setBookingCount(result.total);
      }
    }, signal);
    return () => controller.abort();
  }, [screen, session, orderPage, orderStatus]);

  useEffect(() => {
    if (screen !== "notifications" || !session) return;
    const controller = new AbortController();
    const { signal } = controller;
    void work(async () => {
      const items = await request<Notice[]>("/api/notifications", session, { signal });
      if (!signal.aborted) setNotices(items);
    }, signal);
    return () => controller.abort();
  }, [screen, session]);

  function setBooking(item: Booking) {
    // A mutation may finish after the user has already left this order.
    if (session && window.location.pathname === "/bookings/" + item.id && loadSession()?.token === session.token) {
      setBookingDetail({ item, token: session.token });
    }
  }


  function navigate(target: Screen, url?: string) {
    let defaultPath = target === "account" ? authPaths[requestedMode] : screenPaths[target];
    if (target === "hotel") defaultPath = checkout?.hotelUrl || "/";
    if (target === "results") defaultPath += "?" + searchQuery(city, searchPage, dates);
    router.push(url || defaultPath); setError(""); setNotice("");
    window.scrollTo({ top: 0, behavior: "instant" });
  }
  function saveSession(data: Session) {
    let target = nextAfterLogin.current;
    if (expiredCheckoutOwner.current !== null && (expiredCheckoutOwner.current !== data.user.id || data.user.role !== "CUSTOMER")) {
      clearCheckout();
      target = null;
    }
    expiredCheckoutOwner.current = null;
    setSession(data);
    storeSession(data);
    nextAfterLogin.current = null;
    if (bookingLogin) return navigate("bookings");
    navigate(data.user.role === "CUSTOMER" ? target || "home" : "admin");
  }
  async function work(action: () => Promise<void>, signal?: AbortSignal) {
    setWorkCount(count => count + 1); setError(""); setNotice("");
    try { await action(); }
    catch (e) {
      if (signal?.aborted || (e instanceof RequestError && e.sessionRejected)) return;
      setError(e instanceof RequestError && e.details?.length
        ? e
        : e instanceof Error ? e.message : "Có lỗi xảy ra.");
    } finally { setWorkCount(count => count - 1); }
  }
  const googleId = process.env.NEXT_PUBLIC_GOOGLE_CLIENT_ID;
  useEffect(() => {
    if (!googleReady || !googleId || screen !== "account" || mode !== "login" || !googleMount.current) return;
    const google = (window as Window & { google?: GoogleApi }).google;
    if (!google) return;
    google.accounts.id.initialize({
      client_id: googleId,
      callback: ({credential}) => { void work(async () => saveSession(await request<Session>("/api/auth/google", null, {method:"POST",body:JSON.stringify({credential})}))); },
    });
    googleMount.current.replaceChildren();
    google.accounts.id.renderButton(googleMount.current,{theme:"outline",size:"large",locale:language});
  }, [googleReady, googleId, screen, mode, language, bookingLogin]);

  const status = booking && bookingStatusCode(booking.status);
  useEffect(() => {
    if (!booking || status !== "FAILED" || booking.failure?.code !== "INSUFFICIENT_ROOMS") return;
    const attempt = checkoutAttempts.current.get(booking.id);
    if (attempt && retries.current.get(attempt.payload) === attempt.key) retries.current.delete(attempt.payload);
    checkoutAttempts.current.delete(booking.id);
  }, [booking, status]);
  useEffect(() => {
    if (!bookingId || !session || !status || !["PENDING","AWAITING_APPROVAL","APPROVAL_PENDING","CANCEL_PENDING","RELEASE_PENDING","CHANGE_PENDING"].includes(status)) return;
    const controller = new AbortController();
    const { signal } = controller;
    const id = bookingId;
    const activeSession = session;
    let timer: number;
    async function refresh() {
      try {
        const item = await request<Booking>("/api/bookings/" + encodeURIComponent(id), activeSession, { signal });
        if (!signal.aborted && String(item.id) === id && loadSession()?.token === activeSession.token) {
          setBookingDetail({ item, token: activeSession.token });
        }
      } catch {
        // Keep the last valid response and retry a temporary failure.
      }
      if (!signal.aborted) timer = window.setTimeout(refresh, 3000);
    }
    timer = window.setTimeout(refresh, 3000);
    return () => { controller.abort(); window.clearTimeout(timer); };
  }, [bookingId, session, status]);

  function searchQuery(destination: string, page: number, stay: Dates, selected = filters) {
    const query = new URLSearchParams({city:destination,checkIn:stay.in,checkOut:stay.out,page:String(page)});
    Object.entries(selected).forEach(([name,value])=>{ if(value) query.set(name,value); });
    return query;
  }

  function find(destination = city, page = 0, stay = dates) {
    if (!stay.in || !stay.out || stay.out <= stay.in) {
      setError("Ngày trả phòng phải sau ngày nhận phòng.");
      return;
    }
    const query = searchQuery(destination, page, stay);
    const key = "/search?" + query;
    navigate("results", key);
    if (routeKey === key) setSearchRevision(value => value + 1);
  }
  function openHotel(item: Hotel) {
    const query = new URLSearchParams(routeQuery ?? searchQuery(item.city, 0, dates).toString());
    query.set("city", item.city);
    query.set("hotelId", String(item.id));
    query.delete("page");
    navigate("hotel", "/hotels/" + item.id + "?" + query);
  }
  function beginBooking() {
    if (!hotel || !routeKey || busy) return;
    if (session && session.user.role !== "CUSTOMER") {
      setError("Cần tài khoản khách hàng để đặt phòng.");
      return;
    }
    const selection = Object.entries(quantities).flatMap(([id,quantity]) => Array.from({length:quantity},(_,index) => ({
      slotId: id + "-" + (index+1), roomTypeId: Number(id), guests: [newGuest()],
    })));
    if (!selection.length) return;
    setCheckout({ hotel, dates, hotelUrl: routeKey });
    setSlots(selection);
    if (!session) { nextAfterLogin.current="checkout"; router.push(authPaths.login); return; }
    navigate("checkout");
  }
  function patchGuest(slotId: string, entryKey: string | undefined, value: Partial<Guest>) {
    setSlots(items => items.map(item => item.slotId===slotId ? {...item,guests:item.guests.map(guest => guest.entryKey===entryKey ? {...guest,...value} : guest)} : item));
  }
  async function upload(slotId: string,entryKey: string | undefined,type: string,file: File) {
    setUploadCount(n=>n+1);
    try {
      const data = new FormData();
      data.set("type",type); data.set("file",file);
      const result=await request<{id:string}>("/api/bookings/documents",session,{method:"POST",body:data});
      patchGuest(slotId,entryKey,{documentId:result.id});
    } catch(e) {
      if (!(e instanceof RequestError && e.sessionRejected)) setError(e instanceof Error?e.message:"Không tải được ảnh.");
    }
    finally { setUploadCount(n=>n-1); }
  }
  async function confirm(event: FormEvent) {
    event.preventDefault();
    await work(async () => {
      if (!checkout || !session || slots.length === 0 || slots.some(slot=>slot.guests.some(guest=>!guest.name.trim()||!guest.documentId)))
        throw new Error("Nhập họ tên và tải ảnh giấy tờ cho từng người lưu trú.");
      const payload=JSON.stringify({hotelId:checkout.hotel.id,checkIn:checkout.dates.in,checkOut:checkout.dates.out,
        slots:slots.map(slot=>({...slot,guests:slot.guests.map(({name,documentId})=>({name,documentId}))}))});
      const key = retries.current.get(payload) ?? crypto.randomUUID();
      retries.current.set(payload, key);
      try {
        const item = await request<Booking>("/api/bookings",session,{method:"POST",body:payload,headers:{"Idempotency-Key":key}});
        if (loadSession()?.token !== session.token) return;
        checkoutAttempts.current.set(item.id, { payload, key });
        if (window.location.pathname !== "/bookings/new") return;
        setBookingDetail({ item, token: session.token });
        navigate("booking","/bookings/"+item.id);
      } catch (e) {
        // A known terminal shortage may be retried as a new booking; a lost response may not.
        if (e instanceof RequestError && e.httpStatus === 409 && e.code === "INSUFFICIENT_ROOMS"
            && retries.current.get(payload) === key) retries.current.delete(payload);
        throw e;
      }
    });
  }
  function openBookings(page=0,status="") {
    if (!session) { navigate("account", authPaths.login + "?next=bookings"); return; }
    if (screen !== "bookings") navigate("bookings");
    setOrderPage(page); setOrderStatus(status);
  }
  function openBooking(id: number) {
    if (!session) {navigate("account",authPaths.login);return;}
    navigate("booking","/bookings/"+id);
  }
  function openNotices() {
    if (!session) {navigate("account",authPaths.login);return;}
    navigate("notifications");
  }
  async function account(action: AuthMode, values: AuthPayload, signal: AbortSignal) {
    const result = await request<Session & OtpDelivery>("/api/auth/" + action, null, {
      method: "POST", body: JSON.stringify(values), signal,
    });
    if (signal.aborted || window.location.pathname !== authPaths[action]) return;

    if (action === "register") {
      if (result.expiresAt) saveOtp("verify", values.email, result.expiresAt);
      router.replace(authPaths.verify);
      setNotice("Mã xác minh đã được yêu cầu. Kiểm tra email của bạn.");
    } else if (action === "forgot") {
      clearOtp("reset");
      if (result.expiresAt) saveOtp("reset", values.email, result.expiresAt);
      router.replace(authPaths.reset);
      setNotice("Nếu tài khoản tồn tại, bạn sẽ nhận mã qua email.");
    } else if (action === "reset") {
      clearOtp("reset");
      router.replace(authPaths.login);
      setNotice("Đã cập nhật mật khẩu. Bạn có thể đăng nhập.");
    } else {
      if (action === "verify") clearOtp("verify");
      saveSession(result);
    }
  }
  function clearCheckout() {
    setSlots([]);
    setCheckout(undefined);
    retries.current.clear();
    checkoutAttempts.current.clear();
  }
  function clearSession() {
    storeSession(null);
    setSession(null);
    setBookingDetail(undefined);
    setBookings([]);
    setBookingCount(0);
    setOrderPage(0);
    setOrderStatus("");
    setNotices([]);
  }
  function expireSession(token: string) {
    const current = loadSession();
    if (!current || current.token !== token) return;
    const activeScreen = screenForPath(window.location.pathname);
    clearSession();
    if (activeScreen === "checkout" && current.user.role === "CUSTOMER") {
      expiredCheckoutOwner.current = current.user.id;
      nextAfterLogin.current = "checkout";
    } else {
      expiredCheckoutOwner.current = null;
      nextAfterLogin.current = null;
      clearCheckout();
    }
    setRequestedMode("login");
    setError("");
    setNotice(sessionExpiredNotice);
    if (needsSession(activeScreen)) {
      router.replace(authPaths.login);
      // Initial hydration can leave a client-side replace uncommitted. Only fall back
      // if the user is still on a protected route, and never interrupt a fresh login.
      window.setTimeout(() => {
        if (loadSession() || !needsSession(screenForPath(window.location.pathname))) return;
        rememberExpiryNotice();
        window.location.replace(authPaths.login);
      }, 750);
    }
  }
  function logout() {
    clearSession();
    clearCheckout();
    expiredCheckoutOwner.current = null;
    nextAfterLogin.current = null;
    navigate("home");
  }
  async function viewDocument(id: string) {
    await work(async()=>{
      if (!session) return;
      const response=await fetch("/api/bookings/documents/"+encodeURIComponent(id),{headers:{Authorization:"Bearer "+session.token}});
      if (response.status === 401) {
        signalSessionRejected(session.token);
        return;
      }
      if (loadSession()?.token !== session.token) return;
      if(!response.ok) throw new Error("Ảnh giấy tờ không còn hoặc bạn không có quyền xem.");
      const url=URL.createObjectURL(await response.blob());
      const link=document.createElement("a");
      link.href=url;link.download="giay-to."+((await response.headers.get("content-type"))==="image/png"?"png":"jpg");
      link.click();window.setTimeout(()=>URL.revokeObjectURL(url),1000);
    });
  }
  const selection=hotel?.types.reduce((total,item)=>total+(quantities[item.id]||0),0)||0;

  return { screen, bookingLogin, session, city, dates: screen === "checkout" && checkout ? checkout.dates : dates, cities, hotels, hotelCount, searchPage, amenities, filters, hotel, selectedPhoto, quantities, slots, bookings, bookingCount, orderPage, orderStatus, booking, notices, mode, email, error, notice, busy, uploadCount, googleId, googleMount, selection, setCity, setDates, setFilters, setSelectedPhoto, setQuantities, setSlots, setBooking, setNotices, setMode, setEmail, setError, setNotice, setGoogleReady, navigate, find, openHotel, beginBooking, patchGuest, upload, confirm, openBookings, openBooking, openNotices, account, logout, viewDocument, work, setRouteLocation };
}

const StayVietContext = createContext<ReturnType<typeof useStayVietState> | null>(null);

export function StayVietProvider({children}: {children:ReactNode}) {
  const state = useStayVietState();
  return <StayVietContext.Provider value={state}>
    <Suspense fallback={null}><ObserveRouteQuery onChange={state.setRouteLocation}/></Suspense>
    {children}
  </StayVietContext.Provider>;
}

export function useStayViet() {
  const state = useContext(StayVietContext);
  if (!state) throw new Error("Missing StayVietProvider");
  return state;
}
