import { useRef } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { TitleCard } from "@/components/title-card";
import type { Title } from "@/lib/catalog";
import { useProgressList } from "@/lib/store";

export function Row({
  title,
  titles,
  ranked,
}: {
  title: string;
  titles: Title[];
  ranked?: boolean;
}) {
  const scroller = useRef<HTMLDivElement>(null);
  const entries = useProgressList();

  if (!titles.length) return null;

  function scrollByDir(dir: -1 | 1) {
    const el = scroller.current;
    if (!el) return;
    el.scrollBy({ left: dir * el.clientWidth * 0.86, behavior: "smooth" });
  }

  return (
    <section className="relative py-4 md:py-5">
      <div className="flex items-baseline justify-between px-4 md:px-12">
        <h2 className="font-display text-lg font-medium tracking-tight text-fg md:text-xl">{title}</h2>
        <div className="hidden gap-1 md:flex">
          <button
            type="button"
            aria-label={`Scroll ${title} left`}
            onClick={() => scrollByDir(-1)}
            className="inline-flex size-9 items-center justify-center rounded-full text-muted transition-colors duration-[var(--motion-quick)] hover:bg-fg/10 hover:text-fg"
          >
            <ChevronLeft className="size-5" />
          </button>
          <button
            type="button"
            aria-label={`Scroll ${title} right`}
            onClick={() => scrollByDir(1)}
            className="inline-flex size-9 items-center justify-center rounded-full text-muted transition-colors duration-[var(--motion-quick)] hover:bg-fg/10 hover:text-fg"
          >
            <ChevronRight className="size-5" />
          </button>
        </div>
      </div>
      <div
        ref={scroller}
        className="scrollbar-none mt-3 flex gap-3 overflow-x-auto px-4 pb-2 pt-1 md:gap-4 md:px-12"
      >
        {titles.map((t, i) => {
          const p = entries.find((e) => e.titleId === t.id);
          const ratio = p && p.duration > 0 ? p.seconds / p.duration : undefined;
          return (
            <TitleCard key={t.id} title={t} rank={ranked ? i + 1 : undefined} progress={ratio} />
          );
        })}
      </div>
    </section>
  );
}
