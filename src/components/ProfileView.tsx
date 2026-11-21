import {
  Anchor,
  Award,
  Compass,
  Download,
  Globe2,
  Leaf,
  Moon,
  Mountain,
  Star,
  Sun,
  Trash2,
  Volume2,
  VolumeX,
} from 'lucide-react';
import { useState } from 'react';
import { exportSqliteBytes, type DashboardSummary, type UserProfile } from '../db/sqlite';
import { ACHIEVEMENTS } from '../game/engine';
import { PWAInstallButton } from './PWAInstallButton';

interface ProfileViewProps {
  profile: UserProfile;
  summary: DashboardSummary | null;
  onUpdateProfile: (
    patch: Partial<Pick<UserProfile, 'username' | 'avatarId' | 'theme' | 'soundEnabled'>>
  ) => Promise<void>;
  onResetProgress: () => Promise<void>;
}

const AVATARS = [
  { id: 'compass', label: 'Compass', Icon: Compass },
  { id: 'globe', label: 'Globe', Icon: Globe2 },
  { id: 'mountain', label: 'Summit', Icon: Mountain },
  { id: 'anchor', label: 'Voyager', Icon: Anchor },
  { id: 'star', label: 'North Star', Icon: Star },
  { id: 'leaf', label: 'Biosphere', Icon: Leaf },
] as const;

