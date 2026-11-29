"use client";

import Link from "next/link";
import { ArrowDownLeft, ArrowRight, ArrowUpRight, BookOpen, CircleCheck, Download, Package, ReceiptText, Search, ShoppingBag, Truck, Pencil, Trash2 } from "lucide-react";
import { useCallback, useMemo, useState, type FormEvent, type ReactNode } from "react";
import { CASH_TYPES, ORDER_STATUSES, reportCsv, type ShopOrder, type summarizePeriod } from "@/lib/dashboard";
import { DASH, fmt } from "@/lib/dict/dash";
import { DASH2 } from "@/lib/dict/dash2";
import { WORKSPACE, type WorkspaceLabels } from "@/lib/dict/workspace";
import { useI18n } from "@/lib/i18n";
import { canonicalUnit, formatInr, isLowStock } from "@/lib/inventory";
import { isCredit, khaataBalances, PAYMENT_METHODS, totalOutstanding, type CreditChange, type KhaataPayment, type LedgerRow } from "@/lib/khaata";
import type { Product } from "@/lib/merchant";
import Modal from "./Modal";

type Report = ReturnType<typeof summarizePeriod>;

const date = (time: number | undefined, locale: string, year = false) => time === undefined || !Number.isFinite(time) ? "—"
  : new Intl.DateTimeFormat(locale, { day: "numeric", month: "short", year: year ? "numeric" : undefined, timeZone: "Asia/Kolkata" }).format(time);
const dateRange = (start: number, end: number, locale: string) => start === end - 86_400_000
  ? date(start, locale) : `${date(start, locale)} – ${date(end - 1, locale)}`;
const isoDate = (time: number | undefined) => time === undefined ? "" : new Date(time + 19_800_000).toISOString().slice(0, 10);

const cashLabel = (type: string, w: WorkspaceLabels) => ({ SALE: w.sale, PURCHASE: w.purchase, EXPENSE: w.expense }[type] ?? type);
const orderLabel = (status: string, w: WorkspaceLabels) => {
  const labels = { NEW: w.newOrder, PICKUP_SCHEDULED: w.pickup, DISPATCHED: w.dispatched, DELIVERED: w.delivered, CANCELLED: w.cancelled };
  return Object.hasOwn(labels, status) ? labels[status as keyof typeof labels] : status.replaceAll("_", " ") || "—";
};
const payment = (mode?: string) => mode?.replaceAll("_", " ") || "—";
const matches = (query: string, ...fields: (string | undefined)[]) =>
  fields.some((text) => text?.toLowerCase().includes(query.trim().toLowerCase()));

export function Metrics({ values }: { values: { label: string; value: ReactNode; icon?: ReactNode; hint?: string; href?: string }[] }) {
  return (
    <div className="w-metrics" data-count={values.length}>
      {values.map(({ label, value, icon, hint, href }) => {
        const content = <><div className="w-metric-top">{icon && <span className="w-glyph">{icon}</span>}{href && <ArrowUpRight className="w-metric-arrow" size={15} />}</div><span className="w-metric-label">{label}</span><strong className="num">{value}</strong>{hint && <small>{hint}</small>}</>;
        return href ? <Link scroll={false} key={label} className="w-metric" href={href}>{content}</Link>
          : <div key={label} className="w-metric">{content}</div>;
      })}
    </div>
  );
}

function PanelHeader({ title, href, action, children }: { title: string; href?: string; action?: string; children?: ReactNode }) {
  return (
    <header className="w-panel-head">
      <div><h2>{title}</h2>{children}</div>
      {href && <Link scroll={false} className="w-inline" href={href}>{action}<ArrowRight size={15} /></Link>}
    </header>
  );
}

