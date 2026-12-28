import { toApiError } from '@/api/apiError'
import { apiClient, type ApiSchemas } from '@/api/client'

export type ShopMenu = ApiSchemas['ShopMenuResponse']
export type ShopMenuDay = ApiSchemas['ShopMenuDayResponse']
export type ShopMeal = ApiSchemas['ShopMealResponse']
export type MealType = ShopMeal['type']

export interface MenuSelection {
  slug: string
  kcal: number
}

export interface Week {
  from: string
  to: string
  dates: string[]
}

export function toIsoDate(date: Date): string {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}

export function parseIsoDate(isoDate: string): Date {
  const [year, month, day] = isoDate.split('-').map(Number)
  return new Date(year ?? 1970, (month ?? 1) - 1, day ?? 1)
}

export function addDays(isoDate: string, days: number): string {
  const date = parseIsoDate(isoDate)
  date.setDate(date.getDate() + days)
  return toIsoDate(date)
}

export function weekOf(today: Date): Week {
  const monday = new Date(today.getFullYear(), today.getMonth(), today.getDate())
  monday.setDate(monday.getDate() - ((monday.getDay() + 6) % 7))
  const dates = Array.from({ length: 7 }, (_, offset) => {
    const date = new Date(monday)
    date.setDate(monday.getDate() + offset)
    return toIsoDate(date)
  })
  return { from: dates[0] ?? '', to: dates[6] ?? '', dates }
}

export async function fetchMenu(selection: MenuSelection, week: Week): Promise<ShopMenu> {
  const { data, error, response } = await apiClient.GET('/api/v1/shop/diets/{slug}/menu', {
    params: {
      path: { slug: selection.slug },
      query: { from: week.from, to: week.to, kcal: selection.kcal },
    },
  })
  if (!data) {
    throw toApiError(response, error)
  }
  return data
}
