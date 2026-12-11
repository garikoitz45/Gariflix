import { create } from "zustand";
import { createJSONStorage, persist } from "zustand/middleware";
import { getTitle, kidsSafe, originals, type Title } from "@/lib/catalog";

export type Tone = "ember" | "sage" | "sky" | "gold";

export type Profile = { id: string; name: string; tone: Tone; kids: boolean };

export type ProgressEntry = {
  titleId: string;
  episodeId?: string;
  seconds: number;
  duration: number;
  updatedAt: number;
};

export const TONE_CLASS: Record<Tone, string> = {
  ember: "bg-brand text-fg",
  sage: "bg-[#3f6b57] text-fg",
  sky: "bg-[#3b5a7a] text-fg",
  gold: "bg-[#b8892b] text-bg",
};

export const DEFAULT_PROFILES: Profile[] = [
  { id: "p-gari", name: "Gari", tone: "ember", kids: false },
  { id: "p-guest", name: "Guest", tone: "sky", kids: false },
  { id: "p-kids", name: "Kids", tone: "gold", kids: true },
];

type FlixState = {
  profiles: Profile[];
  activeProfileId: string | null;
  lists: Record<string, string[]>;
  progress: Record<string, ProgressEntry[]>;
  searchOpen: boolean;
  searchQuery: string;
  selectProfile: (id: string) => void;
  clearProfile: () => void;
  toggleList: (titleId: string) => void;
  saveProgress: (p: Omit<ProgressEntry, "updatedAt">) => void;
  setSearchOpen: (open: boolean) => void;
  setSearchQuery: (q: string) => void;
};

export const useFlix = create<FlixState>()(
  persist(
    (set, get) => ({
      profiles: DEFAULT_PROFILES,
      activeProfileId: null,
      lists: {},
      progress: {},
      searchOpen: false,
      searchQuery: "",
      selectProfile: (id) => set({ activeProfileId: id }),
      clearProfile: () => set({ activeProfileId: null, searchOpen: false, searchQuery: "" }),
      toggleList: (titleId) => {
        const pid = get().activeProfileId;
        if (!pid) return;
        const cur = get().lists[pid] ?? [];
        const next = cur.includes(titleId) ? cur.filter((x) => x !== titleId) : [titleId, ...cur];
        set({ lists: { ...get().lists, [pid]: next } });
      },
      saveProgress: (p) => {
        const pid = get().activeProfileId;
        if (!pid || !Number.isFinite(p.seconds) || !Number.isFinite(p.duration)) return;
        const cur = get().progress[pid] ?? [];
        const rest = cur.filter((e) => !(e.titleId === p.titleId && e.episodeId === p.episodeId));
        const entry: ProgressEntry = { ...p, updatedAt: Date.now() };
        set({ progress: { ...get().progress, [pid]: [entry, ...rest] } });
      },
      setSearchOpen: (searchOpen) => set(searchOpen ? { searchOpen } : { searchOpen, searchQuery: "" }),
      setSearchQuery: (searchQuery) => set({ searchQuery }),
    }),
    {
      name: "elgariflix:v1",
      storage: createJSONStorage(() => localStorage),
      skipHydration: true,
      partialize: (s) => ({
        activeProfileId: s.activeProfileId,
        lists: s.lists,
        progress: s.progress,
      }),
    },
  ),
);

const EMPTY_IDS: string[] = [];
const EMPTY_PROGRESS: ProgressEntry[] = [];

export function useActiveProfile(): Profile | undefined {
  return useFlix((s) => s.profiles.find((p) => p.id === s.activeProfileId));
}

export function useListIds(): string[] {
  return useFlix((s) => (s.activeProfileId ? s.lists[s.activeProfileId] : undefined) ?? EMPTY_IDS);
}

export function useInList(titleId: string): boolean {
  return useFlix((s) =>
    s.activeProfileId ? (s.lists[s.activeProfileId]?.includes(titleId) ?? false) : false,
  );
}

export function useProgressList(): ProgressEntry[] {
  return useFlix(
    (s) => (s.activeProfileId ? s.progress[s.activeProfileId] : undefined) ?? EMPTY_PROGRESS,
  );
}

/** Con episodeId: ese episodio. Sin él: la entrada más reciente del título. */
export function useTitleProgress(titleId: string, episodeId?: string): ProgressEntry | undefined {
  return useFlix((s) => {
    const list = (s.activeProfileId ? s.progress[s.activeProfileId] : undefined) ?? EMPTY_PROGRESS;
    const mine = list.filter((e) => e.titleId === titleId);
    if (episodeId) return mine.find((e) => e.episodeId === episodeId);
    return mine.reduce<ProgressEntry | undefined>(
      (best, e) => (!best || e.updatedAt > best.updatedAt ? e : best),
      undefined,
    );
  });
}

/** Catálogo permitido para el perfil activo (no es un hook). */
export function visibleCatalog(): Title[] {
  const s = useFlix.getState();
  const kids = s.profiles.find((p) => p.id === s.activeProfileId)?.kids;
  return kids ? kidsSafe() : originals();
}

export { getTitle };
