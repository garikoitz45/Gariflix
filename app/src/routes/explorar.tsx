import { createFileRoute } from "@tanstack/react-router";
import { useState } from "react";
import { films } from "@/data/catalog";
import { FilmRow } from "@/components/film-row";

export const Route = createFileRoute("/explorar")({ component: Explorar });

function Explorar() {
  const [query, setQuery] = useState("");
  const needle = query.trim().toLowerCase();
  const found = needle
    ? films.filter((film) => `${film.title} ${film.genre} ${film.blurb}`.toLowerCase().includes(needle))
    : films;

  return (
    <div>
      <h1 className="font-display text-4xl">Explorar</h1>
      <label className="mt-6 block">
        <span className="sr-only">Buscar</span>
        <input
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="Título o género"
          className="h-12 w-full rounded-xl border border-border bg-surface px-4 text-fg outline-none placeholder:text-muted"
        />
      </label>
      {found.length === 0 ? (
        <p className="mt-8 text-muted">Nada con ese nombre en el cine abierto.</p>
      ) : (
        <FilmRow title={needle ? "Resultados" : "Todo el catálogo"} films={found} />
      )}
    </div>
  );
}