function Chart({ report, w, locale }: { report: Report; w: WorkspaceLabels; locale: string }) {
  const { buckets } = report;
  const [selected, setSelected] = useState(0);
  const bucket = buckets[Math.min(selected, buckets.length - 1)];
  const peak = Math.max(0, ...buckets.flatMap((b) => [b.sales, b.spend]));
  const magnitude = 10 ** Math.floor(Math.log10(Math.max(peak / 4, 1)));
  const step = [1, 2, 2.5, 5, 10].find((n) => n * magnitude * 4 >= peak) ?? 10;
  const max = step * magnitude * 4;
  const axis = new Intl.NumberFormat(locale, { style: "currency", currency: "INR", notation: "compact", maximumFractionDigits: 1 });

  return (
    <section className="w-panel w-chart">
      <PanelHeader title={w.trend}><p>{dateRange(report.start, report.end, locale)} · IST</p></PanelHeader>
      {report.transactions.length === 0 ? <p className="w-chart-empty">{w.salesEmpty}</p> : <>
        <div className="w-legend"><span>{w.salesTotal}</span><span>{w.spendTotal}</span></div>
        <div className="w-chart-plot">
          <div aria-hidden="true" className="w-axis">{[4, 3, 2, 1, 0].map((n) => <span key={n}>{axis.format(n * step * magnitude)}</span>)}</div>
          <div className="w-buckets" data-dense={buckets.length > 7}>
            <div className="w-gridlines" aria-hidden="true">{[0, 1, 2, 3, 4].map((n) => <i key={n} />)}</div>
            {buckets.map((b, index) => (
              <button key={b.start} type="button" onClick={() => setSelected(index)} aria-pressed={bucket === b}
                aria-label={`${dateRange(b.start, b.end, locale)}, ${w.salesTotal} ${formatInr(b.sales)}, ${w.spendTotal} ${formatInr(b.spend)}`}>
                <span className="w-bars" aria-hidden="true"><i style={{ height: `${Math.max(0, b.sales) / max * 100}%` }} /><i style={{ height: `${Math.max(0, b.spend) / max * 100}%` }} /></span>
                <small aria-hidden="true">{date(b.start, locale)}</small>
              </button>
            ))}
          </div>
        </div>
        <p className="w-chart-readout"><strong>{dateRange(bucket.start, bucket.end, locale)}</strong><span>{w.salesTotal} <b className="num">{formatInr(bucket.sales)}</b></span><span>{w.spendTotal} <b className="num">{formatInr(bucket.spend)}</b></span></p>
        <details className="w-chart-data">
          <summary>{w.chartData}</summary>
          <ReportTable label={w.chartData} columns={[w.date, w.salesTotal, w.spendTotal]} empty={w.salesEmpty}>
            {buckets.map((b) => <tr key={b.start}><th scope="row">{dateRange(b.start, b.end, locale)}</th><td className="num">{formatInr(b.sales)}</td><td className="num">{formatInr(b.spend)}</td></tr>)}
          </ReportTable>
        </details>
      </>}
    </section>
  );
}

function ReportTable({ label, columns, empty, children }: { label: string; columns: string[]; empty: string; children: ReactNode[] }) {
  return children.length > 0 ? (
    <div className="w-table-scroll" tabIndex={0} role="region" aria-label={label}>
      <table className="w-table">
        <caption className="sr-only">{label}</caption>
        <thead><tr>{columns.map((column) => <th key={column} scope="col">{column}</th>)}</tr></thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  ) : <p className="w-empty">{empty}</p>;
}

function SearchField({ label, value, onChange }: { label: string; value: string; onChange: (value: string) => void }) {
  return <label className="d-search"><Search size={17} /><input type="search" aria-label={label} placeholder={label} value={value} onChange={(e) => onChange(e.target.value)} /></label>;
}

function DownloadReport({ label, name, rows, header }: { label: string; name: string; rows: (string | number)[][]; header: string[] }) {
  const download = () => {
    const url = URL.createObjectURL(new Blob([reportCsv([header, ...rows])], { type: "text/csv;charset=utf-8" }));
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = name;
    anchor.click();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
  };
  return <button className="btn btn-light btn-sm" type="button" onClick={download} disabled={!rows.length}><Download size={16} />{label}</button>;
}

