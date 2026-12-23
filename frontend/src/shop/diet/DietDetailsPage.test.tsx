import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { Route, Routes, useLocation } from 'react-router'
import { describe, expect, it } from 'vitest'
import { rememberDietSelection, rememberedKcal } from '@/features/diets/dietSelection'
import type { ShopDiet } from '@/features/diets/shopDietsApi'
import { DietDetailsPage } from '@/shop/diet/DietDetailsPage'
import { renderWithProviders } from '@/test/render'
import { server } from '@/test/server'

const keto: ShopDiet = {
  slug: 'keto',
  name: 'Keto',
  description: 'Low carb, high fat',
  priceFrom: 5990,
  variants: [
    { id: 'keto-1500', kcal: 1500, price: 5990 },
    { id: 'keto-2000', kcal: 2000, price: 6990 },
  ],
}

function LocationProbe() {
  const location = useLocation()
  return <output data-testid="location">{location.pathname + location.search}</output>
}

function renderPage(route: string) {
  server.use(
    http.get('/api/v1/shop/diets/:slug', ({ params }) =>
      params.slug === 'keto'
        ? HttpResponse.json(keto)
        : HttpResponse.json(
            { status: 404, detail: `Diet '${String(params.slug)}' not found` },
            { status: 404, headers: { 'Content-Type': 'application/problem+json' } },
          ),
    ),
  )
  return renderWithProviders(
    <Routes>
      <Route
        path="/diety/:slug"
        element={
          <>
            <DietDetailsPage />
            <LocationProbe />
          </>
        }
      />
    </Routes>,
    { route },
  )
}

const price = () => screen.getByTestId('variant-price').textContent?.replace(/\s/g, ' ')

describe('DietDetailsPage', () => {
  it('shows the diet with its lowest kcal variant selected', async () => {
    renderPage('/diety/keto')

    expect(await screen.findByRole('heading', { level: 1, name: 'Keto' })).toBeInTheDocument()
    expect(screen.getByText('Low carb, high fat')).toBeInTheDocument()
    expect(screen.getByRole('radio', { name: '1500 kcal' })).toBeChecked()
    expect(price()).toBe('59,90 zł')
    expect(screen.getByRole('link', { name: 'Zobacz jadłospis' })).toHaveAttribute(
      'href',
      '/?dieta=keto&kcal=1500#jadlospis',
    )
    expect(screen.getByRole('button', { name: 'Zapytaj o dietę' })).toBeDisabled()
  })

  it('changes price and address when another kcal is chosen', async () => {
    const user = userEvent.setup()
    renderPage('/diety/keto')

    await user.click(await screen.findByRole('radio', { name: '2000 kcal' }))

    expect(screen.getByRole('radio', { name: '2000 kcal' })).toBeChecked()
    expect(price()).toBe('69,90 zł')
    expect(screen.getByTestId('location')).toHaveTextContent('/diety/keto?kcal=2000')
    expect(rememberedKcal('keto')).toBe(2000)
    expect(screen.getByRole('link', { name: 'Zobacz jadłospis' })).toHaveAttribute(
      'href',
      '/?dieta=keto&kcal=2000#jadlospis',
    )
  })

  it('opens with the variant from the address', async () => {
    renderPage('/diety/keto?kcal=2000')

    expect(await screen.findByRole('radio', { name: '2000 kcal' })).toBeChecked()
    expect(price()).toBe('69,90 zł')
  })

  it('comes back to the kcal chosen earlier for this diet', async () => {
    rememberDietSelection({ slug: 'keto', kcal: 2000 })
    rememberDietSelection({ slug: 'sport', kcal: 2500 })

    renderPage('/diety/keto')

    expect(await screen.findByRole('radio', { name: '2000 kcal' })).toBeChecked()
    expect(price()).toBe('69,90 zł')
  })

  it('prefers kcal from the address over the remembered one', async () => {
    rememberDietSelection({ slug: 'keto', kcal: 2000 })

    renderPage('/diety/keto?kcal=1500')

    expect(await screen.findByRole('radio', { name: '1500 kcal' })).toBeChecked()
  })

  it('falls back to the first variant for unknown kcal in the address', async () => {
    renderPage('/diety/keto?kcal=9999')

    expect(await screen.findByRole('radio', { name: '1500 kcal' })).toBeChecked()
  })

  it('shows not found page for unknown or inactive diet', async () => {
    renderPage('/diety/archiwalna')

    expect(
      await screen.findByRole('heading', { level: 1, name: 'Nie znaleziono diety' }),
    ).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Zobacz wszystkie diety' })).toHaveAttribute(
      'href',
      '/#diety',
    )
  })

  it('shows error with retry when the diet cannot be loaded', async () => {
    server.use(http.get('/api/v1/shop/diets/:slug', () => new HttpResponse(null, { status: 500 })))
    renderWithProviders(
      <Routes>
        <Route path="/diety/:slug" element={<DietDetailsPage />} />
      </Routes>,
      { route: '/diety/keto' },
    )

    expect(await screen.findByRole('alert')).toHaveTextContent('Nie udało się pobrać diety.')
  })
})
