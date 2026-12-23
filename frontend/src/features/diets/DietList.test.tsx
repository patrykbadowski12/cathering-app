import { screen, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { DietList } from '@/features/diets/DietList'
import type { ShopDiet } from '@/features/diets/shopDietsApi'
import { renderWithProviders } from '@/test/render'
import { server } from '@/test/server'

function serveDiets(diets: ShopDiet[]) {
  server.use(http.get('/api/v1/shop/diets', () => HttpResponse.json(diets)))
}

const normalizeSpaces = (text: string | null) => text?.replace(/\s+/g, ' ').trim()

describe('DietList', () => {
  it('shows a card per diet with kcal range, price from and links', async () => {
    serveDiets([
      {
        slug: 'keto',
        name: 'Keto',
        description: 'Low carb, high fat',
        priceFrom: 5990,
        variants: [
          { id: 'a', kcal: 1500, price: 5990 },
          { id: 'b', kcal: 2500, price: 7990 },
        ],
      },
      {
        slug: 'wege',
        name: 'Wege',
        description: 'Plant based',
        priceFrom: 4990,
        variants: [{ id: 'c', kcal: 1800, price: 4990 }],
      },
    ])

    renderWithProviders(<DietList />)

    const keto = (await screen.findByRole('heading', { name: 'Keto' })).closest('article')!
    expect(normalizeSpaces(keto.textContent)).toContain('Low carb, high fat')
    expect(normalizeSpaces(keto.textContent)).toContain('1500–2500 kcal')
    expect(normalizeSpaces(keto.textContent)).toContain('od 59,90 zł/dzień')
    expect(within(keto).getByRole('link', { name: 'Szczegóły diety' })).toHaveAttribute(
      'href',
      '/diety/keto',
    )
    expect(within(keto).getByRole('link', { name: 'Zobacz jadłospis' })).toHaveAttribute(
      'href',
      '/?dieta=keto#jadlospis',
    )

    const wege = screen.getByRole('heading', { name: 'Wege' }).closest('article')!
    expect(normalizeSpaces(wege.textContent)).toContain('1800 kcal')
    expect(normalizeSpaces(wege.textContent)).toContain('od 49,90 zł/dzień')
  })

  it('shows empty state when there are no diets', async () => {
    serveDiets([])

    renderWithProviders(<DietList />)

    expect(await screen.findByText('Wkrótce pojawią się tutaj nasze diety.')).toBeInTheDocument()
  })

  it('shows error when diets cannot be loaded', async () => {
    server.use(http.get('/api/v1/shop/diets', () => new HttpResponse(null, { status: 500 })))

    renderWithProviders(<DietList />)

    expect(await screen.findByRole('alert')).toHaveTextContent('Nie udało się pobrać listy diet.')
  })
})