export function Overview({ report, items, ledger, orders, href, lowStockAt }: {
  report: Report; items: Product[]; ledger: LedgerRow[]; orders: ShopOrder[];
  href: (tab: "sales" | "khaata" | "orders" | "inventory", low?: boolean) => string; lowStockAt: number;
}) {
  const { lang } = useI18n();
  const locale = lang === "hinglish" ? "en-IN" : `${lang}-IN`;
  const w = WORKSPACE[lang];
  const x = DASH2[lang];
  const low = items.filter((item) => isLowStock(item, lowStockAt)).sort((a, b) => a.stockQty - b.stockQty || a.nameEnglish.localeCompare(b.nameEnglish));
  const balances = khaataBalances(ledger);
  const statuses = ORDER_STATUSES.filter((status) => status !== "CANCELLED" || orders.some((order) => order.status === status));
  const other = orders.filter((order) => !(ORDER_STATUSES as readonly string[]).includes(order.status)).length;
  const orderCounts = statuses.map((status) => ({ status, count: orders.filter((order) => order.status === status).length }));

  return (
    <>
      <Metrics values={[
        { label: w.salesTotal, value: formatInr(report.sales), icon: <ArrowDownLeft size={18} />, href: href("sales") },
        { label: w.spendTotal, value: formatInr(report.spend), icon: <ArrowUpRight size={18} />, href: href("sales") },
        { label: x.khTotal, value: formatInr(totalOutstanding(balances)), icon: <BookOpen size={17} />, href: href("khaata"), hint: x.tabKhaata },
        { label: x.m2, value: low.length, icon: <Package size={18} />, href: href("inventory", true), hint: x.tabInventory },
      ]} />
      <div className="w-split">
        <Chart key={report.start} report={report} w={w} locale={locale} />
        <section className="w-panel">
          <PanelHeader title={w.stockAlert} href={low.length ? href("inventory", true) : undefined} action={w.reorder} />
          {low.length ? <ul className="w-stock-list">
            {low.slice(0, 5).map((item) => <li key={item.id}><span className="w-glyph"><Package size={17} /></span><span><strong>{item.nameEnglish}</strong><small>{item.category}</small></span><span className={`d-st ${item.stockQty <= 0 ? "out" : "low"}`}>{item.stockQty} {x.units[canonicalUnit(item.unit) as keyof typeof x.units] ?? item.unit}</span></li>)}
          </ul> : <p className="w-empty">{x.m2none}</p>}
        </section>
        <section className="w-panel">
          <PanelHeader title={w.activity} href={href("sales")} action={w.viewSales} />
          {report.transactions.length ? <ul className="w-activity">
            {report.transactions.slice(0, 5).map((row) => <li key={row.id}><span className="w-glyph">{row.entryType === "SALE" ? <ArrowDownLeft size={17} /> : <ArrowUpRight size={17} />}</span><span><strong>{row.description || row.partyName || cashLabel(row.entryType, w)}</strong><small>{cashLabel(row.entryType, w)} · {date(row.createdAtMs, locale)}</small></span><strong className="num">{formatInr(row.amountInr)}</strong></li>)}
          </ul> : <p className="w-empty">{w.salesEmpty}</p>}
        </section>
        <section className="w-panel">
          <PanelHeader title={w.orderStatus} href={href("orders")} action={w.viewOrders} />
          {orders.length ? <ul className="w-order-bars">
            {orderCounts.map(({ status, count }) => <li key={status}><span>{orderLabel(status, w)}</span><strong className="num">{count}</strong><meter aria-label={orderLabel(status, w)} value={count} max={orders.length} /></li>)}
            {other > 0 && <li><span>{w.otherStatuses}</span><strong className="num">{other}</strong><meter aria-label={w.otherStatuses} value={other} max={orders.length} /></li>}
          </ul> : <p className="w-empty">{w.ordersEmpty}</p>}
        </section>
      </div>
    </>
  );
}

export function Sales({ report }: { report: Report }) {
  const { lang } = useI18n();
  const w = WORKSPACE[lang];
  const locale = lang === "hinglish" ? "en-IN" : `${lang}-IN`;
  const [type, setType] = useState("");
  const [query, setQuery] = useState("");
  const visible = report.transactions.filter((row) =>
    (!type || type === row.entryType) && matches(query, row.description, row.partyName, row.invoiceNumber, row.paymentMode, cashLabel(row.entryType, w)));
  const columns = [w.transaction, w.date, w.type, w.payment, w.amount];

  return (
    <>
      <Metrics values={[
        { label: w.salesTotal, value: formatInr(report.sales), icon: <ArrowDownLeft size={18} /> },
        { label: w.spendTotal, value: formatInr(report.spend), icon: <ArrowUpRight size={18} /> },
        { label: w.transactions, value: report.transactions.length, icon: <ReceiptText size={17} /> },
      ]} />
      <Chart key={report.start} report={report} w={w} locale={locale} />
      <section className="w-panel">
        <PanelHeader title={w.transactions} />
        <div className="w-table-tools">
          <SearchField label={w.searchTransactions} value={query} onChange={setQuery} />
          <select className="w-select" aria-label={w.type} value={type} onChange={(e) => setType(e.target.value)}>
            <option value="">{w.allTypes}</option>{CASH_TYPES.map((t) => <option value={t} key={t}>{cashLabel(t, w)}</option>)}
          </select>
          <DownloadReport label={w.download} name="vyaparflow-transactions.csv" header={[...columns, w.customer, w.invoice]}
            rows={visible.map((r) => [r.description ?? "", isoDate(r.createdAtMs), cashLabel(r.entryType, w), r.paymentMode ?? "", r.amountInr, r.partyName, r.invoiceNumber ?? ""])} />
        </div>
        <ReportTable label={w.transactions} columns={columns} empty={w.salesEmpty}>
          {visible.map((row) => <tr key={row.id}><th scope="row">{row.description || cashLabel(row.entryType, w)}<small>{row.partyName || row.invoiceNumber}</small></th><td>{date(row.createdAtMs, locale, true)}</td><td>{cashLabel(row.entryType, w)}</td><td>{payment(row.paymentMode)}</td><td className="num">{formatInr(row.amountInr)}</td></tr>)}
        </ReportTable>
      </section>
    </>
  );
}

