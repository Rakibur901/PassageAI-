import { Link } from 'react-router-dom'

import { getArrivalPlan, saveArrivalPlan } from '@/api/travelPlans'
import { ApplicationWorkspace } from '@/components/applications/ApplicationWorkspace'
import { TravelPlanPanel } from '@/components/applications/TravelPlanPanel'
import { AppHeader } from '@/components/layout/AppHeader'
import type { TravelPlan } from '@/types/travelPlan'

/** Most flights land the same or the next day, so departure is a fair start. */
function arrivalDate(plan: TravelPlan) {
  return plan.arrivalDate ?? plan.departureDate
}

export function ArrivalPlanningPage() {
  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[700px] space-y-2">
          <p className="caption-3 text-brand-600">Arrival plan</p>
          <h1 className="heading-4 text-balance">
            Settle in during your first two weeks
          </h1>
          <p className="body-3 text-muted-foreground">
            Pick your arrival date to get a checklist for housing, transport,
            registration, banking and health care.
          </p>
        </header>

        <ApplicationWorkspace emptyDescription="An arrival plan belongs to one application. Create an application first.">
          {(application) => (
            <TravelPlanPanel
              applicationId={application.id}
              dateLabel="Arrival date"
              intro="Choose the day you arrive. You can move it later without losing your progress."
              load={getArrivalPlan}
              save={saveArrivalPlan}
              dateOf={arrivalDate}
            >
              {(plan) => (
                <p className="caption-2 text-muted-foreground">
                  Looking for a clinic?{' '}
                  <Link to="/hospitals" className="text-brand-700 underline">
                    Search hospitals near {plan.city}
                  </Link>
                </p>
              )}
            </TravelPlanPanel>
          )}
        </ApplicationWorkspace>
      </section>
    </main>
  )
}
