import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { Route, Routes } from 'react-router'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ketoDiet, problem, serveDiet } from '@/admin/diets/testDiets'
import { MenuEditorPage } from '@/admin/menu/MenuEditorPage'
import type { AdminMenuDay, MealRequest } from '@/features/admin-menu/adminMenuApi'
import { renderWithProviders } from '@/test/render'
import { server } from '@/test/server'

const TODAY = '2027-01-13'
const menuUrl = '/api/v1/admin/diets/:dietId/menu'
const dayUrl = `${menuUrl}/:date`

function menuDay(date: string, meals: MealRequest[] = [lunch()]): AdminMenuDay {
  return { date, totalKcal: meals.reduce((sum, meal) => sum + meal.kcal, 0), meals }
}

function lunch(name = 'Zupa pomidorowa', kcal = 600): MealRequest {
  return { type: 'LUNCH', name, kcal, vegetarian: true }
}

function serveMenu(days: AdminMenuDay[]) {
  const store = new Map(days.map((day) => [day.date, day]))
  const saved: { date: string; meals: MealRequest[] }[] = []
  server.use(
    http.get(menuUrl, ({ request }) => {
      const url = new URL(request.url)
      const from = url.searchParams.get('from') ?? ''
      const to = url.searchParams.get('to') ?? ''
      return HttpResponse.json(
        [...store.values()]
          .filter((day) => day.date >= from && day.date <= to)
          .sort((first, second) => first.date.localeCompare(second.date)),
      )
    }),
    http.put(dayUrl, async ({ params, request }) => {
      const date = String(params.date)
      if (date < TODAY) {
        return problem(400, [{ field: 'date', message: 'Past day' }])
      }
      const { meals } = (await request.json()) as { meals: MealRequest[] }
      saved.push({ date, meals })
      const day = menuDay(date, meals)
      store.set(date, day)
      return HttpResponse.json(day)
    }),
    http.delete(dayUrl, ({ params }) => {
      store.delete(String(params.date))
      return new HttpResponse(null, { status: 204 })
    }),
  )
  return { store, saved }
}

function renderPage() {
  return renderWithProviders(
    <Routes>
      <Route path="/admin/jadlospis/:dietId" element={<MenuEditorPage />} />
    </Routes>,
    { route: '/admin/jadlospis/keto-id' },
  )
}

const dayButton = (date: RegExp) => screen.findByRole('button', { name: date })
const mealGroup = (form: HTMLElement, label: string) =>
  within(form).getByRole('group', { name: label })

