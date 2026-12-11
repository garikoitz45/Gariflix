import { ApkSigner, SigningKey } from "apk_sign_ts/browser";
import { DEBUG_CERT, DEBUG_KEY } from "@/lib/debug-key";
import type { PeReport } from "@/lib/pe";
import { SHELL_ARSC, SHELL_DEX, SHELL_MANIFEST } from "@/lib/shell-bytes";
import { zipStore } from "@/lib/zip-store";

const TOKEN = "zzqqww88";
const LABEL = "########################";

export type ApkRequest = {
  fileName: string;
  bytes: Uint8Array;
  appName: string;
  bits: 32 | 64;
  report: PeReport;
};

export type BuiltApk = {
  bytes: Uint8Array;
  downloadName: string;
  packageId: string;
  launcherName: string;
};

function b64decode(value: string): Uint8Array {
  const clean = value.replace(/\s+/g, "");
  const bin = atob(clean);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function encodeUtf16Le(value: string): Uint8Array {
  const out = new Uint8Array(value.length * 2);
  const view = new DataView(out.buffer);
  for (let i = 0; i < value.length; i++) view.setUint16(i * 2, value.charCodeAt(i), true);
  return out;
}

function patch(data: Uint8Array, from: Uint8Array, to: Uint8Array): number {
  if (from.length !== to.length || from.length === 0) {
    throw new Error("El parche del APK no coincide en tamaño.");
  }
  let count = 0;
  outer: for (let i = 0; i + from.length <= data.length; i++) {
    for (let j = 0; j < from.length; j++) {
      if (data[i + j] !== from[j]) continue outer;
    }
    data.set(to, i);
    count++;
    i += from.length - 1;
  }
  return count;
}

function packageToken(fileName: string, bytes: Uint8Array): string {
  let hash = 2166136261;
  for (let i = 0; i < fileName.length; i++) {
    hash ^= fileName.charCodeAt(i);
    hash = Math.imul(hash, 16777619);
  }
  const step = Math.max(1, Math.floor(bytes.length / 24000));
  for (let i = 0; i < bytes.length; i += step) {
    hash ^= bytes[i];
    hash = Math.imul(hash, 16777619);
  }
  hash ^= bytes.length;
  return (hash >>> 0).toString(16).padStart(8, "0").slice(0, 8);
}

export function safeExeName(fileName: string): string {
  const base = fileName.replace(/[^A-Za-z0-9._-]+/g, "_").replace(/^\.+/, "");
  const trimmed = (base || "programa.exe").slice(0, 64);
  return trimmed.toLowerCase().endsWith(".exe") ? trimmed : `${trimmed}.exe`;
}

export function launcherName(appName: string): string {
  const clean = appName.replace(/[\u0000-\u001f]/g, " ").replace(/\s+/g, " ").trim();
  const cut = [...clean].slice(0, LABEL.length).join("");
  return (cut || "EXE2APK").padEnd(LABEL.length, " ");
}

function detailFor(report: PeReport, bits: 32 | 64): string {
  const imports = report.imports.slice(0, 6).join(", ");
  const runtime = report.isDotNet
    ? "Lleva .NET: en el móvil ábrelo con Winlator o Wine, que sí pueden cargar ese runtime."
    : "Android instala esta app. El programa de Windows se abre con Winlator, Wine o el explorador desde el botón de compartir.";
  return [
    `${report.subsystem} · ${report.machine}`,
    imports ? `Bibliotecas: ${imports}` : "Sin importaciones visibles en la cabecera.",
    `Empaquetado como ${bits} bits.`,
    runtime,
  ].join("\n");
}

let signerInstance: ApkSigner | null = null;

function signer(): ApkSigner {
  signerInstance ??= new ApkSigner({
    signingKey: SigningKey.fromPEM(DEBUG_KEY, DEBUG_CERT),
  });
  return signerInstance;
}

export async function buildSignedApk(request: ApkRequest): Promise<BuiltApk> {
  if (!request.report.ok) throw new Error(request.report.error ?? "El ejecutable no es válido.");
  if (request.bytes.length > 80 * 1024 * 1024) {
    throw new Error("El ejecutable pasa de 80 MB. Esta vista no puede meterlo entero en el APK.");
  }

  const id = packageToken(request.fileName, request.bytes);
  const manifest = b64decode(SHELL_MANIFEST);
  const dex = b64decode(SHELL_DEX);
  const arsc = b64decode(SHELL_ARSC);
  const tokenHits =
    patch(dex, new TextEncoder().encode(TOKEN), new TextEncoder().encode(id)) +
    patch(manifest, encodeUtf16Le(TOKEN), encodeUtf16Le(id));
  if (tokenHits !== 3) throw new Error("La plantilla del APK no encaja. No se ha generado un paquete a medias.");

  const label = launcherName(request.appName);
  const labelHits = patch(manifest, encodeUtf16Le(LABEL), encodeUtf16Le(label));
  if (labelHits !== 1) throw new Error("No se pudo escribir el nombre de la aplicación.");

  const assetName = safeExeName(request.fileName);
  const meta = {
    name: label.trim(),
    file: assetName,
    bits: String(request.bits),
    detail: detailFor(request.report, request.bits),
  };
  const json = new TextEncoder().encode(JSON.stringify(meta));
  const apk = zipStore([
    { path: "AndroidManifest.xml", data: manifest },
    { path: "resources.arsc", data: arsc, align: 4 },
    { path: "classes.dex", data: dex },
    { path: "assets/exe2apk.json", data: json },
    { path: `assets/windows/${assetName}`, data: request.bytes },
  ]);

  const { signedApk } = await signer().sign(apk);
  const slug = label.trim().toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "") || "app";
  return {
    bytes: signedApk,
    downloadName: `${slug}.apk`,
    packageId: `e2a.${id}.player`,
    launcherName: label.trim(),
  };
}
