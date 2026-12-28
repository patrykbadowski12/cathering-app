import { ArrowLeft, CalendarDays, CircleAlert, ExternalLink } from 'lucide-react'
import { Link, useLocation, useParams } from 'react-router'
import { ApiError } from '@/api/apiError'
import { DietDetailsForm } from '@/admin/diets/DietDetailsForm'
import { DietStatusSection } from '@/admin/diets/DietStatusSection'
import { StateBadge } from '@/admin/diets/StateBadge'
import { VariantsSection } from '@/admin/diets/VariantsSection'
import { menuEditorPath } from '@/features/admin-menu/menuPaths'
import { useAdminDiet } from '@/features/admin-diets/useAdminDiets'
import { SuccessStatus } from '@/features/forms/FormAlert'

function BackLink() {
  return (
    <Link
      to="/admin/diety"
      className="inline-flex items-center gap-1 text-sm font-medium text-slate-500 hover:text-brand"
    >
      <ArrowLeft aria-hidden className="size-4" />
      Wszystkie diety
    </Link>
  )
}

export function EditDietPage() {
  const { dietId = '' } = useParams()
  const location = useLocation()
  const { data: diet, isPending, error, refetch } = useAdminDiet(dietId)
  const justCreated = (location.state as { created?: boolean } | null)?.created === true

  if (isPending) {
    return (
      <div
        aria-busy="true"
        aria-label="Ładowanie diety"
        className="h-96 animate-pulse rounded-2xl bg-slate-200/60"
      />
    )
  }

  if (error instanceof ApiError && error.status === 404) {
    return (
      <>
        <BackLink />
        <h1 className="mt-3 text-2xl font-semibold tracking-tight">Nie znaleziono diety</h1>
        <p className="mt-1 text-slate-600">
          Ta dieta nie istnieje albo należy do innego cateringu.
        </p>
      </>
    )
  }

  if (error) {
    return (
      <div
        role="alert"
        className="flex items-start gap-3 rounded-2xl border border-red-200 bg-red-50 p-6 text-red-800"
      >
        <CircleAlert aria-hidden className="mt-0.5 size-5 shrink-0" />
        <div>
          <p>Nie udało się pobrać diety.</p>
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

  return (
    <>
      <BackLink />
      <div className="mt-3 flex flex-wrap items-center gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">{diet.name}</h1>
        <StateBadge state={diet.state} />
        <Link
          to={menuEditorPath(diet.id)}
          className="inline-flex items-center gap-1 text-sm font-medium text-brand-strong hover:underline"
        >
          <CalendarDays aria-hidden className="size-4" />
          Jadłospis
        </Link>
        {diet.state === 'ACTIVE' && (
          <Link
            to={`/diety/${diet.slug}`}
            className="inline-flex items-center gap-1 text-sm font-medium text-brand-strong hover:underline"
          >
            Zobacz w sklepie
            <ExternalLink aria-hidden className="size-4" />
          </Link>
        )}
      </div>
      {justCreated && (
        <div className="mt-4">
          <SuccessStatus>Dieta utworzona. Poniżej możesz dodać kolejne warianty.</SuccessStatus>
        </div>
      )}
      <div className="mt-6 grid items-start gap-6 lg:grid-cols-[1fr_22rem]">
        <div className="space-y-6">
          <VariantsSection diet={diet} />
          <DietDetailsForm diet={diet} />
        </div>
        <DietStatusSection diet={diet} />
      </div>
    </>
  )
}
