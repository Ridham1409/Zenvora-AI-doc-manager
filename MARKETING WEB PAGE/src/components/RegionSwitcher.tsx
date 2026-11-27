import React from 'react';
import { Globe } from 'lucide-react';
import { useRegion } from '../context/RegionContext';

interface RegionSwitcherProps {
  className?: string;
  compact?: boolean;
}

export const RegionSwitcher: React.FC<RegionSwitcherProps> = ({
  className = '',
  compact = false,
}) => {
  const { region, setRegion } = useRegion();

  return (
    <div
      className={`inline-flex items-center rounded-full border border-[#DCE6FF] bg-[#F4F7FF] p-1 shadow-inner ${className}`}
      role="group"
      aria-label="Select Region and Currency"
    >
      <button
        type="button"
        onClick={() => setRegion('global')}
        aria-pressed={region === 'global'}
        className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-bold transition-all duration-200 cursor-pointer ${
          region === 'global'
            ? 'bg-white text-[#2D5FD8] shadow-[0_2px_8px_rgba(45,95,216,0.18)]'
            : 'text-[#64748B] hover:text-[#0B1B3F]'
        }`}
        title="Switch to Global edition (USD, International documents, GDPR privacy)"
      >
        <span className="text-sm leading-none" aria-hidden="true">
          🌍
        </span>
        <span className={compact ? 'hidden sm:inline' : 'inline'}>Global ($)</span>
      </button>

      <button
        type="button"
        onClick={() => setRegion('india')}
        aria-pressed={region === 'india'}
        className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-bold transition-all duration-200 cursor-pointer ${
          region === 'india'
            ? 'bg-white text-[#2D5FD8] shadow-[0_2px_8px_rgba(45,95,216,0.18)]'
            : 'text-[#64748B] hover:text-[#0B1B3F]'
        }`}
        title="Switch to India edition (INR, Aadhaar/PAN, SSC/Govt exam tools)"
      >
        <span className="text-sm leading-none" aria-hidden="true">
          🇮🇳
        </span>
        <span className={compact ? 'hidden sm:inline' : 'inline'}>India (₹)</span>
      </button>
    </div>
  );
};
