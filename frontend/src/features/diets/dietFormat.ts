import type { ShopDietVariant } from '@/features/diets/shopDietsApi'

const priceFormat = new Intl.NumberFormat('pl-PL', { style: 'currency', currency: 'PLN' })

export function formatPrice(grosze: number): string {
  return priceFormat.format(grosze / 100)
}

export function formatKcalRange(variants: ShopDietVariant[]): string {
  const kcal = variants.map((variant) => variant.kcal)
  if (kcal.length === 0) {
    return ''
  }
  const min = Math.min(...kcal)
  const max = Math.max(...kcal)
  return min === max ? `${min} kcal` : `${min}–${max} kcal`
}

const PRICE_PATTERN = /^(\d{1,7})(?:[.,](\d{1,2}))?$/

export function parsePriceToGrosze(text: string): number | null {
  const match = PRICE_PATTERN.exec(text.replace(/\s/g, '').replace(/zł$/i, ''))
  if (!match) {
    return null
  }
  const [, zloty = '0', fraction = ''] = match
  return Number(zloty) * 100 + Number(fraction.padEnd(2, '0'))
}

export function formatPriceInput(grosze: number): string {
  return (grosze / 100).toFixed(2).replace('.', ',')
}
