import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'

export type Locale = 'en' | 'bn'

const STORAGE_KEY = 'passageai.lang'

const DICTIONARY = {
  en: {
    'nav.dashboard': 'Dashboard',
    'nav.applications': 'Applications',
    'nav.documents': 'Documents',
    'nav.universities': 'Universities',
    'nav.scholarships': 'Scholarships',
    'nav.toolkit': 'Toolkit',
    'nav.careers': 'Careers',
    'nav.hospitals': 'Hospitals',
    'nav.features': 'Features',
    'nav.aiStudio': 'AI Studio',
    'nav.login': 'Log in',
    'nav.signIn': 'Sign in',
    'nav.getStarted': 'Get started',
    'nav.logout': 'Log out',
    'nav.search': 'Search',
    'toolkit.badge': 'Free Student Toolkit',
    'toolkit.title': 'Quick calculators for study-abroad planning',
    'toolkit.subtitle':
      'Convert grades, compare English test scores, and estimate tuition in your home currency — no account needed.',
    'toolkit.gpaTitle': 'GPA & German Grade Converter',
    'toolkit.englishTitle': 'English Test Equivalency Converter',
    'toolkit.currencyTitle': 'Tuition & Budget Currency Converter',
  },
  bn: {
    'nav.dashboard': 'ড্যাশবোর্ড',
    'nav.applications': 'আবেদনসমূহ',
    'nav.documents': 'ডকুমেন্টস',
    'nav.universities': 'বিশ্ববিদ্যালয়',
    'nav.scholarships': 'বৃত্তি',
    'nav.toolkit': 'টুলকিট',
    'nav.careers': 'ক্যারিয়ার',
    'nav.hospitals': 'হাসপাতাল',
    'nav.features': 'বৈশিষ্ট্য',
    'nav.aiStudio': 'AI স্টুডিও',
    'nav.login': 'লগ ইন',
    'nav.signIn': 'সাইন ইন',
    'nav.getStarted': 'শুরু করুন',
    'nav.logout': 'লগ আউট',
    'nav.search': 'খুঁজুন',
    'toolkit.badge': 'ফ্রি স্টুডেন্ট টুলকিট',
    'toolkit.title': 'বিদেশে উচ্চশিক্ষার দ্রুত ক্যালকুলেটর',
    'toolkit.subtitle':
      'গ্রেড রূপান্তর করুন, ইংরেজি পরীক্ষার স্কোর তুলনা করুন এবং আপনার মুদ্রায় টিউশন ফি হিসাব করুন — কোনো অ্যাকাউন্ট লাগবে না।',
    'toolkit.gpaTitle': 'GPA ও জার্মান গ্রেড কনভার্টার',
    'toolkit.englishTitle': 'ইংরেজি পরীক্ষার স্কোর তুলনা',
    'toolkit.currencyTitle': 'টিউশন ও বাজেট মুদ্রা রূপান্তর',
  },
} as const

export type TranslationKey = keyof (typeof DICTIONARY)['en']

interface I18nContextValue {
  locale: Locale
  setLocale: (next: Locale) => void
  toggleLocale: () => void
  t: (key: TranslationKey) => string
}

const I18nContext = createContext<I18nContextValue>({
  locale: 'en',
  setLocale: () => undefined,
  toggleLocale: () => undefined,
  t: (key) => DICTIONARY.en[key],
})

function readInitialLocale(): Locale {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    return saved === 'bn' ? 'bn' : 'en'
  } catch {
    return 'en'
  }
}

export function I18nProvider({ children }: { children: ReactNode }) {
  const [locale, setLocaleState] = useState<Locale>(readInitialLocale)

  useEffect(() => {
    document.documentElement.lang = locale
    try {
      localStorage.setItem(STORAGE_KEY, locale)
    } catch {
      // Ignore storage errors in private browsing modes.
    }
  }, [locale])

  const setLocale = useCallback((next: Locale) => {
    setLocaleState(next)
  }, [])

  const toggleLocale = useCallback(() => {
    setLocaleState((current) => (current === 'en' ? 'bn' : 'en'))
  }, [])

  const t = useCallback(
    (key: TranslationKey) => DICTIONARY[locale][key] ?? DICTIONARY.en[key],
    [locale],
  )

  const value = useMemo(
    () => ({ locale, setLocale, toggleLocale, t }),
    [locale, setLocale, toggleLocale, t],
  )

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>
}

export function useI18n(): I18nContextValue {
  return useContext(I18nContext)
}
