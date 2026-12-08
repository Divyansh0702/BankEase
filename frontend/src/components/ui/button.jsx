import { Slot } from '@radix-ui/react-slot'
import { cva } from 'class-variance-authority'
import { cn } from '../../lib/cn.js'

const buttonVariants = cva(
  'inline-flex items-center justify-center gap-2 rounded-xl text-sm font-semibold transition-all duration-200 active:scale-[0.98] disabled:pointer-events-none disabled:opacity-50 cursor-pointer',
  {
    variants: {
      variant: {
        default: 'bg-[var(--primary-gradient)] text-white shadow-sm hover:brightness-105 hover:shadow-md border border-white/10',
        outline: 'border border-[var(--border)] bg-[var(--surface)] text-[var(--text-main)] hover:bg-[var(--surface-soft)] hover:text-[var(--text-strong)] hover:border-[var(--border-hover)]',
        secondary: 'bg-[var(--surface-soft)] text-[var(--text-strong)] hover:bg-[var(--surface-raised)] border border-[var(--border)]',
        ghost: 'text-[var(--text-main)] hover:bg-[var(--surface-soft)] hover:text-[var(--text-strong)]',
      },
      size: {
        default: 'h-11 px-5 py-2.5 text-sm',
        sm: 'h-9 px-3.5 text-xs rounded-lg',
        lg: 'h-12 px-6 text-base rounded-xl',
        icon: 'size-10 justify-center rounded-xl',
      },
    },
    defaultVariants: { variant: 'default', size: 'default' },
  },
)

export function Button({ className, variant, size, asChild = false, ...props }) {
  const Component = asChild ? Slot : 'button'
  return <Component className={cn(buttonVariants({ variant, size }), className)} {...props} />
}
