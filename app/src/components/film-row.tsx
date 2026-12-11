import { Link } from "@tanstack/react-router";
import type { Film } from "@/data/catalog";
import { Poster } from "@/components/poster";

export function FilmRow({
  title,
  films,
  progress,
}: {
  title: string;
  films: Film[];
  progress?: Record<string, number>;
}) {
  if (films.length === 0) return null;
  return (
    <section className="mt-6">
      <h2 className="text-base font-semibold">{title}</h2>
      <div className="row-scroll -mx-4 mt-2 flex gap-2 overflow-x-auto px-4 pb-2">
        {films.map((film) => {
          const seen = progress?.[film.id] ?? 0;
          const ratio = Math.min(1, seen / (film.minutes * 60));
          return (
            <Link
              key={film.id}
              to="/ver/$id"
              params={{ id: film.id }}
              className="poster-card relative w-28 shrink-0 overflow-hidden rounded-md bg-surface md:w-40"
            >
              <Poster film={film} />
              {ratio > 0 && (
                <span className="absolute inset-x-0 bottom-0 h-1 bg-elevated">
                  <span className="block h-full bg-primary" style={{ width: `${Math.round(ratio * 100)}%` }} />
                </span>
              )}
            </Link>
          );
        })}
      </div>
    </section>
  );
}
