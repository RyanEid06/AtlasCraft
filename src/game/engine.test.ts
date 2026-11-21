import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildQuizQuestions,
  calculateQuestionPoints,
  evaluateUnlockedAchievements,
  formatRegionsLabel,
  getPoolForRegions,
} from './engine';

test('getPoolForRegions filters accurately for 1, 2, or all continents', () => {
  const sa = getPoolForRegions(['South America']);
  assert.equal(sa.length, 12);
  assert.ok(sa.every((c) => c.continent === 'South America'));

  const two = getPoolForRegions(['South America', 'Oceania']);
  assert.equal(two.length, 26);

  const all = getPoolForRegions([]);
  assert.equal(all.length, 195);
});

test('buildQuizQuestions generates 4 unique options for multiple choice and 0 for map tap', () => {
  const mc = buildQuizQuestions({
    mode: 'capitals',
    subMode: 'choice',
    regions: ['Europe', 'South America'],
    roundLength: 10,
  });
  assert.equal(mc.length, 10);
  for (const q of mc) {
    assert.equal(q.interaction, 'multiple_choice');
    assert.equal(q.options.length, 4);
    const uniqueIsos = new Set(q.options.map((o) => o.iso));
    assert.equal(uniqueIsos.size, 4);
    assert.ok(uniqueIsos.has(q.target.iso));
  }

  const mapQ = buildQuizQuestions({
    mode: 'countries',
    subMode: 'map_find',
    regions: ['South America'],
    roundLength: 'all',
  });
  assert.equal(mapQ.length, 12);
  assert.equal(mapQ[0].interaction, 'map_tap');
  assert.equal(mapQ[0].options.length, 0);
});

test('calculateQuestionPoints rewards accuracy, streak, and speed', () => {
  assert.equal(calculateQuestionPoints(false, 5, 1000), 0);
  assert.equal(calculateQuestionPoints(true, 0, 6000), 100);
  assert.equal(calculateQuestionPoints(true, 4, 1500), 100 + 60 + 35);
});

test('evaluateUnlockedAchievements unlocks relevant badges without duplicates', () => {
  const unlocked = evaluateUnlockedAchievements(
    { totalQuestions: 10, correctCount: 10, streakMax: 10, regionsCount: 2 },
    { countriesCorrectUnique: 25, capitalsCorrectUnique: 5, flagsCorrectUnique: 0, learnedCount: 21 },
    new Set(['first_voyage'])
  );
  assert.ok(!unlocked.includes('first_voyage'));
  assert.ok(unlocked.includes('poly_region'));
  assert.ok(unlocked.includes('streak_10'));
  assert.ok(unlocked.includes('perfect_round'));
  assert.ok(unlocked.includes('countries_25'));
  assert.ok(unlocked.includes('world_student'));
});

test('formatRegionsLabel formats 1, 2, multi, and world selections cleanly', () => {
  assert.equal(formatRegionsLabel([]), 'All the World');
  assert.equal(formatRegionsLabel(['Europe']), 'Europe');
  assert.equal(formatRegionsLabel(['Europe', 'Asia']), 'Europe + Asia');
  assert.equal(formatRegionsLabel(['Africa', 'Asia', 'Europe']), '3 Continents');
});
