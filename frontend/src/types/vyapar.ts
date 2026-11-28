export type PreferredDialect =
  | 'Hinglish (hi-IN / en-IN)'
  | 'Hindi (hi-IN)'
  | 'Marathi (mr-IN)'
  | 'Tamil (ta-IN)'
  | 'English (en-IN)';

export type ProductCategory = 'Sarees' | 'Dupattas' | 'Stoles' | 'Yardage';

export type ConnectionStatus = 'live' | 'loading' | 'reconnecting' | 'error';

export interface ShopProfile {
  uid: string;
  shopName: string;
  ownerName: string;
  city: string;
  preferredDialect: PreferredDialect;
  onboardingCompleted: boolean;
  updatedAt: string;
}

export interface CatalogProduct {
  id: string;
  nameEnglish: string;
  nameRegional: string;
  priceInr: number;
  stockQty: number;
  category: ProductCategory;
  unit: 'pcs' | 'meters';
  source: 'Android Voice' | 'Web Edit' | 'Sample Seed';
  imageUrl?: string;
  draftTranscript?: string;
  updatedAt: string;
}

export interface AuthSession {
  mode: 'guest' | 'authenticated';
  uid: string;
  email: string;
  displayName: string;
}

export interface SyncEvent {
  id: string;
  origin: 'android' | 'web';
  action: 'create' | 'stock_update' | 'shop_rename' | 'reconnect_flush';
  summary: string;
  documentId: string;
  timestamp: string;
}

export interface RehearsalRun {
  id: string;
  mode: 'voice' | 'manual';
  durationSeconds: number;
  skuName: string;
  timestamp: string;
}

export interface ParsedVoiceDraft {
  nameEnglish: string;
  nameRegional: string;
  priceInr: number;
  stockQty: number;
  category: ProductCategory;
  unit: 'pcs' | 'meters';
  notes: string;
}
