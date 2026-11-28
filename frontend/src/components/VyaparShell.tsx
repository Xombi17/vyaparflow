'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { onAuthStateChanged, signOut } from 'firebase/auth';
import { auth, isFirebaseConfigured } from '../lib/firebase';
import {
  DEMO_ACCOUNTS,
  GUEST_SESSION,
  INITIAL_REHEARSAL_RUNS,
} from '../data/fixtures';
import { upsertCatalogProduct } from '../lib/vyaparLogic';
import { useVyaparLiveStore } from '../lib/useVyaparLiveStore';
import type {
  AuthSession,
  CatalogProduct,
  ConnectionStatus,
  PreferredDialect,
  RehearsalRun,
  ShopProfile,
  SyncEvent,
} from '../types/vyapar';
import { LandingView } from './LandingView';
import { WorkspaceView } from './WorkspaceView';
import {
  AuthAndShopModal,
  ProductModal,
  ShareCatalogCardModal,
} from './Modals';

interface TenantStore {
  session: AuthSession;
  shop: ShopProfile;
  products: CatalogProduct[];
  syncEvents: SyncEvent[];
}

function buildInitialStores(): Record<string, TenantStore> {
  const stores: Record<string, TenantStore> = {
    [GUEST_SESSION.uid]: {
      session: GUEST_SESSION,
      shop: {
        ...DEMO_ACCOUNTS[0].shop,
        uid: GUEST_SESSION.uid,
        shopName: 'Kaveri Handloom House (Sample)',
      },
      products: [...DEMO_ACCOUNTS[0].products],
      syncEvents: [],
    },
  };

  for (const acct of DEMO_ACCOUNTS) {
    stores[acct.session.uid] = {
      session: acct.session,
      shop: { ...acct.shop },
      products: [...acct.products],
      syncEvents: [],
    };
  }

  return stores;
}

