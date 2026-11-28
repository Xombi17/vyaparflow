// Fictional demo shop. Ported from android GuestDemoRepository (fixtures only, no real merchant data).
import type { LedgerEntry, MerchantProfile, Order, Product } from '../types';

const DAY = 86_400_000;
const daysAgo = (d: number) => Date.now() - d * DAY;

export const demoProfile = (): MerchantProfile => ({
  id: 'guest',
  shopName: 'Ananya Handlooms & Crafts',
  ownerName: 'Ananya Deshmukh',
  gstin: '27AAACA1234A1Z5',
  city: 'Pune, Maharashtra',
  businessCategory: 'Handloom & Apparel',
  preferredDialect: 'hi-IN',
  upiId: 'ananya.handlooms@upi',
  onboardingCompleted: true,
});

const p = (
  n: number, sku: string, en: string, reg: string, category: string, price: number, stock: number,
  unit: string, variants: string[], hsn: string, gst: number, seo: string, whatsapp = true,
): Product => ({
  id: `demo_prod_${n}`, skuCode: sku, nameEnglish: en, nameRegional: reg, category, priceInr: price,
  stockQty: stock, unit, variants, hsnCode: hsn, gstRatePercent: gst, seoDescriptionEn: seo, seoDescriptionRegional: seo,
  ondcPublished: true, whatsappPublished: whatsapp,
});

export const demoProducts = (): Product[] => [
  p(1, 'VF-KUR-101', 'Pure Cotton Handloom Kurta', 'शुद्ध कॉटन हैंडलूम कुर्ता', 'Handloom & Apparel', 850, 18, 'piece', ['M', 'L', 'XL'], '6205', 5, 'Breathable pure cotton handloom kurta woven by Pune artisans.'),
  p(2, 'VF-SAR-204', 'Paithani Silk Border Saree', 'पैठणी सिल्क बॉर्डर साड़ी', 'Handloom & Apparel', 2400, 3, 'piece', ['Emerald Green', 'Marigold Gold', 'Crimson'], '5007', 5, 'Authentic handwoven silk border Paithani saree with zari peacock pallu.'),
  p(3, 'VF-DIY-309', 'Handcrafted Brass Diya Set (Pack of 4)', 'हस्तनिर्मित पीतल दिया सेट (4 पीस)', 'Handicrafts & Decor', 650, 25, 'set', ['Antique Matte', 'Polished Gold'], '8306', 12, 'Solid handcrafted brass diyas for home decor and festive gifting.'),
  p(4, 'VF-KOL-412', 'Kolhapuri Handcrafted Leather Chappal', 'कोल्हापुरी हस्तनिर्मित चमड़े की चप्पल', 'Footwear & Bags', 1150, 4, 'pair', ['Size 7', 'Size 8', 'Size 9'], '6403', 12, 'GI-tagged hand-stitched Kolhapuri chappals from vegetable-tanned leather.'),
  p(5, 'VF-SAF-518', 'Organic Kashmiri Mongra Saffron (2g)', 'ऑर्गेनिक कश्मीरी केसर (2 ग्राम)', 'Kirana & Spices', 780, 14, 'tin', ['2g Gift Tin', '5g Family Pack'], '0910', 5, 'Pure Grade-A Pampore Mongra saffron strands in an airtight tin.'),
  p(6, 'VF-BED-622', 'Jaipur Block-Print Cotton Bedsheet', 'जयपुरी ब्लॉक-प्रिंट कॉटन बेडशीट', 'Home Furnishings', 1450, 11, 'set', ['King Size + 2 Covers', 'Queen Size'], '6304', 5, '100% cotton hand block-printed double bedsheet with pillow covers.'),
  p(7, 'VF-KUL-705', 'Terracotta Kulhad Tea Cup Set (6 pcs)', 'टेराकोटा कुल्हड़ चाय कप सेट (6 पीस)', 'Handicrafts & Decor', 420, 32, 'set', ['Natural Clay', 'Warli Hand-Painted'], '6912', 12, 'Reusable kiln-fired terracotta tea kulhads by rural Maharashtra potters.'),
  p(8, 'VF-DUP-814', 'Banarasi Brocade Festive Dupatta', 'बनारसी ब्रोकेड फेस्टिव दुपट्टा', 'Handloom & Apparel', 1680, 2, 'piece', ['Royal Maroon', 'Peacock Teal'], '6214', 5, 'Rich zari-woven Banarasi festive dupatta with tassel edging.'),
  p(9, 'VF-OIL-903', 'Wooden Ghani Groundnut Oil (1L)', 'लकड़ी घानी मूंगफली तेल (1 लीटर)', 'Kirana & Grocery', 340, 28, 'bottle', ['1 Litre', '5 Litre Tin'], '1508', 5, 'Unrefined cold-pressed kachi ghani groundnut oil.', false),
  p(10, 'VF-JUT-950', 'Hand-Embroidered Jute Tote Bag', 'हाथ की कढ़ाई वाला जूट टोट बैग', 'Footwear & Bags', 590, 19, 'piece', ['Indigo Floral', 'Saffron Geometric'], '4202', 18, 'Hand-embroidered jute tote, sturdy and reusable.'),
];

