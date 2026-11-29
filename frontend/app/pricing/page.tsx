import type { Metadata } from "next";
import PricingPage from "@/components/landing/PricingPage";

export const metadata: Metadata = {
  title: "Pricing — Vyapar Flow",
  description: "Vyapar Flow is free while it is tested with real shops. Paid plans have no prices yet and will be announced before anything is billed.",
};

export default function Page() {
  return <PricingPage />;
}
