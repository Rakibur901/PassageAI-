import { BookmarkIcon } from "lucide-react";
import type { Scholarship } from "../../types/scholarship";
import {
  ACADEMIC_LEVEL_LABELS,
  FUNDING_TYPE_COLORS,
  FUNDING_TYPE_LABELS,
} from "../../types/scholarship";

interface Props {
  scholarship: Scholarship;
  onViewDetail: (s: Scholarship) => void;
  onToggleSave: (s: Scholarship) => void;
  selected?: boolean;
  onToggleCompare?: (s: Scholarship) => void;
  loggedIn: boolean;
}

/** Formats deadline string to a human-readable date. */
function formatDeadline(date: string | null): string {
  if (!date) return "Open / No deadline";
  return new Date(date).toLocaleDateString("en-US", {
    year: "numeric",
    month: "long",
    day: "numeric",
  });
}

/** Returns true if the deadline is within the next 60 days. */
function isDeadlineSoon(date: string | null): boolean {
  if (!date) return false;
  const diff = new Date(date).getTime() - Date.now();
  return diff > 0 && diff < 60 * 24 * 60 * 60 * 1000;
}

export default function ScholarshipCard({
  scholarship: s,
  onViewDetail,
  onToggleSave,
  selected = false,
  onToggleCompare,
  loggedIn,
}: Props) {
  const fundingColor =
    s.fundingType ? FUNDING_TYPE_COLORS[s.fundingType] : "bg-slate-100 text-slate-700";
  const soon = isDeadlineSoon(s.deadline);

  return (
    <article
      className={`flex flex-col rounded-2xl border bg-white shadow-sm transition-shadow hover:shadow-md ${
        selected ? "border-indigo-400 ring-2 ring-indigo-200" : "border-slate-200"
      }`}
    >
      {/* Header */}
      <div className="p-5 pb-3 flex-1">
        <div className="flex items-start justify-between gap-2">
          <span className="text-xs font-medium text-slate-500 uppercase tracking-wide">
            {s.countryName}
          </span>
          {/* Save button */}
          {loggedIn && (
            <button
              onClick={(e) => { e.stopPropagation(); onToggleSave(s); }}
              title={s.saved ? "Remove from shortlist" : "Add to shortlist"}
              className={`p-1 rounded-full transition-colors ${
                s.saved
                  ? "text-indigo-600 hover:text-indigo-800"
                  : "text-slate-300 hover:text-indigo-500"
              }`}
            >
              <BookmarkIcon className={`size-5 ${s.saved ? "fill-current" : ""}`} />
            </button>
          )}
        </div>

        <h2 className="mt-1 text-base font-semibold text-slate-900 leading-snug line-clamp-2">
          {s.name}
        </h2>

        {s.provider && (
          <p className="mt-1 text-sm text-slate-500 truncate">{s.provider}</p>
        )}

        {/* Badges */}
        <div className="mt-3 flex flex-wrap gap-2">
          {s.fundingType && (
            <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${fundingColor}`}>
              {FUNDING_TYPE_LABELS[s.fundingType]}
            </span>
          )}
          {s.academicLevel && (
            <span className="rounded-full px-2.5 py-0.5 text-xs font-medium bg-slate-100 text-slate-600">
              {ACADEMIC_LEVEL_LABELS[s.academicLevel]}
            </span>
          )}
          {s.allNationalitiesEligible && (
            <span className="rounded-full px-2.5 py-0.5 text-xs font-medium bg-green-100 text-green-700">
              All nationalities
            </span>
          )}
        </div>

        {/* Amount */}
        {s.amount && (
          <p className="mt-3 text-sm font-medium text-slate-700">
            {s.currencyCode} {s.amount.toLocaleString()}
            <span className="font-normal text-slate-400"> / year</span>
          </p>
        )}
      </div>

      {/* Footer */}
      <div className="px-5 pb-4 pt-2 border-t border-slate-100 mt-auto">
        <p className={`text-xs mb-3 ${soon ? "text-red-600 font-medium" : "text-slate-500"}`}>
          {soon ? "⏰ " : "🗓 "}
          Deadline: {formatDeadline(s.deadline)}
        </p>
        <div className="flex gap-2">
          <button
            onClick={() => onViewDetail(s)}
            className="flex-1 rounded-lg bg-indigo-600 py-2 text-xs font-semibold text-white hover:bg-indigo-700 transition-colors"
          >
            View Details
          </button>
          {onToggleCompare && (
            <button
              onClick={() => onToggleCompare(s)}
              className={`rounded-lg px-3 py-2 text-xs font-semibold transition-colors border ${
                selected
                  ? "bg-indigo-50 border-indigo-300 text-indigo-700 hover:bg-indigo-100"
                  : "border-slate-200 text-slate-600 hover:bg-slate-50"
              }`}
            >
              {selected ? "✓ Compare" : "+ Compare"}
            </button>
          )}
        </div>
      </div>
    </article>
  );
}
