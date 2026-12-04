import { useEffect, useRef } from 'react'

/**
 * Reveals an element when it first scrolls into view, then stops observing so
 * the reveal never replays (DESIGN.md, section 7).
 *
 * The effect is additive: the element is visible by default, and only gets the
 * `reveal-armed` class (opacity 0) once the browser confirms it is below the
 * fold. Elements already on screen are shown immediately, and without
 * JavaScript or IntersectionObserver nothing is ever hidden.
 */
export function useScrollReveal<T extends HTMLElement>(options?: {
  threshold?: number
  rootMargin?: string
}) {
  const ref = useRef<T | null>(null)

  useEffect(() => {
    const node = ref.current
    if (!node) {
      return
    }

    if (
      typeof IntersectionObserver === 'undefined' ||
      window.matchMedia('(prefers-reduced-motion: reduce)').matches
    ) {
      node.classList.add('is-visible')
      return
    }

    const reveal = () => {
      node.classList.remove('reveal-armed')
      node.classList.add('is-visible')
    }

    // Anything already in the viewport shows straight away, with no flash of
    // hidden content on load.
    const rect = node.getBoundingClientRect()
    if (rect.top < window.innerHeight && rect.bottom > 0) {
      reveal()
      return
    }

    node.classList.add('reveal-armed')

    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) {
            reveal()
            observer.unobserve(entry.target)
          }
        }
      },
      {
        threshold: options?.threshold ?? 0.15,
        rootMargin: options?.rootMargin ?? '0px 0px -10% 0px',
      },
    )

    observer.observe(node)
    return () => observer.disconnect()
  }, [options?.threshold, options?.rootMargin])

  return ref
}
