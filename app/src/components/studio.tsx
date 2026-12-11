import { useState } from "react";
import {
  Box,
  Check,
  ChevronLeft,
  Cpu,
  Download,
  FileUp,
  LoaderCircle,
  Smartphone,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { buildSignedApk, type BuiltApk } from "@/lib/apk-build";
import { formatBytes, formatStamp, parsePe, type PeReport } from "@/lib/pe";
import { buildSamplePe } from "@/lib/sample-pe";
import { cn } from "@/lib/utils";

const STEPS = ["Archivo", "Arquitectura", "Ficha", "APK"] as const;

function Field({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-lg border border-border bg-bg px-3 py-3">
      <p className="text-sm text-muted">{label}</p>
      <p className="mt-1 font-medium break-words">{value}</p>
    </div>
  );
}

export function Studio() {
  const [step, setStep] = useState(0);
  const [fileName, setFileName] = useState("");
  const [bytes, setBytes] = useState<Uint8Array | null>(null);
  const [report, setReport] = useState<PeReport | null>(null);
  const [bits, setBits] = useState<32 | 64>(64);
  const [appName, setAppName] = useState("Programa");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [built, setBuilt] = useState<BuiltApk | null>(null);

  function takeFile(name: string, data: Uint8Array) {
    const next = parsePe(data);
    const stem = name.replace(/\.exe$/i, "").replace(/[_-]+/g, " ").trim();
    setFileName(name);
    setBytes(data);
    setReport(next);
    setBits(next.bits ?? 64);
    setAppName(stem || "Programa");
    setBuilt(null);
    setError(next.ok ? "" : (next.error ?? "No es un ejecutable de Windows."));
  }

  async function onPick(file: File | undefined) {
    if (!file) return;
    const data = new Uint8Array(await file.arrayBuffer());
    takeFile(file.name, data);
  }

  async function compile() {
    if (!bytes || !report?.ok) return;
    setBusy(true);
    setError("");
    try {
      const result = await buildSignedApk({
        fileName,
        bytes,
        appName,
        bits,
        report,
      });
      setBuilt(result);
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo crear el APK.");
    } finally {
      setBusy(false);
    }
  }

  function save() {
    if (!built) return;
    const copy = new Uint8Array(built.bytes);
    const url = URL.createObjectURL(
      new Blob([copy], { type: "application/vnd.android.package-archive" }),
    );
    const link = document.createElement("a");
    link.href = url;
    link.download = built.downloadName;
    link.click();
    URL.revokeObjectURL(url);
  }

  const ready = Boolean(report?.ok && bytes);
  const heavy = (bytes?.length ?? 0) > 40 * 1024 * 1024;

  return (
    <main className="min-h-screen bg-bg text-fg">
      <div className="mx-auto flex min-h-screen w-full max-w-3xl flex-col px-4 py-6">
        <header className="flex items-start justify-between gap-4">
          <div>
            <p className="font-mono text-sm text-primary">Arch · Debian · Android</p>
            <h1 className="mt-1 text-3xl font-semibold tracking-tight">EXE2APK</h1>
            <p className="mt-2 max-w-xl text-muted">
              Elige el ejecutable, la arquitectura y genera un APK firmado que se instala y se abre.
            </p>
          </div>
          <Smartphone className="mt-1 size-8 shrink-0 text-primary" aria-hidden />
        </header>

        <ol className="mt-6 grid grid-cols-4 gap-2">
          {STEPS.map((label, index) => {
            const active = index === step;
            const done = index < step;
            return (
              <li key={label}>
                <button
                  type="button"
                  disabled={index > 0 && !ready}
                  onClick={() => ready && setStep(index)}
                  className={cn(
                    "flex h-12 w-full items-center justify-center rounded-lg border px-2 text-sm font-medium",
                    active && "border-primary bg-primary text-primary-fg",
                    !active && done && "border-border bg-surface text-fg",
                    !active && !done && "border-border bg-bg text-muted",
                  )}
                >
                  <span className="font-mono">{done ? <Check className="size-4" /> : `0${index + 1}`}</span>
                  <span className="ml-2 hidden sm:inline">{label}</span>
                </button>
              </li>
            );
          })}
        </ol>

        <section className="mt-6 flex-1">
          {step === 0 && (
            <div className="space-y-4">
              <label
                className="flex min-h-52 cursor-pointer flex-col items-center justify-center gap-3 rounded-lg border border-dashed border-border bg-surface px-4 py-8 text-center"
                onDragOver={(event) => event.preventDefault()}
                onDrop={(event) => {
                  event.preventDefault();
                  void onPick(event.dataTransfer.files[0]);
                }}
              >
                <FileUp className="size-8 text-primary" aria-hidden />
                <span className="text-lg font-medium">Suelta el .exe o tócalo para elegirlo</span>
                <span className="max-w-sm text-muted">
                  Se lee en este dispositivo. El APK se firma aquí, sin servidor.
                </span>
                <input
                  type="file"
                  accept=".exe,application/octet-stream,application/vnd.microsoft.portable-executable"
                  className="sr-only"
                  onChange={(event) => void onPick(event.target.files?.[0])}
                />
              </label>
              <Button
                type="button"
                variant="surface"
                className="w-full"
                onClick={() => takeFile("demo-ventana.exe", buildSamplePe())}
              >
                <Box className="size-5" />
                Probar con un ejecutable de ejemplo
              </Button>
              {report && (
                <div className="rounded-lg border border-border bg-surface p-4">
                  <p className="font-medium break-words">{fileName}</p>
                  <p className="mt-1 text-muted">
                    {formatBytes(report.size)}
                    {report.ok ? ` · ${report.bits} bits · ${report.subsystem}` : ""}
                  </p>
                  {!report.ok && <p className="mt-3 text-accent">{report.error}</p>}
                  {heavy && report.ok && (
                    <p className="mt-3 text-accent">
                      Archivo grande. Generar el APK puede tardar y gastar memoria.
                    </p>
                  )}
                </div>
              )}
            </div>
          )}

          {step === 1 && report?.ok && (
            <div className="space-y-4">
              <div>
                <h2 className="text-xl font-semibold">Arquitectura del ejecutable</h2>
                <p className="mt-1 text-muted">
                  Detectada: {report.bits ? `${report.bits} bits` : "no indicada"} · {report.machine}. Puedes
                  corregirla si el binario es mixto.
                </p>
              </div>
              <div className="grid gap-3 sm:grid-cols-2">
                {([32, 64] as const).map((option) => (
                  <button
                    key={option}
                    type="button"
                    onClick={() => setBits(option)}
                    className={cn(
                      "rounded-lg border px-4 py-5 text-left",
                      bits === option ? "border-primary bg-surface" : "border-border bg-bg",
                    )}
                  >
                    <Cpu className="size-5 text-primary" aria-hidden />
                    <p className="mt-3 text-lg font-semibold">{option} bits</p>
                    <p className="mt-1 text-muted">
                      {option === 64 ? "amd64, el caso habitual." : "i386 y programas antiguos."}
                    </p>
                  </button>
                ))}
              </div>
              <div className="grid gap-3 sm:grid-cols-2">
                <Field label="Tipo" value={report.subsystem} />
                <Field label="Fecha de cabecera" value={formatStamp(report.timestamp)} />
                <Field label=".NET" value={report.isDotNet ? "Sí, hace falta runtime" : "No"} />
                <Field label="Entrada" value={`0x${report.entryPoint.toString(16)}`} />
              </div>
              {report.imports.length > 0 && (
                <div>
                  <p className="mb-2 text-sm text-muted">Bibliotecas</p>
                  <ul className="flex flex-wrap gap-2">
                    {report.imports.map((dll) => (
                      <li key={dll} className="rounded-lg bg-surface-2 px-3 py-2 font-mono text-sm">
                        {dll}
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          )}

          {step === 2 && report?.ok && (
            <div className="space-y-4">
              <div>
                <h2 className="text-xl font-semibold">Ficha de la aplicación</h2>
                <p className="mt-1 text-muted">
                  Este nombre aparece en el cajón de Android. Cada ejecutable recibe su propio paquete, así no se
                  pisan al instalarlos.
                </p>
              </div>
              <label className="block">
                <span className="text-sm text-muted">Nombre visible</span>
                <input
                  value={appName}
                  maxLength={24}
                  onChange={(event) => {
                    setAppName(event.target.value);
                    setBuilt(null);
                  }}
                  className="mt-2 h-12 w-full rounded-lg border border-border bg-surface px-3 text-fg outline-none focus:border-primary"
                />
              </label>
              <Field label="Ejecutable dentro del APK" value={fileName} />
              <Field label="Arquitectura elegida" value={`${bits} bits`} />
            </div>
          )}

          {step === 3 && report?.ok && (
            <div className="space-y-4">
              <div>
                <h2 className="text-xl font-semibold">{built ? "APK listo" : "Crear el APK"}</h2>
                <p className="mt-1 text-muted">
                  Sale firmado, con el ejecutable dentro. Al abrirlo en el teléfono extrae el archivo y puedes
                  pasarlo a Winlator o Wine con «Abrir con otra app».
                </p>
              </div>
              <div className="grid gap-3 sm:grid-cols-2">
                <Field label="Aplicación" value={built?.launcherName || appName || "Programa"} />
                <Field label="Paquete" value={built?.packageId || "Se asigna al firmar"} />
                <Field label="Arquitectura" value={`${bits} bits`} />
                <Field label="Peso del EXE" value={formatBytes(report.size)} />
              </div>
              {built && (
                <div className="rounded-lg border border-primary bg-surface p-4">
                  <p className="font-medium">Instálalo como cualquier APK.</p>
                  <p className="mt-2 text-muted">
                    Si Android pide permiso, permite orígenes desconocidos. Dentro de la app verás la ruta del
                    ejecutable, copiarla y abrirlo con otra aplicación.
                  </p>
                  <p className="mt-3 font-mono text-sm text-primary">{built.downloadName}</p>
                </div>
              )}
              {error && <p className="text-accent">{error}</p>}
            </div>
          )}
        </section>

        <div className="mt-6 flex gap-3">
          {step > 0 && (
            <Button type="button" variant="surface" onClick={() => setStep((value) => value - 1)} disabled={busy}>
              <ChevronLeft className="size-5" />
              Atrás
            </Button>
          )}
          {step < 3 && (
            <Button
              type="button"
              className="flex-1"
              disabled={!ready}
              onClick={() => setStep((value) => value + 1)}
            >
              Continuar
            </Button>
          )}
          {step === 3 && !built && (
            <Button type="button" className="flex-1" disabled={!ready || busy} onClick={() => void compile()}>
              {busy ? <LoaderCircle className="size-5 animate-spin" /> : <Smartphone className="size-5" />}
              {busy ? "Firmando" : "Crear APK"}
            </Button>
          )}
          {step === 3 && built && (
            <Button type="button" className="flex-1" onClick={save}>
              <Download className="size-5" />
              Descargar APK
            </Button>
          )}
        </div>
      </div>
    </main>
  );
}
