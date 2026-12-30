export interface OfficialCountrySource {
  country: string
  visaName: string
  authority: string
  portalUrl: string
  scholarshipName: string
  scholarshipUrl: string
}

/**
 * Verified official government immigration portals and national scholarship
 * hubs matching `ai-service/app/knowledge.py`. Prompts ground AI guidance in
 * these frameworks so users receive accurate, non-fabricated direction.
 */
export const OFFICIAL_COUNTRY_SOURCES: OfficialCountrySource[] = [
  {
    country: 'United Kingdom',
    visaName: 'Student Visa',
    authority: 'UKVI',
    portalUrl: 'https://www.gov.uk/student-visa',
    scholarshipName: 'Chevening',
    scholarshipUrl: 'https://www.chevening.org/',
  },
  {
    country: 'United States',
    visaName: 'F-1 Student Visa',
    authority: 'Dept. of State',
    portalUrl: 'https://travel.state.gov/',
    scholarshipName: 'Fulbright',
    scholarshipUrl: 'https://foreign.fulbrightonline.org/',
  },
  {
    country: 'Canada',
    visaName: 'Study Permit',
    authority: 'IRCC',
    portalUrl:
      'https://www.canada.ca/en/immigration-refugees-citizenship/services/study-canada/study-permit.html',
    scholarshipName: 'EduCanada',
    scholarshipUrl:
      'https://www.educanada.ca/scholarships-bourses/index.aspx?lang=eng',
  },
  {
    country: 'Australia',
    visaName: 'Student Visa (500)',
    authority: 'Home Affairs',
    portalUrl:
      'https://immi.homeaffairs.gov.au/visas/getting-a-visa/visa-listing/student-500',
    scholarshipName: 'Australia Awards',
    scholarshipUrl: 'https://www.dfat.gov.au/people-to-people/australia-awards',
  },
  {
    country: 'Germany',
    visaName: 'National Study Visa',
    authority: 'Federal Foreign Office',
    portalUrl: 'https://digital.diplo.de/',
    scholarshipName: 'DAAD',
    scholarshipUrl: 'https://www.daad.de/en/studying-in-germany/scholarships/',
  },
  {
    country: 'Netherlands',
    visaName: 'MVV Study Permit',
    authority: 'IND',
    portalUrl: 'https://ind.nl/en/study',
    scholarshipName: 'NL Scholarship',
    scholarshipUrl: 'https://www.studyinnl.org/finances/nl-scholarship',
  },
  {
    country: 'Sweden',
    visaName: 'Study Residence Permit',
    authority: 'Migrationsverket',
    portalUrl:
      'https://www.migrationsverket.se/English/Private-individuals/Studying-in-sweden.html',
    scholarshipName: 'Swedish Institute',
    scholarshipUrl: 'https://si.se/en/apply/scholarships/',
  },
  {
    country: 'Finland',
    visaName: 'Student Residence Permit',
    authority: 'Migri',
    portalUrl: 'https://migri.fi/en/study-in-finland',
    scholarshipName: 'Study in Finland',
    scholarshipUrl: 'https://www.studyinfinland.fi/scholarships',
  },
  {
    country: 'Switzerland',
    visaName: 'Student Visa (Type D)',
    authority: 'SEM',
    portalUrl: 'https://www.swiss-visa.ch',
    scholarshipName: 'Swiss Excellence',
    scholarshipUrl:
      'https://www.sbfi.admin.ch/sbfi/en/home/education/scholarships-and-grants/swiss-government-excellence-scholarships.html',
  },
  {
    country: 'Ireland',
    visaName: 'Long Stay Study (D)',
    authority: 'Irish Immigration',
    portalUrl: 'https://www.irishimmigration.ie/coming-to-study-in-ireland/',
    scholarshipName: 'GOI-IES',
    scholarshipUrl: 'https://hea.ie/policy/internationalisation/goi-ies/',
  },
  {
    country: 'Singapore',
    visaName: "Student's Pass (STP)",
    authority: 'ICA',
    portalUrl: 'https://www.ica.gov.sg/',
    scholarshipName: 'SINGA',
    scholarshipUrl:
      'https://www.a-star.edu.sg/Scholarships/for-graduate-studies/singapore-international-graduate-award-singa',
  },
  {
    country: 'Japan',
    visaName: 'Student Visa (CoE)',
    authority: 'MOFA',
    portalUrl: 'https://www.mofa.go.jp/j_info/visit/visa/',
    scholarshipName: 'MEXT',
    scholarshipUrl: 'https://www.studyinjapan.go.jp/en/planning/scholarships/',
  },
  {
    country: 'South Korea',
    visaName: 'D-2 Student Visa',
    authority: 'Korea Visa Portal',
    portalUrl: 'https://www.visa.go.kr',
    scholarshipName: 'GKS',
    scholarshipUrl: 'https://www.studyinkorea.go.kr/',
  },
  {
    country: 'Malaysia',
    visaName: 'Student Pass (EMGS)',
    authority: 'EMGS',
    portalUrl: 'https://visa.educationmalaysia.gov.my',
    scholarshipName: 'MIS',
    scholarshipUrl: 'https://biasiswa.mohe.gov.my/INTER/index.php',
  },
  {
    country: 'New Zealand',
    visaName: 'Student Visa',
    authority: 'Immigration NZ',
    portalUrl: 'https://www.immigration.govt.nz/new-zealand-visas',
    scholarshipName: 'Manaaki NZ',
    scholarshipUrl: 'https://www.nzscholarships.govt.nz/',
  },
  {
    country: 'France',
    visaName: 'VLS-TS Study Visa',
    authority: 'France-Visas',
    portalUrl: 'https://france-visas.gouv.fr/',
    scholarshipName: 'Eiffel / Campus France',
    scholarshipUrl:
      'https://www.campusfrance.org/en/eiffel-scholarship-program-of-excellence',
  },
  {
    country: 'Italy',
    visaName: 'Type D Study Visa',
    authority: 'MAECI',
    portalUrl: 'https://vistoperitalia.esteri.it/home/en',
    scholarshipName: 'Study in Italy',
    scholarshipUrl: 'https://studyinitaly.esteri.it/',
  },
]
