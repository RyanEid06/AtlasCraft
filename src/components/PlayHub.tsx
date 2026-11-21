import { Building2, Check, Flag, Globe2, Play } from 'lucide-react';
import { COUNTRIES, CONTINENTS, type Continent } from '../data/countries';
import {
  formatRegionsLabel,
  getPoolForRegions,
  MODE_DEFINITIONS,
  type GameMode,
  type QuizConfig,
  type RoundLength,
  type SubMode,
} from '../game/engine';
import type { DashboardSummary } from '../db/sqlite';
import { WorldMap } from './WorldMap';

interface PlayHubProps {
  config: QuizConfig;
  summary: DashboardSummary | null;
  onChangeConfig: (next: QuizConfig) => void;
  onStartQuiz: () => void;
}

const MODE_ORDER: GameMode[] = ['countries', 'capitals', 'flags'];

export function PlayHub({ config, summary, onChangeConfig, onStartQuiz }: PlayHubProps) {
  const modeDef = MODE_DEFINITIONS[config.mode];
  const poolCount = getPoolForRegions(config.regions).length;

  const selectMode = (mode: GameMode) => {
    onChangeConfig({
      ...config,
      mode,
      subMode: MODE_DEFINITIONS[mode].defaultSubMode,
    });
  };

  const selectSubMode = (subMode: SubMode) => {
    onChangeConfig({ ...config, subMode });
  };

  const toggleContinent = (continent: Continent) => {
    const exists = config.regions.includes(continent);
    let next: Continent[];
    if (config.regions.length === 0) {
      // Currently "All World" -> clicking a single continent selects just that one
      next = [continent];
    } else if (exists) {
      next = config.regions.filter((c) => c !== continent);
      // If unchecking the last one, default back to All World
      if (next.length === 0) next = [];
    } else {
      next = [...config.regions, continent];
      if (next.length === CONTINENTS.length) next = [];
    }
    onChangeConfig({ ...config, regions: next });
  };

  const setPresetRegions = (regions: Continent[]) => {
    onChangeConfig({ ...config, regions });
  };

  const setRoundLength = (roundLength: RoundLength) => {
    onChangeConfig({ ...config, roundLength });
  };

  const isAllWorld = config.regions.length === 0 || config.regions.length === CONTINENTS.length;
  const activeRegionSet = new Set(isAllWorld ? CONTINENTS : config.regions);

  const ModeIcon = ({ mode }: { mode: GameMode }) => {
    if (mode === 'countries') return <Globe2 className="w-5 h-5" aria-hidden="true" />;
    if (mode === 'capitals') return <Building2 className="w-5 h-5" aria-hidden="true" />;
    return <Flag className="w-5 h-5" aria-hidden="true" />;
  };

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-3 sm:py-4 pb-24 lg:pb-6">
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 sm:gap-5 items-start">
        {/* Left/Main Configuration Column */}
        <div className="lg:col-span-7 space-y-3.5 sm:space-y-4">
          <div>
            <h1 className="font-display text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
              Choose Your Challenge
            </h1>
            <p className="mt-0.5 text-sm text-slate-600 dark:text-slate-400">
              Practice Countries, Capitals, or Flags separately across any continent mix.
            </p>
          </div>

          {/* 1. Three Dedicated Game Modes */}
          <section aria-labelledby="mode-heading" className="space-y-2">
            <h2
              id="mode-heading"
              className="text-xs font-semibold text-slate-500 dark:text-slate-400"
            >
              1. Game Mode
            </h2>
            <div className="grid grid-cols-3 gap-2.5 sm:gap-3">
              {MODE_ORDER.map((modeId) => {
                const def = MODE_DEFINITIONS[modeId];
                const active = config.mode === modeId;
                const stats = summary?.byMode[modeId];
                return (
                  <button
                    key={modeId}
                    type="button"
                    onClick={() => selectMode(modeId)}
                    aria-pressed={active}
                    className={`min-h-[76px] p-3 rounded-2xl border text-left transition cursor-pointer flex flex-col justify-between ${
                      active
                        ? 'bg-teal-600 text-white border-teal-600 shadow-md shadow-teal-900/15'
                        : 'bg-white dark:bg-slate-900 text-slate-900 dark:text-slate-100 border-slate-200 dark:border-slate-800 hover:border-teal-500/60'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <ModeIcon mode={modeId} />
                      <span
                        className={`text-xs font-mono tabular-nums ${
                          active ? 'text-teal-100' : 'text-slate-500 dark:text-slate-400'
                        }`}
                      >
                        {stats?.masteredCountries ?? 0}/195
                      </span>
                    </div>
                    <div className="mt-2">
                      <div className="font-display font-bold text-sm sm:text-base leading-tight">
                        {def.title}
                      </div>
                    </div>
                  </button>
                );
              })}
            </div>
          </section>

          {/* 2. Sub-Mode / Practice Style */}
          <section aria-labelledby="submode-heading" className="space-y-2">
            <h2
              id="submode-heading"
              className="text-xs font-semibold text-slate-500 dark:text-slate-400"
            >
              2. Play Style
            </h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              {modeDef.subModes.map((sm) => {
                const active = config.subMode === sm.id;
                return (
                  <button
                    key={sm.id}
                    type="button"
                    onClick={() => selectSubMode(sm.id)}
                    aria-pressed={active}
                    className={`min-h-[54px] p-3 rounded-2xl border text-left transition cursor-pointer ${
                      active
                        ? 'bg-slate-900 dark:bg-teal-950/70 text-white border-slate-900 dark:border-teal-500'
                        : 'bg-white dark:bg-slate-900 text-slate-800 dark:text-slate-200 border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-semibold text-sm">{sm.label}</span>
                      {active && <Check className="w-4 h-4 text-teal-400 shrink-0" />}
                    </div>
                    <p
                      className={`mt-1 text-xs leading-snug ${
                        active ? 'text-slate-300 dark:text-teal-100/80' : 'text-slate-500 dark:text-slate-400'
                      }`}
                    >
                      {sm.description}
                    </p>
                  </button>
                );
              })}
            </div>
          </section>

          {/* 3. Flexible Continent Multi-Select */}
          <section aria-labelledby="regions-heading" className="space-y-2">
            <div className="flex items-center justify-between gap-2">
              <h2
                id="regions-heading"
                className="text-xs font-semibold text-slate-500 dark:text-slate-400"
              >
                3. Continents (Pick 1, 2+, or All)
              </h2>
              <span className="text-xs font-medium text-teal-700 dark:text-teal-400 tabular-nums">
                {poolCount} countries selected
              </span>
            </div>

            {/* Quick Presets */}
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => setPresetRegions([])}
                aria-pressed={isAllWorld}
                className={`min-h-[40px] px-3.5 py-2 rounded-xl text-xs font-semibold border transition cursor-pointer whitespace-nowrap ${
                  isAllWorld
                    ? 'bg-teal-600 text-white border-teal-600'
                    : 'bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-300 border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800'
                }`}
              >
                All the World (195)
              </button>
              <button
                type="button"
                onClick={() => setPresetRegions(['North America', 'South America'])}
                className="min-h-[40px] px-3.5 py-2 rounded-xl text-xs font-semibold border bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-300 border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 transition cursor-pointer whitespace-nowrap"
              >
                Americas (35)
              </button>
              <button
                type="button"
                onClick={() => setPresetRegions(['Europe', 'Asia'])}
                className="min-h-[40px] px-3.5 py-2 rounded-xl text-xs font-semibold border bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-300 border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 transition cursor-pointer whitespace-nowrap"
              >
                Europe + Asia (92)
              </button>
            </div>

            {/* Individual Continents Multi-Toggle */}
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
              {CONTINENTS.map((cont) => {
                const count = COUNTRIES.filter((c) => c.continent === cont).length;
                const selected = !isAllWorld && activeRegionSet.has(cont);
                return (
                  <button
                    key={cont}
                    type="button"
                    onClick={() => toggleContinent(cont)}
                    aria-pressed={selected}
                    className={`min-h-[46px] px-3.5 py-2.5 rounded-xl border text-left transition cursor-pointer flex items-center justify-between gap-2 ${
                      selected
                        ? 'bg-teal-50 dark:bg-teal-950/70 border-teal-600 text-teal-900 dark:text-teal-200 font-semibold'
                        : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-800 text-slate-700 dark:text-slate-300 hover:border-slate-300 dark:hover:border-slate-700'
                    }`}
                  >
                    <span className="text-xs sm:text-sm truncate">{cont}</span>
                    <span className="text-xs font-mono tabular-nums opacity-75">{count}</span>
                  </button>
                );
              })}
            </div>
          </section>

          {/* 4. Round Size & Launch */}
          <section aria-labelledby="length-heading" className="space-y-2.5">
            <h2
              id="length-heading"
              className="text-xs font-semibold text-slate-500 dark:text-slate-400"
            >
              4. Round Length
            </h2>
            <div className="grid grid-cols-3 gap-2">
              {(
                [
                  { val: 10 as RoundLength, label: 'Quick 10' },
                  { val: 20 as RoundLength, label: 'Standard 20' },
                  { val: 'all' as RoundLength, label: `All (${poolCount})` },
                ] as const
              ).map((item) => {
                const active = config.roundLength === item.val;
                return (
                  <button
                    key={String(item.val)}
                    type="button"
                    onClick={() => setRoundLength(item.val)}
                    aria-pressed={active}
                    className={`min-h-[44px] px-3 py-2 rounded-xl border text-xs sm:text-sm font-semibold transition cursor-pointer whitespace-nowrap ${
                      active
                        ? 'bg-slate-900 dark:bg-slate-100 text-white dark:text-slate-900 border-slate-900 dark:border-slate-100'
                        : 'bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-300 border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800'
                    }`}
                  >
                    {item.label}
                  </button>
                );
              })}
            </div>

            <button
              type="button"
              data-start="true"
              onClick={onStartQuiz}
              className="w-full min-h-[54px] mt-2 rounded-2xl bg-teal-600 hover:bg-teal-700 active:scale-[0.99] text-white font-display font-bold text-base shadow-lg shadow-teal-900/15 flex items-center justify-center gap-2.5 transition cursor-pointer"
            >
              <Play className="w-5 h-5 fill-current" aria-hidden="true" />
              <span>
                Start {modeDef.title} · {formatRegionsLabel(config.regions)}
              </span>
            </button>
          </section>
        </div>

        {/* Right Live Region Map Preview (visible on desktop & tablet, compact above/below on mobile) */}
        <div className="lg:col-span-5 lg:sticky lg:top-20 space-y-4">
          <div className="rounded-3xl overflow-hidden border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-sm">
            <div className="px-4 py-3 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-700 dark:text-slate-200">
                Active Map Scope · {formatRegionsLabel(config.regions)}
              </span>
              <span className="text-xs font-mono tabular-nums text-slate-500 dark:text-slate-400">
                {poolCount} nations
              </span>
            </div>
            <div className="h-[220px] sm:h-[260px] lg:h-[340px]">
              <WorldMap
                activeRegions={isAllWorld ? undefined : config.regions}
                showTooltip
              />
            </div>
            <div className="px-4 py-3 text-xs text-slate-600 dark:text-slate-400 flex items-center justify-between">
              <span>Drag to pan · Pinch or scroll to zoom</span>
              <span className="tabular-nums font-medium">
                {summary?.overallAccuracy ?? 0}% lifetime accuracy
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
