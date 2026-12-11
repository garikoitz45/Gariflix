import { createFileRoute, Link } from "@tanstack/react-router";
import { useRef } from "react";
import { findFilm } from "@/data/catalog";
import { Player } from "@/components/player";
import { Poster } from "@/components/poster";
import { useLibrary } from "@/lib/library";

export const Route = createFileRoute("/ver/$id")({ component: Ver });

function Ver() {
  const { id } = Route.useParams();
  const library = useLibrary();
  const film = findFilm(id);
  const source = library.sources.find((item) => item.id === id);
  const last = useRef(0);

  if (!film && !source) {
    return (
      <div>
        <h1 className="font-display text-4xl">No está</h1>
        <p className="mt-3 text-muted">Ese título no está en el catálogo ni en tus fuentes.</p>
        <Link to="/" className="mt-6 inline-flex h-11 items-center text-primary">
          Volver al inicio
        </Link>
      </div>
    );
  }

  const title = film?.title ?? source?.title ?? "";
  const url = film?.video ?? source?.url ?? "";
  const saved = library.inList(id);

  return (
    <div>
      <div className="-mx-4 overflow-hidden bg-bg md:mx-0 md:rounded-2xl md:border md:border-border">
        <Player
          url={url}
          startAt={library.progress[id] ?? 0}
          onTime={(seconds) => {
            if (Math.abs(seconds - last.current) < 4) return;
            last.current = seconds;
            library.setProgress(id, seconds);
          }}
        />
      </div>
      <div className="mt-6 flex flex-col gap-6 sm:flex-row">
        {film && (
          <div className="poster-card hidden w-40 overflow-hidden rounded-xl border border-border sm:block">
            <Poster film={film} />
          </div>
        )}
        <div className="min-w-0 flex-1">
          <p className="text-xs tracking-widest text-muted uppercase">{film ? film.genre : "Fuente tuya"}</p>
          <h1 className="mt-2 font-display text-4xl sm:text-5xl">{title}</h1>
          {film && (
            <p className="mt-2 text-sm text-muted">
              {film.year} · {film.minutes} min
            </p>
          )}
          <p className="mt-4 max-w-2xl leading-relaxed text-fg/90">
            {film ? film.blurb : "Reproducción del enlace que añadiste. Si no arranca, el servidor del vídeo tiene que permitir verlo desde aquí."}
          </p>
          <button
            type="button"
            onClick={() => library.toggleList(id)}
            className="mt-6 h-11 rounded-full border border-border px-5 text-sm"
          >
            {saved ? "Quitar de mi lista" : "Añadir a mi lista"}
          </button>
        </div>
      </div>
    </div>
  );
}
