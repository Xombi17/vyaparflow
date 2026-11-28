import type {
  CatalogProduct,
  ParsedVoiceDraft,
  PreferredDialect,
  ProductCategory,
} from '../types/vyapar';

const HINGLISH_NUMBER_MAP: Record<string, number> = {
  ek: 1,
  one: 1,
  do: 2,
  two: 2,
  teen: 3,
  three: 3,
  chaar: 4,
  char: 4,
  four: 4,
  paanch: 5,
  panch: 5,
  five: 5,
  chhah: 6,
  chhe: 6,
  che: 6,
  six: 6,
  saat: 7,
  seven: 7,
  aath: 8,
  eight: 8,
  nau: 9,
  nine: 9,
  das: 10,
  ten: 10,
  gyarah: 11,
  baarah: 12,
  barah: 12,
  terah: 13,
  chaudah: 14,
  pandrah: 15,
  solah: 16,
  satrah: 17,
  atharah: 18,
  unnees: 19,
  bees: 20,
  pachees: 25,
  tees: 30,
  chalees: 40,
  pachaas: 50,
  saath: 60,
  sattar: 70,
  assi: 80,
  nabbe: 90,
};

function parseSpokenNumberSequence(tokens: string[]): number | null {
  let total = 0;
  let current = 0;
  let matched = false;

  for (const raw of tokens) {
    const token = raw.toLowerCase().replace(/[^a-z0-9]/g, '');
    if (!token) continue;

    if (/^\d+$/.test(token)) {
      const val = Number.parseInt(token, 10);
      current += val;
      matched = true;
      continue;
    }

    if (token in HINGLISH_NUMBER_MAP) {
      current += HINGLISH_NUMBER_MAP[token];
      matched = true;
      continue;
    }

    if (token === 'sau' || token === 'hundred') {
      current = (current === 0 ? 1 : current) * 100;
      matched = true;
      continue;
    }

    if (token === 'hazaar' || token === 'hazar' || token === 'thousand') {
      total += (current === 0 ? 1 : current) * 1000;
      current = 0;
      matched = true;
    }
  }

  if (!matched) return null;
  return total + current;
}

export function inferCategory(text: string): { category: ProductCategory; unit: 'pcs' | 'meters' } {
  const lower = text.toLowerCase();
  if (lower.includes('meter') || lower.includes('metre') || lower.includes('fabric') || lower.includes('than') || lower.includes('yardage') || lower.includes('ikat')) {
    return { category: 'Yardage', unit: lower.includes('meter') || lower.includes('metre') ? 'meters' : 'pcs' };
  }
  if (lower.includes('dupatta') || lower.includes('odhni')) {
    return { category: 'Dupattas', unit: 'pcs' };
  }
  if (lower.includes('stole') || lower.includes('shawl') || lower.includes('muffler')) {
    return { category: 'Stoles', unit: 'pcs' };
  }
  return { category: 'Sarees', unit: 'pcs' };
}

const REGIONAL_TERM_MAP: Array<[RegExp, string]> = [
  [/banarasi/i, 'बनारसी'],
  [/chanderi/i, 'चंदेरी'],
  [/tussar/i, 'तसर'],
  [/ikat/i, 'इकत'],
  [/khadi/i, 'खादी'],
  [/katan/i, 'कतान'],
  [/silk/i, 'सिल्क'],
  [/cotton/i, 'कॉटन'],
  [/saree|sari/i, 'साड़ी'],
  [/dupatta/i, 'दुपट्टा'],
  [/stole/i, 'स्टोल'],
  [/zari/i, 'ज़री'],
  [/laal|crimson|red/i, 'लाल'],
  [/ivory|safed|off-white|cream/i, 'सफ़ेद'],
  [/indigo|neela|blue/i, 'नीला'],
  [/natural|beige/i, 'नेचुरल'],
];

export function buildRegionalLabel(englishName: string): string {
  const matchedTerms: string[] = [];
  for (const [pattern, hindi] of REGIONAL_TERM_MAP) {
    if (pattern.test(englishName) && !matchedTerms.includes(hindi)) {
      matchedTerms.push(hindi);
    }
  }
  return matchedTerms.length > 0 ? matchedTerms.join(' ') : englishName;
}

