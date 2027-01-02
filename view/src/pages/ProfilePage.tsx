import { LightbulbIcon } from '@phosphor-icons/react'
import { useCallback, useEffect, useState } from 'react'

import { getMyProfile } from '@/api/applicants'
import { getApiErrorMessage, isNotFoundError } from '@/api/errors'
import { AppHeader } from '@/components/layout/AppHeader'
import { EducationSection } from '@/components/profile/EducationSection'
import { LanguageTestSection } from '@/components/profile/LanguageTestSection'
import { PersonalInfoForm } from '@/components/profile/PersonalInfoForm'
import { ProfileCompletionCard } from '@/components/profile/ProfileCompletionCard'
import { ScoreOcrAutoFillCard } from '@/components/profile/ScoreOcrAutoFillCard'
import { StandardizedTestSection } from '@/components/profile/StandardizedTestSection'
import { WorkExperienceSection } from '@/components/profile/WorkExperienceSection'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import type { ApplicantProfile } from '@/types/applicant'

function ProfileSkeleton() {
  return (
    <div className="mt-8 grid gap-6 lg:grid-cols-[minmax(0,1fr)_340px]">
      <div className="space-y-6">
        <Card>
          <CardContent className="space-y-5 pt-6">
            <Skeleton className="h-6 w-48" />
            <Skeleton className="h-4 w-full max-w-md" />
            <div className="grid gap-5 sm:grid-cols-2">
              {Array.from({ length: 8 }).map((_, index) => (
                <div key={index} className="space-y-2">
                  <Skeleton className="h-4 w-24" />
                  <Skeleton className="h-10 w-full rounded-lg" />
                </div>
              ))}
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="space-y-4 pt-6">
            <Skeleton className="h-6 w-32" />
            <Skeleton className="h-24 w-full rounded-xl" />
          </CardContent>
        </Card>
      </div>
      <Card className="hidden lg:block">
        <CardContent className="space-y-4 pt-6">
          <Skeleton className="h-6 w-40" />
          <Skeleton className="h-9 w-24" />
          <Skeleton className="h-2 w-full rounded-full" />
          <Skeleton className="h-16 w-full" />
          <Skeleton className="h-16 w-full" />
        </CardContent>
      </Card>
    </div>
  )
}

export function ProfilePage() {
  const [profile, setProfile] = useState<ApplicantProfile | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true

    setIsLoading(true)
    setError(null)

    getMyProfile()
      .then((data) => {
        if (active) {
          setProfile(data)
        }
      })
      .catch((loadError: unknown) => {
        if (!active) {
          return
        }
        if (isNotFoundError(loadError)) {
          setProfile(null)
        } else {
          setError(
            getApiErrorMessage(loadError, 'Unable to load your profile.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setIsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [reloadKey])

  const handleSaved = useCallback((updated: ApplicantProfile) => {
    setProfile(updated)
  }, [])

  /**
   * DELETE returns 204 with no body, so a delete has to re-read the profile.
   * POST and PUT return the updated profile and use handleSaved instead.
   */
  const reloadProfile = useCallback(async () => {
    const data = await getMyProfile()
    setProfile(data)
  }, [])

  return (
    <main id="main-content" className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Profile</p>
          <h1 className="heading-4 text-balance">Applicant profile</h1>
          <p className="body-3 text-muted-foreground">
            Keep your details current so recommendations and documents match
            your goals.
          </p>
        </header>

        {isLoading ? (
          <ProfileSkeleton />
        ) : error ? (
          <div className="mt-8 max-w-xl space-y-3">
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
            {!profile ? (
              <Alert className="mt-6 max-w-2xl">
                You have not saved a profile yet. Fill in the form below to
                create one.
              </Alert>
            ) : null}

            <div className="mt-8 grid gap-6 lg:grid-cols-[minmax(0,1fr)_340px]">
              <div className="min-w-0 space-y-6">
                <PersonalInfoForm profile={profile} onSaved={handleSaved} />

                {profile ? (
                  <>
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
                    <ScoreOcrAutoFillCard onSaved={handleSaved} />
                    <LanguageTestSection
                      profile={profile}
                      onChanged={handleSaved}
                      onReload={reloadProfile}
                    />
                    <StandardizedTestSection
                      profile={profile}
                      onChanged={handleSaved}
                      onReload={reloadProfile}
                    />
                  </>
                ) : null}
              </div>

              <aside className="space-y-6 lg:sticky lg:top-24 lg:self-start">
                <ProfileCompletionCard profile={profile} />

                <Card>
                  <CardHeader>
                    <div className="flex items-center gap-2">
                      <LightbulbIcon
                        weight="duotone"
                        className="text-brand-600 size-5"
                      />
                      <CardTitle className="title-3">How scoring works</CardTitle>
                    </div>
                  </CardHeader>
                  <CardContent className="space-y-2">
                    <p className="caption-2 text-muted-foreground">
                      Personal details carry 60 points across ten fields.
                      Education adds 20, language tests 10 and work experience
                      10.
                    </p>
                    <p className="caption-2 text-muted-foreground">
                      Nothing is required except your full name, so you can save
                      as you go.
                    </p>
                  </CardContent>
                </Card>
              </aside>
            </div>
          </>
        )}
      </section>
    </main>
  )
}
