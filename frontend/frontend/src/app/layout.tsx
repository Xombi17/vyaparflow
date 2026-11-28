import type { Metadata } from 'next';
import { Plus_Jakarta_Sans } from 'next/font/google';
import './globals.css';

const plusJakarta = Plus_Jakarta_Sans({
  subsets: ['latin'],
  weight: ['400', '500', '600', '700'],
  variable: '--font-plus-jakarta',
  display: 'swap',
});

export const metadata: Metadata = {
  title: 'VyaparFlow — Spoken Inventory, Instant Web Catalog',
  description:
    'Spoken inventory capture on Android synced live to a minimalist web catalog workspace for artisans and small retailers.',
  openGraph: {
    title: 'VyaparFlow — Spoken Inventory, Instant Web Catalog',
    description:
      'Spoken inventory capture on Android synced live to a minimalist web catalog workspace for artisans and small retailers.',
    type: 'website',
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className={plusJakarta.variable}>
      <body className="bg-white text-neutral-950 antialiased selection:bg-neutral-950 selection:text-white">
        {children}
      </body>
    </html>
  );
}
