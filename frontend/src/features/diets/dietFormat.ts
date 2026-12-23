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
