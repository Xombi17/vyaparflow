"use client";

import Link from "next/link";
import { useI18n } from "@/lib/i18n";

export default function ComingSoon() {
  const { t } = useI18n();
  return (
    <main className="soon">
      <div className="soon-card">
        <h1 className="h-display">{t.soon.title}</h1>
        <p>{t.soon.body}</p>
        <Link href="/" className="btn btn-primary">
          {t.soon.back}
        </Link>
      </div>
    </main>
  );
}
