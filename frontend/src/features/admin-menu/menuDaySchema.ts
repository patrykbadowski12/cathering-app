import { z } from 'zod'
import {
  MEAL_KCAL_MAX,
  MEAL_NAME_MAX_LENGTH,
  type AdminMeal,
  type MealRequest,
} from '@/features/admin-menu/adminMenuApi'
import type { MealType } from '@/features/menu/menuApi'

export const MEAL_TYPES: MealType[] = [
  'BREAKFAST',
  'SECOND_BREAKFAST',
  'LUNCH',
  'AFTERNOON_SNACK',
  'DINNER',
]

const mealSchema = z.object({ name: z.string(), kcal: z.string(), vegetarian: z.boolean() })

export type MealFormValues = z.infer<typeof mealSchema>

function isFilled(meal: MealFormValues): boolean {
  return meal.name.trim() !== '' || meal.kcal.trim() !== ''
}

export function mealKcal(meal: MealFormValues): number | undefined {
  const kcal = meal.kcal.trim()
  if (!/^\d+$/.test(kcal)) {
    return undefined
  }
  const value = Number(kcal)
  return value >= 1 && value <= MEAL_KCAL_MAX ? value : undefined
}

export const menuDaySchema = z
  .object({
    meals: z.object({
      BREAKFAST: mealSchema,
      SECOND_BREAKFAST: mealSchema,
      LUNCH: mealSchema,
      AFTERNOON_SNACK: mealSchema,
      DINNER: mealSchema,
    }),
  })
  .superRefine(({ meals }, context) => {
    const filled = MEAL_TYPES.filter((type) => isFilled(meals[type]))
    if (filled.length === 0) {
      context.addIssue({
        code: 'custom',
        path: ['meals'],
        message: 'Wpisz co najmniej jeden posiłek',
      })
    }
    for (const type of filled) {
      const meal = meals[type]
      const name = meal.name.trim()
      if (name === '') {
        context.addIssue({ code: 'custom', path: ['meals', type, 'name'], message: 'Podaj nazwę' })
      } else if (name.length > MEAL_NAME_MAX_LENGTH) {
        context.addIssue({
          code: 'custom',
          path: ['meals', type, 'name'],
          message: `Nazwa może mieć najwyżej ${MEAL_NAME_MAX_LENGTH} znaków`,
        })
      }
      if (meal.kcal.trim() === '') {
        context.addIssue({ code: 'custom', path: ['meals', type, 'kcal'], message: 'Podaj kcal' })
      } else if (mealKcal(meal) === undefined) {
        context.addIssue({
          code: 'custom',
          path: ['meals', type, 'kcal'],
          message: `Wpisz liczbę od 1 do ${MEAL_KCAL_MAX}`,
        })
      }
    }
  })

export type MenuDayFormValues = z.infer<typeof menuDaySchema>

const emptyMeal: MealFormValues = { name: '', kcal: '', vegetarian: false }

export function toFormValues(meals: AdminMeal[] = []): MenuDayFormValues {
  const byType = new Map(meals.map((meal) => [meal.type, meal]))
  const entries = MEAL_TYPES.map((type) => {
    const meal = byType.get(type)
    return [
      type,
      meal ? { name: meal.name, kcal: String(meal.kcal), vegetarian: meal.vegetarian } : emptyMeal,
    ]
  })
  return { meals: Object.fromEntries(entries) as MenuDayFormValues['meals'] }
}

export function toMealRequests(values: MenuDayFormValues): MealRequest[] {
  return MEAL_TYPES.filter((type) => isFilled(values.meals[type])).map((type) => {
    const meal = values.meals[type]
    return {
      type,
      name: meal.name.trim(),
      kcal: Number(meal.kcal.trim()),
      vegetarian: meal.vegetarian,
    }
  })
}

export function toRequestMeals(meals: AdminMeal[]): MealRequest[] {
  return meals.map(({ type, name, kcal, vegetarian }) => ({ type, name, kcal, vegetarian }))
}
