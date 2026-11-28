'use client';

import { useEffect, useState } from 'react';
import { Check, Copy, Download, X } from 'lucide-react';
import { signInWithPopup, GoogleAuthProvider } from 'firebase/auth';
import { auth, isFirebaseConfigured } from '../lib/firebase';
import type {
  AuthSession,
  CatalogProduct,
  PreferredDialect,
  ProductCategory,
  ShopProfile,
} from '../types/vyapar';
import { DEMO_ACCOUNTS } from '../data/fixtures';
import {
  buildBilingualShareText,
  buildRegionalLabel,
  formatInr,
  validateProductDraft,
  validateShopSetup,
} from '../lib/vyaparLogic';
import { OptimizedImage } from './OptimizedImage';

interface AuthAndShopModalProps {
  open: boolean;
  currentSession: AuthSession;
  onClose: () => void;
  onSelectDemoAccount: (uid: string) => void;
  onCreateCustomShop: (input: {
    email: string;
    ownerName: string;
    shopName: string;
    city: string;
    preferredDialect: PreferredDialect;
  }) => void;
  onSwitchToGuest: () => void;
  onSuccess?: () => void;
}

const DIALECTS: PreferredDialect[] = [
  'Hinglish (hi-IN / en-IN)',
  'Hindi (hi-IN)',
  'Marathi (mr-IN)',
  'Tamil (ta-IN)',
  'English (en-IN)',
];

