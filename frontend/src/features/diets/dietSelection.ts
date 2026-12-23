const STORAGE_KEY = 'shop.dietSelection'

interface StoredSelection {
  lastSlug?: string
  kcalBySlug: Record<string, number>
}

export interface DietSelection {
  slug: string
  kcal?: number
}

function read(): StoredSelection {
  try {
    const parsed: unknown = JSON.parse(sessionStorage.getItem(STORAGE_KEY) ?? 'null')
    return isStoredSelection(parsed) ? parsed : { kcalBySlug: {} }
  } catch {
    return { kcalBySlug: {} }
  }
}

function isStoredSelection(value: unknown): value is StoredSelection {
  if (typeof value !== 'object' || value === null) {
    return false
  }
  const { lastSlug, kcalBySlug } = value as Record<string, unknown>
  return (
    (lastSlug === undefined || typeof lastSlug === 'string') &&
    typeof kcalBySlug === 'object' &&
    kcalBySlug !== null &&
    Object.values(kcalBySlug).every((kcal) => typeof kcal === 'number')
  )
}

export function rememberDietSelection({ slug, kcal }: DietSelection) {
  const stored = read()
  const next: StoredSelection = {
    lastSlug: slug,
    kcalBySlug: kcal === undefined ? stored.kcalBySlug : { ...stored.kcalBySlug, [slug]: kcal },
  }
  try {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(next))
  } catch {
    return
  }
}

export function rememberedDietSlug(): string | undefined {
  return read().lastSlug
}

export function rememberedKcal(slug: string): number | undefined {
  return read().kcalBySlug[slug]
}
