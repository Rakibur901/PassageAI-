import { useCallback, useEffect, useRef, useState } from "react";
import {
  BookmarkIcon,
  ChevronLeftIcon,
  ChevronRightIcon,
  GraduationCap,
  ScaleIcon,
  Loader2,
} from "lucide-react";
import type { Scholarship, ScholarshipFilters } from "../../types/scholarship";
import type { PagedResponse } from "../../types/scholarship";
import {
  listScholarships,
  saveScholarship,
  unsaveScholarship,
  listSavedScholarships,
  isLoggedIn,
  storeCreds,
} from "../../services/scholarshipService";
import ScholarshipCard from "./ScholarshipCard";
import ScholarshipDetailModal from "./ScholarshipDetailModal";
import ScholarshipFiltersPanel from "./ScholarshipFilters";
import ScholarshipComparePage from "./ScholarshipComparePage";

const MAX_COMPARE = 4;

export default function ScholarshipsPage() {
  // ---- data state ----
  const [result, setResult]             = useState<PagedResponse<Scholarship> | null>(null);
  const [loading, setLoading]           = useState(false);
  const [error, setError]               = useState<string | null>(null);
  const [filters, setFilters]           = useState<ScholarshipFilters>({});
  const [page, setPage]                 = useState(0);

  // ---- UI state ----
  const [detail, setDetail]             = useState<Scholarship | null>(null);
  const [compareList, setCompareList]   = useState<Scholarship[]>([]);
  const [showCompare, setShowCompare]   = useState(false);
  const [tab, setTab]                   = useState<"browse" | "saved">("browse");
  const [savedScholarships, setSaved]   = useState<Scholarship[]>([]);
  const [loggedIn, setLoggedIn]         = useState(isLoggedIn());
  const [showLoginForm, setShowLogin]   = useState(false);
  const [loginEmail, setLoginEmail]     = useState("");
  const [loginPassword, setLoginPassword] = useState("");
  const [loginError, setLoginError]     = useState<string | null>(null);

  const debounceTimer = useRef<ReturnType<typeof setTimeout> | null>(null);

  // ---- fetch scholarships ----
  const fetchScholarships = useCallback(async (f: ScholarshipFilters, p: number) => {
    setLoading(true);
    setError(null);
    try {
      const data = await listScholarships(f, p);
      setResult(data);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Failed to load scholarships.");
    } finally {
      setLoading(false);
    }
  }, []);

  // Debounce search, immediate for dropdowns
  const handleFilterChange = (newFilters: ScholarshipFilters) => {
    setFilters(newFilters);
    setPage(0);
    if (debounceTimer.current) clearTimeout(debounceTimer.current);
    // Debounce only the search text; apply other filters immediately
    const delay = newFilters.search !== filters.search ? 400 : 0;
    debounceTimer.current = setTimeout(() => fetchScholarships(newFilters, 0), delay);
  };

  useEffect(() => {
    fetchScholarships(filters, page);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [page]);

  // ---- saved tab ----
  const fetchSaved = useCallback(async () => {
    if (!isLoggedIn()) return;
    try {
      const data = await listSavedScholarships();
      setSaved(data);
    } catch {
      setSaved([]);
    }
  }, []);

  useEffect(() => {
    if (tab === "saved") fetchSaved();
  }, [tab, fetchSaved]);

  // ---- save / unsave ----
  const handleToggleSave = async (s: Scholarship) => {
    if (!isLoggedIn()) { setShowLogin(true); return; }
    try {
      if (s.saved) {
        await unsaveScholarship(s.id);
      } else {
        await saveScholarship(s.id);
      }
      // Optimistic update in list
      setResult((prev) =>
        prev
          ? {
              ...prev,
              items: prev.items.map((item) =>
                item.id === s.id ? { ...item, saved: !item.saved } : item
              ),
            }
          : prev
      );
      // Update detail modal if open
      if (detail?.id === s.id) setDetail({ ...detail, saved: !detail.saved });
      // Refresh saved tab
      fetchSaved();
    } catch (e) {
      alert(e instanceof Error ? e.message : "Could not update shortlist.");
    }
  };

  // ---- compare ----
  const handleToggleCompare = (s: Scholarship) => {
    setCompareList((prev) => {
      const exists = prev.find((x) => x.id === s.id);
      if (exists) return prev.filter((x) => x.id !== s.id);
      if (prev.length >= MAX_COMPARE) {
        alert(`You can compare up to ${MAX_COMPARE} scholarships at once.`);
        return prev;
      }
      return [...prev, s];
    });
  };

  // ---- login form ----
  const handleLogin = (e: React.FormEvent) => {
    e.preventDefault();
    setLoginError(null);
    if (!loginEmail.trim() || !loginPassword.trim()) {
      setLoginError("Email and password are required.");
      return;
    }
    storeCreds(loginEmail.trim(), loginPassword.trim());
    setLoggedIn(true);
    setShowLogin(false);
    fetchSaved();
  };

  const items = result?.items ?? [];
  const totalPages = result?.totalPages ?? 0;

  return (
    <div className="min-h-screen bg-slate-50">
      {/* ---- Page Header ---- */}
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-6">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div>
              <div className="flex items-center gap-2 mb-1">
                <GraduationCap className="size-6 text-indigo-600" />
                <h1 className="text-2xl font-bold text-slate-900">Scholarships</h1>
              </div>
              <p className="text-sm text-slate-500">
                Discover funding opportunities for your international journey.
              </p>
            </div>
            <div className="flex items-center gap-3">
              {/* Compare button */}
              {compareList.length >= 2 && (
                <button
                  onClick={() => setShowCompare(true)}
                  className="flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 transition-colors"
                >
                  <ScaleIcon className="size-4" />
                  Compare ({compareList.length})
                </button>
              )}
              {/* Login / shortlist */}
              {loggedIn ? (
                <button
                  onClick={() => setTab(tab === "saved" ? "browse" : "saved")}
                  className={`flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold border transition-colors ${
                    tab === "saved"
                      ? "bg-indigo-50 border-indigo-300 text-indigo-700"
                      : "border-slate-200 text-slate-600 hover:bg-slate-50"
                  }`}
                >
                  <BookmarkIcon className={`size-4 ${tab === "saved" ? "fill-current" : ""}`} />
                  My Shortlist
                  {savedScholarships.length > 0 && (
                    <span className="rounded-full bg-indigo-600 text-white text-xs px-1.5 py-0.5 leading-none">
                      {savedScholarships.length}
                    </span>
                  )}
                </button>
              ) : (
                <button
                  onClick={() => setShowLogin(true)}
                  className="rounded-lg border border-slate-200 px-4 py-2 text-sm font-semibold text-slate-600 hover:bg-slate-50 transition-colors"
                >
                  Sign in to save
                </button>
              )}
            </div>
          </div>

          {/* Tab bar */}
          <div className="flex gap-6 mt-5 border-b border-slate-200 -mb-px">
            {(["browse", "saved"] as const).map((t) => (
              <button
                key={t}
                onClick={() => setTab(t)}
                className={`pb-3 text-sm font-semibold capitalize border-b-2 transition-colors ${
                  tab === t
                    ? "border-indigo-600 text-indigo-700"
                    : "border-transparent text-slate-500 hover:text-slate-700"
                }`}
              >
                {t === "browse" ? "Browse All" : "My Shortlist"}
                {t === "saved" && savedScholarships.length > 0 && (
                  <span className="ml-2 rounded-full bg-slate-200 text-slate-700 text-xs px-1.5 py-0.5">
                    {savedScholarships.length}
                  </span>
                )}
              </button>
            ))}
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-8">
        {/* ---- BROWSE TAB ---- */}
        {tab === "browse" && (
          <div className="flex gap-6">
            {/* Sidebar filters */}
            <aside className="hidden lg:block w-64 shrink-0">
              <div className="sticky top-6">
                <ScholarshipFiltersPanel filters={filters} onChange={handleFilterChange} />

                {/* Compare tray */}
                {compareList.length > 0 && (
                  <div className="mt-4 rounded-2xl border border-indigo-200 bg-indigo-50 p-4">
                    <p className="text-xs font-semibold text-indigo-700 mb-2">
                      Compare ({compareList.length}/{MAX_COMPARE})
                    </p>
                    <ul className="space-y-1.5 mb-3">
                      {compareList.map((s) => (
                        <li key={s.id} className="flex items-center justify-between text-xs text-indigo-800">
                          <span className="truncate max-w-[140px]">{s.name}</span>
                          <button
                            onClick={() => setCompareList((prev) => prev.filter((x) => x.id !== s.id))}
                            className="ml-1 text-indigo-400 hover:text-red-500"
                          >✕</button>
                        </li>
                      ))}
                    </ul>
                    {compareList.length >= 2 && (
                      <button
                        onClick={() => setShowCompare(true)}
                        className="w-full rounded-lg bg-indigo-600 py-2 text-xs font-semibold text-white hover:bg-indigo-700 transition-colors"
                      >
                        Compare Now
                      </button>
                    )}
                  </div>
                )}
              </div>
            </aside>

            {/* Results */}
            <div className="flex-1 min-w-0">
              {/* Mobile filters */}
              <div className="lg:hidden mb-5">
                <ScholarshipFiltersPanel filters={filters} onChange={handleFilterChange} />
              </div>

              {/* Result count */}
              <div className="flex items-center justify-between mb-5">
                <p className="text-sm text-slate-600">
                  {loading ? "Loading…" : `${result?.total ?? 0} scholarship${(result?.total ?? 0) !== 1 ? "s" : ""} found`}
                </p>
                {totalPages > 1 && (
                  <p className="text-xs text-slate-400">
                    Page {page + 1} of {totalPages}
                  </p>
                )}
              </div>

              {/* Error */}
              {error && (
                <div className="rounded-xl bg-red-50 border border-red-200 p-4 text-sm text-red-700 mb-6">
                  {error}
                  <button
                    onClick={() => fetchScholarships(filters, page)}
                    className="ml-3 underline hover:no-underline"
                  >
                    Try again
                  </button>
                </div>
              )}

              {/* Loading */}
              {loading && (
                <div className="flex justify-center py-16">
                  <Loader2 className="size-8 text-indigo-500 animate-spin" />
                </div>
              )}

              {/* Grid */}
              {!loading && !error && (
                <>
                  {items.length === 0 ? (
                    <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center">
                      <GraduationCap className="size-10 text-slate-300 mx-auto mb-3" />
                      <p className="text-slate-500 text-sm">No scholarships match your filters.</p>
                      <button
                        onClick={() => handleFilterChange({})}
                        className="mt-3 text-indigo-600 text-sm hover:underline"
                      >
                        Clear filters
                      </button>
                    </div>
                  ) : (
                    <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-5">
                      {items.map((s) => (
                        <ScholarshipCard
                          key={s.id}
                          scholarship={s}
                          onViewDetail={setDetail}
                          onToggleSave={handleToggleSave}
                          onToggleCompare={handleToggleCompare}
                          selected={compareList.some((x) => x.id === s.id)}
                          loggedIn={loggedIn}
                        />
                      ))}
                    </div>
                  )}

                  {/* Pagination */}
                  {totalPages > 1 && (
                    <div className="flex justify-center items-center gap-3 mt-8">
                      <button
                        onClick={() => setPage((p) => p - 1)}
                        disabled={page === 0}
                        className="p-2 rounded-lg border border-slate-200 disabled:opacity-40 hover:bg-slate-50 transition-colors"
                      >
                        <ChevronLeftIcon className="size-4" />
                      </button>
                      {Array.from({ length: Math.min(totalPages, 7) }, (_, i) => {
                        const p = totalPages <= 7 ? i : i; // simplified
                        return (
                          <button
                            key={p}
                            onClick={() => setPage(p)}
                            className={`w-9 h-9 rounded-lg text-sm font-medium transition-colors ${
                              page === p
                                ? "bg-indigo-600 text-white"
                                : "border border-slate-200 text-slate-700 hover:bg-slate-50"
                            }`}
                          >
                            {p + 1}
                          </button>
                        );
                      })}
                      <button
                        onClick={() => setPage((p) => p + 1)}
                        disabled={page >= totalPages - 1}
                        className="p-2 rounded-lg border border-slate-200 disabled:opacity-40 hover:bg-slate-50 transition-colors"
                      >
                        <ChevronRightIcon className="size-4" />
                      </button>
                    </div>
                  )}
                </>
              )}
            </div>
          </div>
        )}

        {/* ---- SAVED TAB ---- */}
        {tab === "saved" && (
          <div>
            {!loggedIn ? (
              <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center">
                <BookmarkIcon className="size-10 text-slate-300 mx-auto mb-3" />
                <p className="text-slate-600 mb-4">Sign in to view your saved scholarships.</p>
                <button
                  onClick={() => setShowLogin(true)}
                  className="rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 transition-colors"
                >
                  Sign In
                </button>
              </div>
            ) : savedScholarships.length === 0 ? (
              <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center">
                <BookmarkIcon className="size-10 text-slate-300 mx-auto mb-3" />
                <p className="text-slate-500 text-sm">Your shortlist is empty.</p>
                <button
                  onClick={() => setTab("browse")}
                  className="mt-3 text-indigo-600 text-sm hover:underline"
                >
                  Browse scholarships →
                </button>
              </div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-5">
                {savedScholarships.map((s) => (
                  <ScholarshipCard
                    key={s.id}
                    scholarship={s}
                    onViewDetail={setDetail}
                    onToggleSave={handleToggleSave}
                    onToggleCompare={handleToggleCompare}
                    selected={compareList.some((x) => x.id === s.id)}
                    loggedIn={loggedIn}
                  />
                ))}
              </div>
            )}
          </div>
        )}
      </main>

      {/* ---- Modals ---- */}
      {detail && (
        <ScholarshipDetailModal
          scholarship={detail}
          onClose={() => setDetail(null)}
          onToggleSave={handleToggleSave}
          loggedIn={loggedIn}
        />
      )}

      {showCompare && (
        <ScholarshipComparePage
          scholarships={compareList}
          onRemove={(id) => setCompareList((prev) => prev.filter((x) => x.id !== id))}
          onClose={() => setShowCompare(false)}
        />
      )}

      {/* ---- Login Modal ---- */}
      {showLoginForm && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm p-4"
          onClick={(e) => { if (e.target === e.currentTarget) setShowLogin(false); }}
        >
          <div className="w-full max-w-sm rounded-2xl bg-white shadow-2xl p-6">
            <h2 className="text-lg font-bold text-slate-900 mb-1">Sign in</h2>
            <p className="text-xs text-slate-500 mb-4">
              Sign in to save scholarships to your shortlist.
            </p>
            <form onSubmit={handleLogin} className="space-y-3">
              <input
                type="email"
                placeholder="Email"
                value={loginEmail}
                onChange={(e) => setLoginEmail(e.target.value)}
                className="w-full rounded-lg border border-slate-200 px-3 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
              <input
                type="password"
                placeholder="Password"
                value={loginPassword}
                onChange={(e) => setLoginPassword(e.target.value)}
                className="w-full rounded-lg border border-slate-200 px-3 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
              {loginError && (
                <p className="text-xs text-red-600">{loginError}</p>
              )}
              <p className="text-xs text-slate-400">
                Dev login: <code className="bg-slate-100 px-1 rounded">admin@passageai.dev</code> / <code className="bg-slate-100 px-1 rounded">admin123</code>
              </p>
              <button
                type="submit"
                className="w-full rounded-lg bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 transition-colors"
              >
                Sign In
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
