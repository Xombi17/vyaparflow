/** Matches android Product.isLowStock(): stock at or below the product's threshold (default 5). */
export const DEFAULT_LOW_STOCK = 5;
export const isLowStock = (p: { stockQty: number; lowStockThreshold?: number }) =>
  p.stockQty <= Math.max(0, p.lowStockThreshold ?? DEFAULT_LOW_STOCK);
