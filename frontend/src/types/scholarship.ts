// ============================================================
// Scholarship domain types — mirrors the Spring DTO exactly
// ============================================================

export type AcademicLevel =
  | "HIGH_SCHOOL"
  | "BACHELOR"
  | "MASTER"
  | "PHD"
  | "POSTDOC"
  | "ANY";

export type FundingType =
  | "FULL"
  | "PARTIAL"
  | "TUITION_ONLY"
  | "STIPEND"
  | "GRANT"
  | "OTHER";

export interface Scholarship {
  id: string;
  countryId: string;
  countryCode: string;
  countryName: string;
  name: string;
  provider: string | null;
  academicLevel: AcademicLevel | null;
  fieldOfStudy: string | null;
  fundingType: FundingType | null;
  amount: number | null;
  currencyCode: string | null;
  deadline: string | null;      // ISO date string "YYYY-MM-DD"
  eligibilityText: string | null;
  officialUrl: string | null;
  allNationalitiesEligible: boolean;
  saved: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface PagedResponse<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
  totalPages: number;
}

export interface ScholarshipFilters {
  country?: string;
  level?: AcademicLevel | "";
  fundingType?: FundingType | "";
  search?: string;
}

// Human-readable label maps
export const ACADEMIC_LEVEL_LABELS: Record<AcademicLevel, string> = {
  HIGH_SCHOOL: "High School",
  BACHELOR:    "Bachelor's",
  MASTER:      "Master's",
  PHD:         "PhD",
  POSTDOC:     "Postdoctoral",
  ANY:         "Any Level",
};

export const FUNDING_TYPE_LABELS: Record<FundingType, string> = {
  FULL:         "Full Scholarship",
  PARTIAL:      "Partial Scholarship",
  TUITION_ONLY: "Tuition Only",
  STIPEND:      "Stipend",
  GRANT:        "Grant",
  OTHER:        "Other",
};

export const FUNDING_TYPE_COLORS: Record<FundingType, string> = {
  FULL:         "bg-emerald-100 text-emerald-800",
  PARTIAL:      "bg-blue-100 text-blue-800",
  TUITION_ONLY: "bg-cyan-100 text-cyan-800",
  STIPEND:      "bg-purple-100 text-purple-800",
  GRANT:        "bg-amber-100 text-amber-800",
  OTHER:        "bg-slate-100 text-slate-700",
};
