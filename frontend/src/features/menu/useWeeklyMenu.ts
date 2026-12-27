import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { fetchMenu, type MenuSelection, type Week } from '@/features/menu/menuApi'

export function useWeeklyMenu(selection: MenuSelection, week: Week) {
  return useQuery({
    queryKey: ['shop-menu', selection.slug, selection.kcal, week.from],
    queryFn: () => fetchMenu(selection, week),
    placeholderData: keepPreviousData,
  })
}
