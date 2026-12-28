import { getDeparturePlan, saveDeparturePlan } from '@/api/travelPlans'
import { ApplicationWorkspace } from '@/components/applications/ApplicationWorkspace'
import { TravelPlanPanel } from '@/components/applications/TravelPlanPanel'
import { DocumentRequirementList } from '@/components/documents/DocumentRequirementList'
import { AppHeader } from '@/components/layout/AppHeader'
import type { TravelPlan } from '@/types/travelPlan'

function departureDate(plan: TravelPlan) {
  return plan.departureDate
}

export function DeparturePlanningPage() {
  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[700px] space-y-2">
          <p className="caption-3 text-brand-600">Departure plan</p>
          <h1 className="heading-4 text-balance">
            Get everything ready before you fly
          </h1>
          <p className="body-3 text-muted-foreground">
            Pick your departure date to get a checklist for travel, housing,
            money and documents, with a due date on every task.
          </p>
        </header>

        <ApplicationWorkspace emptyDescription="A departure plan belongs to one application. Create an application first.">
          {(application) => (
            <TravelPlanPanel
              applicationId={application.id}
              dateLabel="Departure date"
              intro="Choose the day you plan to leave. You can move it later without losing your progress."
              load={getDeparturePlan}
              save={saveDeparturePlan}
              dateOf={departureDate}
            >
              {(plan) =>
                plan.documentsToCarry.length > 0 ? (
                  <section className="space-y-2">
                    <h3 className="title-3">Documents to carry</h3>
                    <p className="caption-2 text-muted-foreground">
                      What the {plan.country} student visa asks for. Take the
                      originals in your hand luggage.
                    </p>
                    <DocumentRequirementList
                      requirements={plan.documentsToCarry}
                    />
                  </section>
                ) : null
              }
            </TravelPlanPanel>
          )}
        </ApplicationWorkspace>
      </section>
    </main>
  )
}
