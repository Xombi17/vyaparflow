import { beforeEach, describe, expect, it, vi } from "vitest";

const state = vi.hoisted(() => ({ values: [] as unknown[], cursor: 0, mounted: false, effectCursor: 0, effects: [] as { deps: unknown[]; cleanup?: () => void }[], mode: "user", listeners: [] as { success: (value: any) => void; error: () => void; unsubscribe: ReturnType<typeof vi.fn> }[], update: vi.fn(), remove: vi.fn(), record: undefined as Record<string, unknown> | undefined }));

vi.mock("react", () => ({
  useState: (initial: unknown) => {
    const i = state.cursor++;
    if (!(i in state.values)) state.values[i] = initial;
    return [state.values[i], (next: any) => { state.values[i] = typeof next === "function" ? next(state.values[i]) : next; }];
  },
  useRef: (value: unknown) => ({ current: value }),
  useEffect: (effect: () => void | (() => void), deps: unknown[]) => {
    const i = state.effectCursor++;
    const previous = state.effects[i];
    if (!previous || deps.some((dep, index) => dep !== previous.deps[index])) {
      previous?.cleanup?.();
      state.effects[i] = { deps, cleanup: effect() || undefined };
    }
  },
  useMemo: (fn: () => unknown) => fn(),
  useCallback: (fn: unknown) => fn,
}));
vi.mock("../auth", () => ({ useAuth: () => ({ mode: state.mode, user: state.mode === "user" ? { uid: "merchant" } : null }) }));
vi.mock("../firebase", () => ({ getFirebase: () => ({ db: {} }) }));
vi.mock("firebase/firestore", () => ({
  collection: vi.fn(), doc: (_db: unknown, ...path: string[]) => path.join("/"),
  deleteDoc: state.remove, deleteField: () => "deleted-field", setDoc: vi.fn(), updateDoc: state.update, serverTimestamp: () => "timestamp",
  runTransaction: async (_db: unknown, task: (tx: unknown) => Promise<void>) => task({
    get: async () => ({ data: () => state.record }), update: state.update, delete: state.remove,
  }),
  onSnapshot: (...args: any[]) => {
    const unsubscribe = vi.fn();
    state.listeners.push({ success: args.at(-2), error: args.at(-1), unsubscribe });
    return unsubscribe;
  },
}));

import { liveFeed, selectLiveOwner } from "../live-cache";
import { useMerchant } from "../merchant";

function render() { state.cursor = 0; state.effectCursor = 0; const result = useMerchant(); state.mounted = true; return result; }

