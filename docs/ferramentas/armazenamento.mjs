// Gera os recursos do Armazenamento Avançado: texturas (desenhadas aqui mesmo, ponto a ponto), modelos, estados de
// bloco, tabelas de saque, receitas, etiquetas e traduções. Rodar da raiz do projeto: node docs/ferramentas/armazenamento.mjs
// Pode rodar de novo à vontade: escreve sempre os mesmos arquivos.
import { TARGETS, applyOriginals } from './armazenamento_originais.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { execSync } from 'node:child_process';
import { writePng } from './png.mjs';

const RES = 'src/main/resources';
const NS = 'industrialnexus';
const assets = (...p) => path.join(RES, 'assets', NS, ...p);
const data = (...p) => path.join(RES, 'data', NS, ...p);

// o que o git já guarda e não é deste gerador não pode ser sobrescrito (já houve um bloco de outra parte com o mesmo nome)
const TRACKED = new Set(execSync('git ls-files', { encoding: 'utf8', maxBuffer: 1 << 28 }).split('\n').map(f => path.resolve(f)));
const SHARED = /lang[\\/](pt_br|en_us)\.json$|mineable[\\/]pickaxe\.json$|tags[\\/]item[\\/](swords|pickaxes|axes|shovels|hoes)\.json$|tags[\\/](block|item)[\\/](slabs|stairs|walls)\.json$/;
function writeJson(file, value) {
    if (TRACKED.has(path.resolve(file)) && !SHARED.test(file)) throw new Error('já existe no projeto, escolha outro nome: ' + file);
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, JSON.stringify(value, null, 2) + '\n');
}

// ── desenho ───────────────────────────────────────────────────────────────
const hex = c => [(c >> 16) & 255, (c >> 8) & 255, c & 255];
function image(w = 16, h = 16) {
    const img = { w, h, data: Buffer.alloc(w * h * 4) };
    img.px = (x, y, c, a = 255) => {
        if (x < 0 || y < 0 || x >= w || y >= h) return;
        const [r, g, b] = hex(c), o = (y * w + x) * 4;
        img.data[o] = r; img.data[o + 1] = g; img.data[o + 2] = b; img.data[o + 3] = a;
    };
    img.rect = (x0, y0, x1, y1, c) => { for (let y = y0; y <= y1; y++) for (let x = x0; x <= x1; x++) img.px(x, y, c); };
    img.frame = (x0, y0, x1, y1, c) => {
        for (let x = x0; x <= x1; x++) { img.px(x, y0, c); img.px(x, y1, c); }
        for (let y = y0; y <= y1; y++) { img.px(x0, y, c); img.px(x1, y, c); }
    };
    return img;
}
// ruído fixo: o mesmo ponto dá sempre o mesmo tom, para a textura não mudar a cada rodada
const noise = (x, y, seed) => ((Math.imul(x * 73856093 ^ y * 19349663 ^ seed * 83492791, 2654435761) >>> 24) % 3) - 1;
const shade = (c, d) => hex(c).map(v => Math.max(0, Math.min(255, v + d))).reduce((a, v) => (a << 8) | v, 0);

/** Chapa de aço escuro com borda clara em cima e à esquerda, sombra embaixo e à direita, e um rebite em cada canto. */
function casing(seed = 1) {
    const img = image();
    for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) img.px(x, y, shade(0x4b5560, noise(x, y, seed) * 5));
    for (let i = 0; i < 16; i++) { img.px(i, 0, 0x6b7783); img.px(0, i, 0x6b7783); img.px(i, 15, 0x2c333b); img.px(15, i, 0x2c333b); }
    for (const [x, y] of [[2, 2], [13, 2], [2, 13], [13, 13]]) { img.px(x, y, 0x8a96a3); img.px(x + 1, y + 1, 0x2c333b); }
    return img;
}
// as que vêm do mod original (armazenamento_originais.mjs) não são redesenhadas se já estão no projeto
const save = (name, img) => { const f = assets('textures', name + '.png'); if (TARGETS.has(name) && fs.existsSync(f)) return; fs.mkdirSync(path.dirname(f), { recursive: true }); writePng(f, img); };

// blocos
save('block/storage/casing', casing(1));
{   // controlador: um núcleo ciano aceso no meio da chapa
    const img = casing(2);
    img.rect(4, 4, 11, 11, 0x1a2228);
    img.rect(5, 5, 10, 10, 0x0f6f7f);
    img.rect(6, 6, 9, 9, 0x27c4d8);
    img.rect(7, 7, 8, 8, 0xb8f6ff);
    img.frame(4, 4, 11, 11, 0x2c333b);
    save('block/storage/controller', img);
}
{   // baia: duas colunas de cinco gavetas, cada uma com uma luz verde
    const img = casing(3);
    img.rect(2, 2, 13, 13, 0x1a2228);
    for (let row = 0; row < 5; row++) for (const x of [3, 9]) {
        const y = 3 + row * 2;
        img.rect(x, y, x + 3, y, 0x6b7783);
        img.px(x + 4, y, row % 2 ? 0x2fd66b : 0x1f8f49);
    }
    save('block/storage/disk_bay_front', img);
}
{   // terminal: tela escura com barras de dados
    const img = casing(4);
    img.rect(2, 2, 13, 11, 0x0b1418);
    img.frame(2, 2, 13, 11, 0x2c333b);
    const bars = [9, 6, 8, 4, 7, 5];
    bars.forEach((len, i) => img.rect(4, 4 + i, 3 + len, 4 + i, i % 2 ? 0x1b9fb3 : 0x27c4d8));
    img.rect(4, 13, 6, 13, 0x6b7783); img.px(11, 13, 0x2fd66b); img.px(12, 13, 0xd6a52f);
    save('block/storage/terminal_front', img);
}
{   // terminal de fabricação: a tela do terminal, menor, e uma grade 3 × 3 ao lado
    const img = casing(8);
    img.rect(2, 2, 8, 11, 0x0b1418);
    img.frame(2, 2, 8, 11, 0x2c333b);
    [4, 3, 4, 2, 3].forEach((len, i) => img.rect(4, 4 + i, 3 + len, 4 + i, i % 2 ? 0x1b9fb3 : 0x27c4d8));
    for (let gy = 0; gy < 3; gy++) for (let gx = 0; gx < 3; gx++) {
        img.rect(10 + gx * 2, 3 + gy * 3, 10 + gx * 2, 4 + gy * 3, (gx + gy) % 2 ? 0xd6a52f : 0x8a96a3);
    }
    img.rect(4, 13, 6, 13, 0x6b7783); img.px(11, 13, 0x2fd66b); img.px(12, 13, 0xd6a52f);
    save('block/storage/crafting_terminal_front', img);
}
{   // porta de rede: uma boca redonda em todas as faces, com um anel verde
    const img = casing(9);
    img.rect(5, 4, 10, 11, 0x1a2228); img.rect(4, 5, 11, 10, 0x1a2228);
    img.frame(5, 5, 10, 10, 0x2fd66b);
    img.rect(6, 6, 9, 9, 0x0b1418);
    img.rect(7, 7, 8, 8, 0x1f8f49);
    save('block/storage/network_port', img);
}
{   // ponto de acesso sem fio: antena e ondas
    const img = casing(10);
    img.rect(7, 4, 8, 11, 0xc9d2da);
    img.rect(6, 11, 9, 12, 0x6b7783);
    img.rect(7, 3, 8, 3, 0x27c4d8);
    for (const [x, y] of [[5, 4], [4, 5], [4, 6], [5, 7], [10, 4], [11, 5], [11, 6], [10, 7]]) img.px(x, y, 0x27c4d8);
    for (const [x, y] of [[3, 3], [2, 4], [2, 7], [3, 8], [12, 3], [13, 4], [13, 7], [12, 8]]) img.px(x, y, 0x1b9fb3);
    save('block/storage/wireless_access_point', img);
}
{   // terminal sem fio: um aparelho de mão com tela e antena
    const img = image();
    img.rect(4, 3, 11, 14, 0x2c333b);
    img.frame(4, 3, 11, 14, 0x161b20);
    img.rect(5, 4, 10, 9, 0x0b1418);
    [4, 3, 5, 2].forEach((len, i) => img.rect(6, 5 + i, 5 + Math.min(len, 4), 5 + i, i % 2 ? 0x1b9fb3 : 0x27c4d8));
    img.px(6, 11, 0x2fd66b); img.px(8, 11, 0xd6a52f); img.px(6, 13, 0x6b7783); img.px(8, 13, 0x6b7783); img.px(9, 12, 0x6b7783);
    img.rect(10, 1, 10, 2, 0xc9d2da); img.px(10, 0, 0x27c4d8);
    save('item/wireless_terminal', img);
}
{   // montador: uma grade 3 × 3 roxa na frente
    const img = casing(11);
    img.rect(3, 3, 12, 12, 0x1a2228);
    img.frame(3, 3, 12, 12, 0x2c333b);
    for (let gy = 0; gy < 3; gy++) for (let gx = 0; gx < 3; gx++) {
        img.rect(4 + gx * 3, 4 + gy * 3, 5 + gx * 3, 5 + gy * 3, (gx + gy) % 2 ? 0x7d4fc4 : 0xa77be8);
    }
    save('block/storage/pattern_assembler_front', img);
}
for (const [name, ink] of [['blank_pattern', null], ['crafting_pattern', 0x7d4fc4]]) {   // padrões: uma ficha com grade
    const img = image();
    img.rect(3, 2, 12, 13, 0xd9dee3);
    img.frame(3, 2, 12, 13, 0x6b7783);
    img.rect(4, 3, 11, 4, 0x27c4d8);
    for (let gy = 0; gy < 3; gy++) for (let gx = 0; gx < 3; gx++) {
        img.rect(5 + gx * 2, 6 + gy * 2, 5 + gx * 2, 6 + gy * 2, ink === null ? 0xaab3bb : ((gx + gy) % 2 ? ink : 0x2c333b));
    }
    if (ink !== null) img.rect(5, 12, 10, 12, ink);
    save('item/' + name, img);
}
function bus(seed, color, inward) {   // barramento: bocal no meio e quatro setas, para dentro ou para fora
    const img = casing(seed);
    img.rect(5, 5, 10, 10, 0x1a2228);
    img.frame(5, 5, 10, 10, 0x8a96a3);
    img.rect(7, 7, 8, 8, color);
    const tip = inward ? 3 : 1, tail = inward ? 1 : 3;
    for (const [dx, dy] of [[0, -1], [0, 1], [-1, 0], [1, 0]]) {
        const cx = dx === 0 ? [7, 8] : [dx < 0 ? tip : 15 - tip], cy = dy === 0 ? [7, 8] : [dy < 0 ? tip : 15 - tip];
        const tx = dx === 0 ? [7, 8] : [dx < 0 ? tail : 15 - tail], ty = dy === 0 ? [7, 8] : [dy < 0 ? tail : 15 - tail];
        for (const x of cx) for (const y of cy) img.px(x, y, color);
        for (const x of tx) for (const y of ty) img.px(x, y, shade(color, -60));
        // a ponta da seta é mais larga que o cabo
        if (dx === 0) { img.px(6, cy[0], color); img.px(9, cy[0], color); } else { img.px(cx[0], 6, color); img.px(cx[0], 9, color); }
    }
    return img;
}
save('block/storage/import_bus_front', bus(5, 0x3f8cff, true));
save('block/storage/export_bus_front', bus(6, 0xff9a2e, false));
save('block/storage/fluid_import_bus_front', bus(13, 0x5fd0ff, true));
save('block/storage/fluid_export_bus_front', bus(14, 0xf2d43a, false));
save('block/storage/pattern_provider_front', bus(17, 0xa56bf0, false));
{   // interface: duas bocas, uma de entrada (azul) e uma de saída (laranja)
    const img = casing(18);
    img.rect(2, 5, 7, 10, 0x1a2228); img.frame(2, 5, 7, 10, 0x8a96a3); img.rect(4, 7, 5, 8, 0x3f8cff);
    img.rect(8, 5, 13, 10, 0x1a2228); img.frame(8, 5, 13, 10, 0x8a96a3); img.rect(10, 7, 11, 8, 0xff9a2e);
    save('block/storage/network_interface_front', img);
}
{   // porta de discos: duas gavetas e uma seta entre elas
    const img = casing(19);
    img.rect(2, 4, 6, 11, 0x1a2228); img.frame(2, 4, 6, 11, 0x8a96a3); img.rect(3, 6, 5, 6, 0x3f8cff); img.rect(3, 9, 5, 9, 0x3f8cff);
    img.rect(9, 4, 13, 11, 0x1a2228); img.frame(9, 4, 13, 11, 0x8a96a3); img.rect(10, 6, 12, 6, 0xff9a2e); img.rect(10, 9, 12, 9, 0xff9a2e);
    img.px(7, 7, 0xe9eef2); img.px(8, 7, 0xe9eef2); img.px(7, 8, 0xe9eef2); img.px(8, 8, 0xe9eef2);
    save('block/storage/disk_io_port_front', img);
}
{   // ponte: um anel escuro com um miolo roxo
    const img = casing(20);
    img.rect(3, 3, 12, 12, 0x14101f); img.frame(3, 3, 12, 12, 0x6a3cb8);
    img.rect(6, 6, 9, 9, 0xa56bf0); img.rect(7, 7, 8, 8, 0xe9d8ff);
    for (const [x, y] of [[5, 5], [10, 5], [5, 10], [10, 10]]) img.px(x, y, 0x27c4d8);
    save('block/storage/long_range_bridge_front', img);
}
{   // cristal vinculado: dois losangos pequenos, lado a lado
    const img = image();
    for (const [ox, body, light, deep] of [[1, 0xa56bf0, 0xe9d8ff, 0x6a3cb8], [8, 0x27c4d8, 0xc9f6ff, 0x16808f]]) {
        for (let y = 3; y <= 12; y++) {
            const half = y <= 6 ? y - 3 : y <= 8 ? 3 : 12 - y;
            for (let x = 3 - half; x <= 3 + half; x++) img.px(ox + x, y, x < 3 ? light : x > 3 ? deep : body);
        }
    }
    img.px(7, 7, 0xffffff); img.px(8, 8, 0xffffff);
    save('item/linked_crystal', img);
}
{   // emissor de nível: uma tocha de redstone estilizada no bocal
    const img = casing(15);
    img.rect(5, 5, 10, 10, 0x1a2228);
    img.frame(5, 5, 10, 10, 0x8a96a3);
    img.rect(7, 8, 8, 10, 0x6b4a2a);
    img.rect(7, 6, 8, 7, 0xe5483f); img.px(7, 6, 0xff8a80);
    for (const [x, y] of [[3, 3], [12, 3], [3, 12], [12, 12]]) img.px(x, y, 0xe5483f);
    save('block/storage/level_emitter_front', img);
}
for (const [name, color, cross] of [['placement_plane', 0x7ad63a, false], ['breaking_plane', 0xb5793f, true]]) {   // planos: uma grade larga
    const img = casing(name.length);
    img.rect(2, 2, 13, 13, 0x1a2228);
    img.frame(2, 2, 13, 13, 0x8a96a3);
    for (let i = 4; i <= 11; i += 2) { img.rect(i, 4, i, 11, shade(color, -70)); img.rect(4, i, 11, i, shade(color, -70)); }
    if (cross) for (let i = 4; i <= 11; i++) { img.px(i, i, color); img.px(15 - i, i, color); }
    else { img.rect(7, 4, 8, 11, color); img.rect(4, 7, 11, 8, color); }
    save(`block/storage/${name}_front`, img);
}
{   // célula de energia: uma pilha com faixas amarelas
    const img = casing(16);
    img.rect(4, 3, 11, 12, 0x1a2228);
    img.frame(4, 3, 11, 12, 0x8a96a3);
    img.rect(6, 2, 9, 2, 0x8a96a3);
    for (const y of [5, 7, 9]) img.rect(6, y, 9, y, 0xf2d43a);
    img.rect(6, 11, 9, 11, 0xa88f1c);
    save('block/storage/network_energy_cell_front', img);
}
{   // barramento de armazenamento: o bocal dos outros, com um quadro verde no lugar das setas
    const img = casing(12);
    img.rect(5, 5, 10, 10, 0x1a2228);
    img.frame(5, 5, 10, 10, 0x8a96a3);
    img.rect(7, 7, 8, 8, 0x2fd66b);
    img.frame(2, 2, 13, 13, 0x1f8f49);
    for (const [x, y] of [[2, 2], [13, 2], [2, 13], [13, 13]]) img.px(x, y, 0x2fd66b);
    save('block/storage/storage_bus_front', img);
}
{   // cabo: capa escura com um filete ciano correndo no meio
    const img = image();
    for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) img.px(x, y, shade(0x2a3138, noise(x, y, 7) * 4));
    for (let i = 0; i < 16; i++) { img.px(i, 7, 0x1b9fb3); img.px(i, 8, 0x27c4d8); img.px(7, i, 0x1b9fb3); img.px(8, i, 0x27c4d8); }
    save('block/storage/data_cable', img);
}

for (const [name, stone, dark] of [['resonant_quartz_ore', 0x7d7d7d, 0x646464], ['deepslate_resonant_quartz_ore', 0x4a4a4f, 0x38383d]]) {
    // minério: pedra com lascas de cristal verde-água
    const img = image();
    for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) img.px(x, y, shade(stone, noise(x, y, 21) * 8));
    for (const [x, y] of [[2, 5], [9, 2], [12, 9], [5, 12], [7, 7], [13, 13], [1, 11]]) { img.px(x, y, dark); img.px(x + 1, y, dark); }
    for (const [x, y] of [[3, 2], [10, 5], [4, 8], [11, 11], [6, 13]]) {
        img.px(x, y, 0x1f8f86); img.px(x + 1, y, 0x5ff0dc); img.px(x, y + 1, 0x35c9b8); img.px(x + 1, y + 1, 0x1f8f86); img.px(x + 2, y + 1, 0x136058);
    }
    save(`block/storage/${name}`, img);
}
{   // carregador: dois eletrodos e um cristal no meio
    const img = casing(21);
    img.rect(3, 4, 12, 11, 0x1a2228); img.frame(3, 4, 12, 11, 0x8a96a3);
    img.rect(4, 6, 5, 9, 0xd6a52f); img.rect(10, 6, 11, 9, 0xd6a52f);
    img.rect(7, 6, 8, 9, 0x35c9b8); img.px(7, 6, 0xb6fff4); img.px(6, 7, 0xf2d43a); img.px(9, 8, 0xf2d43a);
    save('block/storage/quartz_charger_front', img);
}
{   // prensa: duas placas com a peça no meio
    const img = casing(22);
    img.rect(3, 3, 12, 12, 0x1a2228); img.frame(3, 3, 12, 12, 0x8a96a3);
    img.rect(5, 4, 10, 5, 0x9aa5b0); img.rect(7, 6, 8, 6, 0x6b7783);
    img.rect(5, 10, 10, 11, 0x9aa5b0); img.rect(7, 9, 8, 9, 0x6b7783);
    img.rect(6, 7, 9, 8, 0x1f6b3a); img.px(7, 7, 0xd6a52f);
    save('block/storage/circuit_press_front', img);
}

// itens
for (const [name, body, light, deep, spark] of [['resonant_quartz', 0x35c9b8, 0xb6fff4, 0x1f8f86, null],
    ['charged_resonant_quartz', 0x5ff0dc, 0xffffff, 0x35c9b8, 0xf2d43a], ['signal_crystal', 0xa56bf0, 0xe9d8ff, 0x6a3cb8, 0x27c4d8]]) {
    // cristal: um losango lapidado
    const img = image();
    for (let y = 2; y <= 13; y++) {
        const half = y <= 6 ? y - 2 : y <= 9 ? 4 : 13 - y;
        for (let x = 7 - half; x <= 8 + half; x++) img.px(x, y, x < 7 ? light : x > 9 ? deep : body);
    }
    img.px(6, 4, 0xffffff); img.px(5, 6, light);
    for (let y = 2; y <= 13; y++) { const half = y <= 6 ? y - 2 : y <= 9 ? 4 : 13 - y; img.px(7 - half, y, deep); img.px(8 + half, y, deep); }
    if (spark !== null) for (const [x, y] of [[2, 3], [13, 4], [3, 12], [12, 12]]) img.px(x, y, spark);
    save(`item/${name}`, img);
}
{   // processador avançado: placa azul e miolo de diamante
    const img = image();
    img.rect(3, 3, 12, 12, 0x1f4f8f); img.frame(3, 3, 12, 12, 0x143561);
    img.rect(6, 6, 9, 9, 0x1a2228); img.rect(7, 7, 8, 8, 0x6fe8e0);
    for (const i of [4, 6, 8, 10]) { img.px(i, 2, 0xd6a52f); img.px(i + 1, 13, 0xd6a52f); img.px(2, i + 1, 0xd6a52f); img.px(13, i, 0xd6a52f); }
    save('item/advanced_processor', img);
}
{   // processador: placa verde, miolo escuro e pernas douradas
    const img = image();
    img.rect(3, 3, 12, 12, 0x1f6b3a); img.frame(3, 3, 12, 12, 0x144a28);
    img.rect(6, 6, 9, 9, 0x1a2228); img.px(7, 7, 0x27c4d8);
    for (const i of [4, 6, 8, 10]) { img.px(i, 2, 0xd6a52f); img.px(i + 1, 13, 0xd6a52f); img.px(2, i + 1, 0xd6a52f); img.px(13, i, 0xd6a52f); }
    save('item/data_processor', img);
}
function disk(label) {   // disco: caixa cinza com fenda, e uma faixa da cor do tamanho (sem faixa é a carcaça vazia)
    const img = image();
    img.rect(3, 2, 12, 13, 0x7d8894); img.frame(3, 2, 12, 13, 0x3a424b);
    img.rect(4, 3, 11, 3, 0xa5b0bb);
    img.rect(5, 9, 10, 12, 0x2c333b); img.rect(6, 10, 7, 11, 0x6b7783);
    if (label != null) { img.rect(4, 5, 11, 7, label); img.rect(4, 7, 11, 7, shade(label, -50)); }
    else img.rect(4, 5, 11, 7, 0x5b6570);
    return img;
}
save('item/disk_housing', disk(null));
const DISKS = { 1: 0x2fd66b, 4: 0x3f8cff, 16: 0xa85cf0, 64: 0xff9a2e, 256: 0xe5483f };
for (const [kilo, color] of Object.entries(DISKS)) save(`item/storage_disk_${kilo}k`, disk(color));
const FLUID_DISKS = { 1: 0x2fd66b, 4: 0x3f8cff, 16: 0xa85cf0, 64: 0xff9a2e, 256: 0xe84a5f };
for (const [kilo, color] of Object.entries(FLUID_DISKS)) {   // o disco comum com uma gota azul por cima
    const img = disk(color);
    img.rect(7, 7, 8, 9, 0x3f8cff); img.px(7, 6, 0x3f8cff); img.px(8, 6, 0x8fc0ff); img.px(6, 8, 0x1b4fa8); img.px(9, 8, 0x1b4fa8);
    img.px(6, 9, 0x1b4fa8); img.px(9, 9, 0x1b4fa8); img.rect(7, 10, 8, 10, 0x1b4fa8);
    save(`item/fluid_disk_${kilo}k`, img);
}

