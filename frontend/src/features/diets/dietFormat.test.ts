import { describe, expect, it } from 'vitest'
import { formatKcalRange, formatPrice } from '@/features/diets/dietFormat'

const variant = (kcal: number) => ({ id: String(kcal), kcal, price: 1 })

describe('formatPrice', () => {
  it('formats grosze as Polish zloty', () => {
    expect(formatPrice(5990).replace(/\s/g, ' ')).toBe('59,90 zł')
    expect(formatPrice(12000).replace(/\s/g, ' ')).toBe('120,00 zł')
  })
})

describe('formatKcalRange', () => {
  it('shows a range for several variants', () => {
    expect(formatKcalRange([variant(2000), variant(1500), variant(2500)])).toBe('1500–2500 kcal')
  })

  it('shows a single value for one variant', () => {
    expect(formatKcalRange([variant(1800)])).toBe('1800 kcal')
  })
})
