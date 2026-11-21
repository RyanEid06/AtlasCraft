import * as Flags from 'country-flag-icons/react/3x2';
import type { ComponentType, SVGAttributes } from 'react';

interface FlagBadgeProps {
  code: string;
  countryName: string;
  className?: string;
}

const FLAG_MAP = Flags as unknown as Record<string, ComponentType<SVGAttributes<SVGElement>>>;

export function FlagBadge({ code, countryName, className = 'w-10 h-7' }: FlagBadgeProps) {
  const FlagSvg = FLAG_MAP[code.toUpperCase()];

  if (!FlagSvg) {
    return (
      <span
        className={`inline-flex items-center justify-center rounded bg-slate-200 dark:bg-slate-800 text-[10px] font-mono font-semibold text-slate-600 dark:text-slate-300 ${className}`}
        aria-label={`${countryName} flag`}
      >
        {code}
      </span>
    );
  }

  return (
    <FlagSvg
      aria-label={`Flag of ${countryName}`}
      role="img"
      className={`rounded-[3px] shadow-xs ring-1 ring-black/10 dark:ring-white/15 object-cover shrink-0 ${className}`}
    />
  );
}
