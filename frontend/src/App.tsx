import { useState } from "react";
import { ArrowUpRight, Compass, GraduationCap, HeartPulse, Landmark } from "lucide-react";
import ScholarshipsPage from "./features/scholarships/ScholarshipsPage";

type View = "home" | "scholarships";

const areas = [
  {
    title: "Study destinations",
    description: "Explore universities and programs when verified information is available.",
    icon: Landmark,
    view: null as View | null,
  },
  {
    title: "Scholarship discovery",
    description: "Find and compare funding opportunities with deadlines and eligibility details.",
    icon: GraduationCap,
    view: "scholarships" as View,
  },
  {
    title: "Career pathways",
    description: "Organise destination goals and discover relevant career information.",
    icon: Compass,
    view: null as View | null,
  },
  {
    title: "Healthcare discovery",
    description: "Find hospitals and departments with cited, reviewed information.",
    icon: HeartPulse,
    view: null as View | null,
  },
];

export default function App() {
  const [view, setView] = useState<View>("home");

  if (view === "scholarships") {
    return (
      <div>
        {/* Top nav */}
        <nav className="border-b border-slate-200 bg-white px-6 py-4 flex items-center gap-4">
          <button
            onClick={() => setView("home")}
            className="text-xl font-bold tracking-tight text-indigo-700"
          >
            PassageAI
          </button>
          <span className="text-slate-300">|</span>
          <span className="text-sm font-semibold text-slate-700 flex items-center gap-1.5">
            <GraduationCap className="size-4 text-indigo-600" />
            Scholarships
          </span>
          <div className="flex-1" />
          <button
            onClick={() => setView("home")}
            className="text-sm text-slate-500 hover:text-slate-700 transition-colors"
          >
            ← Back to home
          </button>
        </nav>
        <ScholarshipsPage />
      </div>
    );
  }

  return (
    <main className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-5">
          <a className="text-xl font-bold tracking-tight text-indigo-700" href="/">
            PassageAI
          </a>
          <span className="rounded-full bg-indigo-50 px-3 py-1 text-sm font-medium text-indigo-700">
            Sprint 1 — F6 Scholarship Management
          </span>
        </div>
      </header>

      <section className="mx-auto max-w-6xl px-6 py-16 sm:py-24">
        <p className="mb-4 text-sm font-semibold uppercase tracking-widest text-indigo-700">
          Plan your next passage
        </p>
        <h1 className="max-w-3xl text-4xl font-bold tracking-tight sm:text-6xl">
          A clearer path to your international goals.
        </h1>
        <p className="mt-6 max-w-2xl text-lg leading-8 text-slate-600">
          Keep your plans organised and explore information with sources you can review.
          This platform does not provide legal or medical advice.
        </p>

        <div className="mt-12 grid gap-5 md:grid-cols-2 lg:grid-cols-4">
          {areas.map(({ title, description, icon: Icon, view: target }) => (
            <article
              key={title}
              className={`rounded-2xl border border-slate-200 bg-white p-6 shadow-sm transition-shadow hover:shadow-md ${
                target ? "cursor-pointer hover:border-indigo-300" : ""
              }`}
              onClick={() => target && setView(target)}
            >
              <Icon aria-hidden="true" className={`size-6 ${target ? "text-indigo-700" : "text-slate-400"}`} />
              <h2 className="mt-5 text-lg font-semibold">{title}</h2>
              <p className="mt-2 min-h-12 text-sm leading-6 text-slate-600">{description}</p>
              {target ? (
                <span className="mt-5 inline-flex items-center gap-1 text-sm font-semibold text-indigo-600">
                  Open
                  <ArrowUpRight aria-hidden="true" className="size-4" />
                </span>
              ) : (
                <span className="mt-5 inline-flex items-center gap-1 text-sm font-medium text-slate-400">
                  Coming soon
                  <ArrowUpRight aria-hidden="true" className="size-4" />
                </span>
              )}
            </article>
          ))}
        </div>

        <p className="mt-10 text-sm text-slate-500">
          Only reviewed, cited information will be presented as trusted.
        </p>
      </section>
    </main>
  );
}
