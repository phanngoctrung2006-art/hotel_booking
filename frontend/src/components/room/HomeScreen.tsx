"use client";
import { useLanguage } from "@/lib/i18n/LanguageProvider";

import { ArrowDown, ArrowUpRight, Compass, MapPin, Mountain, Waves, Waypoints } from "lucide-react";
import { useState } from "react";
import { useStayViet } from "@/components/layout/StayVietProvider";
import { SearchForm } from "@/components/room/SearchForm";
import { destinationCollections, type Destination, type DestinationTheme } from "@/lib/destinations";
import styles from "./HomeScreen.module.css";

const collectionMarks = { sea: Waves, green: Mountain, culture: Waypoints };

function DestinationArtwork({ theme, index }: { theme: DestinationTheme; index: number }) {
  return <svg className={styles.artwork} viewBox="0 0 320 150" preserveAspectRatio="xMidYMid slice"
    aria-hidden="true" focusable="false">
    <circle cx={216 + index * 18} cy={44 - index * 4} r={24 + index * 2} fill="var(--tile-sun)"/>
    {theme === "sea" && <>
      <path d="M0 76C47 49 100 50 143 76s102 31 177-12v86H0Z" fill="var(--tile-mid)"/>
      <path d="M0 111c54-30 102-31 159-5 57 26 92 19 161-12v56H0Z" fill="var(--tile-deep)"/>
      <path d="M0 126c49-22 104-26 154-7 59 22 110 10 166-14M14 140c50-19 94-19 143-4 48 14 92 12 142-4" stroke="var(--tile-line)" strokeWidth="1.4" fill="none" opacity=".74"/>
    </>}
    {theme === "green" && <>
      <path d="M0 114 79 29l46 47 62-58 65 68 68-44v108H0Z" fill="var(--tile-mid)"/>
      <path d="M0 131c43-7 67-36 98-40 33-4 76 17 101 12 27-6 56-37 121-28v75H0Z" fill="var(--tile-deep)"/>
      <path d="M26 130c53-14 60-25 95-21s63 15 101 0c29-12 55-24 98-22M77 146c37-13 54-16 89-10 56 9 85-22 127-23" stroke="var(--tile-line)" strokeWidth="1.4" fill="none" opacity=".74"/>
    </>}
    {theme === "culture" && <>
      <path d="M0 89h34V63h45v26h27V55h35v34h15V70h41v19h29V53h47v36h47v61H0Z" fill="var(--tile-mid)"/>
      <path d="M0 119c77-35 128-43 196-21 45 15 81 16 124-6v58H0Z" fill="var(--tile-deep)"/>
      <path d="M14 126c67-25 109-30 172-13 55 15 89 14 134-4M73 142c46-10 82-10 120 0 28 7 50 7 80 3" stroke="var(--tile-line)" strokeWidth="1.4" fill="none" opacity=".74"/>
    </>}
  </svg>;
}

function DestinationCard({ destination, theme, index, onSelect }: {
  destination: Destination; theme: DestinationTheme; index: number; onSelect: (city: string) => void;
}) {
  const { t, text } = useLanguage();
  const [photoFailed, setPhotoFailed] = useState(false);
  return <li>
    <button className={styles.destinationCard} type="button" data-destination={destination.city}
      aria-label={t("Tìm phòng tại") + " " + destination.city} onClick={() => onSelect(destination.city)}>
      <span className={styles.cardArt} data-tone={destination.tone} aria-hidden="true">
        {photoFailed ? <DestinationArtwork theme={theme} index={index}/> : <>
          <img className={styles.cardPhoto} src={destination.photo} alt="" width={640} height={360}
            loading="lazy" decoding="async" onError={() => setPhotoFailed(true)}/>
        </>}
      </span>
      <span className={styles.cardBody}>
        <span className={styles.cardCopy}><strong>{destination.city}</strong><span>{text(destination.detail)}</span></span>
        <span className={styles.cardArrow} aria-hidden="true"><ArrowUpRight size={17}/></span>
      </span>
    </button>
  </li>;
}

export function HomeScreen() {
  const { t, text } = useLanguage();
  const { find } = useStayViet();
  return <>
    <section className={"shell " + styles.welcome} aria-labelledby="home-heading">
      <div className={styles.hero} data-home-hero>
        <div className={styles.heroPhoto} aria-hidden="true"/>
        <div className={styles.heroContent}>
          <span className={styles.heroKicker}><Compass size={17} aria-hidden="true"/> {t("KHÁM PHÁ VIỆT NAM")}</span>
          <h1 id="home-heading">{t("Đi để khám phá.")}<br/><em>{t("Ở để nhớ.")}</em></h1>
          <p>{t("Từ bờ biển miền Trung đến những con phố cũ, tìm chỗ nghỉ cho chuyến đi theo cách của bạn.")}</p>
          <a className={styles.browse} href="#destinations">{t("Xem điểm đến")} <ArrowDown size={16} aria-hidden="true"/></a>
        </div>
        <span className={styles.heroCaption}><MapPin size={15} aria-hidden="true"/> {t("Không gian nghỉ dưỡng")}</span>
      </div>
      <div id="home-search" className={styles.searchDock} data-home-search aria-labelledby="home-search-heading" role="group">
        <div className={styles.searchHeading}>
          <h2 id="home-search-heading">{t("Lên lịch chuyến đi")}</h2>
          <span>{t("Chọn nơi bạn muốn đến và ngày lưu trú.")}</span>
        </div>
        <SearchForm/>
      </div>
    </section>

    <section className={"shell " + styles.places} id="destinations" aria-labelledby="destinations-heading" data-home-destinations>
      <header className={styles.placesHeader}>
        <div>
          <span className={styles.editorial}>{t("GỢI Ý CHUYẾN ĐI")}</span>
          <h2 id="destinations-heading">{t("Chọn điểm đến")}</h2>
          <p>{t("Thích biển, núi hay phố? Chọn một nơi để tìm phòng theo ngày đã chọn.")}</p>
        </div>
        <nav className={styles.collectionNav} aria-label={t("Bộ sưu tập điểm đến")}>
          {destinationCollections.map(collection => <a key={collection.id} href={"#destinations-" + collection.id}>{text(collection.name)}</a>)}
        </nav>
      </header>
      {destinationCollections.map((collection, index) => {
        const Mark = collectionMarks[collection.id];
        const id = "destinations-" + collection.id;
        return <section key={collection.id} id={id} className={styles.collection} aria-labelledby={id + "-heading"}
          data-destination-collection={collection.id}>
          <div className={styles.collectionHeader}>
            <span className={styles.collectionIcon} aria-hidden="true"><Mark size={21}/></span>
            <div><h3 id={id + "-heading"}>{text(collection.name)}</h3><p>{text(collection.caption)}</p></div>
            <span className={styles.collectionNumber} aria-hidden="true">{String(index + 1).padStart(2, "0")}</span>
          </div>
          <ul className={styles.cards}>
            {collection.destinations.map((destination, cardIndex) => <DestinationCard key={destination.city}
              destination={destination} theme={collection.id} index={cardIndex} onSelect={find}/>)}
          </ul>
        </section>;
      })}
      <p className={styles.photoCredits}><a href="/photos/destinations/credits.txt">{t("Nguồn ảnh")}</a></p>
    </section>
  </>;
}