export function Orders({ orders }: { orders: ShopOrder[] }) {
  const { lang } = useI18n();
  const w = WORKSPACE[lang];
  const x = DASH2[lang];
  const locale = lang === "hinglish" ? "en-IN" : `${lang}-IN`;
  const [status, setStatus] = useState("");
  const [query, setQuery] = useState("");
  const statuses = [...new Set([...ORDER_STATUSES, ...orders.map((o) => o.status).filter(Boolean)])];
  const visible = orders.filter((row) => (!status || status === row.status) && matches(query, row.orderNumber, row.buyerName, row.buyerCity, row.productName, row.channel, row.trackingId));
  return (
    <>
      <Metrics values={[
        { label: w.allOrders, value: orders.length, icon: <ShoppingBag size={18} /> },
        { label: w.openOrders, value: orders.filter((o) => o.status === "NEW" || o.status === "PICKUP_SCHEDULED" || o.status === "DISPATCHED").length, icon: <Truck size={18} /> },
        { label: w.delivered, value: orders.filter((o) => o.status === "DELIVERED").length, icon: <CircleCheck size={18} /> },
      ]} />
      <section className="w-panel">
        <PanelHeader title={w.allOrders} />
        <div className="w-table-tools">
          <SearchField label={w.searchOrders} value={query} onChange={setQuery} />
          <select className="w-select" aria-label={x.th.status} value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">{w.allStatuses}</option>{statuses.map((s) => <option value={s} key={s}>{orderLabel(s, w)}</option>)}
          </select>
        </div>
        <ReportTable label={w.orders} columns={[w.order, w.customer, w.channel, x.th.product, x.th.status, w.tracking, w.amount]} empty={w.ordersEmpty}>
          {visible.map((row) => <tr key={row.id}>
            <th scope="row">{row.orderNumber || row.id}<small>{date(row.createdAtMs, locale, true)}</small></th>
            <td>{row.buyerName || "—"}<small>{row.buyerCity}</small></td>
            <td>{row.channel || "—"}</td>
            <td>{row.productName || "—"}<small>{row.quantity > 0 && `${w.quantity} ${row.quantity}`}</small></td>
            <td><span className={`d-st ${row.status === "DELIVERED" ? "ok" : row.status === "CANCELLED" ? "out" : "low"}`}>{orderLabel(row.status, w)}</span></td>
            <td>{row.trackingId || row.courierPartner || "—"}<small>{[row.trackingId && row.courierPartner, row.pickupSlot].filter(Boolean).join(" · ")}</small></td>
            <td className="num">{formatInr(row.totalAmountInr)}<small>{payment(row.paymentMode)}</small></td>
          </tr>)}
        </ReportTable>
      </section>
    </>
  );
}

