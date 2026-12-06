import {
  useCallback,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'

import {
  getMe,
  login as loginRequest,
  register as registerRequest,
} from '@/api/auth'
import { TOKEN_STORAGE_KEY, UNAUTHORIZED_EVENT } from '@/api/client'
import {
  AuthContext,
  persistAuth,
  type AuthContextValue,
} from '@/context/auth-context'
import type { LoginPayload, RegisterPayload, User } from '@/types/auth'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() =>
    localStorage.getItem(TOKEN_STORAGE_KEY),
  )
  const [user, setUser] = useState<User | null>(null)
  const [isLoading, setIsLoading] = useState(() =>
    Boolean(localStorage.getItem(TOKEN_STORAGE_KEY)),
  )

  useEffect(() => {
    if (!token || user) {
      return
    }

    let active = true

    getMe()
      .then((me) => {
        if (active) {
          setUser(me)
        }
      })
      .catch(() => {
        if (active) {
          localStorage.removeItem(TOKEN_STORAGE_KEY)
          setToken(null)
          setUser(null)
        }
      })
      .finally(() => {
        if (active) {
          setIsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [token, user])

  useEffect(() => {
    const handleUnauthorized = () => {
      localStorage.removeItem(TOKEN_STORAGE_KEY)
      setToken(null)
      setUser(null)
      setIsLoading(false)
    }

    window.addEventListener(UNAUTHORIZED_EVENT, handleUnauthorized)
    return () => {
      window.removeEventListener(UNAUTHORIZED_EVENT, handleUnauthorized)
    }
  }, [])

  const login = useCallback(async (payload: LoginPayload) => {
    const auth = await loginRequest(payload)
    const loggedInUser = persistAuth(auth)
    setToken(auth.token)
    setUser(loggedInUser)
    setIsLoading(false)
    return loggedInUser
  }, [])

  const register = useCallback(async (payload: RegisterPayload) => {
    const auth = await registerRequest(payload)
    const registeredUser = persistAuth(auth)
    setToken(auth.token)
    setUser(registeredUser)
    setIsLoading(false)
    return registeredUser
  }, [])

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_STORAGE_KEY)
    setToken(null)
    setUser(null)
    setIsLoading(false)
  }, [])

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      token,
      isAuthenticated: Boolean(token),
      isLoading,
      login,
      register,
      logout,
    }),
    [user, token, isLoading, login, register, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
