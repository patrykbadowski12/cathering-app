import { zodResolver } from '@hookform/resolvers/zod'
import { Leaf } from 'lucide-react'
import { useState } from 'react'
import { useForm, useWatch, type Path } from 'react-hook-form'
import { ConfirmAction } from '@/admin/diets/ConfirmAction'
import { MealNameField } from '@/admin/menu/MealNameField'
import {
  fetchAdminMenu,
  type AdminMenuDay,
  type MealSuggestion,
} from '@/features/admin-menu/adminMenuApi'
import {
  MEAL_TYPES,
  mealKcal,
  menuDaySchema,
  toFormValues,
  toMealRequests,
  type MenuDayFormValues,
} from '@/features/admin-menu/menuDaySchema'
import { useDeleteMenuDay, useSaveMenuDay } from '@/features/admin-menu/useAdminMenu'
import { ErrorAlert, SuccessStatus } from '@/features/forms/FormAlert'
import { FormField } from '@/features/forms/FormField'
import { applyServerErrors, errorMessage } from '@/features/forms/serverErrors'
import { mealLabels } from '@/features/menu/mealLabels'
import { addDays, parseIsoDate, type MealType } from '@/features/menu/menuApi'

const fullDateFormat = new Intl.DateTimeFormat('pl-PL', {
  weekday: 'long',
  day: 'numeric',
  month: 'long',
})

const serverMessages = {
  date: 'Ten dzień już minął, jego jadłospisu nie można zmienić.',
  meals: 'Każdy posiłek może wystąpić w dniu tylko raz.',
}

interface MenuDayFormProps {
  dietId: string
  date: string
  day: AdminMenuDay | undefined
  readOnly: boolean
}

