import { Leaf } from 'lucide-react'
import { useId, useRef, useState, type KeyboardEvent } from 'react'
import {
  toIsoDate,
  weekOf,
  type MealType,
  type MenuSelection,
  type ShopMenuDay,
} from '@/features/menu/menuApi'
import { useWeeklyMenu } from '@/features/menu/useWeeklyMenu'

const mealLabels: Record<MealType, string> = {
  BREAKFAST: 'Śniadanie',
  SECOND_BREAKFAST: 'II śniadanie',
  LUNCH: 'Obiad',
  AFTERNOON_SNACK: 'Podwieczorek',
  DINNER: 'Kolacja',
}

const weekdayFormat = new Intl.DateTimeFormat('pl-PL', { weekday: 'short' })
const dateFormat = new Intl.DateTimeFormat('pl-PL', { day: '2-digit', month: '2-digit' })
const fullDateFormat = new Intl.DateTimeFormat('pl-PL', {
  weekday: 'long',
  day: 'numeric',
  month: 'long',
})

function parseDate(isoDate: string): Date {
  const [year, month, day] = isoDate.split('-').map(Number)
  return new Date(year ?? 1970, (month ?? 1) - 1, day ?? 1)
}

interface WeeklyMenuProps {
  selection: MenuSelection
  today?: Date
}

export function WeeklyMenu({ selection, today = new Date() }: WeeklyMenuProps) {
  const week = weekOf(today)
  const [selectedDate, setSelectedDate] = useState(() => toIsoDate(today))
  const {
    data: menu,
    isPending,
    isError,
    isPlaceholderData,
    refetch,
  } = useWeeklyMenu(selection, week)

  if (isPending) {
    return <div aria-busy="true" className="h-96 animate-pulse rounded-2xl bg-slate-100" />
  }

  if (isError) {
    return (
      <div role="alert" className="flex flex-wrap items-center gap-3 text-slate-600">
        <p>Nie udało się pobrać jadłospisu.</p>
        <button
          type="button"
          onClick={() => void refetch()}
          className="rounded-full px-4 py-2 text-sm font-medium ring-1 ring-slate-300 hover:ring-brand"
        >
          Spróbuj ponownie
        </button>
      </div>
    )
  }

  if (menu.days.length === 0) {
    return (
      <p className="rounded-2xl bg-white p-6 text-slate-600 ring-1 ring-slate-200">
        Jadłospis na ten tydzień pojawi się wkrótce.
      </p>
    )
  }

  const daysByDate = new Map(menu.days.map((day) => [day.date, day]))

  return (
    <div aria-busy={isPlaceholderData} className={isPlaceholderData ? 'opacity-60' : undefined}>
      <MenuTabs
        dates={week.dates}
        daysByDate={daysByDate}
        kcal={menu.kcal}
        selectedDate={week.dates.includes(selectedDate) ? selectedDate : week.from}
        onSelect={setSelectedDate}
      />
    </div>
  )
}

interface MenuTabsProps {
  dates: string[]
  daysByDate: Map<string, ShopMenuDay>
  kcal: number
  selectedDate: string
  onSelect: (date: string) => void
}

function MenuTabs({ dates, daysByDate, kcal, selectedDate, onSelect }: MenuTabsProps) {
  const tabRefs = useRef<(HTMLButtonElement | null)[]>([])
  const idPrefix = useId()
  const selectedIndex = dates.indexOf(selectedDate)
  const selectedDay = daysByDate.get(selectedDate)

  function selectTab(index: number) {
    const nextIndex = (index + dates.length) % dates.length
    const date = dates[nextIndex]
    if (date) {
      onSelect(date)
    }
    tabRefs.current[nextIndex]?.focus()
  }

  function handleKeyDown(event: KeyboardEvent<HTMLButtonElement>) {
    const keyActions: Record<string, () => void> = {
      ArrowRight: () => selectTab(selectedIndex + 1),
      ArrowLeft: () => selectTab(selectedIndex - 1),
      Home: () => selectTab(0),
      End: () => selectTab(dates.length - 1),
    }
    const action = keyActions[event.key]
    if (action) {
      event.preventDefault()
      action()
    }
  }

  return (
    <div className="overflow-hidden rounded-2xl bg-white ring-1 ring-slate-200">
      <div
        role="tablist"
        aria-label="Dni tygodnia"
        className="flex gap-1 overflow-x-auto border-b border-slate-200 bg-slate-50 p-2"
      >
        {dates.map((isoDate, index) => {
          const date = parseDate(isoDate)
          const selected = index === selectedIndex
          return (
            <button
              key={isoDate}
              ref={(element) => {
                tabRefs.current[index] = element
              }}
              id={`${idPrefix}-tab-${index}`}
              type="button"
              role="tab"
              aria-selected={selected}
              aria-controls={`${idPrefix}-panel`}
              tabIndex={selected ? 0 : -1}
              onClick={() => onSelect(isoDate)}
              onKeyDown={handleKeyDown}
              className={`flex min-w-16 flex-1 flex-col items-center rounded-xl px-3 py-2 text-sm transition ${
                selected
                  ? 'bg-white font-semibold text-brand-strong shadow-sm ring-1 ring-slate-200'
                  : 'text-slate-500 hover:bg-white/70 hover:text-slate-700'
              }`}
            >
              <span className="capitalize">{weekdayFormat.format(date)}</span>
              <span className="text-xs font-normal">{dateFormat.format(date)}</span>
            </button>
          )
        })}
      </div>
      <div
        id={`${idPrefix}-panel`}
        role="tabpanel"
        aria-labelledby={`${idPrefix}-tab-${selectedIndex}`}
        className="p-6"
      >
        <div className="flex flex-wrap items-baseline justify-between gap-2">
          <h3 className="text-lg font-semibold first-letter:uppercase">
            {fullDateFormat.format(parseDate(selectedDate))}
          </h3>
          {selectedDay && (
            <p className="text-sm text-slate-500">
              Razem <span className="font-semibold text-slate-900">{kcal}</span> kcal
            </p>
          )}
        </div>
        {selectedDay ? (
          <ul className="mt-4 divide-y divide-slate-100">
            {selectedDay.meals.map((meal) => (
              <li key={meal.type} className="flex items-start justify-between gap-4 py-4">
                <div>
                  <p className="text-sm font-medium text-brand-strong">{mealLabels[meal.type]}</p>
                  <p className="mt-0.5 text-slate-800">{meal.name}</p>
                  {meal.vegetarian && (
                    <span className="mt-2 inline-flex items-center gap-1 rounded-full bg-brand-soft px-2 py-0.5 text-xs font-medium text-brand-strong">
                      <Leaf aria-hidden className="size-3" />
                      Wegetariańskie
                    </span>
                  )}
                </div>
                <span className="shrink-0 text-sm text-slate-500">ok. {meal.kcal} kcal</span>
              </li>
            ))}
          </ul>
        ) : (
          <p className="mt-4 text-slate-600">Jadłospis na ten dzień pojawi się wkrótce.</p>
        )}
      </div>
    </div>
  )
}
