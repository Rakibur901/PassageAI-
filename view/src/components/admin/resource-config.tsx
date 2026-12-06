import {
  AirplaneTiltIcon,
  BookOpenIcon,
  BriefcaseIcon,
  BuildingsIcon,
  FirstAidIcon,
  GraduationCapIcon,
  MedalIcon,
} from '@phosphor-icons/react'
import type { ComponentType, ReactNode } from 'react'

import type { AdminResource } from '@/api/admin'
import { Badge } from '@/components/ui/badge'

export type LookupKey = 'universities' | 'hospitals'

export interface LookupOption {
  value: string
  label: string
}

export type Lookups = Record<LookupKey, LookupOption[]>

export type FieldType =
  | 'text'
  | 'textarea'
  | 'number'
  | 'date'
  | 'select'
  | 'boolean'
  | 'tags'
  | 'documents'

export interface FieldDef {
  key: string
  label: string
  type: FieldType
  required?: boolean
  placeholder?: string
  help?: string
  options?: LookupOption[]
  lookup?: LookupKey
  defaultValue?: string
}

export interface ColumnDef {
  key: string
  label: string
  render?: (row: Record<string, unknown>) => ReactNode
}

export interface ResourceConfig {
  key: AdminResource
  label: string
  singular: string
  description: string
  icon: ComponentType<{ className?: string }>
  columns: ColumnDef[]
  fields: FieldDef[]
}

const degreeOptions: LookupOption[] = [
  { value: 'HIGH_SCHOOL', label: 'High school' },
  { value: 'DIPLOMA', label: 'Diploma' },
  { value: 'BACHELOR', label: 'Bachelor' },
  { value: 'MASTER', label: 'Master' },
  { value: 'PHD', label: 'PhD' },
]

const fundingOptions: LookupOption[] = [
  { value: 'FULL', label: 'Full funding' },
  { value: 'PARTIAL', label: 'Partial funding' },
  { value: 'STIPEND', label: 'Stipend' },
]

const demandOptions: LookupOption[] = [
  { value: 'LOW', label: 'Low demand' },
  { value: 'MEDIUM', label: 'Medium demand' },
  { value: 'HIGH', label: 'High demand' },
]

export const documentOptions: LookupOption[] = [
  { value: 'PASSPORT', label: 'Passport' },
  { value: 'TRANSCRIPT', label: 'Transcript' },
  { value: 'CV', label: 'CV' },
  { value: 'SOP', label: 'Statement of purpose' },
  { value: 'RECOMMENDATION_LETTER', label: 'Recommendation letter' },
  { value: 'BANK_STATEMENT', label: 'Bank statement' },
  { value: 'LANGUAGE_CERTIFICATE', label: 'Language certificate' },
  { value: 'VISA_FORM', label: 'Visa form' },
  { value: 'PHOTO', label: 'Photo' },
  { value: 'OTHER', label: 'Other' },
]

function text(value: unknown): string {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  return String(value)
}

function amount(
  row: Record<string, unknown>,
  amountKey: string,
  currencyKey: string,
): string {
  const value = row[amountKey]
  if (typeof value !== 'number') {
    return '—'
  }
  const currency = typeof row[currencyKey] === 'string' ? row[currencyKey] : ''
  const formatted = value.toLocaleString(undefined, { maximumFractionDigits: 2 })
  return `${currency} ${formatted}`.trim()
}

function demandBadge(value: unknown): ReactNode {
  const tone = value === 'HIGH' ? 'success' : value === 'MEDIUM' ? 'brand' : 'neutral'
  return <Badge tone={tone}>{text(value)}</Badge>
}

function activeBadge(value: unknown): ReactNode {
  return value === true ? (
    <Badge tone="success">Active</Badge>
  ) : (
    <Badge tone="neutral">Hidden</Badge>
  )
}

const universityConfig: ResourceConfig = {
  key: 'universities',
  label: 'Universities',
  singular: 'university',
  description: 'Institutions applicants can search, compare and shortlist.',
  icon: GraduationCapIcon,
  columns: [
    { key: 'name', label: 'Name' },
    { key: 'country', label: 'Country' },
    { key: 'city', label: 'City' },
    { key: 'ranking', label: 'Ranking', render: (row) => text(row.ranking) },
    { key: 'active', label: 'Status', render: (row) => activeBadge(row.active) },
  ],
  fields: [
    { key: 'name', label: 'Name', type: 'text', required: true },
    { key: 'country', label: 'Country', type: 'text', required: true },
    { key: 'city', label: 'City', type: 'text', required: true },
    {
      key: 'website',
      label: 'Website',
      type: 'text',
      placeholder: 'https://example.edu',
    },
    { key: 'ranking', label: 'Ranking', type: 'number' },
    { key: 'description', label: 'Description', type: 'textarea' },
    {
      key: 'active',
      label: 'Visible to applicants',
      type: 'boolean',
      defaultValue: 'true',
    },
  ],
}

