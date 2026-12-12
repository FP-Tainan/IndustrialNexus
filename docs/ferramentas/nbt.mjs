// Leitor e escritor de NBT (o formato Java, big-endian) para os moldes de estrutura. Cada valor guarda o tipo (t) para
// voltar ao arquivo igual: { t, v } e, nas listas, o tipo dos itens (et).
import fs from 'node:fs';
import zlib from 'node:zlib';

export function read(buf) {
  let o = 0;
  const u8 = () => buf.readInt8(o++), i16 = () => { const v = buf.readInt16BE(o); o += 2; return v; },
    i32 = () => { const v = buf.readInt32BE(o); o += 4; return v; }, i64 = () => { const v = buf.readBigInt64BE(o); o += 8; return v; },
    f32 = () => { const v = buf.readFloatBE(o); o += 4; return v; }, f64 = () => { const v = buf.readDoubleBE(o); o += 8; return v; },
    str = () => { const n = buf.readUInt16BE(o); o += 2; const s = buf.toString('utf8', o, o + n); o += n; return s; };
  function payload(t) {
    switch (t) {
      case 1: return { t, v: u8() }; case 2: return { t, v: i16() }; case 3: return { t, v: i32() }; case 4: return { t, v: i64() };
      case 5: return { t, v: f32() }; case 6: return { t, v: f64() };
      case 7: { const n = i32(); const v = buf.subarray(o, o + n); o += n; return { t, v: Buffer.from(v) }; }
      case 8: return { t, v: str() };
      case 9: { const et = u8(); const n = i32(); const v = []; for (let i = 0; i < n; i++) v.push(payload(et)); return { t, et, v }; }
      case 10: { const v = {}; for (;;) { const ct = u8(); if (ct === 0) break; const name = str(); v[name] = payload(ct); } return { t, v }; }
      case 11: { const n = i32(); const v = []; for (let i = 0; i < n; i++) v.push(i32()); return { t, v }; }
      case 12: { const n = i32(); const v = []; for (let i = 0; i < n; i++) v.push(i64()); return { t, v }; }
    }
    throw new Error('tipo ' + t);
  }
  const t = u8(); const name = str(); return { name, root: payload(t) };
}

export function write(doc) {
  const parts = [];
  const b = (n, f) => { const x = Buffer.alloc(n); f(x); parts.push(x); };
  const str = s => { const x = Buffer.from(s, 'utf8'); b(2, y => y.writeUInt16BE(x.length)); parts.push(x); };
  function payload(p) {
    switch (p.t) {
      case 1: return b(1, x => x.writeInt8(p.v)); case 2: return b(2, x => x.writeInt16BE(p.v)); case 3: return b(4, x => x.writeInt32BE(p.v));
      case 4: return b(8, x => x.writeBigInt64BE(p.v)); case 5: return b(4, x => x.writeFloatBE(p.v)); case 6: return b(8, x => x.writeDoubleBE(p.v));
      case 7: b(4, x => x.writeInt32BE(p.v.length)); parts.push(p.v); return;
      case 8: return str(p.v);
      case 9: b(1, x => x.writeInt8(p.v.length ? p.et : (p.et || 0))); b(4, x => x.writeInt32BE(p.v.length)); p.v.forEach(payload); return;
      case 10: for (const [k, c] of Object.entries(p.v)) { b(1, x => x.writeInt8(c.t)); str(k); payload(c); } b(1, x => x.writeInt8(0)); return;
      case 11: b(4, x => x.writeInt32BE(p.v.length)); p.v.forEach(n => b(4, x => x.writeInt32BE(n))); return;
      case 12: b(4, x => x.writeInt32BE(p.v.length)); p.v.forEach(n => b(8, x => x.writeBigInt64BE(n))); return;
    }
    throw new Error('tipo ' + p.t);
  }
  b(1, x => x.writeInt8(doc.root.t)); str(doc.name); payload(doc.root);
  return Buffer.concat(parts);
}

export const load = file => read(zlib.gunzipSync(fs.readFileSync(file)));
export const save = (file, doc) => fs.writeFileSync(file, zlib.gzipSync(write(doc)));
