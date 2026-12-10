/**
 * Server copy of the app's deterministic rules (core/domain). Kept tiny and dependency-free so it
 * can be unit-tested; if you change a number in the Kotlin domain module, change it here too.
 */

export const DIFFICULTY_XP: Record<string, number> = { EASY: 10, MEDIUM: 15, HARD: 20 };
export const PERFECT_DAY_XP = 25;
export const JOURNAL_XP = 15;
export const MILESTONES = [3, 7, 14, 30, 60, 100, 365];
export const MILESTONE_XP: Record<number, number> = { 3: 30, 7: 70, 14: 120, 30: 250, 60: 400, 100: 600, 365: 1500 };

export const LEVELS: Array<[string, number]> = [
  ['Beginner', 0], ['Explorer', 200], ['Consistent', 600], ['Disciplined', 1500], ['Achiever', 3500], ['Master', 7500],
];

export function levelFor(xp: number): string {
  let name = LEVELS[0][0];
  for (const [n, min] of LEVELS) if (xp >= min) name = n;
  return name;
}

/** Challenge XP by difficulty; catalog ids map to difficulty in CHALLENGE_DIFFICULTY. */
export const CHALLENGE_XP: Record<string, number> = { EASY: 20, MEDIUM: 30, HARD: 45 };
export const CHALLENGE_DIFFICULTY: Record<string, string> = {
  pushups_20: 'MEDIUM', walk_10: 'EASY', stairs: 'EASY', plank_60: 'MEDIUM', stretch_10: 'EASY', squats_30: 'MEDIUM',
  meditate_5: 'EASY', worry_list: 'EASY', box_breathing: 'EASY', no_complain: 'HARD', body_scan: 'EASY', savor: 'MEDIUM',
  words_5: 'EASY', read_5_pages: 'EASY', teach_back: 'MEDIUM', tutorial: 'MEDIUM', question_day: 'EASY', podcast_notes: 'MEDIUM',
  mit: 'HARD', inbox_zero: 'MEDIUM', pomodoro_2: 'MEDIUM', two_minute: 'EASY', plan_tomorrow: 'EASY', desk_reset: 'EASY',
  screen_30: 'MEDIUM', extra_water: 'EASY', early_bed: 'MEDIUM', cook_home: 'MEDIUM', no_spend: 'HARD', declutter_5: 'EASY',
  compliment: 'EASY', reach_out: 'EASY', thank_you: 'EASY', listen_fully: 'MEDIUM', help_someone: 'EASY', family_call: 'EASY',
  // Festival and exam-week themed challenges (core/domain ThemedChallenges.kt) are all EASY.
};

/** Themed challenge ids start with these prefixes and are always EASY. */
export const THEMED_CHALLENGE_PREFIXES = ['fest_', 'exam_'];

export function challengeXp(id: string): number {
  if (THEMED_CHALLENGE_PREFIXES.some((p) => id.startsWith(p))) return CHALLENGE_XP.EASY;
  return CHALLENGE_XP[CHALLENGE_DIFFICULTY[id] ?? 'EASY'];
}

export interface DayRecord { date: string; total: number; completed: number; challenge: boolean }

/**
 * Overall streak with the same rest-day and "today never breaks" rules as the app. A day that
 * falls short but is in [shielded] (accepted streak-shield days) is skipped like a rest day.
 */
export function overallStreak(days: DayRecord[], commitment: number, today: string, shielded: Set<string> = new Set()): { current: number; longest: number } {
  const byDate = new Map(days.map((d) => [d.date, d]));
  const sorted = [...days].map((d) => d.date).sort();
  if (sorted.length === 0) return { current: 0, longest: 0 };
  const outcome = (date: string): 'S' | 'M' | 'R' => {
    const d = byDate.get(date);
    const total = d?.total ?? 0;
    const improvements = (d?.completed ?? 0) + (d?.challenge ? 1 : 0);
    if (total === 0 && improvements === 0) return 'R';
    const target = Math.min(Math.max(commitment, 1), Math.max(total, 1));
    if (improvements >= target) return 'S';
    return shielded.has(date) ? 'R' : 'M';
  };
  const addDays = (iso: string, n: number) => {
    const t = new Date(iso + 'T00:00:00Z'); t.setUTCDate(t.getUTCDate() + n); return t.toISOString().slice(0, 10);
  };
  let longest = 0, run = 0;
  for (let d = sorted[0]; d <= today; d = addDays(d, 1)) {
    const o = outcome(d);
    if (o === 'S') { run++; longest = Math.max(longest, run); } else if (o === 'M' && d !== today) run = 0;
  }
  let current = 0;
  for (let d = today; d >= sorted[0]; d = addDays(d, -1)) {
    const o = outcome(d);
    if (o === 'S') current++; else if (o === 'M' && d !== today) break;
  }
  return { current, longest: Math.max(longest, current) };
}

