'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';

gsap.registerPlugin(ScrollTrigger);
import {
  ArrowLeft,
  Check,
  Mic,
  Minus,
  Pencil,
  Plus,
  RefreshCw,
  Search,
  Share2,
  Smartphone,
  Timer,
  Trash2,
  UserCheck,
  LogOut,
  Menu,
  X,
} from 'lucide-react';
import type {
  AuthSession,
  CatalogProduct,
  ConnectionStatus,
  PreferredDialect,
  ProductCategory,
  RehearsalRun,
  ShopProfile,
  SyncEvent,
} from '../types/vyapar';
import { HINGLISH_VOICE_PROMPTS } from '../data/fixtures';
import {
  computeCatalogMetrics,
  formatInr,
  parseHinglishVoiceInput,
  queryLowStockItems,
  validateProductDraft,
  validateShopSetup,
} from '../lib/vyaparLogic';

type WorkspaceTab = 'catalog' | 'rehearsal' | 'settings';

interface WorkspaceViewProps {
  session: AuthSession;
  shop: ShopProfile;
  products: CatalogProduct[];
  syncEvents: SyncEvent[];
  rehearsalRuns: RehearsalRun[];
  connectionStatus: ConnectionStatus;
  queuedCount: number;
  onChangeConnectionStatus: (status: ConnectionStatus) => void;
  onFlushQueuedWrites: () => void;
  onBackToLanding: () => void;
  onOpenAuthModal: () => void;
  onSignOut: () => void;
  onSaveProduct: (product: CatalogProduct, origin: 'android' | 'web') => void;
  onAdjustStock: (productId: string, delta: number, origin: 'android' | 'web') => void;
  onDeleteProduct: (productId: string) => void;
  onUpdateShopProfile: (updates: Partial<ShopProfile>) => void;
  onOpenAddModal: () => void;
  onOpenEditModal: (product: CatalogProduct) => void;
  onOpenShareModal: (product: CatalogProduct) => void;
  onAddRehearsalRun: (run: RehearsalRun) => void;
}

const DIALECTS: PreferredDialect[] = [
  'Hinglish (hi-IN / en-IN)',
  'Hindi (hi-IN)',
  'Marathi (mr-IN)',
  'Tamil (ta-IN)',
  'English (en-IN)',
];

