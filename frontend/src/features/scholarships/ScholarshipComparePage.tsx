import { X, ExternalLink } from "lucide-react";
import type { Scholarship } from "../../types/scholarship";
import {
  ACADEMIC_LEVEL_LABELS,
  FUNDING_TYPE_LABELS,
} from "../../types/scholarship";

interface Props {
  scholarships: Scholarship[];
  onRemove: (id: string) => void;
  onClose: () => void;
}

type Field = { label: string; render: (s: Scholarship) => React.ReactNode };

const FIELDS: Field[] = [
  { label: "Country",        render: (s) => s.countryName },
  { label: "Provider",       render: (s) => s.provider ?? "—" },
  { label: "Academic Level", render: (s) => s.academicLevel ? ACADEMIC_LEVEL_LABELS[s.academicLevel] : "—" },
  { label: "Funding Type",   render: (s) => s.fundingType   ? FUNDING_TYPE_LABELS[s.fundingType]     : "—" },
  {
    label: "Award Amount",
    render: (s) =>
      s.amount ? `${s.currencyCode} ${s.amount.toLocaleString()}` : "Not specified",
  },
  {
    label: "Deadline",
    render: (s) =>
      s.deadline
        ? new Date(s.deadline).toLocaleDateString("en-US", { year: "numeric", month: "short", day: "numeric" })
        : "No fixed deadline",
  },
  {
    label: "All Nationalities",
    render: (s) =>
      s.allNationalitiesEligible ? (
        <span className="text-emerald-600 font-semibold">✓ Yes</span>
      ) : (
        <span className="text-orange-500">Selected only</span>
      ),
  },
  {
    label: "Official Link",
    render: (s) =>
      s.officialUrl ? (
        <a
          href={s.officialUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="inline-flex items-center gap-1 text-indigo-600 hover:underline text-sm"
        >
          Visit <ExternalLink className="size-3" />
        </a>
      ) : (
        "—"
      ),
  },
];

export default function ScholarshipComparePage({ scholarships, onRemove, onClose }: Props) {
  if (scholarships.length < 2) {
    return (
      <div className="rounded-2xl border border-amber-200 bg-amber-50 p-6 text-center text-amber-700 text-sm">
        Select at least 2 scholarships to compare.
      </div>
    );
  }

  return (
    <div className="fixed inset-0 z-50 overflow-auto bg-black/40 p-4 backdrop-blur-sm">
      <div className="mx-auto max-w-6xl">
        <div className="rounded-2xl bg-white shadow-2xl overflow-hidden">
          {/* Header */}
          <div className="flex items-center justify-between p-5 border-b border-slate-200">
            <div>
              <h2 className="text-lg font-bold text-slate-900">Scholarship Comparison</h2>
              <p className="text-xs text-slate-500 mt-0.5">
                Comparing {scholarships.length} scholarship{scholarships.length !== 1 ? "s" : ""}
              </p>
            </div>
            <button
              onClick={onClose}
              className="p-2 rounded-full text-slate-400 hover:text-slate-700 hover:bg-slate-100 transition-colors"
            >
              <X className="size-5" />
            </button>
          </div>

          {/* Table */}
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-slate-200 bg-slate-50">
                  <th className="text-left p-4 font-semibold text-slate-700 w-36 min-w-[9rem]">
                    Feature
                  </th>
                  {scholarships.map((s) => (
                    <th key={s.id} className="p-4 min-w-[200px]">
                      <div className="flex flex-col items-start gap-1">
                        <button
                          onClick={() => onRemove(s.id)}
                          className="self-end text-xs text-slate-400 hover:text-red-500 transition-colors"
                          title="Remove from comparison"
                        >
                          <X className="size-3.5" />
                        </button>
                        <span className="text-xs text-indigo-600 font-medium">{s.countryName}</span>
                        <span className="text-sm font-bold text-slate-900 text-left line-clamp-2 leading-snug">
                          {s.name}
                        </span>
                      </div>
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {FIELDS.map(({ label, render }) => (
                  <tr key={label} className="border-b border-slate-100 hover:bg-slate-50/50">
                    <td className="p-4 font-medium text-slate-600 bg-slate-50/80 text-xs uppercase tracking-wide">
                      {label}
                    </td>
                    {scholarships.map((s) => (
                      <td key={s.id} className="p-4 text-slate-800">
                        {render(s)}
                      </td>
                    ))}
                  </tr>
                ))}
                {/* Eligibility text */}
                <tr className="border-b border-slate-100">
                  <td className="p-4 font-medium text-slate-600 bg-slate-50/80 text-xs uppercase tracking-wide align-top">
                    Eligibility
                  </td>
                  {scholarships.map((s) => (
                    <td key={s.id} className="p-4 text-slate-700 text-xs leading-relaxed align-top">
                      {s.eligibilityText ?? "—"}
                    </td>
                  ))}
                </tr>
              </tbody>
            </table>
          </div>

          <p className="p-4 text-xs text-slate-400 italic border-t border-slate-100">
            ⚠ Always verify requirements directly with the awarding organization before applying.
          </p>
        </div>
      </div>
    </div>
  );
}
