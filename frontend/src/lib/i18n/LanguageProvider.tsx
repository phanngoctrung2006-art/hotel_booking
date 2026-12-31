"use client";

import { createContext, useContext, useEffect, useState, type ReactNode } from "react";
import english from "./en.json";
import errors from "./errors.en.json";

type Language = "vi" | "en";
type Preference = { language: Language; changeLanguage: (value: Language) => void };
const LanguageContext = createContext<Preference | null>(null);
const storageKey = "stayviet.language";
const translations = new Map(Object.entries({ ...english, ...errors }));

function translate(text: string) {
  const match = /^(Đã xác nhận đặt phòng|Đã hủy đặt phòng)( #\d+.*)$/.exec(text);
  if (match) return translations.get(match[1]) + match[2];
  return translations.get(text) ?? text;
}

export function LanguageProvider({ children }: { children: ReactNode }) {
  const [language, setLanguage] = useState<Language>("vi");
  useEffect(() => {
    try {
      if (localStorage.getItem(storageKey) === "en") setLanguage("en");
    } catch { /* Storage may be disabled. */ }
  }, []);
  useEffect(() => {
    document.documentElement.lang = language;
    document.title = language === "vi" ? "StayViet | Đặt phòng khách sạn" : "StayViet | Hotel bookings";
  }, [language]);

  function changeLanguage(value: Language) {
    setLanguage(value);
    try { localStorage.setItem(storageKey, value); } catch { /* Keep the in-memory preference. */ }
  }
  return <LanguageContext.Provider value={{ language, changeLanguage }}>{children}</LanguageContext.Provider>;
}

export function useLanguage() {
  const context = useContext(LanguageContext);
  if (!context) throw new Error("Missing LanguageProvider");
  const en = context.language === "en";
  const text = (value: string) => en ? translate(value) : value;
  const t = (key: keyof typeof english) => text(key);
  const rooms = (count: number) => en ? (count === 1 ? "room" : "rooms") : "phòng";
  return { ...context, t, text, rooms, locale: en ? "en-US" : "vi-VN" };
}
