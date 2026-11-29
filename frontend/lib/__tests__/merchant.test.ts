import { beforeEach, describe, expect, it, vi } from "vitest";

const state = vi.hoisted(() => ({ values: [] as unknown[], cursor: 0, mounted: false, listeners: [] as { success: (value: any) => void; error: () => void }[], update: vi.fn() }));

vi.mock("react", () => ({
  useState: (initial: unknown) => {
    const i = state.cursor++;
    if (!(i in state.values)) state.values[i] = initial;
    return [state.values[i], (next: any) => { state.values[i] = typeof next === "function" ? next(state.values[i]) : next; }];
  },
  useRef: (value: unknown) => ({ current: value }),
  useEffect: (effect: () => void) => { if (!state.mounted) effect(); },
  useMemo: (fn: () => unknown) => fn(),
  useCallback: (fn: unknown) => fn,
}));
vi.mock("../auth", () => ({ useAuth: () => ({ mode: "user", user: { uid: "merchant" } }) }));
vi.mock("../firebase", () => ({ getFirebase: () => ({ db: {} }) }));
vi.mock("firebase/firestore", () => ({
  collection: vi.fn(), doc: vi.fn(), limit: vi.fn(), orderBy: vi.fn(), query: vi.fn(),
  deleteDoc: vi.fn(), setDoc: vi.fn(), updateDoc: state.update, serverTimestamp: () => "timestamp",
  onSnapshot: (...args: any[]) => {
    state.listeners.push({ success: args.at(-2), error: args.at(-1) });
    return () => {};
  },
}));

import { useMerchant } from "../merchant";

function render() { state.cursor = 0; const result = useMerchant(); state.mounted = true; return result; }

describe("live merchant state", () => {
  beforeEach(() => {
    state.values = []; state.cursor = 0; state.mounted = false; state.listeners = []; state.update.mockReset();
    vi.stubGlobal("navigator", { onLine: true });
    vi.stubGlobal("window", { addEventListener: vi.fn(), removeEventListener: vi.fn() });
  });

  it("keeps a listener error visible after another listener succeeds", () => {
    render();
    state.listeners[2].error();
    state.listeners[0].success({ exists: () => false, data: () => null, metadata: { fromCache: false } });
    expect(render().status).toBe("error");
  });

  it("prevents simulated items in a live shop and bounds stock updates", async () => {
    const merchant = render();
    merchant.actions.addSimulatedVoice({ nameEnglish: "Sample", nameRegional: "", priceInr: 1, stockQty: 1, unit: "piece", category: "General" });
    expect(render().items).toEqual([]);
    await merchant.actions.setStock("item", -1);
    expect(state.update).toHaveBeenCalledWith(undefined, { stockQty: 0, updatedAt: "timestamp" });
  });
});
