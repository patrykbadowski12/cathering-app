import type { DietState } from '@/features/admin-diets/adminDietsApi'

const badges: Record<DietState, { label: string; className: string }> = {
  ACTIVE: { label: 'Aktywna', className: 'bg-brand-soft text-brand-strong' },
  INACTIVE: { label: 'Wyłączona', className: 'bg-slate-200 text-slate-700' },
}

const variantLabels: Record<DietState, string> = { ACTIVE: 'Aktywny', INACTIVE: 'Wyłączony' }

export function StateBadge({ state, variant = false }: { state: DietState; variant?: boolean }) {
  const badge = badges[state]
  return (
    <span
      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium whitespace-nowrap ${badge.className}`}
    >
      {variant ? variantLabels[state] : badge.label}
    </span>
  )
}
