import { createFileRoute, notFound } from "@tanstack/react-router";
import { AppShell } from "@/components/app-shell";
import { Player } from "@/components/player";
import { getTitle } from "@/lib/catalog";

type WatchSearch = { e?: string };

export const Route = createFileRoute("/watch/$id")({
  validateSearch: (search: Record<string, unknown>): WatchSearch => {
    if (typeof search.e === "string" && search.e.length) return { e: search.e };
    return {};
  },
  component: WatchPage,
});

function WatchPage() {
  const { id } = Route.useParams();
  const { e } = Route.useSearch();
  const title = getTitle(id);
  if (!title) throw notFound();

  return (
    <AppShell cinema>
      <Player title={title} episodeId={e} />
    </AppShell>
  );
}
