import test from 'node:test';
import assert from 'node:assert/strict';
import {
  createPendingAdvance,
  createStopwatch,
  getStopwatchElapsedMs,
  pausePendingAdvance,
  pauseStopwatch,
  resumePendingAdvance,
  resumeStopwatch,
} from './timer';

test('stopwatch excludes single and multiple pause durations from elapsed time', () => {
  let sw = createStopwatch(1000);
  assert.equal(getStopwatchElapsedMs(sw, 2200), 1200);

  // Pause at t=2200 for 5000ms
  sw = pauseStopwatch(sw, 2200);
  assert.equal(getStopwatchElapsedMs(sw, 6000), 1200);

  // Idempotent pause while already paused must not shift pausedAt
  sw = pauseStopwatch(sw, 4000);
  sw = resumeStopwatch(sw, 7200);
  assert.equal(getStopwatchElapsedMs(sw, 8000), 2000);

  // Second pause cycle at t=8000 for 3000ms
  sw = pauseStopwatch(sw, 8000);
  sw = resumeStopwatch(sw, 11000);
  // Idempotent resume when already running
  sw = resumeStopwatch(sw, 11500);
  assert.equal(getStopwatchElapsedMs(sw, 12500), 3500);
});

test('pending auto-advance freezes remaining delay across pause and resume', () => {
  const payload = { step: 2 };
  let pending = createPendingAdvance(950, payload, 1000);

  // Pause 400ms after scheduling -> 550ms should remain
  pending = pausePendingAdvance(pending, 1400)!;
  assert.equal(pending.remainingMs, 550);
  assert.equal(pending.scheduledAt, null);

  // Long pause does not reduce remainingMs further
  pending = pausePendingAdvance(pending, 99999)!;
  assert.equal(pending.remainingMs, 550);

  // Resuming sets a fresh scheduledAt timestamp while preserving remainingMs
  pending = resumePendingAdvance(pending, 20000)!;
  assert.equal(pending.scheduledAt, 20000);
  assert.equal(pending.remainingMs, 550);
});

test('pending auto-advance clamps very short remaining times safely', () => {
  let pending = createPendingAdvance(950, { step: 1 }, 1000);
  pending = pausePendingAdvance(pending, 1940)!;
  assert.equal(pending.remainingMs, 50);
});
