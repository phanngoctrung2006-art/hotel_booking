export const money = (v: number, locale = "vi-VN") => new Intl.NumberFormat(locale, { style: "currency", currency: "VND" }).format(v);
export const dateLabel = (v: string, locale = "vi-VN") => new Intl.DateTimeFormat(locale, { day: "numeric", month: "short", year: "numeric", timeZone: "Asia/Ho_Chi_Minh" }).format(new Date(v));
export function dateOffset(days: number) {
  const d = new Date(Date.now() + days * 86400000);
  return new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Ho_Chi_Minh", year: "numeric", month: "2-digit", day: "2-digit" }).format(d);
}

export function imagePath(path: string) {return /^\/photos\/[a-z]+\.jpg$/.test(path)||/^\/api\/rooms\/photos\/[a-f0-9-]{36}$/.test(path)||/^https:\/\/[^"'()\s]+$/.test(path)?path:"/photos/coast.jpg";}
