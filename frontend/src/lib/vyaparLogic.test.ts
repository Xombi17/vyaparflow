import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildBilingualShareText,
  computeCatalogMetrics,
  formatInr,
  parseHinglishVoiceInput,
  queryLowStockItems,
  upsertCatalogProduct,
  validateProductDraft,
  validateShopSetup,
} from './vyaparLogic';
import type { CatalogProduct } from '../types/vyapar';

test('parseHinglishVoiceInput extracts item, INR price, and stock from Hinglish transcript', () => {
  const draft = parseHinglishVoiceInput(
    'Do Chanderi cotton dupatta, pandrah sau rupaye, aath piece'
  );
  assert.equal(draft.priceInr, 1500);
  assert.equal(draft.stockQty, 8);
  assert.equal(draft.category, 'Dupattas');
  assert.match(draft.nameEnglish, /Chanderi Cotton Dupatta/i);
  assert.match(draft.nameRegional, /चंदेरी/);
});

test('parseHinglishVoiceInput handles numeric digits and thousands', () => {
  const draft = parseHinglishVoiceInput(
    'Banarasi katan silk saree laal zari, chaar hazaar aath sau rupaye, 14 pieces'
  );
  assert.equal(draft.priceInr, 4800);
  assert.equal(draft.stockQty, 14);
  assert.equal(draft.category, 'Sarees');
});

test('upsertCatalogProduct updates existing document ID without duplicating SKU on reconnect', () => {
  const initial: CatalogProduct[] = [
    {
      id: 'sku_01',
      nameEnglish: 'Banarasi Silk Saree',
      nameRegional: 'बनारसी सिल्क साड़ी',
      priceInr: 4850,
      stockQty: 14,
      category: 'Sarees',
      unit: 'pcs',
      source: 'Android Voice',
      updatedAt: '2026-11-28T09:00:00Z',
    },
  ];

  const reconnectedUpdate: CatalogProduct = {
    ...initial[0],
    stockQty: 11,
    updatedAt: '2026-11-28T09:05:00Z',
  };

  const result = upsertCatalogProduct(initial, reconnectedUpdate);
  assert.equal(result.length, 1);
  assert.equal(result[0].id, 'sku_01');
  assert.equal(result[0].stockQty, 11);
});

test('queryLowStockItems finds and sorts items at or below threshold', () => {
  const products: CatalogProduct[] = [
    {
      id: 'a',
      nameEnglish: 'Item High',
      nameRegional: 'High',
      priceInr: 1000,
      stockQty: 12,
      category: 'Sarees',
      unit: 'pcs',
      source: 'Sample Seed',
      updatedAt: '2026-11-28T09:00:00Z',
    },
    {
      id: 'b',
      nameEnglish: 'Item Low',
      nameRegional: 'Low',
      priceInr: 1500,
      stockQty: 2,
      category: 'Dupattas',
      unit: 'pcs',
      source: 'Android Voice',
      updatedAt: '2026-11-28T09:00:00Z',
    },
    {
      id: 'c',
      nameEnglish: 'Item Critical',
      nameRegional: 'Critical',
      priceInr: 900,
      stockQty: 4,
      category: 'Stoles',
      unit: 'pcs',
      source: 'Web Edit',
      updatedAt: '2026-11-28T09:00:00Z',
    },
  ];

  const res = queryLowStockItems(products, 'Kaunsa maal 5 se kam hai?');
  assert.equal(res.threshold, 5);
  assert.equal(res.items.length, 2);
  assert.equal(res.items[0].id, 'b');
  assert.equal(res.items[1].id, 'c');
});

test('validation rejects empty required shop and product fields', () => {
  const shopErrors = validateShopSetup({
    shopName: '',
    ownerName: 'Meera',
    city: '',
    preferredDialect: 'Hinglish (hi-IN / en-IN)',
  });
  assert.ok(shopErrors.shopName);
  assert.ok(shopErrors.city);
  assert.equal(shopErrors.ownerName, undefined);

  const productErrors = validateProductDraft({
    nameEnglish: '',
    priceInr: 0,
    stockQty: -1,
  });
  assert.ok(productErrors.nameEnglish);
  assert.ok(productErrors.priceInr);
  assert.ok(productErrors.stockQty);
});

test('formatInr, share text, and catalog metrics return deterministic outputs', () => {
  assert.equal(formatInr(4850), '₹4,850');
  const sample: CatalogProduct = {
    id: 'sku_99',
    nameEnglish: 'Chanderi Silk Dupatta',
    nameRegional: 'चंदेरी सिल्क दुपट्टा',
    priceInr: 1650,
    stockQty: 3,
    category: 'Dupattas',
    unit: 'pcs',
    source: 'Android Voice',
    updatedAt: '2026-11-28T09:00:00Z',
  };
  const cardText = buildBilingualShareText(sample, 'Kaveri Handloom House');
  assert.match(cardText, /Kaveri Handloom House/);
  assert.match(cardText, /₹1,650/);
  assert.match(cardText, /चंदेरी सिल्क दुपट्टा/);

  const metrics = computeCatalogMetrics([sample], 5);
  assert.equal(metrics.totalSkus, 1);
  assert.equal(metrics.totalUnits, 3);
  assert.equal(metrics.inventoryValueInr, 4950);
  assert.equal(metrics.lowStockCount, 1);
});
