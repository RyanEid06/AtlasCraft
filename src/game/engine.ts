import { COUNTRIES, CONTINENTS, type Continent, type Country } from '../data/countries';

export type GameMode = 'countries' | 'capitals' | 'flags';

export type SubMode =
  | 'map_find'
  | 'map_identify'
  | 'choice'
  | 'map_find_capital'
  | 'flag_to_country'
  | 'country_to_flag'
  | 'flag_to_map';

export type RoundLength = 10 | 20 | 'all';

export interface QuizConfig {
  mode: GameMode;
  subMode: SubMode;
  regions: Continent[];
  roundLength: RoundLength;
}

export interface QuizQuestion {
  index: number;
  target: Country;
  /** Options are present for 4-choice submodes; empty for direct map-tap submodes */
  options: Country[];
  interaction: 'map_tap' | 'multiple_choice';
}

export interface ModeDefinition {
  id: GameMode;
  title: string;
  subtitle: string;
  defaultSubMode: SubMode;
  subModes: {
    id: SubMode;
    label: string;
    description: string;
    interaction: 'map_tap' | 'multiple_choice';
  }[];
}

export const MODE_DEFINITIONS: Record<GameMode, ModeDefinition> = {
  countries: {
    id: 'countries',
    title: 'Countries',
    subtitle: 'Find borders on the map or name highlighted nations',
    defaultSubMode: 'map_find',
    subModes: [
      {
        id: 'map_find',
        label: 'Find on Map',
        description: 'See a country name and tap its glowing border on the map',
        interaction: 'map_tap',
      },
      {
        id: 'map_identify',
        label: 'Name Highlight',
        description: 'Spot the highlighted country on the map and pick its name',
        interaction: 'multiple_choice',
      },
    ],
  },
  capitals: {
    id: 'capitals',
    title: 'Capitals',
    subtitle: 'Match capital cities or locate them across continents',
    defaultSubMode: 'choice',
    subModes: [
      {
        id: 'choice',
        label: 'Capital Match',
        description: 'See a country and pick its true capital city',
        interaction: 'multiple_choice',
      },
      {
        id: 'map_find_capital',
        label: 'Locate on Map',
        description: 'Given a capital city, tap its country on the map',
        interaction: 'map_tap',
      },
    ],
  },
  flags: {
    id: 'flags',
    title: 'Flags',
    subtitle: 'Identify national flags by name or pinpoint them on the globe',
    defaultSubMode: 'flag_to_country',
    subModes: [
      {
        id: 'flag_to_country',
        label: 'Flag to Country',
        description: 'Inspect the flag and pick the matching country',
        interaction: 'multiple_choice',
      },
      {
        id: 'country_to_flag',
        label: 'Country to Flag',
        description: 'Read the country name and tap the matching flag',
        interaction: 'multiple_choice',
      },
      {
        id: 'flag_to_map',
        label: 'Flag on Map',
        description: 'See a flag and tap its country on the interactive map',
        interaction: 'map_tap',
      },
    ],
  },
};

export interface AchievementDef {
  id: string;
  title: string;
  description: string;
  category: 'general' | 'countries' | 'capitals' | 'flags' | 'study';
}

export const ACHIEVEMENTS: AchievementDef[] = [
  {
    id: 'first_voyage',
    title: 'First Voyage',
    description: 'Complete your first geography quiz round.',
    category: 'general',
  },
  {
    id: 'poly_region',
    title: 'Cross-Continental',
    description: 'Finish a quiz combining two or more continents.',
    category: 'general',
  },
  {
    id: 'streak_10',
    title: 'Unbroken Compass',
    description: 'Hit a streak of 10 correct answers in a single round.',
    category: 'general',
  },
  {
    id: 'perfect_round',
    title: 'Precision Cartographer',
    description: 'Complete a round of 10+ questions with 100% accuracy.',
    category: 'general',
  },
  {
    id: 'countries_25',
    title: 'Border Pathfinder',
    description: 'Identify 25 unique countries correctly in Countries mode.',
    category: 'countries',
  },
  {
    id: 'capitals_25',
    title: 'Capital Scholar',
    description: 'Identify 25 unique capitals correctly in Capitals mode.',
    category: 'capitals',
  },
  {
    id: 'flags_25',
    title: 'Master Vexillologist',
    description: 'Identify 25 unique flags correctly in Flags mode.',
    category: 'flags',
  },
  {
    id: 'world_student',
    title: 'Field Researcher',
    description: 'Mark 20 countries as learned in Study Mode.',
    category: 'study',
  },
];

