import { useQuery } from '@tanstack/react-query'
import { fetchDietPlans } from '@/features/diet-plans/dietPlansApi'

export const dietPlansQueryKey = ['diet-plans']

// TODO(T-023): switch the admin panel to /api/v1/admin/diets.
export function useAllDietPlans() {
  return useQuery({
    queryKey: dietPlansQueryKey,
    queryFn: fetchDietPlans,
  })
}
