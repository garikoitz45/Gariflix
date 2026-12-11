import { createContext, useContext, useEffect, useState, type ReactNode } from "react";

export type UserSource = {
  id: string;
  title: string;
  url: string;
};

type State = {
  list: string[];
  progress: Record<string, number>;
  sources: UserSource[];
};

const empty: State = { list: [], progress: {}, sources: [] };
const KEY = "gariflix.library.v1";

type Api = State & {
  ready: boolean;
  toggleList: (id: string) => void;
  inList: (id: string) => boolean;
  setProgress: (id: string, seconds: number) => void;
  addSource: (title: string, url: string) => string | null;
  removeSource: (id: string) => void;
};

const Ctx = createContext<Api | null>(null);

export function isPlayableUrl(raw: string): boolean {
  let url: URL;
  try {
    url = new URL(raw.trim());
  } catch {
    return false;
  }
  if (url.protocol !== "https:" && url.protocol !== "http:") return false;
  const path = url.pathname.toLowerCase();
  return path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".m3u8");
}

function isSource(value: unknown): value is UserSource {
  if (!value || typeof value !== "object") return false;
  const item = value as UserSource;
  return typeof item.id === "string" && typeof item.title === "string" && typeof item.url === "string" && isPlayableUrl(item.url);
}

export function LibraryProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<State>(empty);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    try {
      const raw = localStorage.getItem(KEY);
      if (raw) {
        const parsed = JSON.parse(raw) as Partial<State>;
        setState({
          list: Array.isArray(parsed.list) ? parsed.list.filter((id) => typeof id === "string") : [],
          progress: parsed.progress && typeof parsed.progress === "object" ? (parsed.progress as Record<string, number>) : {},
          sources: Array.isArray(parsed.sources) ? parsed.sources.filter(isSource) : [],
        });
      }
    } catch {
      /* ignore broken storage */
    }
    setReady(true);
  }, []);

  useEffect(() => {
    if (!ready) return;
    localStorage.setItem(KEY, JSON.stringify(state));
  }, [state, ready]);

  const api: Api = {
    ...state,
    ready,
    inList: (id) => state.list.includes(id),
    toggleList: (id) =>
      setState((current) => ({
        ...current,
        list: current.list.includes(id) ? current.list.filter((item) => item !== id) : [id, ...current.list],
      })),
    setProgress: (id, seconds) =>
      setState((current) => ({
        ...current,
        progress: { ...current.progress, [id]: seconds },
      })),
    addSource: (title, url) => {
      const name = title.trim();
      const href = url.trim();
      if (name.length < 1 || name.length > 80) return "Pon un título de hasta 80 caracteres.";
      if (!isPlayableUrl(href)) {
        return "Solo un enlace directo http(s) que termine en .mp4, .webm o .m3u8. Sin manifiestos ni magnet.";
      }
      const id = `mio-${Math.random().toString(36).slice(2, 10)}`;
      setState((current) => ({
        ...current,
        sources: [{ id, title: name, url: href }, ...current.sources],
      }));
      return null;
    },
    removeSource: (id) =>
      setState((current) => ({
        ...current,
        sources: current.sources.filter((item) => item.id !== id),
        list: current.list.filter((item) => item !== id),
      })),
  };

  return <Ctx.Provider value={api}>{children}</Ctx.Provider>;
}

export function useLibrary() {
  const ctx = useContext(Ctx);
  if (!ctx) throw new Error("LibraryProvider missing");
  return ctx;
}
