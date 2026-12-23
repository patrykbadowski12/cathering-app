import { ArrowRight, CalendarDays, Flame } from 'lucide-react'
import { Link } from 'react-router'
import { formatKcalRange, formatPrice } from '@/features/diets/dietFormat'
import type { ShopDiet } from '@/features/diets/shopDietsApi'
import { menuLinkFor } from '@/features/menu/menuLink'

const accents = [
  'from-emerald-400 to-teal-500',
  'from-amber-300 to-orange-400',
  'from-sky-400 to-indigo-400',
  'from-rose-300 to-pink-400',
  'from-lime-300 to-green-500',
]

interface DietCardProps {
  diet: ShopDiet
  index: number
}

export function DietCard({ diet, index }: DietCardProps) {
  const accent = accents[index % accents.length]

  return (
    <article className="group flex h-full flex-col overflow-hidden rounded-2xl bg-white ring-1 ring-slate-200 transition hover:-translate-y-1 hover:shadow-lg motion-reduce:hover:translate-y-0">
      <div aria-hidden className={`h-2 bg-gradient-to-r ${accent}`} />
      <div className="flex flex-1 flex-col p-6">
        <h3 className="text-xl font-semibold">{diet.name}</h3>
        <p className="mt-2 line-clamp-3 text-slate-600">{diet.description}</p>
        <p className="mt-4 inline-flex items-center gap-2 text-sm text-slate-600">
          <Flame aria-hidden className="size-4 text-orange-500" />
          {formatKcalRange(diet.variants)}
        </p>
        <p className="mt-4 text-slate-600">
          od{' '}
          <span className="text-2xl font-semibold text-slate-900">
            {formatPrice(diet.priceFrom)}
          </span>
          /dzień
        </p>
        <div className="mt-auto flex flex-col gap-2 pt-6">
          <Link
            to={`/diety/${diet.slug}`}
            className="inline-flex items-center justify-center gap-2 rounded-full bg-brand px-4 py-2.5 font-medium text-brand-foreground transition hover:bg-brand-strong"
          >
            Szczegóły diety
            <ArrowRight aria-hidden className="size-4" />
          </Link>
          <Link
            to={menuLinkFor(diet.slug)}
            preventScrollReset
            className="inline-flex items-center justify-center gap-2 rounded-full px-4 py-2.5 font-medium text-brand-strong ring-1 ring-brand-muted transition hover:bg-brand-soft"
          >
            <CalendarDays aria-hidden className="size-4" />
            Zobacz jadłospis
          </Link>
        </div>
      </div>
    </article>
  )
}
