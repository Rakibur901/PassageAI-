import { Route, Routes } from 'react-router-dom'

import { AdminDashboard } from '@/pages/AdminDashboard'
import { ApplicationTrackingPage } from '@/pages/ApplicationTrackingPage'
import { AppointmentPage } from '@/pages/AppointmentPage'
import { CareerPage } from '@/pages/CareerPage'
import { DashboardPage } from '@/pages/DashboardPage'
import { DocumentGeneratorPage } from '@/pages/DocumentGeneratorPage'
import { DocumentPage } from '@/pages/DocumentPage'
import { DocumentValidationPage } from '@/pages/DocumentValidationPage'
import { FinancialAssessmentPage } from '@/pages/FinancialAssessmentPage'
import { FinancialPlanningPage } from '@/pages/FinancialPlanningPage'
import { HospitalPage } from '@/pages/HospitalPage'
import { InterviewPage } from '@/pages/InterviewPage'
import { LandingPage } from '@/pages/LandingPage'
import { PrivacyPage, TermsPage } from '@/pages/LegalPage'
import { LoginPage } from '@/pages/LoginPage'
import { NotFoundPage } from '@/pages/NotFoundPage'
import { ProfilePage } from '@/pages/ProfilePage'
import { ReadinessPage } from '@/pages/ReadinessPage'
import { RegisterPage } from '@/pages/RegisterPage'
import { ReminderPage } from '@/pages/ReminderPage'
import { ScholarshipPage } from '@/pages/ScholarshipPage'
import { TimelinePage } from '@/pages/TimelinePage'
import { UniversityPage } from '@/pages/UniversityPage'
import { VisaRiskPage } from '@/pages/VisaRiskPage'
import { AdminRoute } from '@/routes/AdminRoute'
import { ApplicantRoute } from '@/routes/ApplicantRoute'
import { ProtectedRoute } from '@/routes/ProtectedRoute'

function App() {
  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/privacy" element={<PrivacyPage />} />
      <Route path="/terms" element={<TermsPage />} />

      <Route element={<ProtectedRoute />}>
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
          <Route path="/visa-risk" element={<VisaRiskPage />} />
          <Route path="/interview" element={<InterviewPage />} />
          <Route path="/reminders" element={<ReminderPage />} />
          <Route path="/appointments" element={<AppointmentPage />} />
          <Route path="/documents" element={<DocumentPage />} />
          <Route path="/document-check" element={<DocumentValidationPage />} />
          <Route
            path="/document-generator"
            element={<DocumentGeneratorPage />}
          />
        </Route>
        <Route path="/careers" element={<CareerPage />} />
        <Route path="/universities" element={<UniversityPage />} />
        <Route path="/scholarships" element={<ScholarshipPage />} />
        <Route path="/hospitals" element={<HospitalPage />} />
        <Route element={<AdminRoute />}>
          <Route path="/admin" element={<AdminDashboard />} />
        </Route>
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}

export default App
