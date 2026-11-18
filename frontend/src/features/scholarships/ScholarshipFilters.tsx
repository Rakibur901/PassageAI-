import type { ScholarshipFilters, AcademicLevel, FundingType } from "../../types/scholarship";
import { ACADEMIC_LEVEL_LABELS, FUNDING_TYPE_LABELS } from "../../types/scholarship";
import { Search, X } from "lucide-react";

const ACADEMIC_LEVELS: AcademicLevel[] = ["HIGH_SCHOOL","BACHELOR","MASTER","PHD","POSTDOC","ANY"];
const FUNDING_TYPES: FundingType[]    = ["FULL","PARTIAL","TUITION_ONLY","STIPEND","GRANT","OTHER"];

interface Props {
  filters: ScholarshipFilters;
  onChange: (filters: ScholarshipFilters) => void;
}

export default function ScholarshipFilters({ filters, onChange }: Props) {
  const hasAnyFilter = !!(filters.country || filters.level || filters.fundingType || filters.search);

  function clear() {
    onChange({ country: "", level: "", fundingType: "", search: "" });
  }

  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-center justify-between mb-4">
        <h2 className="text-sm font-semibold text-slate-700">Filter Scholarships</h2>
        {hasAnyFilter && (
          <button
            onClick={clear}
            className="flex items-center gap-1 text-xs text-slate-500 hover:text-red-500 transition-colors"
          >
            <X className="size-3.5" /> Clear all
          </button>
        )}
      </div>

      <div className="space-y-4">
        {/* Search */}
        <div className="relative">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 size-4 text-slate-400" />
          <input
            type="text"
            placeholder="Search by name or provider…"
            value={filters.search ?? ""}
            onChange={(e) => onChange({ ...filters, search: e.target.value })}
            className="w-full rounded-lg border border-slate-200 bg-slate-50 py-2.5 pl-9 pr-3 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
          />
        </div>

        {/* Country */}
        <div>
          <label className="block text-xs font-medium text-slate-600 mb-1.5">Country</label>
          <input
            type="text"
            placeholder="e.g. US, GB, DE…"
            maxLength={2}
            value={filters.country ?? ""}
            onChange={(e) => onChange({ ...filters, country: e.target.value.toUpperCase() })}
            className="w-full rounded-lg border border-slate-200 bg-slate-50 py-2.5 px-3 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
          />
        </div>

        {/* Academic level */}
        <div>
          <label className="block text-xs font-medium text-slate-600 mb-1.5">Academic Level</label>
          <select
            value={filters.level ?? ""}
            onChange={(e) => onChange({ ...filters, level: e.target.value as AcademicLevel | "" })}
            className="w-full rounded-lg border border-slate-200 bg-slate-50 py-2.5 px-3 text-sm text-slate-900 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
          >
            <option value="">All levels</option>
            {ACADEMIC_LEVELS.map((l) => (
              <option key={l} value={l}>{ACADEMIC_LEVEL_LABELS[l]}</option>
            ))}
          </select>
        </div>

        {/* Funding type */}
        <div>
          <label className="block text-xs font-medium text-slate-600 mb-1.5">Funding Type</label>
          <select
            value={filters.fundingType ?? ""}
            onChange={(e) => onChange({ ...filters, fundingType: e.target.value as FundingType | "" })}
            className="w-full rounded-lg border border-slate-200 bg-slate-50 py-2.5 px-3 text-sm text-slate-900 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
          >
            <option value="">All types</option>
            {FUNDING_TYPES.map((f) => (
              <option key={f} value={f}>{FUNDING_TYPE_LABELS[f]}</option>
            ))}
          </select>
        </div>
      </div>
    </div>
  );
}
