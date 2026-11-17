import { ArrowUpRight, Compass, HeartPulse, Landmark } from "lucide-react";

const areas = [
  {
    title: "Study destinations",
    description: "Explore institutions and programs when verified information is available.",
    icon: Landmark,
  },
  {
    title: "Career pathways",
    description: "Organize destination goals and discover relevant career information.",
    icon: Compass,
  },
  {
    title: "Healthcare discovery",
    description: "Find hospitals and departments with cited, reviewed information.",
    icon: HeartPulse,
  },
];

export default function App() {
  return (
    <main className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-5">
          <a className="text-xl font-bold tracking-tight text-indigo-700" href="/">
            PassageAI
          </a>
          <span className="rounded-full bg-indigo-50 px-3 py-1 text-sm font-medium text-indigo-700">
            Project foundation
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
          Keep your plans organized and explore information with sources you can review.
          This foundation does not provide legal or medical advice.
        </p>
        <div className="mt-12 grid gap-5 md:grid-cols-3">
          {areas.map(({ title, description, icon: Icon }) => (
            <article
              className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
              key={title}
            >
              <Icon aria-hidden="true" className="size-6 text-indigo-700" />
              <h2 className="mt-5 text-lg font-semibold">{title}</h2>
              <p className="mt-2 min-h-12 text-sm leading-6 text-slate-600">
                {description}
              </p>
              <span className="mt-5 inline-flex items-center gap-1 text-sm font-medium text-slate-500">
                Coming in a later stage
                <ArrowUpRight aria-hidden="true" className="size-4" />
              </span>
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
