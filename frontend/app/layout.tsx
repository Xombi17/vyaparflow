import type { Metadata, Viewport } from "next";
import { cookies } from "next/headers";
import { Inter, Noto_Sans_Devanagari, Noto_Sans_Tamil } from "next/font/google";
import { I18nProvider } from "@/lib/i18n";
import { AuthProvider, type AuthMode } from "@/lib/auth";
import en from "@/lib/dict/site.en";
import SmoothScroll from "@/components/SmoothScroll";
import "./globals.css";
import "./landing.css";

const latin = Inter({ subsets: ["latin"], variable: "--font-latin", display: "swap" });
const deva = Noto_Sans_Devanagari({ subsets: ["devanagari", "latin"], variable: "--font-deva", display: "swap" });
const tamil = Noto_Sans_Tamil({ subsets: ["tamil", "latin"], variable: "--font-tamil", display: "swap" });

export const metadata: Metadata = {
  title: en.meta.title,
  description: en.meta.description,
};

export const viewport: Viewport = { themeColor: "#5a2a2e", width: "device-width", initialScale: 1 };

export default async function RootLayout({ children }: { children: React.ReactNode }) {
  const cookieStore = await cookies();
  const authCookie = cookieStore.get("vf_auth")?.value;
  const initialMode: AuthMode | undefined = authCookie === "user" ? "user" : undefined;

  return (
    <html lang="en" data-lang="en" className={`${latin.variable} ${deva.variable} ${tamil.variable}`} suppressHydrationWarning>
      <body>
        <I18nProvider>
          <AuthProvider initialMode={initialMode}>{children}</AuthProvider>
          <SmoothScroll />
        </I18nProvider>
      </body>
    </html>
  );
}
