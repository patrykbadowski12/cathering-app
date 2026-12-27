import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { rememberDietSelection } from '@/features/diets/dietSelection'
import type { ShopDiet } from '@/features/diets/shopDietsApi'
import { WeeklyMenuSection } from '@/shop/home/WeeklyMenuSection'
import { menuHandler } from '@/test/menuHandlers'
import { renderWithProviders } from '@/test/render'
import { server } from '@/test/server'

const diets: ShopDiet[] = [
  {
    slug: 'keto',
    name: 'Keto',
    description: 'Low carb',
    priceFrom: 5990,
    variants: [
      { id: 'keto-1500', kcal: 1500, price: 5990 },
      { id: 'keto-2000', kcal: 2000, price: 6990 },
    ],
  },
  {
    slug: 'sport',
    name: 'Sport',
    description: 'High protein',
    priceFrom: 7990,
    variants: [{ id: 'sport-2500', kcal: 2500, price: 7990 }],
  },
]

function renderSection(route = '/') {
  return renderWithProviders(<WeeklyMenuSection />, { route })
}

async function expectDayTotal(kcal: number) {
  await waitFor(() =>
    expect(within(screen.getByRole('tabpanel')).getByText(/^Razem/)).toHaveTextContent(
      `Razem ${kcal} kcal`,
    ),
  )
}

describe('WeeklyMenuSection', () => {
  beforeEach(() => {
    window.HTMLElement.prototype.scrollIntoView = vi.fn()
    server.use(
      http.get('/api/v1/shop/diets', () => HttpResponse.json(diets)),
      menuHandler(),
    )
  })

  it('selects the first diet and its lowest kcal variant by default', async () => {
    renderSection()

    expect(await screen.findByRole('button', { name: /Keto/ })).toHaveAttribute(
      'aria-pressed',
      'true',
    )
    await expectDayTotal(1500)
  })

  it('switches the menu to the chosen diet', async () => {
    const user = userEvent.setup()
    renderSection()

    await user.click(await screen.findByRole('button', { name: /Sport/ }))

    expect(screen.getByRole('button', { name: /Sport/ })).toHaveAttribute('aria-pressed', 'true')
    await expectDayTotal(2500)
  })

  it('opens with the diet and kcal from the link', async () => {
    renderSection('/?dieta=keto&kcal=2000#jadlospis')

    expect(await screen.findByRole('button', { name: /Keto/ })).toHaveAttribute(
      'aria-pressed',
      'true',
    )
    await expectDayTotal(2000)
  })

  it('starts with the diet and kcal chosen last on a diet page', async () => {
    rememberDietSelection({ slug: 'keto', kcal: 2000 })

    renderSection()

    expect(await screen.findByRole('button', { name: /Keto/ })).toHaveAttribute(
      'aria-pressed',
      'true',
    )
    await expectDayTotal(2000)
  })

  it('uses the kcal remembered for a diet chosen with the buttons', async () => {
    const user = userEvent.setup()
    rememberDietSelection({ slug: 'keto', kcal: 2000 })
    rememberDietSelection({ slug: 'sport' })
    renderSection()
    expect(await screen.findByRole('button', { name: /Sport/ })).toHaveAttribute(
      'aria-pressed',
      'true',
    )

    await user.click(screen.getByRole('button', { name: /Keto/ }))

    await expectDayTotal(2000)
  })

  it('prefers the diet from the link over the remembered one', async () => {
    rememberDietSelection({ slug: 'keto', kcal: 2000 })

    renderSection('/?dieta=sport')

    expect(await screen.findByRole('button', { name: /Sport/ })).toHaveAttribute(
      'aria-pressed',
      'true',
    )
    await expectDayTotal(2500)
  })

  it('asks the API for the menu of the selected diet and kcal', async () => {
    renderSection('/?dieta=sport')

    expect(await screen.findByText('Owsianka sport')).toBeInTheDocument()
    await expectDayTotal(2500)
  })

  it('says the menu is coming soon when there are no diets', async () => {
    server.use(http.get('/api/v1/shop/diets', () => HttpResponse.json([])))

    renderSection()

    expect(await screen.findByText('Jadłospis pojawi się wkrótce.')).toBeInTheDocument()
  })
})
