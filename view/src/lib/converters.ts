/**
 * Pure client-side academic & test score converters (no network calls).
 */

export type GradeScale = 'GPA_4' | 'GPA_5' | 'PERCENT' | 'GERMAN'

export interface GradeConversionResult {
  gpa4: number
  gpa5: number
  percent: number
  german: number
  ukHonours: string
  note: string
}

function clamp(value: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, value))
}

/**
 * Convert between common international grading scales using the standard
 * Modified Bavarian Formula for German grades: 1 + 3 * (Nmax - Nd) / (Nmax - Nmin).
 */
export function convertGrade(
  scale: GradeScale,
  rawValue: number,
  passPercent = 40,
): GradeConversionResult {
  const safePass = clamp(passPercent, 30, 65)
  let percent = 0

  switch (scale) {
    case 'GPA_4': {
      const g = clamp(rawValue, 0, 4)
      percent = (g / 4) * 100
      break
    }
    case 'GPA_5': {
      const g = clamp(rawValue, 0, 5)
      percent = (g / 5) * 100
      break
    }
    case 'PERCENT': {
      percent = clamp(rawValue, 0, 100)
      break
    }
    case 'GERMAN': {
      const d = clamp(rawValue, 1, 5)
      if (d > 4) {
        percent = Math.max(0, safePass - (d - 4) * 20)
      } else {
        percent = 100 - ((d - 1) / 3) * (100 - safePass)
      }
      break
    }
  }

  const gpa4 = Number(((percent / 100) * 4).toFixed(2))
  const gpa5 = Number(((percent / 100) * 5).toFixed(2))

  // Modified Bavarian Formula (Nmax = 100, Nmin = safePass)
  const rawGerman =
    percent < safePass
      ? 5.0
      : 1 + (3 * (100 - percent)) / Math.max(1, 100 - safePass)
  const german = Number(clamp(rawGerman, 1.0, 5.0).toFixed(2))

  let ukHonours = 'Below Honours'
  if (percent >= 70) ukHonours = 'First-Class Honours (1st)'
  else if (percent >= 60) ukHonours = 'Upper Second-Class (2:1)'
  else if (percent >= 50) ukHonours = 'Lower Second-Class (2:2)'
  else if (percent >= 40) ukHonours = 'Third-Class Honours (3rd)'

  const note =
    german <= 1.5
      ? 'Very good (Sehr gut) — competitive for top scholarships & PhD programs.'
      : german <= 2.5
        ? 'Good (Gut) — meets typical European Master’s admission cutoffs.'
        : german <= 3.5
          ? 'Satisfactory (Befriedigend) — consider highlighting projects and research.'
          : german <= 4.0
            ? 'Sufficient (Ausreichend) — check program-specific minimum GPA rules.'
            : 'Below passing threshold on the German scale.'

  return {
    gpa4,
    gpa5,
    percent: Number(percent.toFixed(1)),
    german,
    ukHonours,
    note,
  }
}

export type EnglishExam = 'IELTS' | 'TOEFL' | 'PTE' | 'DUOLINGO'

export interface EnglishBandRow {
  ielts: number
  toefl: string
  pte: string
  duolingo: string
  cefr: string
  label: string
}

/**
 * Concordance bands aligned with published ETS, Pearson, and Duolingo reference ranges.
 */
