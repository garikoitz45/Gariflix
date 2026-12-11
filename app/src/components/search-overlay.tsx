import { useEffect, useMemo, useRef } from "react";
import { X } from "lucide-react";
import { TitleCard } from "@/components/title-card";
import { searchCatalog } from "@/lib/catalog";
import { useFlix, visibleCatalog } from "@/lib/store";

export function SearchOverlay() {
  const open = useFlix((s) => s.searchOpen);
  const query = useFlix((s) => s.searchQuery);
  const setSearchOpen = useFlix((s) => s.setSearchOpen);
  const setSearchQuery = useFlix((s) => s.setSearchQuery);
  const inputRef = useRef<HTMLInputElement>(null);
  const allowed = useMemo(() => new Set(visibleCatalog().map((t) => t.id)), [open]);
  const results = useMemo(() => {
    const hits = query.trim() ? searchCatalog(query) : visibleCatalog();
    return hits.filter((t) => allowed.has(t.id));
  }, [query, allowed]);

  useEffect(() => {
    if (!open) return;
    const t = window.setTimeout(() => inputRef.current?.focus(), 40);
    function onKey(e: KeyboardEvent) {
      if (e.key === "Escape") setSearchOpen(false);
    }
    window.addEventListener("keydown", onKey);
    return () => {
      window.clearTimeout(t);
      window.removeEventListener("keydown", onKey);
    };
  }, [open, setSearchOpen]);

  if (!open) return null;

  return (
    <div className="fixed inset-0 z-[60] overflow-y-auto bg-bg/96 backdrop-blur-sm">
      <div className="mx-auto max-w-6xl px-4 pb-16 pt-6 md:px-12">
        <div className="flex items-center gap-3">
          <label className="sr-only" htmlFor="flix-search">
            Search titles
          </label>
          <input
            id="flix-search"
            ref={inputRef}
            value={query}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Titles, people, genres"
            className="h-12 flex-1 rounded-md bg-surface px-4 text-base text-fg shadow-[var(--shadow-border)] outline-none placeholder:text-subtle focus:shadow-[var(--shadow-border-hover)]"
          />
          <button
            type="button"
            onClick={() => setSearchOpen(false)}
            className="inline-flex size-11 items-center justify-center rounded-full text-fg hover:bg-fg/10"
            aria-label="Close search"
          >
            <X className="size-5" />
          </button>
        </div>
        <p className="mt-6 text-sm text-muted">
          {query.trim()
            ? results.length
              ? `${results.length} title${results.length === 1 ? "" : "s"}`
              : "No titles match that search"
            : "Browse the house"}
        </p>
        <div className="mt-4 grid grid-cols-2 gap-x-3 gap-y-8 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5">
          {results.map((t) => (
            <div key={t.id} onClick={() => setSearchOpen(false)}>
              <TitleCard title={t} />
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