export function parseHinglishVoiceInput(transcript: string): ParsedVoiceDraft {
  const cleaned = transcript.trim();
  if (!cleaned) {
    return {
      nameEnglish: '',
      nameRegional: '',
      priceInr: 0,
      stockQty: 0,
      category: 'Sarees',
      unit: 'pcs',
      notes: 'Speak or enter an item description to extract name, price, and stock.',
    };
  }

  const clauses = cleaned.split(/[,;]+/).map((part) => part.trim()).filter(Boolean);
  let priceInr = 0;
  let stockQty = 0;
  const nameFragments: string[] = [];

  for (const clause of clauses) {
    const lower = clause.toLowerCase();
    const isPriceClause = /(rupaye|rupees|rs|inr|₹|price|ka|ke|ki)/i.test(lower) && !/(piece|pieces|pcs|meter|meters|stock|qty)/i.test(lower);
    const isStockClause = /(piece|pieces|pcs|meter|meters|metre|stock|qty|units?)/i.test(lower);

    const digitsMatch = clause.match(/₹?\s*(\d[\d,]*)/);
    const tokens = clause.split(/\s+/);

    if (isPriceClause) {
      const parsedSpoken = parseSpokenNumberSequence(tokens);
      if (parsedSpoken !== null && parsedSpoken > 0) {
        priceInr = parsedSpoken;
      } else if (digitsMatch) {
        priceInr = Number.parseInt(digitsMatch[1].replace(/,/g, ''), 10);
      }
      continue;
    }

    if (isStockClause) {
      const parsedSpoken = parseSpokenNumberSequence(tokens);
      if (parsedSpoken !== null && parsedSpoken >= 0) {
        stockQty = parsedSpoken;
      } else if (digitsMatch) {
        stockQty = Number.parseInt(digitsMatch[1].replace(/,/g, ''), 10);
      }
      continue;
    }

    // Check if the first clause leads with a quantity like "Do Chanderi cotton dupatta"
    const leadingQty = parseSpokenNumberSequence(tokens.slice(0, 1));
    if (leadingQty !== null && stockQty === 0 && tokens.length > 1) {
      stockQty = leadingQty;
      nameFragments.push(tokens.slice(1).join(' '));
    } else {
      nameFragments.push(clause);
    }
  }

  // Fallback extraction from whole transcript if single-clause input
  if (priceInr === 0) {
    const fallbackPrice = cleaned.match(/(?:₹|rs\.?|inr)\s*(\d[\d,]*)/i) || cleaned.match(/(\d{3,6})\s*(?:rupaye|rupees|rs|inr)?/i);
    if (fallbackPrice) {
      priceInr = Number.parseInt(fallbackPrice[1].replace(/,/g, ''), 10);
    }
  }

  if (stockQty === 0) {
    const fallbackStock = cleaned.match(/(\d+)\s*(?:piece|pieces|pcs|meter|meters|units?)/i);
    if (fallbackStock) {
      stockQty = Number.parseInt(fallbackStock[1], 10);
    } else {
      stockQty = 1;
    }
  }

  const rawName = (nameFragments.join(' ') || cleaned)
    .replace(/^(ek|do|teen|chaar|paanch|chhah|aath|das)\s+/i, '')
    .replace(/\b(mein|hai|stock|rupaye|rupees|piece|pieces|pcs)\b/gi, '')
    .replace(/\s+/g, ' ')
    .trim();

  const nameEnglish = rawName
    .split(' ')
    .map((word) => (word.length > 0 ? word[0].toUpperCase() + word.slice(1) : ''))
    .join(' ');

  const { category, unit } = inferCategory(nameEnglish);
  const nameRegional = buildRegionalLabel(nameEnglish);

  return {
    nameEnglish: nameEnglish || 'Handloom Textile Item',
    nameRegional,
    priceInr: priceInr > 0 ? priceInr : 1200,
    stockQty,
    category,
    unit,
    notes: 'Extracted from Hinglish speech. Review and confirm before saving.',
  };
}

