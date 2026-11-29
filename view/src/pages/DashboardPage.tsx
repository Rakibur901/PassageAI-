import { LogOut, Sparkles } from "lucide-react";
import { Link, useNavigate } from "react-router-dom";

import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { useAuth } from "@/hooks/useAuth";

export function DashboardPage() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate("/login", { replace: true });
  }

  return (
    <main className="bg-muted/30 min-h-svh">
      <header className="bg-background border-b">
        <div className="mx-auto flex h-16 max-w-5xl items-center justify-between px-4">
          <Link to="/" className="flex items-center gap-2 font-semibold">
            <Sparkles className="size-5" />
            PassageAI
          </Link>

          <Button variant="outline" size="sm" onClick={handleLogout}>
            <LogOut className="size-4" />
            Log out
          </Button>
        </div>
      </header>

      <section className="mx-auto max-w-5xl px-4 py-10">
        <Card>
          <CardHeader>
            <CardTitle>Dashboard</CardTitle>
            <CardDescription>
              Your account is ready. Applicant profile features are coming in
              Sprint 1.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-1">
            <p className="text-muted-foreground text-sm">Signed in as</p>
            <p className="text-lg font-medium">{user?.email ?? "Loading..."}</p>
          </CardContent>
        </Card>
      </section>
    </main>
  );
}
