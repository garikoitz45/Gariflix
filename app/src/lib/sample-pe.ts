/** Minimal PE32+ with one import, so the studio can be tried without a real EXE. */
export function buildSamplePe(): Uint8Array {
  const size = 0x400;
  const bytes = new Uint8Array(size);
  const view = new DataView(bytes.buffer);

  bytes[0] = 0x4d;
  bytes[1] = 0x5a;
  view.setUint32(0x3c, 0x80, true);
  const stub = new TextEncoder().encode("This program cannot be run in DOS mode.\r\n");
  bytes.set(stub, 0x40);

  view.setUint32(0x80, 0x00004550, true);
  const coff = 0x84;
  view.setUint16(coff, 0x8664, true);
  view.setUint16(coff + 2, 1, true);
  view.setUint32(coff + 4, 0x67400000, true);
  view.setUint16(coff + 16, 0xf0, true);
  view.setUint16(coff + 18, 0x0022, true);

  const opt = 0x98;
  view.setUint16(opt, 0x20b, true);
  view.setUint32(opt + 16, 0x1000, true);
  view.setBigUint64(opt + 24, 0x140000000n, true);
  view.setUint32(opt + 32, 0x1000, true);
  view.setUint32(opt + 36, 0x200, true);
  view.setUint16(opt + 40, 6, true);
  view.setUint16(opt + 48, 6, true);
  view.setUint32(opt + 56, 0x2000, true);
  view.setUint32(opt + 60, 0x200, true);
  view.setUint16(opt + 68, 2, true);
  view.setUint32(opt + 108, 16, true);

  const importRva = 0x1000;
  view.setUint32(opt + 112 + 8, importRva, true);
  view.setUint32(opt + 112 + 12, 40, true);

  const sec = opt + 0xf0;
  const name = new TextEncoder().encode(".rdata");
  bytes.set(name, sec);
  view.setUint32(sec + 8, 0x100, true);
  view.setUint32(sec + 12, 0x1000, true);
  view.setUint32(sec + 16, 0x200, true);
  view.setUint32(sec + 20, 0x200, true);
  view.setUint32(sec + 36, 0x40000040, true);

  const raw = 0x200;
  view.setUint32(raw + 0, 0x1028, true);
  view.setUint32(raw + 12, 0x1040, true);
  view.setUint32(raw + 16, 0x1030, true);

  view.setBigUint64(raw + 0x28, 0x1050n, true);
  view.setBigUint64(raw + 0x30, 0x1050n, true);

  const dll = new TextEncoder().encode("KERNEL32.dll");
  bytes.set(dll, raw + 0x40);
  const hint = new TextEncoder().encode("GetProcAddress");
  bytes.set(hint, raw + 0x52);

  return bytes;
}
