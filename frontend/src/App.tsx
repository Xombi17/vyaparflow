import { useEffect, useState } from 'react';
import {
  DEMO_ACCOUNTS,
  GUEST_SESSION,
  INITIAL_REHEARSAL_RUNS,
} from './data/fixtures';
import { upsertCatalogProduct } from './lib/vyaparLogic';
import type {
  AuthSession,
  CatalogProduct,
  ConnectionStatus,
  PreferredDialect,
  RehearsalRun,
  ShopProfile,
  SyncEvent,
} from './types/vyapar';
import { LandingView } from './components/LandingView';
import { WorkspaceView } from './components/WorkspaceView';
import {
  AuthAndShopModal,
  ProductModal,
  ShareCatalogCardModal,
} from './components/Modals';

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

export default function App() {
  const [view, setView] = useState<'landing' | 'workspace'>(() => {
    if (typeof window !== 'undefined') {
      const params = new URLSearchParams(window.location.search);
      if (
        params.get('autostart') === '1' ||
        window.location.hash === '#workspace' ||
        window.location.hash === '#dashboard'
      ) {
        return 'workspace';
      }
    }
    return 'landing';
  });

  const [stores, setStores] = useState<Record<string, TenantStore>>(() => {
    if (typeof window !== 'undefined') {
      try {
        const raw = window.localStorage.getItem('vyaparflow_stores_v1');
        if (raw) {
          const parsed = JSON.parse(raw) as Record<string, TenantStore>;
          if (parsed && parsed[GUEST_SESSION.uid]) {
            return parsed;
          }
        }
      } catch {
        // Ignore invalid localStorage
      }
    }
    return buildInitialStores();
  });

  const [activeUid, setActiveUid] = useState<string>(GUEST_SESSION.uid);
  const [connectionStatus, setConnectionStatus] = useState<ConnectionStatus>('live');
  const [queuedProducts, setQueuedProducts] = useState<
    Array<{ uid: string; product: CatalogProduct; origin: 'android' | 'web' }>
  >([]);
  const [rehearsalRuns, setRehearsalRuns] = useState<RehearsalRun[]>(INITIAL_REHEARSAL_RUNS);

  // Modals
  const [authModalOpen, setAuthModalOpen] = useState(false);
  const [productModalOpen, setProductModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<CatalogProduct | null>(null);
  const [sharingProduct, setSharingProduct] = useState<CatalogProduct | null>(null);

  useEffect(() => {
    try {
      window.localStorage.setItem('vyaparflow_stores_v1', JSON.stringify(stores));
    } catch {
      // Ignore storage quota errors
    }
  }, [stores]);

  const activeStore = stores[activeUid] ?? stores[GUEST_SESSION.uid];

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

  const handleUpdateShopProfile = (updates: Partial<ShopProfile>) => {
    setStores((prev) => {
      const current = prev[activeUid];
      if (!current) return prev;
      const nextShop = { ...current.shop, ...updates };
      return {
        ...prev,
        [activeUid]: {
          ...current,
          shop: nextShop,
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
    setView('workspace');
  };

  const handleCreateCustomShop = (input: {
    email: string;
    ownerName: string;
    shopName: string;
    city: string;
    preferredDialect: PreferredDialect;
  }) => {
    const newUid = `uid_${Date.now().toString(36)}`;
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
    setView('workspace');
  };

  const handleSignOut = () => {
    setActiveUid(GUEST_SESSION.uid);
    setConnectionStatus('live');
    setView('landing');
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
    setView('workspace');
    window.scrollTo({ top: 0, behavior: 'auto' });
  };

  return (
    <>
      {view === 'landing' ? (
        <LandingView
          onOpenSampleWorkspace={() => {
            setView('workspace');
            window.scrollTo({ top: 0, behavior: 'auto' });
          }}
          onOpenAuthModal={() => setAuthModalOpen(true)}
          onCommitLandingDraftToSample={handleCommitLandingDraft}
        />
      ) : (
        <WorkspaceView
          session={activeStore.session}
          shop={activeStore.shop}
          products={activeStore.products}
          syncEvents={activeStore.syncEvents}
          rehearsalRuns={rehearsalRuns}
          connectionStatus={connectionStatus}
          queuedCount={queuedProducts.filter((q) => q.uid === activeUid).length}
          onChangeConnectionStatus={(status) => {
            if (status === 'live' && connectionStatus === 'reconnecting') {
              handleFlushQueuedWrites();
            } else {
              setConnectionStatus(status);
            }
          }}
          onFlushQueuedWrites={handleFlushQueuedWrites}
          onBackToLanding={() => {
            setView('landing');
            window.scrollTo({ top: 0, behavior: 'auto' });
          }}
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
      )}

      <AuthAndShopModal
        open={authModalOpen}
        currentSession={activeStore.session}
        onClose={() => setAuthModalOpen(false)}
        onSelectDemoAccount={handleSelectDemoAccount}
        onCreateCustomShop={handleCreateCustomShop}
        onSwitchToGuest={() => {
          setActiveUid(GUEST_SESSION.uid);
          setView('workspace');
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
