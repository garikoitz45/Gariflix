import { createFileRoute, Link } from "@tanstack/react-router";
import { useState, type FormEvent } from "react";
import { useLibrary } from "@/lib/library";

export const Route = createFileRoute("/fuentes")({ component: Fuentes });

function Fuentes() {
  const library = useLibrary();
  const [title, setTitle] = useState("");
  const [url, setUrl] = useState("");
  const [error, setError] = useState<string | null>(null);

  function onSubmit(event: FormEvent) {
    event.preventDefault();
    const message = library.addSource(title, url);
    setError(message);
    if (!message) {
      setTitle("");
      setUrl("");
    }
  }

  return (
    <div>
      <h1 className="font-display text-4xl">Tus fuentes</h1>
      <p className="mt-3 max-w-xl leading-relaxed text-muted">
        Empieza vacía. Añades tú el título y un enlace directo al vídeo que quieras ver: MP4, WebM o HLS
        (.m3u8). Gariflix no trae catálogos, addons ni listas de la comunidad.
      </p>
      <form onSubmit={onSubmit} className="mt-8 grid max-w-xl gap-3">
        <label className="grid gap-2 text-sm">
          Título
          <input
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            className="h-12 rounded-xl border border-border bg-surface px-4 text-base text-fg outline-none"
            required
          />
        </label>
        <label className="grid gap-2 text-sm">
          Enlace del vídeo
          <input
            value={url}
            onChange={(event) => setUrl(event.target.value)}
            placeholder="https://…/video.mp4"
            inputMode="url"
            className="h-12 rounded-xl border border-border bg-surface px-4 text-base text-fg outline-none placeholder:text-muted"
            required
          />
        </label>
        {error && <p className="text-sm text-primary">{error}</p>}
        <button type="submit" className="h-12 rounded-full bg-primary px-5 text-sm font-medium text-fg">
          Añadir fuente
        </button>
      </form>
      <ul className="mt-10 grid gap-3">
        {library.sources.length === 0 && <li className="text-muted">Ninguna fuente todavía.</li>}
        {library.sources.map((source) => (
          <li key={source.id} className="flex flex-col gap-3 rounded-2xl border border-border bg-surface p-4 sm:flex-row sm:items-center">
            <div className="min-w-0 flex-1">
              <p className="font-medium">{source.title}</p>
              <p className="truncate text-sm text-muted">{source.url}</p>
            </div>
            <div className="flex gap-2">
              <Link to="/ver/$id" params={{ id: source.id }} className="inline-flex h-11 items-center rounded-full bg-elevated px-4 text-sm">
                Ver
              </Link>
              <button type="button" onClick={() => library.removeSource(source.id)} className="h-11 rounded-full px-4 text-sm text-muted">
                Quitar
              </button>
            </div>
          </li>
        ))}
      </ul>
    </div>
  );
}
