import type { ButtonHTMLAttributes } from "react";
import { cva, type VariantProps } from "class-variance-authority";
import { cn } from "@/lib/utils";

const buttonVariants = cva(
  "inline-flex items-center justify-center gap-2 font-medium select-none transition-[opacity,transform,background-color,color] duration-[var(--motion-quick)] ease-[var(--ease-out)] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-fg disabled:pointer-events-none disabled:opacity-40 active:scale-[0.96]",
  {
    variants: {
      variant: {
        primary: "bg-primary text-primary-fg hover:opacity-90",
        ghost: "bg-fg/15 text-fg hover:bg-fg/25 backdrop-blur-sm",
        outline: "bg-transparent text-fg shadow-[var(--shadow-border)] hover:bg-fg/10",
        brand: "bg-brand text-fg hover:opacity-90",
        mute: "bg-transparent text-fg hover:bg-fg/10",
      },
      size: {
        md: "h-11 px-5 rounded-md text-sm",
        lg: "h-12 px-6 rounded-md text-base",
        sm: "h-9 px-3.5 rounded-sm text-sm",
        icon: "size-11 rounded-full",
        iconSm: "size-9 rounded-full",
      },
    },
    defaultVariants: {
      variant: "primary",
      size: "md",
    },
  },
);

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & VariantProps<typeof buttonVariants>;

export function Button({ className, variant, size, ...props }: ButtonProps) {
  return <button className={cn(buttonVariants({ variant, size }), className)} {...props} />;
}

export { buttonVariants };
