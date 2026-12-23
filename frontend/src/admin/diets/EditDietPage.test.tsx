import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { Route, Routes } from 'react-router'
import { describe, expect, it } from 'vitest'
import { EditDietPage } from '@/admin/diets/EditDietPage'
import { ketoDiet, problem, serveDiet } from '@/admin/diets/testDiets'
import type { AdminDiet } from '@/features/admin-diets/adminDietsApi'
import { renderWithProviders } from '@/test/render'
import { server } from '@/test/server'

function renderPage(dietId = 'keto-id') {
  return renderWithProviders(
    <Routes>
      <Route path="/admin/diety/:dietId" element={<EditDietPage />} />
    </Routes>,
    { route: `/admin/diety/${dietId}` },
  )
}

const variantRow = (kcal: number) => screen.findByRole('listitem', { name: `${kcal} kcal` })

describe('EditDietPage', () => {
  it('shows the diet with its variants', async () => {
    server.use(serveDiet(ketoDiet()))

    renderPage()

    expect(await screen.findByRole('heading', { level: 1, name: 'Keto' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Zobacz w sklepie' })).toHaveAttribute(
      'href',
      '/diety/keto',
    )
    expect(within(await variantRow(1500)).getByLabelText('Cena za dzień')).toHaveValue('59,90')
    expect(within(await variantRow(2000)).getByLabelText('Cena za dzień')).toHaveValue('69,90')
  })

  it('adds a variant with price in zloty', async () => {
    let diet = ketoDiet()
    const requests: unknown[] = []
    server.use(
      http.get('/api/v1/admin/diets/:dietId', () => HttpResponse.json(diet)),
      http.post('/api/v1/admin/diets/:dietId/variants', async ({ request }) => {
        const body = (await request.json()) as { kcal: number; price: number }
        requests.push(body)
        diet = { ...diet, variants: [...diet.variants, { id: 'v2500', ...body, state: 'ACTIVE' }] }
        return HttpResponse.json(diet, { status: 201 })
      }),
    )
    const user = userEvent.setup()
    renderPage()
    const form = await screen.findByRole('form', { name: 'Nowy wariant' })

    await user.type(within(form).getByLabelText('Kaloryczność'), '2500')
    await user.type(within(form).getByLabelText('Cena za dzień'), '79,90')
    await user.click(within(form).getByRole('button', { name: 'Dodaj wariant' }))

    expect(await within(form).findByRole('status')).toHaveTextContent('Dodano wariant 2500 kcal.')
    expect(requests).toEqual([{ kcal: 2500, price: 7990 }])
    expect(within(await variantRow(2500)).getByLabelText('Cena za dzień')).toHaveValue('79,90')
    expect(within(form).getByLabelText('Kaloryczność')).toHaveDisplayValue('')
  })

  it('shows duplicated kcal next to the kcal field', async () => {
    server.use(
      serveDiet(ketoDiet()),
      http.post('/api/v1/admin/diets/:dietId/variants', () =>
        problem(400, [{ field: 'kcal', message: 'Diet variant with kcal 1500 already exists!' }]),
      ),
    )
    const user = userEvent.setup()
    renderPage()
    const form = await screen.findByRole('form', { name: 'Nowy wariant' })

    await user.type(within(form).getByLabelText('Kaloryczność'), '1500')
    await user.type(within(form).getByLabelText('Cena za dzień'), '49,90')
    await user.click(within(form).getByRole('button', { name: 'Dodaj wariant' }))

    expect(
      await within(form).findByText('Ta dieta ma już wariant o tej kaloryczności.'),
    ).toBeInTheDocument()
    expect(within(form).getByLabelText('Kaloryczność')).toHaveAttribute('aria-invalid', 'true')
  })

  it('changes the price of a variant', async () => {
    let diet = ketoDiet()
    const requests: unknown[] = []
    server.use(
      http.get('/api/v1/admin/diets/:dietId', () => HttpResponse.json(diet)),
      http.patch('/api/v1/admin/diets/:dietId/variants/:variantId', async ({ request, params }) => {
        const { price } = (await request.json()) as { price: number }
        requests.push({ variantId: params.variantId, price })
        diet = {
          ...diet,
          variants: diet.variants.map((variant) =>
            variant.id === params.variantId ? { ...variant, price } : variant,
          ),
        }
        return HttpResponse.json(diet)
      }),
    )
    const user = userEvent.setup()
    renderPage()
    const row = await variantRow(1500)
    const priceInput = within(row).getByLabelText('Cena za dzień')

    await user.clear(priceInput)
    await user.type(priceInput, '64,9')
    await user.click(within(row).getByRole('button', { name: 'Zapisz cenę' }))

    expect(await within(row).findByDisplayValue('64,90')).toBeInTheDocument()
    expect(requests).toEqual([{ variantId: 'v1500', price: 6490 }])
    expect(within(row).queryByRole('button', { name: 'Zapisz cenę' })).not.toBeInTheDocument()
  })

  it('deactivates a variant only after confirmation', async () => {
    let diet = ketoDiet()
    let calls = 0
    server.use(
      http.get('/api/v1/admin/diets/:dietId', () => HttpResponse.json(diet)),
      http.post('/api/v1/admin/diets/:dietId/variants/:variantId/deactivate', ({ params }) => {
        calls++
        diet = {
          ...diet,
          variants: diet.variants.map((variant) =>
            variant.id === params.variantId ? { ...variant, state: 'INACTIVE' as const } : variant,
          ),
        }
        return HttpResponse.json(diet)
      }),
    )
    const user = userEvent.setup()
    renderPage()
    const row = await variantRow(2000)

    await user.click(within(row).getByRole('button', { name: 'Wyłącz' }))
    await user.click(within(row).getByRole('button', { name: 'Anuluj' }))
    expect(calls).toBe(0)

    await user.click(within(row).getByRole('button', { name: 'Wyłącz' }))
    await user.click(within(row).getByRole('button', { name: 'Tak, wyłącz' }))

    expect(await within(row).findByText('Wyłączony')).toBeInTheDocument()
    expect(within(row).getByRole('button', { name: 'Włącz' })).toBeInTheDocument()
    expect(calls).toBe(1)
  })

  it('explains why the last active variant cannot be deactivated', async () => {
    const diet: AdminDiet = ketoDiet({
      variants: [{ id: 'v1500', kcal: 1500, price: 5990, state: 'ACTIVE' }],
    })
    server.use(
      serveDiet(diet),
      http.post('/api/v1/admin/diets/:dietId/variants/:variantId/deactivate', () =>
        problem(400, [
          {
            field: 'dietVariants',
            message: 'Cannot deactivate last active variant of active diet!',
          },
        ]),
      ),
    )
    const user = userEvent.setup()
    renderPage()
    const row = await variantRow(1500)

    await user.click(within(row).getByRole('button', { name: 'Wyłącz' }))
    await user.click(within(row).getByRole('button', { name: 'Tak, wyłącz' }))

    expect(await within(row).findByRole('alert')).toHaveTextContent(
      'To ostatni aktywny wariant włączonej diety. Najpierw włącz inny wariant albo wyłącz całą dietę.',
    )
  })

  it('deactivates the diet after confirmation', async () => {
    let diet = ketoDiet()
    server.use(
      http.get('/api/v1/admin/diets/:dietId', () => HttpResponse.json(diet)),
      http.post('/api/v1/admin/diets/:dietId/deactivate', () => {
        diet = { ...diet, state: 'INACTIVE' }
        return HttpResponse.json(diet)
      }),
    )
    const user = userEvent.setup()
    renderPage()
    const status = await screen.findByRole('region', { name: 'Widoczność w sklepie' })

    await user.click(within(status).getByRole('button', { name: 'Wyłącz dietę' }))
    await user.click(within(status).getByRole('button', { name: 'Tak, wyłącz' }))

    expect(await within(status).findByRole('button', { name: 'Włącz dietę' })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Zobacz w sklepie' })).not.toBeInTheDocument()
  })

  it('explains why a diet without active variants cannot be activated', async () => {
    server.use(
      serveDiet(
        ketoDiet({
          state: 'INACTIVE',
          variants: [{ id: 'v1500', kcal: 1500, price: 5990, state: 'INACTIVE' }],
        }),
      ),
      http.post('/api/v1/admin/diets/:dietId/activate', () =>
        problem(400, [
          { field: 'dietVariants', message: 'Cannot activate diet with no active variant!' },
        ]),
      ),
    )
    const user = userEvent.setup()
    renderPage()
    const status = await screen.findByRole('region', { name: 'Widoczność w sklepie' })

    await user.click(within(status).getByRole('button', { name: 'Włącz dietę' }))
    await user.click(within(status).getByRole('button', { name: 'Tak, włącz' }))

    expect(await within(status).findByRole('alert')).toHaveTextContent(
      'Dieta nie ma żadnego aktywnego wariantu. Najpierw włącz co najmniej jeden.',
    )
  })

  it('saves name and description', async () => {
    let diet = ketoDiet()
    const requests: unknown[] = []
    server.use(
      http.get('/api/v1/admin/diets/:dietId', () => HttpResponse.json(diet)),
      http.put('/api/v1/admin/diets/:dietId', async ({ request }) => {
        const body = (await request.json()) as { name: string; description: string }
        requests.push(body)
        diet = { ...diet, ...body }
        return HttpResponse.json(diet)
      }),
    )
    const user = userEvent.setup()
    renderPage()
    const form = await screen.findByRole('form', { name: 'Nazwa i opis' })
    const save = within(form).getByRole('button', { name: 'Zapisz zmiany' })
    expect(save).toBeDisabled()

    await user.clear(within(form).getByLabelText('Nazwa'))
    await user.type(within(form).getByLabelText('Nazwa'), 'Keto Plus')
    await user.click(save)

    expect(await within(form).findByRole('status')).toHaveTextContent('Zapisano zmiany.')
    expect(requests).toEqual([{ name: 'Keto Plus', description: 'Low carb' }])
    expect(screen.getByRole('heading', { level: 1, name: 'Keto Plus' })).toBeInTheDocument()
  })

  it('shows not found for unknown diet', async () => {
    server.use(serveDiet(ketoDiet()))

    renderPage('unknown-id')

    expect(
      await screen.findByRole('heading', { level: 1, name: 'Nie znaleziono diety' }),
    ).toBeInTheDocument()
  })
})
