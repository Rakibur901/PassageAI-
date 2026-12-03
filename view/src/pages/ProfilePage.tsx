import { Loader2 } from "lucide-react";
import { useCallback, useEffect, useState } from "react";

import { getMyProfile } from "@/api/applicants";
import { getApiErrorMessage, isNotFoundError } from "@/api/errors";
import { AppHeader } from "@/components/layout/AppHeader";
import { EducationSection } from "@/components/profile/EducationSection";
import { LanguageTestSection } from "@/components/profile/LanguageTestSection";
import { PersonalInfoForm } from "@/components/profile/PersonalInfoForm";
import { ProfileCompletionCard } from "@/components/profile/ProfileCompletionCard";
import { WorkExperienceSection } from "@/components/profile/WorkExperienceSection";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import type { ApplicantProfile } from "@/types/applicant";

export function ProfilePage() {
  const [profile, setProfile] = useState<ApplicantProfile | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;

    setIsLoading(true);
    setError(null);

    getMyProfile()
      .then((data) => {
        if (active) {
          setProfile(data);
        }
      })
      .catch((loadError: unknown) => {
        if (!active) {
          return;
        }
        if (isNotFoundError(loadError)) {
          setProfile(null);
        } else {
          setError(
            getApiErrorMessage(loadError, "Unable to load your profile."),
          );
        }
      })
      .finally(() => {
        if (active) {
          setIsLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, [reloadKey]);

  const handleSaved = useCallback((updated: ApplicantProfile) => {
    setProfile(updated);
  }, []);

  /**
   * DELETE returns 204 with no body, so a delete has to re-read the profile.
   * POST and PUT return the updated profile and use handleSaved instead.
   */
  const reloadProfile = useCallback(async () => {
    const data = await getMyProfile();
    setProfile(data);
  }, []);

  return (
    <main className="bg-muted/30 min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-5xl space-y-6 px-4 py-10">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">
            Applicant profile
          </h1>
          <p className="text-muted-foreground mt-1 text-sm">
            Keep your personal details up to date so recommendations match your
            goals.
          </p>
        </div>

        {isLoading ? (
          <div className="text-muted-foreground flex items-center gap-2 text-sm">
            <Loader2 className="size-4 animate-spin" />
            Loading your profile...
          </div>
        ) : error ? (
          <div className="space-y-3">
            <Alert variant="destructive">{error}</Alert>
            <Button
              variant="outline"
              onClick={() => setReloadKey((key) => key + 1)}
            >
              Try again
            </Button>
          </div>
        ) : (
          <>
            <ProfileCompletionCard
              completionPercent={profile?.completionPercent ?? 0}
              complete={profile?.complete ?? false}
            />

            {!profile ? (
              <Alert>
                You have not saved a profile yet. Fill in the form below to
                create one.
              </Alert>
            ) : null}

            <PersonalInfoForm profile={profile} onSaved={handleSaved} />

            {profile ? (
              <div className="space-y-6">
                <EducationSection
                  profile={profile}
                  onChanged={handleSaved}
                  onReload={reloadProfile}
                />
                <WorkExperienceSection
                  profile={profile}
                  onChanged={handleSaved}
                  onReload={reloadProfile}
                />
                <LanguageTestSection
                  profile={profile}
                  onChanged={handleSaved}
                  onReload={reloadProfile}
                />
              </div>
            ) : null}
          </>
        )}
      </section>
    </main>
  );
}
