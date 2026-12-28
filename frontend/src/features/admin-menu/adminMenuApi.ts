import { toApiError } from '@/api/apiError'
import { apiClient, type ApiSchemas } from '@/api/client'
import type { MealType } from '@/features/menu/menuApi'

export type AdminMenuDay = ApiSchemas['MenuDayAdminResponse']
export type AdminMeal = ApiSchemas['MealAdminResponse']
export type MealRequest = ApiSchemas['MealRequest']
export type MealSuggestion = ApiSchemas['MealSuggestionResponse']

export const MEAL_NAME_MAX_LENGTH = 200
export const MEAL_KCAL_MAX = 9999
export const MEAL_SUGGESTION_MIN_LENGTH = 2

export async function fetchAdminMenu(
  dietId: string,
  from: string,
  to: string,
): Promise<AdminMenuDay[]> {
  const { data, error, response } = await apiClient.GET('/api/v1/admin/diets/{dietId}/menu', {
    params: { path: { dietId }, query: { from, to } },
  })
  if (!data) {
    throw toApiError(response, error)
  }
  return data
}

export async function saveMenuDay(
  dietId: string,
  date: string,
  meals: MealRequest[],
): Promise<AdminMenuDay> {
  const { data, error, response } = await apiClient.PUT(
    '/api/v1/admin/diets/{dietId}/menu/{date}',
    { params: { path: { dietId, date } }, body: { meals } },
  )
  if (!data) {
    throw toApiError(response, error)
  }
  return data
}

export async function deleteMenuDay(dietId: string, date: string): Promise<void> {
  const { error, response } = await apiClient.DELETE('/api/v1/admin/diets/{dietId}/menu/{date}', {
    params: { path: { dietId, date } },
  })
  if (!response.ok) {
    throw toApiError(response, error)
  }
}

export async function fetchMealSuggestions(q: string, type: MealType): Promise<MealSuggestion[]> {
  const { data, error, response } = await apiClient.GET('/api/v1/admin/menu/meal-suggestions', {
    params: { query: { q, type } },
  })
  if (!data) {
    throw toApiError(response, error)
  }
  return data
}