export const ENGLISH_CONCORDANCE: ReadonlyArray<EnglishBandRow> = [
  { ielts: 9.0, toefl: '118–120', pte: '89–90', duolingo: '155–160', cefr: 'C2', label: 'Expert' },
  { ielts: 8.5, toefl: '115–117', pte: '86–88', duolingo: '145–150', cefr: 'C2', label: 'Very strong' },
  { ielts: 8.0, toefl: '110–114', pte: '80–85', duolingo: '135–140', cefr: 'C1+', label: 'Strong' },
  { ielts: 7.5, toefl: '102–109', pte: '73–79', duolingo: '130–135', cefr: 'C1', label: 'Competitive (Top schools)' },
  { ielts: 7.0, toefl: '94–101', pte: '66–72', duolingo: '120–125', cefr: 'C1', label: 'Most grad programs' },
  { ielts: 6.5, toefl: '79–93', pte: '59–65', duolingo: '110–115', cefr: 'B2+', label: 'Standard minimum' },
  { ielts: 6.0, toefl: '60–78', pte: '50–58', duolingo: '95–105', cefr: 'B2', label: 'Undergrad / pathway' },
  { ielts: 5.5, toefl: '46–59', pte: '42–49', duolingo: '85–90', cefr: 'B2', label: 'Foundation entry' },
  { ielts: 5.0, toefl: '35–45', pte: '35–41', duolingo: '75–80', cefr: 'B1', label: 'Modest' },
]

function parseRangeMidpoint(range: string): [number, number] {
  const parts = range.split('–').map((p) => Number(p.trim()))
  return [parts[0] ?? 0, parts[1] ?? parts[0] ?? 0]
}

export function matchEnglishBand(
  exam: EnglishExam,
  score: number,
): EnglishBandRow {
  if (exam === 'IELTS') {
    let closest = ENGLISH_CONCORDANCE[0]
    let bestDiff = Number.POSITIVE_INFINITY
    for (const row of ENGLISH_CONCORDANCE) {
      const diff = Math.abs(row.ielts - score)
      if (diff < bestDiff) {
        bestDiff = diff
        closest = row
      }
    }
    return closest
  }

  for (const row of ENGLISH_CONCORDANCE) {
    const raw =
      exam === 'TOEFL' ? row.toefl : exam === 'PTE' ? row.pte : row.duolingo
    const [low, high] = parseRangeMidpoint(raw)
    if (score >= low && score <= high) {
      return row
    }
  }

  // Clamp to highest or lowest band if outside listed table.
  const firstRaw =
    exam === 'TOEFL'
      ? ENGLISH_CONCORDANCE[0].toefl
      : exam === 'PTE'
        ? ENGLISH_CONCORDANCE[0].pte
        : ENGLISH_CONCORDANCE[0].duolingo
  const [, top] = parseRangeMidpoint(firstRaw)
  return score >= top
    ? ENGLISH_CONCORDANCE[0]
    : ENGLISH_CONCORDANCE[ENGLISH_CONCORDANCE.length - 1]
}

export const SUPPORTED_CURRENCIES: ReadonlyArray<{
  code: string
  name: string
}> = [
  { code: 'USD', name: 'US Dollar' },
  { code: 'BDT', name: 'Bangladeshi Taka' },
  { code: 'EUR', name: 'Euro' },
  { code: 'GBP', name: 'British Pound' },
  { code: 'CAD', name: 'Canadian Dollar' },
  { code: 'AUD', name: 'Australian Dollar' },
  { code: 'CHF', name: 'Swiss Franc' },
  { code: 'SEK', name: 'Swedish Krona' },
  { code: 'SGD', name: 'Singapore Dollar' },
  { code: 'JPY', name: 'Japanese Yen' },
  { code: 'KRW', name: 'South Korean Won' },
  { code: 'MYR', name: 'Malaysian Ringgit' },
  { code: 'NZD', name: 'New Zealand Dollar' },
]

/**
 * Fallback reference units per 1 USD (used offline or for currencies outside
 * ECB feed such as BDT). Always labeled clearly in the UI.
 */
export const FALLBACK_USD_RATES: Record<string, number> = {
  USD: 1,
  BDT: 120.0,
  EUR: 0.92,
  GBP: 0.79,
  CAD: 1.38,
  AUD: 1.54,
  CHF: 0.88,
  SEK: 10.65,
  SGD: 1.34,
  JPY: 152.0,
  KRW: 1380.0,
  MYR: 4.45,
  NZD: 1.68,
}
