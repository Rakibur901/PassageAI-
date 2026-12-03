import { Link } from "react-router-dom";

import { AppHeader } from "@/components/layout/AppHeader";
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
  const { user } = useAuth();

  return (
    <main className="bg-muted/30 min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-5xl px-4 py-10">
        <Card>
          <CardHeader>
            <CardTitle>Dashboard</CardTitle>
            <CardDescription>
              Your account is ready. Start by completing your applicant profile.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="space-y-1">
              <p className="text-muted-foreground text-sm">Signed in as</p>
              <p className="text-lg font-medium">{user?.email ?? "Loading..."}</p>
            </div>
            <Button asChild>
              <Link to="/profile">Open my profile</Link>
            </Button>
          </CardContent>
        </Card>
      </section>
    </main>
  );
}
