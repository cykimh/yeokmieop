import { cn } from "@/lib/utils"

interface FieldProps {
  label?: string
  htmlFor?: string
  error?: string
  className?: string
  children: React.ReactNode
}

function Field({ label, htmlFor, error, className, children }: FieldProps) {
  return (
    <div data-slot="field" className={cn("flex flex-col", className)}>
      {label && (
        <label
          htmlFor={htmlFor}
          className="text-sm text-muted-foreground"
        >
          {label}
        </label>
      )}
      {children}
      {error && (
        <p className="mt-1 text-sm text-destructive">{error}</p>
      )}
    </div>
  )
}

export { Field }
export type { FieldProps }