const o = (
  n: number, num: string, buyer: string, city: string, channel: Order['channel'], product: string, hsn: string,
  gst: number, qty: number, unit: number, taxable: number, gstAmt: number, total: number, ref: string,
  status: Order['status'], courier?: string, slot?: string, tracking?: string,
): Order => ({
  id: `demo_ord_${n}`, orderNumber: num, buyerName: buyer, buyerCity: city, channel, productName: product,
  hsnCode: hsn, gstRatePercent: gst, quantity: qty, unitPriceInr: unit, taxableAmountInr: taxable,
  gstAmountInr: gstAmt, totalAmountInr: total, paymentMode: 'UPI_PAID', upiRef: ref, status,
  courierPartner: courier, pickupSlot: slot, trackingId: tracking,
});

export const demoOrders = (): Order[] => [
  o(1, 'ONDC-2026-4812', 'Rohan Kulkarni', 'Pune', 'ONDC', 'Pure Cotton Handloom Kurta (M)', '6205', 5, 2, 850, 1619.05, 80.95, 1700, 'UPI4829104921', 'NEW'),
  o(2, 'WHAT-2026-4903', 'Divya Nair', 'Bengaluru', 'WHATSAPP', 'Handcrafted Brass Diya Set (Pack of 4)', '8306', 12, 3, 650, 1741.07, 208.93, 1950, 'UPI6618309124', 'NEW'),
  o(3, 'ONDC-2026-4790', 'Harsh Patel', 'Ahmedabad', 'ONDC', 'Jaipur Block-Print Cotton Bedsheet', '6304', 5, 2, 1450, 2761.9, 138.1, 2900, 'UPI5519204480', 'NEW'),
  o(4, 'WHAT-2026-3109', 'Meera Joshi', 'Mumbai', 'WHATSAPP', 'Paithani Silk Border Saree', '5007', 5, 1, 2400, 2285.71, 114.29, 2400, 'UPI7712049821', 'PICKUP_SCHEDULED', 'Shiprocket Express', 'Today 4:00 PM', 'SR84719204IN'),
  o(5, 'ONDC-2026-3055', 'Karthik Reddy', 'Hyderabad', 'ONDC', 'Kolhapuri Handcrafted Leather Chappal', '6403', 12, 2, 1150, 2053.57, 246.43, 2300, 'UPI8810923412', 'PICKUP_SCHEDULED', 'Delhivery Surface', 'Tomorrow 10:00 AM', 'DL60291844IN'),
  o(6, 'ONDC-2026-2910', 'Pooja Sharma', 'Jaipur', 'ONDC', 'Banarasi Brocade Festive Dupatta', '6214', 5, 2, 1680, 3200, 160, 3360, 'UPI3310948271', 'DISPATCHED', 'Shiprocket Express', 'Yesterday 11:00 AM', 'SR55910283IN'),
  o(7, 'WHAT-2026-2844', 'Aarav Verma', 'New Delhi', 'WHATSAPP', 'Organic Kashmiri Mongra Saffron (2g)', '0910', 5, 3, 780, 2228.57, 111.43, 2340, 'UPI9042187364', 'DISPATCHED', 'BlueDart Air', '2 Days Ago 2:00 PM', 'BD77182930IN'),
  o(8, 'ONDC-2026-2711', 'Snehal Deshpande', 'Nagpur', 'ONDC', 'Hand-Embroidered Jute Tote Bag', '4202', 18, 4, 590, 2000, 360, 2360, 'UPI1192837465', 'DELIVERED', 'Delhivery Surface', '4 Days Ago', 'DL10928374IN'),
];

