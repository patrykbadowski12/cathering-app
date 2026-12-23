import { toApiError } from '@/api/apiError'
import { apiClient, type ApiSchemas } from '@/api/client'

export type ShopDiet = ApiSchemas['DietShopResponse']
export type ShopDietVariant = ApiSchemas['DietVariantShopResponse']

export async function fetchShopDiets(): Promise<ShopDiet[]> {
  const { data, error, response } = await apiClient.GET('/api/v1/shop/diets')
  if (!data) {
    throw toApiError(response, error)
  }
  return data
}

export async function fetchShopDiet(slug: string): Promise<ShopDiet> {
  const { data, error, response } = await apiClient.GET('/api/v1/shop/diets/{slug}', {
    params: { path: { slug } },
  })
  if (!data) {
    throw toApiError(response, error)
  }
  return data
}
