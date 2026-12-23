import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { Route, Routes } from 'react-router'
import { describe, expect, it } from 'vitest'
import { NewDietPage } from '@/admin/diets/NewDietPage'
import { ketoDiet, problem } from '@/admin/diets/testDiets'
import type { CreateDietRequest } from '@/features/admin-diets/adminDietsApi'
import { renderWithProviders } from '@/test/render'
import { server } from '@/test/server'

function renderPage() {
  return renderWithProviders(
    <Routes>
      <Route path="/admin/diety/nowa" element={<NewDietPage />} />
      <Route path="/admin/diety/:dietId" element={<h1>Edycja diety</h1>} />
    </Routes>,
    { route: '/admin/diety/nowa' },
  )
}

async function fillAndSubmit(values: {
  name?: string
  description?: string
  kcal?: string
  price?: string
}) {
  const user = userEvent.setup()
  const fields: [string, string | undefined][] = [
    ['Nazwa', values.name],
    ['Opis', values.description],
    ['Kaloryczność', values.kcal],
    ['Cena za dzień', values.price],
  ]
  for (const [label, value] of fields) {
    if (value) {
      await user.type(screen.getByLabelText(label), value)
    }
  }
  await user.click(screen.getByRole('button', { name: 'Utwórz dietę' }))
}

describe('NewDietPage', () => {
  it('creates a diet with its first variant and opens it for editing', async () => {
    const requests: CreateDietRequest[] = []
    server.use(
      http.post('/api/v1/admin/diets', async ({ request }) => {
        requests.push((await request.json()) as CreateDietRequest)
        return HttpResponse.json(ketoDiet(), { status: 201 })
      }),
    )
    renderPage()

    await fillAndSubmit({ name: ' Keto ', description: 'Low carb', kcal: '1500', price: '59,90' })

    expect(await screen.findByRole('heading', { name: 'Edycja diety' })).toBeInTheDocument()
    expect(requests).toEqual([
      { name: 'Keto', description: 'Low carb', variant: { kcal: 1500, price: 5990 } },
    ])
  })

  it('validates fields without calling the API', async () => {
    renderPage()

    await fillAndSubmit({ kcal: '0', price: 'abc' })

    expect(screen.getByLabelText('Nazwa')).toHaveAccessibleDescription('Podaj nazwę diety')
    expect(screen.getByLabelText('Opis')).toHaveAccessibleDescription('Podaj opis diety')
    expect(screen.getByLabelText('Kaloryczność')).toHaveAccessibleDescription(
      'Kaloryczność musi być większa od zera',
    )
    expect(screen.getByLabelText('Cena za dzień')).toHaveAccessibleDescription(
      'Wpisz kwotę w złotych, np. 59,90',
    )
  })

  it('requires kcal and a positive price', async () => {
    renderPage()

    await fillAndSubmit({ name: 'Keto', description: 'Low carb', price: '0' })

    expect(screen.getByLabelText('Kaloryczność')).toHaveAccessibleDescription('Podaj kaloryczność')
    expect(screen.getByLabelText('Cena za dzień')).toHaveAccessibleDescription(
      'Cena musi być większa od zera',
    )
  })

  it('shows taken name next to the name field', async () => {
    server.use(
      http.post('/api/v1/admin/diets', () =>
        problem(409, [
          { field: 'name', message: "Name produces slug 'keto' which is already taken" },
        ]),
      ),
    )
    renderPage()

    await fillAndSubmit({ name: 'KETO!', description: 'Low carb', kcal: '1500', price: '59,90' })

    expect(
      await screen.findByText(
        'Masz już dietę o takiej nazwie (adres w sklepie byłby ten sam). Wybierz inną nazwę.',
      ),
    ).toBeInTheDocument()
    expect(screen.getByLabelText('Nazwa')).toHaveAttribute('aria-invalid', 'true')
    expect(screen.getByLabelText('Nazwa')).toHaveValue('KETO!')
  })

  it('maps nested variant errors to variant fields', async () => {
    server.use(
      http.post('/api/v1/admin/diets', () =>
        problem(400, [{ field: 'variant.kcal', message: 'must be less than or equal to 9999' }]),
      ),
    )
    renderPage()

    await fillAndSubmit({ name: 'Keto', description: 'Low carb', kcal: '1500', price: '59,90' })

    expect(await screen.findByText('must be less than or equal to 9999')).toBeInTheDocument()
    expect(screen.getByLabelText('Kaloryczność')).toHaveAttribute('aria-invalid', 'true')
  })

  it('shows a general error when the server fails', async () => {
    server.use(http.post('/api/v1/admin/diets', () => new HttpResponse(null, { status: 500 })))
    renderPage()

    await fillAndSubmit({ name: 'Keto', description: 'Low carb', kcal: '1500', price: '59,90' })

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Nie udało się zapisać diety. Spróbuj ponownie.',
    )
  })
})
