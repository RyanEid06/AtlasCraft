import {
  ArrowLeft,
  ArrowRight,
  Award,
  CheckCircle2,
  Flame,
  Pause,
  Play,
  RotateCcw,
  Volume2,
  VolumeX,
  XCircle,
} from 'lucide-react';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { Country } from '../data/countries';
import {
  recordAttempt,
  recordSessionAndCheckAchievements,
} from '../db/sqlite';
import {
  ACHIEVEMENTS,
  buildQuizQuestions,
  calculateQuestionPoints,
  formatRegionsLabel,
  MODE_DEFINITIONS,
  type QuizConfig,
  type QuizQuestion,
} from '../game/engine';
import {
  createPendingAdvance,
  createStopwatch,
  getStopwatchElapsedMs,
  pausePendingAdvance,
  pauseStopwatch,
  resumePendingAdvance,
  resumeStopwatch,
  type PendingAdvanceState,
  type StopwatchState,
} from '../game/timer';
import {
  playCorrectSound,
  playTapFeedback,
  playVictorySound,
  playWrongSound,
} from '../utils/sound';
import { FlagBadge } from './FlagBadge';
import { WorldMap } from './WorldMap';

interface QuizArenaProps {
  config: QuizConfig;
  soundEnabled: boolean;
  onToggleSound: () => void;
  onExit: () => void;
  onQuizCompleted: () => void;
}

interface QuestionOutcome {
  questionIndex: number;
  target: Country;
  userAnswerLabel: string;
  expectedLabel: string;
  isCorrect: boolean;
}

