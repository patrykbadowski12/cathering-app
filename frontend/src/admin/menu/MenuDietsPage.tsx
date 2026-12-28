import { ChevronRight, CircleAlert } from 'lucide-react'
import { Link } from 'react-router'
import { StateBadge } from '@/admin/diets/StateBadge'
import { useAdminDiets } from '@/features/admin-diets/useAdminDiets'
import { menuEditorPath } from '@/features/admin-menu/menuPaths'

export function MenuDietsPage() {
  return (
    <>
      <h1 className="text-2xl font-semibold tracking-tight">Jadłospis</h1>
      <p className="mt-1 text-slate-600">Wybierz dietę, dla której chcesz ułożyć jadłospis.</p>
      <div className="mt-6">
        <DietChoice />
      </div>
    </>
  )
}

function DietChoice() {
  const { data: diets, isPending, isError, refetch } = useAdminDiets()

  if (isPending) {
    return (
      <div aria-busy="true" aria-label="Ładowanie diet" className="space-y-2">
        {[1, 2, 3].map((placeholder) => (
          <div key={placeholder} className="h-14 animate-pulse rounded-lg bg-slate-200/60" />
        ))}
      </div>
    )
  }

  if (isError) {
    return (
      <div
        role="alert"
        className="flex items-start gap-3 rounded-2xl border border-red-200 bg-red-50 p-6 text-red-800"
      >
        <CircleAlert aria-hidden className="mt-0.5 size-5 shrink-0" />
        <div>
          <p>Nie udało się pobrać listy diet.</p>
          <button
            type="button"
            onClick={() => void refetch()}
            className="mt-2 font-medium underline hover:no-underline"
          >
            Spróbuj ponownie
          </button>
        </div>
      </div>
    )
  }

  if (diets.length === 0) {
    return (
      <p className="rounded-2xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center text-slate-600">
        Jadłospis układa się dla diety, a nie masz jeszcze żadnej.{' '}
        <Link
          to="/admin/diety/nowa"
          className="font-medium text-brand-strong underline hover:no-underline"
        >
          Dodaj pierwszą dietę
        </Link>
        .
      </p>
    )
  }

  return (
    <ul className="divide-y divide-slate-100 overflow-hidden rounded-2xl bg-white ring-1 ring-slate-200">
      {diets.map((diet) => (
        <li key={diet.id}>
          <Link
            to={menuEditorPath(diet.id)}
            className="flex items-center justify-between gap-4 px-4 py-3 transition hover:bg-slate-50"
          >
            <span className="flex flex-wrap items-center gap-3">
              <span className="font-medium text-slate-900">{diet.name}</span>
              <StateBadge state={diet.state} />
            </span>
            <ChevronRight aria-hidden className="size-4 text-slate-400" />
          </Link>
        </li>
      ))}
    </ul>
  )
}
