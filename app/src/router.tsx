import { createRouter } from "@tanstack/react-router";
import { AppErrorComponent } from "@/lib/error-component";
import { routeTree } from "./routeTree.gen";

function NotFound() {
  return (
    <main className="flex min-h-dvh flex-col items-center justify-center bg-bg px-6 text-center text-fg">
      <p className="text-sm uppercase tracking-[0.18em] text-brand">Elgariflix</p>
      <h1 className="mt-3 font-display text-3xl font-medium">That title is not in the house</h1>
      <p className="mt-2 max-w-md text-sm text-muted">The catalog moved, or the link is wrong.</p>
      <a href="/" className="mt-8 inline-flex h-11 items-center rounded-md bg-primary px-5 text-sm font-medium text-primary-fg">
        Back to browse
      </a>
    </main>
  );
}

export function getRouter() {
  return createRouter({
    routeTree,
    defaultErrorComponent: AppErrorComponent,
    defaultNotFoundComponent: NotFound,
  });
}
