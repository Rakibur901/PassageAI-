import { CircleNotchIcon } from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router-dom'

import { resetPassword } from '@/api/auth'
import { getApiErrorMessage } from '@/api/errors'
import { AuthPageLayout } from '@/components/auth/AuthPageLayout'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

export function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token')?.trim() ?? ''

  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setSuccess(null)

    if (!token) {
      setError('This reset link is missing a token. Request a new one.')
      return
    }
    if (newPassword.length < 8) {
      setError('Password must be at least 8 characters long.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }

    setIsSubmitting(true)
    try {
      const response = await resetPassword({ token, newPassword })
      setSuccess(response.message)
      setNewPassword('')
      setConfirmPassword('')
    } catch (submitError) {
      setError(
        getApiErrorMessage(submitError, 'Unable to update your password.'),
      )
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <AuthPageLayout
      title="Choose a new password"
      description="Pick a strong password of at least 8 characters."
      footer={
        <>
          Need a fresh link?{' '}
          <Link
            to="/forgot-password"
            className="text-primary font-semibold underline-offset-4 hover:underline"
          >
            Request another reset
          </Link>
        </>
      }
    >
      {success ? (
        <div className="space-y-5">
          <Alert variant="success">{success}</Alert>
          <Button size="lg" className="w-full" asChild>
            <Link to="/login">Log in with new password</Link>
          </Button>
        </div>
      ) : !token ? (
        <div className="space-y-5">
          <Alert variant="destructive">
            This reset link is missing a token or was copied incompletely.
          </Alert>
          <Button size="lg" variant="outline" className="w-full" asChild>
            <Link to="/forgot-password">Request a new reset link</Link>
          </Button>
        </div>
      ) : (
        <form className="space-y-5" onSubmit={handleSubmit}>
          {error ? <Alert variant="destructive">{error}</Alert> : null}

          <div className="space-y-2">
            <Label htmlFor="new-password">New password</Label>
            <Input
              id="new-password"
              type="password"
              autoComplete="new-password"
              minLength={8}
              maxLength={72}
              value={newPassword}
              onChange={(event) => setNewPassword(event.target.value)}
              required
            />
          </div>

          <div className="space-y-2">
            <Label htmlFor="confirm-password">Confirm new password</Label>
            <Input
              id="confirm-password"
              type="password"
              autoComplete="new-password"
              minLength={8}
              maxLength={72}
              value={confirmPassword}
              onChange={(event) => setConfirmPassword(event.target.value)}
              required
            />
          </div>

          <Button type="submit" size="lg" className="w-full" disabled={isSubmitting}>
            {isSubmitting ? (
              <>
                <CircleNotchIcon className="size-4 animate-spin" />
                Updating password
              </>
            ) : (
              'Update password'
            )}
          </Button>
        </form>
      )}
    </AuthPageLayout>
  )
}
