import localFont from "next/font/local";

const homeHeadlineFont = localFont({
  src: "../../../public/fonts/Gaegu-Bold-home.woff2",
  weight: "700",
  display: "swap",
  variable: "--font-home-headline",
});

const homeAccentFont = localFont({
  src: "../../../public/fonts/NanumPenScript-Regular-home.woff2",
  weight: "400",
  display: "swap",
  variable: "--font-home-accent",
});

export default function HomeLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className={`${homeHeadlineFont.variable} ${homeAccentFont.variable}`}>
      {children}
    </div>
  );
}
