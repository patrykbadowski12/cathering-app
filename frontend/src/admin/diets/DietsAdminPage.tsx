import { CircleAlert, Plus } from 'lucide-react'
import { Link } from 'react-router'
import { StateBadge } from '@/admin/diets/StateBadge'
import { useAdminDiets } from '@/features/admin-diets/useAdminDiets'
import { menuEditorPath } from '@/features/admin-menu/menuPaths'
import { formatPrice } from '@/features/diets/dietFormat'

export function DietsAdminPage() {
  return (
    <>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Diety</h1>
          <p className="mt-1 text-slate-600">
            Aktywne diety i warianty klienci widzą w sklepie. Wyłączone są widoczne tylko tutaj.
          </p>
        </div>
        <Link
          to="/admin/diety/nowa"
          className="inline-flex items-center gap-2 rounded-full bg-brand px-4 py-2.5 font-medium text-brand-foreground transition hover:bg-brand-strong"
        >
          <Plus aria-hidden className="size-4" />
          Nowa dieta
        </Link>
      </div>
      <div className="mt-6">
        <DietsTable />
      </div>
    </>
  )
}

function DietsTable() {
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
        Nie masz jeszcze żadnej diety.{' '}
        <Link
          to="/admin/diety/nowa"
          className="font-medium text-brand-strong underline hover:no-underline"
        >
          Dodaj pierwszą
        </Link>
        .
      </p>
    )
  }

  return (
    <div className="overflow-x-auto rounded-2xl bg-white ring-1 ring-slate-200">
      <table className="w-full text-left text-sm">
        <caption className="sr-only">Diety</caption>
        <thead className="border-b border-slate-200 bg-slate-50 text-slate-500">
          <tr>
            <th scope="col" className="px-4 py-3 font-medium">
              Nazwa
            </th>
            <th scope="col" className="px-4 py-3 font-medium">
              Warianty
            </th>
            <th scope="col" className="px-4 py-3 font-medium">
              Status
            </th>
            <th scope="col" className="px-4 py-3 font-medium">
              <span className="sr-only">Jadłospis</span>
            </th>
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {diets.map((diet) => {
            const inactive = diet.state === 'INACTIVE'
            return (
              <tr key={diet.id} className={inactive ? 'bg-slate-50 text-slate-500' : undefined}>
                <td className="px-4 py-3">
                  <Link
                    to={`/admin/diety/${diet.id}`}
                    className={`font-medium hover:text-brand hover:underline ${inactive ? '' : 'text-slate-900'}`}
                  >
                    {diet.name}
                  </Link>
                </td>
                <td className="px-4 py-3">
                  <ul className="flex flex-wrap gap-1.5">
                    {diet.variants.map((variant) => (
                      <li
                        key={variant.id}
                        className={`rounded-full px-2.5 py-0.5 text-xs whitespace-nowrap ring-1 ${
                          variant.state === 'ACTIVE'
                            ? 'text-slate-700 ring-slate-300'
                            : 'text-slate-400 line-through ring-slate-200'
                        }`}
                      >
                        {variant.kcal} kcal · {formatPrice(variant.price)}
                        {variant.state === 'INACTIVE' && (
                          <span className="sr-only"> (wyłączony)</span>
                        )}
                      </li>
                    ))}
                  </ul>
                </td>
                <td className="px-4 py-3">
                  <StateBadge state={diet.state} />
                </td>
                <td className="px-4 py-3 text-right">
                  <Link
                    to={menuEditorPath(diet.id)}
                    aria-label={`Jadłospis: ${diet.name}`}
                    className="font-medium whitespace-nowrap text-brand-strong hover:underline"
                  >
                    Jadłospis
                  </Link>
                </td>
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}
