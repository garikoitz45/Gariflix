import { useEffect, useState, type ReactNode } from "react";
import { Nav } from "@/components/nav";
import { ProfileGate } from "@/components/profile-gate";
import { SearchOverlay } from "@/components/search-overlay";
import { Logo } from "@/components/logo";
import { useFlix } from "@/lib/store";

export function AppShell({ children, cinema }: { children: ReactNode; cinema?: boolean }) {
  const [ready, setReady] = useState(false);
  const activeProfileId = useFlix((s) => s.activeProfileId);

  useEffect(() => {
    let done = false;
    const finish = () => {
      if (done) return;
      done = true;
      setReady(true);
    };
    const unsub = useFlix.persist.onFinishHydration(finish);
    void useFlix.persist.rehydrate().then(finish);
    if (useFlix.persist.hasHydrated()) finish();
    const t = window.setTimeout(finish, 120);
    return () => {
      unsub();
      window.clearTimeout(t);
    };
  }, []);

  if (!ready) {
    return (
      <div className="flex min-h-dvh items-center justify-center bg-bg">
        <Logo className="text-3xl md:text-4xl" />
      </div>
    );
  }

  if (!activeProfileId) return <ProfileGate />;

  if (cinema) {
    return (
      <>
        {children}
        <SearchOverlay />
      </>
    );
  }

  return (
    <div className="min-h-dvh bg-bg">
      <Nav />
      {children}
      <SearchOverlay />
    </div>
  );
}
