import { createFileRoute, Link } from "@tanstack/react-router";
import { AppShell } from "@/components/app-shell";
import { TitleCard } from "@/components/title-card";
import { getTitle } from "@/lib/catalog";
import { useListIds } from "@/lib/store";

export const Route = createFileRoute("/my-list")({
  component: MyListPage,
});

function MyListPage() {
  const ids = useListIds();
  const titles = ids.map((id) => getTitle(id)).filter((t) => t != null);

  return (
    <AppShell>
      <main className="px-4 pb-20 pt-28 md:px-12 md:pt-28">
        <h1 className="font-display text-3xl font-medium tracking-tight md:text-4xl">My List</h1>
        <p className="mt-2 max-w-xl text-sm text-muted">
          Saved for this profile, on this device. Add titles from any card or the title page.
        </p>
        {titles.length === 0 ? (
          <div className="mt-16 max-w-md">
            <p className="text-fg">Nothing saved yet.</p>
            <p className="mt-2 text-sm text-muted">
              Browse the house and tap the plus on a title. It will land here.
            </p>
            <Link
              to="/"
              search={{ view: undefined }}
              className="mt-6 inline-flex h-11 items-center rounded-md bg-primary px-5 text-sm font-medium text-primary-fg"
            >
              Browse titles
            </Link>
          </div>
        ) : (
          <div className="mt-8 grid grid-cols-2 gap-x-3 gap-y-8 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6">
            {titles.map((t) => (
              <TitleCard key={t.id} title={t} />
            ))}
          </div>
        )}
      </main>
    </AppShell>
  );
}
