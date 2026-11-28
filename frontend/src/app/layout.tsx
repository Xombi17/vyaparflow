import type { Metadata } from 'next';
import './globals.css';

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
    <html lang="en">
      <head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="anonymous" />
        <link
          rel="stylesheet"
          href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700&display=swap"
        />
      </head>
      <body className="bg-white text-neutral-950 antialiased selection:bg-neutral-950 selection:text-white">
        {children}
      </body>
    </html>
  );
}
