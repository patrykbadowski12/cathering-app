import { ArrowLeft, CalendarDays, CircleAlert, Flame, MessageCircle } from 'lucide-react'
import { useEffect } from 'react'
import { Link, useParams, useSearchParams } from 'react-router'
import { ApiError } from '@/api/apiError'
import { formatPrice } from '@/features/diets/dietFormat'
import { rememberDietSelection, rememberedKcal } from '@/features/diets/dietSelection'
import type { ShopDiet, ShopDietVariant } from '@/features/diets/shopDietsApi'
import { useShopDiet } from '@/features/diets/useShopDiets'
import { KCAL_SEARCH_PARAM, menuLinkFor } from '@/features/menu/menuLink'

export function DietDetailsPage() {
  const { slug = '' } = useParams()
  const { data: diet, isPending, error, refetch } = useShopDiet(slug)

  if (isPending) {
    return (
      <div aria-busy="true" aria-label="Ładowanie diety" className="mx-auto max-w-4xl px-6 py-16">
        <div className="h-10 w-1/2 animate-pulse rounded-lg bg-slate-100" />
        <div className="mt-6 h-64 animate-pulse rounded-2xl bg-slate-100" />
      </div>
    )
  }

  if (error instanceof ApiError && error.status === 404) {
    return <DietNotFound />
  }

  if (error) {
    return (
      <div className="mx-auto max-w-4xl px-6 py-16">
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
      </div>
    )
  }

  return <DietDetails diet={diet} />
}

function DietNotFound() {
  return (
    <div className="mx-auto max-w-4xl px-6 py-24 text-center">
      <h1 className="text-3xl font-bold">Nie znaleziono diety</h1>
      <p className="mt-3 text-slate-600">Ta dieta nie istnieje albo nie jest już w ofercie.</p>
      <Link to="/#diety" className="mt-6 inline-block text-brand hover:underline">
        Zobacz wszystkie diety
      </Link>
    </div>
  )
}

function selectedVariantOf(diet: ShopDiet, kcalParam: string | null): ShopDietVariant | undefined {
  const byKcal = (kcal: string | number | null | undefined) =>
    diet.variants.find((variant) => String(variant.kcal) === String(kcal))
  return byKcal(kcalParam) ?? byKcal(rememberedKcal(diet.slug)) ?? diet.variants[0]
}

function DietDetails({ diet }: { diet: ShopDiet }) {
  const [searchParams, setSearchParams] = useSearchParams()
  const selectedVariant = selectedVariantOf(diet, searchParams.get(KCAL_SEARCH_PARAM))
  const selectedKcal = selectedVariant?.kcal

  useEffect(() => {
    rememberDietSelection({ slug: diet.slug, kcal: selectedKcal })
  }, [diet.slug, selectedKcal])

  function selectVariant(variant: ShopDietVariant) {
    setSearchParams(
      (params) => {
        params.set(KCAL_SEARCH_PARAM, String(variant.kcal))
        return params
      },
      { replace: true, preventScrollReset: true },
    )
  }

  return (
    <div className="mx-auto max-w-4xl px-6 py-12">
      <Link
        to="/#diety"
        className="inline-flex items-center gap-1 text-sm font-medium text-slate-500 hover:text-brand"
      >
        <ArrowLeft aria-hidden className="size-4" />
        Wszystkie diety
      </Link>
      <h1 className="mt-4 text-4xl font-semibold tracking-tight">{diet.name}</h1>
      <p className="mt-4 max-w-2xl text-lg whitespace-pre-line text-slate-600">
        {diet.description}
      </p>

      <section
        aria-labelledby="variant-heading"
        className="mt-10 rounded-2xl bg-white p-6 ring-1 ring-slate-200"
      >
        <h2 id="variant-heading" className="text-lg font-semibold">
          Wybierz kaloryczność
        </h2>
        <fieldset className="mt-4">
          <legend className="sr-only">Kaloryczność</legend>
          <div className="flex flex-wrap gap-2">
            {diet.variants.map((variant) => (
              <label key={variant.id} className="cursor-pointer">
                <input
                  type="radio"
                  name="kcal"
                  value={variant.kcal}
                  checked={variant.id === selectedVariant?.id}
                  onChange={() => selectVariant(variant)}
                  className="peer sr-only"
                />
                <span className="inline-flex items-center gap-1.5 rounded-full px-4 py-2 text-sm font-medium text-slate-700 ring-1 ring-slate-300 transition peer-checked:bg-brand peer-checked:text-brand-foreground peer-checked:ring-brand peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-brand hover:ring-brand">
                  <Flame aria-hidden className="size-4" />
                  {variant.kcal} kcal
                </span>
              </label>
            ))}
          </div>
        </fieldset>

        {selectedVariant && (
          <div className="mt-8 flex flex-wrap items-end justify-between gap-6 border-t border-slate-100 pt-6">
            <p className="text-slate-600">
              <span className="block text-sm">Cena za dzień</span>
              <span
                aria-live="polite"
                data-testid="variant-price"
                className="text-3xl font-semibold text-slate-900"
              >
                {formatPrice(selectedVariant.price)}
              </span>
            </p>
            <div className="flex flex-col gap-2 sm:flex-row">
              <Link
                to={menuLinkFor(diet.slug, selectedVariant.kcal)}
                className="inline-flex items-center justify-center gap-2 rounded-full px-5 py-2.5 font-medium text-brand-strong ring-1 ring-brand-muted transition hover:bg-brand-soft"
              >
                <CalendarDays aria-hidden className="size-4" />
                Zobacz jadłospis
              </Link>
              <button
                type="button"
                disabled
                title="Zapytania o dietę będą dostępne wkrótce"
                className="inline-flex items-center justify-center gap-2 rounded-full bg-brand px-5 py-2.5 font-medium text-brand-foreground transition disabled:cursor-not-allowed disabled:opacity-50"
              >
                <MessageCircle aria-hidden className="size-4" />
                Zapytaj o dietę
              </button>
            </div>
          </div>
        )}
      </section>
    </div>
  )
}
