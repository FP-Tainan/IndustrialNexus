// PNG mínimo para o gerador do Steelworks: lê (profundidade 1–8, tipos 0/2/3/4/6, sem entrelaçar) e escreve RGBA de 8 bits.
// Serve para as placas: o IE traz texturas de entidade (64x32, como até a 1.21) e a 26.4 desenha a placa como bloco, com
// outra disposição (32x32). O remapeamento foi conferido pixel a pixel contra seis madeiras do jogo (1.21.10 → 26.4).
import fs from 'node:fs';
import zlib from 'node:zlib';

export function readPng(file) {
    const b = fs.readFileSync(file);
    let p = 8, w, h, depth, type, plte, trns;
    const idat = [];
    while (p < b.length) {
        const len = b.readUInt32BE(p), t = b.toString('ascii', p + 4, p + 8), d = b.subarray(p + 8, p + 8 + len);
        if (t === 'IHDR') {
            w = d.readUInt32BE(0); h = d.readUInt32BE(4); depth = d[8]; type = d[9];
            if (d[12]) throw new Error(`PNG entrelaçado: ${file}`);
        } else if (t === 'PLTE') plte = d;
        else if (t === 'tRNS') trns = d;
        else if (t === 'IDAT') idat.push(d);
        p += 12 + len;
    }
    const raw = zlib.inflateSync(Buffer.concat(idat));
    const ch = { 0: 1, 2: 3, 3: 1, 4: 2, 6: 4 }[type], bpp = Math.max(1, (ch * depth) >> 3), stride = (w * ch * depth + 7) >> 3;
    const out = Buffer.alloc(w * h * 4);
    let prev = Buffer.alloc(stride), q = 0;
    for (let y = 0; y < h; y++) {
        const f = raw[q++], line = Buffer.from(raw.subarray(q, q + stride));
        q += stride;
        for (let i = 0; i < stride; i++) {
            const a = i >= bpp ? line[i - bpp] : 0, up = prev[i], c = i >= bpp ? prev[i - bpp] : 0;
            let v = line[i];
            if (f === 1) v += a;
            else if (f === 2) v += up;
            else if (f === 3) v += (a + up) >> 1;
            else if (f === 4) {
                const pp = a + up - c, pa = Math.abs(pp - a), pb = Math.abs(pp - up), pc = Math.abs(pp - c);
                v += pa <= pb && pa <= pc ? a : pb <= pc ? up : c;
            }
            line[i] = v & 255;
        }
        prev = line;
        const sample = (x, k) => {
            const bit = (x * ch + k) * depth;
            return depth === 8 ? line[bit >> 3] : (line[bit >> 3] >> (8 - depth - (bit & 7))) & ((1 << depth) - 1);
        };
        for (let x = 0; x < w; x++) {
            const o = (y * w + x) * 4;
            let r, g, bl, al = 255;
            if (type === 3) {
                const i = sample(x, 0);
                r = plte[i * 3]; g = plte[i * 3 + 1]; bl = plte[i * 3 + 2];
                if (trns && i < trns.length) al = trns[i];
            } else if (type === 0 || type === 4) {
                r = g = bl = Math.round(sample(x, 0) * 255 / ((1 << depth) - 1));
                if (type === 4) al = sample(x, 1);
                else if (trns && sample(x, 0) === trns.readUInt16BE(0)) al = 0;
            } else {
                r = sample(x, 0); g = sample(x, 1); bl = sample(x, 2);
                if (type === 6) al = sample(x, 3);
            }
            out[o] = r; out[o + 1] = g; out[o + 2] = bl; out[o + 3] = al;
        }
    }
    return { w, h, data: out };
}

