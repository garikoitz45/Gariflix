import { createFileRoute, Link } from "@tanstack/react-router";
import { films } from "@/data/catalog";
import { Poster } from "@/components/poster";
import { useLibrary } from "@/lib/library";

export const Route = createFileRoute("/lista")({ component: Lista });

function Lista() {
  const library = useLibrary();
  const savedFilms = library.list.map((id) => films.find((film) => film.id === id)).filter((film) => film != null);
  const savedSources = library.list
    .map((id) => library.sources.find((source) => source.id === id))
    .filter((source) => source != null);

  return (
    <div>
      <h1 className="font-display text-4xl">Mi lista</h1>
      <p className="mt-2 text-muted">Se guarda en este navegador.</p>
      {savedFilms.length === 0 && savedSources.length === 0 ? (
        <p className="mt-10 rounded-2xl border border-border bg-surface p-6 text-muted">
          Todavía no has guardado nada. Abre un título y pulsa «Mi lista».
        </p>
      ) : (
        <ul className="mt-8 grid grid-cols-2 gap-3 sm:grid-cols-4">
          {savedFilms.map((film) => (
            <li key={film.id}>
              <Link to="/ver/$id" params={{ id: film.id }} className="poster-card block overflow-hidden rounded-xl border border-border">
                <Poster film={film} />
              </Link>
            </li>
          ))}
          {savedSources.map((source) => (
            <li key={source.id}>
              <Link to="/ver/$id" params={{ id: source.id }} className="poster-card flex flex-col justify-end rounded-xl border border-border bg-surface p-4">
                <p className="font-display text-2xl leading-none">{source.title}</p>
                <p className="mt-2 text-xs text-muted">Fuente tuya</p>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
