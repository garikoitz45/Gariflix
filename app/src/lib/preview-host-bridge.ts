import type { AnyRoute } from "@tanstack/react-router";

type BridgeOptions = {
  navigate: (path: string) => void;
  getRoutePaths: () => string[];
};

/** No-op fuera del preview embebido: devuelve una función de limpieza vacía. */
export function installPreviewHostBridge(opts: BridgeOptions): () => void {
  if (typeof window === "undefined" || window.parent === window) return () => {};
  function onMessage(ev: MessageEvent) {
    const d = ev.data as { type?: string; path?: string } | null;
    if (d?.type === "navigate" && typeof d.path === "string") opts.navigate(d.path);
    if (d?.type === "get-routes") {
      ev.source?.postMessage({ type: "routes", paths: opts.getRoutePaths() }, { targetOrigin: "*" });
    }
  }
  window.addEventListener("message", onMessage);
  return () => window.removeEventListener("message", onMessage);
}

export function collectRoutePathsFromTree(tree: AnyRoute): string[] {
  const out = new Set<string>();
  const walk = (r: AnyRoute) => {
    const p = (r as { fullPath?: string }).fullPath;
    if (p) out.add(p);
    const kids = (r as { children?: unknown }).children;
    const list = Array.isArray(kids) ? kids : kids ? Object.values(kids as object) : [];
    for (const c of list) walk(c as AnyRoute);
  };
  walk(tree);
  return [...out];
}
