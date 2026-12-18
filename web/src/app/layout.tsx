import type { Metadata } from "next";
import { JetBrains_Mono, Orbitron, Space_Grotesk } from "next/font/google";
import "./globals.css";

const orbitron = Orbitron({
  subsets: ["latin"],
  weight: ["500", "600", "700", "800"],
  variable: "--font-orbitron",
  display: "swap",
});

const spaceGrotesk = Space_Grotesk({
  subsets: ["latin"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-space-grotesk",
  display: "swap",
});

const jetbrainsMono = JetBrains_Mono({
  subsets: ["latin"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-jetbrains-mono",
  display: "swap",
});

export const metadata: Metadata = {
  title: "ALEX SHREESH — Alex Music Studio | Kathmandu",
  description:
    "Official studio presentation for Alex Shreesh (AKA Alex Music Studio) in New Baneshwor, Kathmandu, Nepal. Live 6-channel audio mixing console, Guitar & Piano MIDI studio, YouTube releases, and session booking.",
  icons: {
    icon: "/studio/img_app_icon_fg_1797606589779.jpg",
  },
  openGraph: {
    title: "ALEX SHREESH — Alex Music Studio",
    description:
      "Future-forward sound engineering, vocal production, interactive MIDI lab & pro mixing console in New Baneshwor, Kathmandu, Nepal.",
    type: "website",
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="en"
      className={`${orbitron.variable} ${spaceGrotesk.variable} ${jetbrainsMono.variable}`}
    >
      <body>{children}</body>
    </html>
  );
}
