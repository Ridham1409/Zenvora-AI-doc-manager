import React, { createContext, useContext, useEffect, useState, ReactNode } from 'react';
import { getSiteContent, SiteContentType } from '../data/content';

export type Region = 'global' | 'india';

interface RegionContextType {
  region: Region;
  setRegion: (r: Region) => void;
  toggleRegion: () => void;
  content: SiteContentType;
}

const RegionContext = createContext<RegionContextType | undefined>(undefined);

export const RegionProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
  const [region, setRegionState] = useState<Region>(() => {
    if (typeof window === 'undefined') return 'global';
    
    // 1. Check URL query param ?region=in or ?region=global
    const params = new URLSearchParams(window.location.search);
    const qRegion = params.get('region')?.toLowerCase();
    if (qRegion === 'in' || qRegion === 'india') return 'india';
    if (qRegion === 'global' || qRegion === 'us' || qRegion === 'world') return 'global';

    // 2. Check localStorage
    const saved = localStorage.getItem('zenvora_region') as Region | null;
    if (saved === 'india' || saved === 'global') return saved;

    // 3. Intelligent Timezone auto-detection
    try {
      const tz = Intl.DateTimeFormat().resolvedOptions().timeZone;
      if (tz.includes('Calcutta') || tz.includes('Kolkata')) {
        return 'india';
      }
    } catch {
      // Fallback
    }

    return 'global';
  });

  const setRegion = (newRegion: Region) => {
    setRegionState(newRegion);
    try {
      localStorage.setItem('zenvora_region', newRegion);
      const url = new URL(window.location.href);
      if (newRegion === 'india') {
        url.searchParams.set('region', 'in');
      } else {
        url.searchParams.delete('region');
      }
      window.history.replaceState({}, '', url.toString());
    } catch {
      // safe fallback
    }
  };

  const toggleRegion = () => {
    setRegion(region === 'india' ? 'global' : 'india');
  };

  const content = getSiteContent(region);

  return (
    <RegionContext.Provider value={{ region, setRegion, toggleRegion, content }}>
      {children}
    </RegionContext.Provider>
  );
};

export const useRegion = (): RegionContextType => {
  const ctx = useContext(RegionContext);
  if (!ctx) {
    throw new Error('useRegion must be used within a RegionProvider');
  }
  return ctx;
};
