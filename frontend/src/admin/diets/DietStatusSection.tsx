import { ConfirmAction } from '@/admin/diets/ConfirmAction'
import type { AdminDiet } from '@/features/admin-diets/adminDietsApi'
import { dietMessages } from '@/features/admin-diets/dietMessages'
import { useSetDietActive } from '@/features/admin-diets/useAdminDiets'
import { ErrorAlert } from '@/features/forms/FormAlert'
import { errorMessage } from '@/features/forms/serverErrors'

export function DietStatusSection({ diet }: { diet: AdminDiet }) {
  const setActive = useSetDietActive(diet.id)
  const active = diet.state === 'ACTIVE'

  return (
    <section
      aria-labelledby="diet-status-heading"
      className="space-y-4 rounded-2xl bg-white p-6 ring-1 ring-slate-200"
    >
      <h2 id="diet-status-heading" className="text-lg font-semibold">
        Widoczność w sklepie
      </h2>
      <p className="text-sm text-slate-600">
        {active
          ? 'Dieta jest widoczna w sklepie razem z aktywnymi wariantami.'
          : 'Dieta jest wyłączona: klienci jej nie widzą, a jej strona w sklepie pokazuje „nie znaleziono”.'}
      </p>
      <ConfirmAction
        label={active ? 'Wyłącz dietę' : 'Włącz dietę'}
        question={active ? 'Ukryć dietę w sklepie?' : 'Pokazać dietę w sklepie?'}
        confirmLabel={active ? 'Tak, wyłącz' : 'Tak, włącz'}
        destructive={active}
        pending={setActive.isPending}
        onConfirm={() => setActive.mutate(!active)}
      />
      {setActive.isError && (
        <ErrorAlert>
          {errorMessage(setActive.error, {
            messages: { dietVariants: dietMessages.noActiveVariant },
            fallback: 'Nie udało się zmienić widoczności diety. Spróbuj ponownie.',
          })}
        </ErrorAlert>
      )}
    </section>
  )
}
