import initSqlJs, { type Database } from 'sql.js';
import { COUNTRIES, CONTINENTS, type Continent } from '../data/countries';
import { evaluateUnlockedAchievements, type GameMode, type SubMode } from '../game/engine';

export interface UserProfile {
  username: string;
  avatarId: string;
  theme: 'light' | 'dark';
  soundEnabled: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface AttemptRecord {
  id: string;
  sessionId: string;
  mode: GameMode;
  subMode: SubMode;
  regions: Continent[];
  countryIso: string;
  countryName: string;
  promptLabel: string;
  userAnswer: string;
  expectedAnswer: string;
  isCorrect: boolean;
  responseMs: number;
  createdAt: string;
}

export interface SessionRecord {
  id: string;
  mode: GameMode;
  subMode: SubMode;
  regions: Continent[];
  totalQuestions: number;
  correctCount: number;
  score: number;
  streakMax: number;
  durationMs: number;
  createdAt: string;
}

export interface CountryMastery {
  countryIso: string;
  countriesCorrect: number;
  countriesAttempts: number;
  capitalsCorrect: number;
  capitalsAttempts: number;
  flagsCorrect: number;
  flagsAttempts: number;
  learnedInStudy: boolean;
  lastPracticedAt: string | null;
}

export interface UnlockedAchievement {
  badgeId: string;
  unlockedAt: string;
}

export interface ModeStats {
  attempts: number;
  correct: number;
  accuracy: number;
  masteredCountries: number;
}

export interface ContinentProgress {
  continent: Continent;
  totalCountries: number;
  masteredCountries: number;
  learnedCountries: number;
}

export interface DashboardSummary {
  totalAttempts: number;
  totalCorrect: number;
  overallAccuracy: number;
  totalSessions: number;
  learnedCount: number;
  byMode: Record<GameMode, ModeStats>;
  byContinent: ContinentProgress[];
  sessions: SessionRecord[];
  recentAttempts: AttemptRecord[];
  achievements: UnlockedAchievement[];
}

const IDB_NAME = 'AtlasCraftSQLiteDB';
const IDB_STORE = 'sqlite_files';
const IDB_KEY = 'atlascraft_main_v1';

let dbInstance: Database | null = null;
let initPromise: Promise<Database> | null = null;

function openIndexedDB(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === 'undefined') {
      reject(new Error('IndexedDB unavailable'));
      return;
    }
    const req = indexedDB.open(IDB_NAME, 1);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(IDB_STORE)) {
        db.createObjectStore(IDB_STORE);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

async function readSavedBytes(): Promise<Uint8Array | null> {
  try {
    const idb = await openIndexedDB();
    return await new Promise((resolve, reject) => {
      const tx = idb.transaction(IDB_STORE, 'readonly');
      const store = tx.objectStore(IDB_STORE);
      const req = store.get(IDB_KEY);
      req.onsuccess = () => {
        const val = req.result;
        if (val instanceof Uint8Array) resolve(val);
        else if (val instanceof ArrayBuffer) resolve(new Uint8Array(val));
        else resolve(null);
      };
      req.onerror = () => reject(req.error);
    });
  } catch {
    return null;
  }
}

async function persistDatabaseBytes(bytes: Uint8Array): Promise<void> {
  try {
    const idb = await openIndexedDB();
    await new Promise<void>((resolve, reject) => {
      const tx = idb.transaction(IDB_STORE, 'readwrite');
      const store = tx.objectStore(IDB_STORE);
      store.put(bytes, IDB_KEY);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch {
    // Silent fallback if storage quota or IDB is restricted
  }
}

export function ensureSchema(db: Database): void {
  db.run(`
    CREATE TABLE IF NOT EXISTS profiles (
      id INTEGER PRIMARY KEY CHECK (id = 1),
      username TEXT NOT NULL DEFAULT 'Explorer',
      avatar_id TEXT NOT NULL DEFAULT 'compass',
      theme TEXT NOT NULL DEFAULT 'light',
      sound_enabled INTEGER NOT NULL DEFAULT 1,
      created_at TEXT NOT NULL,
      updated_at TEXT NOT NULL
    );

    CREATE TABLE IF NOT EXISTS sessions (
      id TEXT PRIMARY KEY,
      mode TEXT NOT NULL,
      sub_mode TEXT NOT NULL,
      regions_json TEXT NOT NULL,
      total_questions INTEGER NOT NULL,
      correct_count INTEGER NOT NULL,
      score INTEGER NOT NULL,
      streak_max INTEGER NOT NULL,
      duration_ms INTEGER NOT NULL,
      created_at TEXT NOT NULL
    );

    CREATE TABLE IF NOT EXISTS attempts (
      id TEXT PRIMARY KEY,
      session_id TEXT NOT NULL,
      mode TEXT NOT NULL,
      sub_mode TEXT NOT NULL,
      regions_json TEXT NOT NULL,
      country_iso TEXT NOT NULL,
      country_name TEXT NOT NULL,
      prompt_label TEXT NOT NULL,
      user_answer TEXT NOT NULL,
      expected_answer TEXT NOT NULL,
      is_correct INTEGER NOT NULL,
      response_ms INTEGER NOT NULL,
      created_at TEXT NOT NULL
    );

    CREATE TABLE IF NOT EXISTS country_mastery (
      country_iso TEXT PRIMARY KEY,
      countries_correct INTEGER NOT NULL DEFAULT 0,
      countries_attempts INTEGER NOT NULL DEFAULT 0,
      capitals_correct INTEGER NOT NULL DEFAULT 0,
      capitals_attempts INTEGER NOT NULL DEFAULT 0,
      flags_correct INTEGER NOT NULL DEFAULT 0,
      flags_attempts INTEGER NOT NULL DEFAULT 0,
      learned_in_study INTEGER NOT NULL DEFAULT 0,
      last_practiced_at TEXT
    );

    CREATE TABLE IF NOT EXISTS achievements (
      badge_id TEXT PRIMARY KEY,
      unlocked_at TEXT NOT NULL
    );

    CREATE INDEX IF NOT EXISTS idx_attempts_created ON attempts(created_at DESC);
    CREATE INDEX IF NOT EXISTS idx_attempts_mode ON attempts(mode);
    CREATE INDEX IF NOT EXISTS idx_sessions_created ON sessions(created_at DESC);
  `);

  const existing = db.exec('SELECT COUNT(*) FROM profiles');
  const count = Number(existing[0]?.values[0]?.[0] ?? 0);
  if (count === 0) {
    const now = new Date().toISOString();
    const savedTheme =
      typeof localStorage !== 'undefined' && localStorage.getItem('atlascraft_theme') === 'dark'
        ? 'dark'
        : 'light';
    db.run(
      `INSERT INTO profiles (id, username, avatar_id, theme, sound_enabled, created_at, updated_at)
       VALUES (1, ?, ?, ?, 1, ?, ?)`,
      ['Navigator', 'compass', savedTheme, now, now]
    );
  }
}

async function flushDb(): Promise<void> {
  if (!dbInstance) return;
  const bytes = dbInstance.export();
  await persistDatabaseBytes(bytes);
}

export async function initDatabase(): Promise<Database> {
  if (dbInstance) return dbInstance;
  if (initPromise) return initPromise;

  initPromise = (async () => {
    const SQL = await initSqlJs({
      locateFile: (file: string) => (file.endsWith('.wasm') ? '/sql-wasm.wasm' : `/${file}`),
    });
    const savedBytes = await readSavedBytes();
    const db = savedBytes ? new SQL.Database(savedBytes) : new SQL.Database();
    ensureSchema(db);
    dbInstance = db;
    await persistDatabaseBytes(db.export());
    return db;
  })();

  return initPromise;
}

export async function getProfile(): Promise<UserProfile> {
  const db = await initDatabase();
  const stmt = db.prepare(
    'SELECT username, avatar_id, theme, sound_enabled, created_at, updated_at FROM profiles WHERE id = 1'
  );
  stmt.step();
  const row = stmt.getAsObject();
  stmt.free();

  return {
    username: String(row.username ?? 'Navigator'),
    avatarId: String(row.avatar_id ?? 'compass'),
    theme: row.theme === 'dark' ? 'dark' : 'light',
    soundEnabled: Number(row.sound_enabled ?? 1) === 1,
    createdAt: String(row.created_at ?? new Date().toISOString()),
    updatedAt: String(row.updated_at ?? new Date().toISOString()),
  };
}

export async function updateProfile(
  patch: Partial<Pick<UserProfile, 'username' | 'avatarId' | 'theme' | 'soundEnabled'>>
): Promise<UserProfile> {
  const db = await initDatabase();
  const current = await getProfile();
  const next: UserProfile = {
    ...current,
    ...patch,
    username: (patch.username ?? current.username).trim() || 'Navigator',
    updatedAt: new Date().toISOString(),
  };

  db.run(
    `UPDATE profiles
     SET username = ?, avatar_id = ?, theme = ?, sound_enabled = ?, updated_at = ?
     WHERE id = 1`,
    [next.username, next.avatarId, next.theme, next.soundEnabled ? 1 : 0, next.updatedAt]
  );

  if (typeof localStorage !== 'undefined') {
    localStorage.setItem('atlascraft_theme', next.theme);
  }

  await flushDb();
  return next;
}

export async function recordAttempt(attempt: AttemptRecord): Promise<void> {
  const db = await initDatabase();
  db.run(
    `INSERT INTO attempts (
      id, session_id, mode, sub_mode, regions_json, country_iso, country_name,
      prompt_label, user_answer, expected_answer, is_correct, response_ms, created_at
    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
    [
      attempt.id,
      attempt.sessionId,
      attempt.mode,
      attempt.subMode,
      JSON.stringify(attempt.regions),
      attempt.countryIso,
      attempt.countryName,
      attempt.promptLabel,
      attempt.userAnswer,
      attempt.expectedAnswer,
      attempt.isCorrect ? 1 : 0,
      Math.round(attempt.responseMs),
      attempt.createdAt,
    ]
  );

  const colCorrect =
    attempt.mode === 'countries'
      ? 'countries_correct'
      : attempt.mode === 'capitals'
      ? 'capitals_correct'
      : 'flags_correct';
  const colAttempts =
    attempt.mode === 'countries'
      ? 'countries_attempts'
      : attempt.mode === 'capitals'
      ? 'capitals_attempts'
      : 'flags_attempts';

  db.run(
    `INSERT INTO country_mastery (country_iso, ${colCorrect}, ${colAttempts}, last_practiced_at)
     VALUES (?, ?, 1, ?)
     ON CONFLICT(country_iso) DO UPDATE SET
       ${colCorrect} = ${colCorrect} + ?,
       ${colAttempts} = ${colAttempts} + 1,
       last_practiced_at = ?`,
    [
      attempt.countryIso,
      attempt.isCorrect ? 1 : 0,
      attempt.createdAt,
      attempt.isCorrect ? 1 : 0,
      attempt.createdAt,
    ]
  );

  await flushDb();
}

export async function recordSessionAndCheckAchievements(
  session: SessionRecord
): Promise<string[]> {
  const db = await initDatabase();
  db.run(
    `INSERT INTO sessions (
      id, mode, sub_mode, regions_json, total_questions, correct_count,
      score, streak_max, duration_ms, created_at
    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
    [
      session.id,
      session.mode,
      session.subMode,
      JSON.stringify(session.regions),
      session.totalQuestions,
      session.correctCount,
      session.score,
      session.streakMax,
      Math.round(session.durationMs),
      session.createdAt,
    ]
  );

  const newlyUnlocked = await syncAchievements(db, {
    totalQuestions: session.totalQuestions,
    correctCount: session.correctCount,
    streakMax: session.streakMax,
    regionsCount: session.regions.length === 0 ? CONTINENTS.length : session.regions.length,
  });

  await flushDb();
  return newlyUnlocked;
}

async function syncAchievements(
  db: Database,
  sessionInput: { totalQuestions: number; correctCount: number; streakMax: number; regionsCount: number }
): Promise<string[]> {
  const achRes = db.exec('SELECT badge_id FROM achievements');
  const already = new Set<string>(
    (achRes[0]?.values ?? []).map((r) => String(r[0]))
  );

  const masteryRes = db.exec(`
    SELECT
      SUM(CASE WHEN countries_correct > 0 THEN 1 ELSE 0 END) as c_uniq,
      SUM(CASE WHEN capitals_correct > 0 THEN 1 ELSE 0 END) as cap_uniq,
      SUM(CASE WHEN flags_correct > 0 THEN 1 ELSE 0 END) as f_uniq,
      SUM(CASE WHEN learned_in_study = 1 THEN 1 ELSE 0 END) as learned
    FROM country_mastery
  `);
  const row = masteryRes[0]?.values[0] ?? [0, 0, 0, 0];

  const newly = evaluateUnlockedAchievements(
    sessionInput,
    {
      countriesCorrectUnique: Number(row[0] ?? 0),
      capitalsCorrectUnique: Number(row[1] ?? 0),
      flagsCorrectUnique: Number(row[2] ?? 0),
      learnedCount: Number(row[3] ?? 0),
    },
    already
  );

  const now = new Date().toISOString();
  for (const badgeId of newly) {
    db.run('INSERT OR IGNORE INTO achievements (badge_id, unlocked_at) VALUES (?, ?)', [
      badgeId,
      now,
    ]);
  }
  return newly;
}

export async function toggleCountryLearned(
  countryIso: string,
  learned: boolean
): Promise<string[]> {
  const db = await initDatabase();
  const now = new Date().toISOString();
  db.run(
    `INSERT INTO country_mastery (country_iso, learned_in_study, last_practiced_at)
     VALUES (?, ?, ?)
     ON CONFLICT(country_iso) DO UPDATE SET
       learned_in_study = ?,
       last_practiced_at = ?`,
    [countryIso, learned ? 1 : 0, now, learned ? 1 : 0, now]
  );

  const newly = await syncAchievements(db, {
    totalQuestions: 0,
    correctCount: 0,
    streakMax: 0,
    regionsCount: 0,
  });

  await flushDb();
  return newly;
}

export function queryCountryMasteryMap(db: Database): Record<string, CountryMastery> {
  const res = db.exec(`
    SELECT country_iso, countries_correct, countries_attempts,
           capitals_correct, capitals_attempts, flags_correct, flags_attempts,
           learned_in_study, last_practiced_at
    FROM country_mastery
  `);
  const map: Record<string, CountryMastery> = {};
  const rows = res[0]?.values ?? [];
  for (const r of rows) {
    const iso = String(r[0]);
    map[iso] = {
      countryIso: iso,
      countriesCorrect: Number(r[1] ?? 0),
      countriesAttempts: Number(r[2] ?? 0),
      capitalsCorrect: Number(r[3] ?? 0),
      capitalsAttempts: Number(r[4] ?? 0),
      flagsCorrect: Number(r[5] ?? 0),
      flagsAttempts: Number(r[6] ?? 0),
      learnedInStudy: Number(r[7] ?? 0) === 1,
      lastPracticedAt: r[8] ? String(r[8]) : null,
    };
  }
  return map;
}

export async function getCountryMasteryMap(): Promise<Record<string, CountryMastery>> {
  const db = await initDatabase();
  return queryCountryMasteryMap(db);
}

export function queryDashboardSummary(db: Database, attemptLimit = 120): DashboardSummary {
  const masteryMap = queryCountryMasteryMap(db);

  // Overall & per-mode attempt aggregates
  const modeTotals: Record<GameMode, ModeStats> = {
    countries: { attempts: 0, correct: 0, accuracy: 0, masteredCountries: 0 },
    capitals: { attempts: 0, correct: 0, accuracy: 0, masteredCountries: 0 },
    flags: { attempts: 0, correct: 0, accuracy: 0, masteredCountries: 0 },
  };

  const aggRes = db.exec(`
    SELECT mode, COUNT(*) as total, SUM(is_correct) as correct_sum
    FROM attempts
    GROUP BY mode
  `);
  for (const r of aggRes[0]?.values ?? []) {
    const mode = String(r[0]) as GameMode;
    if (modeTotals[mode]) {
      const attempts = Number(r[1] ?? 0);
      const correct = Number(r[2] ?? 0);
      modeTotals[mode].attempts = attempts;
      modeTotals[mode].correct = correct;
      modeTotals[mode].accuracy = attempts > 0 ? Math.round((correct / attempts) * 100) : 0;
    }
  }

  let learnedCount = 0;
  for (const c of COUNTRIES) {
    const m = masteryMap[c.iso];
    if (!m) continue;
    if (m.countriesCorrect > 0) modeTotals.countries.masteredCountries++;
    if (m.capitalsCorrect > 0) modeTotals.capitals.masteredCountries++;
    if (m.flagsCorrect > 0) modeTotals.flags.masteredCountries++;
    if (m.learnedInStudy) learnedCount++;
  }

  const byContinent: ContinentProgress[] = CONTINENTS.map((continent) => {
    const inCont = COUNTRIES.filter((c) => c.continent === continent);
    let masteredCountries = 0;
    let learnedCountries = 0;
    for (const c of inCont) {
      const m = masteryMap[c.iso];
      if (!m) continue;
      if (m.countriesCorrect > 0 || m.capitalsCorrect > 0 || m.flagsCorrect > 0) {
        masteredCountries++;
      }
      if (m.learnedInStudy) learnedCountries++;
    }
    return {
      continent,
      totalCountries: inCont.length,
      masteredCountries,
      learnedCountries,
    };
  });

  const totalSessRes = db.exec('SELECT COUNT(*) FROM sessions');
  const totalSessions = Number(totalSessRes[0]?.values[0]?.[0] ?? 0);

  const sessRes = db.exec(`
    SELECT id, mode, sub_mode, regions_json, total_questions, correct_count,
           score, streak_max, duration_ms, created_at
    FROM sessions
    ORDER BY created_at DESC
    LIMIT 40
  `);
  const sessions: SessionRecord[] = (sessRes[0]?.values ?? []).map((r) => ({
    id: String(r[0]),
    mode: String(r[1]) as GameMode,
    subMode: String(r[2]) as SubMode,
    regions: safeParseRegions(String(r[3] ?? '[]')),
    totalQuestions: Number(r[4] ?? 0),
    correctCount: Number(r[5] ?? 0),
    score: Number(r[6] ?? 0),
    streakMax: Number(r[7] ?? 0),
    durationMs: Number(r[8] ?? 0),
    createdAt: String(r[9]),
  }));

  const attRes = db.exec(`
    SELECT id, session_id, mode, sub_mode, regions_json, country_iso, country_name,
           prompt_label, user_answer, expected_answer, is_correct, response_ms, created_at
    FROM attempts
    ORDER BY created_at DESC
    LIMIT ${Math.max(1, Math.min(500, attemptLimit))}
  `);
  const recentAttempts: AttemptRecord[] = (attRes[0]?.values ?? []).map((r) => ({
    id: String(r[0]),
    sessionId: String(r[1]),
    mode: String(r[2]) as GameMode,
    subMode: String(r[3]) as SubMode,
    regions: safeParseRegions(String(r[4] ?? '[]')),
    countryIso: String(r[5]),
    countryName: String(r[6]),
    promptLabel: String(r[7]),
    userAnswer: String(r[8]),
    expectedAnswer: String(r[9]),
    isCorrect: Number(r[10] ?? 0) === 1,
    responseMs: Number(r[11] ?? 0),
    createdAt: String(r[12]),
  }));

  const achRes = db.exec('SELECT badge_id, unlocked_at FROM achievements ORDER BY unlocked_at DESC');
  const achievements: UnlockedAchievement[] = (achRes[0]?.values ?? []).map((r) => ({
    badgeId: String(r[0]),
    unlockedAt: String(r[1]),
  }));

  const totalAttempts =
    modeTotals.countries.attempts + modeTotals.capitals.attempts + modeTotals.flags.attempts;
  const totalCorrect =
    modeTotals.countries.correct + modeTotals.capitals.correct + modeTotals.flags.correct;

  return {
    totalAttempts,
    totalCorrect,
    overallAccuracy: totalAttempts > 0 ? Math.round((totalCorrect / totalAttempts) * 100) : 0,
    totalSessions,
    learnedCount,
    byMode: modeTotals,
    byContinent,
    sessions,
    recentAttempts,
    achievements,
  };
}

export async function getDashboardSummary(attemptLimit = 120): Promise<DashboardSummary> {
  const db = await initDatabase();
  return queryDashboardSummary(db, attemptLimit);
}

export function getTotalAnsweredCountries(summary: DashboardSummary | null): number {
  if (!summary) return 0;
  return summary.byContinent.reduce((sum, item) => sum + item.masteredCountries, 0);
}

function safeParseRegions(raw: string): Continent[] {
  try {
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as Continent[]) : [];
  } catch {
    return [];
  }
}

export async function exportSqliteBytes(): Promise<Uint8Array> {
  const db = await initDatabase();
  return db.export();
}

export async function resetAllProgress(): Promise<void> {
  const db = await initDatabase();
  db.run(`
    DELETE FROM attempts;
    DELETE FROM sessions;
    DELETE FROM country_mastery;
    DELETE FROM achievements;
  `);
  await flushDb();
}
