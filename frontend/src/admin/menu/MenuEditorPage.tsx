import { useQueryClient } from '@tanstack/react-query'
import { ArrowLeft, ChevronLeft, ChevronRight, CircleAlert } from 'lucide-react'
import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { ApiError } from '@/api/apiError'
import { MenuDayForm } from '@/admin/menu/MenuDayForm'
import { useAdminDiet } from '@/features/admin-diets/useAdminDiets'
import { fetchAdminMenu, type AdminMenuDay } from '@/features/admin-menu/adminMenuApi'
import { toRequestMeals } from '@/features/admin-menu/menuDaySchema'
import { MENU_ADMIN_PATH } from '@/features/admin-menu/menuPaths'
import {
  adminMenuWeekQueryKey,
  useAdminMenu,
  useCopyMenuDays,
} from '@/features/admin-menu/useAdminMenu'
import { ErrorAlert, SuccessStatus } from '@/features/forms/FormAlert'
import { addDays, parseIsoDate, toIsoDate, weekOf, type Week } from '@/features/menu/menuApi'

const weekdayFormat = new Intl.DateTimeFormat('pl-PL', { weekday: 'short' })
const dateFormat = new Intl.DateTimeFormat('pl-PL', { day: '2-digit', month: '2-digit' })

const navButtonClassName =
  'inline-flex items-center gap-1 rounded-full px-3 py-1.5 text-sm font-medium text-slate-700 ring-1 ring-slate-300 hover:ring-brand'

function shiftWeek(week: Week, weeks: number): Week {
  return weekOf(parseIsoDate(addDays(week.from, weeks * 7)))
}

function dayStatus(day: AdminMenuDay | undefined, past: boolean): string {
  if (past) {
    return day ? `Minął · ${day.totalKcal} kcal` : 'Minął'
  }
  return day ? `${day.totalKcal} kcal` : 'Pusty'
}

function copiedDaysMessage(count: number): string {
  if (count === 0) {
    return 'Nie skopiowano żadnego dnia: poprzedni tydzień jest pusty albo przyszłe dni tego tygodnia są już uzupełnione.'
  }
  const days = count === 1 ? 'dzień' : 'dni'
  return `Skopiowano ${count} ${days} z poprzedniego tygodnia.`
}

