import { Suspense } from "react";
import Dashboard from "@/components/dashboard/Dashboard";
import "./workspace.css";

export default function DashboardPage() {
  return <Suspense fallback={<main className="w-loading" aria-busy="true" />}><Dashboard /></Suspense>;
}
