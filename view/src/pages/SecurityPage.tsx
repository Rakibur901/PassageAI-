import {
  CheckCircleIcon,
  CircleNotchIcon,
  DownloadSimpleIcon,
  KeyIcon,
  LockKeyIcon,
  ShieldCheckIcon,
  TrashIcon,
  WarningCircleIcon,
} from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'

import {
  changePassword,
  deleteMyAccount,
  exportMyData,
} from '@/api/auth'
import { getApiErrorMessage } from '@/api/errors'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { persistAuth } from '@/context/auth-context'
import { useAuth } from '@/hooks/useAuth'

const securityProtections = [
  {
    title: 'BCrypt password hashing',
    detail: 'Passwords are salted and hashed; plaintext is never stored or logged.',
  },
  {
    title: 'Instant session revocation',
    detail: 'Changing or resetting your password immediately invalidates all prior tokens.',
  },
  {
    title: 'Zero-upload document checks',
    detail: 'Passports, NIDs, photos, and bank files are verified locally in your browser—0 bytes uploaded.',
  },
  {
    title: 'Minimized AI payloads',
    detail: 'AI tools receive only the task context needed—never credentials or unrelated files.',
  },
]

export function SecurityPage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [passwordError, setPasswordError] = useState<string | null>(null)
  const [passwordSuccess, setPasswordSuccess] = useState<string | null>(null)
  const [isUpdatingPassword, setIsUpdatingPassword] = useState(false)

  const [isExporting, setIsExporting] = useState(false)
  const [exportError, setExportError] = useState<string | null>(null)
  const [exportSuccess, setExportSuccess] = useState<string | null>(null)

  const [deletePassword, setDeletePassword] = useState('')
  const [deleteConfirmText, setDeleteConfirmText] = useState('')
  const [deleteError, setDeleteError] = useState<string | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)

  async function handlePasswordChange(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPasswordError(null)
    setPasswordSuccess(null)

    if (newPassword.length < 8) {
      setPasswordError('New password must be at least 8 characters long.')
      return
    }
    if (!/[A-Za-z]/.test(newPassword) || !/\d/.test(newPassword)) {
      setPasswordError('New password must include at least one letter and one number.')
      return
    }
    if (newPassword !== confirmPassword) {
      setPasswordError('New passwords do not match.')
      return
    }

    setIsUpdatingPassword(true)
    try {
      const auth = await changePassword({ currentPassword, newPassword })
      persistAuth(auth)
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
      setPasswordSuccess(
        'Password updated. All other active sessions have been signed out automatically.',
      )
    } catch (error) {
      setPasswordError(
        getApiErrorMessage(error, 'Unable to update your password.'),
      )
    } finally {
      setIsUpdatingPassword(false)
    }
  }

  async function handleExport() {
    setExportError(null)
    setExportSuccess(null)
    setIsExporting(true)

    try {
      const blob = await exportMyData()
      const url = window.URL.createObjectURL(blob)
      const anchor = document.createElement('a')
      anchor.href = url
      anchor.download = 'passageai-my-data.json'
      document.body.appendChild(anchor)
      anchor.click()
      anchor.remove()
      window.URL.revokeObjectURL(url)
      setExportSuccess('Your personal data archive (passageai-my-data.json) has been downloaded.')
    } catch (error) {
      setExportError(
        getApiErrorMessage(error, 'Unable to export your data right now.'),
      )
    } finally {
      setIsExporting(false)
    }
  }

  async function handleDeleteAccount(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setDeleteError(null)

    if (deleteConfirmText.trim() !== 'DELETE') {
      setDeleteError('Type DELETE in all capitals to confirm permanent account removal.')
      return
    }

    setIsDeleting(true)
    try {
      await deleteMyAccount(deletePassword)
      logout()
      navigate('/', { replace: true })
    } catch (error) {
      setDeleteError(
        getApiErrorMessage(error, 'Unable to delete your account.'),
      )
    } finally {
      setIsDeleting(false)
    }
  }

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-4xl space-y-8 px-4 py-10 sm:px-6">
        <header className="space-y-2">
          <Badge tone="brand">
            <ShieldCheckIcon weight="fill" className="size-3.5" />
            Account protection
          </Badge>
          <h1 className="heading-3">Security &amp; Privacy</h1>
          <p className="body-3 text-muted-foreground max-w-2xl">
            Manage your password, revoke older sessions, export a portable copy of your
            data, or permanently erase your account and uploaded files.
          </p>
        </header>

        {/* Active safeguards */}
        <div className="grid gap-3 sm:grid-cols-2">
          {securityProtections.map((item) => (
            <div
              key={item.title}
              className="bg-card flex items-start gap-3 rounded-2xl border border-border/80 p-4"
            >
              <CheckCircleIcon
                weight="fill"
                className="text-success mt-0.5 size-5 shrink-0"
              />
              <div>
                <p className="title-4">{item.title}</p>
                <p className="caption-5 text-muted-foreground mt-0.5">{item.detail}</p>
              </div>
            </div>
          ))}
        </div>

        {/* Change Password */}
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2.5">
              <span className="bg-brand-50 text-brand-600 flex size-9 items-center justify-center rounded-xl">
                <KeyIcon weight="duotone" className="size-5" />
              </span>
              <div>
                <CardTitle>Change password</CardTitle>
                <CardDescription>
                  Use at least 8 characters with letters and numbers. All other devices will
                  be signed out immediately.
                </CardDescription>
              </div>
            </div>
          </CardHeader>
          <CardContent>
            <form className="max-w-md space-y-4" onSubmit={handlePasswordChange}>
              {passwordError ? (
                <Alert variant="destructive">{passwordError}</Alert>
              ) : null}
              {passwordSuccess ? (
                <Alert variant="success">{passwordSuccess}</Alert>
              ) : null}

              <div className="space-y-1.5">
                <Label htmlFor="current-password">Current password</Label>
                <Input
                  id="current-password"
                  type="password"
                  autoComplete="current-password"
                  value={currentPassword}
                  onChange={(event) => setCurrentPassword(event.target.value)}
                  required
                />
              </div>

              <div className="space-y-1.5">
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

              <div className="space-y-1.5">
                <Label htmlFor="confirm-new-password">Confirm new password</Label>
                <Input
                  id="confirm-new-password"
                  type="password"
                  autoComplete="new-password"
                  minLength={8}
                  maxLength={72}
                  value={confirmPassword}
                  onChange={(event) => setConfirmPassword(event.target.value)}
                  required
                />
              </div>

              <Button type="submit" disabled={isUpdatingPassword}>
                {isUpdatingPassword ? (
                  <>
                    <CircleNotchIcon className="size-4 animate-spin" />
                    Updating password
                  </>
                ) : (
                  <>
                    <LockKeyIcon className="size-4" />
                    Update password
                  </>
                )}
              </Button>
            </form>
          </CardContent>
        </Card>

        {/* Export Personal Data */}
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2.5">
              <span className="flex size-9 items-center justify-center rounded-xl bg-sky-500/12 text-sky-600 dark:text-sky-400">
                <DownloadSimpleIcon weight="duotone" className="size-5" />
              </span>
              <div>
                <CardTitle>Export your data</CardTitle>
                <CardDescription>
                  Download a structured JSON archive of your account details, profile,
                  education, work history, language tests, documents metadata, and applications.
                </CardDescription>
              </div>
            </div>
          </CardHeader>
          <CardContent className="space-y-4">
            {exportError ? <Alert variant="destructive">{exportError}</Alert> : null}
            {exportSuccess ? <Alert variant="success">{exportSuccess}</Alert> : null}
            <Button
              type="button"
              variant="outline"
              onClick={handleExport}
              disabled={isExporting}
            >
              {isExporting ? (
                <>
                  <CircleNotchIcon className="size-4 animate-spin" />
                  Preparing export
                </>
              ) : (
                <>
                  <DownloadSimpleIcon className="size-4" />
                  Download my data (JSON)
                </>
              )}
            </Button>
          </CardContent>
        </Card>

        {/* Permanent Account Deletion */}
        {user?.role !== 'ADMIN' ? (
          <Card className="border-destructive/35">
            <CardHeader>
              <div className="flex items-center gap-2.5">
                <span className="bg-destructive/10 text-destructive flex size-9 items-center justify-center rounded-xl">
                  <WarningCircleIcon weight="duotone" className="size-5" />
                </span>
                <div>
                  <CardTitle className="text-destructive">
                    Permanently delete account
                  </CardTitle>
                  <CardDescription>
                    This permanently deletes your profile, applications, AI drafts,
                    reminders, and every uploaded document file. This action cannot be undone.
                  </CardDescription>
                </div>
              </div>
            </CardHeader>
            <CardContent>
              <form className="max-w-md space-y-4" onSubmit={handleDeleteAccount}>
                {deleteError ? (
                  <Alert variant="destructive">{deleteError}</Alert>
                ) : null}

                <div className="space-y-1.5">
                  <Label htmlFor="delete-password">Current password</Label>
                  <Input
                    id="delete-password"
                    type="password"
                    autoComplete="current-password"
                    value={deletePassword}
                    onChange={(event) => setDeletePassword(event.target.value)}
                    required
                  />
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="delete-confirm">
                    Type <span className="font-semibold">DELETE</span> to confirm
                  </Label>
                  <Input
                    id="delete-confirm"
                    value={deleteConfirmText}
                    onChange={(event) => setDeleteConfirmText(event.target.value)}
                    placeholder="DELETE"
                    required
                  />
                </div>

                <Button type="submit" variant="destructive" disabled={isDeleting}>
                  {isDeleting ? (
                    <>
                      <CircleNotchIcon className="size-4 animate-spin" />
                      Deleting account
                    </>
                  ) : (
                    <>
                      <TrashIcon className="size-4" />
                      Delete my account permanently
                    </>
                  )}
                </Button>
              </form>
            </CardContent>
          </Card>
        ) : null}
      </section>
    </main>
  )
}
