import { zodResolver } from '@hookform/resolvers/zod'
import { ArrowLeft, Plus } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router'
import { dietMessages } from '@/features/admin-diets/dietMessages'
import {
  createDietSchema,
  type CreateDietFormInput,
  type CreateDietValues,
} from '@/features/admin-diets/dietSchemas'
import { useCreateDiet } from '@/features/admin-diets/useAdminDiets'
import { ErrorAlert } from '@/features/forms/FormAlert'
import { FormField } from '@/features/forms/FormField'
import { applyServerErrors } from '@/features/forms/serverErrors'

export function NewDietPage() {
  const navigate = useNavigate()
  const createDiet = useCreateDiet()
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<CreateDietFormInput, unknown, CreateDietValues>({
    resolver: zodResolver(createDietSchema),
    defaultValues: { name: '', description: '', kcal: '', price: '' },
  })

  async function onSubmit({ name, description, kcal, price }: CreateDietValues) {
    try {
      const created = await createDiet.mutateAsync({ name, description, variant: { kcal, price } })
      await navigate(`/admin/diety/${created.id}`, { state: { created: true } })
    } catch (error) {
      applyServerErrors(
        error,
        setError,
        {
          name: 'name',
          description: 'description',
          kcal: 'kcal',
          price: 'price',
          'variant.kcal': 'kcal',
          'variant.price': 'price',
        },
        {
          messages: { name: dietMessages.slugTaken },
          fallback: 'Nie udało się zapisać diety. Spróbuj ponownie.',
        },
      )
    }
  }

  return (
    <>
      <Link
        to="/admin/diety"
        className="inline-flex items-center gap-1 text-sm font-medium text-slate-500 hover:text-brand"
      >
        <ArrowLeft aria-hidden className="size-4" />
        Wszystkie diety
      </Link>
      <h1 className="mt-3 text-2xl font-semibold tracking-tight">Nowa dieta</h1>
      <p className="mt-1 text-slate-600">
        Zacznij od pierwszego wariantu. Kolejne kaloryczności dodasz po zapisaniu diety.
      </p>

      <form
        noValidate
        aria-label="Nowa dieta"
        onSubmit={handleSubmit(onSubmit)}
        className="mt-6 max-w-2xl space-y-5 rounded-2xl bg-white p-6 ring-1 ring-slate-200"
      >
        <FormField
          label="Nazwa"
          placeholder="np. Keto"
          registration={register('name')}
          error={errors.name?.message}
        />
        <FormField
          label="Opis"
          multiline
          placeholder="Dla kogo jest ta dieta i czym się wyróżnia"
          registration={register('description')}
          error={errors.description?.message}
        />
        <fieldset>
          <legend className="text-sm font-semibold text-slate-900">Pierwszy wariant</legend>
          <div className="mt-3 grid gap-4 sm:grid-cols-2">
            <FormField
              label="Kaloryczność"
              inputMode="numeric"
              placeholder="np. 1500"
              suffix="kcal"
              registration={register('kcal')}
              error={errors.kcal?.message}
            />
            <FormField
              label="Cena za dzień"
              inputMode="decimal"
              placeholder="np. 59,90"
              suffix="zł"
              registration={register('price')}
              error={errors.price?.message}
            />
          </div>
        </fieldset>

        {errors.root?.server && <ErrorAlert>{errors.root.server.message}</ErrorAlert>}

        <button
          type="submit"
          disabled={isSubmitting}
          className="inline-flex items-center justify-center gap-2 rounded-full bg-brand px-5 py-2.5 font-medium text-brand-foreground transition hover:bg-brand-strong disabled:cursor-wait disabled:opacity-60"
        >
          <Plus aria-hidden className="size-4" />
          {isSubmitting ? 'Zapisywanie…' : 'Utwórz dietę'}
        </button>
      </form>
    </>
  )
}