export function MenuDayForm({ dietId, date, day, readOnly }: MenuDayFormProps) {
  const saveDay = useSaveMenuDay(dietId)
  const deleteDay = useDeleteMenuDay(dietId)
  const [status, setStatus] = useState<string>()
  const [copyError, setCopyError] = useState<string>()
  const {
    register,
    handleSubmit,
    reset,
    setError,
    setValue,
    clearErrors,
    control,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<MenuDayFormValues>({
    resolver: zodResolver(menuDaySchema),
    defaultValues: toFormValues(day?.meals),
  })
  const meals = useWatch({ control, name: 'meals' })
  const totalKcal = MEAL_TYPES.reduce((sum, type) => sum + (mealKcal(meals[type]) ?? 0), 0)

  function fillMeal(type: MealType, suggestion: MealSuggestion) {
    const options = { shouldDirty: true }
    setValue(`meals.${type}.name`, suggestion.name, options)
    setValue(`meals.${type}.kcal`, String(suggestion.kcal), options)
    setValue(`meals.${type}.vegetarian`, suggestion.vegetarian, options)
    clearErrors([`meals.${type}.name`, `meals.${type}.kcal`])
  }

  async function onSubmit(values: MenuDayFormValues) {
    setStatus(undefined)
    const requests = toMealRequests(values)
    try {
      const saved = await saveDay.mutateAsync({ date, meals: requests })
      reset(toFormValues(saved.meals))
      setStatus('Zapisano jadłospis dnia.')
    } catch (error) {
      const fieldMap: Partial<Record<string, Path<MenuDayFormValues>>> = {}
      requests.forEach(({ type }, index) => {
        fieldMap[`meals[${index}].name`] = `meals.${type}.name`
        fieldMap[`meals[${index}].kcal`] = `meals.${type}.kcal`
      })
      applyServerErrors(error, setError, fieldMap, {
        messages: serverMessages,
        fallback: 'Nie udało się zapisać jadłospisu. Spróbuj ponownie.',
      })
    }
  }

  async function copyPreviousDay() {
    setStatus(undefined)
    setCopyError(undefined)
    const previousDate = addDays(date, -1)
    try {
      const [previous] = await fetchAdminMenu(dietId, previousDate, previousDate)
      if (!previous) {
        setCopyError('Poprzedni dzień nie ma jadłospisu.')
        return
      }
      reset(toFormValues(previous.meals), { keepDefaultValues: true })
      setStatus('Wstawiono posiłki z poprzedniego dnia. Zapisz, żeby je zachować.')
    } catch {
      setCopyError('Nie udało się pobrać poprzedniego dnia. Spróbuj ponownie.')
    }
  }

  function removeDay() {
    setStatus(undefined)
    deleteDay.mutate(date, {
      onSuccess: () => {
        reset(toFormValues())
        setStatus('Usunięto jadłospis dnia.')
      },
    })
  }

  return (
    <form
      noValidate
      aria-label="Jadłospis dnia"
      onSubmit={handleSubmit(onSubmit)}
      className="space-y-5 rounded-2xl bg-white p-6 ring-1 ring-slate-200"
    >
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="text-lg font-semibold first-letter:uppercase">
          {fullDateFormat.format(parseIsoDate(date))}
        </h2>
        <p className="text-sm text-slate-500">
          Razem <span className="font-semibold text-slate-900">{totalKcal}</span> kcal
        </p>
      </div>
      {readOnly ? (
        <p className="rounded-lg bg-slate-100 p-3 text-sm text-slate-600">
          Ten dzień już minął, jadłospis jest tylko do odczytu.
        </p>
      ) : (
        <p className="text-sm text-slate-500">
          Wpisz posiłki dla jednej kaloryczności, a pomiń te, których w tym dniu nie ma. W sklepie
          porcje przeliczą się proporcjonalnie na każdy wariant diety.
        </p>
      )}
      <fieldset disabled={readOnly} className="space-y-4">
        {MEAL_TYPES.map((type) => (
          <fieldset
            key={type}
            className="grid gap-3 rounded-xl p-4 ring-1 ring-slate-200 sm:grid-cols-[1fr_9rem]"
          >
            <legend className="px-1 text-sm font-semibold text-brand-strong">
              {mealLabels[type]}
            </legend>
            <MealNameField
              label="Nazwa"
              mealType={type}
              value={meals[type].name}
              registration={register(`meals.${type}.name`)}
              error={errors.meals?.[type]?.name?.message}
              onPick={(suggestion) => fillMeal(type, suggestion)}
            />
            <FormField
              label="Kaloryczność"
              inputMode="numeric"
              suffix="kcal"
              registration={register(`meals.${type}.kcal`)}
              error={errors.meals?.[type]?.kcal?.message}
            />
            <label className="inline-flex items-center gap-2 text-sm text-slate-700">
              <input
                type="checkbox"
                className="size-4 accent-brand"
                {...register(`meals.${type}.vegetarian`)}
              />
              <Leaf aria-hidden className="size-4 text-brand" />
              Wegetariański
            </label>
          </fieldset>
        ))}
      </fieldset>
      {errors.meals?.message && <ErrorAlert>{errors.meals.message}</ErrorAlert>}
      {errors.root?.server && <ErrorAlert>{errors.root.server.message}</ErrorAlert>}
      {copyError && <ErrorAlert>{copyError}</ErrorAlert>}
      {deleteDay.isError && (
        <ErrorAlert>
          {errorMessage(deleteDay.error, {
            messages: serverMessages,
            fallback: 'Nie udało się usunąć jadłospisu. Spróbuj ponownie.',
          })}
        </ErrorAlert>
      )}
      {status && <SuccessStatus>{status}</SuccessStatus>}
      {!readOnly && (
        <div className="flex flex-wrap items-center gap-3">
          <button
            type="submit"
            disabled={isSubmitting || !isDirty}
            className="rounded-full bg-brand px-5 py-2.5 font-medium text-brand-foreground transition hover:bg-brand-strong disabled:cursor-not-allowed disabled:opacity-50"
          >
            {isSubmitting ? 'Zapisywanie…' : 'Zapisz dzień'}
          </button>
          <button
            type="button"
            onClick={() => void copyPreviousDay()}
            className="rounded-full px-4 py-2 text-sm font-medium text-slate-700 ring-1 ring-slate-300 hover:ring-brand"
          >
            Skopiuj z poprzedniego dnia
          </button>
          {day && (
            <ConfirmAction
              label="Usuń dzień"
              question="Usunąć jadłospis tego dnia?"
              confirmLabel="Usuń"
              destructive
              pending={deleteDay.isPending}
              onConfirm={removeDay}
            />
          )}
        </div>
      )}
    </form>
  )
}
