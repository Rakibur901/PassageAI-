import { TranslateIcon } from '@phosphor-icons/react'

import { Button } from '@/components/ui/button'
import { useI18n } from '@/context/i18n-context'

export function LanguageToggle() {
  const { locale, toggleLocale } = useI18n()

  return (
    <Button
      type="button"
      variant="ghost"
      size="sm"
      onClick={toggleLocale}
      aria-label={locale === 'en' ? 'Switch language to Bangla' : 'Switch language to English'}
      className="text-muted-foreground hover:text-foreground h-9 gap-1 px-2 text-xs font-semibold"
    >
      <TranslateIcon className="size-4" aria-hidden />
      <span>{locale === 'en' ? 'বাংলা' : 'EN'}</span>
    </Button>
  )
}
