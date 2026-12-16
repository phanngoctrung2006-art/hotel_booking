export type DestinationTheme = "sea" | "green" | "culture";

export type Destination = {
  city: string;
  detail: string;
  tone: string;
  photo: string;
};

type Collection = {
  id: DestinationTheme;
  name: string;
  caption: string;
  destinations: Destination[];
};

export const destinationCollections: Collection[] = [
  {
    id: "sea",
    name: "Biển & đảo",
    caption: "Cho những ngày chỉ muốn nghe tiếng sóng.",
    destinations: [
      { city: "Đà Nẵng", detail: "Biển Mỹ Khê và nhịp sống ven sông Hàn", tone: "jade", photo: "/photos/destinations/da-nang.jpg" },
      { city: "Nha Trang", detail: "Những ngày nghỉ bên vịnh biển", tone: "lagoon", photo: "/photos/destinations/nha-trang.jpg" },
      { city: "Phú Quốc", detail: "Bờ biển dài, chiều ngắm hoàng hôn", tone: "peach", photo: "/photos/destinations/phu-quoc.jpg" },
      { city: "Quy Nhơn", detail: "Bãi biển và những làng chài nhỏ", tone: "sand", photo: "/photos/destinations/quy-nhon.jpg" },
    ],
  },
  {
    id: "green",
    name: "Núi & thiên nhiên",
    caption: "Đổi nhịp cùng đồi thông, thung lũng và vịnh đá.",
    destinations: [
      { city: "Đà Lạt", detail: "Đồi thông và không khí cao nguyên", tone: "moss", photo: "/photos/destinations/da-lat.jpg" },
      { city: "Sa Pa", detail: "Ruộng bậc thang giữa miền núi", tone: "mist", photo: "/photos/destinations/sa-pa.jpg" },
      { city: "Ninh Bình", detail: "Dòng sông uốn quanh núi đá vôi", tone: "olive", photo: "/photos/destinations/ninh-binh.jpg" },
      { city: "Hạ Long", detail: "Vịnh biển giữa những đảo đá", tone: "plum", photo: "/photos/destinations/ha-long.jpg" },
    ],
  },
  {
    id: "culture",
    name: "Phố & sông nước",
    caption: "Đi bộ qua phố cũ, rồi dừng chân bên sông.",
    destinations: [
      { city: "Hà Nội", detail: "Phố cổ, mặt hồ và những quán cà phê", tone: "brick", photo: "/photos/destinations/ha-noi.jpg" },
      { city: "Hội An", detail: "Đèn lồng trên những con phố nhỏ", tone: "terra", photo: "/photos/destinations/hoi-an.jpg" },
      { city: "Huế", detail: "Cố đô và những chiều bên sông Hương", tone: "orchid", photo: "/photos/destinations/hue.jpg" },
      { city: "Cần Thơ", detail: "Chợ nổi và nhịp sống miền Tây", tone: "river", photo: "/photos/destinations/can-tho.jpg" },
    ],
  },
];

export const suggestedCities = destinationCollections.flatMap(collection =>
  collection.destinations.map(destination => destination.city));
