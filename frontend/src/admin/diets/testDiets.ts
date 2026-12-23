import { http, HttpResponse } from 'msw'
import type { AdminDiet } from '@/features/admin-diets/adminDietsApi'

export function problem(status: number, errors: { field: string; message: string }[] = []) {
  return HttpResponse.json(
    { status, title: 'Error', errors },
    { status, headers: { 'Content-Type': 'application/problem+json' } },
  )
}

export function ketoDiet(overrides: Partial<AdminDiet> = {}): AdminDiet {
  return {
    id: 'keto-id',
    name: 'Keto',
    slug: 'keto',
    description: 'Low carb',
    state: 'ACTIVE',
    variants: [
      { id: 'v1500', kcal: 1500, price: 5990, state: 'ACTIVE' },
      { id: 'v2000', kcal: 2000, price: 6990, state: 'ACTIVE' },
    ],
    ...overrides,
  }
}

export const dietUrl = '/api/v1/admin/diets/:dietId'

export function serveDiet(diet: AdminDiet) {
  return http.get(dietUrl, ({ params }) =>
    params.dietId === diet.id ? HttpResponse.json(diet) : problem(404),
  )
}
