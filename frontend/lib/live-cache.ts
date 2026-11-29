// One active account, memory only. Keep a live query warm across short route transitions.
const feeds = new Map<string, { close: () => void; listen: (next: (value: any, receivedAt: number) => void, failed: () => void) => () => void }>();
let owner: string | null = null;
export function selectLiveOwner(uid: string | null) {
  if (uid === owner) return;
  for (const feed of feeds.values()) feed.close();
  feeds.clear(); owner = uid;
}
export function liveFeed<T>(uid: string, key: string, attach: (next: (v: T) => void, failed: () => void) => () => void, next: (v: T, receivedAt: number) => void, failed: () => void) {
  selectLiveOwner(uid);
  let feed = feeds.get(key);
  if (!feed) {
    const clients = new Set<{ next: (v: T, receivedAt: number) => void; failed: () => void }>();
    let latest: { value: T; receivedAt: number } | undefined, closed = false, timer: ReturnType<typeof setTimeout> | undefined;
    let stop = () => {};
    const close = () => { closed = true; clearTimeout(timer); clients.clear(); latest = undefined; stop(); feeds.delete(key); };
    feed = { close, listen(n, f) {
      clearTimeout(timer); const client = { next: n, failed: f }; clients.add(client);
      if (latest !== undefined) n(latest.value, latest.receivedAt);
      return () => { clients.delete(client); if (!closed && !clients.size) timer = setTimeout(close, 5000); };
    } };
    feeds.set(key, feed);
    const off = feed.listen(next, failed);
    stop = attach(v => { if (!closed) { latest = { value: v, receivedAt: Date.now() }; for (const c of clients) c.next(v, latest.receivedAt); } }, () => {
      if (closed) return; const waiting = [...clients]; close(); for (const c of waiting) c.failed();
    });
    if (closed) stop();
    return off;
  }
  return feed.listen(next, failed);
}
