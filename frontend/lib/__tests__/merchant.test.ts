import { beforeEach, describe, expect, it, vi } from "vitest";

const state = vi.hoisted(() => ({ values: [] as unknown[], cursor: 0, mounted: false, mode: "user", listeners: [] as { success: (value: any) => void; error: () => void }[], update: vi.fn(), remove: vi.fn(), record: undefined as Record<string, unknown> | undefined }));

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
vi.mock("../auth", () => ({ useAuth: () => ({ mode: state.mode, user: state.mode === "user" ? { uid: "merchant" } : null }) }));
vi.mock("../firebase", () => ({ getFirebase: () => ({ db: {} }) }));
vi.mock("firebase/firestore", () => ({
  collection: vi.fn(), doc: (_db: unknown, ...path: string[]) => path.join("/"),
  deleteDoc: state.remove, deleteField: () => "deleted-field", setDoc: vi.fn(), updateDoc: state.update, serverTimestamp: () => "timestamp",
  runTransaction: async (_db: unknown, task: (tx: unknown) => Promise<void>) => task({
    get: async () => ({ data: () => state.record }), update: state.update, delete: state.remove,
  }),
  onSnapshot: (...args: any[]) => {
    state.listeners.push({ success: args.at(-2), error: args.at(-1) });
    return () => {};
  },
}));

import { useMerchant } from "../merchant";

function render() { state.cursor = 0; const result = useMerchant(); state.mounted = true; return result; }

describe("live merchant state", () => {
  beforeEach(() => {
    state.values = []; state.cursor = 0; state.mounted = false; state.mode = "user"; state.listeners = []; state.update.mockReset(); state.remove.mockReset(); state.record = undefined;
    vi.stubGlobal("navigator", { onLine: true });
    vi.stubGlobal("window", { addEventListener: vi.fn(), removeEventListener: vi.fn() });
  });

  it("keeps a listener error visible after another listener succeeds", () => {
    render();
    state.listeners[2].error();
    state.listeners[0].success({ exists: () => false, data: () => null, metadata: { fromCache: false } });
    expect(render().status).toBe("error");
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