export function Gst({ report }: { report: Report }) {
  const { lang } = useI18n();
  const w = WORKSPACE[lang];
  const locale = lang === "hinglish" ? "en-IN" : `${lang}-IN`;
  const [query, setQuery] = useState("");
  const visible = report.invoices.filter((row) => matches(query, row.invoiceNumber, row.hsnCode, row.partyName, row.description));
  const columns = [w.invoice, w.date, w.customer, "HSN", "GST", w.amount];
  return (
    <>
      <Metrics values={[
        { label: w.salesTotal, value: formatInr(report.sales) },
        { label: w.saleGst, value: report.gstRecorded ? formatInr(report.salesGst) : "—", hint: fmt(w.gstCoverage, { n: report.gstRecorded, total: report.invoices.length }) },
        { label: w.purchaseGst, value: report.transactions.some((r) => r.entryType === "PURCHASE" && r.gstAmountInr !== undefined) ? formatInr(report.purchaseGst) : "—" },
      ]} />
      <section className="w-panel">
        <PanelHeader title={w.invoices}><p>{dateRange(report.start, report.end, locale)} · IST</p></PanelHeader>
        <div className="w-table-tools">
          <SearchField label={w.searchTransactions} value={query} onChange={setQuery} />
          <DownloadReport label={w.download} name="vyaparflow-gst-sales.csv" header={columns}
            rows={visible.map((r) => [r.invoiceNumber ?? "", isoDate(r.createdAtMs), r.partyName, r.hsnCode ?? "", r.gstAmountInr ?? "", r.amountInr])} />
        </div>
        <ReportTable label={w.invoices} columns={columns} empty={w.gstEmpty}>
          {visible.map((row) => <tr key={row.id}><th scope="row">{row.invoiceNumber || "—"}<small>{row.description}</small></th><td>{date(row.createdAtMs, locale, true)}</td><td>{row.partyName || "—"}</td><td>{row.hsnCode || "—"}</td><td className="num">{row.gstAmountInr === undefined ? "—" : formatInr(row.gstAmountInr)}</td><td className="num">{formatInr(row.amountInr)}</td></tr>)}
        </ReportTable>
      </section>
    </>
  );
}

type CreditAction = { kind: CreditChange["kind"]; row: LedgerRow };
type ChangeCredit = (row: LedgerRow, change: CreditChange) => Promise<void>;

function CreditDialog({ action, onClose, onSave }: { action: CreditAction; onClose: () => void; onSave: ChangeCredit }) {
  const { lang } = useI18n();
  const w = WORKSPACE[lang];
  const d = DASH[lang];
  const x = DASH2[lang];
  const { row, kind } = action;
  const [partyName, setPartyName] = useState(row.partyName);
  const [description, setDescription] = useState(row.description ?? "");
  const [amount, setAmount] = useState(String(row.amountInr));
  const [method, setMethod] = useState<KhaataPayment>(row.paymentMode === "UPI" || row.paymentMode === "BANK" ? row.paymentMode : "CASH");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const title = kind === "edit" ? w.editCredit : kind === "paid" ? w.markPaid : w.deleteCredit;

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (busy) return;
    if (kind === "edit" && (!partyName.trim() || !description.trim() || (!row.settled && !/^\d+(?:[.,]\d{1,2})?$/.test(amount.trim())))) {
      setError(w.creditInvalid);
      return;
    }
    setError("");
    setBusy(true);
    try {
      await onSave(row, kind === "paid" ? { kind, paymentMode: method }
        : kind === "edit" ? { kind, partyName, description, amountInr: row.settled ? row.amountInr : Number(amount.trim().replace(",", ".")) }
        : { kind });
    } catch (cause) {
      const code = cause instanceof Error ? cause.message : "";
      setError(code === "credit-changed" ? w.creditChanged : code === "credit-invalid" ? w.creditInvalid : d.st.writeError);
      setBusy(false);
    }
  };

  return <Modal label={title} onClose={onClose} busy={busy}>
    <form className="d-form" onSubmit={submit}>
      <h2>{title}</h2>
      <p className="w-credit-summary"><strong>{row.partyName}</strong><strong className="num">{formatInr(row.amountInr)}</strong></p>
      {kind === "edit" && <>
        <label>{w.customer}<input disabled={busy} maxLength={80} value={partyName} onChange={(e) => setPartyName(e.target.value)} /></label>
        <label>{w.description}<input disabled={busy} maxLength={240} value={description} onChange={(e) => setDescription(e.target.value)} /></label>
        {!row.settled && <label>{w.amount}<input disabled={busy} inputMode="decimal" maxLength={12} value={amount} onChange={(e) => setAmount(e.target.value)} /></label>}
      </>}
      {kind === "paid" && <>
        <p className="d-hint">{w.paidBody}</p>
        <label>{w.payment}<select disabled={busy} value={method} onChange={(e) => setMethod(e.target.value as KhaataPayment)}>
          {PAYMENT_METHODS.map((value) => <option key={value} value={value}>{value === "CASH" ? w.cash : value === "BANK" ? w.bank : value}</option>)}
        </select></label>
      </>}
      {kind === "delete" && <p className="d-hint">{w.deleteCreditBody}</p>}
      {error && <p role="alert" className="d-fe">{error}</p>}
      <div className="d-actions">
        <button type="button" className="btn btn-light btn-sm" onClick={onClose} disabled={busy}>{d.m.cancel}</button>
        <button type="submit" className={`btn ${kind === "delete" ? "btn-danger" : "btn-primary"} btn-sm`} disabled={busy}>
          {busy ? x.form.saving : kind === "edit" ? d.m.save : title}
        </button>
      </div>
    </form>
  </Modal>;
}