export function ProfileView({
  profile,
  summary,
  onUpdateProfile,
  onResetProgress,
}: ProfileViewProps) {
  const [nameDraft, setNameDraft] = useState(profile.username);
  const [savedNotice, setSavedNotice] = useState(false);
  const [confirmReset, setConfirmReset] = useState(false);

  const unlockedSet = new Set((summary?.achievements ?? []).map((a) => a.badgeId));

  const handleSaveName = async (e: React.FormEvent) => {
    e.preventDefault();
    await onUpdateProfile({ username: nameDraft.trim() || 'Navigator' });
    setSavedNotice(true);
    window.setTimeout(() => setSavedNotice(false), 1800);
  };

  const handleExportDb = async () => {
    const bytes = await exportSqliteBytes();
    const copy = new Uint8Array(bytes.byteLength);
    copy.set(bytes);
    const blob = new Blob([copy.buffer], { type: 'application/x-sqlite3' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `atlascraft-${profile.username.toLowerCase().replace(/[^a-z0-9]/g, '_')}.sqlite`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-5 pb-24 lg:pb-8 space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-display text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
            Explorer Profile
          </h1>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
            No sign-in needed. Your profile, dark mode preference, and SQLite database stay private on this device.
          </p>
        </div>
        <PWAInstallButton />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        {/* Identity & Preferences */}
        <div className="lg:col-span-6 space-y-5">
          <form
            onSubmit={handleSaveName}
            className="rounded-3xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-4"
          >
            <h2 className="font-display text-lg font-bold">Username & Emblem</h2>

            <div>
              <label
                htmlFor="username-input"
                className="block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5"
              >
                Explorer Name
              </label>
              <div className="flex gap-2">
                <input
                  id="username-input"
                  type="text"
                  maxLength={28}
                  value={nameDraft}
                  onChange={(e) => setNameDraft(e.target.value)}
                  className="flex-1 min-h-[44px] px-3.5 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-sm text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-teal-500"
                />
                <button
                  type="submit"
                  className="min-h-[44px] px-4 rounded-xl bg-teal-600 hover:bg-teal-700 text-white text-sm font-semibold cursor-pointer"
                >
                  {savedNotice ? 'Saved' : 'Save'}
                </button>
              </div>
            </div>

            <div>
              <span className="block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-2">
                Profile Emblem
              </span>
              <div className="grid grid-cols-3 gap-2">
                {AVATARS.map(({ id, label, Icon }) => {
                  const active = profile.avatarId === id;
                  return (
                    <button
                      key={id}
                      type="button"
                      onClick={() => void onUpdateProfile({ avatarId: id })}
                      className={`min-h-[56px] p-2.5 rounded-xl border flex flex-col items-center justify-center gap-1 text-xs font-semibold transition cursor-pointer ${
                        active
                          ? 'bg-teal-600 text-white border-teal-600'
                          : 'bg-slate-50 dark:bg-slate-800 text-slate-700 dark:text-slate-200 border-slate-200 dark:border-slate-700'
                      }`}
                    >
                      <Icon className="w-4 h-4" />
                      <span>{label}</span>
                    </button>
                  );
                })}
              </div>
            </div>
          </form>

          {/* Theme, Sound & Local SQLite Backup */}
          <div className="rounded-3xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-3">
            <h2 className="font-display text-lg font-bold">Display, Audio & Device Data</h2>

            <button
              type="button"
              onClick={() =>
                void onUpdateProfile({ theme: profile.theme === 'dark' ? 'light' : 'dark' })
              }
              className="w-full min-h-[52px] px-4 rounded-2xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 flex items-center justify-between cursor-pointer"
            >
              <span className="flex items-center gap-2.5 text-sm font-semibold">
                {profile.theme === 'dark' ? (
                  <Moon className="w-4 h-4 text-teal-400" />
                ) : (
                  <Sun className="w-4 h-4 text-amber-500" />
                )}
                <span>Appearance Theme</span>
              </span>
              <span className="text-xs font-semibold text-teal-700 dark:text-teal-400">
                {profile.theme === 'dark' ? 'Dark Mode' : 'Light Mode'}
              </span>
            </button>

            <button
              type="button"
              onClick={() => void onUpdateProfile({ soundEnabled: !profile.soundEnabled })}
              className="w-full min-h-[52px] px-4 rounded-2xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-800/70 flex items-center justify-between cursor-pointer"
            >
              <span className="flex items-center gap-2.5 text-sm font-semibold">
                {profile.soundEnabled ? (
                  <Volume2 className="w-4 h-4 text-teal-600 dark:text-teal-400" />
                ) : (
                  <VolumeX className="w-4 h-4 text-slate-400" />
                )}
                <span>Quiz Sound Effects</span>
              </span>
              <span className="text-xs font-semibold text-teal-700 dark:text-teal-400">
                {profile.soundEnabled ? 'On' : 'Muted'}
              </span>
            </button>

            <div className="pt-2 flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => void handleExportDb()}
                className="flex-1 min-h-[44px] px-3.5 rounded-xl border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 text-xs font-semibold flex items-center justify-center gap-2 cursor-pointer"
              >
                <Download className="w-4 h-4" />
                <span>Export SQLite (.sqlite)</span>
              </button>

              {!confirmReset ? (
                <button
                  type="button"
                  onClick={() => setConfirmReset(true)}
                  className="min-h-[44px] px-3.5 rounded-xl border border-red-200 dark:border-red-900/60 text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/40 text-xs font-semibold flex items-center justify-center gap-1.5 cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                  <span>Reset History</span>
                </button>
              ) : (
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      void onResetProgress();
                      setConfirmReset(false);
                    }}
                    className="min-h-[44px] px-3 rounded-xl bg-red-600 text-white text-xs font-semibold cursor-pointer"
                  >
                    Confirm Clear
                  </button>
                  <button
                    type="button"
                    onClick={() => setConfirmReset(false)}
                    className="min-h-[44px] px-3 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold cursor-pointer"
                  >
                    Cancel
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>

        {/* Achievements */}
        <div className="lg:col-span-6 rounded-3xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-display text-lg font-bold">Device Achievements</h2>
            <span className="text-xs font-mono tabular-nums text-slate-500 dark:text-slate-400">
              {unlockedSet.size} / {ACHIEVEMENTS.length} unlocked
            </span>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            {ACHIEVEMENTS.map((ach) => {
              const unlocked = unlockedSet.has(ach.id);
              return (
                <div
                  key={ach.id}
                  className={`rounded-2xl border p-3.5 transition ${
                    unlocked
                      ? 'bg-amber-50/70 dark:bg-amber-950/35 border-amber-300 dark:border-amber-700/70'
                      : 'bg-slate-50 dark:bg-slate-800/40 border-slate-200 dark:border-slate-800 opacity-65'
                  }`}
                >
                  <div className="flex items-center gap-2">
                    <Award
                      className={`w-4 h-4 shrink-0 ${
                        unlocked ? 'text-amber-600 dark:text-amber-400' : 'text-slate-400'
                      }`}
                    />
                    <span className="font-semibold text-sm">{ach.title}</span>
                  </div>
                  <p className="mt-1 text-xs text-slate-600 dark:text-slate-300 leading-snug">
                    {ach.description}
                  </p>
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
}
