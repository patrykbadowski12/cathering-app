import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { useState } from 'react'
import { describe, expect, it } from 'vitest'
import { WeeklyMenu } from '@/features/menu/WeeklyMenu'
import { menuHandler } from '@/test/menuHandlers'
import { renderWithProviders } from '@/test/render'
import { server } from '@/test/server'

const wednesday = new Date(2027, 0, 13)
const keto = { slug: 'keto', kcal: 1500 }

function MenuWithVariantSwitch() {
  const [kcal, setKcal] = useState(1500)
  return (
    <>
      <button type="button" onClick={() => setKcal(2000)}>
        2000 kcal
      </button>
      <WeeklyMenu selection={{ slug: 'keto', kcal }} today={wednesday} />
    </>
  )
}

describe('WeeklyMenu', () => {
  it('shows seven days of the current week with today selected', async () => {
    server.use(menuHandler())
    renderWithProviders(<WeeklyMenu selection={keto} today={wednesday} />)

    const tabs = await screen.findAllByRole('tab')
    expect(tabs).toHaveLength(7)
    expect(tabs[0]).toHaveTextContent('11.01')
    expect(tabs[6]).toHaveTextContent('17.01')
    expect(tabs[2]).toHaveAttribute('aria-selected', 'true')
  })

  it('shows meals from the API with approximate kcal and the exact day total', async () => {
    server.use(menuHandler())
    renderWithProviders(<WeeklyMenu selection={keto} today={wednesday} />)

    const panel = await screen.findByRole('tabpanel')
    expect(within(panel).getByText('Śniadanie')).toBeInTheDocument()
    expect(within(panel).getByText('Owsianka keto')).toBeInTheDocument()
    expect(within(panel).getByText('ok. 600 kcal')).toBeInTheDocument()
    expect(within(panel).getByText('ok. 900 kcal')).toBeInTheDocument()
    expect(within(panel).getByText(/^Razem/)).toHaveTextContent('Razem 1500 kcal')
  })

  it('tells that the menu of a day without one is coming soon', async () => {
    const user = userEvent.setup()
    server.use(menuHandler({ hasMenu: (date) => date === '2027-01-13' }))
    renderWithProviders(<WeeklyMenu selection={keto} today={wednesday} />)
    const tabs = await screen.findAllByRole('tab')

    await user.click(tabs[3]!)

    const panel = screen.getByRole('tabpanel')
    expect(
      within(panel).getByText('Jadłospis na ten dzień pojawi się wkrótce.'),
    ).toBeInTheDocument()
    expect(within(panel).queryByText(/^Razem/)).not.toBeInTheDocument()
  })

  it('does not promise a menu for a past day without one', async () => {
    const user = userEvent.setup()
    server.use(menuHandler({ hasMenu: (date) => date === '2027-01-13' }))
    renderWithProviders(<WeeklyMenu selection={keto} today={wednesday} />)
    const tabs = await screen.findAllByRole('tab')

    await user.click(tabs[1]!)

    const panel = screen.getByRole('tabpanel')
    expect(
      within(panel).getByText('Ten dzień już minął, nie było na niego jadłospisu.'),
    ).toBeInTheDocument()
    expect(within(panel).queryByText(/pojawi się wkrótce/)).not.toBeInTheDocument()
  })

  it('shows one message instead of tabs when the week has no menu', async () => {
    server.use(menuHandler({ hasMenu: () => false }))
    renderWithProviders(<WeeklyMenu selection={keto} today={wednesday} />)

    expect(
      await screen.findByText('Jadłospis na ten tydzień pojawi się wkrótce.'),
    ).toBeInTheDocument()
    expect(screen.queryByRole('tab')).not.toBeInTheDocument()
  })

  it('keeps the selected day and updates kcal when the variant changes', async () => {
    const user = userEvent.setup()
    server.use(menuHandler())
    renderWithProviders(<MenuWithVariantSwitch />)
    const tabs = await screen.findAllByRole('tab')
    await user.click(tabs[4]!)

    await user.click(screen.getByRole('button', { name: '2000 kcal' }))

    expect(await screen.findByText('ok. 800 kcal')).toBeInTheDocument()
    expect(screen.getByText(/^Razem/)).toHaveTextContent('Razem 2000 kcal')
    expect(screen.getAllByRole('tab')[4]).toHaveAttribute('aria-selected', 'true')
  })

  it('lets the user retry after an error', async () => {
    const user = userEvent.setup()
    server.use(
      http.get('/api/v1/shop/diets/:slug/menu', () => new HttpResponse(null, { status: 500 }), {
        once: true,
      }),
      menuHandler(),
    )
    renderWithProviders(<WeeklyMenu selection={keto} today={wednesday} />)

    const alert = await screen.findByRole('alert')
    expect(alert).toHaveTextContent('Nie udało się pobrać jadłospisu.')
    await user.click(within(alert).getByRole('button', { name: 'Spróbuj ponownie' }))

    expect(await screen.findByText('Owsianka keto')).toBeInTheDocument()
  })

  it('switches day with arrow keys', async () => {
    const user = userEvent.setup()
    server.use(menuHandler())
    renderWithProviders(<WeeklyMenu selection={keto} today={wednesday} />)
    const tabs = await screen.findAllByRole('tab')

    await user.click(tabs[0]!)
    await user.keyboard('{ArrowRight}')
    expect(tabs[1]).toHaveAttribute('aria-selected', 'true')
    expect(tabs[1]).toHaveFocus()

    await user.keyboard('{ArrowLeft}{ArrowLeft}')
    expect(tabs[6]).toHaveAttribute('aria-selected', 'true')
  })
})
