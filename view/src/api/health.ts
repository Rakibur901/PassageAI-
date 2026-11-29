import { api } from './client'

export async function getHealth(): Promise<string> {
  const res = await api.get<string>('/health')
  return res.data
}