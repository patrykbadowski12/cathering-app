import { Leaf } from 'lucide-react'
import { useId, useState, type KeyboardEvent } from 'react'
import type { UseFormRegisterReturn } from 'react-hook-form'
import type { MealSuggestion } from '@/features/admin-menu/adminMenuApi'
import { useMealSuggestions } from '@/features/admin-menu/useAdminMenu'
import { controlClassName } from '@/features/forms/fieldStyles'
import { useDebouncedValue } from '@/features/hooks/useDebouncedValue'
import type { MealType } from '@/features/menu/menuApi'

const SUGGESTION_DELAY_MS = 300

interface MealNameFieldProps {
  label: string
  mealType: MealType
  value: string
  registration: UseFormRegisterReturn
  error?: string
  onPick: (suggestion: MealSuggestion) => void
}

export function MealNameField({
  label,
  mealType,
  value,
  registration,
  error,
  onPick,
}: MealNameFieldProps) {
  const id = useId()
  const listId = `${id}-suggestions`
  const errorId = `${id}-error`
  const [open, setOpen] = useState(false)
  const [activeIndex, setActiveIndex] = useState(-1)
  const phrase = useDebouncedValue(value.trim(), SUGGESTION_DELAY_MS)
  const { data: suggestions = [], isError } = useMealSuggestions(phrase, mealType, open)
  const visible = open && !isError && suggestions.length > 0
  const active = visible && activeIndex < suggestions.length ? activeIndex : -1

  function pick(suggestion: MealSuggestion) {
    onPick(suggestion)
    setOpen(false)
    setActiveIndex(-1)
  }

  function handleKeyDown(event: KeyboardEvent<HTMLInputElement>) {
    if (!visible) {
      return
    }
    const keyActions: Record<string, () => void> = {
      ArrowDown: () => setActiveIndex((active + 1) % suggestions.length),
      ArrowUp: () => setActiveIndex((active <= 0 ? suggestions.length : active) - 1),
      Escape: () => setOpen(false),
      Enter: () => {
        const suggestion = suggestions[active]
        if (suggestion) {
          pick(suggestion)
        }
      },
    }
    const action = keyActions[event.key]
    if (action && (event.key !== 'Enter' || active >= 0)) {
      event.preventDefault()
      action()
    }
  }

  return (
    <div className="relative">
      <label htmlFor={id} className="text-sm font-medium text-slate-700">
        {label}
      </label>
      <input
        id={id}
        type="text"
        autoComplete="off"
        role="combobox"
        aria-autocomplete="list"
        aria-expanded={visible}
        aria-controls={listId}
        aria-activedescendant={active >= 0 ? `${listId}-${active}` : undefined}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        className={controlClassName}
        {...registration}
        onChange={(event) => {
          void registration.onChange(event)
          setOpen(true)
          setActiveIndex(-1)
        }}
        onBlur={(event) => {
          void registration.onBlur(event)
          setOpen(false)
        }}
        onKeyDown={handleKeyDown}
      />
      <ul
        id={listId}
        role="listbox"
        aria-label={`Wcześniej wpisane dania: ${label.toLowerCase()}`}
        hidden={!visible}
        className="absolute z-10 mt-1 max-h-64 w-full overflow-y-auto rounded-lg bg-white py-1 shadow-lg ring-1 ring-slate-200"
      >
        {suggestions.map((suggestion, index) => (
          <li
            key={suggestion.name}
            id={`${listId}-${index}`}
            role="option"
            aria-selected={index === active}
            onMouseDown={(event) => event.preventDefault()}
            onClick={() => pick(suggestion)}
            className={`flex cursor-pointer items-center justify-between gap-3 px-3 py-2 text-sm ${
              index === active
                ? 'bg-brand-soft text-brand-strong'
                : 'text-slate-800 hover:bg-slate-50'
            }`}
          >
            <span>{suggestion.name}</span>
            <span className="inline-flex shrink-0 items-center gap-1 text-xs text-slate-500">
              {suggestion.vegetarian && (
                <Leaf aria-label="wegetariańskie" className="size-3 text-brand" />
              )}
              {suggestion.kcal} kcal
            </span>
          </li>
        ))}
      </ul>
      {error && (
        <p id={errorId} className="mt-1.5 text-sm text-red-700">
          {error}
        </p>
      )}
    </div>
  )
}