export function QuizArena({
  config,
  soundEnabled,
  onToggleSound,
  onExit,
  onQuizCompleted,
}: QuizArenaProps) {
  const [sessionId, setSessionId] = useState(() => `sess_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`);
  const [questions, setQuestions] = useState<QuizQuestion[]>(() => buildQuizQuestions(config));
  const [currentIndex, setCurrentIndex] = useState(0);
  const [score, setScore] = useState(0);
  const [streak, setStreak] = useState(0);
  const [streakMax, setStreakMax] = useState(0);
  const [correctIsos, setCorrectIsos] = useState<string[]>([]);
  const [wrongFlashIsos, setWrongFlashIsos] = useState<string[]>([]);
  const [revealIso, setRevealIso] = useState<string | null>(null);
  const [selectedChoiceIso, setSelectedChoiceIso] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<{
    isCorrect: boolean;
    message: string;
    points: number;
  } | null>(null);
  const [outcomes, setOutcomes] = useState<QuestionOutcome[]>([]);
  const [paused, setPaused] = useState(false);
  const [finished, setFinished] = useState(false);
  const [unlockedBadges, setUnlockedBadges] = useState<string[]>([]);

  const sessionTimerRef = useRef<StopwatchState>(createStopwatch());
  const questionTimerRef = useRef<StopwatchState>(createStopwatch());
  const advanceTimerRef = useRef<number | null>(null);
  const pausedRef = useRef(false);
  const pendingAdvanceRef = useRef<
    PendingAdvanceState<{
      outcomes: QuestionOutcome[];
      score: number;
      maxStreak: number;
    }> | null
  >(null);

  const currentQuestion = questions[currentIndex] ?? null;

  const clearAdvanceTimeout = useCallback(() => {
    if (advanceTimerRef.current !== null) {
      window.clearTimeout(advanceTimerRef.current);
      advanceTimerRef.current = null;
    }
  }, []);

  useEffect(() => {
    document.body.dataset.state = finished ? 'gameover' : paused ? 'paused' : 'playing';
  }, [finished, paused]);

  useEffect(() => {
    return () => {
      clearAdvanceTimeout();
    };
  }, [clearAdvanceTimeout]);

  const finishSession = useCallback(
    async (finalOutcomes: QuestionOutcome[], finalScore: number, finalMaxStreak: number) => {
      clearAdvanceTimeout();
      pendingAdvanceRef.current = null;
      pausedRef.current = false;
      setPaused(false);
      setFinished(true);
      playVictorySound(soundEnabled);
      const correctCount = finalOutcomes.filter((o) => o.isCorrect).length;
      const durationMs = Math.round(getStopwatchElapsedMs(sessionTimerRef.current, Date.now()));
      const newly = await recordSessionAndCheckAchievements({
        id: sessionId,
        mode: config.mode,
        subMode: config.subMode,
        regions: config.regions,
        totalQuestions: finalOutcomes.length,
        correctCount,
        score: finalScore,
        streakMax: finalMaxStreak,
        durationMs,
        createdAt: new Date().toISOString(),
      });
      setUnlockedBadges(newly);
      onQuizCompleted();
    },
    [
      clearAdvanceTimeout,
      config.mode,
      config.regions,
      config.subMode,
      onQuizCompleted,
      sessionId,
      soundEnabled,
    ]
  );

  const advanceNext = useCallback(
    (nextOutcomes: QuestionOutcome[], nextScore: number, nextMaxStreak: number) => {
      clearAdvanceTimeout();
      pendingAdvanceRef.current = null;
      setWrongFlashIsos([]);
      setRevealIso(null);
      setSelectedChoiceIso(null);
      setFeedback(null);

      if (currentIndex + 1 >= questions.length) {
        void finishSession(nextOutcomes, nextScore, nextMaxStreak);
      } else {
        setCurrentIndex((i) => i + 1);
        questionTimerRef.current = createStopwatch(Date.now());
      }
    },
    [clearAdvanceTimeout, currentIndex, finishSession, questions.length]
  );

  const scheduleAdvance = useCallback(
    (
      pending: PendingAdvanceState<{
        outcomes: QuestionOutcome[];
        score: number;
        maxStreak: number;
      }>
    ) => {
      clearAdvanceTimeout();
      pendingAdvanceRef.current = pending;
      advanceTimerRef.current = window.setTimeout(() => {
        advanceTimerRef.current = null;
        const activePending = pendingAdvanceRef.current;
        if (!activePending || pausedRef.current) return;
        pendingAdvanceRef.current = null;
        advanceNext(
          activePending.payload.outcomes,
          activePending.payload.score,
          activePending.payload.maxStreak
        );
      }, pending.remainingMs);
    },
    [advanceNext, clearAdvanceTimeout]
  );

  const pauseQuiz = useCallback(() => {
    if (pausedRef.current || finished) return;
    const now = Date.now();
    pausedRef.current = true;
    setPaused(true);
    clearAdvanceTimeout();
    sessionTimerRef.current = pauseStopwatch(sessionTimerRef.current, now);
    questionTimerRef.current = pauseStopwatch(questionTimerRef.current, now);
    pendingAdvanceRef.current = pausePendingAdvance(pendingAdvanceRef.current, now);
  }, [clearAdvanceTimeout, finished]);

  const resumeQuiz = useCallback(() => {
    if (!pausedRef.current || finished) return;
    const now = Date.now();
    pausedRef.current = false;
    setPaused(false);
    sessionTimerRef.current = resumeStopwatch(sessionTimerRef.current, now);
    questionTimerRef.current = resumeStopwatch(questionTimerRef.current, now);
    if (pendingAdvanceRef.current) {
      const resumed = resumePendingAdvance(pendingAdvanceRef.current, now);
      if (resumed) {
        scheduleAdvance(resumed);
      }
    }
  }, [finished, scheduleAdvance]);

  useEffect(() => {
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' || e.key.toLowerCase() === 'p') {
        if (!finished) {
          if (pausedRef.current) {
            resumeQuiz();
          } else {
            pauseQuiz();
          }
        }
      }
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [finished, pauseQuiz, resumeQuiz]);

  const restartQuiz = useCallback(() => {
    const now = Date.now();
    clearAdvanceTimeout();
    pendingAdvanceRef.current = null;
    pausedRef.current = false;
    setSessionId(`sess_${now}_${Math.random().toString(36).slice(2, 7)}`);
    setQuestions(buildQuizQuestions(config));
    setCurrentIndex(0);
    setScore(0);
    setStreak(0);
    setStreakMax(0);
    setCorrectIsos([]);
    setWrongFlashIsos([]);
    setRevealIso(null);
    setSelectedChoiceIso(null);
    setFeedback(null);
    setOutcomes([]);
    setPaused(false);
    setFinished(false);
    setUnlockedBadges([]);
    sessionTimerRef.current = createStopwatch(now);
    questionTimerRef.current = createStopwatch(now);
  }, [clearAdvanceTimeout, config]);

  const handleExit = useCallback(() => {
    clearAdvanceTimeout();
    pendingAdvanceRef.current = null;
    pausedRef.current = false;
    onExit();
  }, [clearAdvanceTimeout, onExit]);

  const submitAnswer = useCallback(
    async (pickedCountry: Country) => {
      if (!currentQuestion || feedback || pausedRef.current || paused || finished) return;

      const now = Date.now();
      const responseMs = Math.max(
        100,
        Math.round(getStopwatchElapsedMs(questionTimerRef.current, now))
      );
      const target = currentQuestion.target;
      const isCorrect = pickedCountry.iso === target.iso;

      const nextStreak = isCorrect ? streak + 1 : 0;
      const nextMaxStreak = Math.max(streakMax, nextStreak);
      const pts = calculateQuestionPoints(isCorrect, streak, responseMs);
      const nextScore = score + pts;

      setStreak(nextStreak);
      setStreakMax(nextMaxStreak);
      setScore(nextScore);
      setSelectedChoiceIso(pickedCountry.iso);

      if (isCorrect) {
        playCorrectSound(soundEnabled, nextStreak);
        setCorrectIsos((prev) => (prev.includes(target.iso) ? prev : [...prev, target.iso]));
        setFeedback({
          isCorrect: true,
          message:
            config.mode === 'capitals'
              ? `Correct · ${target.capital} is the capital of ${target.name}`
              : `Correct · ${target.name}`,
          points: pts,
        });
      } else {
        playWrongSound(soundEnabled);
        setWrongFlashIsos([pickedCountry.iso]);
        setRevealIso(target.iso);
        const message =
          config.subMode === 'choice'
            ? `Not quite · Capital of ${target.name} is ${target.capital}`
            : currentQuestion.interaction === 'map_tap'
            ? `You tapped ${pickedCountry.name} · ${target.name} is highlighted`
            : `Not quite · That was ${target.name}`;
        setFeedback({
          isCorrect: false,
          message,
          points: 0,
        });
      }

      const promptLabel =
        config.subMode === 'map_find_capital'
          ? target.capital
          : config.subMode === 'choice'
          ? `Capital of ${target.name}`
          : config.mode === 'flags'
          ? `${target.name} Flag`
          : target.name;

      const userAnswerLabel =
        config.subMode === 'choice' ? pickedCountry.capital : pickedCountry.name;
      const expectedLabel = config.subMode === 'choice' ? target.capital : target.name;

      const outcome: QuestionOutcome = {
        questionIndex: currentIndex,
        target,
        userAnswerLabel,
        expectedLabel,
        isCorrect,
      };
      const nextOutcomes = [...outcomes, outcome];
      setOutcomes(nextOutcomes);

      // Persist immediately in SQLite
      void recordAttempt({
        id: `att_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
        sessionId,
        mode: config.mode,
        subMode: config.subMode,
        regions: config.regions,
        countryIso: target.iso,
        countryName: target.name,
        promptLabel,
        userAnswer: userAnswerLabel,
        expectedAnswer: expectedLabel,
        isCorrect,
        responseMs,
        createdAt: new Date().toISOString(),
      });

      const delayMs = isCorrect ? 950 : 1650;
      scheduleAdvance(
        createPendingAdvance(
          delayMs,
          {
            outcomes: nextOutcomes,
            score: nextScore,
            maxStreak: nextMaxStreak,
          },
          now
        )
      );
    },
    [
      config.mode,
      config.regions,
      config.subMode,
      currentIndex,
      currentQuestion,
      feedback,
      finished,
      outcomes,
      paused,
      scheduleAdvance,
      score,
      sessionId,
      soundEnabled,
      streak,
      streakMax,
    ]
  );

  const handleManualNext = () => {
    if (!feedback) return;
    advanceNext(outcomes, score, streakMax);
  };

  const accuracyPct = useMemo(() => {
    if (outcomes.length === 0) return 0;
    const ok = outcomes.filter((o) => o.isCorrect).length;
    return Math.round((ok / outcomes.length) * 100);
  }, [outcomes]);

  const isMapTap = currentQuestion?.interaction === 'map_tap';
  const isMapIdentify = config.subMode === 'map_identify';
  const mapRegions = config.regions.length === 0 ? undefined : config.regions;

  return (
    <section
      aria-label="Active Geography Quiz"
      className="fixed inset-0 z-40 flex flex-col bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100"
    >
      {/* Compact Game HUD Header */}
      <header className="shrink-0 h-14 px-3 sm:px-5 border-b border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 flex items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={pauseQuiz}
            aria-label="Pause quiz"
            className="min-w-[42px] min-h-[42px] flex items-center justify-center rounded-xl border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 transition cursor-pointer"
          >
            <Pause className="w-4 h-4" />
          </button>
          <div className="leading-tight">
            <div className="text-xs font-semibold text-slate-500 dark:text-slate-400">
              {MODE_DEFINITIONS[config.mode].title} · {formatRegionsLabel(config.regions)}
            </div>
            <div className="text-sm font-bold tabular-nums">
              {Math.min(currentIndex + 1, questions.length)} / {questions.length}
            </div>
          </div>
        </div>

        <div className="flex items-center gap-3 sm:gap-5">
          <div className="flex items-center gap-1.5 text-sm font-bold tabular-nums text-amber-600 dark:text-amber-400">
            <Flame className="w-4 h-4" aria-hidden="true" />
            <span>{streak}</span>
          </div>
          <div className="text-right leading-tight">
            <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">
              Score
            </div>
            <div className="text-sm font-mono font-bold tabular-nums">{score}</div>
          </div>
          <button
            type="button"
            onClick={onToggleSound}
            aria-label={soundEnabled ? 'Mute sound effects' : 'Enable sound effects'}
            className="min-w-[40px] min-h-[40px] flex items-center justify-center rounded-xl text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition cursor-pointer"
          >
            {soundEnabled ? <Volume2 className="w-4 h-4" /> : <VolumeX className="w-4 h-4" />}
          </button>
        </div>
      </header>

      {/* Main Playfield */}
      {currentQuestion && !finished && (
        <div className="relative flex-1 flex flex-col overflow-hidden">
          {isMapTap || isMapIdentify ? (
            <>
              {/* Prompt Banner Above/Over Map Top Edge */}
              <div className="shrink-0 px-4 py-2.5 bg-white dark:bg-slate-900 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between gap-3">
                <div className="flex items-center gap-3 min-w-0">
                  {config.subMode === 'flag_to_map' && (
                    <FlagBadge
                      code={currentQuestion.target.code}
                      countryName="Mystery country"
                      className="w-12 h-8"
                    />
                  )}
                  <div className="min-w-0">
                    <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">
                      {config.subMode === 'map_find'
                        ? 'Tap this country on the map'
                        : config.subMode === 'map_find_capital'
                        ? 'Tap the country with capital'
                        : config.subMode === 'flag_to_map'
                        ? 'Tap the country matching this flag'
                        : 'Which country is highlighted on the map?'}
                    </div>
                    <div className="font-display text-lg sm:text-xl font-bold truncate">
                      {config.subMode === 'map_find'
                        ? currentQuestion.target.name
                        : config.subMode === 'map_find_capital'
                        ? currentQuestion.target.capital
                        : config.subMode === 'flag_to_map'
                        ? `${currentQuestion.target.continent}`
                        : 'Select the matching name below'}
                    </div>
                  </div>
                </div>

                {feedback && (
                  <button
                    type="button"
                    onClick={handleManualNext}
                    className="min-h-[40px] px-3.5 py-1.5 rounded-xl bg-teal-600 hover:bg-teal-700 text-white text-xs font-semibold flex items-center gap-1.5 shrink-0 cursor-pointer"
                  >
                    <span>Next</span>
                    <ArrowRight className="w-3.5 h-3.5" />
                  </button>
                )}
              </div>

              {/* Interactive Glowing Map */}
              <div className="relative flex-1 min-h-0">
                <WorldMap
                  activeRegions={mapRegions}
                  restrictToActiveRegions={Boolean(mapRegions)}
                  correctIsos={correctIsos}
                  wrongIsos={wrongFlashIsos}
                  highlightedIso={isMapIdentify ? currentQuestion.target.iso : revealIso}
                  showTooltip={false}
                  onCountrySelect={(country) => {
                    if (isMapTap) {
                      playTapFeedback(soundEnabled);
                      void submitAnswer(country);
                    }
                  }}
                />

                {/* Instant Green / Red Feedback Toast */}
                {feedback && (
                  <div
                    role="status"
                    className={`pointer-events-none absolute top-3 left-1/2 -translate-x-1/2 z-20 max-w-[92%] px-4 py-2.5 rounded-2xl shadow-lg flex items-center gap-2 text-sm font-semibold ${
                      feedback.isCorrect
                        ? 'bg-emerald-600 text-white'
                        : 'bg-red-600 text-white animate-shake'
                    }`}
                  >
                    {feedback.isCorrect ? (
                      <CheckCircle2 className="w-4 h-4 shrink-0" />
                    ) : (
                      <XCircle className="w-4 h-4 shrink-0" />
                    )}
                    <span className="truncate">{feedback.message}</span>
                    {feedback.points > 0 && (
                      <span className="font-mono text-xs opacity-90">+{feedback.points}</span>
                    )}
                  </div>
                )}
              </div>

              {/* Choice Dock for Name-Highlight Map Mode */}
              {isMapIdentify && (
                <div className="shrink-0 p-3 sm:p-4 bg-white dark:bg-slate-900 border-t border-slate-200 dark:border-slate-800">
                  <div className="max-w-3xl mx-auto grid grid-cols-2 gap-2.5">
                    {currentQuestion.options.map((opt) => {
                      const isTarget = opt.iso === currentQuestion.target.iso;
                      const isSelected = opt.iso === selectedChoiceIso;
                      let btnStyle =
                        'bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700 text-slate-900 dark:text-slate-100 hover:border-teal-500';
                      if (feedback) {
                        if (isTarget) {
                          btnStyle = 'bg-emerald-600 border-emerald-600 text-white';
                        } else if (isSelected && !isTarget) {
                          btnStyle = 'bg-red-600 border-red-600 text-white';
                        } else {
                          btnStyle =
                            'bg-slate-100 dark:bg-slate-800/50 border-slate-200 dark:border-slate-800 opacity-55';
                        }
                      }
                      return (
                        <button
                          key={opt.iso}
                          type="button"
                          disabled={!!feedback}
                          onClick={() => void submitAnswer(opt)}
                          className={`min-h-[48px] px-3.5 py-2.5 rounded-xl border text-sm font-semibold transition cursor-pointer ${btnStyle}`}
                        >
                          {opt.name}
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}
            </>
          ) : (
            /* Card & Flag Multiple-Choice Arena */
            <div className="flex-1 overflow-y-auto p-4 sm:p-6 flex flex-col items-center justify-center">
              <div className="w-full max-w-2xl space-y-5">
                {/* Question Card */}
                <div className="rounded-3xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 sm:p-8 text-center shadow-sm">
                  {config.subMode === 'flag_to_country' && (
                    <div className="flex flex-col items-center gap-4">
                      <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
                        Which country flies this flag? · {currentQuestion.target.continent}
                      </span>
                      <FlagBadge
                        code={currentQuestion.target.code}
                        countryName="Quiz flag"
                        className="w-44 h-28 sm:w-56 sm:h-36"
                      />
                    </div>
                  )}

                  {config.subMode === 'country_to_flag' && (
                    <div className="space-y-2">
                      <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
                        Select the flag of · {currentQuestion.target.continent}
                      </span>
                      <h2 className="font-display text-2xl sm:text-4xl font-extrabold text-slate-900 dark:text-white">
                        {currentQuestion.target.name}
                      </h2>
                    </div>
                  )}

                  {config.subMode === 'choice' && (
                    <div className="flex flex-col items-center gap-3">
                      <FlagBadge
                        code={currentQuestion.target.code}
                        countryName={currentQuestion.target.name}
                        className="w-16 h-11"
                      />
                      <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
                        What is the capital city of · {currentQuestion.target.continent}
                      </span>
                      <h2 className="font-display text-2xl sm:text-4xl font-extrabold text-slate-900 dark:text-white">
                        {currentQuestion.target.name}
                      </h2>
                    </div>
                  )}
                </div>

                {/* Feedback Strip */}
                {feedback && (
                  <div
                    role="status"
                    className={`rounded-2xl px-4 py-3 flex items-center justify-between gap-3 text-sm font-semibold ${
                      feedback.isCorrect
                        ? 'bg-emerald-600 text-white'
                        : 'bg-red-600 text-white animate-shake'
                    }`}
                  >
                    <div className="flex items-center gap-2 min-w-0">
                      {feedback.isCorrect ? (
                        <CheckCircle2 className="w-5 h-5 shrink-0" />
                      ) : (
                        <XCircle className="w-5 h-5 shrink-0" />
                      )}
                      <span className="truncate">{feedback.message}</span>
                    </div>
                    <button
                      type="button"
                      onClick={handleManualNext}
                      className="min-h-[36px] px-3 rounded-lg bg-white/20 hover:bg-white/30 text-xs font-bold shrink-0 cursor-pointer"
                    >
                      Next
                    </button>
                  </div>
                )}

                {/* 4 Options */}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  {currentQuestion.options.map((opt) => {
                    const isTarget = opt.iso === currentQuestion.target.iso;
                    const isSelected = opt.iso === selectedChoiceIso;

                    let stateClass =
                      'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-800 text-slate-900 dark:text-slate-100 hover:border-teal-500';
                    if (feedback) {
                      if (isTarget) {
                        stateClass =
                          'bg-emerald-600 border-emerald-600 text-white ring-2 ring-emerald-400/50';
                      } else if (isSelected && !isTarget) {
                        stateClass = 'bg-red-600 border-red-600 text-white';
                      } else {
                        stateClass =
                          'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-800 opacity-50';
                      }
                    }

                    if (config.subMode === 'country_to_flag') {
                      return (
                        <button
                          key={opt.iso}
                          type="button"
                          disabled={!!feedback}
                          onClick={() => void submitAnswer(opt)}
                          aria-label={`Select flag option ${opt.code}`}
                          className={`min-h-[110px] p-4 rounded-2xl border flex flex-col items-center justify-center gap-2 transition cursor-pointer ${stateClass}`}
                        >
                          <FlagBadge
                            code={opt.code}
                            countryName={feedback ? opt.name : `Flag option`}
                            className="w-28 h-20"
                          />
                          {feedback && (
                            <span className="text-xs font-semibold">{opt.name}</span>
                          )}
                        </button>
                      );
                    }

                    const label = config.subMode === 'choice' ? opt.capital : opt.name;

                    return (
                      <button
                        key={opt.iso}
                        type="button"
                        disabled={!!feedback}
                        onClick={() => void submitAnswer(opt)}
                        className={`min-h-[58px] px-4 py-3.5 rounded-2xl border text-left font-semibold text-base flex items-center justify-between gap-2 transition cursor-pointer ${stateClass}`}
                      >
                        <span className="truncate">{label}</span>
                        {feedback && isTarget && <CheckCircle2 className="w-5 h-5 shrink-0" />}
                        {feedback && isSelected && !isTarget && <XCircle className="w-5 h-5 shrink-0" />}
                      </button>
                    );
                  })}
                </div>
              </div>
            </div>
          )}
        </div>
      )}

      {/* Pause Modal */}
      {paused && !finished && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="pause-title"
        >
          <div className="w-full max-w-sm rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-6 shadow-2xl space-y-4">
            <h2 id="pause-title" className="font-display text-2xl font-bold">
              Quiz Paused
            </h2>
            <p className="text-sm text-slate-600 dark:text-slate-400">
              Your answered questions are already saved in your local SQLite history.
            </p>
            <div className="space-y-2.5 pt-2">
              <button
                type="button"
                onClick={resumeQuiz}
                className="w-full min-h-[48px] rounded-xl bg-teal-600 hover:bg-teal-700 text-white font-semibold flex items-center justify-center gap-2 cursor-pointer"
              >
                <Play className="w-4 h-4 fill-current" />
                <span>Resume Quiz</span>
              </button>
              <button
                type="button"
                onClick={restartQuiz}
                className="w-full min-h-[48px] rounded-xl border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 font-semibold flex items-center justify-center gap-2 cursor-pointer"
              >
                <RotateCcw className="w-4 h-4" />
                <span>Restart Round</span>
              </button>
              <button
                type="button"
                onClick={handleExit}
                className="w-full min-h-[48px] rounded-xl text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 font-semibold flex items-center justify-center gap-2 cursor-pointer"
              >
                <ArrowLeft className="w-4 h-4" />
                <span>Back to Modes</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Round Summary / Victory Modal */}
      {finished && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4 overflow-y-auto"
          role="dialog"
          aria-modal="true"
          aria-labelledby="summary-title"
        >
          <div className="w-full max-w-md rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-6 shadow-2xl space-y-5 my-auto">
            <div>
              <div className="text-xs font-semibold text-teal-600 dark:text-teal-400">
                {MODE_DEFINITIONS[config.mode].title} · {formatRegionsLabel(config.regions)}
              </div>
              <h2 id="summary-title" className="font-display text-2xl sm:text-3xl font-extrabold mt-1">
                Round Complete
              </h2>
            </div>

            <div className="grid grid-cols-3 gap-2.5">
              <div className="rounded-2xl bg-slate-100 dark:bg-slate-800 p-3 text-center">
                <div className="text-[11px] text-slate-500 dark:text-slate-400">Accuracy</div>
                <div className="font-display text-xl font-bold tabular-nums mt-0.5">
                  {accuracyPct}%
                </div>
              </div>
              <div className="rounded-2xl bg-slate-100 dark:bg-slate-800 p-3 text-center">
                <div className="text-[11px] text-slate-500 dark:text-slate-400">Score</div>
                <div className="font-display text-xl font-bold tabular-nums mt-0.5">{score}</div>
              </div>
              <div className="rounded-2xl bg-slate-100 dark:bg-slate-800 p-3 text-center">
                <div className="text-[11px] text-slate-500 dark:text-slate-400">Best Streak</div>
                <div className="font-display text-xl font-bold tabular-nums mt-0.5">
                  {streakMax}
                </div>
              </div>
            </div>

            {unlockedBadges.length > 0 && (
              <div className="rounded-2xl bg-amber-50 dark:bg-amber-950/50 border border-amber-200 dark:border-amber-800 p-3.5 space-y-1.5">
                <div className="flex items-center gap-2 text-xs font-bold text-amber-800 dark:text-amber-300">
                  <Award className="w-4 h-4" />
                  <span>New Achievements Unlocked</span>
                </div>
                {unlockedBadges.map((id) => {
                  const def = ACHIEVEMENTS.find((a) => a.id === id);
                  return (
                    <div key={id} className="text-xs text-amber-900 dark:text-amber-100">
                      <strong>{def?.title ?? id}</strong> · {def?.description}
                    </div>
                  );
                })}
              </div>
            )}

            {/* Quick Missed Review */}
            {outcomes.some((o) => !o.isCorrect) && (
              <div className="max-h-36 overflow-y-auto space-y-1.5 pr-1">
                <div className="text-xs font-semibold text-slate-500 dark:text-slate-400">
                  Missed to Review
                </div>
                {outcomes
                  .filter((o) => !o.isCorrect)
                  .map((o) => (
                    <div
                      key={o.questionIndex}
                      className="flex items-center justify-between gap-2 text-xs py-1.5 border-b border-slate-100 dark:border-slate-800"
                    >
                      <span className="font-semibold flex items-center gap-2">
                        <FlagBadge code={o.target.code} countryName={o.target.name} className="w-6 h-4" />
                        {o.target.name}
                      </span>
                      <span className="text-slate-500 dark:text-slate-400 truncate">
                        {o.expectedLabel}
                      </span>
                    </div>
                  ))}
              </div>
            )}

            <div className="flex flex-col sm:flex-row gap-2.5 pt-1">
              <button
                type="button"
                data-start="true"
                onClick={restartQuiz}
                className="flex-1 min-h-[48px] rounded-xl bg-teal-600 hover:bg-teal-700 text-white font-semibold flex items-center justify-center gap-2 cursor-pointer"
              >
                <RotateCcw className="w-4 h-4" />
                <span>Play Again</span>
              </button>
              <button
                type="button"
                onClick={onExit}
                className="flex-1 min-h-[48px] rounded-xl border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 font-semibold cursor-pointer"
              >
                Done
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
