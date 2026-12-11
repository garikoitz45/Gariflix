import { Link } from "@tanstack/react-router";
import { Check, Play, Plus } from "lucide-react";
import { formatDuration, type Title } from "@/lib/catalog";
import { useFlix, useInList } from "@/lib/store";
import { cn } from "@/lib/utils";

export function TitleCard({
  title,
  rank,
  progress,
}: {
  title: Title;
  rank?: number;
  progress?: number;
}) {
  const inList = useInList(title.id);
  const toggleList = useFlix((s) => s.toggleList);

  return (
    <article className="group relative w-[var(--card-w)] shrink-0">
      <Link
        to="/title/$id"
        params={{ id: title.id }}
        className="block overflow-hidden rounded-md bg-surface shadow-[var(--shadow-border)] transition-[transform,box-shadow] duration-[var(--motion-fast)] ease-[var(--ease-smooth-out)] group-hover:-translate-y-1 group-hover:shadow-[var(--shadow-border-hover)]"
      >
        <div className="relative aspect-[2/3] overflow-hidden">
          {rank != null ? (
            <span
              className="pointer-events-none absolute -left-1 bottom-0 z-10 font-sans text-7xl font-semibold leading-none text-fg/90 [text-shadow:0_8px_24px_rgb(0_0_0_/_0.8)] md:text-8xl"
              aria-hidden
            >
              {rank}
            </span>
          ) : null}
          <img
            src={title.poster}
            alt=""
            className={cn(
              "h-full w-full object-cover transition-transform duration-[var(--motion-slow)] ease-[var(--ease-smooth-out)] group-hover:scale-[1.04]",
              rank != null && "pl-7",
            )}
          />
          <div className="poster-fade pointer-events-none absolute inset-x-0 bottom-0 h-1/2" />
          {progress != null && progress > 0.03 && progress < 0.95 ? (
            <div className="absolute inset-x-2 bottom-2 h-0.5 overflow-hidden rounded-full bg-fg/20">
              <div className="h-full bg-brand" style={{ width: `${Math.round(progress * 100)}%` }} />
            </div>
          ) : null}
        </div>
      </Link>
      <div className="mt-2 min-h-10">
        <h3 className="truncate font-medium leading-snug text-fg">{title.name}</h3>
        <p className="mt-0.5 truncate text-xs text-muted">
          {title.type === "series" ? `${title.seasons} season` : formatDuration(title.durationMin ?? 0)}
          <span className="mx-1.5 text-subtle">·</span>
          {title.genres[0]}
        </p>
      </div>
      <div className="pointer-events-none absolute inset-x-0 top-[42%] z-20 flex justify-center gap-2 opacity-0 transition-opacity duration-[var(--motion-fast)] group-hover:pointer-events-auto group-hover:opacity-100 max-md:hidden">
        <Link
          to="/watch/$id"
          params={{ id: title.id }}
          search={{ e: undefined }}
          className="pointer-events-auto inline-flex size-11 items-center justify-center rounded-full bg-primary text-primary-fg shadow-lg transition-transform duration-[var(--motion-quick)] hover:scale-105 active:scale-95"
          aria-label={`Play ${title.name}`}
        >
          <Play className="ml-0.5 size-5 fill-current" />
        </Link>
        <button
          type="button"
          onClick={(ev) => {
            ev.preventDefault();
            toggleList(title.id);
          }}
          className="pointer-events-auto inline-flex size-11 items-center justify-center rounded-full bg-surface/90 text-fg shadow-lg backdrop-blur-sm transition-transform duration-[var(--motion-quick)] hover:scale-105 active:scale-95"
          aria-label={inList ? "Remove from My List" : "Add to My List"}
        >
          {inList ? <Check className="size-5" /> : <Plus className="size-5" />}
        </button>
      </div>
    </article>
  );
}
