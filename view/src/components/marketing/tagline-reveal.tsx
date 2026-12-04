import { useEffect, useRef } from 'react'

import { cn } from '@/lib/utils'

interface TaglineRevealProps {
  text: string
  className?: string
}

/**
 * Large tagline where each word brightens as it crosses the trigger line
 * (SKILL.md B11). Reduced motion shows the finished text immediately, and the
 * muted state is only applied to words that start below the fold, so the text
 * is readable without JavaScript.
 */
export function TaglineReveal({ text, className }: TaglineRevealProps) {
  const containerRef = useRef<HTMLParagraphElement | null>(null)
  const words = text.split(' ')

  useEffect(() => {
    const root = containerRef.current
    if (!root) {
      return
    }

    const nodes = Array.from(
      root.querySelectorAll<HTMLSpanElement>('.tagline-word'),
    )

    if (
      typeof IntersectionObserver === 'undefined' ||
      window.matchMedia('(prefers-reduced-motion: reduce)').matches
    ) {
      nodes.forEach((node) => node.classList.add('is-visible'))
      return
    }

    const reveal = (node: HTMLSpanElement) => {
      node.classList.remove('is-muted')
      node.classList.add('is-visible')
    }

    const pending: HTMLSpanElement[] = []
    for (const node of nodes) {
      const rect = node.getBoundingClientRect()
      if (rect.top < window.innerHeight && rect.bottom > 0) {
        reveal(node)
      } else {
        node.classList.add('is-muted')
        pending.push(node)
      }
    }

    if (pending.length === 0) {
      return
    }

    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) {
            reveal(entry.target as HTMLSpanElement)
            observer.unobserve(entry.target)
          }
        }
      },
      { threshold: 0.6, rootMargin: '0px 0px -15% 0px' },
    )

    pending.forEach((node) => observer.observe(node))
    return () => observer.disconnect()
  }, [text])

  return (
    <p ref={containerRef} className={cn('text-balance', className)}>
      {words.map((word, index) => (
        <span key={`${word}-${index}`} className="tagline-word">
          {word}
          {index < words.length - 1 ? ' ' : ''}
        </span>
      ))}
    </p>
  )
}
