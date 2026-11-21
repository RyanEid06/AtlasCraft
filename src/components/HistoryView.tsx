import { CheckCircle2, Clock, XCircle } from 'lucide-react';
import { useMemo, useState } from 'react';
import { COUNTRY_BY_ISO } from '../data/countries';
import type { DashboardSummary } from '../db/sqlite';
import { formatRegionsLabel, MODE_DEFINITIONS, type GameMode } from '../game/engine';
import { FlagBadge } from './FlagBadge';

interface HistoryViewProps {
  summary: DashboardSummary | null;
  onQuickPractice: (mode: GameMode) => void;
}

type AttemptFilter = 'all' | 'mistakes' | GameMode;

export function HistoryView({ summary, onQuickPractice }: HistoryViewProps) {
  const [filter, setFilter] = useState<AttemptFilter>('all');

  const filteredAttempts = useMemo(() => {
    if (!summary) return [];
    return summary.recentAttempts.filter((att) => {
      if (filter === 'mistakes') return !att.isCorrect;
      if (filter === 'countries' || filter === 'capitals' || filter === 'flags') {
        return att.mode === filter;
      }
      return true;
    });
  }, [filter, summary]);

  const formatDate = (iso: string) => {
    try {
      const d = new Date(iso);
      return d.toLocaleDateString(undefined, { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
    } catch {
      return iso;
    }
  };

  if (!summary) {
    return (
      <div className="max-w-6xl mx-auto px-4 sm:px-6 py-10 text-sm text-slate-500 dark:text-slate-400">
        Loading local SQLite progress...
      </div>
    );
  }

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-5 pb-24 lg:pb-8 space-y-6">
      <div>
        <h1 className="font-display text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
          Progress & SQLite History
        </h1>
        <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
          Every attempt across Countries, Capitals, and Flags is stored locally on your device.
        </p>
      </div>

      {/* Top KPI Summary */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="text-xs text-slate-500 dark:text-slate-400">Total Attempts</div>
          <div className="font-display text-2xl font-bold tabular-nums mt-1">
            {summary.totalAttempts}
          </div>
        </div>
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="text-xs text-slate-500 dark:text-slate-400">Overall Accuracy</div>
          <div className="font-display text-2xl font-bold tabular-nums mt-1 text-teal-600 dark:text-teal-400">
            {summary.overallAccuracy}%
          </div>
        </div>
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="text-xs text-slate-500 dark:text-slate-400">Completed Rounds</div>
          <div className="font-display text-2xl font-bold tabular-nums mt-1">
            {summary.totalSessions}
          </div>
        </div>
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="text-xs text-slate-500 dark:text-slate-400">Studied in Atlas</div>
          <div className="font-display text-2xl font-bold tabular-nums mt-1">
            {summary.learnedCount} / 195
          </div>
        </div>
      </div>

      {/* Mode Breakdown & Continent Progress */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        <div className="lg:col-span-6 rounded-3xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-4">
          <h2 className="font-display text-lg font-bold">Quiz Coverage by Mode</h2>
          <div className="space-y-3">
            {(['countries', 'capitals', 'flags'] as GameMode[]).map((modeId) => {
              const stat = summary.byMode[modeId];
              const pct = Math.round((stat.masteredCountries / 195) * 100);
              return (
                <div
                  key={modeId}
                  className="rounded-2xl bg-slate-50 dark:bg-slate-800/70 p-3.5 space-y-2"
                >
                  <div className="flex items-center justify-between gap-2">
                    <div>
                      <div className="font-semibold text-sm">{MODE_DEFINITIONS[modeId].title}</div>
                      <div className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                        {stat.attempts} {stat.attempts === 1 ? 'attempt' : 'attempts'} · {stat.accuracy}% accuracy
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => onQuickPractice(modeId)}
                      className="min-h-[36px] px-3 rounded-xl bg-teal-600 hover:bg-teal-700 text-white text-xs font-semibold cursor-pointer"
                    >
                      Practice
                    </button>
                  </div>
                  <div className="w-full h-2 rounded-full bg-slate-200 dark:bg-slate-700 overflow-hidden">
                    <div
                      className="h-full bg-teal-600 dark:bg-teal-400 rounded-full transition-all"
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                  <div className="text-xs text-slate-600 dark:text-slate-300 tabular-nums">
                    {stat.masteredCountries} / 195 {stat.masteredCountries === 1 ? 'country' : 'countries'} answered correctly ({pct}%)
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        <div className="lg:col-span-6 rounded-3xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-4">
          <h2 className="font-display text-lg font-bold">Progress by Continent</h2>
          <div className="space-y-3">
            {summary.byContinent.map((item) => {
              const pct = Math.round((item.masteredCountries / item.totalCountries) * 100);
              return (
                <div key={item.continent} className="space-y-1.5">
                  <div className="flex items-center justify-between text-sm">
                    <span className="font-medium">{item.continent}</span>
                    <span className="text-xs font-mono tabular-nums text-slate-500 dark:text-slate-400">
                      {item.masteredCountries}/{item.totalCountries} answered · {item.learnedCountries} studied
                    </span>
                  </div>
                  <div className="w-full h-2 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                    <div
                      className="h-full bg-emerald-500 rounded-full"
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </div>

      {/* Recent Sessions + Attempt Log */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        {/* Recent Sessions */}
        <div className="lg:col-span-5 rounded-3xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-3">
          <h2 className="font-display text-lg font-bold">Recent Quiz Rounds</h2>
          {summary.sessions.length === 0 ? (
            <p className="text-sm text-slate-500 dark:text-slate-400 py-6 text-center">
              No completed rounds yet. Start a quiz in Play to log your first session!
            </p>
          ) : (
            <div className="space-y-2.5 max-h-[420px] overflow-y-auto pr-1">
              {summary.sessions.map((s) => {
                const acc =
                  s.totalQuestions > 0 ? Math.round((s.correctCount / s.totalQuestions) * 100) : 0;
                return (
                  <div
                    key={s.id}
                    className="rounded-2xl border border-slate-100 dark:border-slate-800 p-3 flex items-center justify-between gap-3"
                  >
                    <div className="min-w-0">
                      <div className="font-semibold text-sm truncate">
                        {MODE_DEFINITIONS[s.mode].title} · {formatRegionsLabel(s.regions)}
                      </div>
                      <div className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-1.5 mt-0.5">
                        <Clock className="w-3 h-3" aria-hidden="true" />
                        <span>{formatDate(s.createdAt)}</span>
                      </div>
                    </div>
                    <div className="text-right shrink-0 tabular-nums">
                      <div className="font-bold text-sm text-teal-600 dark:text-teal-400">
                        {s.correctCount}/{s.totalQuestions} ({acc}%)
                      </div>
                      <div className="text-xs font-mono text-slate-500 dark:text-slate-400">
                        {s.score} pts
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Individual SQLite Attempts Log */}
        <div className="lg:col-span-7 rounded-3xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-3">
          <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
            <h2 className="font-display text-lg font-bold">Attempt History</h2>
            <div className="flex flex-wrap gap-1.5">
              {(
                [
                  { id: 'all' as AttemptFilter, label: 'All' },
                  { id: 'mistakes' as AttemptFilter, label: 'Mistakes' },
                  { id: 'countries' as AttemptFilter, label: 'Countries' },
                  { id: 'capitals' as AttemptFilter, label: 'Capitals' },
                  { id: 'flags' as AttemptFilter, label: 'Flags' },
                ] as const
              ).map((item) => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setFilter(item.id)}
                  className={`min-h-[34px] px-2.5 py-1 rounded-lg text-xs font-semibold border transition cursor-pointer ${
                    filter === item.id
                      ? 'bg-slate-900 dark:bg-slate-100 text-white dark:text-slate-900 border-slate-900 dark:border-slate-100'
                      : 'bg-white dark:bg-slate-800 text-slate-600 dark:text-slate-300 border-slate-200 dark:border-slate-700'
                  }`}
                >
                  {item.label}
                </button>
              ))}
            </div>
          </div>

          {filteredAttempts.length === 0 ? (
            <p className="text-sm text-slate-500 dark:text-slate-400 py-6 text-center">
              No matching attempts recorded yet.
            </p>
          ) : (
            <div className="space-y-2 max-h-[420px] overflow-y-auto pr-1">
              {filteredAttempts.map((att) => {
                const c = COUNTRY_BY_ISO[att.countryIso];
                return (
                  <div
                    key={att.id}
                    className="rounded-2xl border border-slate-100 dark:border-slate-800 p-3 flex items-center justify-between gap-3"
                  >
                    <div className="flex items-center gap-3 min-w-0">
                      {c && (
                        <FlagBadge
                          code={c.code}
                          countryName={att.countryName}
                          className="w-8 h-5"
                        />
                      )}
                      <div className="min-w-0">
                        <div className="text-sm font-semibold truncate">
                          {att.promptLabel}
                        </div>
                        <div className="text-xs text-slate-500 dark:text-slate-400 truncate">
                          {MODE_DEFINITIONS[att.mode].title} · Answered: {att.userAnswer}
                          {!att.isCorrect && ` · Correct: ${att.expectedAnswer}`}
                        </div>
                      </div>
                    </div>

                    <div className="flex items-center gap-2 shrink-0">
                      <span className="text-xs font-mono tabular-nums text-slate-400">
                        {(att.responseMs / 1000).toFixed(1)}s
                      </span>
                      {att.isCorrect ? (
                        <CheckCircle2 className="w-4 h-4 text-emerald-500" aria-label="Correct" />
                      ) : (
                        <XCircle className="w-4 h-4 text-red-500" aria-label="Incorrect" />
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