export interface Stats {
  totalCompletions: number; longestStreak: number; earlyCompletions: number;
  byCategory: Record<string, number>; journalEntries: number; challengesCompleted: number; perfectDays: number;
}

export const ACHIEVEMENTS: Array<{ id: string; title: string; xp: number; unlocked: (s: Stats) => boolean }> = [
  { id: 'first_step', title: 'First Step', xp: 20, unlocked: (s) => s.totalCompletions >= 1 },
  { id: 'streak_3', title: 'Warming Up', xp: 30, unlocked: (s) => s.longestStreak >= 3 },
  { id: 'streak_7', title: '7-Day Warrior', xp: 70, unlocked: (s) => s.longestStreak >= 7 },
  { id: 'streak_30', title: 'Month Strong', xp: 250, unlocked: (s) => s.longestStreak >= 30 },
  { id: 'streak_100', title: '100-Day Legend', xp: 600, unlocked: (s) => s.longestStreak >= 100 },
  { id: 'early_bird', title: 'Early Bird', xp: 50, unlocked: (s) => s.earlyCompletions >= 5 },
  { id: 'reading_champion', title: 'Reading Champion', xp: 120, unlocked: (s) => (s.byCategory.LEARNING ?? 0) >= 30 },
  { id: 'fitness_hero', title: 'Fitness Hero', xp: 120, unlocked: (s) => (s.byCategory.FITNESS ?? 0) >= 30 },
  { id: 'calm_mind', title: 'Calm Mind', xp: 120, unlocked: (s) => (s.byCategory.MINDFULNESS ?? 0) >= 30 },
  { id: 'centurion', title: 'Centurion', xp: 200, unlocked: (s) => s.totalCompletions >= 100 },
  { id: 'reflective', title: 'Reflective', xp: 60, unlocked: (s) => s.journalEntries >= 7 },
  { id: 'challenger', title: 'Challenger', xp: 100, unlocked: (s) => s.challengesCompleted >= 10 },
  { id: 'perfect_week', title: 'Perfect Seven', xp: 100, unlocked: (s) => s.perfectDays >= 7 },
];

export function friendshipId(a: string, b: string): string {
  return a < b ? `${a}_${b}` : `${b}_${a}`;
}

/** Local date (yyyy-MM-dd) of "now" in an IANA zone. */
export function localToday(zone: string, now = new Date()): string {
  try {
    return new Intl.DateTimeFormat('en-CA', { timeZone: zone, year: 'numeric', month: '2-digit', day: '2-digit' }).format(now);
  } catch {
    return now.toISOString().slice(0, 10);
  }
}

export function mondayOf(iso: string): string {
  const t = new Date(iso + 'T00:00:00Z');
  const dow = (t.getUTCDay() + 6) % 7; // Monday = 0
  t.setUTCDate(t.getUTCDate() - dow);
  return t.toISOString().slice(0, 10);
}

// ------------------------------------------------------------------ streak shields
// Same allowance as core/domain ShieldPolicy.kt. Change both together.

export const SHIELD_MONTHLY_GRANT = 4;
export const SHIELD_BANK_CAP = 14;
export const SHIELD_MAX_DAYS = 14;
export const SHIELD_MAX_BACKDATE_DAYS = 1;
export const SHIELD_MAX_LEAD_DAYS = 180;

export interface ShieldRecord { id: string; name: string; start: string; end: string; createdOn: string; deleted?: boolean }

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/;