describe("live merchant state", () => {
  beforeEach(() => {
    selectLiveOwner(null);
    state.values = []; state.cursor = 0; state.mounted = false; state.effects = []; state.mode = "user"; state.listeners = []; state.update.mockReset(); state.remove.mockReset(); state.record = undefined;
    vi.stubGlobal("navigator", { onLine: true });
    vi.stubGlobal("window", { addEventListener: vi.fn(), removeEventListener: vi.fn() });
  });

  it("keeps a listener error visible after another listener succeeds", () => {
    render();
    state.listeners[2].error();
    state.listeners[0].success({ exists: () => false, data: () => null, metadata: { fromCache: false } });
    expect(render().status).toBe("error");
  });

  it("clears terminal errors and waits for fresh snapshots on retry", () => {
    render();
    state.listeners[2].error();
    expect(render().status).toBe("error");
    render().retry();
    expect(render()).toMatchObject({ status: "loading", feeds: { profile: "waiting", products: "waiting", ledger: "waiting", orders: "waiting" } });
    // Healthy feeds remain attached; only the terminal ledger stream restarts.
    expect(state.listeners).toHaveLength(5);
    expect(state.listeners[2].unsubscribe).toHaveBeenCalledTimes(1);
    const metadata = { fromCache: false };
    state.listeners[0].success({ exists: () => false, data: () => null, metadata });
    for (const index of [1, 3, 4]) state.listeners[index].success({ docs: [], metadata });
    expect(render().status).toBe("synced");
  });

  it("waits for each feed and reads the Android order and GST fields", () => {
    render();
    const metadata = { fromCache: false };
    const doc = (id: string, data: object) => ({ id, data: () => data });
    state.listeners[0].success({ exists: () => true, data: () => ({ shopName: "Shop", onboardingCompleted: true }), metadata });
    state.listeners[1].success({ docs: [], metadata });
    state.listeners[2].success({ docs: [doc("sale", { entryType: "SALE", hsnCode: "1234", gstAmountInr: 0, invoiceNumber: "INV-1", createdAt: { toMillis: () => 123 } })], metadata });
    state.listeners[3].success({ docs: [], metadata: { fromCache: true } });
    expect(render().status).toBe("loading");
    state.listeners[3].success({ docs: [doc("order", { orderNumber: "1", status: "DISPATCHED", trackingId: "123" })], metadata });
    expect(render()).toMatchObject({
      status: "synced",
      ledger: [{ id: "sale", hsnCode: "1234", gstAmountInr: 0, invoiceNumber: "INV-1", createdAtMs: 123 }],
      orders: [{ id: "order", orderNumber: "1", status: "DISPATCHED", trackingId: "123" }],
    });
  });

  it("reuses four live feeds across navigation and replays the latest mutation, not the old snapshot", () => {
    const metadata = { fromCache: false };
    const clock = vi.spyOn(Date, 'now').mockReturnValue(1000);
    render();
    state.listeners[1].success({ docs: [{ id: 'p', data: () => ({ stockQty: 3 }) }], metadata });
    state.effects.forEach(e => e.cleanup?.());
    state.values = []; state.effects = [];
    state.listeners[1].success({ docs: [{ id: 'p', data: () => ({ stockQty: 2 }) }], metadata });
    clock.mockReturnValue(2000);
    render();
    expect(state.listeners).toHaveLength(4);
    expect(render().items[0].stockQty).toBe(2);
    expect(render().lastSyncedAt).toBe(1000);
    clock.mockRestore();
    selectLiveOwner('other');
    expect(state.listeners.every(l => l.unsubscribe.mock.calls.length === 1)).toBe(true);
  });

  it("opens no listeners and exposes no shop records without a signed-in user", () => {
    state.mode = "signedOut";
    expect(render()).toMatchObject({ profile: undefined, items: [], ledger: [], orders: [] });
    expect(state.listeners).toHaveLength(0);
  });

  it("adjusts the latest Firestore quantity within bounds and only patches the sync fields", async () => {
    const { actions } = render();
    state.record = { stockQty: 20 };
    await actions.adjustStock("item", 1);
    expect(state.update).toHaveBeenLastCalledWith("users/merchant/products/item", { stockQty: 21, updatedAt: "timestamp" });
    state.record = { stockQty: 0 };
    await actions.adjustStock("item", -1);
    expect(state.update).toHaveBeenCalledTimes(1);
  });

  it("writes shared settings to the owner's profile without replacing other fields", async () => {
    await render().actions.updateShop({ upiId: "test@bank" });
    expect(state.update).toHaveBeenCalledWith("users/merchant", { upiId: "test@bank", updatedAt: "timestamp" });
  });

  it("records a single settlement on the owner ledger and rejects a stale concurrent change", async () => {
    const { actions } = render();
    const row = { id: "entry", entryType: "UDHAAR_GIVEN", partyName: "Customer", description: "Goods", amountInr: 200, paymentMode: "UDHAAR", settled: false };
    state.record = row;
    await actions.changeCredit(row, { kind: "paid", paymentMode: "CASH" });
    expect(state.update).toHaveBeenCalledWith("users/merchant/ledger/entry", { settled: true, paymentMode: "CASH", updatedAt: "timestamp" });
    state.record = { ...row, settled: true };
    await expect(actions.changeCredit(row, { kind: "delete" })).rejects.toThrow("credit-changed");
    expect(state.remove).not.toHaveBeenCalled();
    state.record = row;
    await actions.changeCredit(row, { kind: "delete" });
    expect(state.remove).toHaveBeenCalledWith("users/merchant/ledger/entry");
  });
});


describe('live cache policy', () => {
  it('deduplicates, evicts after five seconds, ignores late old-account callbacks', () => {
    vi.useFakeTimers(); selectLiveOwner(null);
    try {
      let emit!: (v: number) => void;
      const stop = vi.fn(), attach = vi.fn((next: (v:number) => void) => { emit = next; return stop; });
      const a = vi.fn(), b = vi.fn();
      const off = liveFeed('A','ledger',attach,a,vi.fn());
      const off2 = liveFeed('A','ledger',attach,a,vi.fn());
      expect(attach).toHaveBeenCalledTimes(1); emit(1); off(); off2();
      vi.advanceTimersByTime(4999); expect(stop).not.toHaveBeenCalled();
      vi.advanceTimersByTime(1); expect(stop).toHaveBeenCalledTimes(1);
      const old = emit; liveFeed('B','ledger',attach,b,vi.fn()); old(99);
      expect(b).not.toHaveBeenCalled(); emit(2); expect(b).toHaveBeenCalledExactlyOnceWith(2, expect.any(Number));
    } finally { selectLiveOwner(null); vi.useRealTimers(); }
  });
});
