import { createContext } from 'react'

import { TOKEN_STORAGE_KEY } from '@/api/client'
import type {
  AuthResponse,
  LoginPayload,
  RegisterPayload,
  User,
} from '@/types/auth'

export interface AuthContextValue {
  user: User | null
  token: string | null
  isAuthenticated: boolean
  isLoading: boolean
  login: (payload: LoginPayload) => Promise<User>
  register: (payload: RegisterPayload) => Promise<User>
  logout: () => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function persistAuth(auth: AuthResponse) {
  localStorage.setItem(TOKEN_STORAGE_KEY, auth.token)
  return auth.user
}
