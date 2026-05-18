"use client"

import * as React from "react"
import { Dialog as DialogNS } from "@base-ui/react/dialog"
import { X } from "lucide-react"

import { cn } from "@/lib/utils"

/** Root — thin wrapper so callers use `onOpenChange(open: boolean)` without
 *  needing to import the base-ui eventDetails type. */
function Dialog({
  open,
  onOpenChange,
  ...props
}: {
  open?: boolean
  onOpenChange?: (open: boolean) => void
  children?: React.ReactNode
  defaultOpen?: boolean
  modal?: boolean | "trap-focus"
}) {
  return (
    <DialogNS.Root
      open={open}
      onOpenChange={
        onOpenChange
          ? (nextOpen: boolean) => onOpenChange(nextOpen)
          : undefined
      }
      {...props}
    />
  )
}

const DialogTrigger = DialogNS.Trigger

/** Combined Portal + Backdrop + Popup */
function DialogContent({
  className,
  children,
  ...props
}: React.ComponentPropsWithoutRef<typeof DialogNS.Popup>) {
  return (
    <DialogNS.Portal>
      <DialogNS.Backdrop className="fixed inset-0 z-50 bg-black/60 data-[ending-style]:opacity-0 data-[starting-style]:opacity-0 transition-opacity duration-200" />
      <DialogNS.Popup
        data-slot="dialog-content"
        className={cn(
          "fixed left-1/2 top-1/2 z-50 -translate-x-1/2 -translate-y-1/2",
          "m-auto w-full max-w-lg rounded-2xl border border-border bg-card p-6 text-foreground shadow-xl",
          "outline-none",
          "data-[ending-style]:opacity-0 data-[ending-style]:scale-95",
          "data-[starting-style]:opacity-0 data-[starting-style]:scale-95",
          "transition-all duration-200",
          className
        )}
        {...props}
      >
        {children}
        <DialogNS.Close
          aria-label="닫기"
          className={cn(
            "absolute right-4 top-4 rounded-md p-1 text-muted-foreground",
            "hover:text-foreground hover:bg-accent",
            "focus-visible:ring-3 focus-visible:ring-ring/50 outline-none",
            "transition-colors"
          )}
        >
          <X className="size-4" />
        </DialogNS.Close>
      </DialogNS.Popup>
    </DialogNS.Portal>
  )
}

function DialogTitle({
  className,
  ...props
}: React.ComponentPropsWithoutRef<typeof DialogNS.Title>) {
  return (
    <DialogNS.Title
      data-slot="dialog-title"
      className={cn("mb-2 text-lg font-semibold text-foreground", className)}
      {...props}
    />
  )
}

function DialogDescription({
  className,
  ...props
}: React.ComponentPropsWithoutRef<typeof DialogNS.Description>) {
  return (
    <DialogNS.Description
      data-slot="dialog-description"
      className={cn("text-sm text-muted-foreground", className)}
      {...props}
    />
  )
}

const DialogClose = DialogNS.Close

export {
  Dialog,
  DialogTrigger,
  DialogContent,
  DialogTitle,
  DialogDescription,
  DialogClose,
}