const CRC = Array.from({ length: 256 }, (_, n) => {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    return c >>> 0;
});
function crc(buf) {
    let c = 0xffffffff;
    for (const x of buf) c = CRC[(c ^ x) & 255] ^ (c >>> 8);
    return (c ^ 0xffffffff) >>> 0;
}
function chunk(t, d) {
    const len = Buffer.alloc(4), sum = Buffer.alloc(4), body = Buffer.concat([Buffer.from(t, 'ascii'), d]);
    len.writeUInt32BE(d.length);
    sum.writeUInt32BE(crc(body));
    return Buffer.concat([len, body, sum]);
}
export function writePng(file, img) {
    const hdr = Buffer.alloc(13);
    hdr.writeUInt32BE(img.w, 0); hdr.writeUInt32BE(img.h, 4); hdr[8] = 8; hdr[9] = 6;
    const raw = Buffer.alloc((img.w * 4 + 1) * img.h);
    for (let y = 0; y < img.h; y++) img.data.copy(raw, y * (img.w * 4 + 1) + 1, y * img.w * 4, (y + 1) * img.w * 4);
    fs.writeFileSync(file, Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', hdr),
        chunk('IDAT', zlib.deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0))]));
}

/** Copia retângulos [x, y, w, h (no destino), sx, sy (na origem), espelha x, espelha y] para uma imagem nova. */
function blit(src, w, h, rects) {
    const out = { w, h, data: Buffer.alloc(w * h * 4) };
    for (const [x, y, rw, rh, sx, sy, fx, fy] of rects) {
        for (let j = 0; j < rh; j++) for (let i = 0; i < rw; i++) {
            const s = ((sy + (fy ? rh - 1 - j : j)) * src.w + sx + (fx ? rw - 1 - i : i)) * 4, d = ((y + j) * w + x + i) * 4;
            src.data.copy(out.data, d, s, s + 4);
        }
    }
    return out;
}
// de onde vem cada face na textura de entidade: a placa de pé (tábua 24x12x2 e haste 2x14x2) e a pendurada (tábua
// 14x10x2, barra 16x2x4 e correntes)
const SIGN = [[0, 0, 24, 2, 2, 0], [0, 2, 24, 12, 2, 2], [24, 2, 2, 12, 26, 2], [0, 16, 24, 12, 28, 2], [24, 16, 2, 12, 0, 2],
    [0, 28, 24, 2, 26, 0, 0, 1], [28, 0, 2, 14, 2, 16], [30, 0, 2, 14, 4, 16], [28, 16, 2, 14, 6, 16], [30, 16, 2, 14, 0, 16],
    [28, 30, 2, 2, 4, 14, 0, 1]];
const HANGING = [[0, 0, 16, 4, 4, 0], [0, 4, 16, 2, 4, 4], [16, 4, 4, 2, 20, 4], [0, 7, 16, 2, 24, 4], [16, 7, 4, 2, 0, 4],
    [0, 9, 16, 4, 20, 0, 1, 1], [20, 0, 12, 6, 14, 6], [22, 7, 3, 6, 0, 6], [28, 8, 3, 4, 6, 7], [2, 14, 14, 2, 2, 12],
    [2, 16, 14, 10, 2, 14], [18, 16, 14, 10, 18, 14], [16, 16, 2, 10, 16, 14], [0, 16, 2, 10, 0, 14], [2, 26, 14, 2, 16, 12, 0, 1]];
/** A textura de bloco da placa (32x32) a partir da de entidade (64x32). */
export const signBlockTexture = (entity, hanging) => blit(entity, 32, 32, hanging ? HANGING : SIGN);
/**
 * A textura da tela de edição, tirada da de bloco: a frente da tábua e a haste (24x26) na comum; a barra, as correntes e a
 * tábua (16x16) na pendurada. As correntes da tela do jogo são as mesmas em todas as madeiras; aqui saem das do IE.
 */
export const signGuiTexture = (block, hanging) => hanging
    ? blit(block, 16, 16, [[0, 0, 16, 2, 0, 4], [2, 2, 2, 2, 22, 7], [2, 4, 2, 2, 22, 11], [12, 2, 2, 2, 22, 7], [12, 4, 2, 2, 22, 11],
        [1, 6, 14, 10, 2, 16]])
    : blit(block, 24, 26, [[0, 0, 24, 12, 0, 2], [11, 12, 2, 14, 28, 0]]);
