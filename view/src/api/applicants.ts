import { api } from './client'
import type {
  ApplicantProfile,
  EducationPayload,
  LanguageTestPayload,
  StandardizedTestPayload,
  UpdateProfilePayload,
  WorkExperiencePayload,
} from '@/types/applicant'

export async function getMyProfile(): Promise<ApplicantProfile> {
  const { data } = await api.get<ApplicantProfile>('/applicants/me')
  return data
}

export async function saveMyProfile(
  payload: UpdateProfilePayload,
): Promise<ApplicantProfile> {
  const { data } = await api.put<ApplicantProfile>('/applicants/me', payload)
  return data
}

export async function addEducation(
  payload: EducationPayload,
): Promise<ApplicantProfile> {
  const { data } = await api.post<ApplicantProfile>(
    '/applicants/me/educations',
    payload,
  )
  return data
}

export async function updateEducation(
  id: string,
  payload: EducationPayload,
): Promise<ApplicantProfile> {
  const { data } = await api.put<ApplicantProfile>(
    `/applicants/me/educations/${id}`,
    payload,
  )
  return data
}

export async function deleteEducation(id: string): Promise<void> {
  await api.delete(`/applicants/me/educations/${id}`)
}

export async function addWorkExperience(
  payload: WorkExperiencePayload,
): Promise<ApplicantProfile> {
  const { data } = await api.post<ApplicantProfile>(
    '/applicants/me/work-experiences',
    payload,
  )
  return data
}

export async function updateWorkExperience(
  id: string,
  payload: WorkExperiencePayload,
): Promise<ApplicantProfile> {
  const { data } = await api.put<ApplicantProfile>(
    `/applicants/me/work-experiences/${id}`,
    payload,
  )
  return data
}

export async function deleteWorkExperience(id: string): Promise<void> {
  await api.delete(`/applicants/me/work-experiences/${id}`)
}

export async function addLanguageTest(
  payload: LanguageTestPayload,
): Promise<ApplicantProfile> {
  const { data } = await api.post<ApplicantProfile>(
    '/applicants/me/language-tests',
    payload,
  )
  return data
}

export async function updateLanguageTest(
  id: string,
  payload: LanguageTestPayload,
): Promise<ApplicantProfile> {
  const { data } = await api.put<ApplicantProfile>(
    `/applicants/me/language-tests/${id}`,
    payload,
  )
  return data
}

export async function deleteLanguageTest(id: string): Promise<void> {
  await api.delete(`/applicants/me/language-tests/${id}`)
}

export async function addStandardizedTest(
  payload: StandardizedTestPayload,
): Promise<ApplicantProfile> {
  const { data } = await api.post<ApplicantProfile>(
    '/applicants/me/standardized-tests',
    payload,
  )
  return data
}

export async function updateStandardizedTest(
  id: string,
  payload: StandardizedTestPayload,
): Promise<ApplicantProfile> {
  const { data } = await api.put<ApplicantProfile>(
    `/applicants/me/standardized-tests/${id}`,
    payload,
  )
  return data
}

export async function deleteStandardizedTest(id: string): Promise<void> {
  await api.delete(`/applicants/me/standardized-tests/${id}`)
}
