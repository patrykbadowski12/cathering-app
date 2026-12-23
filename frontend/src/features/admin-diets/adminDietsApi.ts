import { toApiError } from '@/api/apiError'
import { apiClient, type ApiSchemas } from '@/api/client'

export type AdminDiet = ApiSchemas['DietAdminResponse']
export type AdminDietVariant = ApiSchemas['DietVariantAdminResponse']
export type DietState = AdminDiet['state']
export type CreateDietRequest = ApiSchemas['CreateDietRequest']
export type UpdateDietRequest = ApiSchemas['UpdateDietRequest']
export type AddVariantRequest = ApiSchemas['DietVariantRequest']

export const DIET_NAME_MAX_LENGTH = 200
export const DIET_DESCRIPTION_MAX_LENGTH = 2000
export const VARIANT_KCAL_MAX = 9999

function unwrap<T>({
  data,
  error,
  response,
}: {
  data?: T
  error?: unknown
  response: Response
}): T {
  if (data === undefined) {
    throw toApiError(response, error)
  }
  return data
}

const dietPath = (dietId: string) => ({ params: { path: { dietId } } })
const variantPath = (dietId: string, variantId: string) => ({
  params: { path: { dietId, variantId } },
})

export async function fetchAdminDiets(): Promise<AdminDiet[]> {
  return unwrap(await apiClient.GET('/api/v1/admin/diets'))
}

export async function fetchAdminDiet(dietId: string): Promise<AdminDiet> {
  return unwrap(await apiClient.GET('/api/v1/admin/diets/{dietId}', dietPath(dietId)))
}

export async function createDiet(body: CreateDietRequest): Promise<AdminDiet> {
  return unwrap(await apiClient.POST('/api/v1/admin/diets', { body }))
}

export async function updateDiet(dietId: string, body: UpdateDietRequest): Promise<AdminDiet> {
  return unwrap(await apiClient.PUT('/api/v1/admin/diets/{dietId}', { ...dietPath(dietId), body }))
}

export async function setDietActive(dietId: string, active: boolean): Promise<AdminDiet> {
  return unwrap(
    active
      ? await apiClient.POST('/api/v1/admin/diets/{dietId}/activate', dietPath(dietId))
      : await apiClient.POST('/api/v1/admin/diets/{dietId}/deactivate', dietPath(dietId)),
  )
}

export async function addVariant(dietId: string, body: AddVariantRequest): Promise<AdminDiet> {
  return unwrap(
    await apiClient.POST('/api/v1/admin/diets/{dietId}/variants', { ...dietPath(dietId), body }),
  )
}

export async function changeVariantPrice(
  dietId: string,
  variantId: string,
  price: number,
): Promise<AdminDiet> {
  return unwrap(
    await apiClient.PATCH('/api/v1/admin/diets/{dietId}/variants/{variantId}', {
      ...variantPath(dietId, variantId),
      body: { price },
    }),
  )
}

export async function setVariantActive(
  dietId: string,
  variantId: string,
  active: boolean,
): Promise<AdminDiet> {
  const path = variantPath(dietId, variantId)
  return unwrap(
    active
      ? await apiClient.POST('/api/v1/admin/diets/{dietId}/variants/{variantId}/activate', path)
      : await apiClient.POST('/api/v1/admin/diets/{dietId}/variants/{variantId}/deactivate', path),
  )
}
