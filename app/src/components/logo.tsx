import { cn } from "@/lib/utils";

export function Logo({ className, mark = true }: { className?: string; mark?: boolean }) {
  return (
    <span
      className={cn(
        "inline-flex items-baseline gap-0 font-sans font-semibold tracking-[-0.04em] text-brand",
        className,
      )}
      aria-label="Elgariflix"
    >
      {mark ? (
        <svg
          viewBox="0 0 28 28"
          className="mr-1.5 h-[0.92em] w-[0.92em] translate-y-[0.06em]"
          aria-hidden="true"
        >
          <rect width="28" height="28" rx="6" fill="currentColor" />
          <path d="M11 8.2v11.6L20.4 14 11 8.2z" fill="#070708" />
        </svg>
      ) : null}
      Elgariflix
    </span>
  );
}
