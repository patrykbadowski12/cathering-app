import { screen } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { ketoDiet } from '@/admin/diets/testDiets'
import { MenuDietsPage } from '@/admin/menu/MenuDietsPage'
import { renderWithProviders } from '@/test/render'
import { server } from '@/test/server'

describe('MenuDietsPage', () => {
  it('links every diet to its menu editor', async () => {
    server.use(
      http.get('/api/v1/admin/diets', () =>
        HttpResponse.json([
          ketoDiet(),
          ketoDiet({ id: 'sport-id', name: 'Sport', slug: 'sport', state: 'INACTIVE' }),
        ]),
      ),
    )

    renderWithProviders(<MenuDietsPage />)

    expect(await screen.findByRole('link', { name: /Keto/ })).toHaveAttribute(
      'href',
      '/admin/jadlospis/keto-id',
    )
    expect(screen.getByRole('link', { name: /Sport/ })).toHaveAttribute(
      'href',
      '/admin/jadlospis/sport-id',
    )
  })

  it('points to creating a diet when there is none', async () => {
    server.use(http.get('/api/v1/admin/diets', () => HttpResponse.json([])))

    renderWithProviders(<MenuDietsPage />)

    expect(await screen.findByRole('link', { name: 'Dodaj pierwszą dietę' })).toHaveAttribute(
      'href',
      '/admin/diety/nowa',
    )
  })
})
