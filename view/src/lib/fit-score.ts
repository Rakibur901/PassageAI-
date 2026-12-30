import type { ApplicantProfile } from '@/types/applicant'
import type { Scholarship } from '@/types/scholarship'
import type { UniversitySummary } from '@/types/university'

export interface FitResult {
  score: number
  label: string
  tone: 'success' | 'brand' | 'neutral'
  reasons: string[]
}

/**
 * Computes a transparent client-side match badge comparing a logged-in
 * applicant's profile against a university summary. Returns null when the
 * user is signed out or hasn't filled out matching preferences yet.
 */
export function computeUniversityFit(
  profile: ApplicantProfile | null,
  university: UniversitySummary,
): FitResult | null {
  if (!profile) {
    return null
  }
  const hasPrefs =
    Boolean(profile.targetCountry) ||
    Boolean(profile.yearlyBudget) ||
    Boolean(profile.targetField)
  if (!hasPrefs) {
    return null
  }

  let score = 0
  let max = 0
  const reasons: string[] = []

  if (profile.targetCountry) {
    max += 50
    if (
      university.country.toLowerCase() === profile.targetCountry.toLowerCase()
    ) {
      score += 50
      reasons.push('Target country')
    }
  }

  if (university.minTuitionPerYear === 0) {
    max += 30
    score += 30
    reasons.push('Tuition-free option')
  } else if (
    profile.yearlyBudget !== null &&
    profile.budgetCurrency &&
    university.tuitionCurrency &&
    university.minTuitionPerYear !== null &&
    profile.budgetCurrency.toUpperCase() ===
      university.tuitionCurrency.toUpperCase()
  ) {
    max += 30
    if (university.minTuitionPerYear <= profile.yearlyBudget) {
      score += 30
      reasons.push('Within budget')
    } else if (university.minTuitionPerYear <= profile.yearlyBudget * 1.25) {
      score += 18
      reasons.push('Near budget')
    } else {
      score += 5
    }
  }

  if (university.programCount > 0) {
    max += 20
    score += university.programCount >= 2 ? 20 : 12
    if (university.ranking !== null && university.ranking <= 100) {
      reasons.push('Top 100')
    }
  }

  if (max === 0) {
    return null
  }

  const pct = Math.min(99, Math.round((score / max) * 100))
  const tone = pct >= 75 ? 'success' : pct >= 45 ? 'brand' : 'neutral'
  const label = `${pct}% match`
  return { score: pct, label, tone, reasons }
}

/**
 * Computes a transparent client-side match badge comparing a logged-in
 * applicant's profile against a scholarship.
 */
export function computeScholarshipFit(
  profile: ApplicantProfile | null,
  scholarship: Scholarship,
): FitResult | null {
  if (!profile || !scholarship.open) {
    return null
  }
  const hasPrefs =
    Boolean(profile.targetCountry) || Boolean(profile.targetDegreeLevel)
  if (!hasPrefs) {
    return null
  }

  let score = 0
  let max = 0
  const reasons: string[] = []

  if (profile.targetCountry) {
    max += 45
    if (
      scholarship.country.toLowerCase() === profile.targetCountry.toLowerCase()
    ) {
      score += 45
      reasons.push('Target country')
    }
  }

  if (profile.targetDegreeLevel) {
    max += 35
    if (scholarship.degreeLevel === profile.targetDegreeLevel) {
      score += 35
      reasons.push('Matching degree')
    }
  }

  max += 20
  if (scholarship.fundingType === 'FULL') {
    score += 20
    reasons.push('Full funding')
  } else if (scholarship.fundingType === 'STIPEND') {
    score += 15
    reasons.push('Stipend')
  } else {
    score += 10
  }

  const pct = Math.min(99, Math.round((score / max) * 100))
  const tone = pct >= 75 ? 'success' : pct >= 50 ? 'brand' : 'neutral'
  return { score: pct, label: `${pct}% match`, tone, reasons }
}
