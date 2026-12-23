import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { ApiError } from '@/api/apiError'

export interface ServerErrorTexts {
  messages?: Partial<Record<string, string>>
  fallback: string
}

export function applyServerErrors<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fieldMap: Partial<Record<string, Path<T>>>,
  texts: ServerErrorTexts,
) {
  const fieldErrors = error instanceof ApiError ? error.fieldErrors : []
  let shownFieldError = false
  for (const { field, message } of fieldErrors) {
    const formField = fieldMap[field]
    if (formField) {
      setError(
        formField,
        { type: 'server', message: texts.messages?.[field] ?? message },
        { shouldFocus: !shownFieldError },
      )
      shownFieldError = true
    }
  }
  if (!shownFieldError) {
    setError('root.server' as Path<T>, { type: 'server', message: errorMessage(error, texts) })
  }
}

export function errorMessage(error: unknown, { messages, fallback }: ServerErrorTexts): string {
  if (!(error instanceof ApiError) || error.status >= 500) {
    return fallback
  }
  const known = error.fieldErrors.map(({ field }) => messages?.[field]).find(Boolean)
  return known ?? 'Sprawdź poprawność danych i spróbuj ponownie.'
}
