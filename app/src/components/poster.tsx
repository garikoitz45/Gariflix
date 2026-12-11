import type { Film } from "@/data/catalog";

const wash: Record<Film["tone"], string> = {
  meadow: "from-elevated via-surface to-bg",
  snow: "from-surface via-bg to-elevated",
  rain: "from-bg via-elevated to-surface",
  copper: "from-elevated via-bg to-surface",
};

export function Poster({ film, className = "" }: { film: Film; className?: string }) {
  if (film.poster) {
    return (
      <img
        src={film.poster}
        alt=""
        className={`h-full w-full object-cover ${className}`}
      />
    );
  }

  return (
    <div className={`flex h-full w-full flex-col justify-between bg-linear-to-b p-4 ${wash[film.tone]} ${className}`}>
      <p className="text-xs tracking-[0.22em] text-muted uppercase">{film.genre}</p>
      <div>
        <p className="font-display text-3xl leading-none text-fg">{film.title}</p>
        <p className="mt-2 text-sm text-muted">{film.year}</p>
      </div>
    </div>
  );
}
