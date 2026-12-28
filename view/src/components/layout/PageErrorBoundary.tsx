import { Component, type ReactNode } from 'react'

import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'

interface PageErrorBoundaryProps {
  children: ReactNode
}

interface PageErrorBoundaryState {
  failed: boolean
}

/**
 * Pages are downloaded on demand, so opening one can fail when the connection
 * drops or a new version was deployed. Offers a reload instead of a blank screen.
 */
export class PageErrorBoundary extends Component<
  PageErrorBoundaryProps,
  PageErrorBoundaryState
> {
  state: PageErrorBoundaryState = { failed: false }

  static getDerivedStateFromError(): PageErrorBoundaryState {
    return { failed: true }
  }

  render() {
    if (!this.state.failed) {
      return this.props.children
    }

    return (
      <main className="bg-background flex min-h-svh items-center justify-center px-4">
        <div className="w-full max-w-md space-y-3">
          <Alert variant="destructive">
            This page could not be opened. Check your connection and reload.
          </Alert>
          <Button variant="outline" onClick={() => window.location.reload()}>
            Reload page
          </Button>
        </div>
      </main>
    )
  }
}
