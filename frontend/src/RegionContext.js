import React, { createContext, useEffect, useState } from 'react';
import { defaultRegion, resolveRegionByCoordinates } from './config';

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
      return;
    }

    if (!navigator.geolocation) {
      setRegion(defaultRegion);
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (position) => {
        const detectedRegion = resolveRegionByCoordinates(
          position.coords.latitude,
          position.coords.longitude
        );
        setRegion(detectedRegion);
      },
      () => {
        setRegion(defaultRegion);
      },
      {
        timeout: 4000,
        maximumAge: 300000,
        enableHighAccuracy: false
      }
    );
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