export function Khaata({ ledger, changeCredit, onToast, offline }: { ledger: LedgerRow[]; changeCredit: ChangeCredit; onToast: (message: string) => void; offline: boolean }) {
  const { lang } = useI18n();
  const x = DASH2[lang];
  const d = DASH[lang];
  const w = WORKSPACE[lang];
  const locale = lang === "hinglish" ? "en-IN" : `${lang}-IN`;
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("all");
  const [action, setAction] = useState<CreditAction | null>(null);
  const close = useCallback(() => setAction(null), []);
  const balances = useMemo(() => khaataBalances(ledger), [ledger]);
  const visible = balances.filter((row) => matches(query, row.party));
  const credit = ledger.filter((row) => isCredit(row) && (status === "all" || row.settled === (status === "paid"))
    && matches(query, row.partyName, row.description));
  return (
    <>
      <Metrics values={[
        { label: x.khTotal, value: formatInr(totalOutstanding(balances)), icon: <BookOpen size={17} /> },
        { label: x.khCustomers, value: balances.length },
      ]} />
      <div className="w-table-tools"><SearchField label={w.searchCredit} value={query} onChange={setQuery} /></div>
      <section className="w-panel">
        <PanelHeader title={x.khTitle} />
        <ReportTable label={x.khTitle} columns={[w.customer, w.date, x.khTotal]} empty={balances.length ? d.empty : x.khEmpty}>
          {visible.map((b) => <tr key={b.party}><th scope="row">{b.party}<small>{fmt(x.khEntries, { n: b.entries })}</small></th><td>{date(b.lastAtMs, locale, true)}</td><td className="num">{formatInr(b.owedInr)}</td></tr>)}
        </ReportTable>
      </section>
      <section className="w-panel">
        <PanelHeader title={w.creditActivity} />
        <div className="w-table-tools">
          <select className="w-select" aria-label={w.creditFilter} value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="all">{w.allStatuses}</option><option value="open">{w.outstanding}</option><option value="paid">{w.settled}</option>
          </select>
        </div>
        <ReportTable label={w.creditActivity} columns={[w.transaction, w.date, w.type, w.payment, x.th.status, w.amount, x.th.actions]} empty={w.salesEmpty}>
          {credit.map((row) => <tr key={row.id}>
            <th scope="row">{row.partyName || "—"}<small>{row.description}</small></th>
            <td>{date(row.createdAtMs, locale, true)}</td>
            <td>{row.entryType === "UDHAAR_GIVEN" ? w.creditGiven : w.creditReceived}</td>
            <td>{row.paymentMode === "CASH" ? w.cash : row.paymentMode === "BANK" ? w.bank : payment(row.paymentMode)}</td>
            <td><span className={`d-st ${row.settled ? "ok" : "low"}`}>{row.settled ? w.settled : w.outstanding}</span></td>
            <td className="num w-credit-amount">{formatInr(row.amountInr)}</td>
            <td><div className="w-credit-actions">
              {!row.settled && <button type="button" className="btn btn-light btn-sm" disabled={offline} onClick={() => setAction({ kind: "paid", row })}>{w.markPaid}</button>}
              <button type="button" className="d-ico" disabled={offline} aria-label={`${w.editCredit} · ${row.partyName}`} title={w.editCredit} onClick={() => setAction({ kind: "edit", row })}><Pencil size={16} /></button>
              <button type="button" className="d-ico danger" disabled={offline} aria-label={`${w.deleteCredit} · ${row.partyName}`} title={w.deleteCredit} onClick={() => setAction({ kind: "delete", row })}><Trash2 size={16} /></button>
            </div></td>
          </tr>)}
        </ReportTable>
      </section>
      {action && <CreditDialog action={action} onClose={close} onSave={async (row, change) => {
        await changeCredit(row, change);
        close();
        onToast(change.kind === "edit" ? w.creditSaved : change.kind === "paid" ? w.paymentSaved : w.creditDeleted);
      }} />}
    </>
  );
}