const programConfig: ResourceConfig = {
  key: 'programs',
  label: 'Programs',
  singular: 'program',
  description: 'Degree programmes, tuition and entry requirements by university.',
  icon: BookOpenIcon,
  columns: [
    { key: 'name', label: 'Program' },
    { key: 'universityName', label: 'University' },
    { key: 'degreeLevel', label: 'Degree' },
    {
      key: 'tuitionPerYear',
      label: 'Tuition / year',
      render: (row) => amount(row, 'tuitionPerYear', 'currency'),
    },
    {
      key: 'applicationDeadline',
      label: 'Deadline',
      render: (row) => text(row.applicationDeadline),
    },
  ],
  fields: [
    {
      key: 'universityId',
      label: 'University',
      type: 'select',
      required: true,
      lookup: 'universities',
    },
    { key: 'name', label: 'Program name', type: 'text', required: true },
    {
      key: 'degreeLevel',
      label: 'Degree level',
      type: 'select',
      required: true,
      options: degreeOptions,
    },
    { key: 'field', label: 'Field', type: 'text', required: true },
    { key: 'durationMonths', label: 'Duration (months)', type: 'number', required: true },
    { key: 'tuitionPerYear', label: 'Tuition per year', type: 'number', required: true },
    { key: 'currency', label: 'Currency', type: 'text', required: true, placeholder: 'GBP' },
    { key: 'minGpa', label: 'Minimum GPA (4.0 scale)', type: 'number' },
    { key: 'minLanguageScore', label: 'Minimum language score', type: 'number' },
    { key: 'intake', label: 'Intake', type: 'text', placeholder: 'September 2027' },
    { key: 'applicationDeadline', label: 'Application deadline', type: 'date' },
  ],
}

const scholarshipConfig: ResourceConfig = {
  key: 'scholarships',
  label: 'Scholarships',
  singular: 'scholarship',
  description: 'Funding opportunities, amounts and deadlines.',
  icon: MedalIcon,
  columns: [
    { key: 'name', label: 'Scholarship' },
    { key: 'provider', label: 'Provider' },
    { key: 'fundingType', label: 'Funding' },
    {
      key: 'amount',
      label: 'Amount',
      render: (row) => amount(row, 'amount', 'currency'),
    },
    { key: 'deadline', label: 'Deadline', render: (row) => text(row.deadline) },
  ],
  fields: [
    { key: 'name', label: 'Name', type: 'text', required: true },
    { key: 'provider', label: 'Provider', type: 'text', required: true },
    { key: 'country', label: 'Country', type: 'text', required: true },
    {
      key: 'universityId',
      label: 'University (optional)',
      type: 'select',
      lookup: 'universities',
      help: 'Leave empty for a scholarship open to any university.',
    },
    {
      key: 'fundingType',
      label: 'Funding type',
      type: 'select',
      required: true,
      options: fundingOptions,
    },
    { key: 'amount', label: 'Amount', type: 'number', required: true },
    { key: 'currency', label: 'Currency', type: 'text', required: true, placeholder: 'GBP' },
    {
      key: 'degreeLevel',
      label: 'Degree level',
      type: 'select',
      required: true,
      options: degreeOptions,
    },
    { key: 'eligibility', label: 'Eligibility', type: 'textarea' },
    { key: 'deadline', label: 'Deadline', type: 'date', required: true },
    { key: 'link', label: 'Link', type: 'text', placeholder: 'https://example.org' },
  ],
}

