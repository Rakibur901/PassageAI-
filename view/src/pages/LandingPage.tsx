import { ArrowRight, FileText, ShieldCheck, Sparkles } from "lucide-react";
import { Link } from "react-router-dom";

import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { useAuth } from "@/hooks/useAuth";

const features = [
  {
    icon: Sparkles,
    title: "Sharper drafts",
    description:
      "Turn rough notes into clear, confident writing without losing your voice.",
  },
  {
    icon: FileText,
    title: "Application focused",
    description:
      "Keep every essay, deadline, and profile detail in one calm workspace.",
  },
  {
    icon: ShieldCheck,
    title: "Private by default",
    description:
      "Your account and application data stay separated and protected.",
  },
];

export function LandingPage() {
  const { isAuthenticated } = useAuth();

  return (
    <main className="bg-background min-h-svh">
      <header className="bg-background/80 sticky top-0 z-10 border-b backdrop-blur">
        <div className="mx-auto flex h-16 max-w-5xl items-center justify-between px-4">
          <Link to="/" className="flex items-center gap-2 font-semibold">
            <Sparkles className="size-5" />
            PassageAI
          </Link>

          <nav className="flex items-center gap-2">
            {isAuthenticated ? (
              <Button asChild>
                <Link to="/dashboard">
                  Dashboard
                  <ArrowRight className="size-4" />
                </Link>
              </Button>
            ) : (
              <>
                <Button variant="ghost" asChild>
                  <Link to="/login">Log in</Link>
                </Button>
                <Button asChild>
                  <Link to="/register">Get started</Link>
                </Button>
              </>
            )}
          </nav>
        </div>
      </header>

      <section className="mx-auto flex max-w-5xl flex-col items-center px-4 py-20 text-center sm:py-28">
        <span className="bg-secondary text-secondary-foreground rounded-full px-3 py-1 text-xs font-medium">
          AI-assisted applications
        </span>

        <h1 className="mt-6 max-w-3xl text-4xl font-bold tracking-tight text-balance sm:text-6xl">
          Tell your story.{" "}
          <span className="text-muted-foreground">Get the words right.</span>
        </h1>

        <p className="text-muted-foreground mt-5 max-w-2xl text-lg text-pretty">
          PassageAI helps applicants shape stronger essays, stay organised, and
          move through every application with confidence.
        </p>

        <div className="mt-8 flex w-full flex-col justify-center gap-3 sm:w-auto sm:flex-row">
          <Button size="lg" asChild>
            <Link to={isAuthenticated ? "/dashboard" : "/register"}>
              {isAuthenticated ? "Open dashboard" : "Create your account"}
              <ArrowRight className="size-4" />
            </Link>
          </Button>
          <Button size="lg" variant="outline" asChild>
            <Link to="/login">I already have an account</Link>
          </Button>
        </div>

        <div className="mt-20 grid w-full gap-4 text-left sm:grid-cols-3">
          {features.map((feature) => (
            <Card key={feature.title}>
              <CardHeader>
                <feature.icon className="text-muted-foreground size-5" />
                <CardTitle>{feature.title}</CardTitle>
                <CardDescription>{feature.description}</CardDescription>
              </CardHeader>
              <CardContent />
            </Card>
          ))}
        </div>
      </section>
    </main>
  );
}
