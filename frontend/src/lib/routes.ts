import type { Screen } from "./types/stayviet";

export const screenPaths:Record<Screen,string> = { home:"/", results:"/search", hotel:"/hotels", checkout:"/bookings/new",
  bookings:"/bookings", booking:"/bookings", notifications:"/notifications", account:"/login", admin:"/admin" };
export const authPaths:Record<string,string> = {login:"/login",register:"/register",verify:"/verify-email",forgot:"/forgot-password",reset:"/reset-password"};
export function modeForPath(path:string) {
  return Object.keys(authPaths).find(mode=>authPaths[mode]===path) || "login";
}
export function screenForPath(path:string):Screen {
  if(Object.values(authPaths).includes(path))return "account";
  if(path==="/search")return "results";
  if(path.startsWith("/hotels/"))return "hotel";
  if(path==="/bookings/new")return "checkout";
  if(path.startsWith("/bookings/"))return "booking";
  if(path==="/bookings")return "bookings";
  if(path==="/notifications")return "notifications";
  if(path.startsWith("/admin"))return "admin";
  return "home";
}
