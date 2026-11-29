"use client";

import { API_BASE_URL, getFirebase } from "./firebase";

/** Locales accepted by Firestore Rules and the profile endpoint. */
export type Locale = "hi-IN" | "mr-IN" | "ta-IN" | "en-IN";

export type ProfileInput = { shopName: string; ownerName: string; city: string; preferredDialect: Locale };

export type OverviewProduct = { id: string; nameEnglish: string; nameRegional: string; priceInr: number; stockQty: number };
export type Overview = { shopName: string | null; onboardingCompleted: boolean; products: OverviewProduct[] };

export class ApiError extends Error {
  constructor(public status: number, message: string, public fields?: Record<string, string>) {
    super(message);
  }
}

async function call<T>(path: string, init?: RequestInit & { auth?: boolean }): Promise<T> {
  if (!API_BASE_URL) throw new ApiError(0, "API base URL is not configured");
  const headers = new Headers(init?.headers);
  if (init?.auth !== false) {
    const user = getFirebase().auth.currentUser;
    if (!user) throw new ApiError(401, "Not signed in");
    headers.set("Authorization", `Bearer ${await user.getIdToken()}`);
  }
  if (init?.body) headers.set("Content-Type", "application/json");
  let res: Response;
  try {
    res = await fetch(API_BASE_URL + path, { ...init, headers, cache: "no-store", signal: init?.signal ?? AbortSignal.timeout(15000) });
  } catch {
    throw new ApiError(0, "Network error");
  }
  if (!res.ok) {
    let fields: Record<string, string> | undefined;
    try {
      // FastAPI 422 shape: { detail: [{ loc: ["body", "city"], msg: "..." }] }
      const body = await res.json();
      if (Array.isArray(body?.detail)) {
        fields = {};
        for (const e of body.detail) fields[String(e.loc?.at(-1) ?? "")] = String(e.msg ?? "");
      }
    } catch {}
    throw new ApiError(res.status, `Request failed (${res.status})`, fields);
  }
  return (await res.json()) as T;
}

export const api = {
  health: () => call<{ status: string }>("/healthz", { auth: false }),
  overview: () => call<Overview>("/v1/overview"),
  /** Creates or merges the web profile. The caller identity comes only from the bearer token. */
  putProfile: (p: ProfileInput) => call<unknown>("/v1/profile", { method: "PUT", body: JSON.stringify(p) }),
};
