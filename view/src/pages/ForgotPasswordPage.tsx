import { CircleNotchIcon } from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'

import { forgotPassword } from '@/api/auth'
import { getApiErrorMessage } from '@/api/errors'
import { AuthPageLayout } from '@/components/auth/AuthPageLayout'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

export function ForgotPasswordPage() {
  const [email, setEmail] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setSuccess(null)
    setIsSubmitting(true)

    try {
      const response = await forgotPassword({ email })
      setSuccess(response.message)
    } catch (submitError) {
      setError(
        getApiErrorMessage(submitError, 'Unable to send a reset link right now.'),
      )
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <AuthPageLayout
      title="Reset your password"
      description="Enter the email on your account and we will send a single-use reset link."
      footer={
        <>
          Remembered your password?{' '}
          <Link
            to="/login"
            className="text-primary font-semibold underline-offset-4 hover:underline"
          >
            Back to log in
          </Link>
        </>
      }
    >
      <form className="space-y-5" onSubmit={handleSubmit}>
        {error ? <Alert variant="destructive">{error}</Alert> : null}
        {success ? <Alert variant="success">{success}</Alert> : null}

        <div className="space-y-2">
          <Label htmlFor="email">Email</Label>
          <Input
            id="email"
            type="email"
            autoComplete="email"
            placeholder="you@example.com"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            required
          />
        </div>

        <Button type="submit" size="lg" className="w-full" disabled={isSubmitting}>
          {isSubmitting ? (
            <>
              <CircleNotchIcon className="size-4 animate-spin" />
              Sending link
            </>
          ) : (
            'Send reset link'
          )}
        </Button>
      </form>
    </AuthPageLayout>
  )
}
