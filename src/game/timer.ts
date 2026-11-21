export interface StopwatchState {
  startedAt: number;
  pausedAt: number | null;
  accumulatedPausedMs: number;
}

export function createStopwatch(now = Date.now()): StopwatchState {
  return {
    startedAt: now,
    pausedAt: null,
    accumulatedPausedMs: 0,
  };
}

export function pauseStopwatch(state: StopwatchState, now = Date.now()): StopwatchState {
  if (state.pausedAt !== null) return state;
  return {
    ...state,
    pausedAt: now,
  };
}

export function resumeStopwatch(state: StopwatchState, now = Date.now()): StopwatchState {
  if (state.pausedAt === null) return state;
  const pausedDuration = Math.max(0, now - state.pausedAt);
  return {
    ...state,
    pausedAt: null,
    accumulatedPausedMs: state.accumulatedPausedMs + pausedDuration,
  };
}

export function getStopwatchElapsedMs(state: StopwatchState, now = Date.now()): number {
  const effectiveEnd = state.pausedAt !== null ? state.pausedAt : now;
  return Math.max(0, effectiveEnd - state.startedAt - state.accumulatedPausedMs);
}

export interface PendingAdvanceState<T> {
  remainingMs: number;
  scheduledAt: number | null;
  payload: T;
}

export function createPendingAdvance<T>(
  delayMs: number,
  payload: T,
  now = Date.now()
): PendingAdvanceState<T> {
  return {
    remainingMs: Math.max(0, delayMs),
    scheduledAt: now,
    payload,
  };
}

export function pausePendingAdvance<T>(
  pending: PendingAdvanceState<T> | null,
  now = Date.now()
): PendingAdvanceState<T> | null {
  if (!pending || pending.scheduledAt === null) return pending;
  const elapsed = Math.max(0, now - pending.scheduledAt);
  return {
    ...pending,
    remainingMs: Math.max(50, pending.remainingMs - elapsed),
    scheduledAt: null,
  };
}

export function resumePendingAdvance<T>(
  pending: PendingAdvanceState<T> | null,
  now = Date.now()
): PendingAdvanceState<T> | null {
  if (!pending || pending.scheduledAt !== null) return pending;
  return {
    ...pending,
    scheduledAt: now,
  };
}
