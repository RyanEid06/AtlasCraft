import { useRef, type TouchEvent } from 'react';

interface UseSwipeOptions {
  onSwipeLeft?: () => void;
  onSwipeRight?: () => void;
  threshold?: number;
  disabled?: boolean;
}

export function useSwipeNavigation({
  onSwipeLeft,
  onSwipeRight,
  threshold = 68,
  disabled = false,
}: UseSwipeOptions) {
  const startRef = useRef<{ x: number; y: number; ignore: boolean } | null>(null);

  const onTouchStart = (e: TouchEvent<HTMLElement>) => {
    if (disabled || e.touches.length !== 1) return;
    const target = e.target as HTMLElement | null;
    // Never hijack drags inside interactive map surface or inputs/range sliders
    const ignore = Boolean(
      target?.closest('[data-no-tab-swipe="true"]') ||
        target?.closest('input, textarea, select')
    );
    const t = e.touches[0];
    startRef.current = { x: t.clientX, y: t.clientY, ignore };
  };

  const onTouchEnd = (e: TouchEvent<HTMLElement>) => {
    if (disabled || !startRef.current || startRef.current.ignore) {
      startRef.current = null;
      return;
    }
    const t = e.changedTouches[0];
    if (!t) {
      startRef.current = null;
      return;
    }
    const dx = t.clientX - startRef.current.x;
    const dy = t.clientY - startRef.current.y;
    startRef.current = null;

    // Require clear horizontal swipe dominance
    if (Math.abs(dx) >= threshold && Math.abs(dx) > Math.abs(dy) * 1.45) {
      if (dx < 0) onSwipeLeft?.();
      else onSwipeRight?.();
    }
  };

  return { onTouchStart, onTouchEnd };
}
