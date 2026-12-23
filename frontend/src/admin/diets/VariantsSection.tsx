import { zodResolver } from '@hookform/resolvers/zod'
import { Plus } from 'lucide-react'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { ConfirmAction } from '@/admin/diets/ConfirmAction'
import { StateBadge } from '@/admin/diets/StateBadge'
import type { AdminDiet, AdminDietVariant } from '@/features/admin-diets/adminDietsApi'
import { dietMessages } from '@/features/admin-diets/dietMessages'
import {
  priceSchema,
  variantSchema,
  type PriceFormInput,
  type PriceValues,
  type VariantFormInput,
  type VariantValues,
} from '@/features/admin-diets/dietSchemas'
import {
  useAddVariant,
  useChangeVariantPrice,
  useSetVariantActive,
} from '@/features/admin-diets/useAdminDiets'
import { formatPriceInput } from '@/features/diets/dietFormat'
import { ErrorAlert, SuccessStatus } from '@/features/forms/FormAlert'
import { FormField } from '@/features/forms/FormField'
import { applyServerErrors, errorMessage } from '@/features/forms/serverErrors'

export function VariantsSection({ diet }: { diet: AdminDiet }) {
  return (
    <section
      aria-labelledby="variants-heading"
      className="rounded-2xl bg-white p-6 ring-1 ring-slate-200"
    >
      <h2 id="variants-heading" className="text-lg font-semibold">
        Warianty
      </h2>
      <p className="mt-1 text-sm text-slate-500">
        Każdy wariant to kaloryczność z ceną brutto za dzień. W sklepie widać tylko aktywne.
      </p>
      <ul aria-label="Warianty diety" className="mt-4 divide-y divide-slate-100">
        {diet.variants.map((variant) => (
          <VariantRow key={variant.id} dietId={diet.id} variant={variant} />
        ))}
      </ul>
      <AddVariantForm dietId={diet.id} />
    </section>
  )
}

function VariantRow({ dietId, variant }: { dietId: string; variant: AdminDietVariant }) {
  const changePrice = useChangeVariantPrice(dietId)
  const setActive = useSetVariantActive(dietId)
  const active = variant.state === 'ACTIVE'
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<PriceFormInput, unknown, PriceValues>({
    resolver: zodResolver(priceSchema),
    defaultValues: { price: formatPriceInput(variant.price) },
  })

  async function onSubmit({ price }: PriceValues) {
    try {
      const diet = await changePrice.mutateAsync({ variantId: variant.id, price })
      const saved = diet.variants.find((candidate) => candidate.id === variant.id)
      reset({ price: formatPriceInput(saved?.price ?? price) })
    } catch (error) {
      applyServerErrors(
        error,
        setError,
        { price: 'price' },
        { fallback: 'Nie udało się zmienić ceny. Spróbuj ponownie.' },
      )
    }
  }

  return (
    <li aria-label={`${variant.kcal} kcal`} className="py-4">
      <div className="flex flex-wrap items-start gap-4">
        <div className="w-28 pt-8">
          <p className={`font-semibold ${active ? 'text-slate-900' : 'text-slate-400'}`}>
            {variant.kcal} kcal
          </p>
          <div className="mt-1">
            <StateBadge state={variant.state} variant />
          </div>
        </div>
        <form
          noValidate
          aria-label={`Cena wariantu ${variant.kcal} kcal`}
          onSubmit={handleSubmit(onSubmit)}
          className="flex flex-1 flex-wrap items-start gap-2"
        >
          <FormField
            label="Cena za dzień"
            inputMode="decimal"
            suffix="zł"
            className="w-40"
            registration={register('price')}
            error={errors.price?.message ?? errors.root?.server?.message}
          />
          {isDirty && (
            <button
              type="submit"
              disabled={isSubmitting}
              className="mt-7 rounded-full bg-brand px-3 py-2 text-sm font-medium text-brand-foreground transition hover:bg-brand-strong disabled:cursor-wait disabled:opacity-60"
            >
              {isSubmitting ? 'Zapisywanie…' : 'Zapisz cenę'}
            </button>
          )}
        </form>
        <div className="pt-7">
          <ConfirmAction
            label={active ? 'Wyłącz' : 'Włącz'}
            question={active ? 'Wyłączyć ten wariant?' : 'Włączyć ten wariant?'}
            confirmLabel={active ? 'Tak, wyłącz' : 'Tak, włącz'}
            destructive={active}
            pending={setActive.isPending}
            onConfirm={() => setActive.mutate({ variantId: variant.id, active: !active })}
          />
        </div>
      </div>
      {setActive.isError && (
        <div className="mt-3">
          <ErrorAlert>
            {errorMessage(setActive.error, {
              messages: { dietVariants: dietMessages.lastActiveVariant },
              fallback: 'Nie udało się zmienić wariantu. Spróbuj ponownie.',
            })}
          </ErrorAlert>
        </div>
      )}
    </li>
  )
}

function AddVariantForm({ dietId }: { dietId: string }) {
  const addVariant = useAddVariant(dietId)
  const [addedKcal, setAddedKcal] = useState<number | null>(null)
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<VariantFormInput, unknown, VariantValues>({
    resolver: zodResolver(variantSchema),
    defaultValues: { kcal: '', price: '' },
  })

  async function onSubmit(values: VariantValues) {
    setAddedKcal(null)
    try {
      await addVariant.mutateAsync(values)
      reset()
      setAddedKcal(values.kcal)
    } catch (error) {
      applyServerErrors(
        error,
        setError,
        { kcal: 'kcal', price: 'price' },
        {
          messages: { kcal: dietMessages.kcalTaken },
          fallback: 'Nie udało się dodać wariantu. Spróbuj ponownie.',
        },
      )
    }
  }

  return (
    <form
      noValidate
      aria-label="Nowy wariant"
      onSubmit={handleSubmit(onSubmit)}
      className="mt-4 space-y-4 rounded-xl bg-slate-50 p-4"
    >
      <h3 className="text-sm font-semibold text-slate-900">Dodaj wariant</h3>
      <div className="flex flex-wrap items-start gap-3">
        <FormField
          label="Kaloryczność"
          inputMode="numeric"
          placeholder="np. 2000"
          suffix="kcal"
          className="w-40"
          registration={register('kcal')}
          error={errors.kcal?.message}
        />
        <FormField
          label="Cena za dzień"
          inputMode="decimal"
          placeholder="np. 69,90"
          suffix="zł"
          className="w-40"
          registration={register('price')}
          error={errors.price?.message}
        />
        <button
          type="submit"
          disabled={isSubmitting}
          className="mt-7 inline-flex items-center gap-2 rounded-full bg-brand px-4 py-2 text-sm font-medium text-brand-foreground transition hover:bg-brand-strong disabled:cursor-wait disabled:opacity-60"
        >
          <Plus aria-hidden className="size-4" />
          {isSubmitting ? 'Dodawanie…' : 'Dodaj wariant'}
        </button>
      </div>
      {errors.root?.server && <ErrorAlert>{errors.root.server.message}</ErrorAlert>}
      {addedKcal !== null && <SuccessStatus>Dodano wariant {addedKcal} kcal.</SuccessStatus>}
    </form>
  )
}
