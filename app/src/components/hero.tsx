import { useEffect, useRef, useState } from "react";
import { Link } from "@tanstack/react-router";
import { Info, Play, Volume2, VolumeX } from "lucide-react";
import { buttonVariants } from "@/components/ui/button";
import { FEATURED_IDS, formatDuration, getTitle, kidsSafe } from "@/lib/catalog";
import { useFlix } from "@/lib/store";
import { cn } from "@/lib/utils";

export function Hero() {
  const kids = useFlix((s) => s.profiles.find((p) => p.id === s.activeProfileId)?.kids);
  const ids = (kids ? kidsSafe().map((t) => t.id) : [...FEATURED_IDS]).slice(0, 3);
  const safeIds = ids.length ? ids : [...FEATURED_IDS];
  const [index, setIndex] = useState(0);
  const [muted, setMuted] = useState(true);
  const videoRef = useRef<HTMLVideoElement>(null);
  const currentId = safeIds[Math.min(index, safeIds.length - 1)] ?? safeIds[0];
  const title = getTitle(currentId)!;

  useEffect(() => {
    if (safeIds.length < 2) return;
    const id = window.setInterval(() => {
      setIndex((i) => (i + 1) % safeIds.length);
    }, 14000);
    return () => window.clearInterval(id);
  }, [safeIds.length]);

  useEffect(() => {
    const v = videoRef.current;
    if (v) v.muted = muted;
  }, [muted, title.id]);

  const hasTrailer = Boolean(title.trailer);

  return (
    <section className="relative isolate min-h-[78vw] w-full overflow-hidden md:min-h-[38rem] lg:min-h-[42rem]">
      {hasTrailer ? (
        <video
          key={title.trailer}
          ref={videoRef}
          className="absolute inset-0 h-full w-full object-cover"
          src={title.trailer}
          poster={title.backdrop}
          autoPlay
          muted
          loop
          playsInline
        />
      ) : (
        <img
          src={title.backdrop}
          alt=""
          className="absolute inset-0 h-full w-full object-cover object-center"
        />
      )}
      <div className="hero-side-mask absolute inset-0 hidden md:block" />
      <div className="hero-mask absolute inset-0" />

      <div className="relative z-10 flex min-h-[78vw] flex-col justify-end px-4 pb-10 pt-28 md:min-h-[38rem] md:px-12 md:pb-16 lg:min-h-[42rem]">
        <p className="text-xs font-medium uppercase tracking-[0.18em] text-brand">
          Elgariflix Original
        </p>
        <h1 className="mt-2 max-w-xl font-display text-4xl font-medium leading-[1.05] tracking-tight text-fg md:text-6xl lg:text-7xl">
          {title.name}
        </h1>
        <p className="mt-4 max-w-lg text-sm leading-relaxed text-fg/85 md:text-base">
          {title.tagline} {title.synopsis.split(".")[0]}.
        </p>
        <div className="mt-3 flex flex-wrap items-center gap-2 text-xs text-muted md:text-sm">
          <span className="font-medium text-match">{title.match}% match</span>
          <span>{title.year}</span>
          <span className="rounded-xs px-1.5 py-0.5 text-[11px] shadow-[var(--shadow-border)]">
            {title.rating}+
          </span>
          <span>
            {title.type === "series"
              ? `${title.episodes?.length ?? title.seasons} episodes`
              : formatDuration(title.durationMin ?? 0)}
          </span>
          <span className="hidden sm:inline">{title.genres.join(" · ")}</span>
        </div>
        <div className="mt-6 flex flex-wrap items-center gap-3">
          <Link
            to="/watch/$id"
            params={{ id: title.id }}
            search={{ e: undefined }}
            className={cn(buttonVariants({ size: "lg" }), "min-w-28 pl-5 pr-6")}
          >
            <Play className="ml-0.5 size-5 fill-current" />
            Play
          </Link>
          <Link
            to="/title/$id"
            params={{ id: title.id }}
            className={cn(buttonVariants({ variant: "ghost", size: "lg" }))}
          >
            <Info className="size-5" />
            More info
          </Link>
          {hasTrailer ? (
            <button
              type="button"
              onClick={() => setMuted((m) => !m)}
              className="ml-auto inline-flex size-11 items-center justify-center rounded-full text-fg shadow-[var(--shadow-border)] transition-colors duration-[var(--motion-quick)] hover:bg-fg/10"
              aria-label={muted ? "Unmute trailer" : "Mute trailer"}
            >
              {muted ? <VolumeX className="size-5" /> : <Volume2 className="size-5" />}
            </button>
          ) : null}
        </div>
        {safeIds.length > 1 ? (
          <div className="mt-8 flex gap-2">
            {safeIds.map((id, i) => (
              <button
                key={id}
                type="button"
                aria-label={`Show ${getTitle(id)?.name}`}
                onClick={() => setIndex(i)}
                className={cn(
                  "h-1 rounded-full transition-[width,background-color] duration-[var(--motion-fast)]",
                  i === index ? "w-8 bg-fg" : "w-4 bg-fg/30 hover:bg-fg/50",
                )}
              />
            ))}
          </div>
        ) : null}
      </div>
    </section>
  );
}