export function formatInr(amount: number): string {
  const safe = Number.isFinite(amount) ? Math.round(amount) : 0;
  return `₹${safe.toLocaleString('en-IN')}`;
}

export function queryLowStockItems(
  products: CatalogProduct[],
  query = 'low stock',
  defaultThreshold = 5
): { items: CatalogProduct[]; threshold: number; readback: string } {
  const numMatch = query.match(/(\d+)/);
  const threshold = numMatch ? Math.max(0, Number.parseInt(numMatch[1], 10)) : defaultThreshold;
  const items = products
    .filter((item) => item.stockQty <= threshold)
    .sort((a, b) => a.stockQty - b.stockQty);

  if (items.length === 0) {
    return {
      items: [],
      threshold,
      readback: `All ${products.length} catalog entries have more than ${threshold} units in stock.`,
    };
  }

  const topNames = items
    .slice(0, 3)
    .map((item) => `${item.nameEnglish} (${item.stockQty} ${item.unit})`)
    .join(', ');

  return {
    items,
    threshold,
    readback: `${items.length} item${items.length === 1 ? '' : 's'} at or below ${threshold} units: ${topNames}.`,
  };
}

export function upsertCatalogProduct(
  products: CatalogProduct[],
  incoming: CatalogProduct
): CatalogProduct[] {
  const existingIdx = products.findIndex((p) => p.id === incoming.id);
  if (existingIdx === -1) {
    return [incoming, ...products];
  }
  const next = [...products];
  next[existingIdx] = incoming;
  return next;
}

export function validateShopSetup(input: {
  shopName: string;
  ownerName: string;
  city: string;
  preferredDialect: PreferredDialect;
}): Record<string, string> {
  const errors: Record<string, string> = {};
  if (!input.shopName.trim() || input.shopName.trim().length < 2) {
    errors.shopName = 'Enter a shop name with at least 2 characters.';
  }
  if (!input.ownerName.trim() || input.ownerName.trim().length < 2) {
    errors.ownerName = 'Enter the owner or merchant name.';
  }
  if (!input.city.trim() || input.city.trim().length < 2) {
    errors.city = 'Enter the shop city or town.';
  }
  if (!input.preferredDialect) {
    errors.preferredDialect = 'Select a preferred voice dialect.';
  }
  return errors;
}

export function validateProductDraft(input: {
  nameEnglish: string;
  priceInr: number;
  stockQty: number;
}): Record<string, string> {
  const errors: Record<string, string> = {};
  if (!input.nameEnglish.trim() || input.nameEnglish.trim().length < 2) {
    errors.nameEnglish = 'Product name in English is required.';
  }
  if (!Number.isFinite(input.priceInr) || input.priceInr <= 0) {
    errors.priceInr = 'Enter a valid price greater than ₹0.';
  }
  if (!Number.isInteger(input.stockQty) || input.stockQty < 0) {
    errors.stockQty = 'Stock quantity must be a whole number (0 or higher).';
  }
  return errors;
}

export function buildBilingualShareText(product: CatalogProduct, shopName: string): string {
  const stockLine =
    product.stockQty > 0
      ? `In Stock: ${product.stockQty} ${product.unit}`
      : 'Currently Out of Stock';
  return [
    `${shopName} — Catalog Entry`,
    `${product.nameEnglish}`,
    `${product.nameRegional}`,
    `Price: ${formatInr(product.priceInr)} · ${stockLine}`,
    `SKU ID: ${product.id}`,
  ].join('\n');
}

export function computeCatalogMetrics(products: CatalogProduct[], lowThreshold = 5) {
  const totalSkus = products.length;
  const totalUnits = products.reduce((sum, item) => sum + item.stockQty, 0);
  const inventoryValueInr = products.reduce((sum, item) => sum + item.priceInr * item.stockQty, 0);
  const lowStockCount = products.filter((item) => item.stockQty <= lowThreshold).length;
  return {
    totalSkus,
    totalUnits,
    inventoryValueInr,
    lowStockCount,
  };
}