describe('MenuEditorPage', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date(2027, 0, 13, 12))
    server.use(serveDiet(ketoDiet()))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('shows the current week with the state of each day', async () => {
    serveMenu([menuDay('2027-01-11'), menuDay('2027-01-15', [lunch('Gulasz', 900)])])

    renderPage()

    expect(await screen.findByRole('heading', { name: 'Jadłospis: Keto' })).toBeInTheDocument()
    expect(await dayButton(/11\.01/)).toHaveTextContent('Minął · 600 kcal')
    expect(await dayButton(/12\.01/)).toHaveTextContent('Minął')
    expect(await dayButton(/13\.01/)).toHaveAttribute('aria-pressed', 'true')
    expect(await dayButton(/14\.01/)).toHaveTextContent('Pusty')
    expect(await dayButton(/15\.01/)).toHaveTextContent('900 kcal')
  })

  it('saves meals of a day and skips empty meal types', async () => {
    const user = userEvent.setup()
    const { saved } = serveMenu([])
    renderPage()
    await user.click(await dayButton(/14\.01/))
    const form = screen.getByRole('form', { name: 'Jadłospis dnia' })

    await user.type(within(mealGroup(form, 'Śniadanie')).getByLabelText('Nazwa'), 'Owsianka')
    await user.type(within(mealGroup(form, 'Śniadanie')).getByLabelText('Kaloryczność'), '400')
    await user.click(within(mealGroup(form, 'Śniadanie')).getByLabelText('Wegetariański'))
    await user.type(within(mealGroup(form, 'Obiad')).getByLabelText('Nazwa'), 'Kurczak z ryżem')
    await user.type(within(mealGroup(form, 'Obiad')).getByLabelText('Kaloryczność'), '700')
    expect(within(form).getByText(/^Razem/)).toHaveTextContent('Razem 1100 kcal')
    await user.click(within(form).getByRole('button', { name: 'Zapisz dzień' }))

    expect(await within(form).findByRole('status')).toHaveTextContent('Zapisano jadłospis dnia.')
    expect(saved).toEqual([
      {
        date: '2027-01-14',
        meals: [
          { type: 'BREAKFAST', name: 'Owsianka', kcal: 400, vegetarian: true },
          { type: 'LUNCH', name: 'Kurczak z ryżem', kcal: 700, vegetarian: false },
        ],
      },
    ])
    expect(await dayButton(/14\.01/)).toHaveTextContent('1100 kcal')
  })

  it('requires name and kcal of a filled meal', async () => {
    const user = userEvent.setup()
    const { saved } = serveMenu([])
    renderPage()
    const form = await screen.findByRole('form', { name: 'Jadłospis dnia' })

    await user.type(within(mealGroup(form, 'Kolacja')).getByLabelText('Nazwa'), 'Sałatka')
    await user.type(within(mealGroup(form, 'Obiad')).getByLabelText('Kaloryczność'), '0')
    await user.click(within(form).getByRole('button', { name: 'Zapisz dzień' }))

    expect(await within(mealGroup(form, 'Kolacja')).findByText('Podaj kcal')).toBeInTheDocument()
    expect(within(mealGroup(form, 'Obiad')).getByText('Podaj nazwę')).toBeInTheDocument()
    expect(
      within(mealGroup(form, 'Obiad')).getByText('Wpisz liczbę od 1 do 9999'),
    ).toBeInTheDocument()
    expect(saved).toEqual([])
  })

  it('shows a past day as read only', async () => {
    const user = userEvent.setup()
    serveMenu([menuDay('2027-01-11')])
    renderPage()

    await user.click(await dayButton(/11\.01/))

    const form = screen.getByRole('form', { name: 'Jadłospis dnia' })
    expect(within(form).getByText(/tylko do odczytu/)).toBeInTheDocument()
    expect(within(mealGroup(form, 'Obiad')).getByLabelText('Nazwa')).toHaveValue('Zupa pomidorowa')
    expect(within(mealGroup(form, 'Obiad')).getByLabelText('Nazwa')).toBeDisabled()
    expect(within(form).queryByRole('button', { name: 'Zapisz dzień' })).not.toBeInTheDocument()
  })

  it('shows API validation errors at the meal they belong to', async () => {
    const user = userEvent.setup()
    serveMenu([])
    server.use(
      http.put(dayUrl, () =>
        problem(400, [{ field: 'meals[1].kcal', message: 'must be less than or equal to 9999' }]),
      ),
    )
    renderPage()
    const form = await screen.findByRole('form', { name: 'Jadłospis dnia' })

    await user.type(within(mealGroup(form, 'Śniadanie')).getByLabelText('Nazwa'), 'Owsianka')
    await user.type(within(mealGroup(form, 'Śniadanie')).getByLabelText('Kaloryczność'), '400')
    await user.type(within(mealGroup(form, 'Kolacja')).getByLabelText('Nazwa'), 'Łosoś')
    await user.type(within(mealGroup(form, 'Kolacja')).getByLabelText('Kaloryczność'), '500')
    await user.click(within(form).getByRole('button', { name: 'Zapisz dzień' }))

    expect(
      await within(mealGroup(form, 'Kolacja')).findByText('must be less than or equal to 9999'),
    ).toBeInTheDocument()
  })

  it('deletes a day after confirmation', async () => {
    const user = userEvent.setup()
    const { store } = serveMenu([menuDay('2027-01-15')])
    renderPage()
    await user.click(await dayButton(/15\.01/))
    const form = screen.getByRole('form', { name: 'Jadłospis dnia' })

    await user.click(within(form).getByRole('button', { name: 'Usuń dzień' }))
    await user.click(within(form).getByRole('button', { name: 'Usuń' }))

    expect(await within(form).findByRole('status')).toHaveTextContent('Usunięto jadłospis dnia.')
    expect(store.has('2027-01-15')).toBe(false)
    expect(await dayButton(/15\.01/)).toHaveTextContent('Pusty')
  })

  it('copies meals from the previous day into the form', async () => {
    const user = userEvent.setup()
    serveMenu([menuDay('2027-01-13', [lunch('Pierogi', 650)])])
    renderPage()
    await user.click(await dayButton(/14\.01/))
    const form = screen.getByRole('form', { name: 'Jadłospis dnia' })

    await user.click(within(form).getByRole('button', { name: 'Skopiuj z poprzedniego dnia' }))

    expect(await within(mealGroup(form, 'Obiad')).findByDisplayValue('Pierogi')).toBeInTheDocument()
    expect(within(form).getByText(/^Razem/)).toHaveTextContent('Razem 650 kcal')
    expect(within(form).getByRole('button', { name: 'Zapisz dzień' })).toBeEnabled()
  })

  it('copies the previous week into empty future days only', async () => {
    const user = userEvent.setup()
    const { saved } = serveMenu([
      menuDay('2027-01-05'),
      menuDay('2027-01-08', [lunch('Bigos', 800)]),
      menuDay('2027-01-10', [lunch('Rosół', 500)]),
      menuDay('2027-01-15', [lunch('Gulasz', 900)]),
    ])
    renderPage()
    await dayButton(/15\.01/)

    await user.click(screen.getByRole('button', { name: 'Skopiuj poprzedni tydzień' }))

    expect(
      await screen.findByText('Skopiowano 1 dzień z poprzedniego tygodnia.'),
    ).toBeInTheDocument()
    expect(saved.map(({ date }) => date)).toEqual(['2027-01-17'])
    expect(await dayButton(/17\.01/)).toHaveTextContent('500 kcal')
    expect(await dayButton(/15\.01/)).toHaveTextContent('900 kcal')
  })

  it('moves between weeks', async () => {
    const user = userEvent.setup()
    serveMenu([menuDay('2027-01-20')])
    renderPage()
    await dayButton(/13\.01/)

    await user.click(screen.getByRole('button', { name: 'Następny tydzień' }))

    expect(await dayButton(/20\.01/)).toHaveTextContent('600 kcal')
    expect(await dayButton(/18\.01/)).toHaveAttribute('aria-pressed', 'true')
    await user.click(screen.getByRole('button', { name: 'Bieżący tydzień' }))
    expect(await dayButton(/13\.01/)).toHaveAttribute('aria-pressed', 'true')
  })

  it('lets the user retry when the menu cannot be loaded', async () => {
    const user = userEvent.setup()
    serveMenu([])
    server.use(http.get(menuUrl, () => problem(500), { once: true }))
    renderPage()

    const alert = await screen.findByRole('alert')
    await user.click(within(alert).getByRole('button', { name: 'Spróbuj ponownie' }))

    expect(await screen.findByRole('form', { name: 'Jadłospis dnia' })).toBeInTheDocument()
  })
})
