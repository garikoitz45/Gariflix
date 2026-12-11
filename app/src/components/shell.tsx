import { Link, useRouterState } from "@tanstack/react-router";
import { Clapperboard, Compass, Home, List, Plus, Search } from "lucide-react";
import type { ReactNode } from "react";

const links = [
  { to: "/", label: "Inicio", icon: Home },
  { to: "/explorar", label: "Explorar", icon: Compass },
  { to: "/lista", label: "Mi lista", icon: List },
  { to: "/fuentes", label: "Fuentes", icon: Plus },
] as const;

export function Shell({ children }: { children: ReactNode }) {
  const path = useRouterState({ select: (state) => state.location.pathname });
  const watching = path.startsWith("/ver");
  const home = path === "/";

  return (
    <div className="min-h-svh bg-bg text-fg">
      <header
        className={`z-30 ${home ? "absolute inset-x-0 top-0 bg-linear-to-b from-bg to-transparent" : "sticky top-0 border-b border-border/80 bg-bg/90 backdrop-blur"}`}
      >
        <div className="mx-auto flex h-16 max-w-6xl items-center gap-6 px-4">
          <Link to="/" className="flex items-center gap-2 font-display text-2xl tracking-tight">
            <Clapperboard className="size-6 text-primary" aria-hidden />
            Gariflix
          </Link>
          <nav className="hidden items-center gap-1 md:flex">
            {links.map((item) => {
              const active = path === item.to;
              return (
                <Link
                  key={item.to}
                  to={item.to}
                  className={`rounded-full px-3 py-2 text-sm ${active ? "bg-elevated text-fg" : "text-muted"}`}
                >
                  {item.label}
                </Link>
              );
            })}
          </nav>
          <Link to="/explorar" aria-label="Buscar" className="ml-auto flex size-11 items-center justify-center md:hidden">
            <Search className="size-6" />
          </Link>
        </div>
      </header>
      <main className={`mx-auto max-w-6xl px-4 ${watching ? "pt-0 pb-8 md:pt-6 md:pb-10" : home ? "pt-0 pb-28 md:pt-6 md:pb-10" : "pt-4 pb-28 md:pt-6 md:pb-10"}`}>
        {children}
      </main>
      <nav className={`dock fixed inset-x-0 bottom-0 z-20 border-t border-border bg-bg md:hidden ${watching ? "hidden" : ""}`}>
        <ul className="grid grid-cols-4">
          {links.map((item) => {
            const Icon = item.icon;
            const active = path === item.to;
            return (
              <li key={item.to} className="relative">
                {active && <span className="absolute inset-x-5 top-0 h-0.5 bg-primary" />}
                <Link
                  to={item.to}
                  className={`flex min-h-16 flex-col items-center justify-center gap-1 text-xs ${active ? "text-fg" : "text-muted"}`}
                >
                  <Icon className="size-5" aria-hidden />
                  {item.label}
                </Link>
              </li>
            );
          })}
        </ul>
      </nav>
    </div>
  );
}
