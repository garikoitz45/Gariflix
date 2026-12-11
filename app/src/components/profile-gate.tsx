import { Logo } from "@/components/logo";
import { TONE_CLASS, useFlix, type Profile } from "@/lib/store";
import { cn } from "@/lib/utils";

function Avatar({ profile, className }: { profile: Profile; className?: string }) {
  return (
    <span
      className={cn(
        "flex items-center justify-center rounded-md font-display font-medium leading-none",
        TONE_CLASS[profile.tone],
        className,
      )}
      aria-hidden
    >
      {profile.name.slice(0, 1)}
    </span>
  );
}

export function ProfileGate() {
  const profiles = useFlix((s) => s.profiles);
  const selectProfile = useFlix((s) => s.selectProfile);

  return (
    <div className="flex min-h-dvh flex-col items-center justify-center bg-bg px-5 py-16">
      <Logo className="mb-10 text-3xl md:text-4xl" />
      <h1 className="font-display text-2xl font-medium tracking-tight text-fg md:text-4xl">
        Who is watching?
      </h1>
      <p className="mt-3 max-w-md text-center text-sm text-muted">
        Pick a profile. Lists and progress stay on this device.
      </p>
      <ul className="mt-12 flex flex-wrap items-start justify-center gap-6 md:gap-8">
        {profiles.map((p) => (
          <li key={p.id}>
            <button
              type="button"
              onClick={() => selectProfile(p.id)}
              className="group flex w-24 flex-col items-center gap-3 md:w-28"
            >
              <Avatar
                profile={p}
                className="size-24 text-4xl shadow-[var(--shadow-border)] transition-[transform,box-shadow] duration-[var(--motion-fast)] ease-[var(--ease-smooth-out)] group-hover:scale-[1.04] group-hover:shadow-[var(--shadow-border-hover)] md:size-28 md:text-5xl"
              />
              <span className="text-sm font-medium text-muted transition-colors duration-[var(--motion-quick)] group-hover:text-fg">
                {p.name}
              </span>
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}

export function ProfileAvatar({
  profile,
  className,
}: {
  profile: Profile;
  className?: string;
}) {
  return <Avatar profile={profile} className={className} />;
}
