import { geoGraticule10, geoNaturalEarth1, geoPath } from 'd3-geo';
import type { Feature, FeatureCollection, Geometry } from 'geojson';
import { Compass, Minus, Plus, RotateCcw } from 'lucide-react';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { feature } from 'topojson-client';
import worldTopology from 'world-atlas/countries-110m.json';
import {
  CONTINENT_BOUNDS,
  COUNTRIES,
  COUNTRY_BY_ISO,
  type Continent,
  type Country,
} from '../data/countries';

const MAP_WIDTH = 1000;
const MAP_HEIGHT = 520;

const MICROSTATE_ISOS = new Set([
  '336', '492', '674', '438', '020', '470', '442', '702', '048', '462',
  '678', '690', '174', '480', '132', '028', '052', '212', '308', '659',
  '662', '670', '780', '296', '584', '583', '520', '585', '882', '776',
  '798', '548', '242', '090',
]);

interface CompiledFeature {
  iso: string;
  country: Country | null;
  pathD: string;
  path2d: Path2D | null;
}

const projection = geoNaturalEarth1()
  .scale(178)
  .translate([MAP_WIDTH / 2, MAP_HEIGHT / 2 + 16]);

const pathGen = geoPath(projection);
const graticuleD = pathGen(geoGraticule10()) || '';
const graticulePath2D = typeof Path2D !== 'undefined' ? new Path2D(graticuleD) : null;

const geoFeatures = (
  feature(
    worldTopology as unknown as Parameters<typeof feature>[0],
    worldTopology.objects.countries as unknown as Parameters<typeof feature>[1]
  ) as unknown as FeatureCollection<Geometry>
).features;

const COMPILED_FEATURES: CompiledFeature[] = geoFeatures
  .filter((f) => String(f.id ?? '') !== '010')
  .map((f: Feature<Geometry>) => {
    const rawId = f.id != null ? String(f.id).padStart(3, '0') : '';
    const country = COUNTRY_BY_ISO[rawId] ?? null;
    const d = pathGen(f) || '';
    return {
      iso: rawId,
      country,
      pathD: d,
      path2d: d && typeof Path2D !== 'undefined' ? new Path2D(d) : null,
    };
  })
  .filter((item) => item.pathD.length > 0);

const MICROSTATE_PINS: Array<{ country: Country; x: number; y: number }> = COUNTRIES.filter((c) =>
  MICROSTATE_ISOS.has(c.iso)
)
  .map((c) => {
    const pt = projection([c.lon, c.lat]);
    if (!pt || !Number.isFinite(pt[0]) || !Number.isFinite(pt[1])) return null;
    return { country: c, x: pt[0], y: pt[1] };
  })
  .filter((x): x is { country: Country; x: number; y: number } => x !== null);

export interface WorldMapProps {
  activeRegions?: Continent[];
  onCountrySelect?: (country: Country) => void;
  correctIsos?: string[];
  wrongIsos?: string[];
  highlightedIso?: string | null;
  learnedIsos?: string[];
  showTooltip?: boolean;
  decorative?: boolean;
  interactive?: boolean;
  restrictToActiveRegions?: boolean;
  className?: string;
}

interface TransformState {
  k: number;
  x: number;
  y: number;
}

function clampTransform(t: TransformState): TransformState {
  const k = Math.max(1, Math.min(9, t.k));
  const minX = MAP_WIDTH - MAP_WIDTH * k;
  const minY = MAP_HEIGHT - MAP_HEIGHT * k;
  return {
    k,
    x: Math.min(0, Math.max(minX, t.x)),
    y: Math.min(0, Math.max(minY, t.y)),
  };
}

