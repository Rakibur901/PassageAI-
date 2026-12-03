import { CheckCircle2 } from "lucide-react";

import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";

interface ProfileCompletionCardProps {
  completionPercent: number;
  complete: boolean;
}

export function ProfileCompletionCard({
  completionPercent,
  complete,
}: ProfileCompletionCardProps) {
  const percent = Math.min(100, Math.max(0, completionPercent));

  return (
    <Card>
      <CardHeader>
        <div className="flex items-start justify-between gap-4">
          <div>
            <CardTitle>Profile completion</CardTitle>
            <CardDescription>
              {complete
                ? "Your profile is complete."
                : "Fill in more fields and sections to improve your profile."}
            </CardDescription>
          </div>
          <span className="text-2xl font-semibold tabular-nums">{percent}%</span>
        </div>
      </CardHeader>
      <CardContent>
        <div
          className="bg-muted h-2 w-full overflow-hidden rounded-full"
          role="progressbar"
          aria-label="Profile completion"
          aria-valuemin={0}
          aria-valuemax={100}
          aria-valuenow={percent}
        >
          <div
            className="bg-primary h-full rounded-full transition-all"
            style={{ width: `${percent}%` }}
          />
        </div>
        {complete ? (
          <p className="text-muted-foreground mt-3 flex items-center gap-1.5 text-sm">
            <CheckCircle2 className="size-4" />
            All profile sections are filled in.
          </p>
        ) : null}
      </CardContent>
    </Card>
  );
}
