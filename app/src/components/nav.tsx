import { useEffect, useState } from "react";
import { Link, useNavigate, useRouterState } from "@tanstack/react-router";
import { Search } from "lucide-react";
import { Logo } from "@/components/logo";
import { ProfileAvatar } from "@/components/profile-gate";
import { useActiveProfile, useFlix } from "@/lib/store";
import { cn } from "@/lib/utils";

export function Nav() {
  const [solid, setSolid] = useState(false);
  const [menu, setMenu] = useState(false);
  const pathname = useRouterState({ select: (s) => s.location.pathname });
  const view = useRouterState({
    select: (s) => (s.location.search as { view?: string }).view,
  });
  const profiles = useFlix((s) => s.profiles);
  const profile = useActiveProfile();
  const selectProfile = useFlix((s) => s.selectProfile);
  const clearProfile = useFlix((s) => s.clearProfile);
  const setSearchOpen = useFlix((s) => s.setSearchOpen);
  const navigate = useNavigate();

  useEffect(() => {
    function onScroll() {
      setSolid(window.scrollY > 24);
    }
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  const homeActive = pathname === "/" && !view;
  const seriesActive = pathname === "/" && view === "series";
  const filmsActive = pathname === "/" && view === "films";
  const listActive = pathname === "/my-list";

  return (
    <header
      className={cn(
        "fixed inset-x-0 top-0 z-50 transition-[background-color,box-shadow] duration-[var(--motion-fast)] ease-[var(--ease-out)]",
        solid
          ? "bg-bg/95 shadow-[var(--shadow-border)] backdrop-blur-md"
          : "bg-gradient-to-b from-bg/80 to-transparent",
      )}
    >
      <div className="flex h-16 items-center gap-3 px-4 md:h-[4.25rem] md:gap-8 md:px-12">
        <Link to="/" search={{ view: undefined }} aria-label="Elgariflix home">
          <Logo className="text-xl md:text-2xl" />
        </Link>
        <nav className="hidden items-center gap-5 md:flex">
          <Link
            to="/"
            search={{ view: undefined }}
            className={cn(
              "text-sm transition-colors duration-[var(--motion-quick)]",
              homeActive ? "font-medium text-fg" : "text-muted hover:text-fg",
            )}
          >
            Home
          </Link>
          <Link
            to="/"
            search={{ view: "series" }}
            className={cn(
              "text-sm transition-colors duration-[var(--motion-quick)]",
              seriesActive ? "font-medium text-fg" : "text-muted hover:text-fg",
            )}
          >
            Series
          </Link>
          <Link
            to="/"
            search={{ view: "films" }}
            className={cn(
              "text-sm transition-colors duration-[var(--motion-quick)]",
              filmsActive ? "font-medium text-fg" : "text-muted hover:text-fg",
            )}
          >
            Films
          </Link>
          <Link
            to="/my-list"
            className={cn(
              "text-sm transition-colors duration-[var(--motion-quick)]",
              listActive ? "font-medium text-fg" : "text-muted hover:text-fg",
            )}
          >
            My List
          </Link>
        </nav>
        <div className="ml-auto flex items-center gap-1.5">
          <button
            type="button"
            onClick={() => setSearchOpen(true)}
            className="inline-flex size-11 items-center justify-center rounded-full text-fg transition-colors duration-[var(--motion-quick)] hover:bg-fg/10"
            aria-label="Search"
          >
            <Search className="size-5" />
          </button>
          {profile ? (
            <div className="relative">
              <button
                type="button"
                onClick={() => setMenu((v) => !v)}
                className="inline-flex size-11 items-center justify-center"
                aria-expanded={menu}
                aria-haspopup="menu"
                aria-label="Profiles"
              >
                <ProfileAvatar profile={profile} className="size-8 text-sm" />
              </button>
              {menu ? (
                <div
                  role="menu"
                  className="absolute right-0 top-12 w-52 overflow-hidden rounded-lg bg-surface p-1.5 shadow-[var(--shadow-border)]"
                >
                  {profiles.map((p) => (
                    <button
                      key={p.id}
                      type="button"
                      role="menuitem"
                      onClick={() => {
                        selectProfile(p.id);
                        setMenu(false);
                        void navigate({ to: "/" });
                      }}
                      className={cn(
                        "flex w-full items-center gap-3 rounded-md px-2 py-2 text-left text-sm transition-colors duration-[var(--motion-quick)] hover:bg-fg/10",
                        p.id === profile.id ? "text-fg" : "text-muted",
                      )}
                    >
                      <ProfileAvatar profile={p} className="size-8 text-sm" />
                      {p.name}
                    </button>
                  ))}
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      setMenu(false);
                      clearProfile();
                    }}
                    className="mt-1 w-full rounded-md px-2 py-2 text-left text-sm text-muted hover:bg-fg/10 hover:text-fg"
                  >
                    Switch profiles
                  </button>
                </div>
              ) : null}
            </div>
          ) : null}
        </div>
      </div>
      <nav className="flex gap-4 overflow-x-auto px-4 pb-3 scrollbar-none md:hidden">
        <Link
          to="/"
          search={{ view: undefined }}
          className={cn("shrink-0 text-sm", homeActive ? "font-medium text-fg" : "text-muted")}
        >
          Home
        </Link>
        <Link
          to="/"
          search={{ view: "series" }}
          className={cn("shrink-0 text-sm", seriesActive ? "font-medium text-fg" : "text-muted")}
        >
          Series
        </Link>
        <Link
          to="/"
          search={{ view: "films" }}
          className={cn("shrink-0 text-sm", filmsActive ? "font-medium text-fg" : "text-muted")}
        >
          Films
        </Link>
        <Link
          to="/my-list"
          className={cn("shrink-0 text-sm", listActive ? "font-medium text-fg" : "text-muted")}
        >
          My List
        </Link>
      </nav>
    </header>
  );
}
