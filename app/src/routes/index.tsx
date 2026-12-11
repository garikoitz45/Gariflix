import { createFileRoute } from "@tanstack/react-router";
import { AppShell } from "@/components/app-shell";
import { Hero } from "@/components/hero";
import { Row } from "@/components/row";
import {
  byGenre,
  filmsOnly,
  getTitle,
  kidsSafe,
  originals,
  seriesOnly,
  similarTo,
  topTen,
  type Title,
} from "@/lib/catalog";
import { useActiveProfile, useListIds, useProgressList } from "@/lib/store";

type HomeSearch = { view?: "series" | "films" };

export const Route = createFileRoute("/")({
  validateSearch: (search: Record<string, unknown>): HomeSearch => {
    if (search.view === "series" || search.view === "films") return { view: search.view };
    return {};
  },
  component: Home,
});

function allow(titles: Title[], ids: Set<string>) {
  return titles.filter((t) => ids.has(t.id));
}

function Home() {
  const { view } = Route.useSearch();
  const profile = useActiveProfile();
  const listIds = useListIds();
  const watching = useProgressList();
  const kids = Boolean(profile?.kids);
  const pool = new Set((kids ? kidsSafe() : originals()).map((t) => t.id));

  const continueTitles = watching
    .slice()
    .sort((a, b) => b.updatedAt - a.updatedAt)
    .map((w) => getTitle(w.titleId))
    .filter((t): t is Title => t != null && pool.has(t.id))
    .filter((t, i, arr) => arr.findIndex((x) => x.id === t.id) === i);

  const listTitles = listIds
    .map((id) => getTitle(id))
    .filter((t): t is Title => t != null && pool.has(t.id));

  const because = continueTitles[0] ?? listTitles[0] ?? allow(topTen(), pool)[0];

  if (view === "series") {
    return (
      <AppShell>
        <main className="pt-28 md:pt-24">
          <header className="px-4 md:px-12">
            <h1 className="font-display text-3xl font-medium tracking-tight md:text-4xl">Series</h1>
            <p className="mt-2 max-w-xl text-sm text-muted">
              Original serials from the house. Watch in order — progress is saved on this device.
            </p>
          </header>
          <div className="mt-6 pb-20">
            <Row title="Elgariflix series" titles={allow(seriesOnly(), pool)} />
            <Row
              title="Crime"
              titles={allow(byGenre("Crime"), pool).filter((t) => t.type === "series")}
            />
            <Row
              title="Thriller"
              titles={allow(byGenre("Thriller"), pool).filter((t) => t.type === "series")}
            />
          </div>
        </main>
      </AppShell>
    );
  }

  if (view === "films") {
    const crimeFilms = allow([...byGenre("Crime"), ...byGenre("Noir")], pool)
      .filter((t) => t.type === "film")
      .filter((t, i, a) => a.findIndex((x) => x.id === t.id) === i);
    return (
      <AppShell>
        <main className="pt-28 md:pt-24">
          <header className="px-4 md:px-12">
            <h1 className="font-display text-3xl font-medium tracking-tight md:text-4xl">Films</h1>
            <p className="mt-2 max-w-xl text-sm text-muted">
              Feature-length originals. One sitting. No credits to skip — they earned them.
            </p>
          </header>
          <div className="mt-6 pb-20">
            <Row title="Elgariflix films" titles={allow(filmsOnly(), pool)} />
            <Row title="Crime & noir" titles={crimeFilms} />
            <Row title="Drama" titles={allow(byGenre("Drama"), pool).filter((t) => t.type === "film")} />
          </div>
        </main>
      </AppShell>
    );
  }

  return (
    <AppShell>
      <main>
        <Hero />
        <div className="-mt-8 pb-20 md:-mt-6">
          {continueTitles.length ? <Row title="Continue watching" titles={continueTitles} /> : null}
          {listTitles.length ? <Row title="My List" titles={listTitles} /> : null}
          <Row title="Elgariflix Originals" titles={allow(originals(), pool)} />
          <Row title="Top 10 in the house" titles={allow(topTen(), pool)} ranked />
          <Row title="Crime" titles={allow(byGenre("Crime"), pool)} />
          <Row title="Thrillers" titles={allow(byGenre("Thriller"), pool)} />
          {because ? (
            <Row title={`Because you watched ${because.name}`} titles={allow(similarTo(because, 8), pool)} />
          ) : null}
          <Row title="Drama" titles={allow(byGenre("Drama"), pool)} />
        </div>
      </main>
    </AppShell>
  );
}
