import { z } from 'zod'
import {
  DIET_DESCRIPTION_MAX_LENGTH,
  DIET_NAME_MAX_LENGTH,
  VARIANT_KCAL_MAX,
} from '@/features/admin-diets/adminDietsApi'
import { parsePriceToGrosze } from '@/features/diets/dietFormat'

const name = z
  .string()
  .trim()
  .min(1, 'Podaj nazwę diety')
  .max(DIET_NAME_MAX_LENGTH, `Nazwa może mieć najwyżej ${DIET_NAME_MAX_LENGTH} znaków`)

const description = z
  .string()
  .trim()
  .min(1, 'Podaj opis diety')
  .max(DIET_DESCRIPTION_MAX_LENGTH, `Opis może mieć najwyżej ${DIET_DESCRIPTION_MAX_LENGTH} znaków`)

const kcal = z
  .string()
  .trim()
  .min(1, 'Podaj kaloryczność')
  .regex(/^\d+$/, 'Kaloryczność musi być liczbą całkowitą')
  .transform(Number)
  .pipe(
    z
      .number()
      .positive('Kaloryczność musi być większa od zera')
      .max(VARIANT_KCAL_MAX, `Kaloryczność może wynosić najwyżej ${VARIANT_KCAL_MAX}`),
  )

export const price = z
  .string()
  .trim()
  .min(1, 'Podaj cenę')
  .transform((value, context) => {
    const grosze = parsePriceToGrosze(value)
    if (grosze === null) {
      context.addIssue({ code: 'custom', message: 'Wpisz kwotę w złotych, np. 59,90' })
      return z.NEVER
    }
    if (grosze <= 0) {
      context.addIssue({ code: 'custom', message: 'Cena musi być większa od zera' })
      return z.NEVER
    }
    return grosze
  })

export const dietDetailsSchema = z.object({ name, description })
export const variantSchema = z.object({ kcal, price })
export const createDietSchema = dietDetailsSchema.extend(variantSchema.shape)
export const priceSchema = z.object({ price })

export type DietDetailsValues = z.infer<typeof dietDetailsSchema>
export type VariantFormInput = z.input<typeof variantSchema>
export type VariantValues = z.output<typeof variantSchema>
export type CreateDietFormInput = z.input<typeof createDietSchema>
export type CreateDietValues = z.output<typeof createDietSchema>
export type PriceFormInput = z.input<typeof priceSchema>
export type PriceValues = z.output<typeof priceSchema>
