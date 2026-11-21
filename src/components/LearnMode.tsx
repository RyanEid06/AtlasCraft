import {
  BookOpen,
  Check,
  ChevronLeft,
  ChevronRight,
  Layers,
  List,
  Map as MapIcon,
  RotateCw,
  Search,
} from 'lucide-react';
import { useMemo, useRef, useState } from 'react';
import { COUNTRIES, CONTINENTS, type Continent, type Country } from '../data/countries';
import type { CountryMastery } from '../db/sqlite';
import { shuffleArray } from '../game/engine';
import { FlagBadge } from './FlagBadge';
import { WorldMap } from './WorldMap';

interface LearnModeProps {
  masteryMap: Record<string, CountryMastery>;
  onToggleLearned: (iso: string, learned: boolean) => Promise<void>;
}

type LearnTab = 'atlas' | 'flashcards' | 'directory';
type FlashFocus = 'capitals' | 'flags' | 'countries';

export function LearnMode({ masteryMap, onToggleLearned }: LearnModeProps) {
  const [subTab, setSubTab] = useState<LearnTab>('atlas');
  const [selectedContinent, setSelectedContinent] = useState<Continent | 'All'>('All');
  const [selectedCountry, setSelectedCountry] = useState<Country>(() => COUNTRIES[0]);
  const [searchQuery, setSearchQuery] = useState('');

  // Flashcard state
  const [flashFocus, setFlashFocus] = useState<FlashFocus>('capitals');
  const [deckOrder, setDeckOrder] = useState<Country[]>(() => COUNTRIES);
  const [cardIdx, setCardIdx] = useState(0);
  const [flipped, setFlipped] = useState(false);

  const cardSwipeRef = useRef<{ x: number; y: number } | null>(null);

  const filteredCountries = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return COUNTRIES.filter((c) => {
      if (selectedContinent !== 'All' && c.continent !== selectedContinent) return false;
      if (!q) return true;
      return (
        c.name.toLowerCase().includes(q) ||
        c.capital.toLowerCase().includes(q) ||
        c.subregion.toLowerCase().includes(q)
      );
    });
  }, [selectedContinent, searchQuery]);

  const flashDeck = useMemo(() => {
    const base =
      selectedContinent === 'All'
        ? deckOrder
        : deckOrder.filter((c) => c.continent === selectedContinent);
    return base.length > 0 ? base : COUNTRIES;
  }, [deckOrder, selectedContinent]);

  const activeCard = flashDeck[cardIdx % flashDeck.length] ?? COUNTRIES[0];

  const learnedIsos = useMemo(
    () =>
      Object.values(masteryMap)
        .filter((m) => m.learnedInStudy)
        .map((m) => m.countryIso),
    [masteryMap]
  );

  const isSelectedLearned = Boolean(masteryMap[selectedCountry.iso]?.learnedInStudy);
  const isCardLearned = Boolean(masteryMap[activeCard.iso]?.learnedInStudy);

  const handleShuffleDeck = () => {
    setDeckOrder(shuffleArray(COUNTRIES));
    setCardIdx(0);
    setFlipped(false);
  };

  const stepCard = (delta: number) => {
    setFlipped(false);
    setCardIdx((i) => (i + delta + flashDeck.length) % flashDeck.length);
  };

  const activeRegions = selectedContinent === 'All' ? undefined : [selectedContinent];

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-5 pb-24 lg:pb-8 space-y-5">
      {/* Header + Sub-mode Switcher */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="font-display text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
            Learning Studio
          </h1>
          <p className="mt-0.5 text-sm text-slate-600 dark:text-slate-400">
            Explore countries, capitals, and flags before starting a quiz · {learnedIsos.length}/195 studied
          </p>
        </div>

        <div className="inline-flex items-center p-1 rounded-xl bg-slate-200/80 dark:bg-slate-800 self-start">
          {(
            [
              { id: 'atlas' as LearnTab, label: 'Map Atlas', Icon: MapIcon },
              { id: 'flashcards' as LearnTab, label: 'Flashcards', Icon: Layers },
              { id: 'directory' as LearnTab, label: 'List', Icon: List },
            ] as const
          ).map(({ id, label, Icon }) => {
            const active = subTab === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => setSubTab(id)}
                className={`min-h-[38px] px-3 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition cursor-pointer whitespace-nowrap ${
                  active
                    ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-white shadow-xs'
                    : 'text-slate-600 dark:text-slate-300 hover:text-slate-900 dark:hover:text-white'
                }`}
              >
                <Icon className="w-3.5 h-3.5" aria-hidden="true" />
                <span>{label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Continent Filter Row */}
      <div className="flex items-center gap-2 overflow-x-auto pb-1">
        {(['All', ...CONTINENTS] as const).map((cont) => {
          const active = selectedContinent === cont;
          return (
            <button
              key={cont}
              type="button"
              onClick={() => {
                setSelectedContinent(cont);
                setCardIdx(0);
                setFlipped(false);
              }}
              className={`min-h-[38px] px-3.5 py-1.5 rounded-xl text-xs font-semibold border transition cursor-pointer whitespace-nowrap shrink-0 ${
                active
                  ? 'bg-teal-600 text-white border-teal-600'
                  : 'bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-300 border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800'
              }`}
            >
              {cont === 'All' ? 'All Continents' : cont}
            </button>
          );
        })}
      </div>

      {/* 1. Interactive Atlas Study View */}
      {subTab === 'atlas' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          <div className="lg:col-span-8 rounded-3xl overflow-hidden border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-sm">
            <div className="h-[310px] sm:h-[380px] lg:h-[460px]">
              <WorldMap
                activeRegions={activeRegions}
                highlightedIso={selectedCountry.iso}
                learnedIsos={learnedIsos}
                showTooltip
                onCountrySelect={(c) => setSelectedCountry(c)}
              />
            </div>
            <div className="px-4 py-2.5 border-t border-slate-200 dark:border-slate-800 text-xs text-slate-500 dark:text-slate-400 flex items-center justify-between">
              <span>Tap any glowing country to inspect its capital, flag & facts</span>
              <span>Teal fill = Marked learned</span>
            </div>
          </div>

          {/* Selected Country Study Card */}
          <aside className="lg:col-span-4 rounded-3xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-4 shadow-sm">
            <div className="flex items-start justify-between gap-3">
              <FlagBadge
                code={selectedCountry.code}
                countryName={selectedCountry.name}
                className="w-20 h-14"
              />
              <button
                type="button"
                onClick={() => void onToggleLearned(selectedCountry.iso, !isSelectedLearned)}
                className={`min-h-[40px] px-3.5 py-2 rounded-xl text-xs font-semibold flex items-center gap-1.5 border transition cursor-pointer ${
                  isSelectedLearned
                    ? 'bg-emerald-600 text-white border-emerald-600'
                    : 'bg-slate-50 dark:bg-slate-800 text-slate-800 dark:text-slate-100 border-slate-200 dark:border-slate-700 hover:border-teal-500'
                }`}
              >
                <Check className="w-4 h-4" />
                <span>{isSelectedLearned ? 'Learned' : 'Mark Learned'}</span>
              </button>
            </div>

            <div>
              <div className="text-xs font-medium text-slate-500 dark:text-slate-400">
                {selectedCountry.continent} · {selectedCountry.subregion}
              </div>
              <h2 className="font-display text-2xl font-bold mt-0.5 text-slate-900 dark:text-white">
                {selectedCountry.name}
              </h2>
            </div>

            <div className="py-3 border-y border-slate-100 dark:border-slate-800 flex items-center justify-between text-sm">
              <span className="text-slate-500 dark:text-slate-400">Capital City</span>
              <span className="font-semibold text-slate-900 dark:text-slate-100">
                {selectedCountry.capital}
              </span>
            </div>

            <p className="text-sm text-slate-600 dark:text-slate-300 leading-relaxed">
              {selectedCountry.fact}
            </p>
          </aside>
        </div>
      )}

      {/* 2. Flashcards Mode */}
      {subTab === 'flashcards' && (
        <div className="max-w-xl mx-auto space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="inline-flex items-center p-1 rounded-xl bg-slate-200/80 dark:bg-slate-800">
              {(
                [
                  { id: 'capitals' as FlashFocus, label: 'Capitals' },
                  { id: 'flags' as FlashFocus, label: 'Flags' },
                  { id: 'countries' as FlashFocus, label: 'Regions' },
                ] as const
              ).map((f) => (
                <button
                  key={f.id}
                  type="button"
                  onClick={() => {
                    setFlashFocus(f.id);
                    setFlipped(false);
                  }}
                  className={`min-h-[36px] px-3 py-1 rounded-lg text-xs font-semibold transition cursor-pointer ${
                    flashFocus === f.id
                      ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-white shadow-xs'
                      : 'text-slate-600 dark:text-slate-300'
                  }`}
                >
                  {f.label}
                </button>
              ))}
            </div>

            <button
              type="button"
              onClick={handleShuffleDeck}
              className="min-h-[38px] px-3 py-1.5 rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-xs font-semibold flex items-center gap-1.5 hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
            >
              <RotateCw className="w-3.5 h-3.5" />
              <span>Shuffle Deck</span>
            </button>
          </div>

          {/* Interactive Swipeable Flashcard */}
          <div
            data-no-tab-swipe="true"
            onTouchStart={(e) => {
              const t = e.touches[0];
              if (t) cardSwipeRef.current = { x: t.clientX, y: t.clientY };
            }}
            onTouchEnd={(e) => {
              const t = e.changedTouches[0];
              if (!t || !cardSwipeRef.current) return;
              const dx = t.clientX - cardSwipeRef.current.x;
              const dy = t.clientY - cardSwipeRef.current.y;
              cardSwipeRef.current = null;
              if (Math.abs(dx) > 55 && Math.abs(dx) > Math.abs(dy) * 1.4) {
                if (dx > 0) {
                  void onToggleLearned(activeCard.iso, true);
                }
                stepCard(1);
              }
            }}
          >
            <button
              type="button"
              onClick={() => setFlipped((f) => !f)}
              className="w-full min-h-[270px] rounded-3xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-7 shadow-sm flex flex-col items-center justify-center text-center gap-4 transition hover:border-teal-500/60 cursor-pointer"
            >
              <div className="text-xs font-medium text-slate-500 dark:text-slate-400 tabular-nums">
                Card {(cardIdx % flashDeck.length) + 1} of {flashDeck.length} · Tap to{' '}
                {flipped ? 'hide' : 'reveal'}
              </div>

              {!flipped ? (
                <>
                  {flashFocus === 'flags' ? (
                    <FlagBadge
                      code={activeCard.code}
                      countryName="Mystery flag"
                      className="w-44 h-28"
                    />
                  ) : (
                    <FlagBadge
                      code={activeCard.code}
                      countryName={activeCard.name}
                      className="w-14 h-9"
                    />
                  )}
                  <h2 className="font-display text-2xl sm:text-3xl font-extrabold text-slate-900 dark:text-white">
                    {flashFocus === 'flags'
                      ? 'Which nation flies this flag?'
                      : activeCard.name}
                  </h2>
                  <span className="text-xs text-slate-500 dark:text-slate-400">
                    {flashFocus === 'capitals'
                      ? 'Think of the capital city, then tap to flip'
                      : flashFocus === 'flags'
                      ? `Hint: ${activeCard.continent}`
                      : 'Recall its capital and subregion'}
                  </span>
                </>
              ) : (
                <>
                  <FlagBadge
                    code={activeCard.code}
                    countryName={activeCard.name}
                    className="w-20 h-14"
                  />
                  <div>
                    <div className="text-xs font-medium text-teal-600 dark:text-teal-400">
                      {activeCard.continent} · {activeCard.subregion}
                    </div>
                    <h2 className="font-display text-2xl font-extrabold mt-0.5 text-slate-900 dark:text-white">
                      {activeCard.name}
                    </h2>
                    <div className="mt-1 text-base font-semibold text-slate-700 dark:text-slate-200">
                      Capital: {activeCard.capital}
                    </div>
                  </div>
                  <p className="text-xs sm:text-sm text-slate-600 dark:text-slate-300 max-w-md leading-relaxed">
                    {activeCard.fact}
                  </p>
                </>
              )}
            </button>
          </div>

          <div className="flex items-center justify-between gap-2.5">
            <button
              type="button"
              onClick={() => stepCard(-1)}
              aria-label="Previous flashcard"
              className="min-h-[48px] px-4 rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 hover:bg-slate-100 dark:hover:bg-slate-800 font-semibold text-sm flex items-center gap-1.5 cursor-pointer"
            >
              <ChevronLeft className="w-4 h-4" />
              <span>Prev</span>
            </button>

            <button
              type="button"
              onClick={() => {
                void onToggleLearned(activeCard.iso, !isCardLearned);
                if (!isCardLearned) stepCard(1);
              }}
              className={`flex-1 min-h-[48px] px-4 rounded-xl font-semibold text-sm flex items-center justify-center gap-2 transition cursor-pointer ${
                isCardLearned
                  ? 'bg-emerald-600 text-white'
                  : 'bg-teal-600 hover:bg-teal-700 text-white'
              }`}
            >
              <BookOpen className="w-4 h-4" />
              <span>{isCardLearned ? 'Learned (Tap to Undo)' : 'Got It · Mark Learned'}</span>
            </button>

            <button
              type="button"
              onClick={() => stepCard(1)}
              aria-label="Next flashcard"
              className="min-h-[48px] px-4 rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 hover:bg-slate-100 dark:hover:bg-slate-800 font-semibold text-sm flex items-center gap-1.5 cursor-pointer"
            >
              <span>Next</span>
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>
          <p className="text-center text-xs text-slate-500 dark:text-slate-400">
            Swipe right on a card to mark learned and advance · Swipe left to skip
          </p>
        </div>
      )}

      {/* 3. Searchable Country Directory */}
      {subTab === 'directory' && (
        <div className="space-y-4">
          <div className="relative max-w-md">
            <Search
              className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none"
              aria-hidden="true"
            />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search country, capital, or subregion..."
              aria-label="Search countries and capitals"
              className="w-full min-h-[44px] pl-10 pr-4 py-2 rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-sm text-slate-900 dark:text-slate-100 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-teal-500"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
            {filteredCountries.map((c) => {
              const learned = Boolean(masteryMap[c.iso]?.learnedInStudy);
              return (
                <div
                  key={c.iso}
                  className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 flex items-center justify-between gap-3"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <FlagBadge code={c.code} countryName={c.name} className="w-11 h-8" />
                    <div className="min-w-0">
                      <div className="font-semibold text-sm text-slate-900 dark:text-white truncate">
                        {c.name}
                      </div>
                      <div className="text-xs text-slate-500 dark:text-slate-400 truncate">
                        {c.capital} · {c.continent}
                      </div>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => void onToggleLearned(c.iso, !learned)}
                    aria-label={learned ? `Unmark ${c.name} as learned` : `Mark ${c.name} as learned`}
                    className={`min-w-[40px] min-h-[40px] rounded-xl flex items-center justify-center border transition cursor-pointer shrink-0 ${
                      learned
                        ? 'bg-emerald-600 text-white border-emerald-600'
                        : 'bg-slate-50 dark:bg-slate-800 text-slate-400 border-slate-200 dark:border-slate-700 hover:text-teal-600'
                    }`}
                  >
                    <Check className="w-4 h-4" />
                  </button>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}
