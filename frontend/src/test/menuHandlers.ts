import { http, HttpResponse } from 'msw'
import type { ShopMenu, ShopMenuDay } from '@/features/menu/menuApi'

function datesBetween(from: string, to: string): string[] {
  const dates: string[] = []
  const current = new Date(`${from}T00:00:00Z`)
  const end = new Date(`${to}T00:00:00Z`)
  while (current <= end) {
    dates.push(current.toISOString().slice(0, 10))
    current.setUTCDate(current.getUTCDate() + 1)
  }
  return dates
}

function sampleDay(date: string, slug: string, kcal: number): ShopMenuDay {
  const breakfastKcal = Math.round(kcal * 0.4)
  return {
    date,
    meals: [
      { type: 'BREAKFAST', name: `Owsianka ${slug}`, kcal: breakfastKcal, vegetarian: true },
      { type: 'LUNCH', name: `Kurczak ${slug}`, kcal: kcal - breakfastKcal, vegetarian: false },
    ],
  }
}

export function menuHandler(
  options: { lowestKcal?: number; hasMenu?: (date: string) => boolean } = {},
) {
  const { lowestKcal = 1500, hasMenu = () => true } = options
  return http.get('/api/v1/shop/diets/:slug/menu', ({ params, request }) => {
    const url = new URL(request.url)
    const from = url.searchParams.get('from') ?? ''
    const to = url.searchParams.get('to') ?? ''
    const kcal = Number(url.searchParams.get('kcal') ?? lowestKcal)
    const slug = String(params.slug)
    const menu: ShopMenu = {
      from,
      to,
      kcal,
      days: datesBetween(from, to)
        .filter(hasMenu)
        .map((date) => sampleDay(date, slug, kcal)),
    }
    return HttpResponse.json(menu)
  })
}
