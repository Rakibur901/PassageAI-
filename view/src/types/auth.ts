export type Role = 'APPLICANT' | 'ADMIN'

export interface User {
  id: string
  email: string
  role: Role
  createdAt: string
}

export interface AuthResponse {
  token: string
  tokenType: string
  user: User
}

export interface RegisterPayload {
  email: string
  password: string
}

export interface LoginPayload {
  email: string
  password: string
}