function getTargetTransformForRegions(regions: Continent[] | undefined): TransformState {
  if (!regions || regions.length === 0 || regions.length >= 6) {
    return { k: 1, x: 0, y: 0 };
  }
  if (regions.length === 1) {
    const b = CONTINENT_BOUNDS[regions[0]];
    const pt = projection(b.center);
    if (!pt) return { k: 1, x: 0, y: 0 };
    const k = b.scale;
    return clampTransform({
      k,
      x: MAP_WIDTH / 2 - pt[0] * k,
      y: MAP_HEIGHT / 2 - pt[1] * k,
    });
  }
  const set = new Set(regions);
  const pts = COUNTRIES.filter((c) => set.has(c.continent))
    .map((c) => projection([c.lon, c.lat]))
    .filter((p): p is [number, number] => Boolean(p));
  if (pts.length === 0) return { k: 1, x: 0, y: 0 };

  let minX = Infinity;
  let maxX = -Infinity;
  let minY = Infinity;
  let maxY = -Infinity;
  for (const [px, py] of pts) {
    if (px < minX) minX = px;
    if (px > maxX) maxX = px;
    if (py < minY) minY = py;
    if (py > maxY) maxY = py;
  }
  const spanX = Math.max(120, maxX - minX + 120);
  const spanY = Math.max(90, maxY - minY + 90);
  const k = Math.max(1, Math.min(3.2, Math.min(MAP_WIDTH / spanX, MAP_HEIGHT / spanY) * 0.88));
  const cx = (minX + maxX) / 2;
  const cy = (minY + maxY) / 2;
  return clampTransform({
    k,
    x: MAP_WIDTH / 2 - cx * k,
    y: MAP_HEIGHT / 2 - cy * k,
  });
}

