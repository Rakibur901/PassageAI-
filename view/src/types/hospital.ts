export interface Department {
  id: string
  hospitalId: string
  hospitalName: string
  name: string
  description: string | null
  services: string | null
  createdAt: string
  updatedAt: string
}

export interface HospitalSummary {
  id: string
  name: string
  country: string
  city: string
  address: string | null
  website: string | null
  departmentCount: number
  createdAt: string
  updatedAt: string
}

export interface HospitalDetail {
  id: string
  name: string
  country: string
  city: string
  address: string | null
  website: string | null
  departments: Department[]
  createdAt: string
  updatedAt: string
}

export interface HospitalFilters {
  countries: string[]
  cities: string[]
  departments: string[]
}
