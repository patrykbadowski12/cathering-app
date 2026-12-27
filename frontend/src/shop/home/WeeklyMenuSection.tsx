import { useEffect, useRef } from 'react'
import { useLocation, useSearchParams } from 'react-router'
import {
  rememberDietSelection,
  rememberedDietSlug,
  rememberedKcal,
} from '@/features/diets/dietSelection'
import type { ShopDiet } from '@/features/diets/shopDietsApi'
import { useShopDiets } from '@/features/diets/useShopDiets'
import type { MenuSelection } from '@/features/menu/menuApi'
import { DIET_SEARCH_PARAM, KCAL_SEARCH_PARAM, MENU_SECTION_ID } from '@/features/menu/menuLink'
import { WeeklyMenu } from '@/features/menu/WeeklyMenu'

function toMenuSelection(
  diet: ShopDiet | undefined,
  kcalParam: string | null,
): MenuSelection | undefined {
  if (!diet) {
    return undefined
  }
  const variant =
    diet.variants.find((candidate) => String(candidate.kcal) === kcalParam) ?? diet.variants[0]
  return variant && { slug: diet.slug, kcal: variant.kcal }
}

export function WeeklyMenuSection() {
  const { data: diets, isPending: dietsPending } = useShopDiets()
  const [searchParams, setSearchParams] = useSearchParams()
  const location = useLocation()
  const sectionRef = useRef<HTMLElement>(null)

  const selectedSlug = searchParams.get(DIET_SEARCH_PARAM) ?? rememberedDietSlug()
  const selectedDiet = diets?.find((diet) => diet.slug === selectedSlug) ?? diets?.[0]
  const savedKcal = selectedDiet && rememberedKcal(selectedDiet.slug)
  const menuSelection = toMenuSelection(
    selectedDiet,
    searchParams.get(KCAL_SEARCH_PARAM) ?? (savedKcal === undefined ? null : String(savedKcal)),
  )

  useEffect(() => {
    if (!dietsPending && location.hash === `#${MENU_SECTION_ID}`) {
      sectionRef.current?.scrollIntoView()
    }
  }, [location.key, location.hash, dietsPending])

  function selectDiet(slug: string) {
    rememberDietSelection({ slug })
    setSearchParams(
      (params) => {
        params.set(DIET_SEARCH_PARAM, slug)
        params.delete(KCAL_SEARCH_PARAM)
        return params
      },
      { replace: true, preventScrollReset: true },
    )
  }

  return (
    <section ref={sectionRef} id={MENU_SECTION_ID} className="border-t border-slate-200">
      <div className="mx-auto max-w-6xl px-6 py-16">
        <div className="max-w-2xl">
          <h2 className="text-3xl font-semibold tracking-tight">Jadłospis na ten tydzień</h2>
          <p className="mt-3 text-slate-600">
            Wybierz dietę i sprawdź, co gotujemy w kolejne dni. Menu zmienia się co tydzień, żeby
            nigdy się nie znudziło.
          </p>
        </div>
        {diets && diets.length > 0 && (
          <div role="group" aria-label="Wybór diety" className="mt-8 flex flex-wrap gap-2">
            {diets.map((diet) => {
              const selected = diet.slug === selectedDiet?.slug
              return (
                <button
                  key={diet.slug}
                  type="button"
                  aria-pressed={selected}
                  onClick={() => selectDiet(diet.slug)}
                  className={`rounded-full px-4 py-2 text-sm font-medium transition ${
                    selected
                      ? 'bg-brand text-brand-foreground shadow-sm'
                      : 'bg-white text-slate-700 ring-1 ring-slate-300 hover:ring-brand'
                  }`}
                >
                  {diet.name}
                  {selected && menuSelection && (
                    <span className="ml-1.5 opacity-80">{menuSelection.kcal} kcal</span>
                  )}
                </button>
              )
            })}
          </div>
        )}
        <div className="mt-6">
          {menuSelection ? (
            <WeeklyMenu selection={menuSelection} />
          ) : dietsPending ? (
            <div aria-busy="true" className="h-96 animate-pulse rounded-2xl bg-slate-100" />
          ) : (
            <p className="rounded-2xl bg-white p-6 text-slate-600 ring-1 ring-slate-200">
              Jadłospis pojawi się wkrótce.
            </p>
          )}
        </div>
      </div>
    </section>
  )
}
