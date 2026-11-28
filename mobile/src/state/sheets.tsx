import React, { createContext, useContext, useState } from 'react';

export type SheetKey = 'catalog' | 'bill' | 'upi' | 'profile' | null;
interface Ctx { sheet: SheetKey; open: (s: Exclude<SheetKey, null>) => void; close: () => void }

const C = createContext<Ctx>({ sheet: null, open: () => {}, close: () => {} });
export const useSheets = () => useContext(C);

export function SheetProvider({ children }: { children: React.ReactNode }) {
  const [sheet, setSheet] = useState<SheetKey>(null);
  return <C.Provider value={{ sheet, open: setSheet, close: () => setSheet(null) }}>{children}</C.Provider>;
}
