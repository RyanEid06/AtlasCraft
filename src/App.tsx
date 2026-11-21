import { BookOpen, Compass, History, Moon, Sun, User } from 'lucide-react';
import { useCallback, useEffect, useState } from 'react';
import { HistoryView } from './components/HistoryView';
import { LearnMode } from './components/LearnMode';
import { PlayHub } from './components/PlayHub';
import { ProfileView } from './components/ProfileView';
import { OfflineBanner, PWAInstallButton } from './components/PWAInstallButton';
import { QuizArena } from './components/QuizArena';
import { TitleScreen } from './components/TitleScreen';
import {
  getCountryMasteryMap,
  getDashboardSummary,
  getProfile,
  initDatabase,
  resetAllProgress,
  toggleCountryLearned,
  updateProfile,
  type CountryMastery,
  type DashboardSummary,
  type UserProfile,
} from './db/sqlite';
import { MODE_DEFINITIONS, type GameMode, type QuizConfig } from './game/engine';
import { useSwipeNavigation } from './hooks/useSwipeNavigation';

type HubTab = 'play' | 'learn' | 'history' | 'profile';
const TAB_ORDER: HubTab[] = ['play', 'learn', 'history', 'profile'];

const DEFAULT_PROFILE: UserProfile = {
  username: 'Navigator',
  avatarId: 'compass',
  theme:
    typeof document !== 'undefined' && document.documentElement.classList.contains('dark')
      ? 'dark'
      : 'light',
  soundEnabled: true,
  createdAt: new Date().toISOString(),
  updatedAt: new Date().toISOString(),
};

