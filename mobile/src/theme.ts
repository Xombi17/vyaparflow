// Mirrors frontend/app/globals.css :root tokens so the iOS app and the website look like one product.
export const colors = {
  frame: '#5a2a2e',      // outer maroon frame
  cream: '#e5e1d5',      // page cards
  paper: '#f3f0e7',      // raised surfaces, tables, sidebar
  field: '#fbfaf5',      // inputs, light buttons
  ink: '#1d1210',
  soft: '#6d675c',       // secondary text (web hero-sub)
  muted: '#8b857a',      // tertiary text
  maroon: '#3a1517',     // dark cards
  maroon2: '#2b0f11',
  burgundy: '#6e2c33',   // primary actions, active states
  burgundyHover: '#7f3640',
  burgundyTint: 'rgba(110,44,51,0.1)',
  onDark: '#f1ece0',
  onDarkDim: '#8f7771',
  line: 'rgba(29,18,16,0.12)',
  lineDark: 'rgba(255,255,255,0.14)',
  chip: 'rgba(255,255,255,0.55)',
  ok: '#3f7d58',
  okText: '#2f6b49',
  okTint: 'rgba(63,125,88,0.14)',
  warn: '#b7791f',
  warnText: '#8a5a14',
  warnTint: 'rgba(183,121,31,0.16)',
  bad: '#9b2c2c',
  badTint: 'rgba(155,44,44,0.14)',
};

/** Web radii: cards 22, tables 16, buttons and inputs 12, chips 10, tags 8. */
export const radius = { tag: 8, chip: 10, btn: 12, table: 16, card: 22, pill: 999 };

// Inter Tight per weight (React Native picks a font file per weight, not a numeric weight).
export const fonts = {
  regular: 'InterTight_400Regular',
  medium: 'InterTight_500Medium',
  semibold: 'InterTight_600SemiBold',
  bold: 'InterTight_700Bold',
} as const;
