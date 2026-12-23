import { useId } from 'react'
import type { UseFormRegisterReturn } from 'react-hook-form'

const controlClassName =
  'mt-1.5 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 shadow-sm transition outline-none focus:border-brand focus:ring-2 focus:ring-brand-muted aria-invalid:border-red-400 aria-invalid:focus:ring-red-200'

interface FormFieldProps {
  label: string
  registration: UseFormRegisterReturn
  error?: string
  multiline?: boolean
  inputMode?: 'text' | 'numeric' | 'decimal'
  placeholder?: string
  suffix?: string
  className?: string
}

export function FormField({
  label,
  registration,
  error,
  multiline = false,
  inputMode = 'text',
  placeholder,
  suffix,
  className,
}: FormFieldProps) {
  const id = useId()
  const errorId = `${id}-error`
  const controlProps = {
    id,
    placeholder,
    'aria-invalid': error ? true : undefined,
    'aria-describedby': error ? errorId : undefined,
    ...registration,
  }

  return (
    <div className={className}>
      <label htmlFor={id} className="text-sm font-medium text-slate-700">
        {label}
      </label>
      {multiline ? (
        <textarea rows={4} className={controlClassName} {...controlProps} />
      ) : (
        <div className="relative">
          <input
            type="text"
            autoComplete="off"
            inputMode={inputMode}
            className={`${controlClassName} ${suffix ? 'pr-12' : ''}`}
            {...controlProps}
          />
          {suffix && (
            <span
              aria-hidden
              className="pointer-events-none absolute inset-y-0 right-3 mt-1.5 flex items-center text-sm text-slate-500"
            >
              {suffix}
            </span>
          )}
        </div>
      )}
      {error && (
        <p id={errorId} className="mt-1.5 text-sm text-red-700">
          {error}
        </p>
      )}
    </div>
  )
}
