import { createFileRoute, Link, notFound } from "@tanstack/react-router";
import { Check, Play, Plus } from "lucide-react";
import { AppShell } from "@/components/app-shell";
import { TitleCard } from "@/components/title-card";
import { buttonVariants } from "@/components/ui/button";
import { formatDuration, getTitle, similarTo } from "@/lib/catalog";
import { useFlix, useInList, useTitleProgress } from "@/lib/store";
import { cn } from "@/lib/utils";

export const Route = createFileRoute("/title/$id")({
  component: TitlePage,
});

function TitlePage() {
  const { id } = Route.useParams();
  const title = getTitle(id);
  if (!title) throw notFound();

  const inList = useInList(title.id);
  const toggleList = useFlix((s) => s.toggleList);
  const progress = useTitleProgress(title.id);
  const resume = Boolean(progress && progress.seconds > 8);
  const similar = similarTo(title, 6);

  return (
    <AppShell>
      <main>
        <section className="relative isolate min-h-[32rem] overflow-hidden md:min-h-[36rem] lg:min-h-[40rem]">
          <img
            src={title.backdrop}
            alt=""
            className="absolute inset-0 h-full w-full object-cover object-center"
          />
          <div className="hero-side-mask absolute inset-0 hidden md:block" />
          <div className="hero-mask absolute inset-0" />
          <div className="absolute inset-0 bg-gradient-to-t from-bg via-bg/75 to-bg/25" />
          <div className="relative z-10 flex min-h-[32rem] flex-col justify-end px-4 pb-10 pt-28 md:min-h-[36rem] md:px-12 lg:min-h-[40rem]">
            <p className="text-xs font-medium uppercase tracking-[0.18em] text-brand">
              {title.original ? "Elgariflix Original" : title.type}
            </p>
            <h1 className="mt-2 max-w-3xl font-display text-4xl font-medium leading-[1.05] tracking-tight md:text-6xl">
              {title.name}
            </h1>
            <p className="mt-3 max-w-2xl text-sm text-fg/85 md:text-base">{title.tagline}</p>
            <div className="mt-3 flex flex-wrap items-center gap-2 text-xs text-muted md:text-sm">
              <span className="font-medium text-match">{title.match}% match</span>
              <span>{title.year}</span>
              <span className="rounded-xs px-1.5 py-0.5 text-[11px] shadow-[var(--shadow-border)]">
                {title.rating}+
              </span>
              <span>
                {title.type === "series"
                  ? `${title.episodes?.length ?? 0} episodes`
                  : formatDuration(title.durationMin ?? 0)}
              </span>
              {title.genres.map((g) => (
                <span key={g}>{g}</span>
              ))}
            </div>
            <div className="mt-6 flex flex-wrap gap-3">
              <Link
                to="/watch/$id"
                params={{ id: title.id }}
                search={{ e: resume ? progress?.episodeId : undefined }}
                className={cn(buttonVariants({ size: "lg" }), "min-w-28")}
              >
                <Play className="ml-0.5 size-5 fill-current" />
                {resume ? "Resume" : "Play"}
              </Link>
              <button
                type="button"
                onClick={() => toggleList(title.id)}
                className={cn(buttonVariants({ variant: "ghost", size: "lg" }))}
              >
                {inList ? <Check className="size-5" /> : <Plus className="size-5" />}
                {inList ? "On My List" : "My List"}
              </button>
            </div>
          </div>
        </section>

        <div className="mx-auto max-w-6xl px-4 py-10 md:px-12">
          <div className="grid gap-10 md:grid-cols-[minmax(0,2fr)_minmax(12rem,1fr)]">
            <p className="text-sm leading-relaxed text-fg/90 md:text-base">{title.synopsis}</p>
            <dl className="space-y-3 text-sm">
              <div>
                <dt className="text-subtle">Cast</dt>
                <dd className="mt-1 text-muted">{title.cast.join(", ")}</dd>
              </div>
              <div>
                <dt className="text-subtle">Genres</dt>
                <dd className="mt-1 text-muted">{title.genres.join(", ")}</dd>
              </div>
            </dl>
          </div>

          {title.episodes?.length ? (
            <section className="mt-12">
              <h2 className="font-display text-xl font-medium tracking-tight">Episodes</h2>
              <ol className="mt-4 divide-y divide-fg/10 rounded-lg bg-surface shadow-[var(--shadow-border)]">
                {title.episodes.map((ep) => (
                  <li key={ep.id}>
                    <Link
                      to="/watch/$id"
                      params={{ id: title.id }}
                      search={{ e: ep.id }}
                      className="flex gap-4 px-4 py-4 transition-colors duration-[var(--motion-quick)] hover:bg-fg/5 md:px-5"
                    >
                      <span className="w-6 shrink-0 pt-0.5 text-sm tabular-nums text-subtle">
                        {ep.number}
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className="flex items-baseline justify-between gap-3">
                          <span className="font-medium text-fg">{ep.title}</span>
                          <span className="shrink-0 text-xs text-muted">{ep.durationMin}m</span>
                        </span>
                        <span className="mt-1 block text-sm text-muted">{ep.synopsis}</span>
                      </span>
                    </Link>
                  </li>
                ))}
              </ol>
            </section>
          ) : null}

          <section className="mt-12 pb-16">
            <h2 className="font-display text-xl font-medium tracking-tight">More like this</h2>
            <div className="mt-4 grid grid-cols-2 gap-x-3 gap-y-8 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
              {similar.map((t) => (
                <TitleCard key={t.id} title={t} />
              ))}
            </div>
          </section>
        </div>
      </main>
    </AppShell>
  );
}
