// Mirrors android/app/.../data/VyaparModels.kt. Field names match the Firestore contract.
export type DialectTag = 'hi-IN' | 'mr-IN' | 'ta-IN' | 'en-IN';

export interface MerchantProfile {
  id: string;
  shopName: string;
  ownerName: string;
  gstin: string;
  city: string;
  businessCategory: string;
  preferredDialect: DialectTag;
  upiId: string;
  udyamNumber?: string;
  onboardingCompleted: boolean;
}

export interface Product {
  id: string;
  skuCode: string;
  nameEnglish: string;
  nameRegional: string;
  category: string;
  priceInr: number;
  stockQty: number;
  unit: string;
  variants: string[];
  hsnCode: string;
  gstRatePercent: number;
  seoDescriptionEn: string;
  seoDescriptionRegional: string;
  photoThumbnailBase64?: string | null;
  lowStockThreshold?: number;
  ondcPublished: boolean;
  whatsappPublished: boolean;
}

export type OrderStatus = 'NEW' | 'PICKUP_SCHEDULED' | 'DISPATCHED' | 'DELIVERED' | 'CANCELLED';

export interface Order {
  id: string;
  orderNumber: string;
  buyerName: string;
  buyerCity: string;
  channel: 'ONDC' | 'WHATSAPP' | 'WALK_IN';
  productName: string;
  hsnCode: string;
  gstRatePercent: number;
  quantity: number;
  unitPriceInr: number;
  taxableAmountInr: number;
  gstAmountInr: number;
  totalAmountInr: number;
  paymentMode: string;
  upiRef?: string;
  status: OrderStatus;
  courierPartner?: string;
  pickupSlot?: string;
  trackingId?: string;
}

export type LedgerType = 'SALE' | 'UDHAAR_GIVEN' | 'UDHAAR_RECEIVED' | 'PURCHASE' | 'EXPENSE';

export interface LedgerEntry {
  id: string;
  entryType: LedgerType;
  partyName: string;
  description: string;
  amountInr: number;
  gstAmountInr: number;
  hsnCode?: string;
  paymentMode: string;
  settled: boolean;
  invoiceNumber?: string;
  createdAtMs: number;
}

export type TabKey = 'voice' | 'catalog' | 'orders' | 'khata';