function addDaysIso(iso: string, n: number): string {
  const t = new Date(iso + 'T00:00:00Z'); t.setUTCDate(t.getUTCDate() + n); return t.toISOString().slice(0, 10);
}

function nextMonth(ym: string): string {
  const [y, m] = ym.split('-').map(Number);
  return m === 12 ? `${y + 1}-01` : `${y}-${String(m + 1).padStart(2, '0')}`;
}

export function shieldDates(s: ShieldRecord): string[] {
  const out: string[] = [];
  for (let d = s.start; d <= s.end && out.length <= 400; d = addDaysIso(d, 1)) out.push(d);
  return out;
}

/** Bank balance at the end of each month (yyyy-MM), like ShieldPolicy.balances. */
export function shieldBalances(shields: ShieldRecord[], since: string, through: string): Map<string, number> {
  const used = new Map<string, number>();
  for (const s of shields) for (const d of shieldDates(s)) used.set(d.slice(0, 7), (used.get(d.slice(0, 7)) ?? 0) + 1);
  const months = [...used.keys(), since, through].sort();
  const out = new Map<string, number>();
  let bank = 0;
  for (let m = months[0]; m <= months[months.length - 1]; m = nextMonth(m)) {
    bank = Math.min(SHIELD_BANK_CAP, bank + SHIELD_MONTHLY_GRANT) - (used.get(m) ?? 0);
    out.set(m, bank);
  }
  return out;
}

function shieldOk(c: ShieldRecord, accepted: ShieldRecord[], since: string): boolean {
  if (!c.name || c.name.trim().length === 0) return false;
  if (![c.start, c.end, c.createdOn].every((d) => ISO_DATE.test(d))) return false;
  if (c.end < c.start) return false;
  if (daysBetweenIso(c.start, c.end) + 1 > SHIELD_MAX_DAYS) return false;
  if (c.start < addDaysIso(c.createdOn, -SHIELD_MAX_BACKDATE_DAYS)) return false;
  if (c.start > addDaysIso(c.createdOn, SHIELD_MAX_LEAD_DAYS)) return false;
  if (accepted.some((a) => !(c.end < a.start || a.end < c.start))) return false;
  return [...shieldBalances([...accepted, c], since, c.createdOn.slice(0, 7)).values()].every((b) => b >= 0);
}

function daysBetweenIso(a: string, b: string): number {
  return Math.round((Date.parse(b + 'T00:00:00Z') - Date.parse(a + 'T00:00:00Z')) / 86400000);
}

/** Shields that pass the allowance, replayed in creation order (ShieldPolicy.accepted). */
export function acceptedShields(shields: ShieldRecord[], since: string): ShieldRecord[] {
  const sorted = shields.filter((s) => !s.deleted).sort((a, b) =>
    a.createdOn < b.createdOn ? -1 : a.createdOn > b.createdOn ? 1 : a.start < b.start ? -1 : a.start > b.start ? 1 : a.id < b.id ? -1 : a.id > b.id ? 1 : 0);
  const ok: ShieldRecord[] = [];
  for (const s of sorted) if (shieldOk(s, ok, since)) ok.push(s);
  return ok;
}

/** Every date covered by an accepted shield. */
export function shieldedDateSet(shields: ShieldRecord[], since: string): Set<string> {
  return new Set(acceptedShields(shields, since).flatMap(shieldDates));
}

/** Parses users/{uid}.preferences.shields defensively; anything malformed is dropped. */
export function parseShields(raw: unknown): ShieldRecord[] {
  if (!Array.isArray(raw)) return [];
  return raw.slice(0, 500).flatMap((r) => {
    if (typeof r !== 'object' || r === null) return [];
    const o = r as Record<string, unknown>;
    if (typeof o.id !== 'string' || typeof o.start !== 'string' || typeof o.end !== 'string') return [];
    return [{
      id: o.id, name: typeof o.name === 'string' ? o.name : '', start: o.start, end: o.end,
      createdOn: typeof o.createdOn === 'string' ? o.createdOn : o.start, deleted: o.deleted === true,
    }];
  });
}
