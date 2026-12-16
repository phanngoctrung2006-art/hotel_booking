// The public API sends Vietnamese status text, while booking filters use stable codes.
export const bookingStatusLabels = {
  CONFIRMED: "Đã xác nhận",
  PENDING: "Đang giữ phòng",
  AWAITING_APPROVAL: "Đang chờ nhân viên xác nhận",
  APPROVAL_PENDING: "Đang xử lý xác nhận",
  RELEASE_PENDING: "Đang giải phóng phòng giữ chỗ",
  FAILED: "Đặt phòng thất bại",
  EXPIRED: "Đơn đã hết hạn",
  CHANGE_PENDING: "Đang đổi ngày lưu trú",
  CANCEL_PENDING: "Đang xử lý hủy",
  CANCELLED: "Đã hủy",
  CHECKED_IN: "Đã nhận phòng",
  COMPLETED: "Đã hoàn tất lưu trú",
} as const;

export const bookingFilterStatuses = [
  "AWAITING_APPROVAL", "CONFIRMED", "CANCELLED", "EXPIRED", "CHECKED_IN", "COMPLETED",
] as const;

export type BookingStatusCode = keyof typeof bookingStatusLabels;
export type BookingStatusText = (typeof bookingStatusLabels)[BookingStatusCode];

const entries = Object.entries(bookingStatusLabels) as [BookingStatusCode, BookingStatusText][];

export function bookingStatusCode(status: string): BookingStatusCode | undefined {
  return status === "Đang chờ xác nhận" ? "PENDING" :
    entries.find(([code, text]) => status === text || status === code)?.[0];
}

export function bookingStatusText(status: string): string {
  const code = bookingStatusCode(status);
  return code ? bookingStatusLabels[code] : status;
}
