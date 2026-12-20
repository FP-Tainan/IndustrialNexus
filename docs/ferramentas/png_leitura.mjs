// Leitor e escritor de PNG simples (8 bits; RGB, RGBA, paleta, cinza), sem dependências.
import fs from 'node:fs';
import zlib from 'node:zlib';

export function readPng(file) {
    const b = fs.readFileSync(file);
    let pos = 8, width = 0, height = 0, depth = 0, type = 0, palette = null, trns = null;
    const idat = [];
    while (pos < b.length) {
        const len = b.readUInt32BE(pos), kind = b.toString('latin1', pos + 4, pos + 8), data = b.subarray(pos + 8, pos + 8 + len);
        if (kind === 'IHDR') { width = data.readUInt32BE(0); height = data.readUInt32BE(4); depth = data[8]; type = data[9]; if (data[12]) throw new Error('entrelaçado: ' + file); }
        else if (kind === 'PLTE') palette = data;
        else if (kind === 'tRNS') trns = data;
        else if (kind === 'IDAT') idat.push(data);
        pos += 12 + len;
    }
    const channels = { 0: 1, 2: 3, 3: 1, 4: 2, 6: 4 }[type];
    const bitsPerPixel = channels * depth, bpp = Math.max(1, bitsPerPixel >> 3), stride = Math.ceil(width * bitsPerPixel / 8);
    const raw = zlib.inflateSync(Buffer.concat(idat));
    const rows = Buffer.alloc(stride * height);
    for (let y = 0; y < height; y++) {
        const filter = raw[y * (stride + 1)];
        for (let x = 0; x < stride; x++) {
            const v = raw[y * (stride + 1) + 1 + x];
            const a = x >= bpp ? rows[y * stride + x - bpp] : 0, up = y ? rows[(y - 1) * stride + x] : 0, c = x >= bpp && y ? rows[(y - 1) * stride + x - bpp] : 0;
            let out;
            if (filter === 0) out = v; else if (filter === 1) out = v + a; else if (filter === 2) out = v + up; else if (filter === 3) out = v + ((a + up) >> 1);
            else { const p = a + up - c, pa = Math.abs(p - a), pb = Math.abs(p - up), pc = Math.abs(p - c); out = v + (pa <= pb && pa <= pc ? a : pb <= pc ? up : c); }
            rows[y * stride + x] = out & 255;
        }
    }
    const px = new Uint8Array(width * height * 4);
    const sample = (y, i) => {
        if (depth === 8) return rows[y * stride + i];
        if (depth === 16) return rows[y * stride + i * 2];
        const bit = i * depth, byte = rows[y * stride + (bit >> 3)];
        return (byte >> (8 - depth - (bit & 7))) & ((1 << depth) - 1);
    };
    for (let y = 0; y < height; y++) for (let x = 0; x < width; x++) {
        const o = (y * width + x) * 4;
        if (type === 3) { const i = sample(y, x); px[o] = palette[i * 3]; px[o + 1] = palette[i * 3 + 1]; px[o + 2] = palette[i * 3 + 2]; px[o + 3] = trns && i < trns.length ? trns[i] : 255; }
        else if (type === 0) { const g = sample(y, x) * (depth < 8 ? 255 / ((1 << depth) - 1) : 1); px[o] = px[o + 1] = px[o + 2] = g; px[o + 3] = 255; }
        else if (type === 4) { const g = sample(y, x * 2); px[o] = px[o + 1] = px[o + 2] = g; px[o + 3] = sample(y, x * 2 + 1); }
        else { px[o] = sample(y, x * channels); px[o + 1] = sample(y, x * channels + 1); px[o + 2] = sample(y, x * channels + 2); px[o + 3] = type === 6 ? sample(y, x * 4 + 3) : 255; }
    }
    return { width, height, px };
}

const CRC = (() => { const t = new Uint32Array(256); for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; t[n] = c >>> 0; } return t; })();
function crc(buf) { let c = 0xffffffff; for (const v of buf) c = CRC[(c ^ v) & 255] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0; }
function chunk(kind, data) { const out = Buffer.alloc(12 + data.length); out.writeUInt32BE(data.length, 0); out.write(kind, 4, 'latin1'); data.copy(out, 8); out.writeUInt32BE(crc(out.subarray(4, 8 + data.length)), 8 + data.length); return out; }

export function writePng(file, { width, height, px }) {
    const raw = Buffer.alloc((width * 4 + 1) * height);
    for (let y = 0; y < height; y++) Buffer.from(px.buffer, px.byteOffset + y * width * 4, width * 4).copy(raw, y * (width * 4 + 1) + 1);
    const head = Buffer.alloc(13); head.writeUInt32BE(width, 0); head.writeUInt32BE(height, 4); head[8] = 8; head[9] = 6;
    fs.writeFileSync(file, Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', head), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]));
}

export const blank = (width, height) => ({ width, height, px: new Uint8Array(width * height * 4) });
/** Cola src (recorte sx,sy,w,h) em dst na posição dx,dy, respeitando a transparência; scale amplia. */
export function paste(dst, src, dx, dy, sx = 0, sy = 0, w = src.width, h = src.height, scale = 1) {
    for (let y = 0; y < h * scale; y++) for (let x = 0; x < w * scale; x++) {
        const s = ((sy + Math.floor(y / scale)) * src.width + sx + Math.floor(x / scale)) * 4, tx = dx + x, ty = dy + y;
        if (tx < 0 || ty < 0 || tx >= dst.width || ty >= dst.height) continue;
        const d = (ty * dst.width + tx) * 4, a = src.px[s + 3] / 255;
        if (a === 0) continue;
        for (let k = 0; k < 3; k++) dst.px[d + k] = Math.round(src.px[s + k] * a + dst.px[d + k] * (1 - a));
        dst.px[d + 3] = Math.max(dst.px[d + 3], src.px[s + 3]);
    }
}
