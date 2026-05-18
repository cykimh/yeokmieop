import { cva, type VariantProps } from "class-variance-authority"

import { cn } from "@/lib/utils"

const badgeVariants = cva(
  "inline-flex items-center gap-1 rounded-full px-3 py-1 text-xs font-medium",
  {
    variants: {
      variant: {
        /** 골드 outline — 뱃지/관직 라벨용 */
        default:
          "border border-primary/40 bg-primary/10 text-primary",
        /** 시대 칩 기본/비선택 상태 */
        muted:
          "bg-accent text-muted-foreground",
        /** 시대 칩 선택 상태 */
        selected:
          "bg-primary text-primary-foreground",
        /** 잠긴 뱃지 */
        locked:
          "border border-border bg-card text-muted-foreground opacity-60",
      },
    },
    defaultVariants: {
      variant: "default",
    },
  }
)

function Badge({
  className,
  variant,
  ...props
}: React.HTMLAttributes<HTMLSpanElement> & VariantProps<typeof badgeVariants>) {
  return (
    <span
      data-slot="badge"
      className={cn(badgeVariants({ variant, className }))}
      {...props}
    />
  )
}

export { Badge, badgeVariants }
