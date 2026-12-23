import { screen, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { DietsAdminPage } from '@/admin/diets/DietsAdminPage'
import { ketoDiet } from '@/admin/diets/testDiets'
import { renderWithProviders } from '@/test/render'
import { server } from '@/test/server'

const normalize = (text: string | null) => text?.replace(/\s+/g, ' ').trim()

describe('DietsAdminPage', () => {
  it('lists all diets with variants, prices and status', async () => {
    server.use(
      http.get('/api/v1/admin/diets', () =>
        HttpResponse.json([
          ketoDiet({
            variants: [
              { id: 'a', kcal: 1500, price: 5990, state: 'ACTIVE' },
              { id: 'b', kcal: 2000, price: 6990, state: 'INACTIVE' },
            ],
          }),
          ketoDiet({ id: 'old-id', name: 'Archiwalna', slug: 'archiwalna', state: 'INACTIVE' }),
        ]),
      ),
    )

    renderWithProviders(<DietsAdminPage />, { route: '/admin/diety' })

    const keto = await screen.findByRole('row', { name: /Keto/ })
    expect(within(keto).getByRole('link', { name: 'Keto' })).toHaveAttribute(
      'href',
      '/admin/diety/keto-id',
    )
    const variants = within(keto)
      .getAllByRole('listitem')
      .map((item) => normalize(item.textContent))
    expect(variants).toEqual(['1500 kcal · 59,90 zł', '2000 kcal · 69,90 zł (wyłączony)'])
    expect(keto).toHaveTextContent('Aktywna')
    expect(screen.getByRole('row', { name: /Archiwalna/ })).toHaveTextContent('Wyłączona')
  })

  it('invites to add the first diet when there are none', async () => {
    server.use(http.get('/api/v1/admin/diets', () => HttpResponse.json([])))

    renderWithProviders(<DietsAdminPage />, { route: '/admin/diety' })

    expect(await screen.findByRole('link', { name: 'Dodaj pierwszą' })).toHaveAttribute(
      'href',
      '/admin/diety/nowa',
    )
  })
})
