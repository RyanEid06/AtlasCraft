import { ArrowRight, BookOpen } from 'lucide-react';
import { useEffect } from 'react';
import { WorldMap } from './WorldMap';

interface TitleScreenProps {
  username: string;
  learnedCount: number;
  totalMastered: number;
  onStart: () => void;
  onOpenLearn: () => void;
}

export function TitleScreen({
  username,
  learnedCount,
  totalMastered,
  onStart,
  onOpenLearn,
}: TitleScreenProps) {
  useEffect(() => {
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        onStart();
      }
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [onStart]);

  return (
    <section
      aria-label="AtlasCraft Title Screen"
      className="relative w-full min-h-[100dvh] overflow-hidden bg-[#d8ecf5] dark:bg-[#091826] flex items-center"
    >
      {/* Live drifting interactive globe showcase */}
      <div className="absolute inset-0">
        <WorldMap
          decorative
          interactive={false}
          correctIsos={['076', '250', '392', '404', '036', '124']}
          highlightedIso="818"
        />
        {/* Calm gradient scrim over left/bottom negative space for 4.5:1+ readable typography */}
        <div className="absolute inset-0 bg-gradient-to-r from-slate-50/95 via-slate-50/82 to-slate-50/20 dark:from-slate-950/95 dark:via-slate-950/84 dark:to-slate-950/25" />
        <div className="absolute inset-0 bg-gradient-to-t from-slate-50/90 via-transparent to-transparent dark:from-slate-950/90 md:hidden" />
      </div>

      {/* Foreground Title Lockup & Actions */}
      <div className="relative z-10 w-full max-w-6xl mx-auto px-6 py-12 md:px-12 flex flex-col justify-between min-h-[100dvh]">
        <div className="pt-2 flex items-center justify-between">
          <div className="inline-flex items-center gap-3">
            <svg
              viewBox="0 0 40 40"
              className="w-10 h-10 shrink-0"
              aria-hidden="true"
            >
              <rect width="40" height="40" rx="11" fill="#0F3D4C" />
              <circle cx="20" cy="20" r="13" fill="#146884" stroke="#F5B942" strokeWidth="2" />
              <path
                d="M13 15c2-2 5-1 6 1.5 0.5 2-1.5 4-3.5 4.5-2 0.5-3.5-1-3.5-3.5 0-1 0.3-1.8 1-2.5z"
                fill="#10B981"
              />
              <path
                d="M22 14c2.2-1.2 5.2-0.4 6 2 0.6 2-1.4 4.5-3.8 4.8-2 0.2-3.5-1.6-3.4-3.8 0-1.3 0.4-2.4 1.2-3z"
                fill="#10B981"
              />
            </svg>
            <span className="font-display text-lg font-bold tracking-tight text-slate-900 dark:text-white">
              AtlasCraft
            </span>
          </div>

          <span className="text-xs font-medium text-slate-600 dark:text-slate-300 tabular-nums">
            {username} · {totalMastered}/195 mastered
          </span>
        </div>

        <div className="my-auto max-w-xl py-8">
          <h1 className="font-display text-4xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight text-slate-900 dark:text-white leading-[1.06]">
            Learn Every Country, Capital, and Flag.
          </h1>
          <p className="mt-4 text-base sm:text-lg text-slate-700 dark:text-slate-300 leading-relaxed max-w-lg">
            Drag and zoom a live world map, practice any mix of continents, study flashcards first,
            and keep every attempt stored offline on your device.
          </p>

          <div className="mt-8 flex flex-wrap items-center gap-3">
            <button
              type="button"
              data-start="true"
              onClick={onStart}
              className="inline-flex items-center justify-center gap-2.5 min-h-[52px] px-7 py-3.5 rounded-2xl bg-teal-600 hover:bg-teal-700 active:scale-[0.98] text-white font-semibold text-base shadow-lg shadow-teal-900/15 transition cursor-pointer"
            >
              <span>Start Exploring</span>
              <ArrowRight className="w-5 h-5" aria-hidden="true" />
            </button>

            <button
              type="button"
              onClick={onOpenLearn}
              className="inline-flex items-center justify-center gap-2 min-h-[52px] px-5 py-3.5 rounded-2xl bg-white/90 dark:bg-slate-900/90 hover:bg-white dark:hover:bg-slate-800 text-slate-800 dark:text-slate-100 font-semibold text-sm border border-slate-300 dark:border-slate-700 transition cursor-pointer"
            >
              <BookOpen className="w-4 h-4" aria-hidden="true" />
              <span>Study Atlas ({learnedCount} learned)</span>
            </button>
          </div>
        </div>

        <p className="text-xs text-slate-600 dark:text-slate-400 tracking-normal">
          Drag Map to Pan · Pinch or Scroll to Zoom · Press Enter to Start · 100% Offline SQLite
        </p>
      </div>
    </section>
  );
}
