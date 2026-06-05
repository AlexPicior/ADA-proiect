import React, { createContext, useEffect, useState } from 'react';
import { defaultRegion } from './config';

export const RegionContext = createContext({
  region: defaultRegion,
  setRegion: () => {}
});

export function RegionProvider({ children }) {
  const [region, setRegion] = useState(defaultRegion);

  useEffect(() => {
    const savedRegion = localStorage.getItem('parkingRegion');
    if (savedRegion) {
      setRegion(savedRegion);
    }
  }, []);

  useEffect(() => {
    localStorage.setItem('parkingRegion', region);
  }, [region]);

  return (
    <RegionContext.Provider value={{ region, setRegion }}>
      {children}
    </RegionContext.Provider>
  );
}