const occupationConfig: ResourceConfig = {
  key: 'occupations',
  label: 'Occupations',
  singular: 'occupation',
  description: 'Careers, required skills and demand by country.',
  icon: BriefcaseIcon,
  columns: [
    { key: 'title', label: 'Occupation' },
    { key: 'country', label: 'Country' },
    { key: 'demandLevel', label: 'Demand', render: (row) => demandBadge(row.demandLevel) },
    {
      key: 'averageSalary',
      label: 'Average salary',
      render: (row) => amount(row, 'averageSalary', 'currency'),
    },
  ],
  fields: [
    { key: 'title', label: 'Title', type: 'text', required: true },
    { key: 'code', label: 'Code', type: 'text', placeholder: 'SOC-15-1252' },
    { key: 'description', label: 'Description', type: 'textarea' },
    {
      key: 'requiredSkills',
      label: 'Required skills',
      type: 'tags',
      help: 'Comma separated, for example: Java, SQL, Docker',
    },
    {
      key: 'minQualification',
      label: 'Minimum qualification',
      type: 'select',
      required: true,
      options: degreeOptions,
    },
    {
      key: 'demandLevel',
      label: 'Demand level',
      type: 'select',
      required: true,
      options: demandOptions,
    },
    { key: 'averageSalary', label: 'Average salary', type: 'number' },
    { key: 'currency', label: 'Currency', type: 'text', placeholder: 'USD' },
    { key: 'country', label: 'Country', type: 'text', required: true },
  ],
}

const hospitalConfig: ResourceConfig = {
  key: 'hospitals',
  label: 'Hospitals',
  singular: 'hospital',
  description: 'Hospitals and clinics applicants can search by city.',
  icon: FirstAidIcon,
  columns: [
    { key: 'name', label: 'Name' },
    { key: 'country', label: 'Country' },
    { key: 'city', label: 'City' },
  ],
  fields: [
    { key: 'name', label: 'Name', type: 'text', required: true },
    { key: 'country', label: 'Country', type: 'text', required: true },
    { key: 'city', label: 'City', type: 'text', required: true },
    { key: 'address', label: 'Address', type: 'text' },
    {
      key: 'website',
      label: 'Website',
      type: 'text',
      placeholder: 'https://example.org',
    },
  ],
}

const departmentConfig: ResourceConfig = {
  key: 'departments',
  label: 'Departments',
  singular: 'department',
  description: 'Clinical departments and the services each one offers.',
  icon: BuildingsIcon,
  columns: [
    { key: 'name', label: 'Department' },
    { key: 'hospitalName', label: 'Hospital' },
  ],
  fields: [
    {
      key: 'hospitalId',
      label: 'Hospital',
      type: 'select',
      required: true,
      lookup: 'hospitals',
    },
    { key: 'name', label: 'Name', type: 'text', required: true },
    { key: 'description', label: 'Description', type: 'textarea' },
    {
      key: 'services',
      label: 'Services',
      type: 'textarea',
      help: 'Comma separated list of services.',
    },
  ],
}

const visaRequirementConfig: ResourceConfig = {
  key: 'visa-requirements',
  label: 'Visa rules',
  singular: 'visa requirement',
  description: 'Proof of funds, documents and processing times by country.',
  icon: AirplaneTiltIcon,
  columns: [
    { key: 'country', label: 'Country' },
    { key: 'visaType', label: 'Visa type' },
    {
      key: 'minFundsPerYear',
      label: 'Minimum funds',
      render: (row) => amount(row, 'minFundsPerYear', 'currency'),
    },
    {
      key: 'processingTimeDays',
      label: 'Processing',
      render: (row) => (row.processingTimeDays ? `${row.processingTimeDays} days` : '—'),
    },
  ],
  fields: [
    { key: 'country', label: 'Country', type: 'text', required: true },
    { key: 'visaType', label: 'Visa type', type: 'text', required: true },
    { key: 'minFundsPerYear', label: 'Minimum funds per year', type: 'number' },
    { key: 'currency', label: 'Currency', type: 'text', placeholder: 'GBP' },
    {
      key: 'requiredDocuments',
      label: 'Required documents',
      type: 'documents',
    },
    { key: 'processingTimeDays', label: 'Processing time (days)', type: 'number' },
    {
      key: 'interviewRequired',
      label: 'Interview required',
      type: 'boolean',
      defaultValue: 'false',
    },
    { key: 'notes', label: 'Notes', type: 'textarea' },
  ],
}

export const RESOURCE_CONFIGS: Record<AdminResource, ResourceConfig> = {
  universities: universityConfig,
  programs: programConfig,
  scholarships: scholarshipConfig,
  occupations: occupationConfig,
  hospitals: hospitalConfig,
  departments: departmentConfig,
  'visa-requirements': visaRequirementConfig,
}

export const RESOURCE_LIST: ResourceConfig[] = Object.values(RESOURCE_CONFIGS)