// ── modelos e estados de bloco ────────────────────────────────────────────
const tex = name => `${NS}:block/storage/${name}`;
const model = name => `${NS}:block/${name}`;
const HORIZONTAL = { north: 0, east: 90, south: 180, west: 270 };
const variant = (name, y, x) => ({ model: model(name), ...(x ? { x } : {}), ...(y ? { y } : {}) });
function horizontalState(name) {
    writeJson(assets('blockstates', name + '.json'), {
        variants: Object.fromEntries(Object.entries(HORIZONTAL).map(([dir, y]) => [`facing=${dir}`, variant(name, y)])),
    });
}
function orientable(name, front) {
    writeJson(assets('models', 'block', name + '.json'), {
        parent: 'minecraft:block/orientable',
        textures: { top: tex('casing'), front: tex(front), side: tex('casing') },
    });
}
const blockItem = (name, modelName = name) => writeJson(assets('items', name + '.json'), { model: { type: 'minecraft:model', model: model(modelName) } });

writeJson(assets('models', 'block', 'network_controller.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex('controller') } });
horizontalState('network_controller');
orientable('disk_bay', 'disk_bay_front'); horizontalState('disk_bay');
orientable('storage_terminal', 'terminal_front'); horizontalState('storage_terminal');
orientable('pattern_access_terminal', 'pattern_access_front'); horizontalState('pattern_access_terminal'); blockItem('pattern_access_terminal');
orientable('crafting_terminal', 'crafting_terminal_front'); horizontalState('crafting_terminal');
orientable('pattern_assembler', 'pattern_assembler_front'); horizontalState('pattern_assembler');
orientable('network_energy_cell', 'network_energy_cell_front'); horizontalState('network_energy_cell');
orientable('quartz_charger', 'quartz_charger_front'); horizontalState('quartz_charger');
orientable('network_interface', 'network_interface_front'); horizontalState('network_interface');
blockItem('network_interface'); blockItem('pattern_provider');
orientable('disk_io_port', 'disk_io_port_front'); horizontalState('disk_io_port'); blockItem('disk_io_port');
orientable('long_range_bridge', 'long_range_bridge_front'); horizontalState('long_range_bridge'); blockItem('long_range_bridge');
orientable('circuit_press', 'circuit_press_front'); horizontalState('circuit_press');
for (const name of ['resonant_quartz_ore', 'deepslate_resonant_quartz_ore']) {
    writeJson(assets('models', 'block', name + '.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex(name) } });
    writeJson(assets('blockstates', name + '.json'), { variants: { '': { model: model(name) } } });
    blockItem(name);
}
blockItem('quartz_charger'); blockItem('circuit_press');
// o 26.4 não tem mais o modelo cube_top
writeJson(assets('models', 'block', 'disk_workbench.json'), { parent: 'minecraft:block/cube_bottom_top',
    textures: { top: tex('disk_workbench_top'), bottom: tex('casing'), side: tex('disk_workbench_side') } });
horizontalState('disk_workbench'); blockItem('disk_workbench');
writeJson(assets('models', 'block', 'spatial_io_port.json'), { parent: 'minecraft:block/orientable',
    textures: { top: tex('spatial_io_port_top'), front: tex('spatial_io_port_front'), side: tex('spatial_io_port_side') } });
horizontalState('spatial_io_port'); blockItem('spatial_io_port');
for (const name of ['toggle_link', 'inverted_toggle_link']) {
    writeJson(assets('models', 'block', name + '.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex('toggle_link') } });
    writeJson(assets('models', 'block', name + '_on.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex('controller') } });
    const open = name === 'toggle_link';
    writeJson(assets('blockstates', name + '.json'), { variants: {
        'powered=false': { model: model(open ? name : name + '_on') }, 'powered=true': { model: model(open ? name + '_on' : name) } } });
    blockItem(name);
}
// ── lajes, escadas e muros: os estados vêm de um conjunto que o projeto já tem, trocando os modelos ─────────
const SHAPE_BASES = {"resonant_quartz_block":{},"cut_resonant_quartz":{},"smooth_resonant_quartz":{},"resonant_quartz_bricks":{},"chiseled_resonant_quartz":{"side":"chiseled_resonant_quartz_side","top":"chiseled_resonant_quartz_top","bottom":"chiseled_resonant_quartz_bottom"},"resonant_quartz_pillar":{"side":"resonant_quartz_pillar_side","top":"resonant_quartz_pillar_top","bottom":"resonant_quartz_pillar_top"},"signal_crystal_block":{},"meteoric_stone":{},"smooth_meteoric_stone":{},"meteoric_stone_bricks":{},"small_meteoric_stone_bricks":{}};
const SHAPE_NAMES = [];
{
    const template = name => JSON.parse(fs.readFileSync(path.join(RES, 'assets/industrialnexus/blockstates', name + '.json'), 'utf8'));
    const first = entry => Array.isArray(entry) ? entry[0] : entry;
    const remodel = (entry, map) => { const copy = { ...first(entry) }; copy.model = map(copy.model.split('/').pop()); return copy; };
    const stairs = template('clinker_brick_stairs'), wall = template('clinker_brick_wall');
    for (const [base, own] of Object.entries(SHAPE_BASES)) {
        const stem = base.replace(/_block$/, '').replace(/bricks$/, 'brick');
        const textures = { side: tex(own.side ?? base), top: tex(own.top ?? base), bottom: tex(own.bottom ?? base) };
        const block = (suffix, parent, set = textures) => writeJson(assets('models', 'block', stem + suffix + '.json'), { parent: 'minecraft:block/' + parent, textures: set });
        // laje
        block('_slab', 'slab'); block('_slab_top', 'slab_top');
        writeJson(assets('blockstates', stem + '_slab.json'), { variants: {
            'type=bottom': { model: model(stem + '_slab') }, 'type=top': { model: model(stem + '_slab_top') }, 'type=double': { model: model(base) } } });
        blockItem(stem + '_slab');
        // escada
        block('_stairs', 'stairs'); block('_stairs_inner', 'inner_stairs'); block('_stairs_outer', 'outer_stairs');
        writeJson(assets('blockstates', stem + '_stairs.json'), { variants: Object.fromEntries(Object.entries(stairs.variants).map(([key, entry]) =>
            [key, remodel(entry, old => model(stem + '_stairs' + (old.endsWith('_inner') ? '_inner' : old.endsWith('_outer') ? '_outer' : '')))])) });
        blockItem(stem + '_stairs');
        // muro
        const wallTexture = { wall: textures.side };
        block('_wall_post', 'template_wall_post', wallTexture); block('_wall_side', 'template_wall_side', wallTexture);
        block('_wall_side_tall', 'template_wall_side_tall', wallTexture); block('_wall_inventory', 'wall_inventory', wallTexture);
        writeJson(assets('blockstates', stem + '_wall.json'), { multipart: wall.multipart.map(part => ({ ...part,
            apply: remodel(part.apply, old => model(stem + '_wall' + (old.endsWith('_side_tall') ? '_side_tall' : old.endsWith('_side') ? '_side' : '_post'))) })) });
        blockItem(stem + '_wall', stem + '_wall_inventory');
        SHAPE_NAMES.push([stem + '_slab', base, 'slab'], [stem + '_stairs', base, 'stairs'], [stem + '_wall', base, 'wall']);
    }
}
writeJson(assets('models', 'block', 'disk_chest.json'), { parent: 'minecraft:block/orientable',
    textures: { top: tex('disk_chest_top'), front: tex('disk_chest_front'), side: tex('casing') } });
horizontalState('disk_chest'); blockItem('disk_chest');
// ── quartzo que cresce ────────────────────────────────────────────────────
writeJson(assets('models', 'block', 'budding_resonant_quartz.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex('budding_resonant_quartz') } });
writeJson(assets('blockstates', 'budding_resonant_quartz.json'), { variants: { '': { model: model('budding_resonant_quartz') } } });
blockItem('budding_resonant_quartz');
const BUDS = ['small_quartz_bud', 'medium_quartz_bud', 'large_quartz_bud', 'quartz_cluster'];
for (const name of BUDS) {
    writeJson(assets('models', 'block', name + '.json'), { parent: 'minecraft:block/cross', textures: { cross: tex(name) } });
    writeJson(assets('blockstates', name + '.json'), { variants: {
        'facing=up': { model: model(name) }, 'facing=down': { model: model(name), x: 180 },
        'facing=north': { model: model(name), x: 90 }, 'facing=south': { model: model(name), x: 90, y: 180 },
        'facing=west': { model: model(name), x: 90, y: 270 }, 'facing=east': { model: model(name), x: 90, y: 90 } } });
    writeJson(assets('models', 'item', name + '.json'), { parent: 'minecraft:item/generated', textures: { layer0: tex(name) } });
    writeJson(assets('items', name + '.json'), { model: { type: 'minecraft:model', model: `${NS}:item/${name}` } });
}
writeJson(assets('models', 'block', 'growth_accelerator.json'), { parent: 'minecraft:block/cube_bottom_top',
    textures: { top: tex('growth_accelerator_top'), bottom: tex('growth_accelerator_bottom'), side: tex('growth_accelerator_side') } });
horizontalState('growth_accelerator'); blockItem('growth_accelerator');
writeJson(assets('items', 'meteorite_compass.json'), { model: { type: 'minecraft:composite', models: [
    { type: 'minecraft:model', model: `${NS}:item/meteorite_compass_base` }, { type: 'minecraft:model', model: `${NS}:item/meteorite_compass_pointer` }] } });
writeJson(data('recipe', 'meteorite_compass.json'), { type: 'minecraft:crafting_shaped', category: 'equipment', pattern: [' i ', 'iqi', ' i '],
    key: { i: 'minecraft:iron_ingot', q: `${NS}:charged_resonant_quartz` }, result: { count: 1, id: `${NS}:meteorite_compass` } });
for (const name of ['resonant_quartz_cutting_knife', 'nether_quartz_cutting_knife']) {
    writeJson(assets('models', 'item', name + '.json'), { parent: 'minecraft:item/handheld', textures: { layer0: `${NS}:item/${name}` } });
    writeJson(assets('items', name + '.json'), { model: { type: 'minecraft:model', model: `${NS}:item/${name}` } });
}
writeJson(data('recipe', 'resonant_quartz_cutting_knife.json'), { type: 'minecraft:crafting_shaped', category: 'equipment', pattern: ['  s', 'is ', 'qq '],
    key: { s: 'minecraft:stick', i: 'minecraft:iron_ingot', q: `${NS}:resonant_quartz` }, result: { count: 1, id: `${NS}:resonant_quartz_cutting_knife` } });
writeJson(data('recipe', 'nether_quartz_cutting_knife.json'), { type: 'minecraft:crafting_shaped', category: 'equipment', pattern: ['  s', 'is ', 'qq '],
    key: { s: 'minecraft:stick', i: 'minecraft:iron_ingot', q: 'minecraft:quartz' }, result: { count: 1, id: `${NS}:nether_quartz_cutting_knife` } });
writeJson(data('recipe', 'spatial_pylon.json'), { type: 'minecraft:crafting_shaped', category: 'misc', pattern: ['gcg', 'gsg', 'gcg'],
    key: { g: `${NS}:quartz_glass`, c: `${NS}:data_cable`, s: `${NS}:signal_crystal` }, result: { count: 1, id: `${NS}:spatial_pylon` } });
for (const name of ['matter_cannon', 'color_applicator']) {
    writeJson(assets('items', name + '.json'), { model: { type: 'minecraft:model', model: `${NS}:item/${name}` } });
}
for (const name of ['entropy_manipulator', 'charged_staff']) {
    writeJson(assets('models', 'item', name + '.json'), { parent: 'minecraft:item/handheld', textures: { layer0: `${NS}:item/${name}` } });
    writeJson(assets('items', name + '.json'), { model: { type: 'minecraft:model', model: `${NS}:item/${name}` } });
}
orientable('storage_monitor', 'storage_monitor_front'); horizontalState('storage_monitor'); blockItem('storage_monitor');
orientable('conversion_monitor', 'conversion_monitor_front'); horizontalState('conversion_monitor'); blockItem('conversion_monitor');
// o baú: o original desenha com o modelo de baú do jogo; aqui é um modelo parado, com a mesma textura de 64x64
for (const name of ['meteoric_chest', 'smooth_meteoric_chest']) {
    const q = (u0, v0, u1, v1) => [u0 / 4, v0 / 4, u1 / 4, v1 / 4];
    const sides = (v0, v1) => ({ north: { uv: q(14, v1, 28, v0), texture: '#chest' }, west: { uv: q(28, v1, 42, v0), texture: '#chest' },
        south: { uv: q(42, v1, 56, v0), texture: '#chest' }, east: { uv: q(0, v1, 14, v0), texture: '#chest' } });
    writeJson(assets('models', 'block', name + '.json'), { parent: 'minecraft:block/block', textures: { chest: tex(name), particle: tex('meteoric_stone') },
        elements: [
            { from: [1, 0, 1], to: [15, 10, 15], faces: { ...sides(33, 43), down: { uv: q(14, 19, 28, 33), texture: '#chest' }, up: { uv: q(28, 19, 42, 33), texture: '#chest' } } },
            { from: [1, 10, 1], to: [15, 14, 15], faces: { ...sides(14, 18), up: { uv: q(28, 0, 42, 14), texture: '#chest' } } },
            { from: [7, 7, 0], to: [9, 11, 1], faces: Object.fromEntries(['north', 'east', 'west', 'up', 'down'].map(face => [face, { uv: q(1, 1, 3, 5), texture: '#chest' }])) },
        ] });
    horizontalState(name); blockItem(name);
}
writeJson(assets('blockstates', 'meteoric_tank.json'), { variants: { '': { model: model('meteoric_tank') } } });
blockItem('meteoric_tank');
writeJson(assets('blockstates', 'light_detector.json'), { variants: {
    'facing=up': { model: model('light_detector_standing') }, 'facing=down': { model: model('light_detector_standing'), x: 180 },
    'facing=north': { model: model('light_detector_wall') }, 'facing=east': { model: model('light_detector_wall'), y: 90 },
    'facing=south': { model: model('light_detector_wall'), y: 180 }, 'facing=west': { model: model('light_detector_wall'), y: 270 } } });
writeJson(assets('items', 'light_detector.json'), { model: { type: 'minecraft:model', model: model('light_detector_standing') } });
writeJson(assets('blockstates', 'tiny_tnt.json'), { variants: { '': { model: model('tiny_tnt') } } });
// a manivela: base e cabo juntos, virados para a face em que está presa
writeJson(assets('blockstates', 'crank.json'), { multipart: [['up', {}], ['down', { x: 180 }], ['north', { x: 90 }], ['east', { x: 90, y: 90 }],
    ['south', { x: 90, y: 180 }], ['west', { x: 90, y: 270 }]].flatMap(([facing, turn]) => ['crank_base', 'crank_handle'].map(part =>
        ({ when: { facing }, apply: { model: model(part), ...turn } }))) });
writeJson(assets('items', 'crank.json'), { model: { type: 'minecraft:composite', models: [
    { type: 'minecraft:model', model: model('crank_base') }, { type: 'minecraft:model', model: model('crank_handle') }] } });
writeJson(data('machine_recipe', 'macerator_resonant_quartz_dust.json'), { machine: 'macerator', input: `${NS}:resonant_quartz`, result: `${NS}:resonant_quartz_dust` });
writeJson(data('machine_recipe', 'macerator_meteoric_dust.json'), { machine: 'macerator', input: `${NS}:meteoric_stone`, result: `${NS}:meteoric_dust` });
writeJson(data('recipe', 'quartz_glass_from_dust.json'), { type: 'minecraft:crafting_shaped', category: 'building', pattern: ['dgd', 'gdg', 'dgd'],
    key: { d: `${NS}:resonant_quartz_dust`, g: 'minecraft:glass' }, result: { count: 4, id: `${NS}:quartz_glass` } });
writeJson(data('recipe', 'meteoric_stone_from_dust.json'), { type: 'minecraft:crafting_shaped', category: 'building', pattern: ['dd', 'dd'],
    key: { d: `${NS}:meteoric_dust` }, result: { count: 1, id: `${NS}:meteoric_stone` } });
writeJson(assets('items', 'tiny_tnt.json'), { model: { type: 'minecraft:model', model: model('tiny_tnt') } });
writeJson(assets('models', 'block', 'spatial_anchor.json'), { parent: 'minecraft:block/orientable',
    textures: { top: tex('spatial_anchor_top'), front: tex('spatial_anchor_front'), side: tex('spatial_anchor_side') } });
horizontalState('spatial_anchor'); blockItem('spatial_anchor');
writeJson(assets('models', 'block', 'crafting_coprocessor.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex('crafting_coprocessor') } });
writeJson(assets('blockstates', 'crafting_coprocessor.json'), { variants: { '': { model: model('crafting_coprocessor') } } });
blockItem('crafting_coprocessor');
writeJson(assets('models', 'block', 'spatial_pylon.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex('spatial_pylon') } });
writeJson(assets('blockstates', 'spatial_pylon.json'), { variants: { '': { model: model('spatial_pylon') } } });
blockItem('spatial_pylon');
for (const name of ['crafting_unit', 'crafting_storage_1k', 'crafting_storage_4k', 'crafting_storage_16k', 'crafting_storage_64k', 'crafting_storage_256k']) {
    writeJson(assets('models', 'block', name + '.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex(name) } });
    writeJson(assets('blockstates', name + '.json'), { variants: { '': { model: model(name) } } });
    blockItem(name);
}
writeJson(assets('models', 'block', 'crafting_monitor.json'), { parent: 'minecraft:block/orientable',
    textures: { top: tex('crafting_unit'), front: tex('crafting_monitor_front'), side: tex('crafting_unit') } });
horizontalState('crafting_monitor'); blockItem('crafting_monitor');
orientable('dense_energy_cell', 'dense_energy_cell_front'); horizontalState('dense_energy_cell'); blockItem('dense_energy_cell');
for (const [name, texture] of [['creative_energy_cell', 'creative_energy_cell'], ['energy_acceptor', 'energy_acceptor'], ['quartz_glass', 'quartz_glass'], ['vibrant_quartz_glass', 'quartz_glass']]) {
    writeJson(assets('models', 'block', name + '.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex(texture) } });
    writeJson(assets('blockstates', name + '.json'), { variants: { '': { model: model(name) } } });
    blockItem(name);
}
writeJson(assets('blockstates', 'quartz_fixture.json'), { variants: {
    'facing=up': { model: model('quartz_fixture_standing') }, 'facing=down': { model: model('quartz_fixture_standing'), x: 180 },
    'facing=north': { model: model('quartz_fixture_wall') }, 'facing=east': { model: model('quartz_fixture_wall'), y: 90 },
    'facing=south': { model: model('quartz_fixture_wall'), y: 180 }, 'facing=west': { model: model('quartz_fixture_wall'), y: 270 } } });
writeJson(assets('items', 'quartz_fixture.json'), { model: { type: 'minecraft:model', model: `${NS}:item/quartz_fixture` } });
writeJson(assets('models', 'block', 'vibration_chamber.json'), { parent: 'minecraft:block/orientable',
    textures: { top: tex('vibration_chamber_top'), front: tex('vibration_chamber_front'), side: tex('vibration_chamber_side') } });
horizontalState('vibration_chamber'); blockItem('vibration_chamber');
writeJson(assets('models', 'block', 'matter_condenser.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex('matter_condenser') } });
horizontalState('matter_condenser'); blockItem('matter_condenser');
for (const name of ["resonant_quartz_block","cut_resonant_quartz","smooth_resonant_quartz","resonant_quartz_bricks","signal_crystal_block","meteoric_stone","smooth_meteoric_stone","meteoric_stone_bricks","small_meteoric_stone_bricks"]) {
    writeJson(assets('models', 'block', name + '.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex(name) } });
    writeJson(assets('blockstates', name + '.json'), { variants: { '': { model: model(name) } } });
    blockItem(name);
}
writeJson(assets('models', 'block', 'chiseled_resonant_quartz.json'), { parent: 'minecraft:block/cube_bottom_top',
    textures: { top: tex('chiseled_resonant_quartz_top'), bottom: tex('chiseled_resonant_quartz_bottom'), side: tex('chiseled_resonant_quartz_side') } });
writeJson(assets('blockstates', 'chiseled_resonant_quartz.json'), { variants: { '': { model: model('chiseled_resonant_quartz') } } });
blockItem('chiseled_resonant_quartz');
writeJson(assets('models', 'block', 'resonant_quartz_pillar.json'), { parent: 'minecraft:block/cube_column',
    textures: { end: tex('resonant_quartz_pillar_top'), side: tex('resonant_quartz_pillar_side') } });
writeJson(assets('blockstates', 'resonant_quartz_pillar.json'), { variants: {
    'axis=y': { model: model('resonant_quartz_pillar') }, 'axis=z': { model: model('resonant_quartz_pillar'), x: 90 },
    'axis=x': { model: model('resonant_quartz_pillar'), x: 90, y: 90 } } });
blockItem('resonant_quartz_pillar');
writeJson(assets('models', 'block', 'wireless_access_point.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex('wireless_access_point') } });
writeJson(assets('blockstates', 'wireless_access_point.json'), { variants: { '': { model: model('wireless_access_point') } } });
writeJson(assets('models', 'block', 'network_port.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex('network_port') } });
writeJson(assets('blockstates', 'network_port.json'), { variants: { '': { model: model('network_port') } } });
for (const name of ['p2p_tunnel', 'import_bus', 'export_bus', 'storage_bus', 'level_emitter', 'fluid_import_bus', 'fluid_export_bus', 'placement_plane', 'breaking_plane', 'pattern_provider']) {
    orientable(name, name + '_front');
    writeJson(assets('blockstates', name + '.json'), {
        variants: {
            ...Object.fromEntries(Object.entries(HORIZONTAL).map(([dir, y]) => [`facing=${dir}`, variant(name, y)])),
            'facing=up': variant(name, 0, 270),
            'facing=down': variant(name, 0, 90),
        },
    });
}
for (const name of ['network_controller', 'disk_bay', 'pattern_assembler', 'storage_terminal', 'crafting_terminal', 'network_port', 'wireless_access_point', 'p2p_tunnel', 'import_bus', 'export_bus', 'storage_bus', 'level_emitter', 'fluid_import_bus', 'fluid_export_bus', 'placement_plane', 'breaking_plane', 'network_energy_cell']) blockItem(name);

// cabo: um miolo e um braço por direção ligada
const CABLE = { particle: tex('data_cable'), cable: tex('data_cable') };
const faces = () => Object.fromEntries(['down', 'up', 'north', 'south', 'west', 'east'].map(f => [f, { texture: '#cable' }]));
const element = (from, to) => ({ from, to, faces: faces() });
const ARMS = {
    north: [[5, 5, 0], [11, 11, 5]], south: [[5, 5, 11], [11, 11, 16]], west: [[0, 5, 5], [5, 11, 11]],
    east: [[11, 5, 5], [16, 11, 11]], down: [[5, 0, 5], [11, 5, 11]], up: [[5, 11, 5], [11, 16, 11]],
};
const CORE = [[5, 5, 5], [11, 11, 11]];
writeJson(assets('models', 'block', 'data_cable_core.json'), { parent: 'minecraft:block/block', textures: CABLE, elements: [element(...CORE)] });
for (const [dir, box] of Object.entries(ARMS)) {
    writeJson(assets('models', 'block', `data_cable_${dir}.json`), { parent: 'minecraft:block/block', textures: CABLE, elements: [element(...box)] });
}
writeJson(assets('models', 'block', 'data_cable_inventory.json'), {
    parent: 'minecraft:block/block', textures: CABLE, elements: [element(...CORE), element(...ARMS.west), element(...ARMS.east)],
});
// cabos coloridos: o miolo troca de textura conforme a cor; os braços continuam os mesmos
const CABLE_COLORS = { white: 0xf0f0f0, orange: 0xf9801d, magenta: 0xc74ebd, light_blue: 0x3ab3da, yellow: 0xfed83d, lime: 0x80c71f,
    pink: 0xf38baa, gray: 0x474f52, light_gray: 0x9d9d97, cyan: 0x169c9c, purple: 0x8932b8, blue: 0x3c44aa, brown: 0x835432,
    green: 0x5e7c16, red: 0xb02e26, black: 0x1d1d21 };
for (const [color, rgb] of Object.entries(CABLE_COLORS)) {
    const img = image();
    for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) img.px(x, y, shade(rgb, noise(x, y, 7) * 6 - 20));
    for (let i = 0; i < 16; i++) { img.px(i, 7, shade(rgb, 30)); img.px(i, 8, shade(rgb, 50)); img.px(7, i, shade(rgb, 30)); img.px(8, i, shade(rgb, 50)); }
    save(`block/storage/data_cable_${color}`, img);
    writeJson(assets('models', 'block', `data_cable_core_${color}.json`), { parent: 'minecraft:block/block',
        textures: { particle: tex(`data_cable_${color}`), cable: tex(`data_cable_${color}`) }, elements: [element(...CORE)] });
}
writeJson(assets('blockstates', 'data_cable.json'), {
    multipart: [{ when: { color: 'none' }, apply: { model: model('data_cable_core') } },
        ...Object.keys(CABLE_COLORS).map(color => ({ when: { color }, apply: { model: model(`data_cable_core_${color}`) } })),
        ...Object.keys(ARMS).map(dir => ({ when: { [dir]: 'true' }, apply: { model: model(`data_cable_${dir}`) } }))],
});
blockItem('data_cable', 'data_cable_inventory');

// peças presas ao cabo: uma placa na face da frente, um pedaço de cabo atrás e um braço por vizinho da rede
const PART_ARMS = Object.keys(ARMS).map(dir => ({ when: { [dir]: 'true' }, apply: { model: model(`data_cable_${dir}`) } }));
function part(name, front, lo, hi, depth, vertical) {
    const side = { texture: '#side' };
    writeJson(assets('models', 'block', name + '_part.json'), { parent: 'minecraft:block/block',
        textures: { particle: tex(front), front: tex(front), side: tex('casing'), cable: tex('data_cable') },
        elements: [
            { from: [lo, lo, 0], to: [hi, hi, depth], faces: { north: { texture: '#front', uv: [0, 0, 16, 16] }, south: side, up: side, down: side, west: side, east: side } },
            { from: [5, 5, depth], to: [11, 11, 11], faces: faces() },
        ] });
    writeJson(assets('blockstates', name + '.json'), { multipart: [
        ...Object.entries(HORIZONTAL).map(([dir, y]) => ({ when: { facing: dir }, apply: variant(name + '_part', y) })),
        ...(vertical ? [{ when: { facing: 'up' }, apply: variant(name + '_part', 0, 270) }, { when: { facing: 'down' }, apply: variant(name + '_part', 0, 90) }] : []),
        ...PART_ARMS] });
    blockItem(name, name + '_part');
}
for (const name of ['import_bus', 'export_bus', 'storage_bus', 'fluid_import_bus', 'fluid_export_bus']) part(name, name + '_front', 4, 12, 3, true);
part('p2p_tunnel', 'p2p_tunnel_front', 3, 13, 3, true);
part('level_emitter', 'level_emitter_front', 5, 11, 4, true);
for (const name of ['placement_plane', 'breaking_plane']) part(name, name + '_front', 1, 15, 2, true);
part('storage_terminal', 'terminal_front', 2, 14, 2, false);
for (const name of ['crafting_terminal', 'storage_monitor', 'conversion_monitor']) part(name, name + '_front', 2, 14, 2, false);
// o coberto e o denso: as mesmas peças, mais grossas, com as texturas próprias
for (const [name, inset] of [['covered_data_cable', 4], ['dense_data_cable', 3], ['smart_data_cable', 4], ['dense_smart_data_cable', 3]]) {
    const lo = inset, hi = 16 - inset;
    const arms = { north: [[lo, lo, 0], [hi, hi, lo]], south: [[lo, lo, hi], [hi, hi, 16]], west: [[0, lo, lo], [lo, hi, hi]],
        east: [[hi, lo, lo], [16, hi, hi]], down: [[lo, 0, lo], [hi, lo, hi]], up: [[lo, hi, lo], [hi, 16, hi]] };
    const core = [[lo, lo, lo], [hi, hi, hi]];
    const textures = t => ({ particle: tex(t), cable: tex(t) });
    writeJson(assets('models', 'block', `${name}_core.json`), { parent: 'minecraft:block/block', textures: textures(name), elements: [element(...core)] });
    for (const [dir, box] of Object.entries(arms)) {
        writeJson(assets('models', 'block', `${name}_${dir}.json`), { parent: 'minecraft:block/block', textures: textures(name), elements: [element(...box)] });
    }
    writeJson(assets('models', 'block', `${name}_inventory.json`), { parent: 'minecraft:block/block', textures: textures(name),
        elements: [element(...core), element(...arms.west), element(...arms.east)] });
    for (const color of Object.keys(CABLE_COLORS)) {
        writeJson(assets('models', 'block', `${name}_core_${color}.json`), { parent: 'minecraft:block/block',
            textures: textures(`${name}_${color}`), elements: [element(...core)] });
    }
    writeJson(assets('blockstates', name + '.json'), {
        multipart: [{ when: { color: 'none' }, apply: { model: model(`${name}_core`) } },
            ...Object.keys(CABLE_COLORS).map(color => ({ when: { color }, apply: { model: model(`${name}_core_${color}`) } })),
            ...Object.keys(arms).map(dir => ({ when: { [dir]: 'true' }, apply: { model: model(`${name}_${dir}`) } }))],
    });
    blockItem(name, name + '_inventory');
}

const ITEMS = ['resonant_quartz_dust', 'meteoric_dust', 'matter_ball', 'singularity', 'spatial_disk_2', 'spatial_disk_8', 'spatial_disk_16', 'view_disk', 'redstone_card', 'capacity_card', 'inverter_card', 'fuzzy_card', 'linked_crystal', 'resonant_quartz', 'charged_resonant_quartz', 'signal_crystal', 'advanced_processor', 'data_processor', 'disk_housing', 'wireless_terminal', 'blank_pattern', 'crafting_pattern', ...Object.keys(DISKS).map(k => `storage_disk_${k}k`),
    ...Object.keys(FLUID_DISKS).map(k => `fluid_disk_${k}k`)];
for (const name of ITEMS) {
    writeJson(assets('models', 'item', name + '.json'), { parent: 'minecraft:item/generated', textures: { layer0: `${NS}:item/${name}` } });
    writeJson(assets('items', name + '.json'), { model: { type: 'minecraft:model', model: `${NS}:item/${name}` } });
}

for (const kilo of [1, 4, 16, 64, 256]) {
    const name = `portable_fluid_disk_${kilo}k`;
    writeJson(assets('models', 'item', name + '.json'), { parent: 'minecraft:item/generated', textures: {
        layer0: `${NS}:item/portable_fluid_disk_housing`, layer1: `${NS}:item/portable_disk_led`,
        layer2: `${NS}:item/portable_disk_screen`, layer3: `${NS}:item/portable_disk_side_${kilo}k` } });
    writeJson(assets('items', name + '.json'), { model: { type: 'minecraft:model', model: `${NS}:item/${name}` } });
    writeJson(data('recipe', name + '.json'), { type: 'minecraft:crafting_shapeless', category: 'misc',
        ingredients: ['minecraft:bucket', `${NS}:fluid_disk_${kilo}k`, `${NS}:network_energy_cell`], result: { count: 1, id: `${NS}:${name}` } });
}
// os discos portáteis: quatro camadas, como no original (caixa, luz, tela e a faixa do tamanho)
for (const kilo of [1, 4, 16, 64, 256]) {
    const name = `portable_disk_${kilo}k`;
    writeJson(assets('models', 'item', name + '.json'), { parent: 'minecraft:item/generated', textures: {
        layer0: `${NS}:item/portable_disk_housing`, layer1: `${NS}:item/portable_disk_led`,
        layer2: `${NS}:item/portable_disk_screen`, layer3: `${NS}:item/portable_disk_side_${kilo}k` } });
    writeJson(assets('items', name + '.json'), { model: { type: 'minecraft:model', model: `${NS}:item/${name}` } });
    writeJson(data('recipe', name + '.json'), { type: 'minecraft:crafting_shapeless', category: 'misc',
        ingredients: ['minecraft:chest', `${NS}:storage_disk_${kilo}k`, `${NS}:network_energy_cell`], result: { count: 1, id: `${NS}:${name}` } });
}

writeJson(assets('models', 'item', 'memory_card.json'), { parent: 'minecraft:item/generated', textures: {
    layer0: `${NS}:item/memory_card_base`, layer1: `${NS}:item/memory_card_led` } });
writeJson(assets('items', 'memory_card.json'), { model: { type: 'minecraft:model', model: `${NS}:item/memory_card` } });

// as ferramentas: modelo de mão, etiquetas do jogo (encantamentos) e o material de reparo
for (const prefix of ['resonant_quartz_', 'nether_quartz_', 'signal_crystal_']) for (const tool of ['sword', 'pickaxe', 'axe', 'shovel', 'hoe', 'wrench']) {
    if (prefix === 'signal_crystal_' && tool === 'wrench') continue;
    const name = prefix + tool;
    writeJson(assets('models', 'item', name + '.json'), { parent: 'minecraft:item/handheld', textures: { layer0: `${NS}:item/${name}` } });
    writeJson(assets('items', name + '.json'), { model: { type: 'minecraft:model', model: `${NS}:item/${name}` } });
    if (tool === 'wrench') continue;
    const file = path.join(RES, `data/minecraft/tags/item/${tool}s.json`);
    const tag = JSON.parse(fs.readFileSync(file, 'utf8'));
    if (!tag.values.includes(`${NS}:${name}`)) tag.values.push(`${NS}:${name}`);
    writeJson(file, tag);
}
writeJson(data('tags', 'item', 'resonant_quartz_tool_materials.json'), { replace: false, values: [`${NS}:resonant_quartz`] });
writeJson(data('tags', 'item', 'nether_quartz_tool_materials.json'), { replace: false, values: ['minecraft:quartz'] });
writeJson(data('tags', 'item', 'signal_crystal_tool_materials.json'), { replace: false, values: [`${NS}:signal_crystal`] });

// ── saque, etiquetas e receitas ───────────────────────────────────────────
// ── conquistas ────────────────────────────────────────────────────────────
const ADVANCEMENTS = [["quartz","root","resonant_quartz","task",["Pedra que vibra","A Stone That Hums"],["Minere Quartzo Ressonante","Mine Resonant Quartz"]],["charged","quartz","charged_resonant_quartz","task",["Carga completa","Fully Charged"],["Carregue um quartzo no Carregador de Quartzo","Charge a quartz in the Quartz Charger"]],["signal","charged","signal_crystal","task",["Sinal limpo","Clean Signal"],["Faça um Cristal de Sinal","Make a Signal Crystal"]],["processor","signal","data_processor","task",["O miolo de tudo","The Core of It All"],["Faça um Processador de Dados","Make a Data Processor"]],["controller","processor","network_controller","goal",["Um cérebro para a base","A Brain for the Base"],["Monte um Controlador de Rede","Build a Network Controller"]],["disk","controller","storage_disk_1k","task",["Adeus, baús","Goodbye, Chests"],["Faça o primeiro Disco de Armazenamento","Make your first Storage Disk"]],["terminal","disk","storage_terminal","task",["Tudo numa tela","Everything on One Screen"],["Faça um Terminal de Armazenamento","Make a Storage Terminal"]],["crafting","terminal","crafting_terminal","task",["Bancada sem fundo","Bottomless Workbench"],["Faça um Terminal de Fabricação","Make a Crafting Terminal"]],["wireless","terminal","wireless_terminal","goal",["A base no bolso","The Base in Your Pocket"],["Faça um Terminal Sem Fio","Make a Wireless Terminal"]],["portable","disk","portable_disk_1k","task",["Mochila de dados","Data Backpack"],["Faça um Disco Portátil","Make a Portable Disk"]],["big_disk","disk","storage_disk_256k","challenge",["Espaço de sobra","Room to Spare"],["Faça um Disco de Armazenamento de 256k","Make a 256k Storage Disk"]],["automation","controller","import_bus","task",["A rede trabalha","The Network Works"],["Faça um Barramento de Importação","Make an Import Bus"]],["autocraft","automation","pattern_assembler","goal",["Peça e receba","Ask and Receive"],["Faça um Montador de Padrões","Make a Pattern Assembler"]],["dense","controller","dense_data_cable","task",["Tronco principal","Main Trunk"],["Faça um Cabo de Dados Denso","Make a Dense Data Cable"]],["tunnel","dense","p2p_tunnel","goal",["Atalho","Shortcut"],["Faça um Túnel Ponto a Ponto","Make a Point-to-Point Tunnel"]]];
writeJson(data('advancement', 'storage', 'root.json'), {
    criteria: { tick: { trigger: 'minecraft:tick' } },
    display: { announce_to_chat: false, background: 'minecraft:gui/advancements/backgrounds/stone', show_toast: false,
        description: { translate: 'advancements.industrialnexus.storage.root.description' },
        icon: { id: `${NS}:storage_terminal` }, title: { translate: 'advancements.industrialnexus.storage.root.title' } },
    requirements: [['tick']],
});
for (const [name, parent, item, frame] of ADVANCEMENTS) {
    writeJson(data('advancement', 'storage', name + '.json'), {
        parent: `${NS}:storage/${parent}`,
        criteria: { has: { trigger: 'minecraft:inventory_changed', conditions: { items: [{ items: `${NS}:${item}` }] } } },
        display: { frame, icon: { id: `${NS}:${item}` },
            title: { translate: `advancements.industrialnexus.storage.${name}.title` },
            description: { translate: `advancements.industrialnexus.storage.${name}.description` } },
        requirements: [['has']],
    });
}

const BLOCKS = ['spatial_pylon', 'pattern_access_terminal', 'crafting_unit', 'crafting_monitor', 'crafting_storage_1k', 'crafting_storage_4k', 'crafting_storage_16k', 'crafting_storage_64k', 'crafting_storage_256k', 'crank', 'meteoric_chest', 'smooth_meteoric_chest', 'meteoric_tank', 'conversion_monitor', 'light_detector', 'tiny_tnt', 'creative_energy_cell', 'energy_acceptor', 'quartz_glass', 'vibrant_quartz_glass', 'quartz_fixture', 'smart_data_cable', 'dense_smart_data_cable', 'crafting_coprocessor', 'spatial_anchor', 'storage_monitor', 'growth_accelerator', 'disk_chest', ...SHAPE_NAMES.filter(([, , kind]) => kind !== 'slab').map(([name]) => name), 'toggle_link', 'inverted_toggle_link', 'resonant_quartz_block', 'cut_resonant_quartz', 'smooth_resonant_quartz', 'resonant_quartz_bricks', 'signal_crystal_block', 'meteoric_stone', 'smooth_meteoric_stone', 'meteoric_stone_bricks', 'small_meteoric_stone_bricks', 'chiseled_resonant_quartz', 'resonant_quartz_pillar', 'dense_energy_cell', 'vibration_chamber', 'matter_condenser', 'spatial_io_port', 'p2p_tunnel', 'covered_data_cable', 'dense_data_cable', 'disk_workbench', 'disk_io_port', 'long_range_bridge', 'pattern_provider', 'network_interface', 'quartz_charger', 'circuit_press', 'network_controller', 'data_cable', 'disk_bay', 'pattern_assembler', 'storage_terminal', 'crafting_terminal', 'network_port', 'wireless_access_point', 'import_bus', 'export_bus', 'storage_bus', 'level_emitter', 'fluid_import_bus', 'fluid_export_bus', 'placement_plane', 'breaking_plane', 'network_energy_cell'];
for (const name of BLOCKS) {
    writeJson(data('loot_table', 'blocks', name + '.json'), {
        type: 'minecraft:block',
        pools: [{ rolls: 1, entries: [{ type: 'minecraft:item', name: `${NS}:${name}` }], condition: { type: 'minecraft:survives_explosion' } }],
    });
}
{
    const file = path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json');
    const tag = JSON.parse(fs.readFileSync(file, 'utf8'));
    for (const name of BLOCKS) if (!tag.values.includes(`${NS}:${name}`)) tag.values.push(`${NS}:${name}`);
    writeJson(file, tag);
}
// os minérios soltam o quartzo, não o bloco; a geração no mundo fica em worldgen/
const ORES = ['resonant_quartz_ore', 'deepslate_resonant_quartz_ore'];
for (const name of ORES) {
    writeJson(data('loot_table', 'blocks', name + '.json'), {
        type: 'minecraft:block',
        pools: [{ rolls: 1, entries: [{ type: 'minecraft:item', name: `${NS}:resonant_quartz`,
            functions: [{ function: 'minecraft:set_count', count: { type: 'minecraft:uniform', min: 1, max: 2 } }, { function: 'minecraft:explosion_decay' }] }] }],
    });
}
writeJson(data('worldgen', 'feature', 'resonant_quartz_ore.json'), {
    type: 'minecraft:ore', size: 5, discard_chance_on_air_exposure: 0,
    targets: [
        { target: { predicate_type: 'minecraft:tag_match', tag: 'minecraft:stone_ore_replaceables' }, state: { id: `${NS}:resonant_quartz_ore` } },
        { target: { predicate_type: 'minecraft:tag_match', tag: 'minecraft:deepslate_ore_replaceables' }, state: { id: `${NS}:deepslate_resonant_quartz_ore` } },
    ],
});
writeJson(data('worldgen', 'placed_feature', 'resonant_quartz_ore.json'), {
    feature: `${NS}:resonant_quartz_ore`,
    placement: [{ type: 'minecraft:count', count: 6 }, { type: 'minecraft:in_square' },
        { type: 'minecraft:height_range', height: { type: 'minecraft:uniform', min_inclusive: { absolute: -32 }, max_inclusive: { absolute: 48 } } },
        { type: 'minecraft:biome' }],
});
{
    const file = path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json');
    const tag = JSON.parse(fs.readFileSync(file, 'utf8'));
    for (const name of ORES) if (!tag.values.includes(`${NS}:${name}`)) tag.values.push(`${NS}:${name}`);
    writeJson(file, tag);
}
const id = name => name.includes(':') ? name : `${NS}:${name}`;
const shaped = (name, count, pattern, key) => writeJson(data('recipe', name + '.json'), {
    type: 'minecraft:crafting_shaped', category: 'misc', pattern,
    key: Object.fromEntries(Object.entries(key).map(([k, v]) => [k, id(v)])), result: { count, id: id(name) },
});
const shapeless = (name, ingredients) => writeJson(data('recipe', name + '.json'), {
    type: 'minecraft:crafting_shapeless', category: 'misc', ingredients: ingredients.map(id), result: { count: 1, id: id(name) },
});
const MC = n => 'minecraft:' + n;
// o Processador de Dados e o Avançado saem da Prensa de Circuitos (MaterialMachineBlockEntity), não da bancada
fs.rmSync(data('recipe', 'data_processor.json'), { force: true });
shaped('pattern_provider', 1, ['ipi', ' c ', 'isi'], { i: MC('iron_ingot'), p: 'data_processor', c: MC('crafting_table'), s: MC('piston') });
shapeless('network_interface', ['import_bus', 'export_bus', 'data_processor']);
shaped('spatial_io_port', 1, ['ooo', 'pdp', 'iai'], { o: MC('obsidian'), p: MC('ender_pearl'), d: 'disk_io_port', i: MC('iron_ingot'), a: 'advanced_processor' });
shaped('spatial_disk_2', 1, ['gpg', 'pep', 'iii'], { g: MC('glass'), p: MC('ender_pearl'), e: 'data_processor', i: MC('iron_ingot') });
shaped('spatial_disk_8', 1, ['gpg', 'ded', 'iii'], { g: MC('glass'), p: MC('ender_pearl'), d: 'spatial_disk_2', e: 'advanced_processor', i: MC('iron_ingot') });
shaped('spatial_disk_16', 1, ['gpg', 'ded', 'iii'], { g: MC('glass'), p: MC('ender_eye'), d: 'spatial_disk_8', e: 'advanced_processor', i: MC('diamond') });
shaped('disk_io_port', 1, ['ibi', 'pdp', 'iei'], { i: MC('iron_ingot'), b: 'import_bus', d: 'disk_bay', p: 'data_processor', e: 'export_bus' });
shaped('long_range_bridge', 1, ['oeo', 'cac', 'oeo'], { o: MC('obsidian'), e: MC('ender_pearl'), c: 'data_cable', a: 'advanced_processor' });
writeJson(data('recipe', 'linked_crystal.json'), { type: 'minecraft:crafting_shapeless', category: 'misc',
    ingredients: [id('signal_crystal'), id('signal_crystal'), MC('ender_eye')], result: { count: 2, id: id('linked_crystal') } });
shaped('quartz_charger', 1, ['ici', 'rqr', 'iii'], { i: MC('iron_ingot'), c: MC('copper_ingot'), r: MC('redstone'), q: 'resonant_quartz' });
shaped('circuit_press', 1, ['ipi', 'i i', 'ipi'], { i: MC('iron_ingot'), p: MC('piston') });
writeJson(data('recipe', 'signal_crystal.json'), { type: 'minecraft:crafting_shapeless', category: 'misc',
    ingredients: [id('charged_resonant_quartz'), MC('redstone'), MC('quartz')], result: { count: 2, id: id('signal_crystal') } });
shaped('disk_housing', 1, ['grg', 'r r', 'iii'], { g: MC('glass'), r: MC('redstone'), i: MC('iron_ingot') });
shapeless('covered_data_cable', ['data_cable', MC('white_wool')]);
shapeless('dense_data_cable', ['covered_data_cable', 'covered_data_cable', 'covered_data_cable', 'covered_data_cable', MC('redstone'), MC('glowstone_dust')]);
shaped('data_cable', 8, ['ggg', 'rqr', 'ggg'], { g: MC('glass'), r: MC('redstone'), q: 'signal_crystal' });
shaped('network_controller', 1, ['ipi', 'pdp', 'ipi'], { i: MC('iron_ingot'), p: 'data_processor', d: 'advanced_processor' });
shaped('disk_bay', 1, ['iii', 'hph', 'iii'], { i: MC('iron_ingot'), h: 'disk_housing', p: 'data_processor' });
shaped('storage_terminal', 1, ['igi', 'gpg', 'ili'], { i: MC('iron_ingot'), g: MC('glass'), p: 'data_processor', l: MC('glowstone_dust') });
shapeless('crafting_terminal', ['storage_terminal', MC('crafting_table'), 'data_processor']);
shaped('network_port', 1, ['ihi', 'hph', 'ihi'], { i: MC('iron_ingot'), h: MC('hopper'), p: 'data_processor' });
shaped('pattern_assembler', 1, ['ipi', 'pcp', 'ipi'], { i: MC('iron_ingot'), p: 'data_processor', c: MC('crafter') });
shaped('blank_pattern', 4, ['gqg', 'qpq', 'gqg'], { g: MC('glass_pane'), q: MC('quartz'), p: MC('paper') });
shaped('view_disk', 1, ['gqg', 'gpg', 'iii'], { g: MC('glass'), q: 'resonant_quartz', p: 'data_processor', i: MC('iron_ingot') });
shaped('disk_workbench', 1, ['whw', 'ici', 'iii'], { w: MC('white_wool'), h: 'disk_housing', c: MC('chest'), i: MC('iron_ingot') });
shaped('memory_card', 1, ['ppi', 'gsg'], { p: 'data_processor', i: MC('iron_ingot'), g: MC('gold_ingot'), s: MC('redstone') });
shaped('redstone_card', 1, ['rp ', 'iii'], { r: MC('redstone_torch'), p: 'data_processor', i: MC('iron_ingot') });
shaped('capacity_card', 1, ['qp ', 'iii'], { q: 'resonant_quartz', p: 'data_processor', i: MC('iron_ingot') });
shaped('inverter_card', 1, ['tp ', 'iii'], { t: MC('comparator'), p: 'data_processor', i: MC('iron_ingot') });
shaped('fuzzy_card', 1, ['wp ', 'ggg'], { w: MC('white_wool'), p: 'advanced_processor', g: MC('gold_ingot') });
shaped('resonant_quartz_sword', 1, ['q', 'q', 's'], { q: 'resonant_quartz', s: MC('stick') });
shaped('resonant_quartz_pickaxe', 1, ['qqq', ' s ', ' s '], { q: 'resonant_quartz', s: MC('stick') });
shaped('resonant_quartz_axe', 1, ['qq', 'qs', ' s'], { q: 'resonant_quartz', s: MC('stick') });
shaped('resonant_quartz_shovel', 1, ['q', 's', 's'], { q: 'resonant_quartz', s: MC('stick') });
shaped('resonant_quartz_hoe', 1, ['qq', ' s', ' s'], { q: 'resonant_quartz', s: MC('stick') });
shaped('resonant_quartz_wrench', 1, ['q q', ' q ', ' q '], { q: 'resonant_quartz' });
shaped('nether_quartz_sword', 1, ['q', 'q', 's'], { q: MC('quartz'), s: MC('stick') });
shaped('nether_quartz_pickaxe', 1, ['qqq', ' s ', ' s '], { q: MC('quartz'), s: MC('stick') });
shaped('nether_quartz_axe', 1, ['qq', 'qs', ' s'], { q: MC('quartz'), s: MC('stick') });
shaped('nether_quartz_shovel', 1, ['q', 's', 's'], { q: MC('quartz'), s: MC('stick') });
shaped('nether_quartz_hoe', 1, ['qq', ' s', ' s'], { q: MC('quartz'), s: MC('stick') });
shaped('nether_quartz_wrench', 1, ['q q', ' q ', ' q '], { q: MC('quartz') });
shaped('quartz_glass', 4, ['gqg', 'qgq', 'gqg'], { g: MC('glass'), q: 'resonant_quartz' });
shaped('vibrant_quartz_glass', 8, ['ggg', 'gdg', 'ggg'], { g: 'quartz_glass', d: MC('glowstone_dust') });
shaped('quartz_fixture', 2, ['q', 'i'], { q: 'resonant_quartz', i: MC('iron_ingot') });
shaped('meteoric_chest', 1, ['sss', 's s', 'sss'], { s: 'meteoric_stone' });
shaped('smooth_meteoric_chest', 1, ['sss', 's s', 'sss'], { s: 'smooth_meteoric_stone' });
shaped('meteoric_tank', 1, ['sgs', 'g g', 'sgs'], { s: 'meteoric_stone', g: MC('glass') });
shaped('crank', 1, ['sss', '  s', '  s'], { s: MC('stick') });
shaped('light_detector', 1, ['q', 'i'], { q: MC('quartz'), i: MC('iron_ingot') });
shaped('tiny_tnt', 4, ['gs', 'sg'], { g: MC('gunpowder'), s: MC('sand') });
shapeless('conversion_monitor', ['storage_monitor', 'import_bus', 'export_bus']);
for (const tool of ['sword', 'pickaxe', 'axe', 'shovel', 'hoe']) shapeless('signal_crystal_' + tool, ['resonant_quartz_' + tool, 'signal_crystal_block']);
shaped('energy_acceptor', 1, ['igi', 'gsg', 'igi'], { i: MC('iron_ingot'), g: 'quartz_glass', s: 'signal_crystal' });
shaped('wireless_access_point', 1, [' e ', 'ipi', 'iri'], { e: MC('ender_pearl'), i: MC('iron_ingot'), p: 'data_processor', r: MC('redstone_block') });
shapeless('wireless_terminal', ['storage_terminal', MC('ender_pearl'), 'data_processor']);
shaped('p2p_tunnel', 2, ['ici', 'pap', 'ici'], { i: MC('iron_ingot'), c: 'covered_data_cable', p: MC('ender_pearl'), a: 'advanced_processor' });
shaped('import_bus', 1, ['ipi', ' h ', 'isi'], { i: MC('iron_ingot'), p: 'data_processor', h: MC('hopper'), s: MC('sticky_piston') });
shaped('level_emitter', 1, ['iti', ' p ', 'iii'], { i: MC('iron_ingot'), t: MC('redstone_torch'), p: 'data_processor' });
shaped('fluid_import_bus', 1, ['ipi', ' b ', 'isi'], { i: MC('iron_ingot'), p: 'data_processor', b: MC('bucket'), s: MC('sticky_piston') });
shaped('fluid_export_bus', 1, ['ipi', ' b ', 'isi'], { i: MC('iron_ingot'), p: 'data_processor', b: MC('bucket'), s: MC('piston') });
shaped('placement_plane', 1, ['ipi', ' d ', 'iii'], { i: MC('iron_ingot'), p: 'data_processor', d: MC('dispenser') });
shaped('breaking_plane', 1, ['ipi', ' x ', 'iii'], { i: MC('iron_ingot'), p: 'data_processor', x: MC('iron_pickaxe') });
// a laje dupla solta duas
for (const [name, , kind] of SHAPE_NAMES) {
    if (kind !== 'slab') continue;
    writeJson(data('loot_table', 'blocks', name + '.json'), { type: 'minecraft:block', pools: [{ rolls: 1, entries: [{ type: 'minecraft:item', name: `${NS}:${name}`,
        functions: [{ function: 'minecraft:set_count', count: 2, add: false,
            conditions: [{ condition: 'minecraft:block_state_property', block: `${NS}:${name}`, properties: { type: 'double' } }] },
            { function: 'minecraft:explosion_decay' }] }] }] });
}
for (const [name, base, kind] of SHAPE_NAMES) {
    if (kind === 'slab') shaped(name, 6, ['bbb'], { b: base });
    else if (kind === 'stairs') shaped(name, 4, ['b  ', 'bb ', 'bbb'], { b: base });
    else shaped(name, 6, ['bbb', 'bbb'], { b: base });
}
for (const [tag, kind] of [['slabs', 'slab'], ['stairs', 'stairs'], ['walls', 'wall']]) {
    for (const folder of ['block']) {
        const file = path.join(RES, 'data/minecraft/tags', folder, tag + '.json');
        const json = JSON.parse(fs.readFileSync(file, 'utf8'));
        for (const [name, , k] of SHAPE_NAMES) if (k === kind && !json.values.includes(`${NS}:${name}`)) json.values.push(`${NS}:${name}`);
        writeJson(file, json);
    }
}
{
    const file = path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json');
    const tag = JSON.parse(fs.readFileSync(file, 'utf8'));
    for (const [name] of SHAPE_NAMES) if (!tag.values.includes(`${NS}:${name}`)) tag.values.push(`${NS}:${name}`);
    writeJson(file, tag);
}
// o brotador quebrado vira bloco comum; os brotos não soltam nada; o aglomerado solta o quartzo
writeJson(data('loot_table', 'blocks', 'budding_resonant_quartz.json'), { type: 'minecraft:block', pools: [{ rolls: 1,
    entries: [{ type: 'minecraft:item', name: `${NS}:resonant_quartz_block` }], conditions: [{ condition: 'minecraft:survives_explosion' }] }] });
for (const name of BUDS.slice(0, 3)) writeJson(data('loot_table', 'blocks', name + '.json'), { type: 'minecraft:block', pools: [] });
writeJson(data('loot_table', 'blocks', 'quartz_cluster.json'), { type: 'minecraft:block', pools: [{ rolls: 1, entries: [{ type: 'minecraft:item', name: `${NS}:resonant_quartz`,
    functions: [{ function: 'minecraft:set_count', count: 4 }, { function: 'minecraft:explosion_decay' }] }] }] });
{
    const file = path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json');
    const tag = JSON.parse(fs.readFileSync(file, 'utf8'));
    for (const name of ['budding_resonant_quartz', ...BUDS]) if (!tag.values.includes(`${NS}:${name}`)) tag.values.push(`${NS}:${name}`);
    writeJson(file, tag);
}
writeJson(data('recipe', 'budding_resonant_quartz.json'), { type: 'minecraft:crafting_shapeless', category: 'misc',
    ingredients: [id('resonant_quartz_block'), id('charged_resonant_quartz'), id('charged_resonant_quartz'), MC('water_bucket')],
    result: { count: 1, id: id('budding_resonant_quartz') } });
shaped('growth_accelerator', 1, ['ici', 'sps', 'ici'], { i: MC('iron_ingot'), c: 'covered_data_cable', s: 'signal_crystal', p: 'data_processor' });
shaped('entropy_manipulator', 1, [' sc', ' ip', 'i  '], { s: 'signal_crystal', c: 'network_energy_cell', i: MC('iron_ingot'), p: 'data_processor' });
shaped('charged_staff', 1, ['  q', ' i ', 'i  '], { q: 'charged_resonant_quartz', i: MC('iron_ingot') });
shapeless('smart_data_cable', ['covered_data_cable', MC('redstone'), MC('glowstone_dust')]);
shapeless('dense_smart_data_cable', ['dense_data_cable', MC('redstone'), MC('glowstone_dust')]);
shapeless('pattern_access_terminal', ['storage_terminal', 'pattern_provider']);
shaped('crafting_unit', 1, ['ipi', 'p p', 'ipi'], { i: MC('iron_ingot'), p: 'data_processor' });
shapeless('crafting_monitor', ['crafting_unit', 'storage_monitor']);
for (const kilo of [1, 4, 16, 64, 256]) shapeless('crafting_storage_' + kilo + 'k', ['crafting_unit', 'storage_disk_' + kilo + 'k']);
shaped('crafting_coprocessor', 1, ['iai', 'aba', 'iai'], { i: MC('iron_ingot'), a: 'advanced_processor', b: MC('crafting_table') });
shaped('spatial_anchor', 1, ['opo', 'pap', 'oio'], { o: MC('obsidian'), p: MC('ender_pearl'), a: 'advanced_processor', i: 'network_interface' });
shapeless('storage_monitor', ['storage_terminal', 'level_emitter']);
writeJson(data('worldgen', 'feature', 'meteorite.json'), { type: `${NS}:meteorite` });
writeJson(data('worldgen', 'placed_feature', 'meteorite.json'), { feature: `${NS}:meteorite`,
    placement: [{ type: 'minecraft:rarity_filter', chance: 160 }, { type: 'minecraft:in_square' },
        { type: 'minecraft:heightmap', heightmap: 'OCEAN_FLOOR_WG' }, { type: 'minecraft:biome' }] });
shaped('matter_cannon', 1, ['iis', 'pcg', 'i  '], { i: MC('iron_ingot'), s: 'signal_crystal', p: 'advanced_processor', c: 'network_energy_cell', g: MC('glass') });
shaped('color_applicator', 1, [' sw', ' ip', 'i  '], { s: 'signal_crystal', w: MC('white_wool'), i: MC('iron_ingot'), p: 'data_processor' });
shaped('disk_chest', 1, ['iti', 'ihi', 'ici'], { i: MC('iron_ingot'), t: 'storage_terminal', h: 'disk_housing', c: MC('chest') });
shaped('toggle_link', 1, ['c', 'l', 'c'], { c: 'covered_data_cable', l: MC('lever') });
writeJson(data('recipe', 'inverted_toggle_link.json'), { type: 'minecraft:crafting_shapeless', category: 'misc',
    ingredients: [id('toggle_link'), MC('redstone_torch')], result: { count: 1, id: id('inverted_toggle_link') } });
shaped('dense_energy_cell', 1, ['ccc', 'cac', 'ccc'], { c: 'network_energy_cell', a: 'advanced_processor' });
shaped('vibration_chamber', 1, ['iii', 'ifi', 'ipi'], { i: MC('iron_ingot'), f: MC('furnace'), p: 'data_processor' });
shaped('matter_condenser', 1, ['igi', 'gsg', 'igi'], { i: MC('iron_ingot'), g: MC('glass'), s: 'signal_crystal' });
shaped('resonant_quartz_block', 1, ['qq', 'qq'], { q: 'resonant_quartz' });
writeJson(data('recipe', 'resonant_quartz_from_block.json'), { type: 'minecraft:crafting_shapeless', category: 'misc', ingredients: [id('resonant_quartz_block')], result: { count: 4, id: id('resonant_quartz') } });
shaped('cut_resonant_quartz', 4, ['qq', 'qq'], { q: 'resonant_quartz_block' });
shaped('resonant_quartz_bricks', 4, ['qq', 'qq'], { q: 'cut_resonant_quartz' });
shaped('resonant_quartz_pillar', 2, ['q', 'q'], { q: 'resonant_quartz_block' });
shaped('chiseled_resonant_quartz', 2, ['q', 'q'], { q: 'cut_resonant_quartz' });
shaped('signal_crystal_block', 1, ['qq', 'qq'], { q: 'signal_crystal' });
writeJson(data('recipe', 'signal_crystal_from_block.json'), { type: 'minecraft:crafting_shapeless', category: 'misc', ingredients: [id('signal_crystal_block')], result: { count: 4, id: id('signal_crystal') } });
shaped('meteoric_stone', 8, ['ddd', 'dqd', 'ddd'], { d: MC('cobbled_deepslate'), q: 'charged_resonant_quartz' });
shaped('meteoric_stone_bricks', 4, ['qq', 'qq'], { q: 'smooth_meteoric_stone' });
shaped('small_meteoric_stone_bricks', 4, ['qq', 'qq'], { q: 'meteoric_stone_bricks' });
for (const [name, from] of [['smooth_resonant_quartz', 'resonant_quartz_block'], ['smooth_meteoric_stone', 'meteoric_stone']]) {
    writeJson(data('recipe', name + '.json'), { type: 'minecraft:smelting', category: 'blocks', cookingtime: 200, experience: 0.1,
        ingredient: `${NS}:${from}`, result: { id: `${NS}:${name}` } });
}
shaped('network_energy_cell', 1, ['iri', 'rpr', 'iri'], { i: MC('iron_ingot'), r: MC('redstone_block'), p: 'data_processor' });
shaped('storage_bus', 1, ['ipi', ' c ', 'ihi'], { i: MC('iron_ingot'), p: 'data_processor', c: MC('chest'), h: MC('hopper') });
shaped('export_bus', 1, ['ipi', ' h ', 'isi'], { i: MC('iron_ingot'), p: 'data_processor', h: MC('hopper'), s: MC('piston') });
// cada disco é uma carcaça, um processador e o material do tamanho (não se faz um disco maior juntando menores:
// o que estivesse guardado neles se perderia)
shapeless('fluid_disk_1k', ['disk_housing', 'data_processor', MC('bucket'), MC('quartz')]);
shapeless('fluid_disk_4k', ['disk_housing', 'data_processor', MC('bucket'), MC('gold_ingot')]);
shapeless('fluid_disk_16k', ['disk_housing', 'data_processor', MC('bucket'), MC('diamond')]);
shapeless('fluid_disk_64k', ['disk_housing', 'advanced_processor', MC('bucket'), MC('diamond_block')]);
shapeless('fluid_disk_256k', ['disk_housing', 'advanced_processor', MC('bucket'), MC('emerald_block')]);
shapeless('storage_disk_1k', ['disk_housing', 'data_processor', MC('quartz'), MC('quartz')]);
shapeless('storage_disk_4k', ['disk_housing', 'data_processor', MC('quartz_block'), MC('gold_ingot')]);
shapeless('storage_disk_16k', ['disk_housing', 'data_processor', MC('diamond'), MC('diamond')]);
shapeless('storage_disk_64k', ['disk_housing', 'advanced_processor', MC('diamond_block')]);
shapeless('storage_disk_256k', ['disk_housing', 'advanced_processor', MC('netherite_ingot')]);

// ── livro-guia: a aba "storage" (os capítulos e o mapa ficam em nexus/GuideContents) ──
const g = (chapter, title, pages) => Object.fromEntries([[`guide.industrialnexus.storage.${chapter}.title`, title],
    ...pages.map((page, i) => [`guide.industrialnexus.storage.${chapter}.${i + 1}`, page])]);
const GUIDE = {
    'gui.industrialnexus.guide.part.storage': ['Armazém', 'Storage'],
    ...g('intro', ['Tudo num lugar só', 'Everything in one place'], [
        ['O Armazenamento Avançado troca fileiras de baús por uma rede: os itens ficam guardados em discos, e um terminal mostra tudo junto, com busca. A rede é feita de aparelhos ligados entre si e de um controlador que paga a energia de todos.',
            'Advanced Storage replaces rows of chests with a network: items are kept on disks, and a terminal shows everything together, with search. The network is made of devices linked to each other and one controller that pays the energy for all of them.'],
        ['O Processador de Dados é o miolo de todo aparelho; a Carcaça de Disco é a caixa de todo disco. Comece por eles. Nada aqui pede minério novo: quartzo, redstone, ferro e ouro bastam para a primeira rede.',
            'The Data Processor is the core of every device; the Disk Housing is the shell of every disk. Start with them. Nothing here needs a new ore: quartz, redstone, iron and gold are enough for the first network.'],
    ]),
    ...g('controller', ['Controlador e cabos', 'Controller and cables'], [
        ['O Controlador de Rede recebe energia do Craft Energy em 220 MV, até 4.400 CW, e guarda uma reserva de 50 CWh. A cada tique ele gasta 200 CW por si, 50 CW por aparelho ligado e 25 CW por disco. A tela dele mostra a conta.',
            'The Network Controller takes Craft Energy power at 220 MV, up to 4,400 CW, and keeps a 50 CWh reserve. Every tick it spends 200 CW for itself, 50 CW per linked device and 25 CW per disk. Its screen shows the bill.'],
        ['Sem energia a rede para: nada entra nem sai, mas os discos não perdem nada. Uma rede só pode ter um controlador; com dois, ela também para. Aparelhos encostados já se ligam sozinhos, e o Cabo de Dados liga os que estão longe. Um corante pinta o cabo (balde de água limpa): cabos de cores diferentes não se ligam, e duas redes passam lado a lado.',
            'Without power the network stops: nothing goes in or out, but the disks lose nothing. A network can only have one controller; with two, it stops as well. Devices touching each other link on their own, and the Data Cable links the ones far apart. A dye paints the cable (a water bucket cleans it): cables of different colours do not link, so two networks can run side by side.'],
    ]),
    ...g('disks', ['Baia e discos', 'Bay and disks'], [
        ['A Baia de Discos guarda dez discos e oferece à rede o que há neles. Cada "k" de um disco vale 8.192 itens: o de 1k guarda 8.192, o de 256k passa de dois milhões. Todo disco aceita até 63 tipos diferentes de item.',
            'The Disk Bay holds ten disks and offers their contents to the network. Each "k" of a disk is worth 8,192 items: the 1k holds 8,192, the 256k over two million. Every disk takes up to 63 different item types.'],
        ['O conteúdo mora no próprio disco. Tirar um disco da baia leva embora o que está nele, e posto em outra rede ele aparece lá. Um disco com coisa dentro não pode ser guardado em outro disco. Canos podem pôr discos na baia, mas não tirar.',
            'The contents live on the disk itself. Taking a disk out of the bay takes away what is on it, and placed in another network it shows up there. A disk with something inside cannot be stored on another disk. Pipes can put disks into the bay, but not take them out.'],
    ]),
    ...g('terminal', ['Terminais', 'Terminals'], [
        ['O Terminal de Armazenamento mostra a rede em ordem alfabética. Botão esquerdo pega uma pilha, o direito pega meia; com um item no cursor, o esquerdo guarda tudo e o direito guarda um. Shift + clique manda direto para o inventário, e do inventário para a rede.',
            'The Storage Terminal shows the network in alphabetical order. Left click takes a stack, right click takes half; with an item on the cursor, left click stores it all and right click stores one. Shift + click sends straight to the inventory, and from the inventory to the network.'],
        ['A busca procura pelo nome; com um @ na frente, procura pelo mod. O Terminal de Fabricação tem ainda uma bancada 3 × 3: a cada item fabricado, as casas que esvaziaram pegam outro igual na rede, e ao fechar a tela o que sobrou volta para ela.',
            'The search looks for the name; with an @ in front, it looks for the mod. The Crafting Terminal also has a 3 × 3 bench: for every item crafted, the squares that emptied take another like it from the network, and when the screen closes what is left goes back to it.'],
        ['O Monitor de Armazenamento mostra na frente um item e quanto a rede tem dele, atualizado a cada segundo. Clique nele com o item na mão para escolher (o item não é gasto); agachado e de mão vazia, limpa.',
            'The Storage Monitor shows an item on its front and how much of it the network holds, updated every second. Click it with the item in hand to choose it (the item is not consumed); sneaking with an empty hand clears it.'],
        ['O Monitor de Conversão é o Monitor de Armazenamento com as mãos na rede: com a amostra escolhida, clicar com um item guarda a pilha da mão, e clicar de mão vazia tira uma pilha da amostra.',
            'The Conversion Monitor is the Storage Monitor with hands on the network: once the sample is set, clicking with an item stores the stack in your hand, and clicking empty-handed takes a stack of the sample.'],
    ]),
    ...g('fluids', ['Fluidos', 'Fluids'], [
        ['Os Discos de Fluidos vão na mesma Baia de Discos e guardam líquidos: 64 baldes por "k", até 9 fluidos diferentes por disco. Sem um disco de fluidos na baia, a rede não aceita fluido nenhum.',
            'Fluid Disks go in the same Disk Bay and hold liquids: 64 buckets per "k", up to 9 different fluids per disk. With no fluid disk in the bay, the network takes no fluid at all.'],
        ['No terminal, os fluidos aparecem na mesma grade, com uma gota azul no canto e a quantidade em baldes. Clique num fluido com um balde vazio no cursor para encher; clique com o botão direito na grade segurando um balde cheio para despejar. Canos e tanques usam a Porta de Rede, que serve fluidos por qualquer face. Os Barramentos de Fluidos movem um balde por passo entre a rede e o tanque à frente; as amostras deles são baldes cheios.',
            'In the terminal, fluids show in the same grid, with a blue drop in the corner and the amount in buckets. Click a fluid with an empty bucket on the cursor to fill it; right click the grid holding a full bucket to pour it in. Pipes and tanks use the Network Port, which serves fluids from any face. Fluid Buses move one bucket a step between the network and the tank in front; their samples are full buckets.'],
    ]),
    ...g('world', ['Planos e emissor', 'Planes and emitter'], [
        ['O Plano de Colocação põe no mundo, à frente dele, o primeiro bloco das amostras que a rede tiver. O Plano de Quebra quebra o bloco à frente e guarda na rede o que ele solta; com amostras, só quebra aqueles blocos. Os dois trabalham um bloco por segundo, e o de quebra não age se o que cair não couber na rede.',
            'The Placement Plane puts into the world, in front of it, the first sample block the network has. The Breaking Plane breaks the block in front and stores what it drops in the network; with samples, it only breaks those blocks. Both work one block a second, and the breaking one does nothing if the drops would not fit in the network.'],
        ['O Emissor de Nível solta sinal de redstone enquanto a rede tem, somando as amostras, pelo menos o número escolhido nos botões. Serve para ligar uma máquina só quando há estoque, ou parar uma fazenda quando o baú encheu.',
            'The Level Emitter gives a redstone signal while the network has, adding up the samples, at least the number chosen with the buttons. Use it to run a machine only when there is stock, or to stop a farm when the store is full.'],
    ]),
    ...g('materials', ['Materiais da rede', 'Network materials'], [
        ['Tudo começa no Minério de Quartzo Ressonante, que aparece no subsolo do mundo comum, da camada -32 à 48. Cada bloco solta um ou dois quartzos. O Carregador de Quartzo, ligado ao Craft Energy, transforma o quartzo em Quartzo Carregado.',
            'It all starts with Resonant Quartz Ore, found underground in the overworld from layer -32 to 48. Each block drops one or two quartz. The Quartz Charger, wired to Craft Energy, turns the quartz into Charged Quartz.'],
        ['Um Quartzo Carregado, uma redstone e um quartzo do Nether dão dois Cristais de Sinal, o material dos cabos. Na Prensa de Circuitos, um lingote de ouro e um Cristal de Sinal viram um Processador de Dados; um diamante em cima, um Processador de Dados no meio e um Cristal de Sinal embaixo viram um Processador Avançado, usado no controlador e nos discos grandes.',
            'One Charged Quartz, one redstone and one Nether quartz give two Signal Crystals, the material for cables. In the Circuit Press, a gold ingot and a Signal Crystal become a Data Processor; a diamond on top, a Data Processor in the middle and a Signal Crystal at the bottom become an Advanced Processor, used in the controller and the large disks.'],
        ['As duas máquinas aceitam canos e funis para entrada e saída, e os complementos de velocidade das outras máquinas. Elas não fazem parte da rede: funcionam sozinhas, antes de você ter um controlador.',
            'Both machines take pipes and hoppers for input and output, and the speed add-ons of the other machines. They are not part of the network: they work on their own, before you have a controller.'],
        ['Sem energia ainda? Prenda uma Manivela no Carregador de Quartzo e gire (clique): quatro giros carregam uma peça. No Macerador, o Quartzo Ressonante vira pó (que também faz Vidro de Quartzo) e a Pedra Meteórica vira Pó Meteórico, que quatro a quatro volta a ser pedra.',
            'No power yet? Attach a Crank to the Quartz Charger and turn it (click): four turns charge one piece. In the Macerator, Resonant Quartz becomes dust (which also makes Quartz Glass) and Meteoric Stone becomes Meteoric Dust, which four by four turns back into stone.'],
    ]),
    ...g('power', ['Célula de energia', 'Energy cell'], [
        ['A Célula de Energia da Rede guarda 400 CWh e recebe energia do Craft Energy como o controlador. Quando a reserva do controlador não paga o tique, ele cobra de uma célula ligada à rede. Com algumas células a rede atravessa a noite num painel solar.',
            'The Network Energy Cell holds 400 CWh and takes Craft Energy power like the controller. When the controller reserve cannot pay for the tick, it charges a cell linked to the network. With a few cells the network gets through the night on a solar panel.'],
    ]),
    ...g('storage_bus', ['Barramento de armazenamento', 'Storage bus'], [
        ['O Barramento de Armazenamento faz o inventário à frente contar como parte da rede: um baú, um barril, o tanque de itens de outra máquina. O terminal mostra o que há lá dentro, e a rede põe e tira ali quando precisa. Nada é movido para os discos.',
            'The Storage Bus makes the inventory in front count as part of the network: a chest, a barrel, another machine\'s item store. The terminal shows what is in there, and the network puts and takes there when it needs to. Nothing is moved onto the disks.'],
        ['Com amostras no filtro, só aqueles itens entram por ali, e entram ali antes de ir para os discos: é como dar um baú próprio ao pedregulho. Sem amostras, o inventário só recebe o que não couber nos discos. A Porta de Rede não enxerga esses inventários, só os discos.',
            'With samples in the filter, only those items go in there, and they go there before the disks: it is how you give cobblestone a chest of its own. With no samples, the inventory only takes what does not fit on the disks. The Network Port does not see these inventories, only the disks.'],
    ]),
    ...g('autocraft', ['Fabricação automática', 'Automatic crafting'], [
        ['Ponha a receita na bancada do Terminal de Fabricação e aperte Gravar: um Padrão em Branco, do seu inventário ou da rede, vira um Padrão Gravado. Guarde o padrão num Montador de Padrões ligado à rede; cada montador leva nove padrões.',
            'Put the recipe on the Crafting Terminal bench and press Encode: a Blank Pattern, from your inventory or the network, becomes an Encoded Pattern. Keep the pattern in a Pattern Assembler linked to the network; each assembler takes nine patterns.'],
        ['No terminal, o que a rede sabe fabricar ganha um canto azul, mesmo sem estoque. Ctrl + clique esquerdo pede um; Ctrl + clique direito pede uma pilha. O que faltar de ingrediente e tiver padrão é fabricado antes; se faltar algo sem padrão, o pedido é recusado e a tela diz o quê.',
            'In the terminal, what the network can craft gets a blue corner, even with no stock. Ctrl + left click asks for one; Ctrl + right click asks for a stack. Any missing ingredient that has a pattern is crafted first; if something with no pattern is missing, the request is refused and the screen says what.'],
        ['A cada 10 tiques, cada montador faz uma fabricação da fila; mais montadores, mais rápido. Cada fabricação gasta 1.000 CW do controlador. O padrão usa exatamente os itens gravados nele. Feito o pedido, o que ele gasta do estoque fica separado no controlador e some do terminal até ser usado; o botão Cancelar devolve tudo.',
            'Every 10 ticks each assembler does one craft from the queue; more assemblers, faster. Each craft costs the controller 1,000 CW. A pattern uses exactly the items written on it. Once requested, what it spends from stock is set aside in the controller and leaves the terminal until used; the Cancel button gives it all back.'],
        ['Cada Coprocessador de Fabricação ligado à rede deixa a fila fazer mais um passo de bancada por vez, como um montador a mais, sem guardar padrões.',
            'Each Crafting Co-Processor on the network lets the queue run one more crafting step at a time, like an extra assembler, without holding patterns.'],
        ['A Unidade de Fabricação é a base das peças de fabricação. Com um disco ela vira Armazenamento de Fabricação: cada "k" ligado à rede deixa a fila guardar mais 1024 passos. Com um Monitor de Armazenamento vira Monitor de Fabricação, que mostra o que a fila está fazendo e quantos faltam. As peças valem soltas na rede: não precisam formar um bloco só.',
            'The Crafting Unit is the base of the crafting pieces. With a disk it becomes Crafting Storage: each "k" on the network lets the queue hold 1024 more steps. With a Storage Monitor it becomes the Crafting Monitor, which shows what the queue is making and how many are left. The pieces work loose on the network: they do not need to form a single block.'],
        ['O Terminal de Acesso a Padrões junta num lugar só os Provedores de Padrões da rede, para você não andar até cada um.',
            'The Pattern Access Terminal gathers the Pattern Providers of the network in one place, so you do not walk to each one.'],
        ['A rede só fabrica com uma CPU de fabricação: peças de fabricação formando um bloco fechado (sem buraco nem ponta sobrando), com pelo menos um Armazenamento de Fabricação. Cada CPU cuida de um pedido por vez; com duas CPUs, dois pedidos correm ao mesmo tempo. O pedido precisa caber no armazenamento da CPU (1024 passos por "k"), e Coprocessadores dentro dela aceleram.',
            'The network only crafts with a crafting CPU: crafting pieces forming a closed block (no holes or loose ends), with at least one Crafting Storage. Each CPU handles one request at a time; with two CPUs, two requests run at once. The request must fit in the storage of the CPU (1024 steps per "k"), and Co-processors inside it speed it up.'],
        ['A tela do Terminal de Acesso mostra os padrões de todos os provedores numa grade só: uma linha por provedor, com o nome da máquina que ele atende em cima. Dá para pôr e tirar padrões dali mesmo. A roda do mouse rola a lista e a busca filtra pelo nome da máquina.',
            'The Access Terminal screen shows the patterns of every provider in a single grid: one row per provider, with the name of the machine it serves above. You can add and remove patterns right there. The mouse wheel scrolls the list and the search filters by machine name.'],
    ]),
    ...g('processing', ['Máquinas na fabricação', 'Machines in crafting'], [
        ['Um padrão de processamento serve para o que não é de bancada: fundir, moer, prensar. No Terminal de Fabricação, ponha na grade o que a máquina recebe (um item por casa), segure no cursor o que ela devolve e aperte Processo. O padrão guarda as duas listas, sem conferir receita nenhuma.',
            'A processing pattern is for what is not a bench recipe: smelting, grinding, pressing. In the Crafting Terminal, put in the grid what the machine takes (one item per cell), hold on the cursor what it gives back and press Process. The pattern keeps both lists and checks no recipe.'],
        ['Guarde o padrão num Provedor de Padrões virado para a máquina. Quando a rede precisa daquele item, o provedor põe os ingredientes na máquina e a fila espera o resultado aparecer na rede. O que a máquina, um cano ou um funil puser nas casas de retorno do provedor vai para a rede; se a máquina não empurra sozinha, um Barramento de Importação na saída dela resolve. O botão Cancelar do controlador larga uma fila presa.',
            'Keep the pattern in a Pattern Provider facing the machine. When the network needs that item, the provider puts the ingredients in the machine and the queue waits for the result to show up in the network. Whatever the machine, a pipe or a hopper puts into the provider return slots goes to the network; if the machine does not push by itself, an Import Bus on its output does it. The Cancel button on the controller drops a stuck queue.'],
        ['A Interface de Rede é um estoque de nove casas que canos, funis e máquinas enxergam. Cada casa tem uma amostra em cima: com amostra, a rede mantém a casa cheia daquele item; sem amostra, tudo o que cair na casa vai para a rede. Serve de entrada e de saída de uma linha de máquinas num bloco só.',
            'The Network Interface is a nine-slot store that pipes, hoppers and machines can see. Each slot has a sample above it: with a sample, the network keeps the slot full of that item; with none, whatever lands in the slot goes to the network. It is the way in and out of a machine line in a single block.'],
    ]),
    ...g('channels', ['Canais', 'Channels'], [
        ['Cada aparelho da rede ocupa um canal em cada cabo do caminho mais curto dele até o controlador. O Cabo de Dados e o Cabo Coberto levam oito canais; o Cabo Denso leva trinta e dois. O controlador, as Células de Energia e as Pontes não gastam canal.',
            'Every network device takes one channel on each cable along its shortest path to the controller. The Data Cable and the Covered Cable carry eight channels; the Dense Cable carries thirty-two. The controller, Energy Cells and Bridges use no channel.'],
        ['Quem está mais perto do controlador é atendido primeiro. O aparelho que não acha canal livre fica parado, como se estivesse solto, e a tela do controlador mostra quantos estão assim. Aparelhos encostados uns nos outros não gastam canal entre si: só os cabos têm limite.',
            'Whoever is closer to the controller is served first. A device that finds no free channel stops, as if it were loose, and the controller screen shows how many are in that state. Devices touching each other use no channel between them: only cables have a limit.'],
        ['Na prática: saia do controlador com Cabo Denso como tronco e use o cabo fino só nos ramos de até oito aparelhos. Vários cabos saindo de faces diferentes do controlador também dividem a carga.',
            'In practice: leave the controller with Dense Cable as a trunk and use thin cable only for branches of up to eight devices. Several cables leaving different faces of the controller also split the load.'],
        ['Os cabos inteligentes (o comum e o denso) levam os mesmos canais do coberto e do denso; mudam só na aparência.',
            'Smart cables (regular and dense) carry the same channels as the covered and dense ones; only the looks differ.'],
        ['O túnel também leva luz: a saída brilha com a luz de bloco que a entrada do mesmo canal vê à frente dela (uma tocha diante da entrada acende a saída).',
            'The tunnel also carries light: the output glows with the block light the input on the same channel sees in front of it (a torch before the input lights up the output).'],
        ['O túnel também leva energia do Craft Energy (220 MV): ligue um cabo elétrico na frente da entrada e outro na frente da saída do mesmo canal. A saída entrega o que a entrada recebeu, até 4,4 kCW.',
            'The tunnel also carries Craft Energy power (220 MV): attach an electric cable to the front of the input and another to the front of the output on the same channel. The output delivers what the input received, up to 4.4 kCW.'],

        ['A Fachada (a mesma dos tubos) também cobre cabos de dados: clique com ela numa face do cabo e uma placa fina com a aparência do bloco tapa aquele lado. Cabe uma por face, o cabo continua ligando através dela, e a Chave de Quartzo tira a fachada e devolve o item. Quebrado o cabo, as fachadas caem.',
            'The Facade (the same one used on pipes) also covers data cables: click a cable face with it and a thin plate with that block\'s look covers that side. One fits per face, the cable still connects through it, and the Quartz Wrench takes the facade off and gives the item back. Breaking the cable drops its facades.'],
        ['Um cabo de dados aceita peças nas faces: clique numa face do cabo com um barramento, um plano ou um terminal na mão e a peça fica presa ali, apontando para o bloco vizinho. Cabe uma peça por face, então um cabo só pode ter, por exemplo, um barramento de importação de um lado e um de exportação do outro. Clicar na peça abre a tela dela; a Chave de Quartzo solta a peça. Cada peça usa um canal.',
            'A data cable takes parts on its faces: click a cable face with a bus, a plane or a terminal in hand and the part stays there, pointing at the neighbouring block. One part fits per face, so a single cable can have, say, an import bus on one side and an export bus on the other. Clicking the part opens its screen; the Quartz Wrench takes the part off. Each part uses one channel.'],
    ]),
    ...g('tunnels', ['Túneis ponto a ponto', 'Point-to-point tunnels'], [
        ['O Túnel Ponto a Ponto leva itens e fluidos direto de um lugar a outro por dentro da rede, sem passar pelos discos. O que um cano, funil ou máquina empurra na frente do túnel de entrada sai no inventário (ou tanque) à frente dos túneis de saída.',
            'The Point-to-Point Tunnel carries items and fluids straight from one place to another through the network, without touching the disks. Whatever a pipe, hopper or machine pushes into the front of the input tunnel comes out in the inventory (or tank) in front of the output tunnels.'],
        ['Vincule com o Cartão de Memória: agachado, clique no túnel de entrada (ele ganha uma frequência e o cartão a copia); depois, em pé, clique em cada túnel de saída. A tela do túnel mostra o modo e a frequência, e tem um botão para trocar o modo à mão.',
            'Link them with the Memory Card: sneaking, click the input tunnel (it gets a frequency and the card copies it); then, standing, click each output tunnel. The tunnel screen shows the mode and the frequency, and has a button to switch the mode by hand.'],
        ['O túnel também leva sinal de redstone: o sinal que chega pela frente da entrada sai, com a mesma força, pela frente de cada saída.',
            'The tunnel also carries redstone: the signal arriving at the front of the input comes out, at the same strength, from the front of each output.'],
        ['Os túneis precisam estar na mesma rede, com ela ligada, e cada um ocupa um canal. Com várias saídas, a primeira enche antes da seguinte. O túnel só empurra: quem puxa do outro lado é com você. Não leva energia.',
            'The tunnels must be in the same network, with it online, and each takes one channel. With several outputs, the first fills before the next. The tunnel only pushes: pulling on the far side is up to you. It does not carry power.'],
    ]),
    ...g('spatial', ['Armazenamento espacial', 'Spatial storage'], [
        ['A Porta Espacial guarda um pedaço do mundo num disco. Ponha um Disco Espacial na casa da esquerda e dispare (botão da tela ou pulso de redstone): o cubo de blocos à frente da porta some do mundo e vai para o disco, com tudo o que os blocos guardavam. O disco sai na casa da direita.',
            'The Spatial Port stores a piece of the world on a disk. Put a Spatial Disk in the left slot and trigger it (screen button or redstone pulse): the cube of blocks in front of the port leaves the world and goes into the disk, with everything the blocks held. The disk comes out in the right slot.'],
        ['Dispare de novo com o mesmo disco e é uma troca: o que estava no disco volta para o mundo, e o que houver no lugar vai para o disco. Serve para mudar uma sala de máquinas de lugar, ou para alternar duas montagens no mesmo espaço.',
            'Trigger again with the same disk and it is a swap: what was on the disk returns to the world, and whatever is in its place goes to the disk. Use it to move a machine room, or to alternate two builds in the same space.'],
        ['O cubo tem o lado do disco (2, 8 ou 16 blocos), começa no bloco à frente da porta, na altura dela, e fica centrado nela. A porta precisa de uma rede ligada. Um bloco inquebrável dentro do cubo cancela a troca. Criaturas e itens soltos não vão junto.',
            'The cube has the side of the disk (2, 8 or 16 blocks), starts at the block in front of the port, at its height, and is centered on it. The port needs an online network. An unbreakable block inside the cube cancels the swap. Creatures and loose items do not come along.'],
        ['A Âncora Espacial é um aparelho de rede que mantém carregado o pedaço de mundo (chunk) em que está, mesmo sem ninguém por perto, enquanto a rede estiver ligada. Quebrar a âncora ou desligar a rede solta o pedaço.',
            'The Spatial Anchor is a network device that keeps the chunk it is in loaded, even with nobody around, while the network is online. Breaking the anchor or turning the network off releases the chunk.'],
        ['O Pilar Espacial é uma peça de rede que ilumina e enfeita a moldura da região. A Porta Espacial daqui não precisa de pilares: o tamanho da região vem do disco.',
            'The Spatial Pylon is a network piece that lights and decorates the frame of the region. The Spatial Port here does not need pylons: the region size comes from the disk.'],
    ]),
    ...g('generation', ['Energia e descarte', 'Power and disposal'], [
        ['A Câmara de Vibração queima combustível de fornalha e alimenta direto a rede em que está ligada, sem fio do Craft Energy. Ela só acende o próximo combustível quando há onde guardar a energia.',
            'The Vibration Chamber burns furnace fuel and feeds the network it is connected to directly, with no Craft Energy wire. It only lights the next fuel when there is room for the power.'],
        ['A Chave de Rede é um trecho de cabo que só liga com sinal de redstone; a invertida, só sem sinal. Desligada, ela corta a rede ali: serve para isolar um setor por uma alavanca.',
            'The Network Switch is a stretch of cable that only connects with a redstone signal; the inverted one, only without. When off, it cuts the network there: use it to isolate a sector with a lever.'],
        ['A Célula de Energia Densa guarda oito vezes a reserva da célula comum. Como a comum, não gasta canal.',
            'The Dense Energy Cell holds eight times the reserve of the regular cell. Like the regular one, it takes no channel.'],
        ['O Condensador de Matéria some com tudo o que entra nele: aponte um Barramento de Exportação ou um cano para descartar o excesso. No modo Esfera de Matéria ele solta uma esfera a cada 256 itens destruídos; no modo Singularidade, uma a cada 256.000. Trocar o modo zera a conta.',
            'The Matter Condenser destroys everything that enters it: point an Export Bus or a pipe at it to dispose of the surplus. In Matter Ball mode it yields one ball per 256 items destroyed; in Singularity mode, one per 256,000. Switching the mode resets the count.'],
        ['O Receptor de Energia é a entrada barata: recebe energia como uma célula, mas guarda só um décimo. A Célula de Energia Criativa, só do modo criativo, está sempre cheia.',
            'The Energy Acceptor is the cheap way in: it takes power like a cell, but holds only a tenth. The Creative Energy Cell, creative mode only, is always full.'],
    ]),
    ...g('growth', ['Quartzo que cresce', 'Growing quartz'], [
        ['O Quartzo Ressonante Brotador faz nascer brotos nas faces livres, e eles crescem em quatro estágios até virar um Aglomerado de Quartzo, que solta quatro quartzos. Quebrar um broto antes da hora não rende nada.',
            'Budding Resonant Quartz grows buds on its free faces, and they grow through four stages into a Quartz Cluster, which drops four quartz. Breaking a bud early yields nothing.'],
        ['O brotador sai da bancada: um bloco de quartzo, dois quartzos carregados e um balde de água. Ele se gasta: a cada crescimento há uma chance em doze de virar um bloco de quartzo comum, e quebrá-lo também o desfaz.',
            'The budding block is crafted: a quartz block, two charged quartz and a water bucket. It wears out: each growth has a one in twelve chance of turning it into a plain quartz block, and breaking it undoes it too.'],
        ['O Acelerador de Crescimento é um aparelho de rede. Com a rede ligada, ele dá um tique de crescimento a mais por segundo a cada brotador encostado nele; vários aceleradores em volta do mesmo brotador somam. Serve também para a ametista.',
            'The Growth Accelerator is a network device. With the network online, it gives one extra growth tick per second to each budding block touching it; several accelerators around the same block add up. It works on amethyst too.'],
        ['Na superfície do mundo comum caem meteoritos: bolas de Pedra Meteórica meio enterradas, com um Quartzo Brotador no miolo, cercado de blocos de quartzo. São raros; só nascem em terreno novo, não em chunks já gerados.',
            'Meteorites fall on the overworld surface: half-buried balls of Meteoric Stone, with a Budding Quartz at the core, surrounded by quartz blocks. They are rare, and only appear in new terrain, not in chunks already generated.'],
        ['A Bússola de Meteorito, usada na mão, diz a distância e o rumo do meteorito mais perto, até 2048 blocos. Ela só conhece meteoritos que caíram em terreno gerado depois desta versão.',
            'The Meteorite Compass, used in hand, tells the distance and heading of the nearest meteorite, up to 2048 blocks. It only knows meteorites that fell in terrain generated after this version.'],
    ]),
    ...g('decor', ['Blocos de construção', 'Building blocks'], [
        ['Quatro Quartzos Ressonantes fazem um bloco, que se desfaz de volta. Dele saem o quartzo cortado, os tijolos, o pilar, o talhado e, na fornalha, o liso. O Cristal de Sinal também tem seu bloco.',
            'Four Resonant Quartz make a block, which crafts back. From it come cut quartz, bricks, the pillar, the chiseled one and, in a furnace, the smooth one. Signal Crystal has its own block too.'],
        ['Todos estes blocos têm laje, escada e muro, pelas receitas de sempre.', 'All of these blocks have a slab, stairs and a wall, by the usual recipes.'],
        ['A Pedra Meteórica é escura e resiste a explosões: oito ardósias pedregosas em volta de um Quartzo Ressonante Carregado. Na fornalha vira a lisa, e da lisa saem os tijolos.',
            'Meteoric Stone is dark and blast resistant: eight cobbled deepslate around a Charged Resonant Quartz. A furnace makes it smooth, and bricks come from the smooth one.'],
        ['O Vidro de Quartzo é um vidro limpo com moldura; o Vibrante brilha como uma lanterna. A Luminária de Quartzo é uma luz pequena que se prende a qualquer face firme e cai se o apoio some.',
            'Quartz Glass is a clear framed glass; the Vibrant one shines like a lantern. The Quartz Fixture is a small light that attaches to any firm face and drops if its support goes away.'],
        ['O Detector de Luz tem o corpo da luminária, mas não brilha: quando a luz do lugar muda, solta um pulso curto de redstone. A TNT Minúscula é meio bloco de explosivo fraco: acende com isqueiro ou redstone e explode no lugar dois segundos depois.',
            'The Light Detector has the fixture body, but does not shine: when the light at its spot changes, it gives a short redstone pulse. Tiny TNT is half a block of weak explosive: light it with flint and steel or redstone and it blows up in place two seconds later.'],
        ['O Baú de Pedra Meteórica guarda 36 pilhas e não se junta ao vizinho; há a versão de pedra lisa. O Tanque de Pedra Meteórica guarda 16 baldes de um fluido: clique com um balde para encher ou esvaziar, ou ligue canos.',
            'The Meteoric Stone Chest holds 36 stacks and does not join its neighbor; there is a smooth stone version. The Meteoric Stone Tank holds 16 buckets of one fluid: click with a bucket to fill or empty it, or attach pipes.'],
    ]),
    ...g('cards', ['Cartões de melhoria', 'Upgrade cards'], [
        ['Os barramentos de importação, de exportação e de armazenamento têm quatro casas de melhoria ao lado da tela. Cada tipo de cartão entra uma vez só.',
            'Import, export and storage buses have four upgrade slots beside the screen. Each kind of card goes in only once.'],
        ['Cartão de Capacidade: libera a segunda fileira do filtro (de nove para dezoito amostras). Cartão Difuso: a amostra vale para o item sem olhar dano, encantamento ou nome; uma picareta gasta casa com a amostra da picareta nova.',
            'Capacity Card: unlocks the second filter row (from nine to eighteen samples). Fuzzy Card: a sample matches the item ignoring damage, enchantments and name; a worn pickaxe matches the sample of a new one.'],
        ['Cartão de Redstone (importação e exportação): o barramento só trabalha enquanto recebe sinal. Cartão Inversor (armazenamento): o filtro deixa de ser "só estes" e passa a ser "tudo menos estes". As Melhorias de Velocidade das máquinas também servem nos barramentos de importação e exportação. Os barramentos de fluidos aceitam velocidade, redstone e capacidade; os planos, redstone, capacidade e difuso (e o de quebra, o inversor).',
            'Redstone Card (import and export): the bus only works while it gets a signal. Inverter Card (storage): the filter stops being "only these" and becomes "all but these". The machine Speed Upgrades also fit import and export buses. Fluid buses take speed, redstone and capacity; planes take redstone, capacity and fuzzy (and the breaking plane, the inverter).'],
        ['O Cartão de Memória copia o filtro de um aparelho para outro: agachado, clique num barramento, plano ou emissor para copiar; em pé, clique em outro para colar. O filtro que havia no destino é trocado. As melhorias não vão junto.',
            'The Memory Card copies the filter from one device to another: sneaking, click a bus, plane or emitter to copy; standing, click another to paste. The filter that was in the target is replaced. Upgrades do not come along.'],
    ]),
    ...g('tools', ['Ferramentas de quartzo', 'Quartz tools'], [
        ['O Quartzo Ressonante faz espada, picareta, machado, pá e enxada do nível das de ferro, e se consertam com o próprio quartzo.',
            'Resonant Quartz makes a sword, pickaxe, axe, shovel and hoe on par with iron ones, repaired with the quartz itself.'],
        ['O Manipulador de Entropia esquenta ou esfria o bloco clicado, gastando carga (recarregue como qualquer ferramenta elétrica). Em pé ele esquenta: derrete gelo e neve, assa o bloco como a fornalha faria, ou põe fogo. Agachado ele esfria: água vira gelo, lava vira obsidiana, o fogo apaga e a pedra vira pedregulho.',
            'The Entropy Manipulator heats or cools the clicked block, spending charge (recharge it like any electric tool). Standing, it heats: it melts ice and snow, bakes the block as a furnace would, or sets fire. Sneaking, it cools: water becomes ice, lava becomes obsidian, fire goes out and stone turns to cobblestone.'],
        ['O Cajado Carregado é uma arma de mão: com carga, cada golpe dá seis de dano a mais e gasta um pouco dela.',
            'The Charged Staff is a hand weapon: while charged, each hit deals six extra damage and spends a little charge.'],
        ['A Chave de Quartzo vira a frente de barramentos, planos e emissores para a próxima direção. Agachado, ela desmonta na hora qualquer aparelho do Armazenamento Avançado e solta o que havia dentro.',
            'The Quartz Wrench turns the front of buses, planes and emitters to the next direction. While sneaking, it dismantles any Advanced Storage device at once and drops what was inside.'],
        ['O Canhão de Matéria dispara em linha reta uma Esfera de Matéria do inventário, gastando carga: acerta a primeira criatura no caminho, até 32 blocos, e para em blocos sólidos. Não quebra blocos.',
            'The Matter Cannon fires a Matter Ball from your inventory in a straight line, spending charge: it hits the first creature in its path, up to 32 blocks, and stops at solid blocks. It does not break blocks.'],
        ['O Aplicador de Cor pinta cabos de dados só com carga, sem corante. Agachado, clique no ar para trocar a cor (a primeira da roda limpa a tinta); depois clique nos cabos.',
            'The Color Applicator paints data cables with charge alone, no dye. Sneaking, click the air to change the color (the first on the wheel cleans the paint); then click the cables.'],
        ['As mesmas ferramentas e a chave também saem de quartzo do Nether, com os mesmos números; mudam só a cor e o material de reparo.',
            'The same tools and the wrench can also be made of Nether quartz, with the same numbers; only the color and the repair material change.'],
        ['Juntar uma ferramenta de Quartzo Ressonante com um Bloco de Cristal de Sinal dá a versão de Cristal de Sinal: nível de diamante, 750 usos e mais rápida.',
            'Combining a Resonant Quartz tool with a Signal Crystal Block gives the Signal Crystal version: diamond level, 750 uses and faster.'],
        ['A Faca de Corte, clicada num bloco de quartzo, corta o bloco de volta em quatro cristais: Bloco de Quartzo Ressonante em Quartzo Ressonante, Bloco de Quartzo comum em Quartzo do Nether. Dura cinquenta cortes.',
            'The Cutting Knife, clicked on a quartz block, cuts it back into four crystals: Resonant Quartz Block into Resonant Quartz, plain Quartz Block into Nether Quartz. It lasts fifty cuts.'],
    ]),
    ...g('extras', ['Discos avulsos e pontes', 'Loose disks and bridges'], [
        ['A Porta de E/S de Discos mexe num disco sem ele fazer parte da rede. No modo de esvaziar, o que está no disco vai para a rede; no de encher, o que a rede tem vai para o disco. O botão Trocar muda o modo. Disco pronto passa para as casas da direita, de onde canos podem tirar. Serve para juntar discos pequenos num grande, ou para levar uma carga embora.',
            'The Disk I/O Port works on a disk without making it part of the network. In emptying mode, what is in the disk goes to the network; in filling mode, what the network has goes to the disk. The Switch button changes the mode. A finished disk moves to the slots on the right, where pipes can take it. Use it to merge small disks into a big one, or to carry a load away.'],
        ['A Ponte de Longa Distância liga dois pedaços de rede sem cabo entre eles. Fabrique os Cristais Vinculados (saem dois), segure os dois juntos na mão e use: eles viram um par. Ponha um em cada ponte, e as duas passam a contar como vizinhas.',
            'The Long-Range Bridge joins two pieces of network with no cable between them. Craft the Linked Crystals (you get two), hold both together in your hand and use them: they become a pair. Put one in each bridge and the two count as neighbors.'],
        ['A ponte vale dentro da mesma dimensão e só enquanto as duas pontas estão carregadas; se uma ponta descarrega, o lado de lá some da rede até voltar. Continua valendo a regra de um controlador só: os dois lados juntos são uma rede.',
            'The bridge works within one dimension and only while both ends are loaded; if one end unloads, the far side drops out of the network until it is back. The single-controller rule still holds: both sides together are one network.'],
    ]),
    ...g('view', ['Discos de visão', 'View disks'], [
        ['O Disco de Visão faz o terminal mostrar só o que interessa. Na Bancada de Discos, ponha o disco na casa do canto, as amostras nas casas de baixo e aperte Gravar: a lista fica no disco. As amostras continuam na bancada, são suas.',
            'The View Disk makes the terminal show only what matters. At the Disk Workbench, put the disk in the corner slot, the samples in the slots below and press Write: the list stays on the disk. The samples remain in the workbench, they are yours.'],
        ['Ponha o disco gravado numa das cinco casas do painel à direita do terminal. Com um ou mais discos ali, a grade mostra só os itens das amostras (sem olhar dano ou encantamento); sem disco, ou com disco em branco, mostra tudo. O filtro é só de visão: nada deixa de entrar ou sair da rede. O terminal sem fio e o disco portátil não têm o painel.',
            'Put the written disk in one of the five slots of the panel to the right of the terminal. With one or more disks there, the grid shows only the sample items (ignoring damage or enchantments); with no disk, or a blank one, it shows everything. The filter is view-only: nothing stops going in or out of the network. The wireless terminal and the portable disk have no panel.'],
    ]),
    ...g('portable', ['Discos portáteis', 'Portable disks'], [
        ['O Disco Portátil é um disco com tela: use-o na mão e ele abre o terminal em cima do que ele mesmo guarda, em qualquer lugar, sem rede e sem energia. Guarda a metade de um disco comum do mesmo tamanho.',
            'The Portable Disk is a disk with a screen: use it in your hand and it opens the terminal over what it holds, anywhere, with no network and no power. It holds half of a regular disk of the same size.'],
        ['Faz-se juntando um baú, um disco do tamanho que você quer e uma Célula de Energia da Rede; o disco usado precisa estar vazio, porque o conteúdo não vem junto. Ele também entra na Baia de Discos como qualquer disco, que é o jeito de descarregar na rede o que você trouxe.',
            'Make it from a chest, a disk of the size you want and a Network Energy Cell; the disk used must be empty, as its contents do not carry over. It also fits the Disk Bay like any disk, which is how you unload into the network what you brought.'],
        ['O Baú de Disco é a versão de bancada: clique nele com um Disco de Armazenamento para pôr o disco, e clique de novo para abrir o conteúdo numa tela de terminal, sem rede nem energia. Agachado e de mão vazia, você tira o disco.',
            'The Disk Chest is the countertop version: click it with a Storage Disk to insert the disk, and click again to open its contents on a terminal screen, with no network or power. Sneaking with an empty hand takes the disk out.'],
        ['O Disco Portátil de Fluidos é o par para líquidos: com ele na mão, clique num tanque. Se o disco tem fluido, despeja no tanque; se está vazio, enche. Guarda a metade de um disco de fluidos do mesmo tamanho e também serve na Baia de Discos.',
            'The Portable Fluid Disk is the pair for liquids: holding it, click a tank. If the disk has fluid, it pours into the tank; if it is empty, it fills up. It holds half of a fluid disk of the same size and also works in the Disk Bay.'],
    ]),
    ...g('wireless', ['Acesso sem fio', 'Wireless access'], [
        ['O Ponto de Acesso Sem Fio é um aparelho da rede como os outros. Clique nele com um Terminal Sem Fio para vincular os dois; depois, usar o terminal em qualquer lugar abre a rede, como se você estivesse no Terminal de Armazenamento.',
            'The Wireless Access Point is a network device like the others. Click it with a Wireless Terminal to link the two; after that, using the terminal anywhere opens the network, as if you were at the Storage Terminal.'],
        ['O alcance é de 48 blocos a partir do ponto, na mesma dimensão. Saindo do alcance, ou guardando o terminal, a tela fecha. Um terminal lembra de um ponto só: clicar em outro troca o vínculo. Vários terminais podem usar o mesmo ponto.',
            'The range is 48 blocks from the point, in the same dimension. Leave the range, or put the terminal away, and the screen closes. A terminal remembers a single point: clicking another one swaps the link. Several terminals can use the same point.'],
    ]),
    ...g('automation', ['Barramentos e porta', 'Buses and port'], [
        ['O Barramento de Importação puxa do inventário à frente para a rede; o de Exportação empurra da rede para o inventário à frente. A frente é a face que aponta para o bloco em que foram colocados. Cada um move 64 itens a cada 10 tiques.',
            'The Import Bus pulls from the inventory in front into the network; the Export Bus pushes from the network into the inventory in front. The front is the face pointing at the block they were placed on. Each one moves 64 items every 10 ticks.'],
        ['Os dois têm nove casas de amostra. No de importação, vazio puxa tudo e com amostras puxa só elas; o de exportação só manda o que está nas amostras. A Porta de Rede mostra a rede inteira a canos e funis, por qualquer face, para pôr e para tirar.',
            'Both have nine sample squares. On the import one, empty pulls everything and with samples it pulls only those; the export one only sends what is in the samples. The Network Port shows the whole network to pipes and hoppers, from any face, to put in and to take out.'],
        ['Os barramentos de importação e de exportação, de itens e de fluidos, têm uma casa de melhoria na aba da direita. Ela aceita as Melhorias de Velocidade das máquinas: a de nível I faz cada passo mover 4 vezes mais, e a de nível II, 16 vezes mais.',
            'The import and export buses, for items and for fluids, have an upgrade slot on the right-hand tab. It takes the machine Speed Upgrades: tier I makes each step move 4 times as much, and tier II 16 times as much.'],
    ]),
};

// ── traduções (os arquivos ficam em ordem alfabética) ─────────────────────
const LANG = {
    'itemGroup.industrialnexus.advanced_storage': ['Armazenamento Avançado', 'Advanced Storage'],
    'block.industrialnexus.network_controller': ['Controlador de Rede', 'Network Controller'],
    'block.industrialnexus.data_cable': ['Cabo de Dados', 'Data Cable'],
    'block.industrialnexus.covered_data_cable': ['Cabo de Dados Coberto', 'Covered Data Cable'],
    'block.industrialnexus.dense_data_cable': ['Cabo de Dados Denso', 'Dense Data Cable'],
    'gui.industrialnexus.network.unchanneled': ['Sem canal: %s', 'No channel: %s'],
    'block.industrialnexus.disk_bay': ['Baia de Discos', 'Disk Bay'],
    'block.industrialnexus.storage_terminal': ['Terminal de Armazenamento', 'Storage Terminal'],
    'block.industrialnexus.crafting_terminal': ['Terminal de Fabricação', 'Crafting Terminal'],
    'block.industrialnexus.network_port': ['Porta de Rede', 'Network Port'],
    'block.industrialnexus.pattern_assembler': ['Montador de Padrões', 'Pattern Assembler'],
    'item.industrialnexus.blank_pattern': ['Padrão em Branco', 'Blank Pattern'],
    'item.industrialnexus.crafting_pattern': ['Padrão Gravado', 'Encoded Pattern'],
    'tooltip.industrialnexus.pattern.makes': ['Fabrica: %s × %s', 'Makes: %s × %s'],
    'tooltip.industrialnexus.pattern.uses': ['  %s × %s', '  %s × %s'],
    'gui.industrialnexus.pattern_assembler.patterns': ['Padrões gravados', 'Encoded patterns'],
    'gui.industrialnexus.network.queue': ['Fila: %s fabricações', 'Queue: %s crafts'],
    'gui.industrialnexus.terminal.encode': ['Gravar', 'Encode'],
    'gui.industrialnexus.terminal.title': ['Terminal', 'Terminal'],
    'gui.industrialnexus.terminal.crafting': ['Fabricação', 'Crafting'],
    'gui.industrialnexus.terminal.status': ['Estado da fabricação', 'Crafting status'],
    'gui.industrialnexus.terminal.status.idle': ['Nada na fila', 'Nothing queued'],
    'gui.industrialnexus.pattern_provider.returns': ['Retorno (vai para a rede)', 'Return (goes to the network)'],
    'gui.industrialnexus.terminal.sort': ['Ordenar por', 'Sort by'],
    'gui.industrialnexus.terminal.sort.name': ['Nome', 'Name'],
    'gui.industrialnexus.terminal.sort.amount': ['Quantidade', 'Amount'],
    'gui.industrialnexus.terminal.sort.mod': ['Mod', 'Mod'],
    'gui.industrialnexus.terminal.view': ['Mostrar', 'View'],
    'gui.industrialnexus.terminal.view.all': ['Guardados e fabricáveis', 'Stored and craftable'],
    'gui.industrialnexus.terminal.view.stored': ['Só os guardados', 'Stored only'],
    'gui.industrialnexus.terminal.view.craftable': ['Só os fabricáveis', 'Craftable only'],
    'gui.industrialnexus.terminal.direction': ['Sentido', 'Direction'],
    'gui.industrialnexus.terminal.direction.up': ['Crescente', 'Ascending'],
    'gui.industrialnexus.terminal.direction.down': ['Decrescente', 'Descending'],
    'gui.industrialnexus.terminal.focus': ['Busca', 'Search'],
    'gui.industrialnexus.terminal.focus.auto': ['Já começa digitando', 'Starts focused'],
    'gui.industrialnexus.terminal.focus.manual': ['Clique para digitar', 'Click to type'],
    'gui.industrialnexus.terminal.process': ['Processo', 'Process'],
    'gui.industrialnexus.terminal.process.hint': ['Grava um padrão de máquina: a grade é o que entra, o item no cursor é o que sai', 'Writes a machine pattern: the grid is what goes in, the item on the cursor is what comes out'],
    'tooltip.industrialnexus.pattern.processing': ['Padrão de processamento (máquina)', 'Processing pattern (machine)'],
    'gui.industrialnexus.pattern_provider.patterns': ['Padrões de processamento', 'Processing patterns'],
    'gui.industrialnexus.network_interface.config': ['Manter em estoque (amostras)', 'Keep in stock (samples)'],
    'gui.industrialnexus.network_interface.stored': ['Itens guardados', 'Stored items'],
    'gui.industrialnexus.network.cancel': ['Cancelar', 'Cancel'],
    'block.industrialnexus.pattern_provider': ['Provedor de Padrões', 'Pattern Provider'],
    'block.industrialnexus.disk_io_port': ['Porta de E/S de Discos', 'Disk I/O Port'],
    'block.industrialnexus.spatial_io_port': ['Porta Espacial', 'Spatial Port'],
    'item.industrialnexus.spatial_disk_2': ['Disco Espacial 2³', 'Spatial Disk 2³'],
    'item.industrialnexus.spatial_disk_8': ['Disco Espacial 8³', 'Spatial Disk 8³'],
    'item.industrialnexus.spatial_disk_16': ['Disco Espacial 16³', 'Spatial Disk 16³'],
    'tooltip.industrialnexus.spatial_disk.size': ['Região de %s×%s×%s blocos', 'Region of %s×%s×%s blocks'],
    'tooltip.industrialnexus.spatial_disk.empty': ['Vazio', 'Empty'],
    'tooltip.industrialnexus.spatial_disk.stored': ['%s blocos guardados', '%s blocks stored'],
    'gui.industrialnexus.spatial_port.status.0': ['Ponha um disco e dispare', 'Insert a disk and trigger'],
    'gui.industrialnexus.spatial_port.status.1': ['Troca feita', 'Swap done'],
    'gui.industrialnexus.spatial_port.status.2': ['Região bloqueada', 'Region blocked'],
    'gui.industrialnexus.spatial_port.status.3': ['Rede desligada', 'Network offline'],
    'gui.industrialnexus.spatial_port.status.4': ['Sem Disco Espacial', 'No Spatial Disk'],
    'gui.industrialnexus.spatial_port.status.5': ['Tire o disco da saída', 'Take the disk from the output'],
    'gui.industrialnexus.spatial_port.size': ['Cubo de %s×%s×%s à frente', 'Cube of %s×%s×%s in front'],
    'gui.industrialnexus.spatial_port.swap': ['Trocar', 'Swap'],
    'block.industrialnexus.long_range_bridge': ['Ponte de Longa Distância', 'Long-Range Bridge'],
    'item.industrialnexus.linked_crystal': ['Cristal Vinculado', 'Linked Crystal'],
    'advancements.industrialnexus.storage.root.title': ['Armazenamento Avançado', 'Advanced Storage'],
    'advancements.industrialnexus.storage.root.description': ['Uma rede que guarda, mostra e fabrica', 'A network that stores, shows and crafts'],
    'advancements.industrialnexus.storage.quartz.title': ['Pedra que vibra', 'A Stone That Hums'],
    'advancements.industrialnexus.storage.quartz.description': ['Minere Quartzo Ressonante', 'Mine Resonant Quartz'],
    'advancements.industrialnexus.storage.charged.title': ['Carga completa', 'Fully Charged'],
    'advancements.industrialnexus.storage.charged.description': ['Carregue um quartzo no Carregador de Quartzo', 'Charge a quartz in the Quartz Charger'],
    'advancements.industrialnexus.storage.signal.title': ['Sinal limpo', 'Clean Signal'],
    'advancements.industrialnexus.storage.signal.description': ['Faça um Cristal de Sinal', 'Make a Signal Crystal'],
    'advancements.industrialnexus.storage.processor.title': ['O miolo de tudo', 'The Core of It All'],
    'advancements.industrialnexus.storage.processor.description': ['Faça um Processador de Dados', 'Make a Data Processor'],
    'advancements.industrialnexus.storage.controller.title': ['Um cérebro para a base', 'A Brain for the Base'],
    'advancements.industrialnexus.storage.controller.description': ['Monte um Controlador de Rede', 'Build a Network Controller'],
    'advancements.industrialnexus.storage.disk.title': ['Adeus, baús', 'Goodbye, Chests'],
    'advancements.industrialnexus.storage.disk.description': ['Faça o primeiro Disco de Armazenamento', 'Make your first Storage Disk'],
    'advancements.industrialnexus.storage.terminal.title': ['Tudo numa tela', 'Everything on One Screen'],
    'advancements.industrialnexus.storage.terminal.description': ['Faça um Terminal de Armazenamento', 'Make a Storage Terminal'],
    'advancements.industrialnexus.storage.crafting.title': ['Bancada sem fundo', 'Bottomless Workbench'],
    'advancements.industrialnexus.storage.crafting.description': ['Faça um Terminal de Fabricação', 'Make a Crafting Terminal'],
    'advancements.industrialnexus.storage.wireless.title': ['A base no bolso', 'The Base in Your Pocket'],
    'advancements.industrialnexus.storage.wireless.description': ['Faça um Terminal Sem Fio', 'Make a Wireless Terminal'],
    'advancements.industrialnexus.storage.portable.title': ['Mochila de dados', 'Data Backpack'],
    'advancements.industrialnexus.storage.portable.description': ['Faça um Disco Portátil', 'Make a Portable Disk'],
    'advancements.industrialnexus.storage.big_disk.title': ['Espaço de sobra', 'Room to Spare'],
    'advancements.industrialnexus.storage.big_disk.description': ['Faça um Disco de Armazenamento de 256k', 'Make a 256k Storage Disk'],
    'advancements.industrialnexus.storage.automation.title': ['A rede trabalha', 'The Network Works'],
    'advancements.industrialnexus.storage.automation.description': ['Faça um Barramento de Importação', 'Make an Import Bus'],
    'advancements.industrialnexus.storage.autocraft.title': ['Peça e receba', 'Ask and Receive'],
    'advancements.industrialnexus.storage.autocraft.description': ['Faça um Montador de Padrões', 'Make a Pattern Assembler'],
    'advancements.industrialnexus.storage.dense.title': ['Tronco principal', 'Main Trunk'],
    'advancements.industrialnexus.storage.dense.description': ['Faça um Cabo de Dados Denso', 'Make a Dense Data Cable'],
    'advancements.industrialnexus.storage.tunnel.title': ['Atalho', 'Shortcut'],
    'advancements.industrialnexus.storage.tunnel.description': ['Faça um Túnel Ponto a Ponto', 'Make a Point-to-Point Tunnel'],
    ...Object.fromEntries([1, 4, 16, 64, 256].map(k => [`item.industrialnexus.portable_fluid_disk_${k}k`, [`Disco Portátil de Fluidos ${k}k`, `Portable Fluid Disk ${k}k`]])),
    'item.industrialnexus.portable_disk_1k': ['Disco Portátil 1k', 'Portable Disk 1k'],
    'item.industrialnexus.portable_disk_4k': ['Disco Portátil 4k', 'Portable Disk 4k'],
    'item.industrialnexus.portable_disk_16k': ['Disco Portátil 16k', 'Portable Disk 16k'],
    'item.industrialnexus.portable_disk_64k': ['Disco Portátil 64k', 'Portable Disk 64k'],
    'item.industrialnexus.portable_disk_256k': ['Disco Portátil 256k', 'Portable Disk 256k'],
    'item.industrialnexus.redstone_card': ['Cartão de Redstone', 'Redstone Card'],
    'item.industrialnexus.memory_card': ['Cartão de Memória', 'Memory Card'],
    'item.industrialnexus.view_disk': ['Disco de Visão', 'View Disk'],
    'tooltip.industrialnexus.view_disk.empty': ['Sem amostras: grave na Bancada de Discos', 'No samples: write them at the Disk Workbench'],
    'block.industrialnexus.disk_workbench': ['Bancada de Discos', 'Disk Workbench'],
    'gui.industrialnexus.disk_workbench.samples': ['Amostras a gravar no disco', 'Samples to write to the disk'],
    'gui.industrialnexus.disk_workbench.write': ['Gravar', 'Write'],
    'gui.industrialnexus.disk_workbench.no_disk': ['Ponha um Disco de Visão', 'Insert a View Disk'],
    'gui.industrialnexus.disk_workbench.saved': ['%s amostras no disco', '%s samples on the disk'],
    'message.industrialnexus.memory_card.copied': ['Filtro copiado', 'Filter copied'],
    'message.industrialnexus.memory_card.pasted': ['Filtro colado', 'Filter pasted'],
    'message.industrialnexus.memory_card.empty': ['Nada gravado: agache e use num barramento', 'Nothing saved: sneak and use on a bus'],
    'tooltip.industrialnexus.memory_card.samples': ['%s amostras gravadas', '%s samples saved'],
    'item.industrialnexus.capacity_card': ['Cartão de Capacidade', 'Capacity Card'],
    'item.industrialnexus.inverter_card': ['Cartão Inversor', 'Inverter Card'],
    'item.industrialnexus.fuzzy_card': ['Cartão Difuso', 'Fuzzy Card'],
    'tooltip.industrialnexus.redstone_card': ['O barramento só trabalha com sinal de redstone', 'The bus only works with a redstone signal'],
    'tooltip.industrialnexus.capacity_card': ['Libera a segunda fileira do filtro', 'Unlocks the second filter row'],
    'tooltip.industrialnexus.inverter_card': ['O filtro passa a recusar as amostras', 'The filter rejects the samples instead'],
    'tooltip.industrialnexus.fuzzy_card': ['A amostra vale sem olhar dano, encantamento ou nome', 'Samples match ignoring damage, enchantments and name'],
    'item.industrialnexus.resonant_quartz_sword': ['Espada de Quartzo Ressonante', 'Resonant Quartz Sword'],
    'item.industrialnexus.resonant_quartz_pickaxe': ['Picareta de Quartzo Ressonante', 'Resonant Quartz Pickaxe'],
    'item.industrialnexus.resonant_quartz_axe': ['Machado de Quartzo Ressonante', 'Resonant Quartz Axe'],
    'item.industrialnexus.resonant_quartz_shovel': ['Pá de Quartzo Ressonante', 'Resonant Quartz Shovel'],
    'item.industrialnexus.resonant_quartz_hoe': ['Enxada de Quartzo Ressonante', 'Resonant Quartz Hoe'],
    'item.industrialnexus.resonant_quartz_wrench': ['Chave de Quartzo', 'Quartz Wrench'],
    'gui.industrialnexus.disk_io_port.emptying': ['Esvaziar', 'Empty'],
    'gui.industrialnexus.disk_io_port.filling': ['Encher', 'Fill'],
    'gui.industrialnexus.disk_io_port.switch': ['Trocar', 'Switch'],
    'gui.industrialnexus.long_range_bridge.empty': ['Sem cristal vinculado', 'No linked crystal'],
    'gui.industrialnexus.long_range_bridge.alone': ['Procurando a outra ponte...', 'Looking for the other bridge...'],
    'gui.industrialnexus.long_range_bridge.linked': ['Ligada à outra ponte', 'Linked to the other bridge'],
    'message.industrialnexus.linked_crystal.need_two': ['Segure os dois cristais juntos para vincular', 'Hold both crystals together to link them'],
    'message.industrialnexus.linked_crystal.paired': ['Os cristais agora são um par', 'The crystals are now a pair'],
    'tooltip.industrialnexus.linked_crystal.unpaired': ['Sem par: use com os dois na mão', 'Unpaired: use with both in hand'],
    'tooltip.industrialnexus.linked_crystal.paired': ['Par %s', 'Pair %s'],
    'block.industrialnexus.network_interface': ['Interface de Rede', 'Network Interface'],
    'gui.industrialnexus.terminal.encode.hint': ['Grava a receita da bancada num Padrão em Branco', 'Writes the bench recipe onto a Blank Pattern'],
    'gui.industrialnexus.terminal.craft_hint': ['Ctrl + clique: fabricar', 'Ctrl + click: craft'],
    'gui.industrialnexus.terminal.craft_queued': ['Pedido aceito: %s fabricações', 'Request accepted: %s crafts'],
    'gui.industrialnexus.terminal.craft_missing': ['Falta: %s', 'Missing: %s'],
    'block.industrialnexus.wireless_access_point': ['Ponto de Acesso Sem Fio', 'Wireless Access Point'],
    'item.industrialnexus.wireless_terminal': ['Terminal Sem Fio', 'Wireless Terminal'],
    'message.industrialnexus.wireless_terminal.linked': ['Terminal vinculado a este ponto de acesso', 'Terminal linked to this access point'],
    'message.industrialnexus.wireless_terminal.unlinked': ['Sem vínculo: clique num Ponto de Acesso Sem Fio', 'Not linked: click a Wireless Access Point'],
    'message.industrialnexus.wireless_terminal.out_of_range': ['Fora do alcance do ponto de acesso', 'Out of range of the access point'],
    'tooltip.industrialnexus.wireless_terminal.linked': ['Vinculado a %s, %s, %s', 'Linked to %s, %s, %s'],
    'tooltip.industrialnexus.wireless_terminal.range': ['Alcance: %s blocos', 'Range: %s blocks'],
    'block.industrialnexus.import_bus': ['Barramento de Importação', 'Import Bus'],
    'block.industrialnexus.p2p_tunnel': ['Túnel Ponto a Ponto', 'Point-to-Point Tunnel'],
    'gui.industrialnexus.p2p_tunnel.input': ['Modo: entrada', 'Mode: input'],
    'gui.industrialnexus.p2p_tunnel.output': ['Modo: saída', 'Mode: output'],
    'gui.industrialnexus.p2p_tunnel.unlinked': ['Sem vínculo', 'Not linked'],
    'gui.industrialnexus.p2p_tunnel.frequency': ['Frequência %s', 'Frequency %s'],
    'gui.industrialnexus.p2p_tunnel.hint': ['Use o Cartão de Memória', 'Use the Memory Card'],
    'gui.industrialnexus.p2p_tunnel.switch': ['Trocar modo', 'Switch mode'],
    'message.industrialnexus.memory_card.tunnel_copied': ['Frequência copiada: este túnel é a entrada', 'Frequency copied: this tunnel is the input'],
    'message.industrialnexus.memory_card.tunnel_pasted': ['Frequência colada: este túnel é uma saída', 'Frequency pasted: this tunnel is an output'],
    'block.industrialnexus.level_emitter': ['Emissor de Nível', 'Level Emitter'],
    'block.industrialnexus.fluid_import_bus': ['Barramento de Importação de Fluidos', 'Fluid Import Bus'],
    'block.industrialnexus.fluid_export_bus': ['Barramento de Exportação de Fluidos', 'Fluid Export Bus'],
    'block.industrialnexus.placement_plane': ['Plano de Colocação', 'Placement Plane'],
    'block.industrialnexus.breaking_plane': ['Plano de Quebra', 'Breaking Plane'],
    'block.industrialnexus.network_energy_cell': ['Célula de Energia da Rede', 'Network Energy Cell'],
    'block.industrialnexus.dense_energy_cell': ['Célula de Energia Densa', 'Dense Energy Cell'],
    'block.industrialnexus.creative_energy_cell': ['Célula de Energia Criativa', 'Creative Energy Cell'],
    'block.industrialnexus.energy_acceptor': ['Receptor de Energia', 'Energy Acceptor'],
    'block.industrialnexus.quartz_glass': ['Vidro de Quartzo', 'Quartz Glass'],
    'block.industrialnexus.vibrant_quartz_glass': ['Vidro de Quartzo Vibrante', 'Vibrant Quartz Glass'],
    'block.industrialnexus.quartz_fixture': ['Luminária de Quartzo', 'Quartz Fixture'],
    'block.industrialnexus.meteoric_chest': ['Baú de Pedra Meteórica', 'Meteoric Stone Chest'],
    'block.industrialnexus.smooth_meteoric_chest': ['Baú de Pedra Meteórica Lisa', 'Smooth Meteoric Stone Chest'],
    'block.industrialnexus.meteoric_tank': ['Tanque de Pedra Meteórica', 'Meteoric Stone Tank'],
    'block.industrialnexus.conversion_monitor': ['Monitor de Conversão', 'Conversion Monitor'],
    'block.industrialnexus.light_detector': ['Detector de Luz', 'Light Detector'],
    'block.industrialnexus.tiny_tnt': ['TNT Minúscula', 'Tiny TNT'],
    'item.industrialnexus.signal_crystal_sword': ['Espada de Cristal de Sinal', 'Signal Crystal Sword'],
    'item.industrialnexus.signal_crystal_pickaxe': ['Picareta de Cristal de Sinal', 'Signal Crystal Pickaxe'],
    'item.industrialnexus.signal_crystal_axe': ['Machado de Cristal de Sinal', 'Signal Crystal Axe'],
    'item.industrialnexus.signal_crystal_shovel': ['Pá de Cristal de Sinal', 'Signal Crystal Shovel'],
    'item.industrialnexus.signal_crystal_hoe': ['Enxada de Cristal de Sinal', 'Signal Crystal Hoe'],
    'item.industrialnexus.nether_quartz_sword': ['Espada de Quartzo do Nether', 'Nether Quartz Sword'],
    'item.industrialnexus.nether_quartz_pickaxe': ['Picareta de Quartzo do Nether', 'Nether Quartz Pickaxe'],
    'item.industrialnexus.nether_quartz_axe': ['Machado de Quartzo do Nether', 'Nether Quartz Axe'],
    'item.industrialnexus.nether_quartz_shovel': ['Pá de Quartzo do Nether', 'Nether Quartz Shovel'],
    'item.industrialnexus.nether_quartz_hoe': ['Enxada de Quartzo do Nether', 'Nether Quartz Hoe'],
    'item.industrialnexus.nether_quartz_wrench': ['Chave de Quartzo do Nether', 'Nether Quartz Wrench'],
    'item.industrialnexus.matter_cannon': ['Canhão de Matéria', 'Matter Cannon'],
    'item.industrialnexus.meteorite_compass': ['Bússola de Meteorito', 'Meteorite Compass'],
    'message.industrialnexus.meteorite_compass.none': ['Nenhum meteorito conhecido por perto', 'No known meteorite nearby'],
    'message.industrialnexus.meteorite_compass.here': ['O meteorito está aqui', 'The meteorite is right here'],
    'message.industrialnexus.meteorite_compass.found': ['Meteorito a %s blocos, a %s', 'Meteorite %s blocks away, to the %s'],
    'message.industrialnexus.meteorite_compass.n': ['norte', 'north'],
    'message.industrialnexus.meteorite_compass.ne': ['nordeste', 'northeast'],
    'message.industrialnexus.meteorite_compass.e': ['leste', 'east'],
    'message.industrialnexus.meteorite_compass.se': ['sudeste', 'southeast'],
    'message.industrialnexus.meteorite_compass.s': ['sul', 'south'],
    'message.industrialnexus.meteorite_compass.sw': ['sudoeste', 'southwest'],
    'message.industrialnexus.meteorite_compass.w': ['oeste', 'west'],
    'message.industrialnexus.meteorite_compass.nw': ['noroeste', 'northwest'],
    'item.industrialnexus.color_applicator': ['Aplicador de Cor', 'Color Applicator'],
    'message.industrialnexus.matter_cannon.no_charge': ['Sem carga', 'No charge'],
    'message.industrialnexus.matter_cannon.no_ammo': ['Sem Esferas de Matéria', 'No Matter Balls'],
    'message.industrialnexus.color_applicator.color': ['Cor: %s', 'Color: %s'],
    'tooltip.industrialnexus.color_applicator.clean': ['limpar', 'clean'],
    'block.industrialnexus.smart_data_cable': ['Cabo de Dados Inteligente', 'Smart Data Cable'],
    'block.industrialnexus.dense_smart_data_cable': ['Cabo de Dados Inteligente Denso', 'Dense Smart Data Cable'],
    'block.industrialnexus.crafting_coprocessor': ['Coprocessador de Fabricação', 'Crafting Co-Processor'],
    'block.industrialnexus.crafting_unit': ['Unidade de Fabricação', 'Crafting Unit'],
    'block.industrialnexus.spatial_pylon': ['Pilar Espacial', 'Spatial Pylon'],
    'item.industrialnexus.resonant_quartz_cutting_knife': ['Faca de Corte de Quartzo Ressonante', 'Resonant Quartz Cutting Knife'],
    'item.industrialnexus.nether_quartz_cutting_knife': ['Faca de Corte de Quartzo do Nether', 'Nether Quartz Cutting Knife'],
    'block.industrialnexus.pattern_access_terminal': ['Terminal de Acesso a Padrões', 'Pattern Access Terminal'],
    'gui.industrialnexus.pattern_access.none': ['Nenhum provedor', 'No providers'],
    'gui.industrialnexus.pattern_access.title': ['Padrões', 'Patterns'],
    'gui.industrialnexus.pattern_access.open': ['Abrir', 'Open'],
    'block.industrialnexus.crafting_monitor': ['Monitor de Fabricação', 'Crafting Monitor'],
    ...Object.fromEntries([1, 4, 16, 64, 256].map(k => [`block.industrialnexus.crafting_storage_${k}k`, [`Armazenamento de Fabricação ${k}k`, `${k}k Crafting Storage`]])),
    'block.industrialnexus.spatial_anchor': ['Âncora Espacial', 'Spatial Anchor'],
    'block.industrialnexus.storage_monitor': ['Monitor de Armazenamento', 'Storage Monitor'],
    'gui.industrialnexus.spatial_anchor.holding': ['Mantendo o chunk carregado', 'Keeping the chunk loaded'],
    'gui.industrialnexus.spatial_anchor.offline': ['Rede desligada: chunk solto', 'Network offline: chunk released'],
    'block.industrialnexus.budding_resonant_quartz': ['Quartzo Ressonante Brotador', 'Budding Resonant Quartz'],
    'block.industrialnexus.small_quartz_bud': ['Broto Pequeno de Quartzo', 'Small Quartz Bud'],
    'block.industrialnexus.medium_quartz_bud': ['Broto Médio de Quartzo', 'Medium Quartz Bud'],
    'block.industrialnexus.large_quartz_bud': ['Broto Grande de Quartzo', 'Large Quartz Bud'],
    'block.industrialnexus.quartz_cluster': ['Aglomerado de Quartzo', 'Quartz Cluster'],
    'block.industrialnexus.growth_accelerator': ['Acelerador de Crescimento', 'Growth Accelerator'],
    'item.industrialnexus.entropy_manipulator': ['Manipulador de Entropia', 'Entropy Manipulator'],
    'item.industrialnexus.charged_staff': ['Cajado Carregado', 'Charged Staff'],
    'gui.industrialnexus.growth_accelerator.offline': ['Rede desligada', 'Network offline'],
    'gui.industrialnexus.growth_accelerator.working': ['Acelerando %s brotadores', 'Accelerating %s budding blocks'],
    'message.industrialnexus.entropy_manipulator.empty': ['Sem carga', 'No charge'],
    'block.industrialnexus.disk_chest': ['Baú de Disco', 'Disk Chest'],
    'message.industrialnexus.disk_chest.empty': ['Ponha um Disco de Armazenamento', 'Insert a Storage Disk'],
    'block.industrialnexus.resonant_quartz_slab': ['Laje de Quartzo Ressonante', 'Resonant Quartz Slab'],
    'block.industrialnexus.resonant_quartz_stairs': ['Escada de Quartzo Ressonante', 'Resonant Quartz Stairs'],
    'block.industrialnexus.resonant_quartz_wall': ['Muro de Quartzo Ressonante', 'Resonant Quartz Wall'],
    'block.industrialnexus.cut_resonant_quartz_slab': ['Laje de Quartzo Ressonante Cortado', 'Cut Resonant Quartz Slab'],
    'block.industrialnexus.cut_resonant_quartz_stairs': ['Escada de Quartzo Ressonante Cortado', 'Cut Resonant Quartz Stairs'],
    'block.industrialnexus.cut_resonant_quartz_wall': ['Muro de Quartzo Ressonante Cortado', 'Cut Resonant Quartz Wall'],
    'block.industrialnexus.smooth_resonant_quartz_slab': ['Laje de Quartzo Ressonante Liso', 'Smooth Resonant Quartz Slab'],
    'block.industrialnexus.smooth_resonant_quartz_stairs': ['Escada de Quartzo Ressonante Liso', 'Smooth Resonant Quartz Stairs'],
    'block.industrialnexus.smooth_resonant_quartz_wall': ['Muro de Quartzo Ressonante Liso', 'Smooth Resonant Quartz Wall'],
    'block.industrialnexus.resonant_quartz_brick_slab': ['Laje de Tijolos de Quartzo Ressonante', 'Resonant Quartz Brick Slab'],
    'block.industrialnexus.resonant_quartz_brick_stairs': ['Escada de Tijolos de Quartzo Ressonante', 'Resonant Quartz Brick Stairs'],
    'block.industrialnexus.resonant_quartz_brick_wall': ['Muro de Tijolos de Quartzo Ressonante', 'Resonant Quartz Brick Wall'],
    'block.industrialnexus.chiseled_resonant_quartz_slab': ['Laje de Quartzo Ressonante Talhado', 'Chiseled Resonant Quartz Slab'],
    'block.industrialnexus.chiseled_resonant_quartz_stairs': ['Escada de Quartzo Ressonante Talhado', 'Chiseled Resonant Quartz Stairs'],
    'block.industrialnexus.chiseled_resonant_quartz_wall': ['Muro de Quartzo Ressonante Talhado', 'Chiseled Resonant Quartz Wall'],
    'block.industrialnexus.resonant_quartz_pillar_slab': ['Laje de Pilar de Quartzo Ressonante', 'Resonant Quartz Pillar Slab'],
    'block.industrialnexus.resonant_quartz_pillar_stairs': ['Escada de Pilar de Quartzo Ressonante', 'Resonant Quartz Pillar Stairs'],
    'block.industrialnexus.resonant_quartz_pillar_wall': ['Muro de Pilar de Quartzo Ressonante', 'Resonant Quartz Pillar Wall'],
    'block.industrialnexus.signal_crystal_slab': ['Laje de Cristal de Sinal', 'Signal Crystal Slab'],
    'block.industrialnexus.signal_crystal_stairs': ['Escada de Cristal de Sinal', 'Signal Crystal Stairs'],
    'block.industrialnexus.signal_crystal_wall': ['Muro de Cristal de Sinal', 'Signal Crystal Wall'],
    'block.industrialnexus.meteoric_stone_slab': ['Laje de Pedra Meteórica', 'Meteoric Stone Slab'],
    'block.industrialnexus.meteoric_stone_stairs': ['Escada de Pedra Meteórica', 'Meteoric Stone Stairs'],
    'block.industrialnexus.meteoric_stone_wall': ['Muro de Pedra Meteórica', 'Meteoric Stone Wall'],
    'block.industrialnexus.smooth_meteoric_stone_slab': ['Laje de Pedra Meteórica Lisa', 'Smooth Meteoric Stone Slab'],
    'block.industrialnexus.smooth_meteoric_stone_stairs': ['Escada de Pedra Meteórica Lisa', 'Smooth Meteoric Stone Stairs'],
    'block.industrialnexus.smooth_meteoric_stone_wall': ['Muro de Pedra Meteórica Lisa', 'Smooth Meteoric Stone Wall'],
    'block.industrialnexus.meteoric_stone_brick_slab': ['Laje de Tijolos de Pedra Meteórica', 'Meteoric Stone Brick Slab'],
    'block.industrialnexus.meteoric_stone_brick_stairs': ['Escada de Tijolos de Pedra Meteórica', 'Meteoric Stone Brick Stairs'],
    'block.industrialnexus.meteoric_stone_brick_wall': ['Muro de Tijolos de Pedra Meteórica', 'Meteoric Stone Brick Wall'],
    'block.industrialnexus.small_meteoric_stone_brick_slab': ['Laje de Tijolos Pequenos de Pedra Meteórica', 'Small Meteoric Stone Brick Slab'],
    'block.industrialnexus.small_meteoric_stone_brick_stairs': ['Escada de Tijolos Pequenos de Pedra Meteórica', 'Small Meteoric Stone Brick Stairs'],
    'block.industrialnexus.small_meteoric_stone_brick_wall': ['Muro de Tijolos Pequenos de Pedra Meteórica', 'Small Meteoric Stone Brick Wall'],
    'block.industrialnexus.toggle_link': ['Chave de Rede', 'Network Switch'],
    'block.industrialnexus.inverted_toggle_link': ['Chave de Rede Invertida', 'Inverted Network Switch'],
    'block.industrialnexus.vibration_chamber': ['Câmara de Vibração', 'Vibration Chamber'],
    'block.industrialnexus.matter_condenser': ['Condensador de Matéria', 'Matter Condenser'],
    'item.industrialnexus.matter_ball': ['Esfera de Matéria', 'Matter Ball'],
    'item.industrialnexus.resonant_quartz_dust': ['Pó de Quartzo Ressonante', 'Resonant Quartz Dust'],
    'item.industrialnexus.meteoric_dust': ['Pó Meteórico', 'Meteoric Dust'],
    'block.industrialnexus.crank': ['Manivela', 'Crank'],
    'item.industrialnexus.singularity': ['Singularidade', 'Singularity'],
    'block.industrialnexus.resonant_quartz_block': ['Bloco de Quartzo Ressonante', 'Resonant Quartz Block'],
    'block.industrialnexus.cut_resonant_quartz': ['Quartzo Ressonante Cortado', 'Cut Resonant Quartz'],
    'block.industrialnexus.smooth_resonant_quartz': ['Quartzo Ressonante Liso', 'Smooth Resonant Quartz'],
    'block.industrialnexus.resonant_quartz_bricks': ['Tijolos de Quartzo Ressonante', 'Resonant Quartz Bricks'],
    'block.industrialnexus.chiseled_resonant_quartz': ['Quartzo Ressonante Talhado', 'Chiseled Resonant Quartz'],
    'block.industrialnexus.resonant_quartz_pillar': ['Pilar de Quartzo Ressonante', 'Resonant Quartz Pillar'],
    'block.industrialnexus.signal_crystal_block': ['Bloco de Cristal de Sinal', 'Signal Crystal Block'],
    'block.industrialnexus.meteoric_stone': ['Pedra Meteórica', 'Meteoric Stone'],
    'block.industrialnexus.smooth_meteoric_stone': ['Pedra Meteórica Lisa', 'Smooth Meteoric Stone'],
    'block.industrialnexus.meteoric_stone_bricks': ['Tijolos de Pedra Meteórica', 'Meteoric Stone Bricks'],
    'block.industrialnexus.small_meteoric_stone_bricks': ['Tijolos Pequenos de Pedra Meteórica', 'Small Meteoric Stone Bricks'],
    'gui.industrialnexus.vibration_chamber.burning': ['Gerando %s', 'Generating %s'],
    'gui.industrialnexus.vibration_chamber.idle': ['Parada: ponha combustível', 'Idle: add fuel'],
    'gui.industrialnexus.matter_condenser.mode.0': ['Modo: lixeira', 'Mode: trash'],
    'gui.industrialnexus.matter_condenser.mode.1': ['Modo: Esfera de Matéria', 'Mode: Matter Ball'],
    'gui.industrialnexus.matter_condenser.mode.2': ['Modo: Singularidade', 'Mode: Singularity'],
    'gui.industrialnexus.matter_condenser.switch': ['Trocar modo', 'Switch mode'],
    'gui.industrialnexus.level_emitter.filter': ['Itens a contar', 'Items to count'],
    'gui.industrialnexus.level_emitter.threshold': ['Liga com %s ou mais', 'On with %s or more'],
    'gui.industrialnexus.fluid_import_bus.filter': ['Baldes de amostra (vazio puxa tudo)', 'Sample buckets (empty pulls all)'],
    'gui.industrialnexus.fluid_export_bus.filter': ['Baldes de amostra a enviar', 'Sample buckets to send'],
    'gui.industrialnexus.placement_plane.filter': ['Blocos a colocar', 'Blocks to place'],
    'gui.industrialnexus.breaking_plane.filter': ['Só quebrar (vazio quebra tudo)', 'Only break (empty breaks all)'],
    'block.industrialnexus.storage_bus': ['Barramento de Armazenamento', 'Storage Bus'],
    'gui.industrialnexus.storage_bus.filter': ['Só guardar aqui (vazio: o que sobrar)', 'Only store here (empty: overflow)'],
    'block.industrialnexus.export_bus': ['Barramento de Exportação', 'Export Bus'],
    'item.industrialnexus.data_processor': ['Processador de Dados', 'Data Processor'],
    'item.industrialnexus.advanced_processor': ['Processador Avançado', 'Advanced Processor'],
    'item.industrialnexus.resonant_quartz': ['Quartzo Ressonante', 'Resonant Quartz'],
    'item.industrialnexus.charged_resonant_quartz': ['Quartzo Ressonante Carregado', 'Charged Resonant Quartz'],
    'item.industrialnexus.signal_crystal': ['Cristal de Sinal', 'Signal Crystal'],
    'block.industrialnexus.resonant_quartz_ore': ['Minério de Quartzo Ressonante', 'Resonant Quartz Ore'],
    'block.industrialnexus.deepslate_resonant_quartz_ore': ['Minério de Quartzo Ressonante de Ardósia', 'Deepslate Resonant Quartz Ore'],
    'block.industrialnexus.quartz_charger': ['Carregador de Quartzo', 'Quartz Charger'],
    'block.industrialnexus.circuit_press': ['Prensa de Circuitos', 'Circuit Press'],
    'item.industrialnexus.disk_housing': ['Carcaça de Disco', 'Disk Housing'],
    ...Object.fromEntries(Object.keys(DISKS).map(k => [`item.industrialnexus.storage_disk_${k}k`,
        [`Disco de Armazenamento ${k}k`, `${k}k Storage Disk`]])),
    'tooltip.industrialnexus.storage_disk.items': ['%s / %s itens', '%s / %s items'],
    'tooltip.industrialnexus.storage_disk.types': ['%s / %s tipos', '%s / %s types'],
    'gui.industrialnexus.network.online': ['Rede ligada', 'Network online'],
    'gui.industrialnexus.network.no_power': ['Sem energia', 'No power'],
    'gui.industrialnexus.network.conflict': ['Mais de um controlador', 'More than one controller'],
    'gui.industrialnexus.network.devices': ['Aparelhos: %s', 'Devices: %s'],
    ...Object.fromEntries(Object.keys(FLUID_DISKS).map(k => [`item.industrialnexus.fluid_disk_${k}k`,
        [`Disco de Fluidos ${k}k`, `${k}k Fluid Disk`]])),
    'tooltip.industrialnexus.fluid_disk.buckets': ['%s / %s baldes', '%s / %s buckets'],
    'gui.industrialnexus.terminal.stored_fluid': ['Na rede: %s mB', 'In network: %s mB'],
    'gui.industrialnexus.terminal.fluid_hint': ['Clique com um balde vazio para encher', 'Click with an empty bucket to fill it'],
    'gui.industrialnexus.network.disks': ['Discos: %s', 'Disks: %s'],
    'gui.industrialnexus.network.cost': ['Gasto: %s', 'Usage: %s'],
    'gui.industrialnexus.import_bus.filter': ['Filtro (vazio puxa tudo)', 'Filter (empty pulls everything)'],
    'gui.industrialnexus.export_bus.filter': ['Itens a enviar', 'Items to send'],
    'gui.industrialnexus.terminal.search': ['Buscar...', 'Search...'],
    'gui.industrialnexus.terminal.stored': ['Na rede: %s', 'In network: %s'],
    'gui.industrialnexus.terminal.offline': ['Rede desligada', 'Network offline'],
    ...GUIDE,
};
for (const [file, column] of [['pt_br.json', 0], ['en_us.json', 1]]) {
    const full = assets('lang', file), text = fs.readFileSync(full, 'utf8'), eol = text.includes('\r\n') ? '\r\n' : '\n';
    const lang = JSON.parse(text);
    for (const [key, names] of Object.entries(LANG)) lang[key] = names[column];
    const sorted = Object.fromEntries(Object.keys(lang).sort().map(k => [k, lang[k]]));
    fs.writeFileSync(full, JSON.stringify(sorted, null, 2).replace(/\n/g, eol) + eol);
}
applyOriginals();
console.log('Armazenamento Avançado: recursos gerados.');