export function AuthAndShopModal({
  open,
  currentSession,
  onClose,
  onSelectDemoAccount,
  onCreateCustomShop,
  onSwitchToGuest,
  onSuccess,
}: AuthAndShopModalProps) {
  const [mode, setMode] = useState<'accounts' | 'new_shop'>('accounts');
  const [email, setEmail] = useState('');
  const [ownerName, setOwnerName] = useState('');
  const [shopName, setShopName] = useState('');
  const [city, setCity] = useState('');
  const [preferredDialect, setPreferredDialect] = useState<PreferredDialect>(
    'Hinglish (hi-IN / en-IN)'
  );
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [authError, setAuthError] = useState<string | null>(null);
  const [mounted, setMounted] = useState(false);
  const [signingIn, setSigningIn] = useState(false);

  useEffect(() => {
    setMounted(true);
  }, []);

  useEffect(() => {
    if (!open) return;
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [open, onClose]);

  if (!open) return null;

  const handleCreateSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const validation = validateShopSetup({
      shopName,
      ownerName,
      city,
      preferredDialect,
    });
    if (!email.trim() || !email.includes('@')) {
      validation.email = 'Enter a valid Google email address.';
    }
    if (Object.keys(validation).length > 0) {
      setErrors(validation);
      return;
    }
    setErrors({});
    onCreateCustomShop({
      email: email.trim(),
      ownerName: ownerName.trim(),
      shopName: shopName.trim(),
      city: city.trim(),
      preferredDialect,
    });
    setEmail('');
    setOwnerName('');
    setShopName('');
    setCity('');
    setMode('accounts');
    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="auth-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center bg-neutral-950/60 p-4 backdrop-blur-xs"
    >
      <div className="w-full max-w-lg border border-neutral-200 bg-white p-6 sm:p-8">
        <div className="flex items-start justify-between gap-4 border-b border-neutral-200 pb-4">
          <div>
            <h2 id="auth-modal-title" className="text-lg font-semibold text-neutral-950">
              Merchant Account & Shop Setup
            </h2>
            <p className="mt-1 text-sm text-neutral-600">
              Same Google UID scopes both Android voice capture and this web workspace.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close account modal"
            className="flex h-9 w-9 items-center justify-center border border-neutral-200 text-neutral-700 hover:bg-neutral-100 hover:text-neutral-950 cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-5 flex border-b border-neutral-200">
          <button
            type="button"
            onClick={() => setMode('accounts')}
            className={`border-b-2 pb-2.5 pr-4 text-sm font-medium transition-colors cursor-pointer ${
              mode === 'accounts'
                ? 'border-neutral-950 text-neutral-950'
                : 'border-transparent text-neutral-500 hover:text-neutral-950'
            }`}
          >
            Switch Google Account
          </button>
          <button
            type="button"
            onClick={() => setMode('new_shop')}
            className={`border-b-2 pb-2.5 px-4 text-sm font-medium transition-colors cursor-pointer ${
              mode === 'new_shop'
                ? 'border-neutral-950 text-neutral-950'
                : 'border-transparent text-neutral-500 hover:text-neutral-950'
            }`}
          >
            Create New Shop
          </button>
        </div>

        {mode === 'accounts' ? (
          <div className="mt-6 space-y-3">
            {mounted && isFirebaseConfigured && auth && (
              <div className="mb-4">
                <button
                  type="button"
                  disabled={signingIn}
                  onClick={async () => {
                    if (!auth || signingIn) return;
                    setSigningIn(true);
                    setAuthError(null);
                    try {
                      const provider = new GoogleAuthProvider();
                      provider.setCustomParameters({ prompt: 'select_account' });
                      await signInWithPopup(auth, provider);
                      if (onSuccess) {
                        onSuccess();
                      } else {
                        onClose();
                      }
                    } catch (err: unknown) {
                      const errorObj = err as { code?: string; message?: string };
                      const code = errorObj?.code || 'auth/unknown';
                      const msg = errorObj?.message || String(err);
                      console.warn('[AuthAndShopModal] Google sign-in error:', err);
                      setAuthError(`${code}: ${msg}`);
                    } finally {
                      setSigningIn(false);
                    }
                  }}
                  className={`flex w-full items-center justify-center gap-3 border border-neutral-300 bg-white px-4 py-3 text-sm font-semibold text-neutral-800 shadow-xs hover:bg-neutral-50 cursor-pointer ${
                    signingIn ? 'opacity-70 cursor-wait' : ''
                  }`}
                >
                  <svg className="h-5 w-5" viewBox="0 0 24 24">
                    <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" />
                    <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" />
                    <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.06H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.94l2.85-2.22.81-.63z" />
                    <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.06l3.66 2.84c.87-2.6 3.3-4.52 6.16-4.52z" />
                  </svg>
                  {signingIn ? 'Connecting to Google...' : 'Continue with Google'}
                </button>
                {authError && (
                  <div className="mt-2.5 rounded-sm border border-red-300 bg-red-50 p-2.5 text-xs text-red-700">
                    <p className="font-semibold">Sign-in could not be completed:</p>
                    <p className="mt-0.5 break-words font-mono text-[11px]">{authError}</p>
                  </div>
                )}
                <div className="relative my-4 flex items-center justify-center">
                  <div className="absolute inset-0 flex items-center"><div className="w-full border-t border-neutral-200" /></div>
                  <span className="relative bg-white px-3 text-xs uppercase tracking-wider text-neutral-400">or use demo fixtures</span>
                </div>
              </div>
            )}
            {DEMO_ACCOUNTS.map((acct) => {
              const isActive = currentSession.uid === acct.session.uid;
              return (
                <button
                  key={acct.session.uid}
                  type="button"
                  onClick={() => {
                    onSelectDemoAccount(acct.session.uid);
                    onClose();
                  }}
                  className={`flex w-full items-center justify-between border p-4 text-left transition-colors cursor-pointer ${
                    isActive
                      ? 'border-neutral-950 bg-neutral-950 text-white'
                      : 'border-neutral-200 bg-white text-neutral-950 hover:border-neutral-400'
                  }`}
                >
                  <div>
                    <div className="text-sm font-semibold">{acct.shop.shopName}</div>
                    <div
                      className={`mt-1 text-xs ${
                        isActive ? 'text-neutral-300' : 'text-neutral-500'
                      }`}
                    >
                      {acct.session.email} · {acct.shop.city}
                    </div>
                  </div>
                  <span className="text-xs font-medium whitespace-nowrap">
                    {isActive ? 'Active' : 'Sign in'}
                  </span>
                </button>
              );
            })}

            <button
              type="button"
              onClick={() => {
                onSwitchToGuest();
                onClose();
              }}
              className="flex w-full items-center justify-between border border-neutral-200 bg-neutral-50 p-4 text-left text-neutral-950 hover:border-neutral-400 cursor-pointer"
            >
              <div>
                <div className="text-sm font-semibold">Guest Sample Mode</div>
                <div className="mt-1 text-xs text-neutral-500">
                  Synthetic handloom catalog · Isolated from merchant accounts
                </div>
              </div>
              <span className="text-xs font-medium whitespace-nowrap">
                {currentSession.mode === 'guest' ? 'Active' : 'Use Guest'}
              </span>
            </button>
          </div>
        ) : (
          <form onSubmit={handleCreateSubmit} className="mt-6 space-y-4" noValidate>
            <div>
              <label htmlFor="setup-email" className="block text-xs font-medium text-neutral-700">
                Google Account Email
              </label>
              <input
                id="setup-email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="merchant@example.com"
                className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
              />
              {errors.email && <p className="mt-1 text-xs text-neutral-950 font-medium">{errors.email}</p>}
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="setup-shop" className="block text-xs font-medium text-neutral-700">
                  Shop Name
                </label>
                <input
                  id="setup-shop"
                  type="text"
                  value={shopName}
                  onChange={(e) => setShopName(e.target.value)}
                  placeholder="Varanasi Silk Collective"
                  className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                />
                {errors.shopName && <p className="mt-1 text-xs text-neutral-950 font-medium">{errors.shopName}</p>}
              </div>

              <div>
                <label htmlFor="setup-owner" className="block text-xs font-medium text-neutral-700">
                  Owner Name
                </label>
                <input
                  id="setup-owner"
                  type="text"
                  value={ownerName}
                  onChange={(e) => setOwnerName(e.target.value)}
                  placeholder="Kavita Verma"
                  className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                />
                {errors.ownerName && <p className="mt-1 text-xs text-neutral-950 font-medium">{errors.ownerName}</p>}
              </div>
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="setup-city" className="block text-xs font-medium text-neutral-700">
                  City
                </label>
                <input
                  id="setup-city"
                  type="text"
                  value={city}
                  onChange={(e) => setCity(e.target.value)}
                  placeholder="Chanderi, MP"
                  className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                />
                {errors.city && <p className="mt-1 text-xs text-neutral-950 font-medium">{errors.city}</p>}
              </div>

              <div>
                <label htmlFor="setup-dialect" className="block text-xs font-medium text-neutral-700">
                  Preferred Voice Dialect
                </label>
                <select
                  id="setup-dialect"
                  value={preferredDialect}
                  onChange={(e) => setPreferredDialect(e.target.value as PreferredDialect)}
                  className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                >
                  {DIALECTS.map((d) => (
                    <option key={d} value={d}>
                      {d}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="flex justify-end gap-3 pt-2">
              <button
                type="button"
                onClick={onClose}
                className="border border-neutral-300 px-4 py-2 text-sm font-medium text-neutral-700 hover:bg-neutral-50 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="bg-neutral-950 px-5 py-2 text-sm font-medium text-white hover:bg-neutral-800 cursor-pointer"
              >
                Create Isolated Shop
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}

interface ProductModalProps {
  open: boolean;
  editingProduct: CatalogProduct | null;
  onClose: () => void;
  onSave: (product: CatalogProduct) => void;
}

export function ProductModal({ open, editingProduct, onClose, onSave }: ProductModalProps) {
  const [nameEnglish, setNameEnglish] = useState('');
  const [nameRegional, setNameRegional] = useState('');
  const [priceInr, setPriceInr] = useState('');
  const [stockQty, setStockQty] = useState('');
  const [category, setCategory] = useState<ProductCategory>('Sarees');
  const [unit, setUnit] = useState<'pcs' | 'meters'>('pcs');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [authError, setAuthError] = useState<string | null>(null);
  const [mounted, setMounted] = useState(false);
  const [signingIn, setSigningIn] = useState(false);

  useEffect(() => {
    setMounted(true);
  }, []);

  useEffect(() => {
    if (editingProduct) {
      setNameEnglish(editingProduct.nameEnglish);
      setNameRegional(editingProduct.nameRegional);
      setPriceInr(String(editingProduct.priceInr));
      setStockQty(String(editingProduct.stockQty));
      setCategory(editingProduct.category);
      setUnit(editingProduct.unit);
    } else {
      setNameEnglish('');
      setNameRegional('');
      setPriceInr('');
      setStockQty('');
      setCategory('Sarees');
      setUnit('pcs');
    }
    setErrors({});
  }, [editingProduct, open]);

  if (!open) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const numericPrice = Number.parseFloat(priceInr);
    const numericStock = Number.parseInt(stockQty, 10);
    const validation = validateProductDraft({
      nameEnglish,
      priceInr: numericPrice,
      stockQty: Number.isNaN(numericStock) ? -1 : numericStock,
    });
    if (Object.keys(validation).length > 0) {
      setErrors(validation);
      return;
    }

    const cleanName = nameEnglish.trim();
    const product: CatalogProduct = {
      id: editingProduct?.id || `sku_${Date.now().toString(36)}`,
      nameEnglish: cleanName,
      nameRegional: nameRegional.trim() || buildRegionalLabel(cleanName),
      priceInr: Math.round(numericPrice),
      stockQty: numericStock,
      category,
      unit,
      source: 'Web Edit',
      imageUrl: editingProduct?.imageUrl,
      draftTranscript: editingProduct?.draftTranscript,
      updatedAt: new Date().toISOString(),
    };

    onSave(product);
    onClose();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="product-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center bg-neutral-950/60 p-4 backdrop-blur-xs"
    >
      <div className="w-full max-w-lg border border-neutral-200 bg-white p-6 sm:p-8">
        <div className="flex items-center justify-between border-b border-neutral-200 pb-4">
          <h2 id="product-modal-title" className="text-lg font-semibold text-neutral-950">
            {editingProduct ? 'Edit Catalog Entry' : 'Add Catalog Entry'}
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close product modal"
            className="flex h-9 w-9 items-center justify-center border border-neutral-200 text-neutral-700 hover:bg-neutral-100 cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="mt-6 space-y-4" noValidate>
          <div>
            <label htmlFor="prod-en" className="block text-xs font-medium text-neutral-700">
              Item Name (English)
            </label>
            <input
              id="prod-en"
              type="text"
              value={nameEnglish}
              onChange={(e) => setNameEnglish(e.target.value)}
              placeholder="Chanderi Silk Dupatta"
              className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
            />
            {errors.nameEnglish && (
              <p className="mt-1 text-xs font-medium text-neutral-950">{errors.nameEnglish}</p>
            )}
          </div>

          <div>
            <label htmlFor="prod-reg" className="block text-xs font-medium text-neutral-700">
              Regional Name (Optional)
            </label>
            <input
              id="prod-reg"
              type="text"
              value={nameRegional}
              onChange={(e) => setNameRegional(e.target.value)}
              placeholder="चंदेरी सिल्क दुपट्टा"
              className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
            />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label htmlFor="prod-price" className="block text-xs font-medium text-neutral-700">
                Price (INR)
              </label>
              <input
                id="prod-price"
                type="number"
                min="1"
                value={priceInr}
                onChange={(e) => setPriceInr(e.target.value)}
                placeholder="1650"
                className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm tabular-nums text-neutral-950 focus:border-neutral-950 focus:outline-none"
              />
              {errors.priceInr && (
                <p className="mt-1 text-xs font-medium text-neutral-950">{errors.priceInr}</p>
              )}
            </div>

            <div>
              <label htmlFor="prod-stock" className="block text-xs font-medium text-neutral-700">
                Stock Quantity
              </label>
              <input
                id="prod-stock"
                type="number"
                min="0"
                step="1"
                value={stockQty}
                onChange={(e) => setStockQty(e.target.value)}
                placeholder="8"
                className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm tabular-nums text-neutral-950 focus:border-neutral-950 focus:outline-none"
              />
              {errors.stockQty && (
                <p className="mt-1 text-xs font-medium text-neutral-950">{errors.stockQty}</p>
              )}
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label htmlFor="prod-cat" className="block text-xs font-medium text-neutral-700">
                Category
              </label>
              <select
                id="prod-cat"
                value={category}
                onChange={(e) => setCategory(e.target.value as ProductCategory)}
                className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
              >
                <option value="Sarees">Sarees</option>
                <option value="Dupattas">Dupattas</option>
                <option value="Stoles">Stoles</option>
                <option value="Yardage">Yardage</option>
              </select>
            </div>

            <div>
              <label htmlFor="prod-unit" className="block text-xs font-medium text-neutral-700">
                Unit
              </label>
              <select
                id="prod-unit"
                value={unit}
                onChange={(e) => setUnit(e.target.value as 'pcs' | 'meters')}
                className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
              >
                <option value="pcs">pcs</option>
                <option value="meters">meters</option>
              </select>
            </div>
          </div>

          <div className="flex justify-end gap-3 pt-3">
            <button
              type="button"
              onClick={onClose}
              className="border border-neutral-300 px-4 py-2 text-sm font-medium text-neutral-700 hover:bg-neutral-50 cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="bg-neutral-950 px-5 py-2 text-sm font-medium text-white hover:bg-neutral-800 cursor-pointer"
            >
              {editingProduct ? 'Save Changes' : 'Add to Catalog'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

interface ShareCatalogCardModalProps {
  product: CatalogProduct | null;
  shop: ShopProfile;
  onClose: () => void;
}

export function ShareCatalogCardModal({ product, shop, onClose }: ShareCatalogCardModalProps) {
  const [copied, setCopied] = useState(false);

  if (!product) return null;

  const shareText = buildBilingualShareText(product, shop.shopName);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(shareText);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    }
  };

  const handleDownloadCard = () => {
    const canvas = document.createElement('canvas');
    canvas.width = 960;
    canvas.height = 540;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    ctx.fillStyle = '#0A0A0A';
    ctx.fillRect(0, 0, 960, 540);
    ctx.strokeStyle = '#262626';
    ctx.lineWidth = 2;
    ctx.strokeRect(32, 32, 896, 476);

    ctx.fillStyle = '#A3A3A3';
    ctx.font = '500 20px "Plus Jakarta Sans", sans-serif';
    ctx.fillText(`${shop.shopName} · ${shop.city}`, 72, 96);

    ctx.fillStyle = '#FFFFFF';
    ctx.font = '600 40px "Plus Jakarta Sans", sans-serif';
    ctx.fillText(product.nameEnglish.slice(0, 40), 72, 190);

    ctx.fillStyle = '#D4D4D4';
    ctx.font = '400 28px "Plus Jakarta Sans", sans-serif';
    ctx.fillText(product.nameRegional.slice(0, 44), 72, 248);

    ctx.fillStyle = '#FFFFFF';
    ctx.font = '700 56px "Plus Jakarta Sans", sans-serif';
    ctx.fillText(formatInr(product.priceInr), 72, 380);

    ctx.fillStyle = '#A3A3A3';
    ctx.font = '500 22px "Plus Jakarta Sans", sans-serif';
    ctx.fillText(
      `${product.stockQty} ${product.unit} available · SKU ${product.id}`,
      72,
      446
    );

    const link = document.createElement('a');
    link.download = `${product.id}-catalog-card.png`;
    link.href = canvas.toDataURL('image/png');
    link.click();
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="share-card-title"
      className="fixed inset-0 z-50 flex items-center justify-center bg-neutral-950/60 p-4 backdrop-blur-xs"
    >
      <div className="w-full max-w-xl border border-neutral-200 bg-white p-6 sm:p-8">
        <div className="flex items-center justify-between border-b border-neutral-200 pb-4">
          <div>
            <h2 id="share-card-title" className="text-lg font-semibold text-neutral-950">
              Bilingual Shareable Catalog Card
            </h2>
            <p className="mt-0.5 text-xs text-neutral-500">
              Reviewed listing preview for WhatsApp or buyer handoff
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close share card preview"
            className="flex h-9 w-9 items-center justify-center border border-neutral-200 text-neutral-700 hover:bg-neutral-100 cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-6 border border-neutral-950 bg-neutral-950 p-6 text-white">
          <div className="flex flex-col gap-6 sm:flex-row sm:items-center">
            <div className="w-full shrink-0 overflow-hidden border border-neutral-800 sm:w-48">
              <OptimizedImage
                src={product.imageUrl}
                alt={product.nameEnglish}
                aspectClass="aspect-[4/3]"
                fallbackTitle={product.category}
              />
            </div>
            <div className="flex min-w-0 flex-1 flex-col justify-between gap-4">
              <div>
                <div className="text-xs text-neutral-400">
                  {shop.shopName} · {shop.city}
                </div>
                <h3 className="mt-2 text-xl font-semibold tracking-tight text-white">
                  {product.nameEnglish}
                </h3>
                <p className="mt-1 text-sm text-neutral-300">{product.nameRegional}</p>
              </div>
              <div className="flex items-end justify-between border-t border-neutral-800 pt-4">
                <div>
                  <div className="text-xs text-neutral-400">Catalog Price</div>
                  <div className="text-2xl font-semibold tabular-nums text-white">
                    {formatInr(product.priceInr)}
                  </div>
                </div>
                <div className="text-right text-xs text-neutral-300 tabular-nums">
                  {product.stockQty} {product.unit} available
                </div>
              </div>
            </div>
          </div>
        </div>

        <div className="mt-5 flex flex-wrap items-center justify-end gap-3">
          <button
            type="button"
            onClick={handleCopy}
            className="inline-flex items-center gap-2 border border-neutral-300 px-4 py-2 text-sm font-medium text-neutral-950 hover:bg-neutral-50 cursor-pointer"
          >
            {copied ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}
            {copied ? 'Copied Listing' : 'Copy Bilingual Text'}
          </button>
          <button
            type="button"
            onClick={handleDownloadCard}
            className="inline-flex items-center gap-2 bg-neutral-950 px-4 py-2 text-sm font-medium text-white hover:bg-neutral-800 cursor-pointer"
          >
            <Download className="h-4 w-4" />
            Download PNG Card
          </button>
        </div>
      </div>
    </div>
  );
}
