import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  deleteMenuDay,
  fetchAdminMenu,
  fetchMealSuggestions,
  MEAL_SUGGESTION_MIN_LENGTH,
  saveMenuDay,
  type MealRequest,
} from '@/features/admin-menu/adminMenuApi'
import type { MealType, Week } from '@/features/menu/menuApi'

export const adminMenuQueryKey = (dietId: string) => ['admin-menu', dietId]
export const adminMenuWeekQueryKey = (dietId: string, week: Week) => [
  ...adminMenuQueryKey(dietId),
  week.from,
]

export function useAdminMenu(dietId: string, week: Week) {
  return useQuery({
    queryKey: adminMenuWeekQueryKey(dietId, week),
    queryFn: () => fetchAdminMenu(dietId, week.from, week.to),
  })
}

function useInvalidateMenus(dietId: string) {
  const queryClient = useQueryClient()
  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: adminMenuQueryKey(dietId) }),
      queryClient.invalidateQueries({ queryKey: ['shop-menu'] }),
    ])
}

export function useSaveMenuDay(dietId: string) {
  const invalidate = useInvalidateMenus(dietId)
  return useMutation({
    mutationFn: ({ date, meals }: { date: string; meals: MealRequest[] }) =>
      saveMenuDay(dietId, date, meals),
    onSuccess: invalidate,
  })
}

export function useDeleteMenuDay(dietId: string) {
  const invalidate = useInvalidateMenus(dietId)
  return useMutation({
    mutationFn: (date: string) => deleteMenuDay(dietId, date),
    onSuccess: invalidate,
  })
}

export function useCopyMenuDays(dietId: string) {
  const invalidate = useInvalidateMenus(dietId)
  return useMutation({
    mutationFn: async (copies: { date: string; meals: MealRequest[] }[]) => {
      let copied = 0
      try {
        for (const { date, meals } of copies) {
          await saveMenuDay(dietId, date, meals)
          copied++
        }
      } finally {
        await invalidate()
      }
      return copied
    },
  })
}

export function useMealSuggestions(phrase: string, type: MealType, enabled: boolean) {
  return useQuery({
    queryKey: ['meal-suggestions', phrase.toLowerCase(), type],
    queryFn: () => fetchMealSuggestions(phrase, type),
    enabled: enabled && phrase.length >= MEAL_SUGGESTION_MIN_LENGTH,
    placeholderData: keepPreviousData,
    staleTime: 30_000,
  })
}
