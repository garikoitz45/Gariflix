export type PeSection = {
  name: string;
  virtualSize: number;
  virtualAddress: number;
  rawSize: number;
  rawPointer: number;
};

export type PeReport = {
  ok: boolean;
  error?: string;
  size: number;
  machine: string;
  machineId: number;
  bits: 32 | 64 | null;
  subsystem: string;
  subsystemId: number;
  isDll: boolean;
  isDotNet: boolean;
  timestamp: number | null;
  characteristics: string[];
  sections: PeSection[];
  imports: string[];
  entryPoint: number;
  imageBase: string;
};

const MACHINES: Record<number, string> = {
  0x14c: "i386",
  0x8664: "amd64",
  0x1c0: "arm",
  0xaa64: "arm64",
  0x1c4: "armnt",
};

const SUBSYSTEMS: Record<number, string> = {
  0: "desconocido",
  1: "nativo",
  2: "Windows con ventana",
  3: "consola",
  7: "POSIX",
  9: "Windows CE",
  10: "EFI",
  16: "driver de arranque",
};

const FILE_FLAGS: [number, string][] = [
  [0x0002, "ejecutable"],
  [0x0020, "direcciones grandes"],
  [0x0100, "máquina de 32 bits"],
  [0x2000, "DLL"],
];

function u16(v: DataView, o: number): number | null {
  if (o < 0 || o + 2 > v.byteLength) return null;
  return v.getUint16(o, true);
}

function u32(v: DataView, o: number): number | null {
  if (o < 0 || o + 4 > v.byteLength) return null;
  return v.getUint32(o, true);
}

function u64(v: DataView, o: number): bigint | null {
  if (o < 0 || o + 8 > v.byteLength) return null;
  return v.getBigUint64(o, true);
}

function cstr(bytes: Uint8Array, start: number, max = 128): string {
  let end = start;
  const limit = Math.min(bytes.length, start + max);
  while (end < limit && bytes[end] !== 0) end++;
  return new TextDecoder("latin1").decode(bytes.subarray(start, end));
}

function rvaToOff(rva: number, sections: PeSection[]): number | null {
  for (const s of sections) {
    const span = Math.max(s.virtualSize, s.rawSize);
    if (rva >= s.virtualAddress && rva < s.virtualAddress + span) {
      const off = s.rawPointer + (rva - s.virtualAddress);
      if (off >= 0) return off;
    }
  }
  return null;
}

export function parsePe(bytes: Uint8Array): PeReport {
  const fail = (error: string): PeReport => ({
    ok: false,
    error,
    size: bytes.length,
    machine: "—",
    machineId: 0,
    bits: null,
    subsystem: "—",
    subsystemId: 0,
    isDll: false,
    isDotNet: false,
    timestamp: null,
    characteristics: [],
    sections: [],
    imports: [],
    entryPoint: 0,
    imageBase: "—",
  });

  if (bytes.length < 0x40) return fail("El archivo es demasiado pequeño para ser un EXE.");
  const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
  if (u16(view, 0) !== 0x5a4d) return fail("No empieza por MZ. No es un ejecutable de Windows.");

  const lfanew = u32(view, 0x3c);
  if (lfanew == null || lfanew + 24 > bytes.length) return fail("Cabecera PE fuera del archivo.");
  if (u32(view, lfanew) !== 0x00004550) return fail("No hay firma PE. El archivo MZ está incompleto.");

  const coff = lfanew + 4;
  const machineId = u16(view, coff) ?? 0;
  const sectionCount = u16(view, coff + 2) ?? 0;
  const timestamp = u32(view, coff + 4);
  const optionalSize = u16(view, coff + 16) ?? 0;
  const chars = u16(view, coff + 18) ?? 0;
  const opt = coff + 20;
  if (opt + optionalSize > bytes.length) return fail("Cabecera opcional truncada.");

  const magic = u16(view, opt);
  const bits: 32 | 64 | null = magic === 0x10b ? 32 : magic === 0x20b ? 64 : null;
  if (!bits) return fail("Cabecera opcional desconocida (ni PE32 ni PE32+).");

  const entryPoint = u32(view, opt + 16) ?? 0;
  let imageBase = "—";
  if (bits === 32) {
    const base = u32(view, opt + 28);
    if (base != null) imageBase = `0x${base.toString(16)}`;
  } else {
    const base = u64(view, opt + 24);
    if (base != null) imageBase = `0x${base.toString(16)}`;
  }

  const subsystemId = u16(view, opt + 68) ?? 0;
  const dirCountOff = bits === 32 ? 92 : 108;
  const dirStart = bits === 32 ? 96 : 112;
  const dirCount = u32(view, opt + dirCountOff) ?? 0;

  const readDir = (index: number): { rva: number; size: number } | null => {
    if (index >= dirCount) return null;
    const at = opt + dirStart + index * 8;
    const rva = u32(view, at);
    const size = u32(view, at + 4);
    if (rva == null || size == null || rva === 0 || size === 0) return null;
    return { rva, size };
  };

  const sections: PeSection[] = [];
  const secTable = opt + optionalSize;
  const count = Math.min(sectionCount, 96);
  for (let i = 0; i < count; i++) {
    const at = secTable + i * 40;
    if (at + 40 > bytes.length) break;
    const name = cstr(bytes, at, 8);
    sections.push({
      name: name || "(sin nombre)",
      virtualSize: u32(view, at + 8) ?? 0,
      virtualAddress: u32(view, at + 12) ?? 0,
      rawSize: u32(view, at + 16) ?? 0,
      rawPointer: u32(view, at + 20) ?? 0,
    });
  }

  const imports: string[] = [];
  const imp = readDir(1);
  if (imp) {
    const base = rvaToOff(imp.rva, sections);
    if (base != null) {
      for (let n = 0; n < 48; n++) {
        const desc = base + n * 20;
        const nameRva = u32(view, desc + 12);
        if (nameRva == null || nameRva === 0) break;
        const nameOff = rvaToOff(nameRva, sections);
        if (nameOff == null) break;
        const dll = cstr(bytes, nameOff, 96);
        if (!dll) break;
        imports.push(dll);
      }
    }
  }

  const characteristics = FILE_FLAGS.filter(([bit]) => chars & bit).map(([, label]) => label);

  return {
    ok: true,
    size: bytes.length,
    machine: MACHINES[machineId] ?? `0x${machineId.toString(16)}`,
    machineId,
    bits,
    subsystem: SUBSYSTEMS[subsystemId] ?? `subsistema ${subsystemId}`,
    subsystemId,
    isDll: (chars & 0x2000) !== 0,
    isDotNet: readDir(14) != null,
    timestamp,
    characteristics,
    sections,
    imports,
    entryPoint,
    imageBase,
  };
}

export function formatBytes(size: number): string {
  if (size < 1024) return `${size} B`;
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`;
  return `${(size / (1024 * 1024)).toFixed(1)} MB`;
}

export function formatStamp(unix: number | null): string {
  if (!unix) return "sin fecha";
  const d = new Date(unix * 1000);
  if (Number.isNaN(d.getTime())) return "sin fecha";
  return d.toLocaleDateString("es", { year: "numeric", month: "short", day: "numeric" });
}
