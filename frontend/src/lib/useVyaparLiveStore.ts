'use client';

import { useEffect, useState } from 'react';
import { db, isFirebaseConfigured } from './firebase';
import { doc, collection, onSnapshot, query, orderBy } from 'firebase/firestore';
import type { CatalogProduct, ConnectionStatus, ShopProfile } from '../types/vyapar';

export interface LiveStoreState {
  shop: ShopProfile | null;
  products: CatalogProduct[];
  connectionStatus: ConnectionStatus;
  isLive: boolean;
  error: string | null;
}

export function useVyaparLiveStore(uid: string | null): LiveStoreState {
  const [shop, setShop] = useState<ShopProfile | null>(null);
  const [products, setProducts] = useState<CatalogProduct[]>([]);
  const [connectionStatus, setConnectionStatus] = useState<ConnectionStatus>('live');
  const [error, setError] = useState<string | null>(null);
  const [isOnline, setIsOnline] = useState<boolean>(true);

  useEffect(() => {
    if (typeof window === 'undefined') return;
    const handleOnline = () => setIsOnline(true);
    const handleOffline = () => setIsOnline(false);
    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    setIsOnline(navigator.onLine);
    return () => {
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
    };
  }, []);

  useEffect(() => {
    if (!uid || !isFirebaseConfigured || !db) {
      setShop(null);
      setProducts([]);
      setConnectionStatus('live');
      return;
    }

    if (!isOnline) {
      setConnectionStatus('reconnecting');
    } else {
      setConnectionStatus('loading');
    }
    setError(null);

    let profileFromCache = false;
    let productsFromCache = false;

    const updateStatus = (profCached: boolean, prodCached: boolean) => {
      if (!isOnline || profCached || prodCached) {
        setConnectionStatus('reconnecting');
      } else {
        setConnectionStatus('live');
      }
    };

    // 1. Listen to Profile changes: /users/{uid}
    const profileRef = doc(db, 'users', uid);
    const unsubProfile = onSnapshot(
      profileRef,
      { includeMetadataChanges: true },
      (snapshot) => {
        profileFromCache = snapshot.metadata.fromCache;
        if (snapshot.exists()) {
          const data = snapshot.data();
          setShop({
            uid,
            shopName: data.shopName || '',
            ownerName: data.ownerName || '',
            city: data.city || '',
            preferredDialect: data.preferredDialect || 'Hinglish (hi-IN / en-IN)',
            onboardingCompleted: Boolean(data.onboardingCompleted),
            updatedAt: data.updatedAt || new Date().toISOString(),
          });
        } else {
          setShop(null);
        }
        updateStatus(profileFromCache, productsFromCache);
      },
      (err) => {
        console.warn('[useVyaparLiveStore] Profile snapshot error:', err);
        setError(err.message);
        setConnectionStatus('error');
      }
    );

    // 2. Listen to Catalog changes: /users/{uid}/products
    const productsRef = collection(db, 'users', uid, 'products');
    const productsQuery = query(productsRef, orderBy('createdAt', 'desc'));
    const unsubProducts = onSnapshot(
      productsQuery,
      { includeMetadataChanges: true },
      (snapshot) => {
        productsFromCache = snapshot.metadata.fromCache;
        const loaded: CatalogProduct[] = snapshot.docs.map((docSnap) => {
          const d = docSnap.data();
          return {
            id: docSnap.id,
            nameEnglish: d.nameEnglish || 'Untitled Item',
            nameRegional: d.nameRegional || '',
            priceInr: Number(d.priceInr || 0),
            stockQty: Number(d.stockQty || 0),
            category: (d.category as any) || 'Sarees',
            unit: (d.unit as any) || 'pcs',
            source: 'Android Voice',
            updatedAt: d.updatedAt || d.createdAt || new Date().toISOString(),
          };
        });
        setProducts(loaded);
        updateStatus(profileFromCache, productsFromCache);
      },
      (err) => {
        console.warn('[useVyaparLiveStore] Catalog snapshot error:', err);
        setError(err.message);
        setConnectionStatus('reconnecting');
      }
    );

    return () => {
      unsubProfile();
      unsubProducts();
    };
  }, [uid, isOnline]);

  return {
    shop,
    products,
    connectionStatus,
    isLive: isFirebaseConfigured && Boolean(db),
    error,
  };
}