export function isMapTapSubMode(subMode: SubMode): boolean {
  return subMode === 'map_find' || subMode === 'map_find_capital' || subMode === 'flag_to_map';
}

export function getPoolForRegions(regions: Continent[]): Country[] {
  const active = regions.length > 0 ? new Set(regions) : new Set(CONTINENTS);
  return COUNTRIES.filter((c) => active.has(c.continent));
}

export function shuffleArray<T>(items: readonly T[], rng: () => number = Math.random): T[] {
  const copy = [...items];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(rng() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

export function buildQuizQuestions(
  config: QuizConfig,
  rng: () => number = Math.random
): QuizQuestion[] {
  const pool = getPoolForRegions(config.regions);
  if (pool.length === 0) return [];

  const shuffledTargets = shuffleArray(pool, rng);
  const targetCount =
    config.roundLength === 'all'
      ? shuffledTargets.length
      : Math.min(config.roundLength, shuffledTargets.length);

  const selectedTargets = shuffledTargets.slice(0, targetCount);
  const interaction = isMapTapSubMode(config.subMode) ? 'map_tap' : 'multiple_choice';

  return selectedTargets.map((target, index) => {
    if (interaction === 'map_tap') {
      return {
        index,
        target,
        options: [],
        interaction,
      };
    }

    // Prefer distractors from same continent first, then global fallback if region has < 4 countries
    const sameRegion = pool.filter((c) => c.iso !== target.iso && c.continent === target.continent);
    const otherPool = pool.filter((c) => c.iso !== target.iso && c.continent !== target.continent);
    const globalFallback = COUNTRIES.filter((c) => c.iso !== target.iso);

    const distractorCandidates = [
      ...shuffleArray(sameRegion, rng),
      ...shuffleArray(otherPool, rng),
      ...shuffleArray(globalFallback, rng),
    ];

    const seen = new Set<string>([target.iso]);
    const distractors: Country[] = [];
    for (const candidate of distractorCandidates) {
      if (!seen.has(candidate.iso)) {
        seen.add(candidate.iso);
        distractors.push(candidate);
        if (distractors.length === 3) break;
      }
    }

    return {
      index,
      target,
      options: shuffleArray([target, ...distractors], rng),
      interaction,
    };
  });
}

export function calculateQuestionPoints(isCorrect: boolean, currentStreak: number, responseMs: number): number {
  if (!isCorrect) return 0;
  const base = 100;
  const streakBonus = Math.min(currentStreak, 10) * 15;
  const speedBonus = responseMs < 2500 ? 35 : responseMs < 5000 ? 15 : 0;
  return base + streakBonus + speedBonus;
}

export interface MasterySnapshot {
  countriesCorrectUnique: number;
  capitalsCorrectUnique: number;
  flagsCorrectUnique: number;
  learnedCount: number;
}

export interface SessionSummaryInput {
  totalQuestions: number;
  correctCount: number;
  streakMax: number;
  regionsCount: number;
}

export function evaluateUnlockedAchievements(
  session: SessionSummaryInput,
  mastery: MasterySnapshot,
  alreadyUnlocked: Set<string>
): string[] {
  const newlyUnlocked: string[] = [];
  const grant = (id: string, condition: boolean) => {
    if (condition && !alreadyUnlocked.has(id)) {
      newlyUnlocked.push(id);
    }
  };

  grant('first_voyage', session.totalQuestions > 0);
  grant('poly_region', session.regionsCount >= 2 && session.totalQuestions > 0);
  grant('streak_10', session.streakMax >= 10);
  grant('perfect_round', session.totalQuestions >= 10 && session.correctCount === session.totalQuestions);
  grant('countries_25', mastery.countriesCorrectUnique >= 25);
  grant('capitals_25', mastery.capitalsCorrectUnique >= 25);
  grant('flags_25', mastery.flagsCorrectUnique >= 25);
  grant('world_student', mastery.learnedCount >= 20);

  return newlyUnlocked;
}

export function formatRegionsLabel(regions: Continent[]): string {
  if (regions.length === 0 || regions.length === CONTINENTS.length) {
    return 'All the World';
  }
  if (regions.length <= 2) {
    return regions.join(' + ');
  }
  return `${regions.length} Continents`;
}
