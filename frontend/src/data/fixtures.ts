import type { AuthSession, CatalogProduct, RehearsalRun, ShopProfile } from '../types/vyapar';

export const ASSETS = {
  heroAtelier: '/src/assets/images/hero_handloom_atelier_1795850089963.jpg',
  workflowVoice: '/src/assets/images/workflow_voice_shop_1795850090086.jpg',
  banarasiSaree: '/src/assets/images/catalog_banarasi_saree_1795850090319.jpg',
  chanderiDupatta: '/src/assets/images/catalog_chanderi_dupatta_1795850089604.jpg',
  ikatYardage: '/src/assets/images/catalog_ikat_yardage_1795850090335.jpg',
} as const;

export const GUEST_SESSION: AuthSession = {
  mode: 'guest',
  uid: 'guest_sample_kaveri',
  email: 'sample@vyaparflow.local',
  displayName: 'Guest Visitor (Synthetic Sample)',
};

export const DEMO_ACCOUNTS: Array<{
  session: AuthSession;
  shop: ShopProfile;
  products: CatalogProduct[];
}> = [
  {
    session: {
      mode: 'authenticated',
      uid: 'uid_kaveri_01',
      email: 'meera.handloom@example.com',
      displayName: 'Meera Deshmukh',
    },
    shop: {
      uid: 'uid_kaveri_01',
      shopName: 'Kaveri Handloom House',
      ownerName: 'Meera Deshmukh',
      city: 'Varanasi, Uttar Pradesh',
      preferredDialect: 'Hinglish (hi-IN / en-IN)',
      onboardingCompleted: true,
      updatedAt: '2026-11-28T09:15:00Z',
    },
    products: [
      {
        id: 'sku_banarasi_katan_01',
        nameEnglish: 'Banarasi Katan Silk Saree — Crimson Zari',
        nameRegional: 'बनारसी कतान सिल्क साड़ी — लाल ज़री',
        priceInr: 4850,
        stockQty: 14,
        category: 'Sarees',
        unit: 'pcs',
        source: 'Android Voice',
        imageUrl: ASSETS.banarasiSaree,
        draftTranscript: 'Banarasi katan silk saree laal zari, chaar hazaar aath sau pachaas rupaye, chaudah piece',
        updatedAt: '2026-11-28T09:12:00Z',
      },
      {
        id: 'sku_chanderi_dupatta_02',
        nameEnglish: 'Chanderi Cotton-Silk Dupatta — Ivory Border',
        nameRegional: 'चंदेरी कॉटन सिल्क दुपट्टा — सफ़ेद ज़री',
        priceInr: 1650,
        stockQty: 3,
        category: 'Dupattas',
        unit: 'pcs',
        source: 'Android Voice',
        imageUrl: ASSETS.chanderiDupatta,
        draftTranscript: 'Chanderi cotton silk dupatta ivory, solah sau pachaas rupaye, teen piece',
        updatedAt: '2026-11-28T09:04:00Z',
      },
      {
        id: 'sku_pochampally_ikat_03',
        nameEnglish: 'Pochampally Ikat Cotton Yardage — Charcoal Loom',
        nameRegional: 'पोचमपल्ली इकत कॉटन थान — चारकोल',
        priceInr: 680,
        stockQty: 26,
        category: 'Yardage',
        unit: 'meters',
        source: 'Web Edit',
        imageUrl: ASSETS.ikatYardage,
        updatedAt: '2026-11-28T08:48:00Z',
      },
      {
        id: 'sku_tussar_stole_04',
        nameEnglish: 'Bhagalpuri Tussar Silk Stole — Natural Unbleached',
        nameRegional: 'भागलपुरी तसर सिल्क स्टोल — नेचुरल',
        priceInr: 1350,
        stockQty: 4,
        category: 'Stoles',
        unit: 'pcs',
        source: 'Android Voice',
        draftTranscript: 'Tussar silk stole natural, terah sau pachaas rupaye, chaar piece',
        updatedAt: '2026-11-28T08:25:00Z',
      },
      {
        id: 'sku_maheshwari_saree_05',
        nameEnglish: 'Maheshwari Handloom Saree — Slate Temple Border',
        nameRegional: 'माहेश्वरी हैंडलूम साड़ी — स्लेट बॉर्डर',
        priceInr: 2950,
        stockQty: 2,
        category: 'Sarees',
        unit: 'pcs',
        source: 'Sample Seed',
        updatedAt: '2026-11-27T18:40:00Z',
      },
      {
        id: 'sku_khadi_dupatta_06',
        nameEnglish: 'Handspun Muslin Khadi Dupatta — Woven Selvedge',
        nameRegional: 'खादी मलमल दुपट्टा — बुना किनारा',
        priceInr: 1150,
        stockQty: 11,
        category: 'Dupattas',
        unit: 'pcs',
        source: 'Sample Seed',
        updatedAt: '2026-11-27T16:15:00Z',
      },
    ],
  },
  {
    session: {
      mode: 'authenticated',
      uid: 'uid_deccan_02',
      email: 'arjun.weaves@example.com',
      displayName: 'Arjun Kulkarni',
    },
    shop: {
      uid: 'uid_deccan_02',
      shopName: 'Deccan Loom Studio',
      ownerName: 'Arjun Kulkarni',
      city: 'Solapur, Maharashtra',
      preferredDialect: 'Marathi (mr-IN)',
      onboardingCompleted: true,
      updatedAt: '2026-11-28T08:00:00Z',
    },
    products: [
      {
        id: 'sku_solapur_chaddar_01',
        nameEnglish: 'Solapur Jacquard Cotton Chaddar — Twin Loom',
        nameRegional: 'सोलापूर जॅकवर्ड कॉटन चादर',
        priceInr: 920,
        stockQty: 18,
        category: 'Yardage',
        unit: 'pcs',
        source: 'Android Voice',
        imageUrl: ASSETS.ikatYardage,
        updatedAt: '2026-11-28T07:55:00Z',
      },
    ],
  },
];

export const HINGLISH_VOICE_PROMPTS: Array<{
  id: string;
  label: string;
  transcript: string;
}> = [
  {
    id: 'prompt_tussar',
    label: 'Tussar Silk Stole',
    transcript: 'Tussar silk stole natural beige, baarah sau rupaye, chhah piece',
  },
  {
    id: 'prompt_banarasi',
    label: 'Banarasi Organza Saree',
    transcript: 'Banarasi organza silk saree ivory zari, teen hazaar paanch sau rupaye, paanch piece',
  },
  {
    id: 'prompt_khadi',
    label: 'Khadi Cotton Yardage',
    transcript: 'Khadi cotton fabric indigo, char sau pachaas rupaye, bees meter',
  },
];

export const INITIAL_REHEARSAL_RUNS: RehearsalRun[] = [
  {
    id: 'run_seed_voice_1',
    mode: 'voice',
    durationSeconds: 8.4,
    skuName: 'Banarasi Katan Silk Saree',
    timestamp: '2026-11-28T09:12:00Z',
  },
  {
    id: 'run_seed_manual_1',
    mode: 'manual',
    durationSeconds: 34.2,
    skuName: 'Pochampally Ikat Cotton Yardage',
    timestamp: '2026-11-28T08:48:00Z',
  },
];