export function WorldMap({
  activeRegions,
  onCountrySelect,
  correctIsos = [],
  wrongIsos = [],
  highlightedIso = null,
  learnedIsos = [],
  showTooltip = false,
  decorative = false,
  interactive = true,
  restrictToActiveRegions = false,
  className = '',
}: WorldMapProps) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const [size, setSize] = useState<{ w: number; h: number }>({ w: 800, h: 420 });
  const [isDark, setIsDark] = useState(() =>
    typeof document !== 'undefined' && document.documentElement.classList.contains('dark')
  );
  const [transform, setTransform] = useState<TransformState>(() =>
    decorative ? { k: 1.2, x: -80, y: -40 } : getTargetTransformForRegions(activeRegions)
  );
  const [hoveredIso, setHoveredIso] = useState<string | null>(null);
  const [isDragging, setIsDragging] = useState(false);

  const pointersRef = useRef<Map<number, { x: number; y: number }>>(new Map());
  const dragStateRef = useRef<{
    startX: number;
    startY: number;
    startTx: number;
    startTy: number;
    moved: boolean;
    pinchDist: number | null;
    pinchStartK: number;
    pinchMidMap: [number, number] | null;
  }>({
    startX: 0,
    startY: 0,
    startTx: 0,
    startTy: 0,
    moved: false,
    pinchDist: null,
    pinchStartK: 1,
    pinchMidMap: null,
  });

  // Track dark mode class changes dynamically
  useEffect(() => {
    if (typeof MutationObserver === 'undefined') return;
    const obs = new MutationObserver(() => {
      setIsDark(document.documentElement.classList.contains('dark'));
    });
    obs.observe(document.documentElement, { attributes: true, attributeFilter: ['class'] });
    return () => obs.disconnect();
  }, []);

  // Track container dimensions via ResizeObserver
  useEffect(() => {
    const el = containerRef.current;
    if (!el) return;
    const updateSize = () => {
      const r = el.getBoundingClientRect();
      if (r.width > 0 && r.height > 0) {
        setSize({ w: Math.round(r.width), h: Math.round(r.height) });
      }
    };
    updateSize();
    if (typeof ResizeObserver === 'undefined') return;
    const ro = new ResizeObserver(updateSize);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  const regionKey = activeRegions ? [...activeRegions].sort().join(',') : 'all';
  useEffect(() => {
    if (decorative) return;
    setTransform(getTargetTransformForRegions(activeRegions));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [regionKey, decorative]);

  useEffect(() => {
    if (!decorative) return;
    setTransform({ k: 1.18, x: -70, y: -35 });
  }, [decorative]);

  const correctSet = useMemo(() => new Set(correctIsos), [correctIsos]);
  const wrongSet = useMemo(() => new Set(wrongIsos), [wrongIsos]);
  const learnedSet = useMemo(() => new Set(learnedIsos), [learnedIsos]);
  const activeRegionSet = useMemo(
    () => (activeRegions && activeRegions.length > 0 ? new Set(activeRegions) : null),
    [activeRegions]
  );

  // Compute uniform fit geometry inside container
  const fitMetrics = useMemo(() => {
    const fitScale = Math.min(size.w / MAP_WIDTH, size.h / MAP_HEIGHT) || 1;
    const offsetX = (size.w - MAP_WIDTH * fitScale) / 2;
    const offsetY = (size.h - MAP_HEIGHT * fitScale) / 2;
    return { fitScale, offsetX, offsetY };
  }, [size.h, size.w]);

  const clientToViewportSvg = useCallback(
    (clientX: number, clientY: number): [number, number] => {
      const canvas = canvasRef.current;
      if (!canvas) return [MAP_WIDTH / 2, MAP_HEIGHT / 2];
      const rect = canvas.getBoundingClientRect();
      const lx = clientX - rect.left;
      const ly = clientY - rect.top;
      return [
        (lx - fitMetrics.offsetX) / fitMetrics.fitScale,
        (ly - fitMetrics.offsetY) / fitMetrics.fitScale,
      ];
    },
    [fitMetrics.fitScale, fitMetrics.offsetX, fitMetrics.offsetY]
  );

  const hitTestCountry = useCallback(
    (clientX: number, clientY: number): Country | null => {
      const canvas = canvasRef.current;
      if (!canvas) return null;
      const ctx = canvas.getContext('2d');
      if (!ctx) return null;

      const [svgX, svgY] = clientToViewportSvg(clientX, clientY);
      const mapX = (svgX - transform.x) / transform.k;
      const mapY = (svgY - transform.y) / transform.k;

      // 1. Check microstate pins first with generous touch hit radius (~13px screen)
      const hitDistMap = 13 / (fitMetrics.fitScale * transform.k);
      let closestPin: { country: Country; dist: number } | null = null;
      for (const pin of MICROSTATE_PINS) {
        if (activeRegionSet && !activeRegionSet.has(pin.country.continent)) continue;
        const d = Math.hypot(mapX - pin.x, mapY - pin.y);
        if (d <= hitDistMap && (!closestPin || d < closestPin.dist)) {
          closestPin = { country: pin.country, dist: d };
        }
      }
      if (closestPin) return closestPin.country;

      // 2. Vector Path2D hit-test in untransformed map coordinates
      ctx.save();
      ctx.setTransform(1, 0, 0, 1, 0, 0);
      for (let i = COMPILED_FEATURES.length - 1; i >= 0; i--) {
        const feat = COMPILED_FEATURES[i];
        if (!feat.country || !feat.path2d) continue;
        if (
          restrictToActiveRegions &&
          activeRegionSet &&
          !activeRegionSet.has(feat.country.continent)
        ) {
          continue;
        }
        if (ctx.isPointInPath(feat.path2d, mapX, mapY)) {
          ctx.restore();
          return feat.country;
        }
      }
      ctx.restore();
      return null;
    },
    [
      activeRegionSet,
      clientToViewportSvg,
      fitMetrics.fitScale,
      restrictToActiveRegions,
      transform.k,
      transform.x,
      transform.y,
    ]
  );

  // Crisp HiDPI Canvas Render
  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const dpr = Math.min(typeof window !== 'undefined' ? window.devicePixelRatio || 1 : 1, 2);
    const targetW = Math.max(1, Math.round(size.w * dpr));
    const targetH = Math.max(1, Math.round(size.h * dpr));
    if (canvas.width !== targetW || canvas.height !== targetH) {
      canvas.width = targetW;
      canvas.height = targetH;
    }

    ctx.save();
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

    // Ocean canvas
    ctx.fillStyle = isDark ? '#091826' : '#d8ecf5';
    ctx.fillRect(0, 0, size.w, size.h);

    // Map viewport transform
    ctx.translate(fitMetrics.offsetX, fitMetrics.offsetY);
    ctx.scale(fitMetrics.fitScale, fitMetrics.fitScale);
    ctx.translate(transform.x, transform.y);
    ctx.scale(transform.k, transform.k);

    const invStroke = 1 / Math.sqrt(transform.k);

    // Graticule grid
    if (graticulePath2D) {
      ctx.strokeStyle = isDark ? 'rgba(125, 211, 252, 0.10)' : 'rgba(12, 74, 110, 0.10)';
      ctx.lineWidth = 0.55 * invStroke;
      ctx.stroke(graticulePath2D);
    }

    const baseActiveFill = isDark ? '#1d3242' : '#f4f1e6';
    const baseMutedFill = isDark ? '#12202d' : '#e3e8ec';
    const baseActiveStroke = isDark ? 'rgba(100, 116, 139, 0.72)' : 'rgba(100, 116, 139, 0.65)';
    const baseMutedStroke = isDark ? 'rgba(51, 65, 85, 0.45)' : 'rgba(148, 163, 184, 0.45)';

    // Base country pass
    const overlayQueue: Array<{ feat: CompiledFeature; kind: 'hover' | 'highlight' | 'wrong' | 'correct' }> = [];

    for (const feat of COMPILED_FEATURES) {
      if (!feat.path2d) continue;
      const c = feat.country;
      const inActive = !activeRegionSet || (c ? activeRegionSet.has(c.continent) : false);
      const isCorrect = c ? correctSet.has(c.iso) : false;
      const isWrong = c ? wrongSet.has(c.iso) : false;
      const isHighlighted = c ? highlightedIso === c.iso : false;
      const isHovered = c && interactive && hoveredIso === c.iso;
      const isLearned = c ? learnedSet.has(c.iso) : false;

      ctx.fillStyle = inActive
        ? isLearned
          ? isDark
            ? '#134e4a'
            : '#99f6e4'
          : baseActiveFill
        : baseMutedFill;
      ctx.strokeStyle = inActive
        ? isLearned
          ? isDark
            ? '#2dd4bf'
            : '#0d9488'
          : baseActiveStroke
        : baseMutedStroke;
      ctx.lineWidth = 0.65 * invStroke;
      ctx.lineJoin = 'round';
      ctx.fill(feat.path2d);
      ctx.stroke(feat.path2d);

      if (isCorrect) overlayQueue.push({ feat, kind: 'correct' });
      else if (isWrong) overlayQueue.push({ feat, kind: 'wrong' });
      else if (isHighlighted) overlayQueue.push({ feat, kind: 'highlight' });
      else if (isHovered) overlayQueue.push({ feat, kind: 'hover' });
    }

    // Glowing outline & state fill pass (drawn on top so borders glow cleanly)
    for (const { feat, kind } of overlayQueue) {
      if (!feat.path2d) continue;
      let fill = '#14b8a6';
      let stroke = '#ccfbf1';
      let glow = 'rgba(20, 184, 166, 0.55)';
      if (kind === 'correct') {
        fill = '#10b981';
        stroke = '#ecfdf5';
        glow = 'rgba(16, 185, 129, 0.65)';
      } else if (kind === 'wrong') {
        fill = '#ef4444';
        stroke = '#fef2f2';
        glow = 'rgba(239, 68, 68, 0.65)';
      } else if (kind === 'highlight') {
        fill = '#f59e0b';
        stroke = '#fef3c7';
        glow = 'rgba(245, 158, 11, 0.65)';
      } else {
        fill = isDark ? '#0f766e' : '#5eead4';
        stroke = isDark ? '#5eead4' : '#0f766e';
        glow = 'rgba(20, 184, 166, 0.50)';
      }

      // Outer luminous halo stroke
      ctx.strokeStyle = glow;
      ctx.lineWidth = 4.2 * invStroke;
      ctx.lineJoin = 'round';
      ctx.stroke(feat.path2d);

      // Filled state + crisp inner outline
      ctx.fillStyle = fill;
      ctx.fill(feat.path2d);
      ctx.strokeStyle = stroke;
      ctx.lineWidth = 1.45 * invStroke;
      ctx.stroke(feat.path2d);
    }

    // Microstate & Island Pin Targets
    for (const pin of MICROSTATE_PINS) {
      const inActive = !activeRegionSet || activeRegionSet.has(pin.country.continent);
      if (!inActive && !decorative) continue;

      const isCorrect = correctSet.has(pin.country.iso);
      const isWrong = wrongSet.has(pin.country.iso);
      const isHighlighted = highlightedIso === pin.country.iso;
      const isHovered = interactive && hoveredIso === pin.country.iso;
      const isLearned = learnedSet.has(pin.country.iso);

      const r =
        (isHovered || isHighlighted || isCorrect || isWrong ? 4.2 : 2.1) /
        Math.pow(transform.k, 0.72);

      let fill = isLearned ? '#0d9488' : isDark ? '#94a3b8' : '#334155';
      let glowColor: string | null = null;
      if (isHovered) {
        fill = '#14b8a6';
        glowColor = 'rgba(20, 184, 166, 0.45)';
      }
      if (isHighlighted) {
        fill = '#f59e0b';
        glowColor = 'rgba(245, 158, 11, 0.45)';
      }
      if (isWrong) {
        fill = '#ef4444';
        glowColor = 'rgba(239, 68, 68, 0.45)';
      }
      if (isCorrect) {
        fill = '#10b981';
        glowColor = 'rgba(16, 185, 129, 0.45)';
      }

      if (glowColor) {
        ctx.beginPath();
        ctx.arc(pin.x, pin.y, r * 1.9, 0, Math.PI * 2);
        ctx.fillStyle = glowColor;
        ctx.fill();
      }

      ctx.beginPath();
      ctx.arc(pin.x, pin.y, r, 0, Math.PI * 2);
      ctx.fillStyle = fill;
      ctx.fill();
      ctx.strokeStyle = '#ffffff';
      ctx.lineWidth = 0.9 / Math.pow(transform.k, 0.72);
      ctx.stroke();
    }

    ctx.restore();
  }, [
    activeRegionSet,
    correctSet,
    decorative,
    fitMetrics.fitScale,
    fitMetrics.offsetX,
    fitMetrics.offsetY,
    highlightedIso,
    hoveredIso,
    interactive,
    isDark,
    learnedSet,
    size.h,
    size.w,
    transform.k,
    transform.x,
    transform.y,
    wrongSet,
  ]);

  const zoomAtPoint = useCallback((factor: number, svgX: number, svgY: number) => {
    setTransform((prev) => {
      const nextK = Math.max(1, Math.min(9, prev.k * factor));
      const worldX = (svgX - prev.x) / prev.k;
      const worldY = (svgY - prev.y) / prev.k;
      return clampTransform({
        k: nextK,
        x: svgX - worldX * nextK,
        y: svgY - worldY * nextK,
      });
    });
  }, []);

  const handlePointerDown = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!interactive) return;
    pointersRef.current.set(e.pointerId, { x: e.clientX, y: e.clientY });
    (e.currentTarget as Element).setPointerCapture?.(e.pointerId);

    if (pointersRef.current.size === 1) {
      dragStateRef.current = {
        startX: e.clientX,
        startY: e.clientY,
        startTx: transform.x,
        startTy: transform.y,
        moved: false,
        pinchDist: null,
        pinchStartK: transform.k,
        pinchMidMap: null,
      };
      // Glow country immediately on touch press
      const touched = hitTestCountry(e.clientX, e.clientY);
      setHoveredIso(touched?.iso ?? null);
    } else if (pointersRef.current.size === 2) {
      const pts = Array.from(pointersRef.current.values());
      const dist = Math.hypot(pts[1].x - pts[0].x, pts[1].y - pts[0].y);
      const midClient: [number, number] = [(pts[0].x + pts[1].x) / 2, (pts[0].y + pts[1].y) / 2];
      dragStateRef.current.pinchDist = dist;
      dragStateRef.current.pinchStartK = transform.k;
      dragStateRef.current.pinchMidMap = clientToViewportSvg(midClient[0], midClient[1]);
      dragStateRef.current.moved = true;
    }
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!interactive) return;
    if (pointersRef.current.has(e.pointerId)) {
      pointersRef.current.set(e.pointerId, { x: e.clientX, y: e.clientY });
    }

    if (pointersRef.current.size === 2 && dragStateRef.current.pinchDist) {
      const pts = Array.from(pointersRef.current.values());
      const dist = Math.hypot(pts[1].x - pts[0].x, pts[1].y - pts[0].y);
      const ratio = dist / Math.max(10, dragStateRef.current.pinchDist);
      const mid = dragStateRef.current.pinchMidMap ?? [MAP_WIDTH / 2, MAP_HEIGHT / 2];
      setTransform((prev) => {
        const nextK = Math.max(1, Math.min(9, dragStateRef.current.pinchStartK * ratio));
        const worldX = (mid[0] - prev.x) / prev.k;
        const worldY = (mid[1] - prev.y) / prev.k;
        return clampTransform({
          k: nextK,
          x: mid[0] - worldX * nextK,
          y: mid[1] - worldY * nextK,
        });
      });
      return;
    }

    if (pointersRef.current.size === 1) {
      const dx = e.clientX - dragStateRef.current.startX;
      const dy = e.clientY - dragStateRef.current.startY;
      if (Math.hypot(dx, dy) > 6) {
        dragStateRef.current.moved = true;
        setIsDragging(true);
      }
      if (dragStateRef.current.moved) {
        setTransform((prev) =>
          clampTransform({
            k: prev.k,
            x: dragStateRef.current.startTx + dx / fitMetrics.fitScale,
            y: dragStateRef.current.startTy + dy / fitMetrics.fitScale,
          })
        );
      }
      return;
    }

    // Hover feedback when not dragging
    const over = hitTestCountry(e.clientX, e.clientY);
    setHoveredIso((prev) => (prev === (over?.iso ?? null) ? prev : over?.iso ?? null));
  };

  const handlePointerUp = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!interactive) return;
    const wasSingleTap = pointersRef.current.size === 1 && !dragStateRef.current.moved;
    pointersRef.current.delete(e.pointerId);
    if (pointersRef.current.size === 0) {
      setIsDragging(false);
      if (wasSingleTap) {
        const picked = hitTestCountry(e.clientX, e.clientY);
        if (picked) {
          setHoveredIso(picked.iso);
          onCountrySelect?.(picked);
        }
      }
    }
  };

  const handlePointerCancel = (e: React.PointerEvent<HTMLCanvasElement>) => {
    pointersRef.current.delete(e.pointerId);
    if (pointersRef.current.size === 0) {
      setIsDragging(false);
    }
  };

  const handleWheel = (e: React.WheelEvent<HTMLCanvasElement>) => {
    if (!interactive) return;
    e.preventDefault();
    const [sx, sy] = clientToViewportSvg(e.clientX, e.clientY);
    const factor = e.deltaY < 0 ? 1.22 : 0.82;
    zoomAtPoint(factor, sx, sy);
  };

  const hoveredCountry = hoveredIso ? COUNTRY_BY_ISO[hoveredIso] : null;

  return (
    <div
      ref={containerRef}
      data-testid="world-map-container"
      data-no-tab-swipe="true"
      className={`relative w-full h-full overflow-hidden select-none bg-[#d8ecf5] dark:bg-[#091826] ${className}`}
    >
      <canvas
        ref={canvasRef}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerCancel}
        onPointerLeave={() => {
          if (pointersRef.current.size === 0) setHoveredIso(null);
        }}
        onWheel={handleWheel}
        role="img"
        aria-label="Interactive world geography map"
        className={`block w-full h-full map-touch-surface ${
          interactive
            ? isDragging
              ? 'cursor-grabbing'
              : hoveredCountry
              ? 'cursor-pointer'
              : 'cursor-grab'
            : 'pointer-events-none'
        }`}
      />

      {showTooltip && hoveredCountry && !isDragging && (
        <div className="pointer-events-none absolute top-3 left-3 z-10 rounded-xl bg-slate-900/90 dark:bg-slate-800/95 text-white px-3 py-1.5 text-xs font-semibold shadow-md">
          {hoveredCountry.name} · {hoveredCountry.continent}
        </div>
      )}

      {interactive && (
        <div className="absolute bottom-3 right-3 z-10 flex flex-col gap-1.5">
          <button
            type="button"
            onClick={() => zoomAtPoint(1.45, MAP_WIDTH / 2, MAP_HEIGHT / 2)}
            aria-label="Zoom in map"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl bg-white/95 dark:bg-slate-900/95 text-slate-800 dark:text-slate-100 border border-slate-200 dark:border-slate-700 shadow-sm hover:bg-slate-100 dark:hover:bg-slate-800 active:scale-95 transition cursor-pointer"
          >
            <Plus className="w-5 h-5" />
          </button>
          <button
            type="button"
            onClick={() => zoomAtPoint(0.68, MAP_WIDTH / 2, MAP_HEIGHT / 2)}
            aria-label="Zoom out map"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl bg-white/95 dark:bg-slate-900/95 text-slate-800 dark:text-slate-100 border border-slate-200 dark:border-slate-700 shadow-sm hover:bg-slate-100 dark:hover:bg-slate-800 active:scale-95 transition cursor-pointer"
          >
            <Minus className="w-5 h-5" />
          </button>
          <button
            type="button"
            onClick={() => setTransform(getTargetTransformForRegions(activeRegions))}
            aria-label="Reset map view to selected region"
            className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl bg-white/95 dark:bg-slate-900/95 text-slate-800 dark:text-slate-100 border border-slate-200 dark:border-slate-700 shadow-sm hover:bg-slate-100 dark:hover:bg-slate-800 active:scale-95 transition cursor-pointer"
          >
            {activeRegions && activeRegions.length > 0 && activeRegions.length < 6 ? (
              <Compass className="w-5 h-5" />
            ) : (
              <RotateCcw className="w-4 h-4" />
            )}
          </button>
        </div>
      )}
    </div>
  );
}