export function MenuEditorPage() {
  const { dietId = '' } = useParams()
  const today = toIsoDate(new Date())
  const currentWeek = weekOf(new Date())
  const [week, setWeek] = useState(currentWeek)
  const [selectedDate, setSelectedDate] = useState(today)
  const [copyStatus, setCopyStatus] = useState<string>()
  const queryClient = useQueryClient()
  const diet = useAdminDiet(dietId)
  const menu = useAdminMenu(dietId, week)
  const copyDays = useCopyMenuDays(dietId)

  function showWeek(next: Week) {
    setWeek(next)
    setCopyStatus(undefined)
    copyDays.reset()
    setSelectedDate(next.dates.includes(today) ? today : next.from)
  }

  async function copyPreviousWeek() {
    setCopyStatus(undefined)
    const previousWeek = shiftWeek(week, -1)
    const previousDays = await queryClient.fetchQuery({
      queryKey: adminMenuWeekQueryKey(dietId, previousWeek),
      queryFn: () => fetchAdminMenu(dietId, previousWeek.from, previousWeek.to),
    })
    const filled = new Set(menu.data?.map((day) => day.date))
    const copies = previousDays
      .map((day) => ({ date: addDays(day.date, 7), meals: toRequestMeals(day.meals) }))
      .filter(({ date }) => date >= today && !filled.has(date))
    const copied = await copyDays.mutateAsync(copies)
    setCopyStatus(copiedDaysMessage(copied))
  }

  if (diet.error instanceof ApiError && diet.error.status === 404) {
    return (
      <>
        <BackLink to={MENU_ADMIN_PATH}>Wybór diety</BackLink>
        <h1 className="mt-3 text-2xl font-semibold tracking-tight">Nie znaleziono diety</h1>
        <p className="mt-1 text-slate-600">
          Ta dieta nie istnieje albo należy do innego cateringu.
        </p>
      </>
    )
  }

  const daysByDate = new Map(menu.data?.map((day) => [day.date, day]))
  const weekHasFutureDays = week.to >= today

  return (
    <>
      <BackLink to={MENU_ADMIN_PATH}>Wybór diety</BackLink>
      <div className="mt-3 flex flex-wrap items-baseline gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">
          Jadłospis{diet.data && `: ${diet.data.name}`}
        </h1>
        <Link
          to={`/admin/diety/${dietId}`}
          className="text-sm font-medium text-brand-strong hover:underline"
        >
          Ustawienia diety
        </Link>
      </div>
      <div className="mt-6 flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => showWeek(shiftWeek(week, -1))}
            className={navButtonClassName}
          >
            <ChevronLeft aria-hidden className="size-4" />
            Poprzedni tydzień
          </button>
          <button
            type="button"
            disabled={week.from === currentWeek.from}
            onClick={() => showWeek(currentWeek)}
            className={`${navButtonClassName} disabled:opacity-50`}
          >
            Bieżący tydzień
          </button>
          <button
            type="button"
            onClick={() => showWeek(shiftWeek(week, 1))}
            className={navButtonClassName}
          >
            Następny tydzień
            <ChevronRight aria-hidden className="size-4" />
          </button>
        </div>
        {weekHasFutureDays && (
          <button
            type="button"
            disabled={copyDays.isPending || !menu.data}
            onClick={() => void copyPreviousWeek().catch(() => undefined)}
            className={`${navButtonClassName} disabled:cursor-wait disabled:opacity-60`}
          >
            {copyDays.isPending ? 'Kopiowanie…' : 'Skopiuj poprzedni tydzień'}
          </button>
        )}
      </div>
      <div className="mt-3 space-y-2">
        {copyStatus && <SuccessStatus>{copyStatus}</SuccessStatus>}
        {copyDays.isError && (
          <ErrorAlert>
            Nie udało się skopiować wszystkich dni. Sprawdź tydzień i spróbuj ponownie.
          </ErrorAlert>
        )}
      </div>
      {menu.isPending ? (
        <div
          aria-busy="true"
          aria-label="Ładowanie jadłospisu"
          className="mt-6 h-96 animate-pulse rounded-2xl bg-slate-200/60"
        />
      ) : menu.isError ? (
        <div
          role="alert"
          className="mt-6 flex items-start gap-3 rounded-2xl border border-red-200 bg-red-50 p-6 text-red-800"
        >
          <CircleAlert aria-hidden className="mt-0.5 size-5 shrink-0" />
          <div>
            <p>Nie udało się pobrać jadłospisu.</p>
            <button
              type="button"
              onClick={() => void menu.refetch()}
              className="mt-2 font-medium underline hover:no-underline"
            >
              Spróbuj ponownie
            </button>
          </div>
        </div>
      ) : (
        <div className="mt-6 grid items-start gap-6 lg:grid-cols-[14rem_1fr]">
          <ul
            aria-label="Dni tygodnia"
            className="grid grid-cols-2 gap-2 sm:grid-cols-4 lg:grid-cols-1"
          >
            {week.dates.map((date) => {
              const day = daysByDate.get(date)
              const past = date < today
              const selected = date === selectedDate
              const parsed = parseIsoDate(date)
              return (
                <li key={date}>
                  <button
                    type="button"
                    aria-pressed={selected}
                    onClick={() => setSelectedDate(date)}
                    className={`flex w-full items-center justify-between gap-2 rounded-xl px-3 py-2 text-left text-sm ring-1 transition ${
                      selected
                        ? 'bg-white font-semibold ring-brand'
                        : 'bg-white/60 ring-slate-200 hover:ring-brand'
                    } ${past ? 'text-slate-400' : 'text-slate-800'}`}
                  >
                    <span>
                      <span className="capitalize">{weekdayFormat.format(parsed)}</span>{' '}
                      {dateFormat.format(parsed)}
                    </span>
                    <span className={`text-xs ${day && !past ? 'text-brand-strong' : ''}`}>
                      {dayStatus(day, past)}
                    </span>
                  </button>
                </li>
              )
            })}
          </ul>
          <MenuDayForm
            key={selectedDate}
            dietId={dietId}
            date={selectedDate}
            day={daysByDate.get(selectedDate)}
            readOnly={selectedDate < today}
          />
        </div>
      )}
    </>
  )
}

function BackLink({ to, children }: { to: string; children: string }) {
  return (
    <Link
      to={to}
      className="inline-flex items-center gap-1 text-sm font-medium text-slate-500 hover:text-brand"
    >
      <ArrowLeft aria-hidden className="size-4" />
      {children}
    </Link>
  )
}
