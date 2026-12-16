import type { BookingStatusText } from "../booking-status";

export type RoomType = { id: number; name: string; capacity: number; available: number; priceFrom: number; imageUrl?: string };
export type Hotel = { id: number; name: string; city: string; address: string; description: string; image_url: string; gallery?: string[]; amenities?: string[]; types: RoomType[] };
export type Actor = { id: number; email: string; role: "CUSTOMER" | "STAFF" | "ADMIN"; hotelId: number };
export type Session = { token: string; user: Actor; name: string };
export type Guest = { name: string; documentId: string; entryKey?: string };
export type Slot = { slotId: string; roomTypeId: number; guests: Guest[] };
export type Allocation = { rooms: { slotId: string; roomId: number; number: string; type: string; subtotal: number }[]; hotelName: string };
export type Stay = { room_id: number; actual_check_in?: string; actual_check_out?: string };
export type Booking = { id: number; hotelName?: string; customerName?: string; approvalDeadlineAt?: string; checkIn: string; checkOut: string; status: BookingStatusText; canCancel?: boolean; cancelDeadlineAt?: string; allocation?: Allocation; request?: { slots: Slot[] }; failure?: { code?: string; message: string }; stays?: Stay[]; total?: number; history?:{status:BookingStatusText;occurredAt:string}[] };
export type Notice = { id: string; title: string; message: string; createdAt: string; readAt?: string };
export type Screen = "home" | "results" | "hotel" | "checkout" | "bookings" | "booking" | "notifications" | "account" | "admin";
export type GoogleApi = { accounts: { id: { initialize: (cfg: { client_id: string; callback: (response: { credential: string }) => void }) => void; renderButton: (node: HTMLElement, settings: { theme: string; size: string; locale: string }) => void } } };
