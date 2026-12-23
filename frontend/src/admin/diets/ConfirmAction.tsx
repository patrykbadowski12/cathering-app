import { useState } from 'react'

interface ConfirmActionProps {
  label: string
  question: string
  confirmLabel: string
  pending: boolean
  destructive?: boolean
  onConfirm: () => void
}

const buttonClassName =
  'rounded-full px-3 py-1.5 text-sm font-medium transition disabled:cursor-wait disabled:opacity-60'

export function ConfirmAction({
  label,
  question,
  confirmLabel,
  pending,
  destructive = false,
  onConfirm,
}: ConfirmActionProps) {
  const [confirming, setConfirming] = useState(false)

  if (!confirming) {
    return (
      <button
        type="button"
        onClick={() => setConfirming(true)}
        className={`${buttonClassName} text-slate-700 ring-1 ring-slate-300 hover:ring-brand`}
      >
        {label}
      </button>
    )
  }

  return (
    <div role="group" aria-label={question} className="flex flex-wrap items-center gap-2">
      <span className="text-sm text-slate-700">{question}</span>
      <button
        type="button"
        disabled={pending}
        onClick={() => {
          setConfirming(false)
          onConfirm()
        }}
        className={`${buttonClassName} ${
          destructive
            ? 'bg-red-600 text-white hover:bg-red-700'
            : 'bg-brand text-brand-foreground hover:bg-brand-strong'
        }`}
      >
        {confirmLabel}
      </button>
      <button
        type="button"
        onClick={() => setConfirming(false)}
        className={`${buttonClassName} text-slate-600 hover:bg-slate-100`}
      >
        Anuluj
      </button>
    </div>
  )
}
