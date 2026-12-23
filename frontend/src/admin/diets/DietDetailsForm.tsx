import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import type { AdminDiet } from '@/features/admin-diets/adminDietsApi'
import { dietDetailsSchema, type DietDetailsValues } from '@/features/admin-diets/dietSchemas'
import { useUpdateDiet } from '@/features/admin-diets/useAdminDiets'
import { ErrorAlert, SuccessStatus } from '@/features/forms/FormAlert'
import { FormField } from '@/features/forms/FormField'
import { applyServerErrors } from '@/features/forms/serverErrors'

export function DietDetailsForm({ diet }: { diet: AdminDiet }) {
  const updateDiet = useUpdateDiet(diet.id)
  const [saved, setSaved] = useState(false)
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<DietDetailsValues>({
    resolver: zodResolver(dietDetailsSchema),
    defaultValues: { name: diet.name, description: diet.description },
  })

  async function onSubmit(values: DietDetailsValues) {
    setSaved(false)
    try {
      await updateDiet.mutateAsync(values)
      reset(values)
      setSaved(true)
    } catch (error) {
      applyServerErrors(
        error,
        setError,
        { name: 'name', description: 'description' },
        { fallback: 'Nie udało się zapisać zmian. Spróbuj ponownie.' },
      )
    }
  }

  return (
    <form
      noValidate
      aria-label="Nazwa i opis"
      onSubmit={handleSubmit(onSubmit)}
      className="space-y-5 rounded-2xl bg-white p-6 ring-1 ring-slate-200"
    >
      <div>
        <h2 className="text-lg font-semibold">Nazwa i opis</h2>
        <p className="mt-1 text-sm text-slate-500">
          Adres diety w sklepie (<code>/diety/{diet.slug}</code>) nie zmienia się po zmianie nazwy.
        </p>
      </div>
      <FormField label="Nazwa" registration={register('name')} error={errors.name?.message} />
      <FormField
        label="Opis"
        multiline
        registration={register('description')}
        error={errors.description?.message}
      />
      {errors.root?.server && <ErrorAlert>{errors.root.server.message}</ErrorAlert>}
      {saved && <SuccessStatus>Zapisano zmiany.</SuccessStatus>}
      <button
        type="submit"
        disabled={isSubmitting || !isDirty}
        className="rounded-full bg-brand px-5 py-2.5 font-medium text-brand-foreground transition hover:bg-brand-strong disabled:cursor-not-allowed disabled:opacity-50"
      >
        {isSubmitting ? 'Zapisywanie…' : 'Zapisz zmiany'}
      </button>
    </form>
  )
}