export default function App() {
  const [screen, setScreen] = useState<'title' | 'hub' | 'quiz'>(() => {
    if (typeof window !== 'undefined') {
      const params = new URLSearchParams(window.location.search);
      if (params.get('autostart') === '1') return 'hub';
    }
    return 'title';
  });
  const [activeTab, setActiveTab] = useState<HubTab>('play');
  const [profile, setProfile] = useState<UserProfile>(DEFAULT_PROFILE);
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [masteryMap, setMasteryMap] = useState<Record<string, CountryMastery>>({});
  const [quizConfig, setQuizConfig] = useState<QuizConfig>({
    mode: 'countries',
    subMode: 'map_find',
    regions: [],
    roundLength: 10,
  });

  const refreshData = useCallback(async () => {
    await initDatabase();
    const [prof, sum, mastery] = await Promise.all([
      getProfile(),
      getDashboardSummary(),
      getCountryMasteryMap(),
    ]);
    setProfile(prof);
    setSummary(sum);
    setMasteryMap(mastery);
  }, []);

  useEffect(() => {
    void refreshData();
  }, [refreshData]);

  useEffect(() => {
    if (typeof document === 'undefined') return;
    document.documentElement.classList.toggle('dark', profile.theme === 'dark');
    try {
      localStorage.setItem('atlascraft_theme', profile.theme);
    } catch {
      // ignore storage restrictions
    }
  }, [profile.theme]);

  useEffect(() => {
    if (screen === 'title') {
      document.body.dataset.state = 'title';
    } else if (screen === 'hub') {
      document.body.dataset.state = 'hub';
    }
  }, [screen]);

  const handleUpdateProfile = async (
    patch: Partial<Pick<UserProfile, 'username' | 'avatarId' | 'theme' | 'soundEnabled'>>
  ) => {
    const next = await updateProfile(patch);
    setProfile(next);
  };

  const handleToggleLearned = async (iso: string, learned: boolean) => {
    setMasteryMap((prev) => {
      const existing = prev[iso];
      return {
        ...prev,
        [iso]: existing
          ? { ...existing, learnedInStudy: learned }
          : {
              countryIso: iso,
              countriesCorrect: 0,
              countriesAttempts: 0,
              capitalsCorrect: 0,
              capitalsAttempts: 0,
              flagsCorrect: 0,
              flagsAttempts: 0,
              learnedInStudy: learned,
              lastPracticedAt: null,
            },
      };
    });
    await toggleCountryLearned(iso, learned);
    const [sum, mastery] = await Promise.all([getDashboardSummary(), getCountryMasteryMap()]);
    setSummary(sum);
    setMasteryMap(mastery);
  };

  const handleResetProgress = async () => {
    await resetAllProgress();
    await refreshData();
  };

  const handleQuickPractice = (mode: GameMode) => {
    setQuizConfig((prev) => ({
      ...prev,
      mode,
      subMode: MODE_DEFINITIONS[mode].defaultSubMode,
    }));
    setActiveTab('play');
  };

  const stepTab = (delta: number) => {
    const idx = TAB_ORDER.indexOf(activeTab);
    const nextIdx = (idx + delta + TAB_ORDER.length) % TAB_ORDER.length;
    setActiveTab(TAB_ORDER[nextIdx]);
  };

  const swipeHandlers = useSwipeNavigation({
    disabled: screen !== 'hub',
    onSwipeLeft: () => stepTab(1),
    onSwipeRight: () => stepTab(-1),
  });

  if (screen === 'title') {
    const totalMastered = summary
      ? Math.max(
          summary.byMode.countries.masteredCountries,
          summary.byMode.capitals.masteredCountries,
          summary.byMode.flags.masteredCountries
        )
      : 0;
    return (
      <TitleScreen
        username={profile.username}
        learnedCount={summary?.learnedCount ?? 0}
        totalMastered={totalMastered}
        onStart={() => {
          setActiveTab('play');
          setScreen('hub');
        }}
        onOpenLearn={() => {
          setActiveTab('learn');
          setScreen('hub');
        }}
      />
    );
  }

  if (screen === 'quiz') {
    return (
      <QuizArena
        config={quizConfig}
        soundEnabled={profile.soundEnabled}
        onToggleSound={() => void handleUpdateProfile({ soundEnabled: !profile.soundEnabled })}
        onExit={() => {
          setScreen('hub');
          void refreshData();
        }}
        onQuizCompleted={() => {
          void refreshData();
        }}
      />
    );
  }

  return (
    <div
      className="min-h-[100dvh] flex flex-col bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100"
      onTouchStart={swipeHandlers.onTouchStart}
      onTouchEnd={swipeHandlers.onTouchEnd}
    >
      {/* Compact Sticky App Header (52px height) */}
      <header className="sticky top-0 z-30 h-[52px] px-4 sm:px-6 border-b border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 flex items-center justify-between gap-4">
        <button
          type="button"
          onClick={() => setScreen('title')}
          className="flex items-center gap-2.5 text-left whitespace-nowrap shrink-0 cursor-pointer"
        >
          <svg viewBox="0 0 32 32" className="w-7 h-7 shrink-0" aria-hidden="true">
            <rect width="32" height="32" rx="9" fill="#0F3D4C" />
            <circle cx="16" cy="16" r="10" fill="#146884" stroke="#F5B942" strokeWidth="1.8" />
            <path d="M10 12c2-1.5 4.2-.6 4.8 1.2.4 1.6-1.2 3.2-2.8 3.6-1.5.4-2.8-.8-2.8-2.8 0-.8.3-1.5.8-2z" fill="#10B981" />
            <path d="M17.5 11.5c1.8-1 4.2-.3 4.8 1.6.5 1.6-1.1 3.6-3 3.8-1.6.2-2.8-1.3-2.7-3 0-1 .3-1.9.9-2.4z" fill="#10B981" />
          </svg>
          <span className="font-display font-bold text-base tracking-tight">AtlasCraft</span>
        </button>

        {/* Desktop Nav Tabs */}
        <nav aria-label="Primary navigation" className="hidden lg:flex items-center gap-6">
          {(
            [
              { id: 'play' as HubTab, label: 'Play' },
              { id: 'learn' as HubTab, label: 'Learn' },
              { id: 'history' as HubTab, label: 'History' },
              { id: 'profile' as HubTab, label: 'Profile' },
            ] as const
          ).map((item) => {
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveTab(item.id)}
                className={`min-h-[40px] px-1 text-sm font-semibold border-b-2 transition cursor-pointer whitespace-nowrap ${
                  active
                    ? 'border-teal-600 text-teal-700 dark:text-teal-400'
                    : 'border-transparent text-slate-600 dark:text-slate-300 hover:text-slate-900 dark:hover:text-white'
                }`}
              >
                {item.label}
              </button>
            );
          })}
        </nav>

        {/* Utility Actions */}
        <div className="flex items-center gap-2 shrink-0">
          <div className="hidden sm:block">
            <PWAInstallButton />
          </div>
          <button
            type="button"
            onClick={() =>
              void handleUpdateProfile({ theme: profile.theme === 'dark' ? 'light' : 'dark' })
            }
            aria-label={profile.theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
            className="min-w-[40px] min-h-[40px] flex items-center justify-center rounded-xl text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition cursor-pointer"
          >
            {profile.theme === 'dark' ? (
              <Sun className="w-4 h-4 text-amber-400" />
            ) : (
              <Moon className="w-4 h-4" />
            )}
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('profile')}
            className="min-h-[38px] px-2.5 py-1 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs font-semibold text-slate-800 dark:text-slate-200 max-w-[120px] truncate cursor-pointer"
          >
            {profile.username}
          </button>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1">
        {activeTab === 'play' && (
          <PlayHub
            config={quizConfig}
            summary={summary}
            onChangeConfig={setQuizConfig}
            onStartQuiz={() => setScreen('quiz')}
          />
        )}
        {activeTab === 'learn' && (
          <LearnMode masteryMap={masteryMap} onToggleLearned={handleToggleLearned} />
        )}
        {activeTab === 'history' && (
          <HistoryView summary={summary} onQuickPractice={handleQuickPractice} />
        )}
        {activeTab === 'profile' && (
          <ProfileView
            profile={profile}
            summary={summary}
            onUpdateProfile={handleUpdateProfile}
            onResetProgress={handleResetProgress}
          />
        )}
      </main>

      {/* Offline Status Toast (only appears when offline) */}
      <div className="fixed bottom-20 left-4 z-30 lg:bottom-5">
        <OfflineBanner />
      </div>

      {/* Mobile & Tablet Thumb-Zone Bottom Tab Bar (58px height) */}
      <nav
        aria-label="Mobile navigation"
        className="lg:hidden fixed bottom-0 left-0 right-0 z-30 bg-white dark:bg-slate-900 border-t border-slate-200 dark:border-slate-800 pb-safe"
      >
        <div className="grid grid-cols-4 h-[58px] items-center">
          {(
            [
              { id: 'play' as HubTab, label: 'Play', Icon: Compass },
              { id: 'learn' as HubTab, label: 'Learn', Icon: BookOpen },
              { id: 'history' as HubTab, label: 'History', Icon: History },
              { id: 'profile' as HubTab, label: 'Profile', Icon: User },
            ] as const
          ).map(({ id, label, Icon }) => {
            const active = activeTab === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => setActiveTab(id)}
                aria-current={active ? 'page' : undefined}
                className={`min-h-[48px] flex flex-col items-center justify-center gap-0.5 transition cursor-pointer ${
                  active
                    ? 'text-teal-600 dark:text-teal-400 font-semibold'
                    : 'text-slate-500 dark:text-slate-400'
                }`}
              >
                <Icon className="w-5 h-5" aria-hidden="true" />
                <span className="text-[11px] leading-none">{label}</span>
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
}
