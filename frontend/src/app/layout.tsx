import { LanguageProvider } from "@/lib/i18n/LanguageProvider";
import type { Metadata } from "next";
import "./style.css";
import { SiteFrame } from "../components/layout/SiteFrame";
import { StayVietProvider } from "../components/layout/StayVietProvider";

export const metadata: Metadata = {
  title: "StayViet | Đặt phòng khách sạn",
  description: "Tìm và đặt chỗ nghỉ cho chuyến đi tại Việt Nam.",
};

export default function Layout({ children }: { children: React.ReactNode }) {
  return <html lang="vi"><body><LanguageProvider><StayVietProvider><SiteFrame>{children}</SiteFrame></StayVietProvider></LanguageProvider></body></html>;
}
