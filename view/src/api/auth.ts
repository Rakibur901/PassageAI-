import { api } from './client'
import type {
  AuthResponse,
  ForgotPasswordPayload,
  LoginPayload,
  MessageResponse,
  RegisterPayload,
  ResetPasswordPayload,
  User,
} from '@/types/auth'

export async function register(payload: RegisterPayload): Promise<AuthResponse> {
  const { data } = await api.post<AuthResponse>('/auth/register', payload)
  return data
}

export async function login(payload: LoginPayload): Promise<AuthResponse> {
  const { data } = await api.post<AuthResponse>('/auth/login', payload)
  return data
}

export async function forgotPassword(
  payload: ForgotPasswordPayload,
): Promise<MessageResponse> {
  const { data } = await api.post<MessageResponse>(
    '/auth/forgot-password',
    payload,
  )
  return data
}

export async function resetPassword(
  payload: ResetPasswordPayload,
): Promise<MessageResponse> {
  const { data } = await api.post<MessageResponse>(
    '/auth/reset-password',
    payload,
  )
  return data
}

export async function getMe(): Promise<User> {
  const { data } = await api.get<User>('/users/me')
  return data
}

export async function changePassword(payload: {
  currentPassword: string
  newPassword: string
}): Promise<AuthResponse> {
  const { data } = await api.post<AuthResponse>('/users/me/password', payload)
  return data
}

export async function exportMyData(): Promise<Blob> {
  const { data } = await api.get<Blob>('/users/me/export', {
    responseType: 'blob',
  })
  return data
}

export async function deleteMyAccount(currentPassword: string): Promise<void> {
  await api.delete('/users/me', {
    data: { currentPassword },
  })
}
