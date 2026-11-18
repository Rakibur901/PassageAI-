import { X, ExternalLink, BookmarkIcon, BookmarkXIcon } from "lucide-react";
import type { Scholarship } from "../../types/scholarship";
import {
  ACADEMIC_LEVEL_LABELS,
  FUNDING_TYPE_LABELS,
  FUNDING_TYPE_COLORS,
} from "../../types/scholarship";

interface Props {
  scholarship: Scholarship;
  onClose: () => void;
  onToggleSave: (s: Scholarship) => void;
  loggedIn: boolean;
}

function formatDeadline(date: string | null): string {
  if (!date) return "Open / No fixed deadline";
  return new Date(date).toLocaleDateString("en-US", {
    year: "numeric", month: "long", day: "numeric",
  });
}

function daysUntil(date: string | null): number | null {
  if (!date) return null;
  const diff = new Date(date).getTime() - Date.now();
  return diff > 0 ? Math.ceil(diff / (1000 * 60 * 60 * 24)) : -1;
}

export default function ScholarshipDetailModal({ scholarship: s, onClose, onToggleSave, loggedIn }: Props) {
  const days = daysUntil(s.deadline);
  const fundingColor = s.fundingType ? FUNDING_TYPE_COLORS[s.fundingType] : "bg-slate-100 text-slate-700";

  return (
    // Backdrop
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4 backdrop-blur-sm"
      onClick={(e) => { if (e.target === e.currentTarget) onClose(); }}
    >
      <div className="relative w-full max-w-2xl max-h-[90vh] overflow-y-auto rounded-2xl bg-white shadow-2xl">

        {/* Close button */}
        <button
          onClick={onClose}
          className="absolute top-4 right-4 p-2 rounded-full text-slate-400 hover:text-slate-700 hover:bg-slate-100 transition-colors z-10"
        >
          <X className="size-5" />
        </button>

        {/* Top colour bar */}
        <div className="h-2 rounded-t-2xl bg-gradient-to-r from-indigo-500 to-purple-500" />

        <div className="p-6">
          {/* Country + name */}
          <p className="text-xs font-semibold uppercase tracking-wider text-indigo-600 mb-1">
            {s.countryName}
          </p>
          <h2 className="text-xl font-bold text-slate-900 leading-snug pr-8">
            {s.name}
          </h2>
          {s.provider && (
            <p className="mt-1 text-sm text-slate-500">{s.provider}</p>
          )}

          {/* Badges */}
          <div className="mt-4 flex flex-wrap gap-2">
            {s.fundingType && (
              <span className={`rounded-full px-3 py-1 text-xs font-semibold ${fundingColor}`}>
                {FUNDING_TYPE_LABELS[s.fundingType]}
              </span>
            )}
            {s.academicLevel && (
              <span className="rounded-full px-3 py-1 text-xs font-semibold bg-slate-100 text-slate-700">
                {ACADEMIC_LEVEL_LABELS[s.academicLevel]}
              </span>
            )}
            {s.allNationalitiesEligible ? (
              <span className="rounded-full px-3 py-1 text-xs font-semibold bg-emerald-100 text-emerald-700">
                ✓ All nationalities eligible
              </span>
            ) : (
              <span className="rounded-full px-3 py-1 text-xs font-semibold bg-orange-100 text-orange-700">
                Selected nationalities only
              </span>
            )}
          </div>

          {/* Key facts grid */}
          <div className="mt-5 grid grid-cols-2 gap-4">
            <div className="rounded-xl bg-slate-50 p-4">
              <p className="text-xs text-slate-500 mb-1">Application Deadline</p>
              <p className="text-sm font-semibold text-slate-900">{formatDeadline(s.deadline)}</p>
              {days !== null && days >= 0 && (
                <p className={`text-xs mt-1 ${days < 30 ? "text-red-600 font-medium" : "text-slate-400"}`}>
                  {days < 30 ? `⚠ Only ${days} days left!` : `${days} days remaining`}
                </p>
              )}
              {days !== null && days < 0 && (
                <p className="text-xs mt-1 text-red-500 font-medium">Deadline has passed</p>
              )}
            </div>

            <div className="rounded-xl bg-slate-50 p-4">
              <p className="text-xs text-slate-500 mb-1">Award Amount</p>
              {s.amount ? (
                <p className="text-sm font-semibold text-slate-900">
                  {s.currencyCode} {s.amount.toLocaleString()}
                </p>
              ) : (
                <p className="text-sm text-slate-400 italic">Varies / Not specified</p>
              )}
            </div>

            {s.fieldOfStudy && (
              <div className="rounded-xl bg-slate-50 p-4">
                <p className="text-xs text-slate-500 mb-1">Field of Study</p>
                <p className="text-sm font-semibold text-slate-900">{s.fieldOfStudy}</p>
              </div>
            )}
          </div>

          {/* Eligibility */}
          {s.eligibilityText && (
            <div className="mt-5">
              <h3 className="text-sm font-semibold text-slate-700 mb-2">Eligibility Requirements</h3>
              <p className="text-sm text-slate-600 leading-relaxed bg-blue-50 rounded-xl p-4 border border-blue-100">
                {s.eligibilityText}
              </p>
            </div>
          )}

          {/* Notice */}
          <p className="mt-4 text-xs text-slate-400 italic">
            ⚠ Always verify requirements directly with the awarding organization before applying.
            PassageAI does not guarantee accuracy of scholarship information.
          </p>

          {/* Actions */}
          <div className="mt-6 flex gap-3">
            {s.officialUrl && (
              <a
                href={s.officialUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 transition-colors"
              >
                Official Website
                <ExternalLink className="size-4" />
              </a>
            )}
            {loggedIn && (
              <button
                onClick={() => onToggleSave(s)}
                className={`flex items-center gap-2 rounded-lg px-4 py-2.5 text-sm font-semibold border transition-colors ${
                  s.saved
                    ? "border-indigo-200 bg-indigo-50 text-indigo-700 hover:bg-indigo-100"
                    : "border-slate-200 text-slate-600 hover:bg-slate-50"
                }`}
              >
                {s.saved
                  ? <><BookmarkXIcon className="size-4" /> Unsave</>
                  : <><BookmarkIcon  className="size-4" /> Save to Shortlist</>
                }
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
