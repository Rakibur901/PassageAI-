import { lazy, Suspense } from 'react'
import { Route, Routes } from 'react-router-dom'

import { BackendWakeBanner } from '@/components/layout/BackendWakeBanner'
import { CommandPalette } from '@/components/layout/CommandPalette'
import { PageErrorBoundary } from '@/components/layout/PageErrorBoundary'
import { ToastViewport } from '@/components/ui/toast'
import { PageSkeleton } from '@/components/layout/PageSkeleton'
import { LandingPage } from '@/pages/LandingPage'
import { AdminRoute } from '@/routes/AdminRoute'
import { ApplicantRoute } from '@/routes/ApplicantRoute'
import { ProtectedRoute } from '@/routes/ProtectedRoute'

// Each page is its own chunk; only the landing page ships in the first download.
const AdminDashboard = lazy(() =>
  import('@/pages/AdminDashboard').then((page) => ({
    default: page.AdminDashboard,
  })),
)
const AdminSourcesPage = lazy(() =>
  import('@/pages/AdminSourcesPage').then((page) => ({
    default: page.AdminSourcesPage,
  })),
)
const AdminVerificationPage = lazy(() =>
  import('@/pages/AdminVerificationPage').then((page) => ({
    default: page.AdminVerificationPage,
  })),
)
const ApplicationTrackingPage = lazy(() =>
  import('@/pages/ApplicationTrackingPage').then((page) => ({
    default: page.ApplicationTrackingPage,
  })),
)
const AppointmentPage = lazy(() =>
  import('@/pages/AppointmentPage').then((page) => ({
    default: page.AppointmentPage,
  })),
)
const ArrivalPlanningPage = lazy(() =>
  import('@/pages/ArrivalPlanningPage').then((page) => ({
    default: page.ArrivalPlanningPage,
  })),
)
const CareerPage = lazy(() =>
  import('@/pages/CareerPage').then((page) => ({
    default: page.CareerPage,
  })),
)
const DashboardPage = lazy(() =>
  import('@/pages/DashboardPage').then((page) => ({
    default: page.DashboardPage,
  })),
)
const DeparturePlanningPage = lazy(() =>
  import('@/pages/DeparturePlanningPage').then((page) => ({
    default: page.DeparturePlanningPage,
  })),
)
const DocumentGeneratorPage = lazy(() =>
  import('@/pages/DocumentGeneratorPage').then((page) => ({
    default: page.DocumentGeneratorPage,
  })),
)
const DocumentPage = lazy(() =>
  import('@/pages/DocumentPage').then((page) => ({
    default: page.DocumentPage,
  })),
)
const DocumentValidationPage = lazy(() =>
  import('@/pages/DocumentValidationPage').then((page) => ({
    default: page.DocumentValidationPage,
  })),
)
const FinancialAssessmentPage = lazy(() =>
  import('@/pages/FinancialAssessmentPage').then((page) => ({
    default: page.FinancialAssessmentPage,
  })),
)
const FinancialPlanningPage = lazy(() =>
  import('@/pages/FinancialPlanningPage').then((page) => ({
    default: page.FinancialPlanningPage,
  })),
)
const ForgotPasswordPage = lazy(() =>
  import('@/pages/ForgotPasswordPage').then((page) => ({
    default: page.ForgotPasswordPage,
  })),
)
const HospitalPage = lazy(() =>
  import('@/pages/HospitalPage').then((page) => ({
    default: page.HospitalPage,
  })),
)
const InterviewPage = lazy(() =>
  import('@/pages/InterviewPage').then((page) => ({
    default: page.InterviewPage,
  })),
)
const PrivacyPage = lazy(() =>
  import('@/pages/LegalPage').then((page) => ({
    default: page.PrivacyPage,
  })),
)
const TermsPage = lazy(() =>
  import('@/pages/LegalPage').then((page) => ({
    default: page.TermsPage,
  })),
)
const LoginPage = lazy(() =>
  import('@/pages/LoginPage').then((page) => ({
    default: page.LoginPage,
  })),
)
const NotFoundPage = lazy(() =>
  import('@/pages/NotFoundPage').then((page) => ({
    default: page.NotFoundPage,
  })),
)
const ProfilePage = lazy(() =>
  import('@/pages/ProfilePage').then((page) => ({
    default: page.ProfilePage,
  })),
)
const ReadinessPage = lazy(() =>
  import('@/pages/ReadinessPage').then((page) => ({
    default: page.ReadinessPage,
  })),
)
const ReadinessReviewPage = lazy(() =>
  import('@/pages/ReadinessReviewPage').then((page) => ({
    default: page.ReadinessReviewPage,
  })),
)
const RegisterPage = lazy(() =>
  import('@/pages/RegisterPage').then((page) => ({
    default: page.RegisterPage,
  })),
)
const ReminderPage = lazy(() =>
  import('@/pages/ReminderPage').then((page) => ({
    default: page.ReminderPage,
  })),
)
const ResetPasswordPage = lazy(() =>
  import('@/pages/ResetPasswordPage').then((page) => ({
    default: page.ResetPasswordPage,
  })),
)
const ScholarshipPage = lazy(() =>
  import('@/pages/ScholarshipPage').then((page) => ({
    default: page.ScholarshipPage,
  })),
)
const SecurityPage = lazy(() =>
  import('@/pages/SecurityPage').then((page) => ({
    default: page.SecurityPage,
  })),
)
const TimelinePage = lazy(() =>
  import('@/pages/TimelinePage').then((page) => ({
    default: page.TimelinePage,
  })),
)
const ToolkitPage = lazy(() =>
  import('@/pages/ToolkitPage').then((page) => ({
    default: page.ToolkitPage,
  })),
)
const UniversityPage = lazy(() =>
  import('@/pages/UniversityPage').then((page) => ({
    default: page.UniversityPage,
  })),
)
const VisaRiskPage = lazy(() =>
  import('@/pages/VisaRiskPage').then((page) => ({
    default: page.VisaRiskPage,
  })),
)