const l = (
  n: number, type: LedgerEntry['entryType'], party: string, desc: string, amount: number, gst: number,
  hsn: string | undefined, mode: string, settled: boolean, inv: string | undefined, ago: number,
): LedgerEntry => ({
  id: `demo_led_${n}`, entryType: type, partyName: party, description: desc, amountInr: amount,
  gstAmountInr: gst, hsnCode: hsn, paymentMode: mode, settled, invoiceNumber: inv, createdAtMs: daysAgo(ago),
});

export const demoLedger = (): LedgerEntry[] => [
  l(1, 'SALE', 'Rohan Kulkarni (Pune)', 'ONDC Order ONDC-2026-4812: 2x Pure Cotton Handloom Kurta', 1700, 80.95, '6205', 'UPI', true, 'ONDC-2026-4812', 0),
  l(2, 'SALE', 'Divya Nair (Bengaluru)', 'WhatsApp Order WHAT-2026-4903: 3x Brass Diya Set', 1950, 208.93, '8306', 'UPI', true, 'WHAT-2026-4903', 1),
  l(3, 'SALE', 'Harsh Patel (Ahmedabad)', 'ONDC Order ONDC-2026-4790: 2x Block-Print Bedsheet', 2900, 138.1, '6304', 'UPI', true, 'ONDC-2026-4790', 1),
  l(4, 'SALE', 'Meera Joshi (Mumbai)', 'WhatsApp Order WHAT-2026-3109: 1x Paithani Silk Saree', 2400, 114.29, '5007', 'UPI', true, 'WHAT-2026-3109', 2),
  l(5, 'SALE', 'Karthik Reddy (Hyderabad)', 'ONDC Order ONDC-2026-3055: 2x Kolhapuri Chappal', 2300, 246.43, '6403', 'UPI', true, 'ONDC-2026-3055', 3),
  l(6, 'SALE', 'Pooja Sharma (Jaipur)', 'ONDC Order ONDC-2026-2910: 2x Banarasi Dupatta', 3360, 160, '6214', 'UPI', true, 'ONDC-2026-2910', 4),
  l(7, 'SALE', 'Walk-in Store Counter', '5x Terracotta Kulhad Sets & 4x Groundnut Oil 1L', 3460, 289.76, '6912', 'CASH', true, 'INV-2026-1984', 5),
  l(8, 'UDHAAR_GIVEN', 'Suresh Textiles', '3 Pure Cotton Handloom Kurtas on 7-day credit', 2550, 0, '6205', 'UDHAAR', false, undefined, 2),
  l(9, 'UDHAAR_GIVEN', 'Kavita Boutique (Kothrud)', '2 Paithani Silk Sarees, promised UPI on Friday', 4200, 0, '5007', 'UDHAAR', false, undefined, 3),
  l(10, 'UDHAAR_GIVEN', 'Prakash Kirana Mart', 'Jaipur Bedsheet sample set on credit', 1450, 0, '6304', 'UDHAAR', false, undefined, 4),
  l(11, 'UDHAAR_GIVEN', 'Deepak Gift Emporium', '4 Brass Diya Sets, settled via UPI', 2600, 0, '8306', 'UPI', true, undefined, 6),
  l(12, 'PURCHASE', 'Solapur Cotton Handloom Mill', 'Raw handloom cotton fabric bale (40m)', 4850, 230.95, '5208', 'BANK', true, 'SUP-9021', 5),
  l(13, 'EXPENSE', 'Pune Packaging & Boxes', '100 corrugated ONDC shipping boxes & bubble wrap', 1420, 216.61, '4819', 'UPI', true, 'PKG-4412', 3),
  l(14, 'EXPENSE', 'MSEDCL Shop Electricity', 'Monthly shop electricity & studio lighting bill', 1180, 0, undefined, 'UPI', true, undefined, 6),
];