export function WorkspaceView({
  session,
  shop,
  products,
  syncEvents,
  rehearsalRuns,
  connectionStatus,
  queuedCount,
  onChangeConnectionStatus,
  onFlushQueuedWrites,
  onBackToLanding,
  onOpenAuthModal,
  onSignOut,
  onSaveProduct,
  onAdjustStock,
  onDeleteProduct,
  onUpdateShopProfile,
  onOpenAddModal,
  onOpenEditModal,
  onOpenShareModal,
  onAddRehearsalRun,
}: WorkspaceViewProps) {
  const workspaceRef = useRef<HTMLDivElement>(null);
  const [activeTab, setActiveTab] = useState<WorkspaceTab>('catalog');
  const [mobileSidebarOpen, setMobileSidebarOpen] = useState(false);
  const [androidOpen, setAndroidOpen] = useState(true);

  useEffect(() => {
    const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (prefersReducedMotion || !workspaceRef.current) return;

    const ctx = gsap.context(() => {
      gsap.fromTo(
        '.ws-kpi-parallax',
        { y: 0 },
        {
          y: -10,
          ease: 'none',
          scrollTrigger: {
            trigger: workspaceRef.current,
            start: 'top top',
            end: '+=420',
            scrub: true,
          },
        }
      );

      gsap.fromTo(
        '.ws-android-parallax',
        { y: 0 },
        {
          y: -16,
          ease: 'none',
          scrollTrigger: {
            trigger: workspaceRef.current,
            start: 'top top',
            end: '+=600',
            scrub: true,
          },
        }
      );
    }, workspaceRef);

    return () => ctx.revert();
  }, [activeTab]);

  // Catalog search & filter
  const [searchQuery, setSearchQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState<string>('All');
  const [lowStockReadback, setLowStockReadback] = useState<string | null>(null);

  // Android companion voice capture state
  const [androidTranscript, setAndroidTranscript] = useState(
    HINGLISH_VOICE_PROMPTS[0].transcript
  );
  const parsedAndroid = useMemo(
    () => parseHinglishVoiceInput(androidTranscript),
    [androidTranscript]
  );
  const [androidDraftName, setAndroidDraftName] = useState(parsedAndroid.nameEnglish);
  const [androidDraftPrice, setAndroidDraftPrice] = useState(String(parsedAndroid.priceInr));
  const [androidDraftStock, setAndroidDraftStock] = useState(String(parsedAndroid.stockQty));
  const [androidSavedBanner, setAndroidSavedBanner] = useState<string | null>(null);

  useEffect(() => {
    setAndroidDraftName(parsedAndroid.nameEnglish);
    setAndroidDraftPrice(String(parsedAndroid.priceInr));
    setAndroidDraftStock(String(parsedAndroid.stockQty));
  }, [parsedAndroid]);

  // Shop settings form state
  const [shopNameInput, setShopNameInput] = useState(shop.shopName);
  const [ownerNameInput, setOwnerNameInput] = useState(shop.ownerName);
  const [cityInput, setCityInput] = useState(shop.city);
  const [dialectInput, setDialectInput] = useState<PreferredDialect>(shop.preferredDialect);
  const [settingsErrors, setSettingsErrors] = useState<Record<string, string>>({});
  const [settingsSavedMsg, setSettingsSavedMsg] = useState<string | null>(null);

  useEffect(() => {
    setShopNameInput(shop.shopName);
    setOwnerNameInput(shop.ownerName);
    setCityInput(shop.city);
    setDialectInput(shop.preferredDialect);
  }, [shop]);

  // Timed Rehearsal Benchmark State
  const [voiceTimerRunning, setVoiceTimerRunning] = useState(false);
  const [voiceElapsed, setVoiceElapsed] = useState(0);
  const [voiceBenchTranscript, setVoiceBenchTranscript] = useState(
    'Ek Maheshwari cotton stole slate border, nau sau pachaas rupaye, saat piece'
  );
  const [voiceBenchPrice, setVoiceBenchPrice] = useState('950');

  const [manualTimerRunning, setManualTimerRunning] = useState(false);
  const [manualElapsed, setManualElapsed] = useState(0);
  const [manualName, setManualName] = useState('');
  const [manualRegional, setManualRegional] = useState('');
  const [manualPrice, setManualPrice] = useState('');
  const [manualStock, setManualStock] = useState('');
  const [manualCategory, setManualCategory] = useState<ProductCategory>('Sarees');
  const [manualErrors, setManualErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    if (!voiceTimerRunning) return;
    const id = window.setInterval(() => {
      setVoiceElapsed((t) => Number((t + 0.1).toFixed(1)));
    }, 100);
    return () => window.clearInterval(id);
  }, [voiceTimerRunning]);

  useEffect(() => {
    if (!manualTimerRunning) return;
    const id = window.setInterval(() => {
      setManualElapsed((t) => Number((t + 0.1).toFixed(1)));
    }, 100);
    return () => window.clearInterval(id);
  }, [manualTimerRunning]);

  const metrics = useMemo(() => computeCatalogMetrics(products, 5), [products]);

  const filteredProducts = useMemo(() => {
    return products.filter((item) => {
      if (categoryFilter === 'Low Stock' && item.stockQty > 5) return false;
      if (
        categoryFilter !== 'All' &&
        categoryFilter !== 'Low Stock' &&
        item.category !== categoryFilter
      ) {
        return false;
      }
      if (!searchQuery.trim()) return true;
      const q = searchQuery.toLowerCase();
      return (
        item.nameEnglish.toLowerCase().includes(q) ||
        item.nameRegional.toLowerCase().includes(q) ||
        item.id.toLowerCase().includes(q)
      );
    });
  }, [products, categoryFilter, searchQuery]);

  const handleRunLowStockQuery = () => {
    const result = queryLowStockItems(products, 'Kaunsa maal 5 se kam hai?');
    setCategoryFilter('Low Stock');
    setSearchQuery('');
    setLowStockReadback(result.readback);
  };

  const handleAndroidConfirm = (e: React.FormEvent) => {
    e.preventDefault();
    const price = Math.max(1, Number.parseInt(androidDraftPrice, 10) || parsedAndroid.priceInr);
    const stock = Math.max(0, Number.parseInt(androidDraftStock, 10) || 0);
    const newProduct: CatalogProduct = {
      id: `sku_android_${Date.now().toString(36)}`,
      nameEnglish: androidDraftName.trim() || parsedAndroid.nameEnglish,
      nameRegional: parsedAndroid.nameRegional,
      priceInr: price,
      stockQty: stock,
      category: parsedAndroid.category,
      unit: parsedAndroid.unit,
      source: 'Android Voice',
      draftTranscript: androidTranscript,
      updatedAt: new Date().toISOString(),
    };
    onSaveProduct(newProduct, 'android');
    setAndroidSavedBanner(
      connectionStatus === 'reconnecting'
        ? `Queued offline write (${newProduct.id})`
        : `Saved & synced ${newProduct.id}`
    );
    window.setTimeout(() => setAndroidSavedBanner(null), 3500);
  };

  const handleSaveSettings = (e: React.FormEvent) => {
    e.preventDefault();
    const validation = validateShopSetup({
      shopName: shopNameInput,
      ownerName: ownerNameInput,
      city: cityInput,
      preferredDialect: dialectInput,
    });
    if (Object.keys(validation).length > 0) {
      setSettingsErrors(validation);
      return;
    }
    setSettingsErrors({});
    onUpdateShopProfile({
      shopName: shopNameInput.trim(),
      ownerName: ownerNameInput.trim(),
      city: cityInput.trim(),
      preferredDialect: dialectInput,
      onboardingCompleted: true,
      updatedAt: new Date().toISOString(),
    });
    setSettingsSavedMsg('Shop profile updated across Web & connected Android clients.');
    window.setTimeout(() => setSettingsSavedMsg(null), 3500);
  };

  const handleFinishVoiceRehearsal = () => {
    const parsedBench = parseHinglishVoiceInput(voiceBenchTranscript);
    const duration = voiceElapsed > 0 ? voiceElapsed : 6.2;
    setVoiceTimerRunning(false);
    const finalPrice = Math.max(1, Number.parseInt(voiceBenchPrice, 10) || parsedBench.priceInr);
    onSaveProduct(
      {
        id: `sku_bench_v_${Date.now().toString(36)}`,
        nameEnglish: parsedBench.nameEnglish,
        nameRegional: parsedBench.nameRegional,
        priceInr: finalPrice,
        stockQty: parsedBench.stockQty,
        category: parsedBench.category,
        unit: parsedBench.unit,
        source: 'Android Voice',
        draftTranscript: voiceBenchTranscript,
        updatedAt: new Date().toISOString(),
      },
      'android'
    );
    onAddRehearsalRun({
      id: `run_v_${Date.now().toString(36)}`,
      mode: 'voice',
      durationSeconds: duration,
      skuName: parsedBench.nameEnglish,
      timestamp: new Date().toISOString(),
    });
    setVoiceElapsed(0);
  };

  const handleFinishManualRehearsal = (e: React.FormEvent) => {
    e.preventDefault();
    const priceNum = Number.parseFloat(manualPrice);
    const stockNum = Number.parseInt(manualStock, 10);
    const validation = validateProductDraft({
      nameEnglish: manualName,
      priceInr: priceNum,
      stockQty: Number.isNaN(stockNum) ? -1 : stockNum,
    });
    if (Object.keys(validation).length > 0) {
      setManualErrors(validation);
      return;
    }
    setManualErrors({});
    const duration = manualElapsed > 0 ? manualElapsed : 18.5;
    setManualTimerRunning(false);
    onSaveProduct(
      {
        id: `sku_bench_m_${Date.now().toString(36)}`,
        nameEnglish: manualName.trim(),
        nameRegional: manualRegional.trim() || manualName.trim(),
        priceInr: Math.round(priceNum),
        stockQty: stockNum,
        category: manualCategory,
        unit: manualCategory === 'Yardage' ? 'meters' : 'pcs',
        source: 'Web Edit',
        updatedAt: new Date().toISOString(),
      },
      'web'
    );
    onAddRehearsalRun({
      id: `run_m_${Date.now().toString(36)}`,
      mode: 'manual',
      durationSeconds: duration,
      skuName: manualName.trim(),
      timestamp: new Date().toISOString(),
    });
    setManualName('');
    setManualRegional('');
    setManualPrice('');
    setManualStock('');
    setManualElapsed(0);
  };

  const activeTabTitle =
    activeTab === 'catalog'
      ? 'Catalog & Stock'
      : activeTab === 'rehearsal'
        ? 'Voice vs Manual Benchmark'
        : 'Shop Settings';

  const sidebarContent = (
    <div className="flex h-full flex-col justify-between bg-white p-5">
      <div>
        <div className="flex items-center justify-between border-b border-neutral-200 pb-4">
          <span className="text-base font-semibold tracking-tight text-neutral-950">
            VyaparFlow
          </span>
          <button
            type="button"
            onClick={onBackToLanding}
            className="inline-flex items-center gap-1 text-xs font-medium text-neutral-500 hover:text-neutral-950 cursor-pointer"
          >
            <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
            Site
          </button>
        </div>

        <div className="mt-5 border-b border-neutral-200 pb-4">
          <div className="text-xs text-neutral-500">
            {session.mode === 'guest' ? 'Sample Shop · Synthetic Data' : 'Connected Merchant'}
          </div>
          <div className="mt-1 text-sm font-semibold text-neutral-950">{shop.shopName}</div>
          <div className="mt-0.5 text-xs text-neutral-500">{shop.city}</div>
        </div>

        <nav aria-label="Workspace sections" className="mt-5 space-y-1">
          {[
            { id: 'catalog' as const, label: 'Catalog & Stock' },
            { id: 'rehearsal' as const, label: 'Voice Benchmark' },
            { id: 'settings' as const, label: 'Shop Settings' },
          ].map((tab) => {
            const active = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => {
                  setActiveTab(tab.id);
                  setMobileSidebarOpen(false);
                }}
                className={`flex w-full items-center justify-between px-3 py-2.5 text-left text-sm font-medium transition-colors cursor-pointer ${
                  active
                    ? 'bg-neutral-950 text-white'
                    : 'text-neutral-700 hover:bg-neutral-100 hover:text-neutral-950'
                }`}
              >
                <span>{tab.label}</span>
              </button>
            );
          })}
        </nav>

        <div className="mt-8 border-t border-neutral-200 pt-5">
          <div className="text-xs font-medium text-neutral-500">Sync Feed</div>
          {syncEvents.length === 0 ? (
            <p className="mt-2 text-xs text-neutral-400">
              No live events yet. Edit on web or confirm from Android.
            </p>
          ) : (
            <ul className="mt-2 space-y-2.5">
              {syncEvents.slice(0, 4).map((ev) => (
                <li key={ev.id} className="border-b border-neutral-100 pb-2 text-xs">
                  <div className="font-medium text-neutral-900">{ev.summary}</div>
                  <div className="mt-0.5 text-neutral-500 tabular-nums">
                    {ev.origin === 'android' ? 'Android' : 'Web'} · {ev.documentId}
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>

      <div className="space-y-2 border-t border-neutral-200 pt-4">
        <div className="text-xs text-neutral-500 truncate">{session.email}</div>
        <button
          type="button"
          onClick={onOpenAuthModal}
          className="flex w-full items-center justify-center gap-2 border border-neutral-300 bg-white px-3 py-2 text-xs font-medium text-neutral-950 hover:border-neutral-950 cursor-pointer"
        >
          <UserCheck className="h-3.5 w-3.5" aria-hidden="true" />
          Switch Account
        </button>
        {session.mode === 'authenticated' && (
          <button
            type="button"
            onClick={onSignOut}
            className="flex w-full items-center justify-center gap-2 border border-neutral-200 bg-neutral-50 px-3 py-2 text-xs font-medium text-neutral-700 hover:text-neutral-950 cursor-pointer"
          >
            <LogOut className="h-3.5 w-3.5" aria-hidden="true" />
            Sign Out
          </button>
        )}
      </div>
    </div>
  );

  return (
    <div ref={workspaceRef} className="flex min-h-screen bg-white text-neutral-950">
      {/* Desktop Sidebar */}
      <aside className="hidden w-60 shrink-0 border-r border-neutral-200 lg:block">
        <div className="sticky top-0 h-screen overflow-y-auto">{sidebarContent}</div>
      </aside>

      {/* Mobile Sidebar Overlay */}
      {mobileSidebarOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="w-72 border-r border-neutral-200 bg-white">{sidebarContent}</div>
          <button
            type="button"
            aria-label="Close workspace navigation"
            onClick={() => setMobileSidebarOpen(false)}
            className="flex-1 bg-neutral-950/50"
          />
        </div>
      )}

      {/* Main Workspace */}
      <div className="flex min-w-0 flex-1 flex-col">
        {/* Top Breadcrumb Bar */}
        <header className="sticky top-0 z-30 flex items-center justify-between gap-4 border-b border-neutral-200 bg-white px-4 py-3.5 sm:px-6">
          <div className="flex min-w-0 items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileSidebarOpen(true)}
              aria-label="Open workspace navigation"
              className="flex h-9 w-9 items-center justify-center border border-neutral-200 text-neutral-950 lg:hidden cursor-pointer"
            >
              {mobileSidebarOpen ? <X className="h-4 w-4" /> : <Menu className="h-4 w-4" />}
            </button>
            <div className="truncate text-sm text-neutral-500">
              <span>Workspace</span>
              <span className="mx-1.5 text-neutral-300">/</span>
              <span className="font-medium text-neutral-950">{shop.shopName}</span>
              <span className="mx-1.5 hidden text-neutral-300 sm:inline">/</span>
              <span className="hidden text-neutral-600 sm:inline">{activeTabTitle}</span>
            </div>
          </div>

          <div className="flex items-center gap-2.5 shrink-0">
            <button
              type="button"
              onClick={() => setAndroidOpen((prev) => !prev)}
              aria-pressed={androidOpen}
              className={`inline-flex items-center gap-2 whitespace-nowrap border px-3 py-2 text-xs font-medium transition-colors cursor-pointer ${
                androidOpen
                  ? 'border-neutral-950 bg-neutral-100 text-neutral-950'
                  : 'border-neutral-300 bg-white text-neutral-700 hover:border-neutral-950'
              }`}
            >
              <Smartphone className="h-3.5 w-3.5" aria-hidden="true" />
              <span className="hidden sm:inline">Android Bridge</span>
            </button>
            <button
              type="button"
              onClick={onOpenAddModal}
              className="inline-flex items-center gap-1.5 whitespace-nowrap bg-neutral-950 px-3.5 py-2 text-xs font-medium text-white hover:bg-neutral-800 cursor-pointer"
            >
              <Plus className="h-3.5 w-3.5" aria-hidden="true" />
              Add Entry
            </button>
          </div>
        </header>

        {/* Workspace Content Grid */}
        <div className="flex-1 p-4 sm:p-6">
          <div className="mx-auto max-w-7xl">
            {/* Connection & Sync State Bar */}
            <div className="mb-6 flex flex-wrap items-center justify-between gap-4 border-b border-neutral-200 pb-4">
              <div className="text-xs text-neutral-600">
                <span>
                  Firestore Scope:{' '}
                  <strong className="font-medium text-neutral-950">{session.uid}</strong>
                </span>
                <span className="mx-2 text-neutral-300">·</span>
                <span>
                  Connection:{' '}
                  <strong className="font-medium text-neutral-950 capitalize">
                    {connectionStatus === 'reconnecting' ? 'Reconnecting / Cached (stale)' : connectionStatus}
                  </strong>
                </span>
                {queuedCount > 0 && (
                  <>
                    <span className="mx-2 text-neutral-300">·</span>
                    <span className="font-medium text-neutral-950 tabular-nums">
                      {queuedCount} queued offline write{queuedCount === 1 ? '' : 's'}
                    </span>
                  </>
                )}
              </div>

              <div className="flex flex-wrap items-center gap-1 border border-neutral-200 bg-neutral-50 p-1">
                {(['live', 'loading', 'reconnecting', 'error'] as ConnectionStatus[]).map(
                  (stateOption) => (
                    <button
                      key={stateOption}
                      type="button"
                      onClick={() => onChangeConnectionStatus(stateOption)}
                      className={`px-2.5 py-1 text-xs font-medium capitalize transition-colors cursor-pointer ${
                        connectionStatus === stateOption
                          ? 'bg-neutral-950 text-white'
                          : 'text-neutral-600 hover:text-neutral-950'
                      }`}
                    >
                      {stateOption}
                    </button>
                  )
                )}
              </div>
            </div>

            {connectionStatus === 'reconnecting' && (
              <div className="mb-6 flex flex-wrap items-center justify-between gap-4 border border-neutral-950 bg-neutral-50 p-4 text-sm">
                <div>
                  <span className="font-semibold text-neutral-950">
                    Reconnecting to shared shop stream.
                  </span>{' '}
                  <span className="text-neutral-600">
                    Android captures queue safely and merge by document ID without duplicating SKUs.
                  </span>
                </div>
                <button
                  type="button"
                  onClick={onFlushQueuedWrites}
                  className="inline-flex items-center gap-1.5 whitespace-nowrap bg-neutral-950 px-3.5 py-2 text-xs font-medium text-white hover:bg-neutral-800 cursor-pointer"
                >
                  <RefreshCw className="h-3.5 w-3.5" aria-hidden="true" />
                  Reconnect &amp; Sync ({queuedCount})
                </button>
              </div>
            )}

            {connectionStatus === 'error' && (
              <div className="mb-6 flex flex-wrap items-center justify-between gap-4 border border-neutral-950 bg-neutral-950 p-4 text-sm text-white">
                <div>
                  <span className="font-semibold">Sync interrupted.</span>{' '}
                  <span className="text-neutral-300">
                    Unable to reach merchant catalog endpoint for {session.uid}.
                  </span>
                </div>
                <button
                  type="button"
                  onClick={() => onChangeConnectionStatus('live')}
                  className="border border-white bg-white px-3.5 py-1.5 text-xs font-medium text-neutral-950 hover:bg-neutral-200 cursor-pointer"
                >
                  Retry Connection
                </button>
              </div>
            )}

            <div className="grid grid-cols-1 gap-6 xl:grid-cols-12">
              {/* Left Primary Workspace Area */}
              <div className={androidOpen ? 'xl:col-span-8' : 'xl:col-span-12'}>
                {activeTab === 'catalog' && (
                  <div>
                    {/* 4-column KPI Strip */}
                    <div className="ws-kpi-parallax grid grid-cols-2 border border-neutral-200 will-change-transform sm:grid-cols-4">
                      <div className="border-b border-r border-neutral-200 p-4 sm:border-b-0">
                        <div className="text-xs text-neutral-500">Catalog SKUs</div>
                        <div className="mt-1.5 text-2xl font-semibold tabular-nums text-neutral-950">
                          {metrics.totalSkus}
                        </div>
                      </div>
                      <div className="border-b border-neutral-200 p-4 sm:border-b-0 sm:border-r">
                        <div className="text-xs text-neutral-500">Units on Hand</div>
                        <div className="mt-1.5 text-2xl font-semibold tabular-nums text-neutral-950">
                          {metrics.totalUnits}
                        </div>
                      </div>
                      <div className="border-r border-neutral-200 p-4">
                        <div className="text-xs text-neutral-500">Catalog Value</div>
                        <div className="mt-1.5 text-2xl font-semibold tabular-nums text-neutral-950">
                          {formatInr(metrics.inventoryValueInr)}
                        </div>
                      </div>
                      <div className="p-4">
                        <div className="text-xs text-neutral-500">Low Stock (&le; 5)</div>
                        <div className="mt-1.5 text-2xl font-semibold tabular-nums text-neutral-950">
                          {metrics.lowStockCount}
                        </div>
                      </div>
                    </div>

                    {/* Search, Filters & Spoken Low-Stock Query */}
                    <div className="mt-6 flex flex-col gap-4 border-b border-neutral-200 pb-5 sm:flex-row sm:items-center sm:justify-between">
                      <div className="relative flex-1 max-w-md">
                        <Search
                          className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-neutral-400"
                          aria-hidden="true"
                        />
                        <label htmlFor="catalog-search" className="sr-only">
                          Search catalog entries
                        </label>
                        <input
                          id="catalog-search"
                          type="search"
                          value={searchQuery}
                          onChange={(e) => setSearchQuery(e.target.value)}
                          placeholder="Search item, Hindi script, or SKU ID"
                          className="w-full border border-neutral-300 bg-white py-2 pl-9 pr-3 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                        />
                      </div>

                      <button
                        type="button"
                        onClick={handleRunLowStockQuery}
                        className="inline-flex items-center justify-center gap-2 whitespace-nowrap border border-neutral-950 bg-white px-3.5 py-2 text-xs font-medium text-neutral-950 hover:bg-neutral-950 hover:text-white transition-colors cursor-pointer"
                      >
                        <Mic className="h-3.5 w-3.5" aria-hidden="true" />
                        Spoken Low-Stock Query
                      </button>
                    </div>

                    {lowStockReadback && (
                      <div className="mt-4 flex items-center justify-between gap-4 border border-neutral-200 bg-neutral-50 px-4 py-3 text-xs">
                        <div>
                          <span className="font-semibold text-neutral-950">
                            Voice Query (&ldquo;Kaunsa maal 5 se kam hai?&rdquo;):
                          </span>{' '}
                          <span className="text-neutral-700">{lowStockReadback}</span>
                        </div>
                        <button
                          type="button"
                          onClick={() => {
                            setLowStockReadback(null);
                            setCategoryFilter('All');
                          }}
                          className="whitespace-nowrap font-medium text-neutral-950 underline underline-offset-4 cursor-pointer"
                        >
                          Reset Filter
                        </button>
                      </div>
                    )}

                    <div className="mt-4 flex flex-wrap items-center gap-1.5">
                      {['All', 'Sarees', 'Dupattas', 'Stoles', 'Yardage', 'Low Stock'].map(
                        (cat) => (
                          <button
                            key={cat}
                            type="button"
                            aria-pressed={categoryFilter === cat}
                            onClick={() => {
                              setCategoryFilter(cat);
                              if (cat !== 'Low Stock') setLowStockReadback(null);
                            }}
                            className={`whitespace-nowrap px-3 py-1.5 text-xs font-medium cursor-pointer ${
                              categoryFilter === cat
                                ? 'bg-neutral-950 text-white'
                                : 'bg-neutral-100 text-neutral-700 hover:bg-neutral-200'
                            }`}
                          >
                            {cat}
                          </button>
                        )
                      )}
                    </div>

                    {/* Catalog Table */}
                    <div className="mt-5 overflow-x-auto border border-neutral-200">
                      {connectionStatus === 'loading' ? (
                        <div className="divide-y divide-neutral-200 p-4" aria-label="Loading catalog">
                          {[1, 2, 3, 4].map((row) => (
                            <div
                              key={row}
                              className="flex h-12 items-center justify-between py-2 animate-pulse"
                            >
                              <div className="h-4 w-56 bg-neutral-200" />
                              <div className="h-4 w-20 bg-neutral-200" />
                              <div className="h-4 w-16 bg-neutral-200" />
                            </div>
                          ))}
                        </div>
                      ) : filteredProducts.length === 0 ? (
                        <div className="p-12 text-center">
                          <h3 className="text-base font-semibold text-neutral-950">
                            {products.length === 0
                              ? 'Your shop catalog is empty'
                              : 'No matching catalog entries'}
                          </h3>
                          <p className="mx-auto mt-2 max-w-md text-sm text-neutral-600">
                            {products.length === 0
                              ? 'Speak an item description on the Android Phone Bridge or add your first handloom item manually.'
                              : 'Clear your search query or reset the active category filter.'}
                          </p>
                          <div className="mt-5">
                            {products.length === 0 ? (
                              <button
                                type="button"
                                onClick={onOpenAddModal}
                                className="bg-neutral-950 px-4 py-2 text-xs font-medium text-white hover:bg-neutral-800 cursor-pointer"
                              >
                                Add First Catalog Entry
                              </button>
                            ) : (
                              <button
                                type="button"
                                onClick={() => {
                                  setSearchQuery('');
                                  setCategoryFilter('All');
                                  setLowStockReadback(null);
                                }}
                                className="border border-neutral-300 px-4 py-2 text-xs font-medium text-neutral-950 hover:border-neutral-950 cursor-pointer"
                              >
                                Show All Entries
                              </button>
                            )}
                          </div>
                        </div>
                      ) : (
                        <table className="w-full min-w-[680px] border-collapse text-left text-sm">
                          <thead>
                            <tr className="border-b border-neutral-200 bg-neutral-50 text-xs font-medium text-neutral-500">
                              <th className="px-4 py-3">Item &amp; Document ID</th>
                              <th className="px-4 py-3">Category</th>
                              <th className="px-4 py-3 text-right">Price</th>
                              <th className="px-4 py-3 text-right">Stock</th>
                              <th className="px-4 py-3 text-right">Actions</th>
                            </tr>
                          </thead>
                          <tbody className="divide-y divide-neutral-200">
                            {filteredProducts.map((item) => {
                              const isLow = item.stockQty <= 5;
                              return (
                                <tr
                                  key={item.id}
                                  className="transition-colors hover:bg-neutral-50/70"
                                >
                                  <td className="px-4 py-3.5">
                                    <div className="font-medium text-neutral-950">
                                      {item.nameEnglish}
                                    </div>
                                    <div className="mt-0.5 text-xs text-neutral-500">
                                      {item.nameRegional} · {item.id} · {item.source}
                                    </div>
                                  </td>
                                  <td className="px-4 py-3.5 text-xs text-neutral-700 whitespace-nowrap">
                                    {item.category}
                                  </td>
                                  <td className="px-4 py-3.5 text-right font-medium tabular-nums text-neutral-950 whitespace-nowrap">
                                    {formatInr(item.priceInr)}
                                  </td>
                                  <td className="px-4 py-3.5 text-right whitespace-nowrap">
                                    <div className="inline-flex items-center justify-end gap-2">
                                      <button
                                        type="button"
                                        onClick={() => onAdjustStock(item.id, -1, 'web')}
                                        aria-label={`Decrease stock for ${item.nameEnglish}`}
                                        className="flex h-7 w-7 items-center justify-center border border-neutral-300 text-neutral-700 hover:border-neutral-950 hover:text-neutral-950 cursor-pointer"
                                      >
                                        <Minus className="h-3 w-3" />
                                      </button>
                                      <span className="min-w-[60px] text-center text-xs font-medium tabular-nums text-neutral-950">
                                        {item.stockQty} {item.unit}
                                      </span>
                                      <button
                                        type="button"
                                        onClick={() => onAdjustStock(item.id, 1, 'web')}
                                        aria-label={`Increase stock for ${item.nameEnglish}`}
                                        className="flex h-7 w-7 items-center justify-center border border-neutral-300 text-neutral-700 hover:border-neutral-950 hover:text-neutral-950 cursor-pointer"
                                      >
                                        <Plus className="h-3 w-3" />
                                      </button>
                                    </div>
                                    {isLow && (
                                      <div className="mt-1 text-[11px] font-semibold text-neutral-950">
                                        Low stock
                                      </div>
                                    )}
                                  </td>
                                  <td className="px-4 py-3.5 text-right whitespace-nowrap">
                                    <div className="inline-flex items-center justify-end gap-1.5">
                                      <button
                                        type="button"
                                        onClick={() => onOpenShareModal(item)}
                                        aria-label={`Share catalog card for ${item.nameEnglish}`}
                                        className="flex h-8 w-8 items-center justify-center border border-neutral-200 text-neutral-700 hover:border-neutral-950 hover:text-neutral-950 cursor-pointer"
                                        title="Share Card"
                                      >
                                        <Share2 className="h-3.5 w-3.5" />
                                      </button>
                                      <button
                                        type="button"
                                        onClick={() => onOpenEditModal(item)}
                                        aria-label={`Edit ${item.nameEnglish}`}
                                        className="flex h-8 w-8 items-center justify-center border border-neutral-200 text-neutral-700 hover:border-neutral-950 hover:text-neutral-950 cursor-pointer"
                                        title="Edit"
                                      >
                                        <Pencil className="h-3.5 w-3.5" />
                                      </button>
                                      <button
                                        type="button"
                                        onClick={() => onDeleteProduct(item.id)}
                                        aria-label={`Delete ${item.nameEnglish}`}
                                        className="flex h-8 w-8 items-center justify-center border border-neutral-200 text-neutral-700 hover:border-neutral-950 hover:text-neutral-950 cursor-pointer"
                                        title="Delete"
                                      >
                                        <Trash2 className="h-3.5 w-3.5" />
                                      </button>
                                    </div>
                                  </td>
                                </tr>
                              );
                            })}
                          </tbody>
                        </table>
                      )}
                    </div>
                  </div>
                )}

                {activeTab === 'rehearsal' && (
                  <div className="space-y-8">
                    <div className="border-b border-neutral-200 pb-5">
                      <h2 className="text-xl font-semibold text-neutral-950">
                        Timed Voice vs. Manual Form Rehearsal
                      </h2>
                      <p className="mt-1 text-sm text-neutral-600">
                        Compare a spoken Hinglish entry with one field correction against entering
                        all five fields manually. Both paths save directly to {shop.shopName}.
                      </p>
                    </div>

                    <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
                      {/* Timed Voice Capture */}
                      <div className="border border-neutral-200 p-6">
                        <div className="flex items-center justify-between border-b border-neutral-200 pb-3">
                          <span className="text-sm font-semibold text-neutral-950">
                            Voice Entry Timer
                          </span>
                          <span className="inline-flex items-center gap-1.5 text-sm font-semibold tabular-nums text-neutral-950">
                            <Timer className="h-4 w-4" aria-hidden="true" />
                            {voiceElapsed.toFixed(1)}s
                          </span>
                        </div>

                        <div className="mt-4 space-y-4">
                          <button
                            type="button"
                            onClick={() => {
                              setVoiceElapsed(0);
                              setVoiceTimerRunning((prev) => !prev);
                            }}
                            className="w-full border border-neutral-950 bg-neutral-950 py-2 text-xs font-medium text-white hover:bg-neutral-800 cursor-pointer"
                          >
                            {voiceTimerRunning ? 'Pause Voice Timer' : 'Start Voice Rehearsal Timer'}
                          </button>

                          <div>
                            <label
                              htmlFor="bench-voice-text"
                              className="block text-xs font-medium text-neutral-600"
                            >
                              Spoken Hinglish Transcript
                            </label>
                            <textarea
                              id="bench-voice-text"
                              rows={2}
                              value={voiceBenchTranscript}
                              onChange={(e) => setVoiceBenchTranscript(e.target.value)}
                              className="mt-1.5 w-full border border-neutral-300 p-2.5 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                            />
                          </div>

                          <div>
                            <label
                              htmlFor="bench-voice-price"
                              className="block text-xs font-medium text-neutral-600"
                            >
                              Correct 1 Field (Price INR)
                            </label>
                            <input
                              id="bench-voice-price"
                              type="number"
                              value={voiceBenchPrice}
                              onChange={(e) => setVoiceBenchPrice(e.target.value)}
                              className="mt-1.5 w-full border border-neutral-300 px-3 py-2 text-sm tabular-nums text-neutral-950 focus:border-neutral-950 focus:outline-none"
                            />
                          </div>

                          <button
                            type="button"
                            onClick={handleFinishVoiceRehearsal}
                            className="w-full border border-neutral-950 bg-white py-2 text-xs font-semibold text-neutral-950 hover:bg-neutral-950 hover:text-white transition-colors cursor-pointer"
                          >
                            Confirm Voice SKU &amp; Log Time
                          </button>
                        </div>
                      </div>

                      {/* Timed Manual Form */}
                      <form onSubmit={handleFinishManualRehearsal} className="border border-neutral-200 p-6" noValidate>
                        <div className="flex items-center justify-between border-b border-neutral-200 pb-3">
                          <span className="text-sm font-semibold text-neutral-950">
                            Manual Form Timer
                          </span>
                          <span className="inline-flex items-center gap-1.5 text-sm font-semibold tabular-nums text-neutral-950">
                            <Timer className="h-4 w-4" aria-hidden="true" />
                            {manualElapsed.toFixed(1)}s
                          </span>
                        </div>

                        <div className="mt-4 space-y-3">
                          <button
                            type="button"
                            onClick={() => {
                              setManualElapsed(0);
                              setManualTimerRunning((prev) => !prev);
                            }}
                            className="w-full border border-neutral-300 bg-neutral-100 py-2 text-xs font-medium text-neutral-950 hover:border-neutral-950 cursor-pointer"
                          >
                            {manualTimerRunning ? 'Pause Manual Timer' : 'Start Manual Entry Timer'}
                          </button>

                          <div>
                            <label htmlFor="man-name" className="block text-xs font-medium text-neutral-600">
                              Item Name (English)
                            </label>
                            <input
                              id="man-name"
                              type="text"
                              value={manualName}
                              onChange={(e) => setManualName(e.target.value)}
                              placeholder="Maheshwari Cotton Stole"
                              className="mt-1 w-full border border-neutral-300 px-3 py-1.5 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                            />
                            {manualErrors.nameEnglish && (
                              <p className="mt-1 text-xs font-medium text-neutral-950">{manualErrors.nameEnglish}</p>
                            )}
                          </div>

                          <div>
                            <label htmlFor="man-reg" className="block text-xs font-medium text-neutral-600">
                              Regional Label
                            </label>
                            <input
                              id="man-reg"
                              type="text"
                              value={manualRegional}
                              onChange={(e) => setManualRegional(e.target.value)}
                              placeholder="माहेश्वरी कॉटन स्टोल"
                              className="mt-1 w-full border border-neutral-300 px-3 py-1.5 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                            />
                          </div>

                          <div className="grid grid-cols-3 gap-2">
                            <div>
                              <label htmlFor="man-price" className="block text-xs font-medium text-neutral-600">
                                Price (₹)
                              </label>
                              <input
                                id="man-price"
                                type="number"
                                value={manualPrice}
                                onChange={(e) => setManualPrice(e.target.value)}
                                className="mt-1 w-full border border-neutral-300 px-2.5 py-1.5 text-sm tabular-nums focus:border-neutral-950 focus:outline-none"
                              />
                            </div>
                            <div>
                              <label htmlFor="man-stock" className="block text-xs font-medium text-neutral-600">
                                Stock
                              </label>
                              <input
                                id="man-stock"
                                type="number"
                                value={manualStock}
                                onChange={(e) => setManualStock(e.target.value)}
                                className="mt-1 w-full border border-neutral-300 px-2.5 py-1.5 text-sm tabular-nums focus:border-neutral-950 focus:outline-none"
                              />
                            </div>
                            <div>
                              <label htmlFor="man-cat" className="block text-xs font-medium text-neutral-600">
                                Category
                              </label>
                              <select
                                id="man-cat"
                                value={manualCategory}
                                onChange={(e) => setManualCategory(e.target.value as ProductCategory)}
                                className="mt-1 w-full border border-neutral-300 px-2 py-1.5 text-sm focus:border-neutral-950 focus:outline-none"
                              >
                                <option value="Sarees">Sarees</option>
                                <option value="Dupattas">Dupattas</option>
                                <option value="Stoles">Stoles</option>
                                <option value="Yardage">Yardage</option>
                              </select>
                            </div>
                          </div>

                          <button
                            type="submit"
                            className="w-full bg-neutral-950 py-2 text-xs font-medium text-white hover:bg-neutral-800 cursor-pointer"
                          >
                            Submit Manual SKU &amp; Log Time
                          </button>
                        </div>
                      </form>
                    </div>

                    {/* Recorded Rehearsal Log */}
                    <div className="border border-neutral-200">
                      <div className="border-b border-neutral-200 bg-neutral-50 px-4 py-3 text-xs font-medium text-neutral-600">
                        Recorded Rehearsal Runs
                      </div>
                      <table className="w-full border-collapse text-left text-sm">
                        <tbody className="divide-y divide-neutral-200">
                          {rehearsalRuns.map((run) => (
                            <tr key={run.id}>
                              <td className="px-4 py-3 font-medium text-neutral-950">
                                {run.skuName}
                              </td>
                              <td className="px-4 py-3 text-xs text-neutral-600 capitalize">
                                {run.mode} entry
                              </td>
                              <td className="px-4 py-3 text-right font-semibold tabular-nums text-neutral-950">
                                {run.durationSeconds.toFixed(1)}s
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  </div>
                )}

                {activeTab === 'settings' && (
                  <div className="max-w-xl border border-neutral-200 p-6 sm:p-8">
                    <h2 className="text-lg font-semibold text-neutral-950">
                      Shop Profile &amp; Two-Way Sync Settings
                    </h2>
                    <p className="mt-1 text-sm text-neutral-600">
                      Editing the shop name here updates the shared profile record and immediately
                      reflects on the connected Android device.
                    </p>

                    <form onSubmit={handleSaveSettings} className="mt-6 space-y-4" noValidate>
                      <div>
                        <label
                          htmlFor="ws-shop-name"
                          className="block text-xs font-medium text-neutral-700"
                        >
                          Shop Name
                        </label>
                        <input
                          id="ws-shop-name"
                          type="text"
                          value={shopNameInput}
                          onChange={(e) => setShopNameInput(e.target.value)}
                          className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                        />
                        {settingsErrors.shopName && (
                          <p className="mt-1 text-xs font-medium text-neutral-950">
                            {settingsErrors.shopName}
                          </p>
                        )}
                      </div>

                      <div>
                        <label
                          htmlFor="ws-owner-name"
                          className="block text-xs font-medium text-neutral-700"
                        >
                          Owner Name
                        </label>
                        <input
                          id="ws-owner-name"
                          type="text"
                          value={ownerNameInput}
                          onChange={(e) => setOwnerNameInput(e.target.value)}
                          className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                        />
                        {settingsErrors.ownerName && (
                          <p className="mt-1 text-xs font-medium text-neutral-950">
                            {settingsErrors.ownerName}
                          </p>
                        )}
                      </div>

                      <div>
                        <label
                          htmlFor="ws-city"
                          className="block text-xs font-medium text-neutral-700"
                        >
                          City
                        </label>
                        <input
                          id="ws-city"
                          type="text"
                          value={cityInput}
                          onChange={(e) => setCityInput(e.target.value)}
                          className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                        />
                        {settingsErrors.city && (
                          <p className="mt-1 text-xs font-medium text-neutral-950">
                            {settingsErrors.city}
                          </p>
                        )}
                      </div>

                      <div>
                        <label
                          htmlFor="ws-dialect"
                          className="block text-xs font-medium text-neutral-700"
                        >
                          Preferred Voice Dialect
                        </label>
                        <select
                          id="ws-dialect"
                          value={dialectInput}
                          onChange={(e) => setDialectInput(e.target.value as PreferredDialect)}
                          className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                        >
                          {DIALECTS.map((d) => (
                            <option key={d} value={d}>
                              {d}
                            </option>
                          ))}
                        </select>
                      </div>

                      {settingsSavedMsg && (
                        <div className="border border-neutral-950 bg-neutral-50 px-3.5 py-2.5 text-xs font-medium text-neutral-950">
                          {settingsSavedMsg}
                        </div>
                      )}

                      <div className="pt-2">
                        <button
                          type="submit"
                          className="bg-neutral-950 px-5 py-2.5 text-sm font-medium text-white hover:bg-neutral-800 cursor-pointer"
                        >
                          Save Shop Profile
                        </button>
                      </div>
                    </form>
                  </div>
                )}
              </div>

              {/* Right Android Phone Bridge Panel */}
              {androidOpen && (
                <aside
                  aria-label="Android Companion Simulator"
                  className="ws-android-parallax will-change-transform xl:col-span-4 xl:sticky xl:top-20 xl:self-start"
                >
                  <div className="border-2 border-neutral-950 bg-neutral-950 p-5 text-white">
                    <div className="flex items-center justify-between border-b border-neutral-800 pb-3">
                      <div>
                        <div className="text-[11px] text-neutral-400">
                          Android Shop Companion · {session.uid}
                        </div>
                        <div
                          data-testid="android-shop-name"
                          className="mt-0.5 text-base font-semibold text-white"
                        >
                          {shop.shopName}
                        </div>
                      </div>
                      <Smartphone className="h-4 w-4 text-neutral-400" aria-hidden="true" />
                    </div>

                    <div className="mt-4">
                      <div className="text-xs font-medium text-neutral-300">
                        Hinglish Voice Capture
                      </div>
                      <div className="mt-2 flex flex-wrap gap-1.5">
                        {HINGLISH_VOICE_PROMPTS.map((p) => (
                          <button
                            key={p.id}
                            type="button"
                            onClick={() => setAndroidTranscript(p.transcript)}
                            className={`border px-2.5 py-1 text-[11px] font-medium transition-colors cursor-pointer ${
                              androidTranscript === p.transcript
                                ? 'border-white bg-white text-neutral-950'
                                : 'border-neutral-700 text-neutral-300 hover:border-neutral-500'
                            }`}
                          >
                            {p.label}
                          </button>
                        ))}
                      </div>

                      <label
                        htmlFor="android-transcript"
                        className="mt-3 block text-[11px] text-neutral-400"
                      >
                        Spoken Input ({shop.preferredDialect})
                      </label>
                      <textarea
                        id="android-transcript"
                        rows={2}
                        value={androidTranscript}
                        onChange={(e) => setAndroidTranscript(e.target.value)}
                        className="mt-1 w-full border border-neutral-700 bg-neutral-900 p-2.5 text-xs text-white focus:border-white focus:outline-none"
                      />
                    </div>

                    <form onSubmit={handleAndroidConfirm} className="mt-4 space-y-3 border-t border-neutral-800 pt-4">
                      <div className="text-xs font-medium text-neutral-300">
                        Parsed Draft (Correct 1 field &amp; confirm)
                      </div>

                      <div>
                        <label
                          htmlFor="android-draft-name"
                          className="block text-[11px] text-neutral-400"
                        >
                          Item Name
                        </label>
                        <input
                          id="android-draft-name"
                          type="text"
                          value={androidDraftName}
                          onChange={(e) => setAndroidDraftName(e.target.value)}
                          className="mt-1 w-full border border-neutral-700 bg-neutral-900 px-2.5 py-1.5 text-xs text-white focus:border-white focus:outline-none"
                        />
                      </div>

                      <div className="grid grid-cols-2 gap-2.5">
                        <div>
                          <label
                            htmlFor="android-draft-price"
                            className="block text-[11px] text-neutral-400"
                          >
                            Price (INR)
                          </label>
                          <input
                            id="android-draft-price"
                            type="number"
                            value={androidDraftPrice}
                            onChange={(e) => setAndroidDraftPrice(e.target.value)}
                            className="mt-1 w-full border border-neutral-700 bg-neutral-900 px-2.5 py-1.5 text-xs tabular-nums text-white focus:border-white focus:outline-none"
                          />
                        </div>
                        <div>
                          <label
                            htmlFor="android-draft-stock"
                            className="block text-[11px] text-neutral-400"
                          >
                            Stock ({parsedAndroid.unit})
                          </label>
                          <input
                            id="android-draft-stock"
                            type="number"
                            value={androidDraftStock}
                            onChange={(e) => setAndroidDraftStock(e.target.value)}
                            className="mt-1 w-full border border-neutral-700 bg-neutral-900 px-2.5 py-1.5 text-xs tabular-nums text-white focus:border-white focus:outline-none"
                          />
                        </div>
                      </div>

                      <button
                        type="submit"
                        className="flex w-full items-center justify-center gap-2 bg-white py-2.5 text-xs font-semibold text-neutral-950 hover:bg-neutral-200 cursor-pointer"
                      >
                        <Check className="h-3.5 w-3.5" aria-hidden="true" />
                        Confirm &amp; Save from Android
                      </button>

                      {androidSavedBanner && (
                        <div className="border border-neutral-700 bg-neutral-900 px-3 py-2 text-xs text-white">
                          {androidSavedBanner}
                        </div>
                      )}
                    </form>

                    {products.length > 0 && (
                      <div className="mt-4 border-t border-neutral-800 pt-3">
                        <button
                          type="button"
                          onClick={() => onAdjustStock(products[0].id, -1, 'android')}
                          className="w-full border border-neutral-700 py-2 text-xs font-medium text-neutral-200 hover:border-white hover:text-white cursor-pointer"
                        >
                          Simulate Counter Sale (-1 on top SKU)
                        </button>
                      </div>
                    )}
                  </div>
                </aside>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