function App() {
  return (
    <PageErrorBoundary>
      <Suspense fallback={<PageSkeleton />}>
        <Routes>
          <Route path="/" element={<LandingPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/reset-password" element={<ResetPasswordPage />} />
          <Route path="/privacy" element={<PrivacyPage />} />
          <Route path="/terms" element={<TermsPage />} />
          <Route path="/careers" element={<CareerPage />} />
          <Route path="/universities" element={<UniversityPage />} />
          <Route path="/scholarships" element={<ScholarshipPage />} />
          <Route path="/hospitals" element={<HospitalPage />} />
          <Route path="/tools" element={<ToolkitPage />} />

          <Route element={<ProtectedRoute />}>
            <Route path="/security" element={<SecurityPage />} />
            <Route element={<ApplicantRoute />}>
              <Route path="/dashboard" element={<DashboardPage />} />
              <Route path="/profile" element={<ProfilePage />} />
              <Route path="/timeline" element={<TimelinePage />} />
              <Route path="/tracking" element={<ApplicationTrackingPage />} />
              <Route path="/financial-plan" element={<FinancialPlanningPage />} />
              <Route
                path="/financial-assessment"
                element={<FinancialAssessmentPage />}
              />
              <Route path="/readiness" element={<ReadinessPage />} />
              <Route
                path="/readiness-review"
                element={<ReadinessReviewPage />}
              />
              <Route path="/visa-risk" element={<VisaRiskPage />} />
              <Route path="/interview" element={<InterviewPage />} />
              <Route path="/departure" element={<DeparturePlanningPage />} />
              <Route path="/arrival" element={<ArrivalPlanningPage />} />
              <Route path="/reminders" element={<ReminderPage />} />
              <Route path="/appointments" element={<AppointmentPage />} />
              <Route path="/documents" element={<DocumentPage />} />
              <Route path="/document-check" element={<DocumentValidationPage />} />
              <Route
                path="/document-generator"
                element={<DocumentGeneratorPage />}
              />
            </Route>
            <Route element={<AdminRoute />}>
              <Route path="/admin" element={<AdminDashboard />} />
              <Route path="/admin/sources" element={<AdminSourcesPage />} />
              <Route
                path="/admin/verification"
                element={<AdminVerificationPage />}
              />
            </Route>
          </Route>

          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </Suspense>
      <CommandPalette />
      <ToastViewport />
      <BackendWakeBanner />
    </PageErrorBoundary>
  )
}

export default App