export function VyaparShell({ initialView }: { initialView: 'landing' | 'workspace' | 'login' }) {
  const router = useRouter();
  const [stores, setStores] = useState<Record<string, TenantStore>>(() => buildInitialStores());
  const [activeUid, setActiveUid] = useState<string>(GUEST_SESSION.uid);
  const [connectionStatus, setConnectionStatus] = useState<ConnectionStatus>('live');
  const [queuedProducts, setQueuedProducts] = useState<
    Array<{ uid: string; product: CatalogProduct; origin: 'android' | 'web' }>
  >([]);
  const [rehearsalRuns, setRehearsalRuns] = useState<RehearsalRun[]>(INITIAL_REHEARSAL_RUNS);

  const [authModalOpen, setAuthModalOpen] = useState(initialView === 'login');
  const [productModalOpen, setProductModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<CatalogProduct | null>(null);
  const [sharingProduct, setSharingProduct] = useState<CatalogProduct | null>(null);

  useEffect(() => {
    try {
      const raw = window.localStorage.getItem('vyaparflow_stores_v1');
      if (raw) {
        const parsed = JSON.parse(raw) as Record<string, TenantStore>;
        if (parsed && parsed[GUEST_SESSION.uid]) {
          setStores(parsed);
        }
      }
      const savedUid = window.localStorage.getItem('vyaparflow_active_uid_v1');
      if (savedUid) {
        setActiveUid(savedUid);
      }
    } catch {
      // Ignore storage errors
    }
  }, []);

  useEffect(() => {
    if (!isFirebaseConfigured || !auth) return;
    const unsub = onAuthStateChanged(auth, (firebaseUser) => {
      if (firebaseUser) {
        const liveSession: AuthSession = {
          mode: 'authenticated',
          uid: firebaseUser.uid,
          email: firebaseUser.email || '',
          displayName: firebaseUser.displayName || 'Merchant',
        };
        setActiveUid(firebaseUser.uid);
        if (initialView === 'login') {
          router.push('/dashboard');
        }
        setStores((prev) => {
          const existing = prev[firebaseUser.uid];
          return {
            ...prev,
            [firebaseUser.uid]: existing || {
              session: liveSession,
              shop: {
                uid: firebaseUser.uid,
                shopName: 'My Handloom Shop',
                ownerName: firebaseUser.displayName || 'Merchant',
                city: 'Pune',
                preferredDialect: 'Hinglish (hi-IN / en-IN)',
                onboardingCompleted: false,
                updatedAt: new Date().toISOString(),
              },
              products: [],
              syncEvents: [],
            },
          };
        });
      }
    });
    return () => unsub();
  }, []);

  useEffect(() => {
    try {
      window.localStorage.setItem('vyaparflow_stores_v1', JSON.stringify(stores));
      window.localStorage.setItem('vyaparflow_active_uid_v1', activeUid);
    } catch {
      // Ignore storage errors
    }
  }, [stores, activeUid]);

  const isLiveSignedIn = isFirebaseConfigured && activeUid !== GUEST_SESSION.uid;
  const liveStore = useVyaparLiveStore(isLiveSignedIn ? activeUid : null);
  const baseStore = stores[activeUid] ?? stores[GUEST_SESSION.uid];
  const activeStore: TenantStore = {
    ...baseStore,
    shop: liveStore.isLive && liveStore.shop ? liveStore.shop : baseStore.shop,
    products:
      liveStore.isLive && isLiveSignedIn
        ? liveStore.products
        : baseStore.products,
  };

  const effectiveConnectionStatus: ConnectionStatus =
    liveStore.isLive
      ? liveStore.connectionStatus
      : connectionStatus;

  const appendSyncEvent = (
    uid: string,
    event: Omit<SyncEvent, 'id' | 'timestamp'>
  ) => {
    setStores((prev) => {
      const current = prev[uid];
      if (!current) return prev;
      const newEvent: SyncEvent = {
        ...event,
        id: `ev_${Date.now().toString(36)}`,
        timestamp: new Date().toISOString(),
      };
      return {
        ...prev,
        [uid]: {
          ...current,
          syncEvents: [newEvent, ...current.syncEvents].slice(0, 12),
        },
      };
    });
  };

  const handleSaveProduct = (product: CatalogProduct, origin: 'android' | 'web') => {
    if (connectionStatus === 'reconnecting') {
      setQueuedProducts((prev) => [...prev, { uid: activeUid, product, origin }]);
      return;
    }

    setStores((prev) => {
      const current = prev[activeUid];
      if (!current) return prev;
      return {
        ...prev,
        [activeUid]: {
          ...current,
          products: upsertCatalogProduct(current.products, product),
        },
      };
    });

    appendSyncEvent(activeUid, {
      origin,
      action: 'create',
      summary: `${product.nameEnglish} (${product.stockQty} ${product.unit})`,
      documentId: product.id,
    });
  };

  const handleAdjustStock = (
    productId: string,
    delta: number,
    origin: 'android' | 'web'
  ) => {
    const current = stores[activeUid];
    if (!current) return;
    const target = current.products.find((p) => p.id === productId);
    if (!target) return;
    const nextQty = Math.max(0, target.stockQty + delta);
    const updated: CatalogProduct = {
      ...target,
      stockQty: nextQty,
      source: origin === 'android' ? 'Android Voice' : 'Web Edit',
      updatedAt: new Date().toISOString(),
    };

    if (connectionStatus === 'reconnecting') {
      setQueuedProducts((prev) => [...prev, { uid: activeUid, product: updated, origin }]);
      return;
    }

    setStores((prev) => {
      const cur = prev[activeUid];
      if (!cur) return prev;
      return {
        ...prev,
        [activeUid]: {
          ...cur,
          products: upsertCatalogProduct(cur.products, updated),
        },
      };
    });

    appendSyncEvent(activeUid, {
      origin,
      action: 'stock_update',
      summary: `Stock updated to ${nextQty} ${updated.unit}`,
      documentId: updated.id,
    });
  };

  const handleDeleteProduct = (productId: string) => {
    setStores((prev) => {
      const current = prev[activeUid];
      if (!current) return prev;
      return {
        ...prev,
        [activeUid]: {
          ...current,
          products: current.products.filter((p) => p.id !== productId),
        },
      };
    });
  };

  const handleUpdateShopProfile = async (updates: Partial<ShopProfile>) => {
    try {
      let token = `mock-token-${activeUid}`;
      if (isFirebaseConfigured && auth?.currentUser) {
        token = await auth.currentUser.getIdToken();
      }
      const apiUrl = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8000';
      fetch(`${apiUrl}/v1/profile`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          shopName: updates.shopName || activeStore.shop.shopName,
          ownerName: updates.ownerName || activeStore.shop.ownerName,
          city: updates.city || activeStore.shop.city,
          preferredDialect: updates.preferredDialect || activeStore.shop.preferredDialect,
        }),
      }).catch((err) => console.warn('[handleUpdateShopProfile] API error:', err));
    } catch {
      // Ignore background fetch failure in offline mode
    }

    setStores((prev) => {
      const current = prev[activeUid];
      if (!current) return prev;
      return {
        ...prev,
        [activeUid]: {
          ...current,
          shop: { ...current.shop, ...updates },
        },
      };
    });

    if (updates.shopName) {
      appendSyncEvent(activeUid, {
        origin: 'web',
        action: 'shop_rename',
        summary: `Shop renamed to "${updates.shopName}"`,
        documentId: `shop_${activeUid}`,
      });
    }
  };

  const handleFlushQueuedWrites = () => {
    const pendingForUid = queuedProducts.filter((q) => q.uid === activeUid);
    if (pendingForUid.length > 0) {
      setStores((prev) => {
        const current = prev[activeUid];
        if (!current) return prev;
        let nextProducts = [...current.products];
        for (const item of pendingForUid) {
          nextProducts = upsertCatalogProduct(nextProducts, item.product);
        }
        return {
          ...prev,
          [activeUid]: {
            ...current,
            products: nextProducts,
          },
        };
      });
      appendSyncEvent(activeUid, {
        origin: 'android',
        action: 'reconnect_flush',
        summary: `Reconciled ${pendingForUid.length} offline write(s) without duplicates`,
        documentId: pendingForUid[pendingForUid.length - 1].product.id,
      });
    }
    setQueuedProducts((prev) => prev.filter((q) => q.uid !== activeUid));
    setConnectionStatus('live');
  };

  const handleSelectDemoAccount = (uid: string) => {
    setActiveUid(uid);
    setConnectionStatus('live');
    router.push('/dashboard');
  };

  const handleCreateCustomShop = async (input: {
    email: string;
    ownerName: string;
    shopName: string;
    city: string;
    preferredDialect: PreferredDialect;
  }) => {
    const isLive = isFirebaseConfigured && Boolean(auth?.currentUser);
    const newUid = isLive && auth?.currentUser ? auth.currentUser.uid : `uid_${Date.now().toString(36)}`;
    try {
      let token = `mock-token-${newUid}`;
      if (isLive && auth?.currentUser) {
        token = await auth.currentUser.getIdToken();
      }
      const apiUrl = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8000';
      fetch(`${apiUrl}/v1/profile`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          shopName: input.shopName,
          ownerName: input.ownerName,
          city: input.city,
          preferredDialect: input.preferredDialect,
        }),
      }).catch((err) => console.warn('[handleCreateCustomShop] API error:', err));
    } catch {
      // Ignore background fetch failure in offline mode
    }

    const newStore: TenantStore = {
      session: {
        mode: 'authenticated',
        uid: newUid,
        email: input.email,
        displayName: input.ownerName,
      },
      shop: {
        uid: newUid,
        shopName: input.shopName,
        ownerName: input.ownerName,
        city: input.city,
        preferredDialect: input.preferredDialect,
        onboardingCompleted: true,
        updatedAt: new Date().toISOString(),
      },
      products: [],
      syncEvents: [],
    };
    setStores((prev) => ({ ...prev, [newUid]: newStore }));
    setActiveUid(newUid);
    setConnectionStatus('live');
    router.push('/dashboard');
  };

  const handleSignOut = async () => {
    if (isFirebaseConfigured && auth) {
      try {
        await signOut(auth);
      } catch (err) {
        console.warn('[VyaparShell] SignOut error:', err);
      }
    }
    try {
      window.localStorage.removeItem('vyaparflow_active_uid_v1');
    } catch {}
    setActiveUid(GUEST_SESSION.uid);
    setConnectionStatus('live');
    router.push('/');
  };

  const handleCommitLandingDraft = (product: CatalogProduct) => {
    setActiveUid(GUEST_SESSION.uid);
    setStores((prev) => {
      const guestStore = prev[GUEST_SESSION.uid];
      if (!guestStore) return prev;
      return {
        ...prev,
        [GUEST_SESSION.uid]: {
          ...guestStore,
          products: upsertCatalogProduct(guestStore.products, product),
          syncEvents: [
            {
              id: `ev_${Date.now().toString(36)}`,
              origin: 'android',
              action: 'create',
              summary: `${product.nameEnglish} (${product.stockQty} ${product.unit})`,
              documentId: product.id,
              timestamp: new Date().toISOString(),
            },
            ...guestStore.syncEvents,
          ],
        },
      };
    });
    router.push('/dashboard');
  };

  return (
    <>
      {initialView === 'workspace' ? (
        <WorkspaceView
          session={activeStore.session}
          shop={activeStore.shop}
          products={activeStore.products}
          syncEvents={activeStore.syncEvents}
          rehearsalRuns={rehearsalRuns}
          connectionStatus={effectiveConnectionStatus}
          queuedCount={queuedProducts.filter((q) => q.uid === activeUid).length}
          onChangeConnectionStatus={(status) => {
            if (status === 'live' && connectionStatus === 'reconnecting') {
              handleFlushQueuedWrites();
            } else {
              setConnectionStatus(status);
            }
          }}
          onFlushQueuedWrites={handleFlushQueuedWrites}
          onBackToLanding={() => router.push('/')}
          onOpenAuthModal={() => setAuthModalOpen(true)}
          onSignOut={handleSignOut}
          onSaveProduct={handleSaveProduct}
          onAdjustStock={handleAdjustStock}
          onDeleteProduct={handleDeleteProduct}
          onUpdateShopProfile={handleUpdateShopProfile}
          onOpenAddModal={() => {
            setEditingProduct(null);
            setProductModalOpen(true);
          }}
          onOpenEditModal={(product) => {
            setEditingProduct(product);
            setProductModalOpen(true);
          }}
          onOpenShareModal={(product) => setSharingProduct(product)}
          onAddRehearsalRun={(run) => setRehearsalRuns((prev) => [run, ...prev])}
        />
      ) : (
        <LandingView
          onOpenSampleWorkspace={() => router.push('/dashboard')}
          onOpenAuthModal={() => setAuthModalOpen(true)}
          onCommitLandingDraftToSample={handleCommitLandingDraft}
        />
      )}

      <AuthAndShopModal
        open={authModalOpen}
        currentSession={activeStore.session}
        onClose={() => {
          setAuthModalOpen(false);
          if (initialView === 'login') {
            router.push('/');
          }
        }}
        onSuccess={() => {
          setAuthModalOpen(false);
          router.push('/dashboard');
        }}
        onSelectDemoAccount={(uid) => {
          handleSelectDemoAccount(uid);
          if (initialView === 'login') {
            router.push('/dashboard');
          }
        }}
        onCreateCustomShop={handleCreateCustomShop}
        onSwitchToGuest={() => {
          setActiveUid(GUEST_SESSION.uid);
          router.push('/dashboard');
        }}
      />

      <ProductModal
        open={productModalOpen}
        editingProduct={editingProduct}
        onClose={() => {
          setProductModalOpen(false);
          setEditingProduct(null);
        }}
        onSave={(prod) => handleSaveProduct(prod, 'web')}
      />

      <ShareCatalogCardModal
        product={sharingProduct}
        shop={activeStore.shop}
        onClose={() => setSharingProduct(null)}
      />
    </>
  );
}
