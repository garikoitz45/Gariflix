import { useCallback, useEffect, useRef, useState } from "react";
import { useNavigate } from "@tanstack/react-router";
import { ArrowLeft, Maximize, Minimize, Pause, Play, Volume2, VolumeX } from "lucide-react";
import { formatDuration, getEpisode, type Title, videoFor } from "@/lib/catalog";
import { useFlix, useTitleProgress } from "@/lib/store";
import { cn } from "@/lib/utils";

function fmt(seconds: number) {
  if (!Number.isFinite(seconds) || seconds < 0) return "0:00";
  const s = Math.floor(seconds % 60);
  const m = Math.floor(seconds / 60) % 60;
  const h = Math.floor(seconds / 3600);
  const mm = h ? String(m).padStart(2, "0") : String(m);
  const ss = String(s).padStart(2, "0");
  return h ? `${h}:${mm}:${ss}` : `${mm}:${ss}`;
}

export function Player({ title, episodeId }: { title: Title; episodeId?: string }) {
  const videoRef = useRef<HTMLVideoElement>(null);
  const wrapRef = useRef<HTMLDivElement>(null);
  const hideRef = useRef<number | null>(null);
  const resumeRef = useRef<{ seconds: number; duration: number } | null>(null);
  const navigate = useNavigate();
  const saveProgress = useFlix((s) => s.saveProgress);
  const existing = useTitleProgress(title.id, episodeId);
  const [playing, setPlaying] = useState(true);
  const [muted, setMuted] = useState(false);
  const [volume, setVolume] = useState(1);
  const [time, setTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [chrome, setChrome] = useState(true);
  const [fs, setFs] = useState(false);
  const episode = getEpisode(title, episodeId);
  const src = videoFor(title, episodeId);
  const heading = episode ? `${title.name} · ${episode.number}. ${episode.title}` : title.name;

  if (resumeRef.current == null && existing) {
    resumeRef.current = { seconds: existing.seconds, duration: existing.duration };
  }

  const chromeRef = useRef(true);
  chromeRef.current = chrome;

  const bumpChrome = useCallback(() => {
    setChrome(true);
    chromeRef.current = true;
    if (hideRef.current) window.clearTimeout(hideRef.current);
    hideRef.current = window.setTimeout(() => {
      chromeRef.current = false;
      setChrome(false);
    }, 3200);
  }, []);

  useEffect(() => {
    bumpChrome();
    return () => {
      if (hideRef.current) window.clearTimeout(hideRef.current);
    };
  }, [bumpChrome, src]);

  useEffect(() => {
    const v = videoRef.current;
    if (v) {
      v.muted = muted;
      v.volume = volume;
    }
  }, [muted, volume]);

  useEffect(() => {
    const v = videoRef.current;
    if (!v) return;
    const onTime = () => {
      setTime(v.currentTime);
      setDuration(v.duration || 0);
    };
    const onMeta = () => {
      setDuration(v.duration || 0);
      const resume = resumeRef.current;
      if (resume && resume.seconds > 4 && resume.seconds < (resume.duration || 1) * 0.95) {
        v.currentTime = resume.seconds;
      }
      void v.play().catch(() => setPlaying(false));
    };
    const onPlay = () => setPlaying(true);
    const onPause = () => setPlaying(false);
    v.addEventListener("timeupdate", onTime);
    v.addEventListener("loadedmetadata", onMeta);
    v.addEventListener("play", onPlay);
    v.addEventListener("pause", onPause);
    return () => {
      v.removeEventListener("timeupdate", onTime);
      v.removeEventListener("loadedmetadata", onMeta);
      v.removeEventListener("play", onPlay);
      v.removeEventListener("pause", onPause);
    };
  }, [src]);

  useEffect(() => {
    const v = videoRef.current;
    if (!v) return;
    const id = window.setInterval(() => {
      if (!v.duration) return;
      saveProgress({
        titleId: title.id,
        episodeId,
        seconds: v.currentTime,
        duration: v.duration,
      });
    }, 4000);
    return () => {
      window.clearInterval(id);
      if (v.duration) {
        saveProgress({
          titleId: title.id,
          episodeId,
          seconds: v.currentTime,
          duration: v.duration,
        });
      }
    };
  }, [saveProgress, title.id, episodeId, src]);

  const togglePlay = useCallback(() => {
    const v = videoRef.current;
    if (!v) return;
    if (v.paused) void v.play();
    else v.pause();
    bumpChrome();
  }, [bumpChrome]);

  const onStageClick = useCallback(() => {
    if (!chromeRef.current) {
      bumpChrome();
      return;
    }
    togglePlay();
  }, [bumpChrome, togglePlay]);

  const seekBy = useCallback(
    (delta: number) => {
      const v = videoRef.current;
      if (!v) return;
      v.currentTime = Math.min(v.duration || 0, Math.max(0, v.currentTime + delta));
      bumpChrome();
    },
    [bumpChrome],
  );

  const toggleFs = useCallback(async () => {
    const el = wrapRef.current;
    if (!el) return;
    if (!document.fullscreenElement) await el.requestFullscreen().catch(() => undefined);
    else await document.exitFullscreen().catch(() => undefined);
  }, []);

  useEffect(() => {
    function onKey(e: KeyboardEvent) {
      const tag = (e.target as HTMLElement | null)?.tagName;
      if (tag === "INPUT" || tag === "TEXTAREA") return;
      if (e.key === " " || e.key === "k") {
        e.preventDefault();
        togglePlay();
      } else if (e.key === "ArrowRight") seekBy(10);
      else if (e.key === "ArrowLeft") seekBy(-10);
      else if (e.key === "m") setMuted((m) => !m);
      else if (e.key === "f") void toggleFs();
      else if (e.key === "Escape" && !document.fullscreenElement) {
        void navigate({ to: "/title/$id", params: { id: title.id } });
      }
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [navigate, seekBy, title.id, toggleFs, togglePlay]);

  useEffect(() => {
    function onFs() {
      setFs(Boolean(document.fullscreenElement));
    }
    document.addEventListener("fullscreenchange", onFs);
    return () => document.removeEventListener("fullscreenchange", onFs);
  }, []);

  const next = title.episodes?.find((e) => e.number === (episode?.number ?? 0) + 1);

  return (
    <div ref={wrapRef} className="relative h-dvh w-full overflow-hidden bg-black" onMouseMove={bumpChrome}>
      <video
        ref={videoRef}
        key={src}
        src={src}
        className="h-full w-full object-contain"
        playsInline
        autoPlay
        muted={muted}
      />
      <div
        className={cn(
          "pointer-events-none absolute inset-0 bg-gradient-to-t from-bg via-transparent to-bg/50 transition-opacity duration-[var(--motion-fast)]",
          chrome ? "opacity-100" : "opacity-0",
        )}
      />
      <div
        className={cn(
          "absolute inset-x-0 top-0 z-10 flex items-center gap-3 px-3 py-3 transition-opacity duration-[var(--motion-fast)] ease-[var(--ease-smooth-out)] md:px-6 md:py-5",
          chrome ? "opacity-100" : "pointer-events-none opacity-0",
        )}
      >
        <button
          type="button"
          onClick={() => void navigate({ to: "/title/$id", params: { id: title.id } })}
          className="inline-flex size-11 items-center justify-center rounded-full text-fg hover:bg-fg/10"
          aria-label="Back"
        >
          <ArrowLeft className="size-6" />
        </button>
        <div className="min-w-0">
          <p className="truncate font-medium text-fg">{heading}</p>
          <p className="truncate text-xs text-muted">
            {title.year}
            {title.type === "film" && title.durationMin ? ` · ${formatDuration(title.durationMin)}` : null}
          </p>
        </div>
      </div>
      <button
        type="button"
        className="absolute inset-x-0 top-16 bottom-24 z-[1]"
        aria-label={playing ? "Pause" : "Play"}
        onClick={onStageClick}
      />
      <div
        className={cn(
          "absolute inset-x-0 bottom-0 z-10 px-4 pb-5 transition-opacity duration-[var(--motion-fast)] ease-[var(--ease-smooth-out)] md:px-8 md:pb-7",
          chrome ? "opacity-100" : "pointer-events-none opacity-0",
        )}
      >
        <label className="sr-only" htmlFor="seek">
          Seek
        </label>
        <input
          id="seek"
          type="range"
          min={0}
          max={duration || 0}
          step={0.1}
          value={time}
          onChange={(e) => {
            const v = videoRef.current;
            const nextT = Number(e.target.value);
            if (v) v.currentTime = nextT;
            setTime(nextT);
          }}
          className="h-1.5 w-full cursor-pointer appearance-none rounded-full bg-fg/20 accent-brand"
        />
        <div className="mt-3 flex items-center gap-2 md:gap-3">
          <button
            type="button"
            onClick={togglePlay}
            className="inline-flex size-11 items-center justify-center rounded-full text-fg hover:bg-fg/10"
            aria-label={playing ? "Pause" : "Play"}
          >
            {playing ? <Pause className="size-6 fill-current" /> : <Play className="ml-0.5 size-6 fill-current" />}
          </button>
          <span className="min-w-[7rem] text-xs tabular-nums text-muted">
            {fmt(time)} / {fmt(duration)}
          </span>
          <button
            type="button"
            onClick={() => setMuted((m) => !m)}
            className="inline-flex size-11 items-center justify-center rounded-full text-fg hover:bg-fg/10"
            aria-label={muted ? "Unmute" : "Mute"}
          >
            {muted || volume === 0 ? <VolumeX className="size-5" /> : <Volume2 className="size-5" />}
          </button>
          <input
            type="range"
            min={0}
            max={1}
            step={0.05}
            value={muted ? 0 : volume}
            onChange={(e) => {
              const v = Number(e.target.value);
              setVolume(v);
              setMuted(v === 0);
            }}
            className="hidden w-24 accent-brand sm:block"
            aria-label="Volume"
          />
          <div className="ml-auto flex items-center gap-2">
            {next ? (
              <button
                type="button"
                onClick={() =>
                  void navigate({
                    to: "/watch/$id",
                    params: { id: title.id },
                    search: { e: next.id },
                  })
                }
                className="hidden h-11 items-center rounded-md px-3 text-sm text-fg hover:bg-fg/10 sm:inline-flex"
              >
                Next episode
              </button>
            ) : null}
            <button
              type="button"
              onClick={() => void toggleFs()}
              className="inline-flex size-11 items-center justify-center rounded-full text-fg hover:bg-fg/10"
              aria-label={fs ? "Exit fullscreen" : "Fullscreen"}
            >
              {fs ? <Minimize className="size-5" /> : <Maximize className="size-5" />}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
