import { screen, within } from '@testing-library/react'
import { Route, Routes } from 'react-router'
import { describe, expect, it } from 'vitest'
import { AdminLayout } from '@/admin/AdminLayout'
import { renderWithProviders } from '@/test/render'

function renderAt(route: string) {
  return renderWithProviders(
    <Routes>
      <Route path="/admin" element={<AdminLayout />}>
        <Route path="*" element={null} />
      </Route>
    </Routes>,
    { route },
  )
}

describe('AdminLayout', () => {
  it('marks the menu section as current in the menu editor', () => {
    renderAt('/admin/jadlospis/keto-id')

    const nav = screen.getByRole('navigation', { name: 'Panel' })
    expect(within(nav).getByRole('link', { name: 'Jadłospis' })).toHaveAttribute(
      'aria-current',
      'page',
    )
    expect(within(nav).getByRole('link', { name: 'Diety' })).not.toHaveAttribute('aria-current')
  })
})
