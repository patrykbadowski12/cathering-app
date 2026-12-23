import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  addVariant,
  changeVariantPrice,
  createDiet,
  fetchAdminDiet,
  fetchAdminDiets,
  setDietActive,
  setVariantActive,
  updateDiet,
  type AddVariantRequest,
  type AdminDiet,
  type UpdateDietRequest,
} from '@/features/admin-diets/adminDietsApi'
import { shopDietsQueryKey } from '@/features/diets/useShopDiets'

export const adminDietsQueryKey = ['admin-diets']
const adminDietQueryKey = (dietId: string) => [...adminDietsQueryKey, dietId]

export function useAdminDiets() {
  return useQuery({ queryKey: adminDietsQueryKey, queryFn: fetchAdminDiets })
}

export function useAdminDiet(dietId: string) {
  return useQuery({ queryKey: adminDietQueryKey(dietId), queryFn: () => fetchAdminDiet(dietId) })
}

function useDietMutation<TVariables>(mutationFn: (variables: TVariables) => Promise<AdminDiet>) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn,
    onSuccess: async (diet) => {
      queryClient.setQueryData(adminDietQueryKey(diet.id), diet)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: adminDietsQueryKey, exact: true }),
        queryClient.invalidateQueries({ queryKey: shopDietsQueryKey }),
      ])
    },
  })
}

export function useCreateDiet() {
  return useDietMutation(createDiet)
}

export function useUpdateDiet(dietId: string) {
  return useDietMutation((body: UpdateDietRequest) => updateDiet(dietId, body))
}

export function useSetDietActive(dietId: string) {
  return useDietMutation((active: boolean) => setDietActive(dietId, active))
}

export function useAddVariant(dietId: string) {
  return useDietMutation((body: AddVariantRequest) => addVariant(dietId, body))
}

export function useChangeVariantPrice(dietId: string) {
  return useDietMutation(({ variantId, price }: { variantId: string; price: number }) =>
    changeVariantPrice(dietId, variantId, price),
  )
}

export function useSetVariantActive(dietId: string) {
  return useDietMutation(({ variantId, active }: { variantId: string; active: boolean }) =>
    setVariantActive(dietId, variantId, active),
  )
}
