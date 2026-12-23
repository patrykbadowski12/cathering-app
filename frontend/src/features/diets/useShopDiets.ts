import { useQuery } from '@tanstack/react-query'
import { fetchShopDiet, fetchShopDiets } from '@/features/diets/shopDietsApi'

export const shopDietsQueryKey = ['shop-diets']

export function useShopDiets() {
  return useQuery({
    queryKey: shopDietsQueryKey,
    queryFn: fetchShopDiets,
  })
}

export function useShopDiet(slug: string) {
  return useQuery({
    queryKey: [...shopDietsQueryKey, slug],
    queryFn: () => fetchShopDiet(slug),
  })
}
