import test from 'node:test';
import assert from 'node:assert/strict';
import path from 'node:path';
import initSqlJs from 'sql.js';
import { ensureSchema, getTotalAnsweredCountries, queryDashboardSummary } from './sqlite';

async function createTestDb() {
  const SQL = await initSqlJs({
    locateFile: (file: string) => path.resolve('node_modules/sql.js/dist', file),
  });
  const db = new SQL.Database();
  ensureSchema(db);
  return db;
}

function insertSession(db: Awaited<ReturnType<typeof createTestDb>>, idx: number) {
  const createdAt = new Date(Date.UTC(2026, 0, 1, 0, idx, 0)).toISOString();
  db.run(
    `INSERT INTO sessions (
      id, mode, sub_mode, regions_json, total_questions, correct_count,
      score, streak_max, duration_ms, created_at
    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
    [`sess_${idx}`, 'countries', 'map_find', '["Europe"]', 10, 8, 950, 5, 18000, createdAt]
  );
}

test('totalSessions matches actual session count when fewer than 40 sessions exist', async () => {
  const db = await createTestDb();
  for (let i = 1; i <= 4; i++) {
    insertSession(db, i);
  }

  const summary = queryDashboardSummary(db);
  assert.equal(summary.totalSessions, 4);
  assert.equal(summary.sessions.length, 4);
  db.close();
});

test('totalSessions reports lifetime count beyond the 40-session recent history limit', async () => {
  const db = await createTestDb();
  for (let i = 1; i <= 47; i++) {
    insertSession(db, i);
  }

  const summary = queryDashboardSummary(db);
  assert.equal(summary.totalSessions, 47);
  assert.equal(summary.sessions.length, 40);
  assert.equal(summary.sessions[0].id, 'sess_47');
  assert.equal(summary.sessions[39].id, 'sess_8');
  db.close();
});

test('getTotalAnsweredCountries counts unique countries across all modes instead of per-mode max', async () => {
  const db = await createTestDb();
  // Countries mode: Lebanon (422), France (250)
  // Capitals mode: Japan (392), Brazil (076), plus overlapping France (250)
  // Flags mode: Canada (124)
  db.run(
    `INSERT INTO country_mastery (country_iso, countries_correct, countries_attempts, capitals_correct, capitals_attempts, flags_correct, flags_attempts)
     VALUES
       ('422', 1, 1, 0, 0, 0, 0),
       ('250', 1, 1, 1, 1, 0, 0),
       ('392', 0, 0, 1, 1, 0, 0),
       ('076', 0, 0, 1, 1, 0, 0),
       ('124', 0, 0, 0, 0, 1, 1)`
  );

  const summary = queryDashboardSummary(db);
  assert.equal(summary.byMode.countries.masteredCountries, 2);
  assert.equal(summary.byMode.capitals.masteredCountries, 3);
  assert.equal(summary.byMode.flags.masteredCountries, 1);
  assert.equal(getTotalAnsweredCountries(summary), 5);
  assert.equal(getTotalAnsweredCountries(null), 0);
  db.close();
});
