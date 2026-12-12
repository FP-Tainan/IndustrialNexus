// Gera os recursos do Steelworks (porte do Immersive Engineering) a partir do IE extraído.
//
//   node docs/ferramentas/steelworks.mjs "<pasta do IE extraído>" [<pasta assets+data do Minecraft 26.4>]
//
// O que faz:
//  - copia as texturas usadas para textures/{block,item}/steelworks/ (nada do IE fora dessas pastas);
//  - escreve estados de bloco, modelos, definições de item e saques no formato da 26.4;
//  - converte as receitas de bancada, fornalha e cortador do IE para recipe/steelworks/, trocando os ids pelos do
//    Nexus e deixando de fora as que repetem receitas que o Nexus já tinha;
//  - junta as etiquetas c: e minecraft: do IE (só com valores que existem no Nexus);
//  - escreve a geração dos minérios e os nomes em inglês e português.
// Pode rodar de novo: arquivos inteiros são reescritos; idiomas e etiquetas são unidos.

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { readPng, writePng, signBlockTexture, signGuiTexture } from './png.mjs';
import { load as loadNbt, save as saveNbt } from './nbt.mjs';

const IE = process.argv[2];
const VANILLA = process.argv[3];
if (!IE) throw new Error('uso: node steelworks.mjs <pasta do IE> [<pasta do Minecraft 26.4>]');
const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'src/main/resources');
const A = path.join(RES, 'assets/industrialnexus');
const D = path.join(RES, 'data/industrialnexus');
const IEA = path.join(IE, 'assets/immersiveengineering');
const IED = path.join(IE, 'data/immersiveengineering');
const NS = 'industrialnexus';

const readJson = p => JSON.parse(fs.readFileSync(p, 'utf8'));
const exists = p => fs.existsSync(p);
function writeJson(p, obj) {
    fs.mkdirSync(path.dirname(p), { recursive: true });
    fs.writeFileSync(p, JSON.stringify(obj, null, 2) + '\n');
}
function rmrf(p) { if (exists(p)) fs.rmSync(p, { recursive: true, force: true }); }

// ── o conteúdo desta parte ──────────────────────────────────────────────────────────────────
const SHEET_METALS = ['copper', 'aluminum', 'lead', 'silver', 'nickel', 'uranium', 'constantan', 'electrum', 'steel', 'iron', 'gold'];
const COLORS = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple',
    'blue', 'brown', 'green', 'red', 'black'];
const STYLES = ['horizontal', 'vertical', 'packaged'];

const METAL_PT = { copper: 'Cobre', aluminum: 'Alumínio', lead: 'Chumbo', silver: 'Prata', nickel: 'Níquel', uranium: 'Urânio',
    constantan: 'Constantã', electrum: 'Eletro', steel: 'Aço', iron: 'Ferro', gold: 'Ouro' };
const METAL_EN = { copper: 'Copper', aluminum: 'Aluminum', lead: 'Lead', silver: 'Silver', nickel: 'Nickel', uranium: 'Uranium',
    constantan: 'Constantan', electrum: 'Electrum', steel: 'Steel', iron: 'Iron', gold: 'Gold' };
// "Chapa X" é feminino, como a "Lã X" do jogo em pt-BR
const COLOR_PT = { white: 'Branca', orange: 'Laranja', magenta: 'Magenta', light_blue: 'Azul-clara', yellow: 'Amarela',
    lime: 'Verde-limão', pink: 'Rosa', gray: 'Cinza', light_gray: 'Cinza-clara', cyan: 'Ciano', purple: 'Roxa', blue: 'Azul',
    brown: 'Marrom', green: 'Verde', red: 'Vermelha', black: 'Preta' };
const COLOR_EN = Object.fromEntries(COLORS.map(c => [c, c.split('_').map(w => w[0].toUpperCase() + w.slice(1)).join(' ')]));

/** Blocos novos: id → { model, tex, pt, en, loot, mine, ie } */
const BLOCKS = {};
/** Itens novos (sem bloco): id → { tex, pt, en, ie } */
const ITEMS = {};
/** IE → Nexus, para receitas, saques e etiquetas. */
const MAP = {};

function block(id, def) { BLOCKS[id] = def; if (def.ie) MAP[def.ie] = `${NS}:${id}`; }
function item(id, def) { ITEMS[id] = def; if (def.ie) MAP[def.ie] = `${NS}:${id}`; }
const T = (folder, name) => `${NS}:block/steelworks/${folder}/${name}`;

// minérios novos; o chumbo e o urânio são os do Industrial Core
const ORE_PT = { aluminum: 'Bauxita', silver: 'Prata', nickel: 'Níquel' };
const ORE_EN = { aluminum: 'Bauxite', silver: 'Silver', nickel: 'Nickel' };
for (const m of ['aluminum', 'silver', 'nickel']) {
    const tool = m === 'aluminum' ? 'stone' : 'iron';
    block(`${m}_ore`, { model: 'cube_all', tex: T('metal', `ore_${m}`), loot: { ore: `${NS}:raw_${m}` }, mine: ['pickaxe', tool],
        pt: `Minério de ${ORE_PT[m]}`, en: `${ORE_EN[m]} Ore`, ie: `ore_${m}` });
    block(`deepslate_${m}_ore`, { model: 'cube_all', tex: T('metal', `deepslate_ore_${m}`), loot: { ore: `${NS}:raw_${m}` },
        mine: ['pickaxe', tool], pt: `Minério de ${ORE_PT[m]} em Ardósia`, en: `Deepslate ${ORE_EN[m]} Ore`, ie: `deepslate_ore_${m}` });
}
MAP.ore_lead = `${NS}:lead_ore`; MAP.deepslate_ore_lead = `${NS}:deepslate_lead_ore`;
MAP.ore_uranium = `${NS}:uranium_ore`; MAP.deepslate_ore_uranium = `${NS}:deepslate_uranium_ore`;

const RAW_PT = { aluminum: 'Bauxita Bruta', lead: 'Chumbo Bruto', silver: 'Prata Bruta', nickel: 'Níquel Bruto', uranium: 'Urânio Bruto' };
const RAW_EN = { aluminum: 'Raw Bauxite', lead: 'Raw Lead', silver: 'Raw Silver', nickel: 'Raw Nickel', uranium: 'Raw Uranium' };
for (const m of ['aluminum', 'lead', 'silver', 'nickel', 'uranium']) {
    block(`raw_${m}_block`, { model: 'cube_all', tex: T('metal', `raw_${m}`), loot: 'self',
        mine: ['pickaxe', m === 'aluminum' ? 'stone' : 'iron'], pt: `Bloco de ${RAW_PT[m]}`, en: `Block of ${RAW_EN[m]}`, ie: `raw_block_${m}` });
    if (m === 'lead' || m === 'uranium') MAP[`raw_${m}`] = `${NS}:raw_${m}`;
    else item(`raw_${m}`, { tex: `metal_raw_${m}`, pt: RAW_PT[m], en: RAW_EN[m], ie: `raw_${m}` });
}

for (const m of ['aluminum', 'nickel', 'constantan', 'electrum']) {
    block(`${m}_block`, { model: 'cube_all', tex: T('metal', `storage_${m}`), loot: 'self', mine: ['pickaxe', 'stone'],
        pt: `Bloco de ${METAL_PT[m]}`, en: `Block of ${METAL_EN[m]}`, ie: `storage_${m}` });
    item(`ingot_${m}`, { tex: `metal_ingot_${m}`, pt: `Lingote de ${METAL_PT[m]}`, en: `${METAL_EN[m]} Ingot`, ie: `ingot_${m}` });
}
for (const m of ['lead', 'silver', 'steel', 'uranium']) { MAP[`storage_${m}`] = `${NS}:${m}_block`; MAP[`ingot_${m}`] = `${NS}:ingot_${m}`; }
MAP.storage_copper = 'minecraft:copper_block';

for (const m of ['aluminum', 'lead', 'silver', 'nickel', 'uranium', 'constantan', 'electrum', 'steel']) {
    item(`nugget_${m}`, { tex: `metal_nugget_${m}`, pt: `Pepita de ${METAL_PT[m]}`, en: `${METAL_EN[m]} Nugget`, ie: `nugget_${m}` });
}
MAP.nugget_copper = 'minecraft:copper_nugget';
// fatia 8m: o balde de ácido de redstone (a receita de bancada dele) é o do fluido do Nexus
MAP.redstone_acid_bucket = `${NS}:redstone_acid_bucket`;
item('nugget_netherite', { tex: 'metal_nugget_netherite', pt: 'Pepita de Netherite', en: 'Netherite Nugget', ie: 'nugget_netherite' });
for (const m of SHEET_METALS) {
    if (['aluminum', 'silver', 'nickel', 'uranium', 'constantan', 'electrum'].includes(m)) {
        item(`plate_${m}`, { tex: `metal_plate_${m}`, pt: `Placa de ${METAL_PT[m]}`, en: `${METAL_EN[m]} Plate`, ie: `plate_${m}` });
    } else MAP[`plate_${m}`] = `${NS}:plate_${m}`;
    if (['aluminum', 'nickel', 'uranium', 'constantan', 'electrum', 'steel'].includes(m)) {
        item(`dust_${m}`, { tex: `metal_dust_${m}`, pt: `Pó de ${METAL_PT[m]}`, en: `${METAL_EN[m]} Grit`, ie: `dust_${m}` });
    } else MAP[`dust_${m}`] = `${NS}:dust_${m}`;
}

// chapas
const SLAB_OF = {};
function withSlab(id, def, slabPt, slabEn, ieSlab) {
    block(id, def);
    block(`${id}_slab`, { model: 'slab', of: id, tex: def.tex, glass: def.glass, loot: 'slab', mine: def.mine, pt: slabPt, en: slabEn, ie: ieSlab });
    SLAB_OF[`${id}_slab`] = id;
}
for (const m of SHEET_METALS) {
    withSlab(`sheetmetal_${m}`, { model: 'cube_all', tex: T('metal', `sheetmetal_${m}`), loot: 'self', mine: ['pickaxe'],
        pt: `Chapa de ${METAL_PT[m]}`, en: `${METAL_EN[m]} Sheetmetal`, ie: `sheetmetal_${m}` },
        `Laje de Chapa de ${METAL_PT[m]}`, `${METAL_EN[m]} Sheetmetal Slab`, `slab_sheetmetal_${m}`);
}
// fatia 7bc: as lajes dos blocos de metal do IE ({@code slab_storage_*}). Chumbo, prata, aço e urânio são os blocos do
// Nexus (do Industrial Core), e a laje fica com a textura deles, para casar com o bloco cheio do lado.
for (const m of ['aluminum', 'lead', 'silver', 'nickel', 'uranium', 'constantan', 'electrum', 'steel']) {
    const tex = ['lead', 'silver', 'steel', 'uranium'].includes(m) ? `${NS}:block/${m}_block` : T('metal', `storage_${m}`);
    block(`${m}_block_slab`, { model: 'slab', of: `${m}_block`, tex, ownTex: !tex.includes('/steelworks/'), loot: 'slab', mine: ['pickaxe', 'stone'],
        pt: `Laje de ${METAL_PT[m]}`, en: `${METAL_EN[m]} Slab`, ie: `slab_storage_${m}` });
    SLAB_OF[`${m}_block_slab`] = `${m}_block`;
}
for (const c of COLORS) {
    withSlab(`sheetmetal_${c}`, { model: 'cube_all', tex: T('metal', `sheetmetal_${c}`), loot: 'self', mine: ['pickaxe'],
        pt: `Chapa ${COLOR_PT[c]}`, en: `${COLOR_EN[c]} Sheetmetal`, ie: `sheetmetal_colored_${c}` },
        `Laje de Chapa ${COLOR_PT[c]}`, `${COLOR_EN[c]} Sheetmetal Slab`, `slab_sheetmetal_colored_${c}`);
}

// madeira tratada
const STYLE_PT = { horizontal: '', vertical: ' (Verticais)', packaged: ' (Empacotadas)' };
const STYLE_EN = { horizontal: '', vertical: ' (Vertical)', packaged: ' (Packaged)' };
for (const s of STYLES) {
    const id = `treated_wood_${s}`;
    const tex = T('wooden_decoration', id);
    withSlab(id, { model: 'cube_all', tex, loot: 'self', mine: ['axe'], pt: `Tábuas de Madeira Tratada${STYLE_PT[s]}`,
        en: `Treated Wood Planks${STYLE_EN[s]}`, ie: id }, `Laje de Madeira Tratada${STYLE_PT[s]}`, `Treated Wood Slab${STYLE_EN[s]}`,
        `slab_treated_wood_${s}`);
    block(`${id}_stairs`, { model: 'stairs', of: id, tex, loot: 'self', mine: ['axe'], pt: `Escadas de Madeira Tratada${STYLE_PT[s]}`,
        en: `Treated Wood Stairs${STYLE_EN[s]}`, ie: `stairs_treated_wood_${s}` });
}
block('treated_fence', { model: 'fence', tex: T('wooden_decoration', 'treated_wood_horizontal'), loot: 'self', mine: ['axe'],
    pt: 'Cerca de Madeira Tratada', en: 'Treated Wood Fence', ie: 'treated_fence' });

// coque e tijolos
withSlab('coke_block', { model: 'cube_all', tex: T('stone_decoration', 'coke'), loot: 'self', mine: ['pickaxe'],
    pt: 'Bloco de Coque', en: 'Block of Coal Coke', ie: 'coke' }, 'Laje de Bloco de Coque', 'Coal Coke Slab', 'slab_coke');
withSlab('coke_brick', { model: 'cube_all', tex: T('stone_decoration', 'cokebrick'), loot: 'self', mine: ['pickaxe'],
    pt: 'Tijolo de Coqueria', en: 'Coke Brick', ie: 'cokebrick' }, 'Laje de Tijolo de Coqueria', 'Coke Brick Slab', 'slab_cokebrick');
withSlab('blast_brick', { model: 'cube_all', tex: T('stone_decoration', 'blastbrick'), loot: 'self', mine: ['pickaxe'],
    pt: 'Tijolo Refratário', en: 'Blast Brick', ie: 'blastbrick' }, 'Laje de Tijolo Refratário', 'Blast Brick Slab', 'slab_blastbrick');
withSlab('reinforced_blast_brick', { model: 'cube_all', tex: T('stone_decoration', 'blastbrick_reinforced'), loot: 'self', mine: ['pickaxe'],
    pt: 'Tijolo Refratário Reforçado', en: 'Reinforced Blast Brick', ie: 'blastbrick_reinforced' },
    'Laje de Tijolo Refratário Reforçado', 'Reinforced Blast Brick Slab', 'slab_blastbrick_reinforced');
withSlab('kiln_brick', { model: 'cube_all', tex: T('stone_decoration', 'alloybrick'), loot: 'self', mine: ['pickaxe'],
    pt: 'Tijolo de Forno de Liga', en: 'Kiln Brick', ie: 'alloybrick' }, 'Laje de Tijolo de Forno de Liga', 'Kiln Brick Slab', 'slab_alloybrick');

// fatia 7bd: placas ({@code IEBlocks.SignHolder}). As de parede caem como a de pé e têm o nome dela (no Java, como o
// {@code dropsLike} do IE): aqui ficam sem saque, sem nome e sem item; as etiquetas vêm das do IE.
for (const [w, pt, en] of [['treated_wood', 'Madeira Tratada', 'Treated Wood'], ['steel', 'Aço', 'Steel'], ['aluminum', 'Alumínio', 'Aluminum']]) {
    block(`${w}_sign`, { model: 'sign', wood: w, loot: 'self', pt: `Placa de ${pt}`, en: `${en} Sign`, ie: `${w}_sign` });
    block(`${w}_wall_sign`, { model: 'sign', wood: w, wall: true, noItem: true, ie: `${w}_wall_sign` });
    block(`${w}_hanging_sign`, { model: 'sign', wood: w, hanging: true, loot: 'self', pt: `Placa Pendurada de ${pt}`,
        en: `${en} Hanging Sign`, ie: `${w}_hanging_sign` });
    block(`${w}_wall_hanging_sign`, { model: 'sign', wood: w, hanging: true, wall: true, noItem: true, ie: `${w}_wall_hanging_sign` });
}

// cânhamo
block('hemp', { model: 'hemp', loot: 'hemp', pt: 'Cânhamo Industrial', en: 'Industrial Hemp', ie: 'hemp', noItem: true });
// fatia 7bc: o cânhamo no vaso; o saque do IE é ar (quebrado, não dá nem o vaso nem a semente), e assim fica
block('potted_hemp', { model: 'ie_state', ie: 'potted_hemp', loot: 'code', pt: 'Cânhamo no Vaso', en: 'Potted Hemp', noItem: true });
block('cushion', { model: 'ie_copy', ie: 'cushion', loot: 'self', mine: [], pt: 'Almofada de Salto', en: 'Jump Cushion' });
// fatia 7bh: braços estruturais
block('steel_slope', { model: 'slope', tex: 'metal_decoration/steel_scaffolding', loot: 'self', mine: ['pickaxe'], pt: 'Braço Estrutural de Aço',
    en: 'Steel Structural Arm', ie: 'steel_slope' });
block('aluminum_slope', { model: 'slope', tex: 'metal_decoration/aluminum_scaffolding', loot: 'self', mine: ['pickaxe'],
    pt: 'Braço Estrutural de Alumínio', en: 'Aluminum Structural Arm', ie: 'alu_slope' });
block('blueprint_shelf', { model: 'ie_copy', ie: 'blueprint_shelf', loot: 'self', mine: [], pt: 'Estante de Plantas', en: 'Blueprint Shelf' });
block('gunpowder_barrel', { model: 'ie_copy', ie: 'gunpowder_barrel', loot: 'self', mine: [], pt: 'Barril de Pólvora', en: 'Gunpowder Barrel' });
item('hemp_seeds', { tex: 'seed_hemp', pt: 'Sementes de Cânhamo', en: 'Hemp Seeds', ie: 'seed' });
item('hemp_fiber', { tex: 'material_hemp_fiber', pt: 'Fibra de Cânhamo', en: 'Industrial Hemp Fiber', ie: 'hemp_fiber' });
item('hemp_fabric', { tex: 'material_hemp_fabric', pt: 'Tecido de Cânhamo', en: 'Hemp Fabric', ie: 'hemp_fabric' });

// estruturas de pedra formadas: cada casa é um estado do mesmo bloco, sem item; a casa quebrada devolve o tijolo
const MULTIBLOCKS = {
    coke_oven: { size: [3, 3, 3], brick: 'coke_brick', tex: 'coke_oven', pt: 'Coqueria', en: 'Coke Oven' },
    crude_blast_furnace: { size: [3, 3, 3], brick: 'blast_brick', tex: 'blast_furnace', pt: 'Alto-forno Bruto', en: 'Blast Furnace' },
    // a malha cube_two do IE tem textura própria em cima, embaixo e dos lados
    alloy_kiln: { size: [2, 2, 2], brick: 'kiln_brick', tex: 'alloy_smelter', side: 'alloy_smelter_side', top: 'alloy_smelter_top',
        bottom: 'alloy_smelter_bottom', pt: 'Forno de Liga', en: 'Alloy Kiln' },
};
for (const [id, mb] of Object.entries(MULTIBLOCKS)) {
    block(id, { model: 'multiblock', multiblock: mb, loot: { drop: mb.brick }, mine: ['pickaxe'], pt: mb.pt, en: mb.en, noItem: true });
}
// alto-forno aprimorado (3×4×3, funil em cima): a malha do IE tem rampas e é desenhada pelo renderizador do mestre;
// as casas só têm a partícula. Casa 31 = o funil (x 1, y 3, z 1).
block('improved_blast_furnace', { model: 'drawn', tex: 'multiblocks/blast_furnace_advanced', parts: 36,
    loot: { drop: 'reinforced_blast_brick', special: { 31: 'minecraft:hopper' } }, mine: ['pickaxe'],
    pt: 'Alto-forno Aprimorado', en: 'Improved Blast Furnace', noItem: true });
// britador (crusher do IE, 5×3×3): metal, desenhado pelo renderizador do mestre como o aprimorado. O molde do IE
// (structure/multiblocks/crusher.nbt) em camadas de baixo para cima, linhas de trás (z 0) para a frente (z 2):
// S andaime de aço, L engenharia leve, R engenharia de redstone, F cerca de aço, H funil, ponto = ar.
const CRUSHER_LAYOUT = [['SSSSL', 'SSLSL', 'SSLSL'], ['.FFFL', 'LFLFL', 'RFFFL'], ['.HHH.', '.HHH.', '.HHH.']];
const CRUSHER_BLOCKS = { S: 'steel_scaffolding', L: 'light_engineering', R: 'rs_engineering', F: 'steel_fence', H: 'minecraft:hopper' };
{
    const special = {};
    CRUSHER_LAYOUT.forEach((layer, y) => layer.forEach((row, z) => [...row].forEach((ch, x) => {
        if (ch !== '.' && ch !== 'S') special[(y * 3 + z) * 5 + x] = CRUSHER_BLOCKS[ch].includes(':') ? CRUSHER_BLOCKS[ch] : `${NS}:${CRUSHER_BLOCKS[ch]}`;
    })));
    block('crusher', { model: 'drawn', tex: 'multiblocks/crusher', extraTex: ['multiblocks/multiblock_base', 'multiblocks/multiblock_components'],
        parts: 45, loot: { drop: 'steel_scaffolding', special }, mine: ['pickaxe'], pt: 'Britador', en: 'Crusher', noItem: true });
}
// tanque de chapa (3×5×3) e silo (3×7×3): chapa de ferro oca sobre quatro pernas de cerca de madeira tratada, nos
// cantos de baixo; desenhados pelo mestre. Casa = (y * 3 + z) * 3 + x.
for (const [id, height, pt, en] of [['sheetmetal_tank', 5, 'Tanque de Chapa', 'Sheetmetal Tank'], ['silo', 7, 'Silo', 'Silo']]) {
    const special = {};
    for (const [x, z] of [[0, 0], [2, 0], [0, 2], [2, 2]]) special[z * 3 + x] = `${NS}:treated_fence`;
    block(id, { model: 'drawn', tex: `multiblocks/${id === 'silo' ? 'silo' : 'tank'}`, parts: height * 9,
        loot: { drop: 'sheetmetal_iron', special }, mine: ['pickaxe'], pt, en, noItem: true });
}
// fatia 7d: prensa de metal (3×3×1): andaimes e a engenharia de redstone embaixo, esteiras dos lados do pistão no
// meio, a engenharia pesada em cima. Casa = y * 3 + x; desenhada pelo mestre (malha e pistão).
block('metal_press', { model: 'drawn', tex: 'multiblocks/metal_press', parts: 9,
    loot: { drop: 'steel_scaffolding', special: { 1: `${NS}:rs_engineering`, 3: `${NS}:conveyor_basic`, 4: 'minecraft:piston',
        5: `${NS}:conveyor_basic`, 7: `${NS}:heavy_engineering` } }, mine: ['pickaxe'], pt: 'Prensa de Metal', en: 'Metal Press', noItem: true });
// os moldes (o de cápsula de munição veio com o revólver, na fatia 8f)
for (const [m, pt, en] of [['plate', 'Placa', 'Plate'], ['gear', 'Engrenagem', 'Gear'], ['rod', 'Vareta', 'Rod'], ['wire', 'Fio', 'Wire'],
    ['packing_4', 'Compactar 2×2', 'Packing 2x2'], ['packing_9', 'Compactar 3×3', 'Packing 3x3'], ['unpacking', 'Descompactar', 'Unpacking'],
    ['bullet_casing', 'Cápsula de Munição', 'Bullet Casing']]) {
    item(`mold_${m}`, { tex: `mold_${m}`, pt: `Molde da Prensa de Metal: ${pt}`, en: `Metal Press Mold: ${en}`, ie: `mold_${m}` });
}
// fatia 7e: serraria (5×2×3; o molde do IE tem uma terceira camada só de ar). Casa = (y * 3 + z) * 5 + x: andaimes
// nos cantos e embaixo do meio, engenharia leve atrás, chapa de ferro na frente, a fila de esteiras no meio de cima
// com a engenharia pesada (o descascador) na segunda casa, a engenharia de redstone na frente à esquerda.
{
    const special = {};
    for (const i of [1, 2, 3, 16, 17, 18]) special[i] = `${NS}:light_engineering`;
    for (const i of [8, 21]) special[i] = `${NS}:heavy_engineering`;
    for (const i of [11, 12, 13, 26]) special[i] = `${NS}:sheetmetal_iron`;
    for (const i of [20, 22, 23, 24]) special[i] = `${NS}:conveyor_basic`;
    special[25] = `${NS}:rs_engineering`;
    block('sawmill', { model: 'drawn', tex: 'multiblocks/sawmill', extraTex: ['multiblocks/multiblock_base', 'multiblocks/multiblock_components'],
        parts: 30, loot: { drop: 'steel_scaffolding', special }, mine: ['pickaxe'], pt: 'Serraria', en: 'Sawmill', noItem: true });
}
item('sawblade', { tex: 'sawblade', pt: 'Lâmina de Serra', en: 'Sawblade', ie: 'sawblade' });
// fatia 7f: para-raios (3×3×3). Casa = (y * 3 + z) * 3 + x: andaimes nos cantos de baixo e capacitores de alta tensão
// entre eles; cercas tratadas nos cantos do meio e engenharia leve entre elas; bobinas de cobre em cima; a coluna do
// meio é de bobinas de alta tensão.
{
    const special = {};
    for (const i of [1, 3, 5, 7]) special[i] = `${NS}:capacitor_hv`;
    for (const i of [4, 13, 22]) special[i] = `${NS}:coil_hv`;
    for (const i of [9, 11, 15, 17]) special[i] = `${NS}:treated_fence`;
    for (const i of [10, 12, 14, 16]) special[i] = `${NS}:light_engineering`;
    for (const i of [18, 19, 20, 21, 23, 24, 25, 26]) special[i] = `${NS}:coil_lv`;
    block('lightning_rod', { model: 'drawn', tex: 'multiblocks/lightningrod', parts: 27, loot: { drop: 'steel_scaffolding', special },
        mine: ['pickaxe'], pt: 'Para-raios', en: 'Lightning Rod', noItem: true });
}
// fatia 7g: prancheta automática (3×2×3). Casa = (y * 3 + z) * 3 + x: andaimes embaixo, engenharia pesada atrás à
// direita, engenharia leve à esquerda nas duas camadas, engenharia de redstone na frente embaixo; em cima, as esteiras
// que levam da esquerda de trás até a direita do meio e as lajes de madeira tratada na frente.
{
    const special = {};
    for (const i of [2, 11]) special[i] = `${NS}:heavy_engineering`;
    for (const i of [3, 6, 12, 15]) special[i] = `${NS}:light_engineering`;
    special[7] = `${NS}:rs_engineering`;
    for (const i of [9, 10, 13, 14]) special[i] = `${NS}:conveyor_basic`;
    for (const i of [16, 17]) special[i] = `${NS}:treated_wood_horizontal_slab`;
    block('automated_workbench', { model: 'drawn', tex: 'multiblocks/autoworkbench', extraTex: ['multiblocks/autoworkbench_blueprint', 'multiblocks/assembler'],
        parts: 18, loot: { drop: 'steel_scaffolding', special }, mine: ['pickaxe'], pt: 'Prancheta Automática do Engenheiro',
        en: "Automated Engineer's Workbench", noItem: true });
}
// a esteira quebrada devolve a tampa junto ({@code ConveyorCoverLootFunction})
const COVER_LOOT = { copy: [`${NS}:conveyor_cover`] };
// fatia 7c: esteiras. O IE gera o modelo em código (ModelConveyor.getBaseConveyor); aqui ele vira elementos: a
// esteira de 2 px com a correia em cima, os quatro cantos e as paredes de 1 px; a rampa é a mesma esteira girada 45°.
for (const [id, def] of Object.entries({
    conveyor_basic: { belt: 'conveyor/conveyor', pt: 'Esteira', en: 'Conveyor Belt' },
    conveyor_redstone: { belt: 'conveyor/conveyor', off: 'conveyor/off', pt: 'Esteira Controlada por Redstone',
        en: 'Redstone Controlled Conveyor Belt', panel: true },
    conveyor_dropper: { belt: 'conveyor/dropper', pt: 'Esteira Soltadora', en: 'Dropping Conveyor Belt' },
})) block(id, { model: 'conveyor', ...def, loot: COVER_LOOT, mine: ['pickaxe'], ie: id });
// fatia 7aw: a vertical (a esteira comum de pé na face da frente, com o pedaço deitado embaixo quando outra entra pelo
// lado) e a divisora (sem paredes, com a cunha de 1 px que o IE recorta da split_wall)
block('conveyor_vertical', { model: 'conveyor_vertical', belt: 'conveyor/vertical', loot: COVER_LOOT, mine: ['pickaxe'], pt: 'Esteira Vertical',
    en: 'Vertical Conveyor Belt', ie: 'conveyor_vertical' });
block('conveyor_splitter', { model: 'conveyor_splitter', belt: 'conveyor/split', loot: COVER_LOOT, mine: ['pickaxe'], pt: 'Esteira de Divisão',
    en: 'Splitting Conveyor Belt', ie: 'conveyor_splitter' });
// fatia 7ax: a extratora, a esteira comum com o braço que puxa do inventário ao lado
block('conveyor_extract', { model: 'conveyor_extract', belt: 'conveyor/conveyor', loot: COVER_LOOT, mine: ['pickaxe'], pt: 'Esteira Extratora',
    en: 'Extracting Conveyor Belt', ie: 'conveyor_extract' });
// pré-aquecedor: três blocos de altura; a malha do IE só tem faces retas e vira modelo de bloco, a hélice gira à parte
block('blast_furnace_preheater', { model: 'obj_tall', obj: 'metal_device/blastfurnace_preheater', tex: 'metal_device/blast_furnace_preheater',
    loot: 'self', mine: ['pickaxe'], pt: 'Pré-aquecedor de Alto-forno', en: 'Blast Furnace Preheater', ie: 'blastfurnace_preheater' });
// malhas desenhadas pelos renderizadores
const RENDERED_OBJ = { 'slope.obj.ie': 'slope', 'balloon.obj.ie': 'balloon', 'metal_device/teslacoil': 'large_tesla_coil', 'metal_device/charging_station': 'charging_station', 'razor_wire.obj.ie': 'razor_wire', 'metal_device/floodlight.obj.ie': 'floodlight', 'metal_device/e_lantern': 'electric_lantern', 'connector/siren.obj.ie': 'siren', 'blastfurnace_advanced': 'blastfurnace_advanced', 'metal_device/blastfurnace_fan': 'blastfurnace_fan',
    'wooden_device/workbench.obj.ie': 'workbench', 'wooden_device/circuit_table': 'circuit_table', 'wooden_device/watermill': 'watermill', 'wooden_device/windmill.obj.ie': 'windmill',
    'metal_multiblock/crusher': 'crusher', 'metal_multiblock/crusher_drum_left': 'crusher_drum_left',
    'metal_multiblock/crusher_drum_right': 'crusher_drum_right', 'metal_multiblock/tank': 'tank', 'metal_multiblock/silo': 'silo',
    'metal_multiblock/metal_press': 'metal_press', 'metal_multiblock/metal_press_piston': 'metal_press_piston',
    'metal_multiblock/sawmill': 'sawmill', 'metal_multiblock/sawmill_animated': 'sawmill_blade',
    'metal_multiblock/lightningrod': 'lightningrod', 'metal_multiblock/auto_workbench': 'auto_workbench',
    'metal_multiblock/auto_workbench_animated.obj.ie': 'auto_workbench_animated',
    'metal_multiblock/squeezer': 'squeezer', 'metal_multiblock/squeezer_piston': 'squeezer_piston',
    'metal_multiblock/fermenter': 'fermenter', 'metal_multiblock/refinery': 'refinery',
    'metal_multiblock/diesel_generator': 'diesel_generator', 'metal_multiblock/diesel_generator_fan': 'diesel_generator_fan',
    'metal_multiblock/mixer': 'mixer', 'metal_multiblock/mixer_agitator': 'mixer_agitator',
    'metal_multiblock/bottling_machine.obj.ie': 'bottling_machine', 'metal_multiblock/bottling_machine_animated.obj.ie': 'bottling_machine_animated',
    'metal_multiblock/arc_furnace': 'arc_furnace', 'metal_multiblock/arc_furnace_electrodes.obj.ie': 'arc_furnace_electrodes',
    'metal_multiblock/assembler': 'assembler', 'metal_device/core_drill_center': 'core_drill_center', 'coresample': 'coresample',
    'metal_multiblock/chunk_loader.obj.ie': 'resonanz_observer', 'metal_multiblock/radio_tower': 'radio_tower', 'metal_multiblock/excavator': 'excavator', 'metal_multiblock/bucket_wheel.obj.ie': 'bucket_wheel', 'metal_multiblock/shelf.obj.ie': 'shelf',
    'metal_device/cloche.obj.ie': 'garden_cloche', 'metal_device/gun_turret.obj.ie': 'turret_gun',
    'metal_device/chem_turret.obj.ie': 'turret_chem' };

// fatia 4: componentes mecânicos, blocos de engenharia e vidro isolante
item('component_iron', { tex: 'material_component_iron', pt: 'Componente Mecânico de Ferro', en: 'Iron Mechanical Component', ie: 'component_iron' });
item('component_steel', { tex: 'material_component_steel', pt: 'Componente Mecânico de Aço', en: 'Steel Mechanical Component', ie: 'component_steel' });
block('light_engineering', { model: 'cube_all', tex: T('metal_decoration', 'light_engineering'), loot: 'self', mine: ['pickaxe'],
    pt: 'Bloco de Engenharia Leve', en: 'Light Engineering Block', ie: 'light_engineering' });
block('heavy_engineering', { model: 'cube_all', tex: T('metal_decoration', 'heavy_engineering'), loot: 'self', mine: ['pickaxe'],
    pt: 'Bloco de Engenharia Pesada', en: 'Heavy Engineering Block', ie: 'heavy_engineering' });
block('rs_engineering', { model: 'cube_all', tex: T('metal_decoration', 'redstone_engineering'), loot: 'self', mine: ['pickaxe'],
    pt: 'Bloco de Engenharia de Redstone', en: 'Redstone Engineering Block', ie: 'rs_engineering' });
block('basic_engineering', { model: 'cube_all', tex: T('wooden_decoration', 'basic_engineering'), loot: 'self', mine: ['axe'],
    pt: 'Bloco de Engenharia Básica', en: 'Basic Engineering Block', ie: 'basic_engineering' });
withSlab('insulating_glass', { model: 'cube_all', glass: true, tex: T('stone_decoration', 'insulating_glass'), loot: 'self', mine: ['pickaxe'],
    pt: 'Vidro Isolante', en: 'Insulating Glass', ie: 'insulating_glass' }, 'Laje de Vidro Isolante', 'Insulating Glass Slab', 'slab_insulating_glass');

// fatia 4b: bancada do engenheiro, prancheta com as plantas e os componentes eletrônicos
block('engineers_crafting_table', { model: 'obj_facing', obj: 'wooden_device/craftingtable', loot: 'self', mine: ['axe'],
    mtl: { craftingtable: 'wooden_device/craftingtable', workbench: 'wooden_device/workbench' }, ieItem: 'craftingtable',
    pt: 'Bancada de Trabalho do Engenheiro', en: "Engineer's Crafting Table", ie: 'craftingtable' });
block('engineers_workbench', { model: 'desk', obj: 'wooden_device/workbench', ext: '.obj.ie', tex: 'wooden_device/workbench',
    loot: 'self', mine: ['axe'], ieItem: 'workbench', pt: 'Prancheta do Engenheiro', en: "Engineer's Workbench", ie: 'workbench' });
item('engineers_blueprint', { tex: 'blueprint', pt: 'Planta do Engenheiro', en: "Engineer's Blueprint", ie: 'blueprint' });
item('electron_tube', { tex: 'material_electron_tube', pt: 'Tubo de Vácuo', en: 'Vacuum Tube', ie: 'electron_tube' });
// fatia 7k: o salitre sai do arenito no britador e é o catalisador do biodiesel na refinaria
item('dust_saltpeter', { tex: 'material_dust_saltpeter', pt: 'Pó de Salitre', en: 'Saltpeter Dust', ie: 'dust_saltpeter' });
item('circuit_board', { tex: 'material_circuit_board', pt: 'Placa de Circuito', en: 'Circuit Backplane', ie: 'circuit_board' });
item('component_electronic', { tex: 'material_component_electronic', pt: 'Componente Eletrônico', en: 'Electronic Component', ie: 'component_electronic' });
item('component_electronic_adv', { tex: 'material_component_electronic_adv', pt: 'Componente Eletrônico Avançado',
    en: 'Advanced Electronic Component', ie: 'component_electronic_adv' });
// fatia 5a: fios — conectores e relés (de BT, MT e AT), o conector estrutural e os rolos
for (const [id, obj, tex, pt, en, ie, extra] of [
    ['connector_lv', 'connector/connector_lv', 'connector/connector_lv', 'Conector de Fio BT', 'LV Wire Connector', 'connector_lv'],
    ['relay_lv', 'connector/connector_lv', 'connector/relay_lv', 'Relé de Fio BT', 'LV Wire Relay', 'connector_lv_relay'],
    ['connector_mv', 'connector/connector_mv', 'connector/connector_mv', 'Conector de Fio MT', 'MV Wire Connector', 'connector_mv'],
    ['relay_mv', 'connector/connector_mv', 'connector/relay_mv', 'Relé de Fio MT', 'MV Wire Relay', 'connector_mv_relay'],
    ['connector_hv', 'connector/connector_hv', 'connector/connector_hv', 'Conector de Fio AT', 'HV Wire Connector', 'connector_hv'],
    ['relay_hv', 'connector/relay_hv', 'connector/relay_hv', 'Relé de Fio AT', 'HV Wire Relay', 'connector_hv_relay', { glass: true }],
    ['connector_structural', 'connector/connector_structural', 'connector/connector_structural', 'Conector de Cabo Estrutural',
        'Structural Cable Connector', 'connector_structural', { ext: '.obj.ie' }],
]) {
    block(id, { model: 'obj_directional', obj, tex, loot: 'self', mine: ['pickaxe'], ieItem: ie, pt, en, ie, ...extra });
}
for (const [id, tex, pt, en] of [
    ['wire_coil_copper', 'wirecoil_copper', 'Rolo de Fio BT', 'LV Wire Coil'],
    ['wire_coil_copper_insulated', 'wirecoil_copper_ins', 'Rolo de Fio BT Isolado', 'Insulated LV Wire Coil'],
    ['wire_coil_electrum', 'wirecoil_electrum', 'Rolo de Fio MT', 'MV Wire Coil'],
    ['wire_coil_electrum_insulated', 'wirecoil_electrum_ins', 'Rolo de Fio MT Isolado', 'Insulated MV Wire Coil'],
    ['wire_coil_steel', 'wirecoil_steel', 'Rolo de Fio AT', 'HV Wire Coil'],
    ['wire_coil_rope', 'wirecoil_structure_rope', 'Rolo de Corda de Cânhamo', 'Hemp Rope Coil'],
    ['wire_coil_structural_steel', 'wirecoil_structure_steel', 'Rolo de Cabo de Aço', 'Steel Cable Coil'],
    // fatia 7v
    ['wire_coil_redstone', 'wirecoil_redstone', 'Rolo de Fio de Redstone', 'Redstone Wire Coil'],
]) {
    item(id, { tex, pt, en, ie: tex });
}
// fatia 7v: fios de redstone — o conector (entrada ou saída; a faixa tem a cor do canal) e a sonda, que lê o comparador
block('connector_redstone', { model: 'rs_connector', obj: 'connector/connector_redstone', tex: 'connector/connector_redstone', loot: 'self',
    mine: ['pickaxe'], ieItem: 'connector_redstone', pt: 'Conector de Fio de Redstone', en: 'Redstone Wire Connector', ie: 'connector_redstone' });
block('connector_probe', { model: 'rs_connector', obj: 'connector/connector_probe', tex: 'connector/connector_probe', loot: 'self',
    mine: ['pickaxe'], ieItem: 'connector_probe', pt: 'Conector-Sonda de Redstone', en: 'Redstone Probe Connector', ie: 'connector_probe' });
// fatia 7af: isolador de passagem ({@code FeedthroughBlock}) — o conector, o bloco do meio e o outro conector, desenhados pelo
// block entity; o que cai sai do código (o bloco do meio ou o conector), por isso o saque fica vazio
block('feedthrough', { model: 'feedthrough', tex: 'connector/connector_lv', loot: 'code', mine: ['pickaxe'], pt: 'Isolador de Passagem',
    en: 'Feedthrough Insulator', ie: 'feedthrough', noItem: true });
block('redstone_state_cell', { model: 'rs_connector', obj: 'connector/redstone_state_cell', ext: '.obj', tex: 'connector/redstone_state_cell',
    loot: 'self', mine: ['pickaxe'], ieItem: 'redstone_state_cell', pt: 'Célula de Estado de Redstone', en: 'Redstone State Cell', ie: 'redstone_state_cell' });
block('redstone_timer', { model: 'rs_connector', obj: 'connector/redstone_timer', tex: 'connector/redstone_timer',
    base: 'wooden_decoration/treated_wood_packaged', unslope: true, loot: 'self', mine: ['pickaxe'], ieItem: 'redstone_timer', pt: 'Temporizador de Redstone',
    en: 'Redstone Timer', ie: 'redstone_timer' });
block('redstone_switchboard', { model: 'rs_connector', obj: 'connector/switchboard', ext: '.obj', tex: 'connector/redstone_switchboard',
    loot: 'self', mine: ['pickaxe'], ieItem: 'redstone_switchboard', pt: 'Quadro de Interruptores de Redstone', en: 'Redstone Switchboard',
    ie: 'redstone_switchboard' });
// fatia 7y: o conector de interface (os 16 canais de uma vez), a unidade lógica e a bancada de circuitos
block('connector_bundled', { model: 'rs_connector', obj: 'connector/connector_bundled', ext: '.obj', tex: 'connector/connector_bundled',
    loot: 'self', mine: ['pickaxe'], ieItem: 'connector_bundled', pt: 'Conector de Interface de Redstone', en: 'Redstone Interface Connector',
    ie: 'connector_bundled' });
block('logic_unit', { model: 'logic_unit', obj: 'wooden_device/logic_unit', tex: 'wooden_device/logic_unit',
    loot: { copy: [`${NS}:circuit_instructions`] }, mine: ['axe'], ieItem: 'logic_unit', pt: 'Unidade Lógica', en: 'Logic Unit', ie: 'logic_unit' });
block('circuit_table', { model: 'desk', obj: 'wooden_device/circuit_table', ext: '.obj', group: 'desk', tex: 'wooden_device/circuit_table',
    loot: 'self', mine: ['axe'], ieItem: 'circuit_table', pt: 'Bancada de Circuitos do Engenheiro', en: "Engineer's Circuit Workbench",
    ie: 'circuit_table' });
item('logic_circuit', { tex: 'logic_circuit', pt: 'Circuito Lógico', en: 'Logic Circuit', ie: 'logic_circuit' });
// fatia 7z: a interface de máquina, presa na porta de redstone das máquinas de várias peças
block('machine_interface', { model: 'ie_copy', loot: 'self', mine: ['axe'], pt: 'Interface de Máquina', en: 'Machine Interface', ie: 'machine_interface' });
// fatia 5b: blocos de bobina (vão na receita dos transformadores) e os transformadores de fio. O nome leva "de Fios"
// para não se confundir com os transformadores do Industrial Core.
for (const [v, pt, en] of [['lv', 'Bloco de Bobina de Cobre', 'Copper Coil Block'], ['mv', 'Bloco de Bobina de Eletro', 'Electrum Coil Block'],
    ['hv', 'Bloco de Bobina de Alta Tensão', 'High-Voltage Coil Block']]) {
    block(`coil_${v}`, { model: 'cube_bottom_top', top: T('metal_decoration', `coil_${v}_top`), side: T('metal_decoration', `coil_${v}_side`),
        loot: 'self', mine: ['pickaxe'], pt, en, ie: `coil_${v}` });
}
block('transformer', { model: 'transformer', obj: 'connector/transformer_mv_left', tex: 'connector/transformer', loot: 'self',
    mine: ['pickaxe'], pt: 'Transformador de Fios MT', en: 'MV Wire Transformer', ie: 'transformer' });
// fatia 7bk: o balão (desenhado pelo renderizador, com os panos tingidos)
block('balloon', { model: 'balloon', tex: 'connector/balloon', loot: 'self', mine: [], pt: 'Balão', en: 'Balloon', ie: 'balloon' });
// fatia 7bj: o transformador de corrente, que mede a energia que passa entre os dois fios
block('current_transformer', { model: 'current_transformer', obj: 'connector/e_meter', tex: 'connector/energy_meter', loot: 'self',
    mine: ['pickaxe'], pt: 'Transformador de Corrente', en: 'Current Transformer', ie: 'current_transformer' });
// fatia 7bi: o transformador de MT posto contra um poste (sem item: cai como transformador)
block('post_transformer', { model: 'post_transformer', obj: 'connector/transformer_post', tex: 'connector/transformer_post', mine: ['pickaxe'],
    noItem: true, pt: 'Transformador de Fios MT', en: 'MV Wire Transformer', ie: 'post_transformer' });
block('transformer_hv', { model: 'transformer', obj: 'connector/transformer_hv_left', tex: 'connector/transformer_hv', loot: 'self',
    mine: ['pickaxe'], pt: 'Transformador de Fios AT', en: 'HV Wire Transformer', ie: 'transformer_hv' });
// fatia 6a: capacitores (a receita do IE pede ácido de redstone, que vem do misturador)
for (const [v, pt, en] of [['lv', 'Capacitor BT', 'LV Capacitor'], ['mv', 'Capacitor MT', 'MV Capacitor'], ['hv', 'Capacitor AT', 'HV Capacitor']]) {
    block(`capacitor_${v}`, { model: 'capacitor', base: `metal_device/capacitor_${v}`, mine: ['pickaxe'], pt, en, ie: `capacitor_${v}` });
}
// fatia 7bg: o acumulador criativo, saída em todas as faces (o item também)
block('capacitor_creative', { model: 'capacitor', base: 'metal_device/capacitor_creative', allOut: true, mine: ['pickaxe'], pt: 'Capacitor Criativo',
    en: 'Creative Capacitor', ie: 'capacitor_creative' });
// fatia 7i: espremedora (3×3×3). Casa = (y * 3 + z) * 3 + x: andaimes embaixo com dois canos no meio, engenharia
// leve na frente à esquerda (duas camadas); quatro barris de madeira no meio; engenharia de redstone na frente à
// direita; cercas de aço e o pistão em cima.
{
    const special = {};
    for (const i of [4, 5]) special[i] = `${NS}:fluid_pipe`;
    for (const i of [6, 15]) special[i] = `${NS}:light_engineering`;
    for (const i of [9, 10, 12, 13]) special[i] = `${NS}:wooden_barrel`;
    special[17] = `${NS}:rs_engineering`;
    for (const i of [18, 19, 21]) special[i] = `${NS}:steel_fence`;
    special[22] = 'minecraft:piston';
    block('squeezer', { model: 'drawn', tex: 'multiblocks/squeezer', extraTex: ['multiblocks/multiblock_base', 'multiblocks/multiblock_components'],
        parts: 27, loot: { drop: 'steel_scaffolding', special }, mine: ['pickaxe'], pt: 'Espremedora', en: 'Squeezer', noItem: true });
}
// fatia 7j: fermentador de etanol (3×3×3; o id "fermenter" já é o do IC2), o mesmo corpo da espremedora com
// caldeirões no lugar dos barris e chapas de ferro no lugar das cercas e do pistão.
{
    const special = {};
    for (const i of [4, 5]) special[i] = `${NS}:fluid_pipe`;
    for (const i of [6, 15]) special[i] = `${NS}:light_engineering`;
    for (const i of [9, 10, 12, 13]) special[i] = 'minecraft:cauldron';
    special[17] = `${NS}:rs_engineering`;
    for (const i of [18, 19, 21, 22]) special[i] = `${NS}:sheetmetal_iron`;
    block('ethanol_fermenter', { model: 'drawn', tex: 'multiblocks/fermenter', extraTex: ['multiblocks/multiblock_base', 'multiblocks/multiblock_components'],
        parts: 27, loot: { drop: 'steel_scaffolding', special }, mine: ['pickaxe'], pt: 'Fermentador de Etanol', en: 'Ethanol Fermenter', noItem: true });
}
// fatia 7k: refinaria (5×3×3). Casa = (y * 3 + z) * 5 + x: andaimes embaixo com a fileira de canos no meio, a
// engenharia leve atrás e a pesada na frente, no meio; as duas torres de chapa de ferro dos lados; a engenharia de
// redstone na frente à direita.
{
    const special = {};
    for (const i of [2, 17]) special[i] = `${NS}:light_engineering`;
    for (const i of [5, 6, 7, 8, 9]) special[i] = `${NS}:fluid_pipe`;
    for (const i of [12, 27]) special[i] = `${NS}:heavy_engineering`;
    for (const i of [15, 16, 18, 19, 20, 21, 23, 24, 30, 31, 33, 34, 35, 36, 38, 39]) special[i] = `${NS}:sheetmetal_iron`;
    special[29] = `${NS}:rs_engineering`;
    block('refinery', { model: 'drawn', tex: 'multiblocks/refinery', extraTex: ['multiblocks/multiblock_base', 'multiblocks/multiblock_components'],
        parts: 45, loot: { drop: 'steel_scaffolding', special }, mine: ['pickaxe'], pt: 'Refinaria', en: 'Refinery', noItem: true });
}
// fatia 7l: gerador a diesel (3×3×5). Casa = (y * 5 + z) * 3 + x: o radiador na frente (z 0), três canos no meio de
// baixo e dois nas pontas de trás, a engenharia pesada no corpo, a de redstone à direita no meio, e os três blocos
// geradores atrás com mais um embaixo.
{
    const special = {};
    for (const i of [0, 1, 2, 15, 16, 17, 30, 31, 32]) special[i] = `${NS}:radiator_block`;
    for (const i of [4, 7, 10, 12, 14]) special[i] = `${NS}:fluid_pipe`;
    for (const i of [13, 27, 28, 29]) special[i] = `${NS}:generator_block`;
    for (const i of [18, 19, 20, 21, 22, 24, 25, 26, 34, 36, 37, 38, 40]) special[i] = `${NS}:heavy_engineering`;
    special[23] = `${NS}:rs_engineering`;
    block('diesel_generator', { model: 'drawn', tex: 'multiblocks/diesel_generator', parts: 45, loot: { drop: 'steel_scaffolding', special },
        mine: ['pickaxe'], pt: 'Gerador a Diesel', en: 'Diesel Generator', noItem: true });
}
// fatia 7m: misturador (3×3×3). Casa = (y * 3 + z) * 3 + x: andaimes embaixo com três canos, a engenharia leve da
// fonte de energia à esquerda, a cuba de chapa de ferro 2×2 no meio, a engenharia de redstone na frente à direita e a
// cerca e a engenharia leve do motor em cima.
{
    const special = {};
    for (const i of [3, 4, 7]) special[i] = `${NS}:fluid_pipe`;
    for (const i of [6, 12, 15, 22]) special[i] = `${NS}:light_engineering`;
    for (const i of [10, 11, 13, 14]) special[i] = `${NS}:sheetmetal_iron`;
    special[17] = `${NS}:rs_engineering`;
    special[21] = `${NS}:steel_fence`;
    block('mixer', { model: 'drawn', tex: 'multiblocks/mixer', extraTex: ['multiblocks/multiblock_base', 'multiblocks/multiblock_components'],
        parts: 27, loot: { drop: 'steel_scaffolding', special }, mine: ['pickaxe'], pt: 'Misturador', en: 'Mixer', noItem: true });
}
// fatia 7m: o concreto em que o concreto líquido endurece (bloco e laje, com as texturas sorteadas do IE)
block('concrete', { model: 'ie_copy', loot: 'self', mine: ['pickaxe'], pt: 'Concreto', en: 'Concrete', ie: 'concrete' });
block('concrete_slab', { model: 'ie_copy', loot: 'slab', mine: ['pickaxe'], pt: 'Laje de Concreto', en: 'Concrete Slab', ie: 'slab_concrete' });
// fatia 7ay: a decoração de pedra que faltava (StoneDecoration do IE): escória, clínquer, concreto de cânhamo, o resto
// do concreto e as lâminas; lajes, escadas e muros como o IE registra (registerSlab/Stairs/Wall). Os estados e modelos
// são os do IE, copiados. O concreto de secagem rápida (malha .obj torta) só nasce do lança-químicos: vem com ele.
for (const [id, pt, en] of [
    ['slag_brick', 'Tijolos de Escória', 'Slag Bricks'],
    ['clinker_brick', 'Tijolos de Clínquer', 'Clinker Bricks'],
    ['clinker_brick_sill', 'Peitoril de Tijolos de Clínquer', 'Clinker Brick Sill'],
    ['clinker_brick_quoin', 'Cunhal de Tijolos de Clínquer', 'Clinker Brick Quoin'],
    ['slag_gravel', 'Cascalho de Escória', 'Slag Gravel'],
    ['grit_sand', 'Areia Grossa', 'Grit Sand'],
    ['hempcrete', 'Concreto de Cânhamo', 'Hempcrete'],
    ['hempcrete_brick', 'Tijolos de Concreto de Cânhamo', 'Hempcrete Brick'],
    ['hempcrete_brick_cracked', 'Tijolos de Concreto de Cânhamo Rachados', 'Cracked Hempcrete Brick'],
    ['hempcrete_chiseled', 'Concreto de Cânhamo Talhado', 'Chiseled Hempcrete'],
    ['hempcrete_pillar', 'Pilar de Concreto de Cânhamo', 'Hempcrete Pillar'],
    ['concrete_brick', 'Tijolos de Concreto', 'Concrete Brick'],
    ['concrete_brick_cracked', 'Tijolos de Concreto Rachados', 'Cracked Concrete Brick'],
    ['concrete_chiseled', 'Concreto Talhado', 'Chiseled Concrete'],
    ['concrete_pillar', 'Pilar de Concreto', 'Concrete Pillar'],
    ['concrete_tile', 'Ladrilho de Concreto', 'Concrete Tile'],
    ['concrete_leaded', 'Concreto com Chumbo', 'Leaded Concrete'],
    ['concrete_reinforced', 'Concreto Armado', 'Reinforced Concrete'],
    ['concrete_reinforced_tile', 'Ladrilho de Concreto Armado', 'Reinforced Concrete Tile'],
    ['slag_glass', 'Vidro de Escória', 'Slag Glass'],
    ['concrete_sheet', 'Chapa de Concreto', 'Concrete Sheet'],
    ['concrete_quarter', 'Painel de Concreto', 'Concrete Panel'],
    ['concrete_three_quarter', 'Pedaço de Concreto', 'Concrete Chunk'],
]) block(id, { model: 'ie_copy', loot: 'self', mine: [id === 'slag_gravel' || id === 'grit_sand' ? 'shovel' : 'pickaxe'], pt, en, ie: id });
const STONE_FAMILY = {
    slag_brick: ['Tijolos de Escória', 'Slag Brick'], clinker_brick: ['Tijolos de Clínquer', 'Clinker Brick'],
    hempcrete: ['Concreto de Cânhamo', 'Hempcrete'], hempcrete_brick: ['Tijolos de Concreto de Cânhamo', 'Hempcrete Brick'],
    concrete: ['Concreto', 'Concrete'], concrete_brick: ['Tijolos de Concreto', 'Concrete Brick'], concrete_tile: ['Ladrilho de Concreto', 'Concrete Tile'],
    concrete_leaded: ['Concreto com Chumbo', 'Leaded Concrete'], concrete_reinforced: ['Concreto Armado', 'Reinforced Concrete'],
    concrete_reinforced_tile: ['Ladrilho de Concreto Armado', 'Reinforced Concrete Tile'],
};
for (const id of ['slag_brick', 'clinker_brick', 'hempcrete', 'hempcrete_brick', 'concrete_brick', 'concrete_tile', 'concrete_leaded',
    'concrete_reinforced', 'concrete_reinforced_tile']) {
    const [pt, en] = STONE_FAMILY[id];
    block(`${id}_slab`, { model: 'ie_copy', loot: 'slab', mine: ['pickaxe'], pt: `Laje de ${pt}`, en: `${en} Slab`, ie: `slab_${id}` });
}
for (const id of ['slag_brick', 'clinker_brick', 'hempcrete', 'hempcrete_brick', 'concrete', 'concrete_brick', 'concrete_tile', 'concrete_leaded']) {
    const [pt, en] = STONE_FAMILY[id];
    block(`${id}_stairs`, { model: 'ie_copy', loot: 'self', mine: ['pickaxe'], pt: `Escadas de ${pt}`, en: `${en} Stairs`, ie: `stairs_${id}` });
    block(`${id}_wall`, { model: 'ie_copy', loot: 'self', mine: ['pickaxe'], pt: `Muro de ${pt}`, en: `${en} Wall`, ie: `wall_${id}` });
}
// fatia 7h: barris (cima e baixo configuráveis com o martelo; o fluido vai junto no item)
block('wooden_barrel', { model: 'barrel', base: 'wooden_device/barrel', mine: ['axe'], pt: 'Barril de Madeira', en: 'Wooden Barrel', ie: 'wooden_barrel' });
block('fluid_pipe', { model: 'pipe', mine: ['pickaxe'], loot: 'self', pt: 'Cano de Fluido', en: 'Fluid Pipe', ie: 'fluid_pipe' });
block('metal_barrel', { model: 'barrel', base: 'metal_device/barrel', mine: ['pickaxe'], pt: 'Barril de Metal', en: 'Metal Barrel', ie: 'metal_barrel' });
// fatia 7ab: os caixotes (27 pilhas; lacrados a marteladas, levam o conteúdo no item; o reforçado aguenta explosão)
block('crate', { model: 'cube_all', tex: T('wooden_device', 'crate'), loot: 'crate', mine: ['axe'], pt: 'Caixote de Madeira', en: 'Wooden Storage Crate', ie: 'crate' });
// fatia 8n: a caixa de ferramentas posta (o item é o {@code toolbox}); quebrada, volta o item com o conteúdo, o nome e os
// encantamentos ({@code tile_drop}); a explosão que a desfaz some com o que tinha dentro, como no IE (não há {@code drop_inv})
block('toolbox_block', { model: 'obj_facing', obj: 'toolbox', mtl: { toolbox: 'metal_decoration/toolbox' }, unslope: true, loose: true, noItem: true, mine: ['pickaxe'],
    loot: { copy: ['minecraft:custom_name', `${NS}:tool_contents`, 'minecraft:enchantments'], as: 'toolbox' },
    pt: 'Caixa de Ferramentas do Engenheiro', en: "Engineer's Toolbox", ie: 'toolbox_block' });
// fatia 8o: a torreta de balas, dois blocos de altura; a base é bloco, o canhão e o ferrolho giram no renderizador.
// Quebrada, volta com a configuração (o {@code TURRET_DATA} do IE); as balas da base saem pelo próprio bloco
block('turret_chem', { model: 'turret', obj: 'metal_device/chem_turret', tex: 'metal_device/chem_turret', loot: { copy: [`${NS}:turret_data`] },
    mine: ['pickaxe'], pt: 'Torreta Lança-Químicos', en: 'Chemthrower Turret', ie: 'turret_chem' });
block('turret_gun', { model: 'turret', obj: 'metal_device/gun_turret', tex: 'metal_device/gun_turret', loot: { copy: [`${NS}:turret_data`] },
    mine: ['pickaxe'], pt: 'Torreta de Balas', en: 'Gun Turret', ie: 'turret_gun' });
block('reinforced_crate', { model: 'cube_all', tex: T('wooden_device', 'reinforced_crate'), loot: 'crate', mine: ['axe'], pt: 'Caixote Reforçado',
    en: 'Reinforced Storage Crate', ie: 'reinforced_crate' });
// fatia 7ah: mesa giratória (gira o bloco da frente com redstone pelos lados; o martelo a vira e troca o giro de cada lado)
block('turntable', { model: 'ie_copy', loot: 'self', mine: ['axe'], pt: 'Mesa Giratória', en: 'Turntable', ie: 'turntable' });
// fatia 7ai: o roteador de itens leva os filtros no item ({@code IBlockEntityDrop})
block('sorter', { model: 'ie_copy', loot: { copy: [`${NS}:sorter_filter`] }, mine: ['axe'], pt: 'Roteador de Itens', en: 'Item Router', ie: 'sorter' });
// fatia 7aj: o roteador de fluidos, que também leva os filtros no item
// fatia 7ak: o loteador de itens (seis frentes, como o pistão)
// calhas de chapa: de metal e coloridas, a mesma malha com a textura da chapa
for (const m of ['iron', 'steel', 'aluminum', 'copper']) {
    block(`chute_${m}`, { model: 'chute', tex: `metal/sheetmetal_${m}`, loot: 'self', mine: ['pickaxe'],
        pt: `Calha de Chapa de ${METAL_PT[m]}`, en: `${METAL_EN[m]} Sheetmetal Chute`, ie: `chute_${m}` });
}
for (const c of COLORS) {
    block(`chute_${c}`, { model: 'chute', tex: `metal/sheetmetal_${c}`, loot: 'self', mine: ['pickaxe'],
        pt: `Calha de Chapa ${COLOR_PT[c]}`, en: `${COLOR_EN[c]} Sheetmetal Chute`, ie: `chute_colored_${c}` });
}
block('item_hatch', { model: 'ie_copy', loot: 'self', mine: ['pickaxe'], pt: 'Escotilha de Itens', en: 'Item Hatch', ie: 'hatch' });
block('item_batcher', { model: 'ie_copy', loot: 'self', mine: ['axe'], pt: 'Loteador de Itens', en: 'Item Batcher', ie: 'item_batcher' });
block('charging_station', { model: 'obj_glass', obj: 'metal_device/charging_station', tex: 'metal_device/charging_station', loot: 'self', mine: ['pickaxe'], pt: 'Estação de Carga', en: 'Charging Station', ie: 'charging_station' });
block('electromagnet', { model: 'ie_copy', loot: 'self', mine: ['pickaxe'], pt: 'Eletroímã', en: 'Electromagnet', ie: 'electromagnet' });
block('siren', { model: 'siren', loot: 'self', mine: ['pickaxe'], pt: 'Sirene de Alerta', en: 'Warning Siren', ie: 'siren' });
block('electric_lantern', { model: 'electric_lantern', loot: 'self', mine: ['pickaxe'], pt: 'Lanterna Elétrica', en: 'Powered Lantern', ie: 'electric_lantern' });
block('floodlight', { model: 'floodlight', loot: 'self', mine: ['pickaxe'], pt: 'Holofote', en: 'Floodlight', ie: 'floodlight' });
block('razor_wire', { model: 'razor_wire', loot: 'self', pt: 'Arame Farpado', en: 'Razor Wire', ie: 'razor_wire' });
// fatia 7av: a bobina de Tesla do IE (o id tesla_coil já é a do IC2)
block('large_tesla_coil', { model: 'large_tesla_coil', loot: 'self', mine: ['pickaxe'], pt: 'Bobina de Tesla Grande', en: 'Large Tesla Coil', ie: 'tesla_coil' });
block('fake_light', { model: 'fake_light', pt: 'Luz Falsa', en: 'Fake Light', noItem: true });
block('strip_curtain', { model: 'curtain', loot: { copy: ['minecraft:dyed_color'] }, pt: 'Cortina de Tiras', en: 'Strip Curtain', ie: 'strip_curtain' });
block('pipe_valve', { model: 'ie_copy', loot: 'self', mine: ['pickaxe'], pt: 'Válvula de Cano', en: 'Pipe Valve', ie: 'pipe_valve' });
block('fluid_sorter', { model: 'ie_copy', loot: { copy: [`${NS}:fluid_sorter_filter`] }, mine: ['axe'], pt: 'Roteador de Fluidos', en: 'Fluid Router', ie: 'fluid_sorter' });
// fatia 7ag: carrinhos de mina com caixote e barril ({@code IEMinecartItem}); a entidade guarda o conteúdo no item
item('minecart_wooden_crate', { tex: 'minecart_woodencrate', pt: 'Carrinho com Caixote de Madeira', en: 'Minecart with Wooden Storage Crate', ie: 'minecart_woodencrate' });
item('minecart_reinforced_crate', { tex: 'minecart_reinforcedcrate', pt: 'Carrinho com Caixote Reforçado', en: 'Minecart with Reinforced Storage Crate',
    ie: 'minecart_reinforcedcrate' });
item('minecart_wooden_barrel', { tex: 'minecart_woodenbarrel', pt: 'Carrinho com Barril de Madeira', en: 'Minecart with Wooden Barrel', ie: 'minecart_woodenbarrel' });
item('minecart_metal_barrel', { tex: 'minecart_metalbarrel', pt: 'Carrinho com Barril de Metal', en: 'Minecart with Metal Barrel', ie: 'minecart_metalbarrel' });
// fatia 7ae: estante de caixotes (4×4×2, molde shelf.nbt; casa = (y * 2 + z) * 4 + x): cercas de aço nas quatro pernas,
// passarelas de aço nos três andares (o resto). Desenhada pelo mestre, com cada caixote na textura dele.
block('shelf', { model: 'drawn', tex: 'multiblocks/shelf', extraTex: ['multiblocks/shelf_crate', 'multiblocks/shelf_crate_reinforced'], parts: 32,
    loot: { drop: 'steel_catwalk', special: { 0: `${NS}:steel_fence`, 3: `${NS}:steel_fence`, 4: `${NS}:steel_fence`, 7: `${NS}:steel_fence` } },
    mine: ['pickaxe'], pt: 'Estante de Caixotes', en: 'Crate Storage Shelf', noItem: true });
// fatia 7n: a bomba de fluido do IE (dois blocos de altura, faces de baixo configuráveis), que ganha outro nome porque
// fluid_pump e Bomba de Fluido são do Following Machines; e a saída de fluido (seis faces)
block('pressure_pump', { model: 'fluid_pump', mine: ['pickaxe'], loot: 'self', pt: 'Bomba de Pressão', en: 'Pressure Pump', ie: 'fluid_pump' });
block('fluid_placer', { model: 'fluid_placer', mine: ['pickaxe'], loot: 'self', pt: 'Saída de Fluido', en: 'Fluid Outlet', ie: 'fluid_placer' });
// fatia 7o: envasadora (3×3×2). Casa = (y * 2 + z) * 3 + x: chapas de ferro atrás à esquerda nas duas camadas,
// engenharia leve atrás à direita nas duas, a de redstone na frente do meio embaixo, a bomba de pressão atrás no meio
// (qualquer das duas casas dela dá a bomba inteira) e as três esteiras na frente.
{
    const special = {};
    for (const i of [0, 6]) special[i] = `${NS}:sheetmetal_iron`;
    for (const i of [2, 8]) special[i] = `${NS}:light_engineering`;
    special[4] = `${NS}:rs_engineering`;
    // as duas casas da bomba dão a bomba inteira: a outra metade some sozinha ao desmontar
    special[7] = `${NS}:pressure_pump`;
    special[13] = `${NS}:pressure_pump`;
    for (const i of [9, 10, 11]) special[i] = `${NS}:conveyor_basic`;
    block('bottling_machine', { model: 'drawn', tex: 'multiblocks/bottling_machine', extraTex: ['multiblocks/multiblock_base', 'multiblocks/multiblock_components'],
        parts: 18, loot: { drop: 'steel_scaffolding', special }, mine: ['pickaxe'], pt: 'Envasadora', en: 'Bottling Machine', noItem: true });
}
// o que a envasadora faz: a cadeia do grafite (o pó vem da espremedora; o lingote o IE só deixa moer), o duroplástico
// e o couro sintético
item('dust_hop_graphite', { tex: 'material_dust_hop_graphite', pt: 'Pó de Grafite Pirolítico', en: 'HOP Graphite Dust', ie: 'dust_hop_graphite' });
item('ingot_hop_graphite', { tex: 'material_ingot_hop_graphite', pt: 'Lingote de Grafite Pirolítico', en: 'HOP Graphite Ingot', ie: 'ingot_hop_graphite' });
item('plate_hop_graphite', { tex: 'material_plate_hop_graphite', pt: 'Placa de Grafite Pirolítico', en: 'HOP Graphite Plate', ie: 'plate_hop_graphite' });
item('graphite_electrode', { tex: 'graphite_electrode', pt: 'Eletrodo de Grafite', en: 'Graphite Electrode', ie: 'graphite_electrode' });
item('plate_duroplast', { tex: 'material_plate_duroplast', pt: 'Chapa de Duroplástico', en: 'Duroplast Sheet', ie: 'plate_duroplast' });
item('ersatz_leather', { tex: 'material_ersatz_leather', pt: 'Couro Sintético', en: 'Ersatz Leather', ie: 'ersatz_leather' });
block('duroplast', { model: 'ie_copy', loot: 'self', mine: ['pickaxe'], pt: 'Bloco de Duroplástico', en: 'Duroplast Block', ie: 'duroplast' });
// fatia 7p: forno a arco (5×5×5, molde arcfurnace.nbt). Casa = (y * 5 + z) * 5 + x; o que não está aqui é tijolo de
// alto-forno reforçado (a cuba)
{
    const special = {};
    for (const i of [0, 1, 3, 4, 5, 9, 50, 54]) special[i] = `${NS}:sheetmetal_steel`;
    for (const i of [10, 14, 35, 39, 60, 64]) special[i] = `${NS}:steel_block`;
    for (const i of [2, 25, 29, 30, 34]) special[i] = `${NS}:heavy_engineering`;
    special[45] = `${NS}:rs_engineering`;
    for (const i of [26, 27, 28, 51, 52, 53, 77, 102, 107, 112]) special[i] = `${NS}:light_engineering`;
    for (const i of [6, 7, 8, 11, 12, 13, 15, 16, 17, 18, 19, 21, 23, 24]) special[i] = `${NS}:sheetmetal_steel_slab`;
    for (const i of [20, 76, 78, 101, 103]) special[i] = `${NS}:steel_scaffolding`;
    special[22] = 'minecraft:cauldron';
    block('arc_furnace', { model: 'drawn', tex: 'multiblocks/arc_furnace', parts: 125, loot: { drop: 'reinforced_blast_brick', special },
        mine: ['pickaxe'], pt: 'Forno a Arco', en: 'Arc Furnace', noItem: true });
}
// fatia 7q: montadora (3×3×3, molde assembler.nbt). Casa = (y * 3 + z) * 3 + x: andaimes embaixo na frente e atrás com
// a engenharia leve entre as duas de redstone no meio; no meio, as esteiras na frente e atrás da engenharia leve; em
// cima, lajes nos cantos e nas beiradas. O resto é chapa de ferro.
{
    const special = {};
    for (const i of [0, 1, 2, 6, 7, 8]) special[i] = `${NS}:steel_scaffolding`;
    for (const i of [3, 5]) special[i] = `${NS}:rs_engineering`;
    for (const i of [4, 13]) special[i] = `${NS}:light_engineering`;
    for (const i of [10, 16]) special[i] = `${NS}:conveyor_basic`;
    for (const i of [18, 20, 21, 23, 24, 26]) special[i] = `${NS}:sheetmetal_iron_slab`;
    block('assembler', { model: 'drawn', tex: 'multiblocks/assembler', parts: 27, loot: { drop: 'sheetmetal_iron', special },
        mine: ['pickaxe'], pt: 'Montadora', en: 'Assembler', noItem: true });
}
// fatia 7u: redoma de cultivo (o cloche do IE; aqui garden_cloche), a lâmpada que a receita dela pede e o fertilizante
// industrial (fertilizer é o do Industrial Core). Três andares desenhados pela block entity; o item leva a malha.
item('light_bulb', { tex: 'material_light_bulb', pt: 'Lâmpada Incandescente', en: 'Incandescent Light Bulb', ie: 'light_bulb' });
item('industrial_fertilizer', { tex: 'fertilizer', pt: 'Fertilizante Industrial', en: 'Industrial Fertilizer', ie: 'fertilizer' });
block('garden_cloche', { model: 'cloche', loot: 'self', mine: ['pickaxe'], pt: 'Redoma de Cultivo', en: 'Garden Cloche', ie: 'cloche' });

// fatia 7t: observador ressonante (o chunk_loader do IE; aqui resonanz_observer, que chunk_loader é do IC2): 3×5×3,
// molde chunk_loader.nbt; casa = (y * 3 + z) * 3 + x; o resto é andaime de aço. Desenhado pelo mestre.
{
    const special = {};
    for (let i = 0; i < 9; i++) special[i] = `${NS}:concrete`;
    for (const i of [9, 11, 15, 17]) special[i] = `${NS}:steel_fence`;
    for (const i of [10, 12, 14]) special[i] = `${NS}:light_engineering`;
    for (const i of [13, 22]) special[i] = `${NS}:resonanz_engineering`;
    special[16] = `${NS}:rs_engineering`;
    for (const i of [28, 30, 32, 34, 40]) special[i] = `${NS}:steel_window`;
    special[31] = 'minecraft:calibrated_sculk_sensor';
    block('resonanz_observer', { model: 'drawn', tex: 'multiblocks/chunk_loader', parts: 45, loot: { drop: 'steel_scaffolding', special },
        mine: ['pickaxe'], pt: 'Observador Ressonante', en: 'Resonanz Observer', noItem: true });
}
// fatia 7aa: torre de rádio (5×19×6, molde radio_tower.nbt; casa = (y * 6 + z) * 5 + x). Camadas de baixo para cima,
// linhas de trás (z 0) para a frente (z 5): C concreto, R radiador, M chapa de aço, L engenharia leve, D engenharia de
// redstone, A chapa de alumínio, T laje de alumínio de cima, B laje de baixo, F cerca de alumínio, ponto = ar.
// Desenhada pelo mestre.
const RADIO_TOWER_LAYOUT = (() => {
    const core = ['.....', '.CCC.', '.CCC.', '.CCC.', '.....', '.....'];
    const base = ['.....', '.CCC.', '.CCC.', '.CCC.', '.RMM.', '.LDD.'];
    return [base, base, ...Array(8).fill(core),
        ['.TAT.', 'TAAAT', 'AAAAA', 'TAAAT', '.TAT.', '.....'],
        ['AAAAA', 'A...A', 'A.D.A', 'A...A', 'AAAAA', '.....'],
        ['AAAAA', 'A.D.A', 'ADDDA', 'A.D.A', 'AAAAA', '.....'],
        ['AAAAA', 'A...A', 'A.D.A', 'A...A', 'AAAAA', '.....'],
        ['.BAB.', 'BAAAB', 'AAAAA', 'BAAAB', '.BAB.', '.....'],
        ['.....', '..F..', '.FAF.', '..F..', '.....', '.....'],
        ['.....', '.....', '..A..', '.....', '.....', '.....'],
        ['.....', '.....', '..F..', '.....', '.....', '.....'],
        ['.....', '.....', '..F..', '.....', '.....', '.....']];
})();
{
    const blocks = { R: 'radiator_block', M: 'sheetmetal_steel', L: 'light_engineering', D: 'rs_engineering', A: 'sheetmetal_aluminum',
        T: 'sheetmetal_aluminum_slab', B: 'sheetmetal_aluminum_slab', F: 'aluminum_fence' };
    const special = {};
    RADIO_TOWER_LAYOUT.forEach((layer, y) => layer.forEach((row, z) => [...row].forEach((ch, x) => {
        if (blocks[ch]) special[(y * 6 + z) * 5 + x] = `${NS}:${blocks[ch]}`;
    })));
    block('radio_tower', { model: 'drawn', tex: 'multiblocks/radio_tower', parts: 570, loot: { drop: 'concrete', special }, mine: ['pickaxe'],
        pt: 'Torre de Rádio', en: 'Radio Tower', noItem: true });
}
// fatia 7s: escavadeira (3×3×6, molde excavator.nbt; casa = (y * 6 + z) * 3 + x; o resto é chapa de aço) e roda de
// caçambas (7×7×1, molde bucket_wheel.nbt; casa = y * 7 + x; o resto é andaime de aço). As duas se desenham pelos mestres.
{
    const special = {};
    for (const i of [0, 2, 3, 5, 6, 8]) special[i] = `${NS}:steel_scaffolding`;
    for (const i of [14, 18, 21, 24, 32, 36, 39, 42, 50]) special[i] = `${NS}:light_engineering`;
    for (const i of [20, 23, 26, 34]) special[i] = `${NS}:heavy_engineering`;
    special[33] = `${NS}:rs_engineering`;
    for (const i of [15, 45, 48]) special[i] = `${NS}:radiator_block`;
    block('excavator', { model: 'drawn', tex: 'multiblocks/excavator', parts: 54, loot: { drop: 'sheetmetal_steel', special },
        mine: ['pickaxe'], pt: 'Escavadeira', en: 'Excavator', noItem: true });
    const wheel = {};
    for (const i of [3, 8, 12, 21, 24, 27, 36, 40, 45]) wheel[i] = `${NS}:steel_block`;
    block('bucket_wheel', { model: 'drawn', tex: 'multiblocks/bucket_wheel', parts: 49, loot: { drop: 'steel_scaffolding', special: wheel },
        mine: ['pickaxe'], pt: 'Roda de Caçambas', en: 'Bucket Wheel', noItem: true });
}
// fatia 7r: veios minerais — as ferramentas de prospecção, a sonda de testemunho e o testemunho (item, e bloco quando
// posto no chão); o testemunho se desenha pelos minérios do veio, num renderizador próprio
item('survey_tools', { tex: 'survey_tools', pt: 'Ferramentas de Prospecção Mineral', en: 'Mineral Survey Tools', ie: 'survey_tools' });
item('coresample', { special: 'coresample', pt: 'Testemunho de Sondagem', en: 'Core Sample', ie: 'coresample' });
block('sample_drill', { model: 'obj_tall', obj: 'metal_device/core_drill', tex: 'metal_device/coresample_drill', loot: 'self', mine: ['pickaxe'],
    pt: 'Sonda de Testemunho', en: 'Core Sample Drill', ie: 'sample_drill' });
block('coresample', { model: 'drawn_facing', tex: 'wooden_decoration/treated_wood_vertical', loot: 'coresample',
    mine: ['pickaxe'], pt: 'Testemunho de Sondagem', en: 'Core Sample', noItem: true });
// fatia 6b: cinética — o dínamo e as duas rodas que o tocam (desenhadas girando pelos renderizadores)
item('waterwheel_segment', { tex: 'material_waterwheel_segment', pt: "Segmento de Roda d'Água", en: 'Waterwheel Segment', ie: 'waterwheel_segment' });
item('windmill_blade', { tex: 'material_windmill_blade', pt: 'Pá de Moinho de Vento', en: 'Windmill Blade', ie: 'windmill_blade' });
item('windmill_sail', { tex: 'material_windmill_sail', pt: 'Vela de Moinho de Vento', en: 'Windmill Sail', ie: 'windmill_sail' });
block('dynamo', { model: 'dynamo', loot: 'self', mine: ['pickaxe'], pt: 'Dínamo Cinético', en: 'Kinetic Dynamo', ie: 'dynamo' });
block('watermill', { model: 'mill', obj: 'wooden_device/watermill', base: 'wooden_device/watermill', fit: 6, loot: 'self', mine: ['axe'],
    pt: "Roda d'Água", en: 'Water Wheel', ie: 'watermill' });
block('windmill', { model: 'mill', obj: 'wooden_device/windmill', ext: '.obj.ie', base: 'wooden_device/windmill', fit: 13, mine: ['axe'],
    pt: 'Moinho de Vento', en: 'Windmill', ie: 'windmill' });
// fatia 6c: o gerador termoelétrico e o aquecedor externo (que esquenta a fornalha)
block('thermoelectric_generator', { model: 'cube_bottom_top', top: T('metal_device', 'thermoelectric_gen_top'),
    side: T('metal_device', 'thermoelectric_gen_side'), bottom: T('metal_device', 'thermoelectric_gen_bottom'), loot: 'self', mine: ['pickaxe'],
    pt: 'Gerador Termoelétrico', en: 'Thermoelectric Generator', ie: 'thermoelectric_generator' });
block('furnace_heater', { model: 'heater', loot: 'self', mine: ['pickaxe'], pt: 'Aquecedor Externo', en: 'External Heater', ie: 'furnace_heater' });

// fatia 4b: decoração de metal. O que no IE já é JSON comum vai copiado (ieCopyModels); a lanterna e a luminária
// de gaiola saem das malhas.
const deco = (id, ie, pt, en, extra = {}) => block(id, { model: 'ie_copy', ie, loot: 'self', mine: ['pickaxe'], pt, en, ...extra });
deco('generator_block', 'generator', 'Bloco Gerador', 'Generator Block');
deco('radiator_block', 'radiator', 'Bloco Radiador', 'Radiator Block');
deco('resonanz_engineering', 'resonanz_engineering', 'Bloco de Engenharia Ressonante', 'Resonanz Engineering Block');
deco('steel_fence', 'steel_fence', 'Cerca de Aço', 'Steel Fence');
deco('steel_fence_gate', 'steel_fence_gate', 'Portão de Aço', 'Steel Fence Gate');
deco('aluminum_fence', 'alu_fence', 'Cerca de Alumínio', 'Aluminum Fence');
deco('aluminum_fence_gate', 'alu_fence_gate', 'Portão de Alumínio', 'Aluminum Fence Gate');
deco('metal_ladder', 'metal_ladder_none', 'Escada de Metal', 'Metal Ladder');
deco('metal_ladder_steel', 'metal_ladder_steel', 'Escada de Metal com Andaime de Aço', 'Steel Scaffold Covered Ladder');
deco('metal_ladder_aluminum', 'metal_ladder_alu', 'Escada de Metal com Andaime de Alumínio', 'Aluminum Scaffold Covered Ladder');
for (const [metal, ieMetal, metalPt, metalEn] of [['steel', 'steel', 'Aço', 'Steel'], ['aluminum', 'alu', 'Alumínio', 'Aluminum']]) {
    for (const [suffix, ieType, typePt, typeEn] of [['', 'standard', '', ''], ['_grate', 'grate_top', ' Gradeado', 'Grated '],
        ['_treated', 'wooden_top', ' Tratado', 'Treated ']]) {
        const id = `${metal}_scaffolding${suffix}`, ie = `${ieMetal}_scaffolding_${ieType}`;
        deco(id, ie, `Andaime de ${metalPt}${typePt}`, `${typeEn}${metalEn} Scaffolding`);
        deco(`${id}_slab`, `slab_${ie}`, `Laje de Andaime de ${metalPt}${typePt}`, `${typeEn}${metalEn} Scaffolding Slab`, { loot: 'slab' });
        deco(`${id}_stairs`, `stairs_${ie}`, `Escada de Andaime de ${metalPt}${typePt}`, `${typeEn}${metalEn} Scaffolding Stairs`);
    }
}
deco('steel_window', 'steel_window', 'Janela com Moldura de Aço', 'Steel Framed Window');
deco('aluminum_window', 'alu_window', 'Janela com Moldura de Alumínio', 'Aluminum Framed Window');
deco('reinforced_window', 'reinforced_window', 'Janela de Vidro Blindado', 'Panzerglass Window');
deco('steel_door', 'steel_door', 'Porta de Aço', 'Steel Door', { loot: 'door' });
deco('steel_trapdoor', 'steel_trapdoor', 'Alçapão de Aço', 'Steel Trapdoor');
// fatia 7az: o resto da madeira tratada (WoodenDecoration do IE), JSON comum copiado. As duas portas e os dois
// alçapões do IE têm o mesmo nome em inglês; aqui o emoldurado diz que é.
const woodDeco = (id, ie, pt, en, extra = {}) => block(id, { model: 'ie_copy', ie, loot: 'self', mine: ['axe'], pt, en, ...extra });
woodDeco('treated_fence_gate', 'treated_fence_gate', 'Portão de Madeira Tratada', 'Treated Wood Fence Gate');
woodDeco('treated_scaffold', 'treated_scaffold', 'Andaime de Madeira Tratada', 'Treated Wood Scaffolding');
woodDeco('treated_window', 'treated_window', 'Janela de Madeira Tratada', 'Treated Wood Window');
woodDeco('treated_door', 'treated_door', 'Porta de Madeira Tratada', 'Treated Wood Door', { loot: 'door' });
woodDeco('treated_door_framed', 'treated_door_framed', 'Porta Emoldurada de Madeira Tratada', 'Framed Treated Wood Door', { loot: 'door' });
woodDeco('treated_trapdoor', 'treated_trapdoor', 'Alçapão de Madeira Tratada', 'Treated Wood Trapdoor');
woodDeco('treated_trapdoor_framed', 'treated_trapdoor_framed', 'Alçapão Emoldurado de Madeira Tratada', 'Framed Treated Wood Trapdoor');
woodDeco('fiberboard', 'fiberboard', 'Aglomerado', 'Fiberboard');
woodDeco('sawdust', 'sawdust', 'Piso de Serragem', 'Sawdust Flooring', { loot: 'layers', mine: ['shovel'] });
// fatia 7ba: suportes de parede ({@code WallmountBlock}): as quatro malhas do IE viram modelos, giradas como os estados do IE
for (const [id, ie, tex, mine, pt, en] of [
    ['treated_wallmount', 'treated_wallmount', 'wooden_device/wallmount', 'axe', 'Suporte de Parede de Madeira', 'Wooden Wallmount'],
    ['steel_wallmount', 'steel_wallmount', 'metal_decoration/steel_wallmount', 'pickaxe', 'Suporte de Parede de Aço', 'Steel Wallmount'],
    ['aluminum_wallmount', 'alu_wallmount', 'metal_decoration/aluminum_wallmount', 'pickaxe', 'Suporte de Parede de Alumínio', 'Aluminum Wallmount']]) {
    block(id, { model: 'wallmount', ie, ieItem: ie, tex, loot: 'self', mine: [mine], pt, en });
}
// fatia 7bb: postes ({@code PostBlock}), de quatro blocos, com os braços que o martelo põe
for (const [id, ie, tex, mine, pt, en] of [
    ['treated_post', 'treated_post', 'wooden_decoration/post', 'axe', 'Poste de Madeira', 'Wooden Post'],
    ['steel_post', 'steel_post', 'metal_decoration/steel_post', 'pickaxe', 'Poste de Aço', 'Steel Post'],
    ['aluminum_post', 'alu_post', 'metal_decoration/aluminum_post', 'pickaxe', 'Poste de Alumínio', 'Aluminum Post']]) {
    block(id, { model: 'post', ie, tex, loot: 'post', mine: [mine], pt, en });
}
// fatia 7ad: passarelas e escadas de passarela (CatwalkBlock e CatwalkStairsBlock do IE). Estado e modelos de bloco vão
// copiados; o item da passarela, que no IE junta a base e uma grade por um carregador do NeoForge, vira um modelo só.
for (const [id, ie, pt, en, mine] of [['steel', 'steel', 'de Aço', 'Steel', 'pickaxe'], ['aluminum', 'alu', 'de Alumínio', 'Aluminum', 'pickaxe'],
    ['treated', 'treated', 'de Madeira Tratada', 'Treated Wood', 'axe']]) {
    block(`${id}_catwalk`, { model: 'catwalk', ie: `${ie}_catwalk`, loot: 'self', mine: [mine], pt: `Passarela ${pt}`, en: `${en} Catwalk` });
    block(`${id}_catwalk_stairs`, { model: 'catwalk', ie: `${ie}_catwalk_stairs`, loot: 'self', mine: [mine],
        pt: `Escada de Passarela ${pt}`, en: `${en} Catwalk Stairs` });
}
const WARNING_SIGNS = {
    attention: ['Atenção', 'General Warning'], magnet: ['Campo Magnético', 'Magnetic Field'], cold: ['Baixa Temperatura', 'Low Temperature'],
    electric: ['Risco de Choque', 'Shock Hazard'], hot: ['Superfície Quente', 'Hot Surface'], fire: ['Inflamável', 'Flammable'],
    falling: ['Queda de Objetos', 'Falling Objects'], sound: ['Ruído', 'Sound Warning'], ear_defenders: ['Proteção Auricular', 'Hearing Protection'],
    cat: ['Orelhas de Gato', 'Cat Ears'], villager: ['Aldeão', 'Villager'], turret: ['Torreta', 'Turret'], creeper: ['Creeper', 'Creeper'],
    shrieker: ['Emissor de Sculk', 'Sculk Shrieker'], warden: ['Sentinela', 'Warden'],
    arrow_up: ['Seta para Cima', 'Arrow Up'], arrow_down: ['Seta para Baixo', 'Arrow Down'],
    arrow_left: ['Seta para a Esquerda', 'Arrow Left'], arrow_right: ['Seta para a Direita', 'Arrow Right'],
    arrow_double_up: ['Seta Dupla para Cima', 'Double Arrow Up'], arrow_double_down: ['Seta Dupla para Baixo', 'Double Arrow Down'],
    arrow_double_left: ['Seta Dupla para a Esquerda', 'Double Arrow Left'], arrow_double_right: ['Seta Dupla para a Direita', 'Double Arrow Right'],
};
for (const [icon, [pt, en]] of Object.entries(WARNING_SIGNS)) deco(`warning_sign_${icon}`, `warning_sign_${icon}`, `Placa de Aviso: ${pt}`, `Warning Sign - ${en}`);
block('lantern', { model: 'lantern', loot: 'self', mine: ['pickaxe'], pt: 'Lanterna', en: 'Lantern', ie: 'lantern' });
block('cagelamp', { model: 'cagelamp', loot: 'self', mine: ['pickaxe'], pt: 'Luminária de Gaiola', en: 'Cage Lamp', ie: 'cagelamp' });
item('screwdriver', { tex: 'tool_screwdriver', pt: 'Chave de Fenda do Engenheiro', en: "Engineer's Screwdriver", ie: 'screwdriver' });
// fatia 8a: ferramentas de aço ({@code IETools} com {@code Lib.MATERIAL_Steel})
const STEEL_TOOLS = [['pickaxe', 'Picareta de Aço', 'Steel Pickaxe', 'pickaxes'], ['shovel', 'Pá de Aço', 'Steel Shovel', 'shovels'],
    ['axe', 'Machado de Aço', 'Steel Axe', 'axes'], ['hoe', 'Enxada de Aço', 'Steel Hoe', 'hoes'], ['sword', 'Espada de Aço', 'Steel Sword', 'swords']];
for (const [kind, pt, en] of STEEL_TOOLS) item(`${kind}_steel`, { tex: `tool_${kind}_steel`, handheld: true, pt, en, ie: `${kind}_steel` });
// fatia 8b: a armadura de aço e o traje de Faraday ({@code IEArmorMaterials})
const ARMOR_PIECES = [['helmet', 'Capacete', 'Helmet'], ['chestplate', 'Peitoral', 'Chestplate'], ['leggings', 'Calças', 'Leggings'],
    ['boots', 'Botas', 'Boots']];
for (const [piece, pt, en] of ARMOR_PIECES) {
    item(`armor_steel_${piece}`, { tex: `armor_steel_${piece}`, pt: `${pt} de Aço`, en: `Steel ${en}`, ie: `armor_steel_${piece}` });
    item(`armor_faraday_${piece}`, { tex: `armor_faraday_${piece}`, pt: `${pt} de Faraday`, en: `Faraday ${en}`, ie: `armor_faraday_${piece}` });
}
// fatia 8c: a furadeira de mineração ({@code drill} no IE; no Nexus esse id é a perfuradora do Industrial Core). Ela é a
// malha do IE desenhada por um modelo de item próprio; a ponta de aço usa a textura do corpo, a de ferro a variante
item('wooden_grip', { tex: 'material_wooden_grip', pt: 'Cabo de Madeira', en: 'Wooden Grip', ie: 'wooden_grip' });
item('mining_drill', { itemModel: 'mining_drill', display: 'drill', textures: ['drill_diesel', 'drill_iron'],
    pt: 'Furadeira de Mineração', en: 'Mining Drill', ie: 'drill' });
item('drillhead_steel', { tex: 'drillhead_steel', pt: 'Ponta de Furadeira de Aço', en: 'Steel Drill Head', ie: 'drillhead_steel' });
item('drillhead_iron', { tex: 'drillhead_iron', pt: 'Ponta de Furadeira de Ferro', en: 'Iron Drill Head', ie: 'drillhead_iron' });
// fatia 8d: as melhorias da furadeira (o Java registra a partir do enum)
for (const [kind, pt, en] of [['waterproof', 'Tanque de Ar Pressurizado', 'Pressurized Air Tank'],
        ['lube', 'Sistema de Lubrificação Avançado', 'Advanced Lubrication System'], ['damage', 'Brocas Adicionais', 'Additional Augers'],
        ['fortune', 'Ácido Amolecedor de Rocha', 'Rock Softening Acid'], ['capacity', 'Tanque Grande', 'Large Tank']]) {
    item(`toolupgrade_drill_${kind}`, { tex: `toolupgrade_drill_${kind}`, pt, en, ie: `toolupgrade_drill_${kind}` });
}
// fatia 8e: a serra circular (malha do IE num modelo de item próprio, com as texturas das três lâminas), a corta-rocha,
// o disco de desbaste e a aljava; a lâmina de serra é a da serraria
item('buzzsaw', { itemModel: 'buzzsaw', display: 'buzzsaw', textures: ['buzzsaw_diesel', 'sawblade_blade', 'rockcutter_blade', 'grindingdisk_blade'],
    pt: 'Serra Circular', en: 'Buzzsaw', ie: 'buzzsaw' });
item('rockcutter', { tex: 'rockcutter', pt: 'Lâmina Corta-Rocha', en: 'Rockcutter Blade', ie: 'rockcutter' });
item('grindingdisk', { tex: 'grindingdisk', pt: 'Disco de Desbaste', en: 'Grinding Disk', ie: 'grindingdisk' });
item('toolupgrade_buzzsaw_spareblades', { tex: 'toolupgrade_buzzsaw_spareblades', pt: 'Aljava de Lâminas', en: 'Blade Quiver',
    ie: 'toolupgrade_buzzsaw_spareblades' });
// fatia 8f: o revólver (malha do IE num modelo de item próprio), as três peças, a cápsula vazia e o cartucho Casull
item('revolver', { itemModel: 'revolver', display: 'revolver', textures: ['revolvers/revolver'], pt: 'Revólver', en: 'Revolver', ie: 'revolver' });
item('gunpart_barrel', { tex: 'material_gunpart_barrel', pt: 'Cano de Revólver', en: 'Revolver Barrel', ie: 'gunpart_barrel' });
item('gunpart_drum', { tex: 'material_gunpart_drum', pt: 'Tambor de Revólver', en: 'Revolver Drum', ie: 'gunpart_drum' });
item('gunpart_hammer', { tex: 'material_gunpart_hammer', pt: 'Cão de Revólver', en: 'Revolver Hammer', ie: 'gunpart_hammer' });
item('empty_casing', { tex: 'bullet_empty_casing', pt: 'Cápsula Vazia', en: 'Empty Casing', ie: 'empty_casing' });
item('bullet_casull', { tex: 'bullet_casull', pt: 'Cartucho Casull', en: 'Casull Cartridge', ie: 'bullet_casull' });
// fatia 8g: o resto da munição, o estojo, o carregador rápido e as melhorias do revólver. O frasco e o sinalizador
// pintam a segunda camada (a cor da poção; a do sinalizador, em {@code minecraft:dyed_color})
for (const [id, tex, pt, en] of [['bullet_armor_piercing', 'bullet_armor_piercing', 'Cartucho Perfurante', 'Armor-Piercing Cartridge'],
        ['bullet_buckshot', 'bullet_buckshot', 'Cartucho de Chumbinho', 'Buckshot Cartridge'],
        ['bullet_he', 'bullet_he', 'Cartucho Explosivo', 'High-Explosive Cartridge'],
        ['bullet_silver', 'bullet_silver', 'Cartucho de Prata', 'Silver Cartridge'],
        ['bullet_dragons_breath', 'bullet_dragons_breath', 'Cartucho Sopro de Dragão', "Dragon's Breath Cartridge"],
        ['bullet_firework', 'bullet_firework', 'Cartucho de Fogos', 'Firework Cartridge'],
        ['bullet_homing', 'bullet_homing', 'Cartucho Teleguiado', 'Homing Cartridge'],
        ['bullet_wolfpack', 'bullet_wolfpack', 'Cartucho Matilha', 'Wolfpack Cartridge'],
        ['empty_shell', 'bullet_empty_shell', 'Estojo Vazio', 'Empty Shell'],
        ['speedloader', 'revolver_speedloader', 'Carregador Rápido de Revólver', 'Revolver Speedloader'],
        ['toolupgrade_railgun_scope', 'toolupgrade_railgun_scope', 'Luneta de Precisão', 'Precision Scope'],
        ['toolupgrade_revolver_bayonet', 'toolupgrade_revolver_bayonet', 'Baioneta', 'Bayonet'],
        ['toolupgrade_revolver_electro', 'toolupgrade_revolver_electro', 'Válvulas Amplificadoras de Elétrons', 'Amplifier Electron Tubes'],
        ['toolupgrade_revolver_magazine', 'toolupgrade_revolver_magazine', 'Carregador Estendido', 'Extended Magazine']]) {
    item(id, { tex, pt, en, ie: id });
}
// fatia 8h: o canhão elétrico (malha do IE num modelo de item próprio) e os dissipadores
item('railgun', { itemModel: 'railgun', display: 'railgun', textures: ['railgun'], pt: 'Canhão Elétrico', en: 'Railgun', ie: 'railgun' });
// fatia 8i: o lança-químicos (malha do IE num desenho próprio), o bocal focado e o multitanque
item('chemthrower', { itemModel: 'chemthrower', display: 'chemthrower', textures: ['chemthrower'], pt: 'Lança-Químicos',
    en: 'Chemical Thrower', ie: 'chemthrower' });
item('toolupgrade_chemthrower_focus', { tex: 'toolupgrade_chemthrower_focus', pt: 'Bocal Focado', en: 'Focused Nozzle',
    ie: 'toolupgrade_chemthrower_focus' });
item('toolupgrade_chemthrower_multitank', { tex: 'toolupgrade_chemthrower_multitank', pt: 'Multitanque', en: 'Multitank',
    ie: 'toolupgrade_chemthrower_multitank' });
// fatia 8j: o gancho do engenheiro e as três melhorias dele
item('skyhook', { tex: 'skyhook', pt: 'Gancho do Engenheiro', en: "Engineer's Skyhook", ie: 'skyhook' });
// fatia 8k: o escudo de placas pesadas (malha do IE num modelo de item próprio, que sabe quem apara) e as melhorias dele
item('shield', { itemModel: 'shield', display: 'shield', textures: ['shield'], pt: 'Escudo de Placas Pesadas', en: 'Heavy Plated Shield',
    ie: 'shield' });
item('toolupgrade_shield_flash', { tex: 'toolupgrade_shield_flash', pt: 'Lâmpada de Clarão', en: 'Flashbulb', ie: 'toolupgrade_shield_flash' });
item('toolupgrade_shield_shock', { tex: 'toolupgrade_shield_shock', pt: 'Emissores de Choque', en: 'Shock Emitters',
    ie: 'toolupgrade_shield_shock' });
item('toolupgrade_shield_magnet', { tex: 'toolupgrade_shield_magnet', pt: 'Luva Magnética', en: 'Magnetic Glove',
    ie: 'toolupgrade_shield_magnet' });
// fatia 8l: a mochila acumuladora (malha do IE com as melhorias à mostra) e as melhorias dela
item('powerpack', { itemSpecial: 'powerpack', display: 'powerpack', textures: ['powerpack'], pt: 'Mochila Acumuladora',
    en: 'Accumulator Backpack', ie: 'powerpack' });
item('toolupgrade_powerpack_antenna', { tex: 'toolupgrade_powerpack_antenna', pt: 'Antena de Carga', en: 'Charging Antenna',
    ie: 'toolupgrade_powerpack_antenna' });
item('toolupgrade_powerpack_induction', { tex: 'toolupgrade_powerpack_induction', pt: 'Carregador por Indução', en: 'Induction Charger',
    ie: 'toolupgrade_powerpack_induction' });
item('toolupgrade_powerpack_magnet', { tex: 'toolupgrade_powerpack_magnet', pt: 'Eletroímã Portátil', en: 'Portable Electromagnet',
    ie: 'toolupgrade_powerpack_magnet' });
item('toolupgrade_powerpack_tesla', { tex: 'toolupgrade_powerpack_tesla', pt: 'Bobina de Tesla em Miniatura', en: 'Miniaturized Tesla Coil',
    ie: 'toolupgrade_powerpack_tesla' });
// fatia 8m: o galão, o protetor de ouvido (a primeira camada tingida, e invisível na cabeça: o desenho é a camada do corpo) e
// o planador
item('jerrycan', { tex: 'jerrycan', pt: 'Galão', en: 'Jerrycan', ie: 'jerrycan' });
item('earmuffs', { tex: 'earmuffs', layer1: 'earmuffs_overlay', tint: { type: 'minecraft:dye', default: 0x486C94 }, tintFirst: true,
    modelDisplay: { head: { scale: [0, 0, 0] } }, pt: 'Protetor de Ouvido', en: 'Ear Defenders', ie: 'earmuffs' });
item('glider', { tex: 'glider', pt: 'Planador Dobrável', en: 'Collapsible Glider', ie: 'glider' });
// fatia 8m, 2ª parte: o kit de manutenção, a lâmpada fluorescente e as figuras para estandarte (o nome do jogo em
// pt-BR para o item; o nome da figura vai na dica, como no IE)
item('maintenance_kit', { tex: 'maintenance_kit', pt: 'Kit de Manutenção', en: 'Maintenance Kit', ie: 'maintenance_kit' });
// fatia 8n: a caixa de ferramentas do engenheiro, com a malha do item do IE
item('toolbox', { obj: 'toolbox', textures: ['toolbox'], display: 'toolbox', pt: 'Caixa de Ferramentas do Engenheiro', en: "Engineer's Toolbox",
    ie: 'toolbox' });
item('fluorescent_tube', { itemSpecial: 'fluorescent_tube', display: 'fluorescent_tube', textures: ['fluorescent_tube'], pt: 'Lâmpada Fluorescente',
    en: 'Fluorescent Tube', ie: 'fluorescent_tube' });
// fatia 8r: o lobo autômato (o IE o põe com os ovos; nasce lobo domado, da variante «robot»)
item('robot_wolf', { tex: 'robot_wolf', pt: 'Lobo Autômato', en: 'Automaton Wolf', ie: 'robot_wolf' });
const BANNER_PATTERN_ITEMS = { hammer: ['Martelo', 'Hammer'], wirecutter: ['Cortador', 'Wirecutter'], screwdriver: ['Chave de Fenda', 'Screwdriver'],
    bevels: ['Chapeado', 'Plating'], ornate: ['Moldura Ornamentada', 'Ornate Frame'], treated_wood: ['Painel de Madeira', 'Wooden Paneling'],
    windmill: ['Moinho de Vento', 'Windmill'], warning: ['Placas de Aviso', 'Warning Signs'], wolf: ['Lobo', 'Wolf'] };
for (const name of Object.keys(BANNER_PATTERN_ITEMS)) {
    item(`bannerpattern_${name}`, { tex: `banner_pattern_${name}`, pt: 'Figura para Estandarte', en: 'Banner Pattern', ie: `bannerpattern_${name}` });
}
item('toolupgrade_skyhook_slope', { tex: 'toolupgrade_skyhook_slope', pt: 'Motor de Alto Torque', en: 'High Torque Motor',
    ie: 'toolupgrade_skyhook_slope' });
item('toolupgrade_skyhook_insulation', { tex: 'toolupgrade_skyhook_insulation', pt: 'Empunhadura Isolada', en: 'Insulated Grip',
    ie: 'toolupgrade_skyhook_insulation' });
item('toolupgrade_skyhook_mace', { tex: 'toolupgrade_skyhook_mace', pt: 'Ganchos de Impacto Pesado', en: 'Heavy Impact Hooks',
    ie: 'toolupgrade_skyhook_mace' });
// o concreto de secagem rápida: a bola de triângulos do IE num modelo de malha (ObjBlockModel); não deixa nada
block('concrete_sprayed', { model: 'obj_block', obj: 'sprayed_concrete', tex: 'stone_decoration/concrete_sprayed', loot: 'code',
    mine: ['pickaxe'], pt: 'Concreto de Secagem Rápida', en: 'Quickdry Concrete', ie: 'concrete_sprayed' });
item('toolupgrade_railgun_capacitors', { tex: 'toolupgrade_railgun_capacitors', pt: 'Dissipadores Avançados', en: 'Advanced Heatsinks',
    ie: 'toolupgrade_railgun_capacitors' });
item('bullet_potion', { tex: 'bullet_potion', layer1: 'bullet_potion_layer', tint: { type: 'minecraft:potion', default: -13083194 },
    pt: 'Cartucho de Frasco', en: 'Phial Cartridge', ie: 'bullet_potion' });
item('bullet_flare', { tex: 'bullet_flare', layer1: 'bullet_flare_layer', tint: { type: 'minecraft:dye', default: 0xCC2E06 },
    pt: 'Cartucho Sinalizador', en: 'Flare Cartridge', ie: 'bullet_flare' });
// fatia 5b: disjuntores
block('breaker_switch', { model: 'breaker', objs: { false: 'connector/breaker_switch_off', true: 'connector/breaker_switch_on' },
    tex: 'connector/breaker_switch', loot: 'self', mine: ['pickaxe'], ieItem: 'breaker_switch',
    pt: 'Disjuntor de Alavanca', en: 'Breaker Switch', ie: 'breaker_switch' });
block('redstone_breaker', { model: 'breaker', objs: { false: 'connector/redstone_breaker', true: 'connector/redstone_breaker' },
    tex: 'connector/redstone_breaker', loot: 'self', mine: ['pickaxe'], ieItem: 'redstone_breaker',
    pt: 'Disjuntor de Redstone', en: 'Redstone Breaker', ie: 'redstone_breaker' });

/** Plantas que já têm receitas portadas; as outras (moldes, balas, estandartes, placas) vêm com as suas fatias. */
const BLUEPRINT_CATEGORIES = ['components', 'warning_sign', 'molds', 'bullet', 'specialBullet', 'bannerpatterns', 'automatons'];

// varetas, fios, pós
const STICK_PT = { treated: 'Madeira Tratada', iron: 'Ferro', steel: 'Aço', aluminum: 'Alumínio', netherite: 'Netherite' };
const STICK_EN = { treated: 'Treated', iron: 'Iron', steel: 'Steel', aluminum: 'Aluminum', netherite: 'Netherite' };
// a de netherite é a armação do concreto armado (fatia 7ay)
for (const s of ['treated', 'iron', 'steel', 'aluminum', 'netherite']) {
    item(`stick_${s}`, { tex: `material_stick_${s}`, pt: `Vareta de ${STICK_PT[s]}`, en: `${STICK_EN[s]} Stick`, ie: `stick_${s}` });
}
for (const w of ['copper', 'electrum', 'aluminum', 'steel', 'lead']) {
    item(`wire_${w}`, { tex: `material_wire_${w}`, pt: `Fio de ${METAL_PT[w]}`, en: `${METAL_EN[w]} Wire`, ie: `wire_${w}` });
}
item('dust_coke', { tex: 'material_dust_coke', pt: 'Pó de Coque', en: 'Coke Dust', ie: 'dust_coke' });
item('dust_wood', { tex: 'material_dust_wood', pt: 'Serragem', en: 'Sawdust', ie: 'dust_wood' });

// o que já é do Nexus
Object.assign(MAP, {
    coal_coke: `${NS}:coke`, slag: `${NS}:slag`, dust_sulfur: `${NS}:dust_sulfur`,
    hammer: `${NS}:hammer`, wirecutter: `${NS}:cutter`,
    // o voltímetro do IE é o multímetro do Craft Energy (fatia 7bj: a receita do transformador de corrente pede um)
    voltmeter: `${NS}:multimeter`,
});

const NEW_IDS = new Set([...Object.keys(BLOCKS).filter(id => !BLOCKS[id].noItem), ...Object.keys(ITEMS), 'hemp'].map(id => `${NS}:${id}`));

// ── o que existe ────────────────────────────────────────────────────────────────────────────
const lang = { en: readJson(path.join(A, 'lang/en_us.json')), pt: readJson(path.join(A, 'lang/pt_br.json')) };
// id novo não pode ser de outra parte do Nexus: o gerador escreveria por cima do item dela (aconteceu com a planta
// do BuildCraft). Nome mudado de propósito: apague a chave antiga do arquivo de nomes antes de rodar.
{
    const taken = [];
    for (const [kind, defs] of [['block', BLOCKS], ['item', ITEMS]]) {
        for (const [id, def] of Object.entries(defs)) {
            const own = lang.pt[`${kind}.${NS}.${id}`], other = lang.pt[`${kind === 'block' ? 'item' : 'block'}.${NS}.${id}`];
            if (own !== undefined && own !== def.pt) taken.push(`${id} ("${own}" ≠ "${def.pt}")`);
            // o testemunho é item e, posto, bloco com o mesmo id: os dois são desta parte
            if (other !== undefined && !(BLOCKS[id] && ITEMS[id])) taken.push(`${id} (já é ${kind === 'block' ? 'item' : 'bloco'}: "${other}")`);
        }
    }
    if (taken.length) throw new Error('ids que já existem no Nexus com outro nome: ' + taken.join('; '));
}
const nexusIds = new Set();
for (const key of Object.keys(lang.en)) {
    const m = /^(?:item|block)\.industrialnexus\.([a-z0-9_]+)$/.exec(key);
    if (m) nexusIds.add(`${NS}:${m[1]}`);
}
const vanillaItems = VANILLA && exists(path.join(VANILLA, 'assets/minecraft/items'))
    ? new Set(fs.readdirSync(path.join(VANILLA, 'assets/minecraft/items')).map(f => `minecraft:${f.replace(/\.json$/, '')}`))
    : null;
function itemExists(id) {
    if (id.startsWith('minecraft:')) return vanillaItems ? vanillaItems.has(id) : true;
    return id.startsWith(`${NS}:`) && (nexusIds.has(id) || NEW_IDS.has(id));
}
// itens do jogo que mudaram de nome depois da 1.21.1 do IE (a corrente virou de ferro quando veio a de cobre)
const VANILLA_RENAMED = { 'minecraft:chain': 'minecraft:iron_chain' };
function mapItem(ieId) {
    if (VANILLA_RENAMED[ieId]) ieId = VANILLA_RENAMED[ieId];
    if (ieId.startsWith('minecraft:')) return itemExists(ieId) ? ieId : null;
    const [ns, p] = ieId.split(':');
    if (ns !== 'immersiveengineering') return null;
    const id = MAP[p];
    return id && itemExists(id) ? id : null;
}

// ── etiquetas ───────────────────────────────────────────────────────────────────────────────
// conhecidas por fora: as convenções do Fabric e as do Minecraft
const FABRIC_TAGS = new Set(['c:ingots/iron', 'c:ingots/gold', 'c:ingots/copper', 'c:ingots/netherite', 'c:nuggets/iron', 'c:nuggets/gold',
    'c:nuggets/copper', 'c:raw_materials/iron', 'c:raw_materials/gold', 'c:raw_materials/copper', 'c:rods/wooden', 'c:rods/blaze',
    'c:dusts/redstone', 'c:dusts/glowstone', 'c:gems/diamond', 'c:gems/emerald', 'c:gems/lapis', 'c:gems/quartz', 'c:gems/amethyst',
    'c:glass_blocks', 'c:glass_blocks/colorless', 'c:glass_panes', 'c:glass_panes/colorless', 'c:gunpowders', 'c:leathers', 'c:strings',
    'c:sands', 'c:sands/colorless', 'c:gravels', 'c:cobblestones', 'c:bricks', 'c:bricks/nether', 'c:sandstone/blocks',
    'c:sandstone/red_blocks', 'c:sandstone/uncolored_blocks', 'c:ores/iron', 'c:ores/gold', 'c:ores/copper', 'c:ores/coal',
    'c:ores/diamond', 'c:ores/emerald', 'c:ores/lapis', 'c:ores/quartz', 'c:ores/redstone', 'c:storage_blocks/iron',
    'c:storage_blocks/gold', 'c:storage_blocks/copper', 'c:storage_blocks/coal', 'c:storage_blocks/raw_iron',
    'c:storage_blocks/raw_gold', 'c:storage_blocks/raw_copper', 'c:crops/beetroot', 'c:crops/potato', 'c:crops/wheat', 'c:seeds',
    ...COLORS.map(c => `c:dyes/${c}`), ...COLORS.map(c => `c:dyed/${c}`)]);
// para comparar receitas: o que essas etiquetas de fora têm dentro
const VANILLA_TAG_ITEMS = {
    'c:ingots/iron': ['minecraft:iron_ingot'], 'c:ingots/gold': ['minecraft:gold_ingot'], 'c:ingots/copper': ['minecraft:copper_ingot'],
    'c:nuggets/iron': ['minecraft:iron_nugget'], 'c:nuggets/gold': ['minecraft:gold_nugget'], 'c:nuggets/copper': ['minecraft:copper_nugget'],
    'c:rods/wooden': ['minecraft:stick'], 'c:storage_blocks/iron': ['minecraft:iron_block'], 'c:storage_blocks/copper': ['minecraft:copper_block'],
    'c:raw_materials/iron': ['minecraft:raw_iron'], 'c:raw_materials/gold': ['minecraft:raw_gold'], 'c:raw_materials/copper': ['minecraft:raw_copper'],
    'c:ores/iron': ['minecraft:iron_ore', 'minecraft:deepslate_iron_ore'], 'c:ores/gold': ['minecraft:gold_ore', 'minecraft:deepslate_gold_ore'],
    'c:ores/copper': ['minecraft:copper_ore', 'minecraft:deepslate_copper_ore'],
    // as de convenção do Fabric que as misturas minerais pedem
    'c:ores/coal': ['minecraft:coal_ore', 'minecraft:deepslate_coal_ore'], 'c:ores/redstone': ['minecraft:redstone_ore', 'minecraft:deepslate_redstone_ore'],
    'c:ores/lapis': ['minecraft:lapis_ore', 'minecraft:deepslate_lapis_ore'], 'c:ores/emerald': ['minecraft:emerald_ore', 'minecraft:deepslate_emerald_ore'],
    'c:ores/diamond': ['minecraft:diamond_ore', 'minecraft:deepslate_diamond_ore'], 'c:gems/diamond': ['minecraft:diamond'],
    'c:gems/emerald': ['minecraft:emerald'], 'c:gems/lapis': ['minecraft:lapis_lazuli'],
};

/** Etiquetas já gravadas no Nexus (antes desta parte), por tipo: "item"/"block" → id → valores. */
function readTags(kind) {
    const out = {};
    const base = path.join(RES, 'data');
    for (const ns of fs.readdirSync(base)) {
        const dir = path.join(base, ns, 'tags', kind);
        if (!exists(dir)) continue;
        (function walk(d) {
            for (const f of fs.readdirSync(d)) {
                const p = path.join(d, f);
                if (fs.statSync(p).isDirectory()) walk(p);
                else if (f.endsWith('.json')) {
                    const id = `${ns}:${path.relative(dir, p).replace(/\\/g, '/').replace(/\.json$/, '')}`;
                    out[id] = readJson(p).values.map(v => typeof v === 'string' ? v : v.id);
                }
            }
        })(dir);
    }
    return out;
}
const nexusTags = { item: readTags('item'), block: readTags('block') };

/** Etiquetas do IE convertidas: tipo → id → Set de valores do Nexus. */
const newTags = { item: {}, block: {} };
function mapTagId(t) {
    const [ns, p] = t.split(':');
    if (ns === 'immersiveengineering') return `${NS}:${p}`;
    return t;
}
function ieTagValues(kind, tagId) {
    const [ns, p] = tagId.split(':');
    const file = path.join(IE, 'data', ns, 'tags', kind, `${p}.json`);
    return exists(file) ? readJson(file).values : null;
}
function convertTag(kind, ieTag, seen = new Set()) {
    const id = mapTagId(ieTag);
    if (newTags[kind][id] !== undefined) return newTags[kind][id];
    if (seen.has(ieTag)) return null;
    seen.add(ieTag);
    let values = ieTagValues(kind, ieTag);
    if (!values) return null;
    // o «remove» do NeoForge não existe nas etiquetas do jogo: o disco de desbaste tira do #c:storage_blocks o que não
    // é metal, então aqui ele leva só os blocos de metal
    if (ieTag === 'immersiveengineering:mineable/grinding_disk') {
        values = values.flatMap(v => v === '#c:storage_blocks' ? GRINDING_METALS.map(m => `#c:storage_blocks/${m}`) : [v]);
    }
    const out = new Set();
    for (const raw of values) {
        const v = typeof raw === 'string' ? raw : raw.id;
        if (v.startsWith('#')) {
            const inner = v.slice(1);
            if (convertTag(kind, inner, seen) || tagKnown(kind, mapTagId(inner))) out.add('#' + mapTagId(inner));
        } else if (kind === 'block' && id.startsWith(`${NS}:`) && vanillaBlock(v)) {
            // bloco do jogo numa etiqueta desta parte (a corta-rocha leva a calcita, o disco a bigorna)
            out.add(vanillaBlock(v));
        } else {
            const mapped = kind === 'block' ? mapBlock(v) : mapItem(v);
            if (mapped && (mapped.startsWith(`${NS}:`) || (kind === "item" && !FABRIC_TAGS.has(mapTagId(ieTag))))) out.add(mapped);
        }
    }
    newTags[kind][id] = out.size ? out : null;
    return newTags[kind][id];
}
function mapBlock(ieId) {
    // bloco desta parte sem item (placa de parede, vaso) também entra nas etiquetas de bloco
    const own = ieId.startsWith('immersiveengineering:') ? MAP[ieId.slice('immersiveengineering:'.length)] : null;
    if (own?.startsWith(`${NS}:`) && BLOCKS[own.slice(NS.length + 1)]) return own;
    const id = mapItem(ieId) ?? (ieId === 'immersiveengineering:hemp' ? `${NS}:hemp` : null);
    return id;
}
/** Um bloco do jogo que existe na 26.4 (pelo estado do bloco), com o nome de hoje, ou nada. */
function vanillaBlock(ieId) {
    const id = VANILLA_RENAMED[ieId] ?? ieId;
    if (!id.startsWith('minecraft:') || !VANILLA) return null;
    return exists(path.join(VANILLA, 'assets/minecraft/blockstates', `${id.slice('minecraft:'.length)}.json`)) ? id : null;
}
/** Etiquetas de bloco do Fabric que as do IE citam e que não estão na lista das de item. */
const FABRIC_BLOCK_TAGS = new Set(['c:stones', 'c:netherracks', 'c:chests/ender', 'c:storage_blocks', 'c:ores', 'c:storage_blocks/netherite']);
/** Os metais em bloco que o disco de desbaste corta: os do jogo e os do Nexus. */
const GRINDING_METALS = ['iron', 'gold', 'copper', 'netherite', 'aluminum', 'lead', 'silver', 'nickel', 'uranium', 'constantan', 'electrum', 'steel'];
function tagKnown(kind, id) {
    if (FABRIC_TAGS.has(id) || id.startsWith('minecraft:')) return true;
    if (kind === 'block' && FABRIC_BLOCK_TAGS.has(id)) return true;
    if (nexusTags[kind][id]) return true;
    return !!newTags[kind][id];
}
/** Itens de uma etiqueta (para comparar receitas). */
function tagItems(id, seen = new Set()) {
    if (seen.has(id)) return [];
    seen.add(id);
    const values = [...(nexusTags.item[id] ?? []), ...(newTags.item[id] ?? []), ...(VANILLA_TAG_ITEMS[id] ?? [])];
    return values.flatMap(v => v.startsWith('#') ? tagItems(v.slice(1), seen) : [v]);
}

// converte de antemão todas as etiquetas c: e minecraft: do IE
for (const kind of ['item', 'block']) {
    for (const ns of ['c', 'minecraft', 'immersiveengineering']) {
        const dir = path.join(IE, 'data', ns, 'tags', kind);
        if (!exists(dir)) continue;
        (function walk(d) {
            for (const f of fs.readdirSync(d)) {
                const p = path.join(d, f);
                if (fs.statSync(p).isDirectory()) walk(p);
                else if (f.endsWith('.json')) convertTag(kind, `${ns}:${path.relative(dir, p).replace(/\\/g, '/').replace(/\.json$/, '')}`);
            }
        })(dir);
    }
}
// as que o Nexus já tinha com outro nome
const addTag = (kind, id, ...values) => {
    newTags[kind][id] = new Set([...(newTags[kind][id] ?? []), ...values]);
};
addTag('item', 'c:coal_coke', `${NS}:coke`);
addTag('item', 'c:slag', `${NS}:slag`);
addTag('item', 'c:plates/plastic', `${NS}:plastic`);
// os postes são escada no IE pelo {@code isLadder} do NeoForge, sem etiqueta; no Fabric a escada é a etiqueta
addTag('block', 'minecraft:climbable', `${NS}:treated_post`, `${NS}:steel_post`, `${NS}:aluminum_post`);
addTag('item', 'c:dusts/sulfur', `${NS}:dust_sulfur`);
addTag('item', 'c:dusts/saltpeter', `${NS}:dust_saltpeter`);
// pós do Core que o britador do IE faz (estanho, carvão, bronze)
addTag('item', 'c:dusts/tin', `${NS}:dust_tin`);
addTag('item', 'c:dusts/coal', `${NS}:dust_coal`);
addTag('item', 'c:dusts/bronze', `${NS}:dust_bronze`);
// no NeoForge as ferramentas do IE são PickaxeItem e afins; na 26.4 é a etiqueta que dá o encantamento e o descascar
for (const [kind, , , tag] of STEEL_TOOLS) addTag('item', `minecraft:${tag}`, `${NS}:${kind}_steel`);
// o traje de Faraday não aceita livro ({@code isBookEnchantable}); na 26.4 é por essas etiquetas que o livro entra
for (const [tag, piece] of [['head_armor', 'helmet'], ['chest_armor', 'chestplate'], ['leg_armor', 'leggings'], ['foot_armor', 'boots']]) {
    newTags.item[`minecraft:${tag}`]?.delete(`${NS}:armor_faraday_${piece}`);
}
for (const m of ['copper', 'iron', 'gold', 'lead', 'steel']) addTag('item', `c:plates/${m}`, `${NS}:plate_${m}`);
for (const m of ['copper', 'iron', 'gold', 'lead', 'silver']) addTag('item', `c:dusts/${m}`, `${NS}:dust_${m}`);
for (const m of ['lead', 'silver', 'steel', 'uranium']) {
    addTag('item', `c:ingots/${m}`, `${NS}:ingot_${m}`);
    addTag('item', `c:storage_blocks/${m}`, `${NS}:${m}_block`);
    addTag('block', `c:storage_blocks/${m}`, `${NS}:${m}_block`);
}
// tudo o que é novo e cai com picareta/machado, para não depender só das etiquetas do IE
for (const [id, def] of Object.entries(BLOCKS)) {
    for (const tool of def.mine ?? []) {
        if (['pickaxe', 'axe', 'shovel', 'hoe'].includes(tool)) addTag('block', `minecraft:mineable/${tool}`, `${NS}:${id}`);
        else addTag('block', `minecraft:needs_${tool}_tool`, `${NS}:${id}`);
    }
}
addTag('block', 'minecraft:crops', `${NS}:hemp`);
addTag('item', 'minecraft:villager_plantable_seeds', `${NS}:hemp_seeds`);
addTag('block', 'minecraft:wooden_fences', `${NS}:treated_fence`);
addTag('item', 'minecraft:wooden_fences', `${NS}:treated_fence`);

// ── receitas ────────────────────────────────────────────────────────────────────────────────
const skipped = [];
/** Os fluidos que as receitas de bancada do IE pedem, e o fluido do Nexus de cada um. */
const FLUID_INGREDIENTS = { 'c:creosote': `${NS}:creosote`, 'c:redstone_acid': `${NS}:redstone_acid`, 'c:plantoil': `${NS}:plant_oil`,
    'minecraft:water': 'minecraft:water', 'c:concrete': `${NS}:liquid_concrete`, 'c:phenolic_resin': `${NS}:phenolic_resin`,
    'c:ethanol': `${NS}:ethanol` };
/** O balde de um fluido do ingrediente (para achar receitas gêmeas e para o livro). */
const fluidBucket = fluid => fluid === 'minecraft:water' ? 'minecraft:water_bucket' : `${fluid}_bucket`;
function convertIngredient(ing) {
    if (Array.isArray(ing)) {
        // alternativa que o porte não tem (vidro de escória, por exemplo) sai da lista; as outras ficam
        const parts = ing.map(convertIngredient).filter(p => p !== null);
        if (!parts.length) return null;
        if (parts.length === 1) return parts[0];
        const items = parts.flatMap(p => typeof p === 'string' && p.startsWith('#') ? tagItems(p.slice(1)) : (Array.isArray(p) ? p : [p]));
        return items.length ? [...new Set(items)] : null;
    }
    if (typeof ing === 'string') return ing;
    if (ing.type === 'immersiveengineering:fluid_stack') {
        // fatia 8m: o fluido como ingrediente ({@code IngredientFluidStack}): o balde ou o galão com ao menos um balde
        if (ing.amount !== 1000) return null;
        const fluid = FLUID_INGREDIENTS[ing.tag];
        return fluid ? { 'fabric:type': `${NS}:fluid_stack`, fluid, amount: ing.amount } : null;
    }
    if (ing.type === 'neoforge:intersection') {
        // vidro ∩ cor: as etiquetas são da Fabric e o gerador não as lê; é o vidro tingido daquela cor
        const tags = ing.children.map(c => c.tag);
        const dyed = tags.find(t => t?.startsWith('c:dyed/'));
        if (tags.includes('c:glass_blocks') && dyed && tags.length === 2) return `minecraft:${dyed.slice('c:dyed/'.length)}_stained_glass`;
        // o resto: o que está em todas as etiquetas, como lista de itens
        const sets = ing.children.map(c => c.tag ? tagItems(mapTagId(c.tag)) : [mapItem(c.item)].filter(Boolean));
        const items = sets.reduce((a, b) => a.filter(i => b.includes(i)));
        return items.length === 0 ? null : items.length === 1 ? items[0] : items;
    }
    if (ing.type) return null;
    if (ing.item) return mapItem(ing.item);
    if (ing.tag) {
        if (ing.tag === 'immersiveengineering:tools/hammers') return `${NS}:hammer`;
        const id = mapTagId(ing.tag);
        return tagKnown('item', id) ? '#' + id : null;
    }
    return null;
}
function convertResult(res) {
    let id = null;
    if (res.id) id = mapItem(res.id);
    else if (res.item) id = mapItem(res.item);
    else if (res.tag) {
        const items = tagItems(mapTagId(res.tag));
        id = items.find(i => i.startsWith(`${NS}:`)) ?? items[0] ?? null;
    }
    if (!id) return null;
    const out = { id };
    if ((res.count ?? 1) !== 1) out.count = res.count;
    // esteiras cobertas de andaime: a tampa vai no componente da esteira (fatia 7bm)
    const cover = res.components?.['immersiveengineering:default_cover'];
    if (cover) {
        const block = mapItem(cover);
        if (!block) return null;
        out.components = { [`${NS}:conveyor_cover`]: block };
    }
    // a cor do sinalizador ({@code immersiveengineering:flare}, Color4 em frações) vira a cor tingida do jogo
    const flare = res.components?.['immersiveengineering:flare'];
    if (flare) {
        const c = v => Math.round(v * 255);
        out.components = { 'minecraft:dyed_color': (c(flare.r) << 16) | (c(flare.g) << 8) | c(flare.b) };
    }
    const category = res.components?.['immersiveengineering:blueprint'];
    if (category !== undefined) {
        if (!BLUEPRINT_CATEGORIES.includes(category)) return null;
        out.components = { [`${NS}:blueprint`]: category };
    }
    return out;
}
function conditionsHold(conds) {
    if (!conds) return true;
    const evalc = c => {
        switch (c.type) {
            case 'neoforge:not': return !evalc(c.value);
            case 'neoforge:and': return c.values.every(evalc);
            case 'neoforge:or': return c.values.some(evalc);
            case 'neoforge:tag_empty': return !tagKnown('item', mapTagId(c.tag));
            case 'neoforge:mod_loaded': return c.modid === 'immersiveengineering';
            case 'neoforge:true': return true;
            case 'neoforge:false': return false;
            default: return false;
        }
    };
    return conds.every(evalc);
}

function convertRecipe(r) {
    if (!conditionsHold(r['neoforge:conditions'])) return null;
    // {@code no_container_item}: no IE o martelo some na receita; aqui ela vira a de dentro (o martelo volta gasto)
    if (r.type === 'immersiveengineering:no_container_item') return convertRecipe(r.baseRecipe);
    const type = r.type;
    if (type === 'immersiveengineering:turn_and_copy' && (r.quarter_turn || r.eighth_turn || r.copyNBT)) {
        // gira um quarto (e espelha) e copia os componentes das casas listadas ({@code TurnAndCopyRecipe})
        const shaped = convertRecipe({ ...r, type: 'minecraft:crafting_shaped' });
        if (!shaped) return null;
        return { ...shaped, type: `${NS}:turn_and_copy`, quarter_turn: !!r.quarter_turn, eighth_turn: !!r.eighth_turn, copy_slots: r.copyNBT ?? [] };
    }
    if (type === 'immersiveengineering:revolver_assembly') {
        // a montagem do revólver junta as qualidades das peças das casas listadas ({@code RevolverAssemblyRecipe})
        const shaped = convertRecipe({ ...r, type: 'minecraft:crafting_shaped' });
        if (!shaped) return null;
        return { ...shaped, type: `${NS}:revolver_assembly`, copy_slots: r.copyNBT ?? [] };
    }
    if (type === 'minecraft:crafting_shaped' || type === 'immersiveengineering:shaped_fluid' || type === 'immersiveengineering:turn_and_copy') {
        const key = {};
        for (const [k, v] of Object.entries(r.key)) {
            const c = convertIngredient(v);
            if (c === null) return null;
            key[k] = c;
        }
        const result = convertResult(r.result);
        if (!result) return null;
        return { type: 'minecraft:crafting_shaped', category: r.category ?? 'misc', pattern: r.pattern, key, result };
    }
    if (type === 'minecraft:crafting_shapeless' || type === 'immersiveengineering:shapeless_fluid') {
        const ingredients = r.ingredients.map(convertIngredient);
        if (ingredients.some(i => i === null)) return null;
        const result = convertResult(r.result);
        if (!result) return null;
        return { type: 'minecraft:crafting_shapeless', category: r.category ?? 'misc', ingredients, result };
    }
    if (type === 'immersiveengineering:rgb') {
        // {@code RGBColourationRecipe}: tinge como a armadura de couro — na 26.4 é a receita de tingir por dados
        const target = convertIngredient(r.target);
        if (typeof target !== 'string' || target.startsWith('#')) return null;
        return { type: 'minecraft:crafting_dye', dye: '#minecraft:dyes', group: `dyed_${target.split(':')[1]}`, result: { id: target }, target };
    }
    // fatia 8g: as receitas especiais da bancada. O sinalizador se tinge pela receita de tingir do jogo, que faz a mesma
    // mistura de cores do {@code FlareBulletColorRecipe}
    if (type === 'immersiveengineering:crafting_special_potion_bullet_fill') return { type: `${NS}:potion_bullet_fill` };
    if (type === 'immersiveengineering:crafting_special_speedloader_load') return { type: `${NS}:speedloader_load` };
    // fatia 8l: prender e soltar a mochila acumuladora do peitoral
    if (type === 'immersiveengineering:powerpack') return { type: `${NS}:powerpack_attach` };
    // fatia 8m: prender e soltar o protetor de ouvido do capacete, e encher um recipiente pela bancada com o galão
    if (type === 'immersiveengineering:earmuffs') return { type: `${NS}:earmuffs_attach` };
    if (type === 'immersiveengineering:crafting_special_jerrycan_refill') return { type: `${NS}:jerrycan_refill` };
    if (type === 'immersiveengineering:crafting_special_flare_bullet_color') {
        return { type: 'minecraft:crafting_dye', dye: '#minecraft:dyes', group: 'dyed_bullet_flare', result: { id: `${NS}:bullet_flare` },
            target: `${NS}:bullet_flare` };
    }
    if (type === 'immersiveengineering:hammer_crushing') {
        const input = convertIngredient(r.input);
        const result = convertResult(r.result);
        if (!input || !result) return null;
        return { type: 'minecraft:crafting_shapeless', category: 'misc', ingredients: [input, `${NS}:hammer`], result };
    }
    if (['minecraft:smelting', 'minecraft:blasting', 'minecraft:smoking', 'minecraft:campfire_cooking'].includes(type)) {
        const ingredient = convertIngredient(r.ingredient);
        const result = convertResult(r.result);
        if (!ingredient || !result) return null;
        return { type, category: r.category ?? 'misc', ingredient, result, experience: r.experience ?? 0, cookingtime: r.cookingtime ?? 200 };
    }
    if (type === 'minecraft:stonecutting') {
        const ingredient = convertIngredient(r.ingredient);
        const result = convertResult(r.result);
        if (!ingredient || !result) return null;
        return { type, ingredient, result };
    }
    return undefined; // outro tipo: fica para a fatia da máquina
}

/**
 * Receitas das máquinas que já existem no Steelworks, no formato de {@code SWRecipes}: entrada "#etiqueta" ou id;
 * na coqueria a quantidade do IE é o tamanho do lote. Undefined para as outras máquinas.
 */
const MACHINE_TYPES = { 'immersiveengineering:coke_oven': 'coke_oven', 'immersiveengineering:blast_furnace': 'blast_furnace',
    'immersiveengineering:blast_furnace_fuel': 'blast_furnace_fuel', 'immersiveengineering:alloy': 'alloy_kiln',
    'immersiveengineering:blueprint': 'blueprint', 'immersiveengineering:crusher': 'crusher', 'immersiveengineering:metal_press': 'metal_press',
    'immersiveengineering:sawmill': 'sawmill', 'immersiveengineering:squeezer': 'squeezer', 'immersiveengineering:fermenter': 'fermenter',
    'immersiveengineering:refinery': 'refinery', 'immersiveengineering:generator_fuel': 'generator_fuel',
    'immersiveengineering:mixer': 'mixer', 'immersiveengineering:bottling_machine': 'bottling',
    'immersiveengineering:arc_furnace': 'arc_furnace', 'immersiveengineering:mineral_mix': 'mineral',
    'immersiveengineering:cloche': 'cloche', 'immersiveengineering:fertilizer': 'fertilizer' };
/** Os fluidos do IE que já existem no Nexus. */
const FLUID_MAP = { 'immersiveengineering:plantoil': `${NS}:plant_oil`, 'immersiveengineering:creosote': `${NS}:creosote`,
    'immersiveengineering:ethanol': `${NS}:ethanol`, 'immersiveengineering:biodiesel': `${NS}:biodiesel`,
    'immersiveengineering:acetaldehyde': `${NS}:acetaldehyde`, 'immersiveengineering:phenolic_resin': `${NS}:phenolic_resin`,
    // o herbicida do IE funde no do Industrial Core (Weed-EX), que já se chama Herbicida
    'immersiveengineering:concrete': `${NS}:liquid_concrete`, 'immersiveengineering:herbicide': `${NS}:weed_ex`,
    'immersiveengineering:redstone_acid': `${NS}:redstone_acid`,
    // fatia 8w: o biodiesel de alto cetano, da poção de força
    'immersiveengineering:high_power_biodiesel': `${NS}:high_power_biodiesel` };
/** As etiquetas de fluido que as receitas da refinaria pedem, pelo fluido do Nexus de cada uma. */
const FLUID_TAG_MAP = { 'minecraft:water': 'minecraft:water', 'c:ethanol': `${NS}:ethanol`, 'c:plantoil': `${NS}:plant_oil`, 'c:creosote': `${NS}:creosote`,
    'c:acetaldehyde': `${NS}:acetaldehyde`, 'c:biodiesel': `${NS}:biodiesel`, 'c:redstone_acid': `${NS}:redstone_acid`,
    'c:phenolic_resin': `${NS}:phenolic_resin`, 'c:high_power_biodiesel': `${NS}:high_power_biodiesel` };
/** O desenho da planta na redoma: o tipo sem o espaço do IE e os blocos (o cânhamo do IE é o do Nexus). */
function clocheRender(render) {
    const out = { type: render.type.replace('immersiveengineering:', '') };
    const KEYS = { block: 'block', crop: 'crop', stem: 'stem', attachedStem: 'attached_stem', doublingAge: 'doubling_age' };
    for (const [key, value] of Object.entries(render)) {
        if (key === 'type') continue;
        if (!KEYS[key]) throw new Error(`campo de desenho da redoma que o porte não conhece: ${key}`);
        if (typeof value === 'string') {
            const block = value.startsWith('minecraft:') ? value : value === 'immersiveengineering:hemp' ? `${NS}:hemp` : null;
            if (!block) return null;
            out[KEYS[key]] = block;
        } else {
            out[KEYS[key]] = value;
        }
    }
    return out;
}
/**
 * Um entre vários (o IE aceita lista onde o porte guarda um texto só): vira uma etiqueta do porte com as alternativas,
 * as etiquetas mantidas como etiquetas. {@code name} é o nome dela em industrialnexus:steelworks/.
 */
function anyOfTag(ing, name) {
    if (!Array.isArray(ing)) return convertIngredient(ing);
    const parts = ing.map(convertIngredient).filter(p => p !== null);
    if (!parts.length || parts.some(Array.isArray)) return null;
    if (parts.length === 1) return parts[0];
    const id = `${NS}:steelworks/${name}`;
    newTags.item[id] = new Set([...(newTags.item[id] ?? []), ...parts]);
    return `#${id}`;
}
function machineInput(ing, name) {
    const base = ing.basePredicate ?? ing;
    const input = name && Array.isArray(base) ? anyOfTag(base, name) : convertIngredient(base);
    if (input === null || Array.isArray(input)) return null;
    return { input, count: ing.count ?? 1 };
}
function machineOutput(res) {
    const base = res.basePredicate ?? res;
    return convertResult({ ...base, count: res.count ?? base.count ?? 1 });
}
/** Saída de mistura mineral: da etiqueta, o item do Minecraft antes (como a preferência de mods do IE), depois o do Nexus. */
function mineralOutput(res) {
    if (res.id) return mapItem(res.id);
    const items = tagItems(mapTagId(res.tag));
    return items.find(i => i.startsWith('minecraft:')) ?? items.find(i => i.startsWith(`${NS}:`)) ?? items[0] ?? null;
}
function convertMachineRecipe(r) {
    const dir = MACHINE_TYPES[r.type];
    if (!dir) return undefined;
    if (!conditionsHold(r['neoforge:conditions'])) return null;
    if (dir === 'blueprint') {
        if (!BLUEPRINT_CATEGORIES.includes(r.category)) return null;
        // papel ou bambu na lâmpada: a alternativa vira etiqueta com o nome do resultado
        const inputs = r.inputs.map((ing, i) => machineInput(ing, `${r.result.id.split(':')[1]}_input${i}`)), result = machineOutput(r.result);
        if (inputs.some(i => !i) || !result) return null;
        return { dir, json: { category: r.category, inputs, result } };
    }
    if (dir === 'cloche') {
        // redoma: semente, solo, tempo, o fluido pedido (água sem dizer) e as saídas, todas com a chance (1 = sempre)
        // micélio ou podzol nos cogumelos: a alternativa vira etiqueta
        const input = convertIngredient(r.input), soil = anyOfTag(r.soil, 'cloche_soil_' + (r.input.item ?? r.input.tag).split(':')[1]);
        if (!input || !soil || Array.isArray(input) || Array.isArray(soil)) return null;
        const results = [];
        for (const res of r.results) {
            const output = machineOutput(res.output ?? res);
            if (!output) return null;
            results.push({ output, chance: res.chance ?? 1 });
        }
        const render = clocheRender(r.render);
        if (!render) return null;
        const json = { input, soil, time: r.time, results, render };
        if (r.fluid) {
            const fluid = r.fluid.fluid?.startsWith('minecraft:') ? r.fluid.fluid : FLUID_MAP[r.fluid.fluid];
            if (!fluid) return null;
            json.fluid = fluid;
        }
        return { dir, json };
    }
    if (dir === 'fertilizer') {
        const input = convertIngredient(r.input);
        if (!input || Array.isArray(input)) return null;
        return { dir, json: { input, growth_modifier: r.growthModifier } };
    }
    if (dir === 'alloy_kiln') {
        const a = machineInput(r.input0), b = machineInput(r.input1), result = machineOutput(r.result);
        if (!a || !b || !result) return null;
        return { dir, json: { input0: { input: a.input, count: a.count }, input1: { input: b.input, count: b.count }, result, time: r.time ?? 200 } };
    }
    if (dir === 'sawmill') {
        // descascado e as sobras de cada fase (serragem, livros da estante); o que não existe no Nexus fica de fora.
        // A entrada pode ser lista (tronco e madeira descascados): vai como lista de ids.
        const input = convertIngredient(r.input);
        const result = machineOutput(r.result);
        if (!input || !result) return null;
        const json = { input, result, energy: r.energy };
        if (r.stripped) {
            const stripped = machineOutput(r.stripped);
            if (!stripped) return null;
            json.stripped = stripped;
        }
        const list = l => (l ?? []).map(machineOutput).filter(Boolean);
        const strippingSecondaries = list(r.strippingSecondaries), secondaryOutputs = list(r.secondaryOutputs);
        if (strippingSecondaries.length) json.strippingSecondaries = strippingSecondaries;
        if (secondaryOutputs.length) json.secondaryOutputs = secondaryOutputs;
        return { dir, json };
    }
    if (dir === 'mineral') {
        // mistura mineral: minérios e rejeitos com chance; a etiqueta que nada no Nexus tem fica sem item, com a chance
        // dela (como no IE, onde a etiqueta vazia dá pilha vazia e a caçamba volta sem nada)
        const list = l => l.map(e => {
            const output = mineralOutput(e.output);
            return output ? { output, chance: e.chance } : { chance: e.chance };
        });
        const json = { ores: list(r.ores), spoils: list(r.spoils), weight: r.weight, fail_chance: r.fail_chance ?? 0,
            biomes: r.biome_predicates.map(set => set.map(t => t.startsWith('immersiveengineering:') ? `${NS}:${t.slice(21)}` : t)) };
        if (r.sample_background) json.background = r.sample_background;
        return { dir, json };
    }
    if (dir === 'arc_furnace') {
        // forno a arco: a entrada com quantidade, os aditivos, as saídas, as secundárias com chance e a escória; tudo
        // tem de existir no Nexus (os metais que faltam derrubam a receita)
        const input = machineInput(r.input);
        const additives = (r.additives ?? []).map(machineInput);
        const results = (r.results ?? []).map(machineOutput);
        if (!input || additives.some(a => !a) || !results.length || results.some(o => !o)) return null;
        const json = { input, additives, results, time: r.time, energy: r.energy };
        const secondaries = [];
        for (const s of r.secondaries ?? []) {
            const output = machineOutput(s.output);
            if (!output) return null;
            secondaries.push({ output, chance: s.chance });
        }
        if (secondaries.length) json.secondaries = secondaries;
        if (r.slag) {
            const slag = machineOutput(r.slag);
            if (!slag) return null;
            json.slag = slag;
        }
        return { dir, json };
    }
    if (dir === 'bottling') {
        // envasadora: o fluido da etiqueta, os itens com quantidade (o molde inclusive) e as saídas (o molde volta)
        const fluid = r.fluid && !r.fluid.type ? FLUID_TAG_MAP[r.fluid.tag] : null;
        const inputs = (r.inputs ?? [r.input]).map(machineInput);
        const results = (r.results ?? []).map(machineOutput);
        if (!fluid || inputs.some(i => !i) || !results.length || results.some(o => !o)) return null;
        return { dir, json: { fluid: { id: fluid, amount: r.fluid.amount }, inputs, results } };
    }
    if (dir === 'mixer') {
        // misturador: o fluido da etiqueta, os itens com quantidade (todos têm de existir no Nexus) e o fluido que sai
        const fluid = r.fluid && !r.fluid.type ? FLUID_TAG_MAP[r.fluid.tag] : null;
        const result = FLUID_MAP[r.result?.id];
        const inputs = (r.inputs ?? []).map(machineInput);
        if (!fluid || !result || inputs.some(i => !i)) return null;
        return { dir, json: { fluid: { id: fluid, amount: r.fluid.amount }, inputs, result: { id: result, amount: r.result.amount },
            energy: r.energy } };
    }
    if (dir === 'generator_fuel') {
        // combustível do gerador a diesel: o fluido da etiqueta e quantos tiques um balde dura (o forte fica de fora)
        const fluid = FLUID_TAG_MAP[r.fluidTag];
        if (!fluid) return null;
        return { dir, json: { fluid, burnTime: r.burnTime } };
    }
    if (dir === 'refinery') {
        // refinaria: um ou dois fluidos por etiqueta, catalisador opcional; desde a fatia 8w, também a poção líquida com
        // os componentes pedidos (o biodiesel de alto cetano)
        const fluidIn = f => {
            if (f?.type === 'neoforge:components' && f.fluids === 'immersiveengineering:potion') {
                return { id: `${NS}:potion`, amount: f.amount, components: f.components };
            }
            return f && !f.type && FLUID_TAG_MAP[f.tag] ? { id: FLUID_TAG_MAP[f.tag], amount: f.amount } : null;
        };
        const input0 = fluidIn(r.input0), input1 = r.input1 ? fluidIn(r.input1) : undefined;
        const result = FLUID_MAP[r.result?.id];
        if (!input0 || input1 === null || !result) return null;
        const json = { input0, energy: r.energy, result: { id: result, amount: r.result.amount } };
        if (input1) json.input1 = input1;
        if (r.catalyst) {
            const catalyst = convertIngredient(r.catalyst);
            if (catalyst === null || Array.isArray(catalyst)) return null;
            json.catalyst = catalyst;
        }
        return { dir, json };
    }
    const input = machineInput(r.input);
    if (!input) return null;
    if (dir === 'squeezer' || dir === 'fermenter') {
        // espremedora e fermentador: saída de item, de fluido ou das duas; fluido que não existe no Nexus derruba a receita
        const json = { input: input.input, count: input.count, energy: r.energy };
        if (r.result) {
            const result = machineOutput(r.result);
            if (!result) return null;
            json.result = result;
        }
        if (r.fluid) {
            const fluid = FLUID_MAP[r.fluid.id];
            if (!fluid) return null;
            json.fluid = { id: fluid, amount: r.fluid.amount };
        }
        return { dir, json };
    }
    if (dir === 'crusher') {
        // a saída secundária só entra se o item existe no Nexus e as condições valem (níquel do ferro etc.)
        const result = machineOutput(r.result);
        if (!result) return null;
        const secondaries = [];
        for (const s of r.secondaries ?? []) {
            if (!conditionsHold(s.conditions)) continue;
            const output = machineOutput(s.output);
            if (output) secondaries.push({ output, chance: s.chance });
        }
        const json = { input: input.input, result, energy: r.energy };
        if (secondaries.length) json.secondaries = secondaries;
        return { dir, json };
    }
    if (dir === 'metal_press') {
        const result = machineOutput(r.result), mold = mapItem(r.mold);
        if (!result || !mold) return null;
        return { dir, json: { input: input.input, count: input.count, mold, result, energy: r.energy } };
    }
    if (dir === 'blast_furnace_fuel') return { dir, json: { input: input.input, time: r.time } };
    const result = machineOutput(r.result);
    if (!result) return null;
    if (dir === 'coke_oven') {
        return { dir, json: { input: input.input, batch: input.count, result, creosote: r.creosote ?? 0, time: r.time } };
    }
    const json = { input: input.input, count: input.count, result, time: r.time };
    if (r.slag) {
        const slag = machineOutput(r.slag);
        if (!slag) return null;
        json.slag = slag;
    }
    return { dir, json };
}

/** Conjunto de itens que um ingrediente aceita (etiqueta desconhecida conta como ela mesma). */
function atoms(ing) {
    if (ing && ing['fabric:type'] === `${NS}:fluid_stack`) return new Set([fluidBucket(ing.fluid)]);
    if (typeof ing !== "string" && !Array.isArray(ing)) return new Set([JSON.stringify(ing)]);
    if (Array.isArray(ing)) return new Set(ing.flatMap(i => [...atoms(i)]));
    if (ing.startsWith('#')) {
        const items = tagItems(ing.slice(1));
        return new Set(items.length ? items : [ing]);
    }
    return new Set([ing]);
}
const meets = (a, b) => [...a].some(x => b.has(x));
function family(r) {
    if (r.type.startsWith('minecraft:crafting_shape')) return 'crafting';
    return r.type;
}
function grid(r) {
    if (r.type === 'minecraft:crafting_shapeless') return null;
    return r.pattern.map(row => [...row].map(ch => ch === ' ' ? null : atoms(r.key[ch])));
}
function sameInputs(a, b) {
    if (family(a) !== family(b)) return false;
    if (a.type === 'minecraft:crafting_shapeless' || b.type === 'minecraft:crafting_shapeless') {
        if (a.type !== b.type) return false;
        if (a.ingredients.length !== b.ingredients.length) return false;
        const left = b.ingredients.map(atoms);
        return a.ingredients.map(atoms).every(x => {
            const i = left.findIndex(y => meets(x, y));
            if (i < 0) return false;
            left.splice(i, 1);
            return true;
        });
    }
    if (a.type === 'minecraft:crafting_shaped') {
        const ga = grid(a), gb = grid(b);
        if (ga.length !== gb.length || ga[0].length !== gb[0].length) return false;
        return ga.every((row, y) => row.every((cell, x) => (cell === null) === (gb[y][x] === null) && (cell === null || meets(cell, gb[y][x]))));
    }
    return meets(atoms(a.ingredient), atoms(b.ingredient)) && (a.type !== 'minecraft:stonecutting' || a.result.id === b.result.id);
}

// receitas que o Nexus já tinha (fora as desta parte)
const nexusRecipes = [];
(function walk(d) {
    for (const f of fs.readdirSync(d)) {
        const p = path.join(d, f);
        if (fs.statSync(p).isDirectory()) { if (f !== 'steelworks') walk(p); }
        else if (f.endsWith('.json')) {
            const r = readJson(p);
            if (typeof r.type === 'string' && r.type.startsWith('minecraft:') && (r.ingredients || r.key || r.ingredient)) {
                nexusRecipes.push({ file: path.relative(D, p), r });
            }
        }
    }
})(path.join(D, 'recipe'));

const RECIPE_DIR = path.join(D, 'recipe/steelworks');
rmrf(RECIPE_DIR);
const pending = []; // receitas de máquina, para as próximas fatias
const inCode = []; // as listas geradas do IE, que o porte monta no código
let written = 0;
let machineWritten = 0;
for (const dir of ['coke_oven', 'blast_furnace', 'blast_furnace_fuel', 'alloy_kiln', 'blueprint', 'crusher', 'metal_press', 'sawmill', 'mineral',
    'cloche', 'fertilizer']) rmrf(path.join(D, 'steelworks', dir));
// os rótulos de bioma que as misturas minerais do IE pedem
for (const tag of ['generate_ancient_seabed', 'generate_hardened_clay_pan']) {
    writeJson(path.join(D, 'tags/worldgen/biome', `${tag}.json`), readJson(path.join(IE, 'data/immersiveengineering/tags/worldgen/biome', `${tag}.json`)));
}
/**
 * Receitas com outro nome no Nexus: descascar o fio isolado vai para depois da receita do rolo, que é a que o livro
 * mostra (a primeira, pelo nome do arquivo).
 */
const RENAMED_RECIPES = {
    'crafting/strip_lv.json': 'crafting/wirecoil_copper_strip.json',
    'crafting/strip_mv.json': 'crafting/wirecoil_electrum_strip.json',
};
(function walk(d) {
    for (const f of fs.readdirSync(d)) {
        const p = path.join(d, f);
        if (fs.statSync(p).isDirectory()) { walk(p); continue; }
        if (!f.endsWith('.json')) continue;
        const rel = path.relative(path.join(IED, 'recipe'), p).replace(/\\/g, '/');
        // mistura mineral solta no jar do IE, sem nome traduzido nem código que a use: fica de fora
        if (rel === 'super_mineral_vein.json') { skipped.push(`sobra do IE: ${rel}`); continue; }
        // o multímetro já tem a receita do Craft Energy; a do voltímetro seria uma segunda
        if (rel === 'crafting/voltmeter.json') { skipped.push(`o multímetro faz de voltímetro: ${rel}`); continue; }
        const r = readJson(p);
        // as listas que o IE monta na hora (reciclagem, poções do misturador e da envasadora): feitas no código
        if (r.type === 'immersiveengineering:generated_list') { inCode.push(rel); continue; }
        const machine = convertMachineRecipe(r);
        if (machine === null) { skipped.push(`falta item ou condição: ${rel}`); continue; }
        if (machine !== undefined) {
            writeJson(path.join(D, 'steelworks', machine.dir, path.basename(rel)), machine.json);
            machineWritten++;
            continue;
        }
        const out = convertRecipe(r);
        if (out === undefined) { pending.push(`${r.type} ${rel}`); continue; }
        if (out === null) { skipped.push(`falta item: ${rel}`); continue; }
        const twin = nexusRecipes.find(n => sameInputs(out, n.r));
        if (twin) {
            skipped.push(`${twin.r.result?.id === out.result.id ? 'repetida' : 'CONFLITO'}: ${rel} ≈ ${twin.file}`);
            continue;
        }
        writeJson(path.join(RECIPE_DIR, RENAMED_RECIPES[rel] ?? rel), out);
        written++;
    }
})(path.join(IED, 'recipe'));

// receitas próprias: o fio de cobre do IE (placa + cortador) é a receita do cabo de cobre do Core, então aqui
// o fio sai do cabo desencapado
const EXTRA = {
    'crafting/wire_copper_from_cable.json': { type: 'minecraft:crafting_shapeless', category: 'misc',
        ingredients: [`${NS}:cable_copper`, `${NS}:cutter`], result: { id: `${NS}:wire_copper` } },
};
for (const [rel, r] of Object.entries(EXTRA)) { writeJson(path.join(RECIPE_DIR, rel), r); written++; }

// ── texturas ────────────────────────────────────────────────────────────────────────────────
rmrf(path.join(A, 'textures/block/steelworks'));
rmrf(path.join(A, 'textures/item/steelworks'));
rmrf(path.join(A, 'textures/gui/steelworks'));
function copyTexture(kind, rel) {
    const src = path.join(IEA, 'textures', kind, `${rel}.png`);
    if (!exists(src)) throw new Error(`textura que falta no IE: ${kind}/${rel}`);
    const dst = path.join(A, 'textures', kind, 'steelworks', `${rel}.png`);
    fs.mkdirSync(path.dirname(dst), { recursive: true });
    fs.copyFileSync(src, dst);
    if (exists(src + '.mcmeta')) fs.copyFileSync(src + '.mcmeta', dst + '.mcmeta');
}
const texRel = t => t.replace(`${NS}:block/steelworks/`, '');
for (const gui of ['coke_oven', 'blast_furnace', 'alloy_smelter', 'sprites/coke_oven/flame', 'sprites/coke_oven/tank_overlay',
    'workbench', 'maintenance_kit', 'toolbox', 'craftingtable', 'sprites/mod_workbench/page_left', 'sprites/mod_workbench/page_right',
    'auto_workbench', 'sprites/hud/square_in', 'sprites/hud/square_out', 'squeezer', 'sprites/squeezer/tank_overlay',
    'fermenter', 'sprites/fermenter/tank_overlay', 'refinery', 'sprites/refinery/tank_overlay', 'mixer', 'sprites/mixer/output_all', 'sprites/mixer/output_bottom',
    'sprites/mixer/progress', 'arc_furnace', 'sprites/arc_furnace/distribute', 'sprites/arc_furnace/distribute_hover',
    'sprites/arc_furnace/progress', 'assembler', 'sprites/assembler/tank_overlay', 'sprites/assembler/clear',
    'sprites/assembler/clear_hovered', 'sprites/assembler/recursive', 'sprites/assembler/no_recursive', 'chunk_loader', 'cloche', 'sprites/cloche/progress', 'sprites/cloche/tank_overlay',
    'sprites/slider_vertical/top', 'sprites/slider_vertical/bottom', 'sprites/slider_vertical/center', 'sprites/slider_vertical/button_top',
    'sprites/slider_vertical/button_bottom', 'sprites/slider_vertical/button_center',
    'sprites/redstone_configuration/input', 'sprites/redstone_configuration/output', 'sprites/redstone_configuration/color_true',
    'sprites/redstone_configuration/color_false', 'sprites/slider_horizontal/left', 'sprites/slider_horizontal/center',
    'sprites/slider_horizontal/right', 'sprites/slider_horizontal/slider', 'sprites/hud/checkbox', 'switchboard',
    'sprites/hud/gauge_full_empty', 'sprites/hud/gauge_pointer', 'sprites/hud/gauge_with_item',
    // fatia 8g: a luneta
    'sprites/hud/scope', 'sprites/hud/gauge_vertical', 'sprites/hud/gauge_vertical_step', 'sprites/hud/gauge_vertical_pointer',
    // fatia 8o: a tela das torretas
    'turret', 'sprites/turret/button_add', 'sprites/turret/eject', 'sprites/turret/no_eject',
    'sprites/turret/burn', 'sprites/turret/no_burn', 'sprites/turret/tank_overlay',
    // fatia 8h: o quadro do canhão elétrico
    'sprites/hud/railgun_base',
    // fatia 8k: a base do escudo, a lâmpada e os emissores, e o que cobre cada um enquanto esfria
    'sprites/hud/shield_upgrades_base', 'sprites/hud/shield_upgrade_flash', 'sprites/hud/shield_flash_cooldown',
    'sprites/hud/shield_upgrade_shock', 'sprites/hud/shield_shock_cooldown',
    // fatia 8i: o mostrador do lança-químicos (a chama piloto e a etiqueta do fluido)
    'sprites/hud/gauge_no_item', 'sprites/hud/with_flame', 'sprites/hud/no_flame', 'sprites/hud/text_label',
    'sprites/switchboard/empty', 'sprites/switchboard/ident', 'sprites/switchboard/invert', 'sprites/switchboard/plug',
    'revolver', 'sprites/revolver/drum_single', 'sprites/revolver/drum_extend', 'sprites/revolver/drum_second',
    'circuit_table', 'logic_unit', 'sprites/circuit_table/register_button', 'machine_interface', 'radio_tower', 'crate', 'shelf', 'sprites/shelf/swap', 'sorter', 'item_batcher', 'sprites/item_batcher/mode_all', 'sprites/item_batcher/mode_single',
    ...['tags', 'no_tags', 'damage', 'no_damage', 'components', 'no_components'].map(s => `sprites/sorter/${s}`),
    ...['save', 'save_color', 'save_hovered'].map(s => `sprites/radio_tower/${s}`),
    ...['color_button', 'add_button', 'up', 'up_hovered', 'down', 'down_hovered', 'delete', 'delete_hovered', 'select_box', 'select_button']
        .map(s => `sprites/machine_interface/${s}`)]) copyTexture('gui', gui);
// o papel que corre no observador ressonante (7 quadros de 10 tiques, animados pelo renderizador)
copyTexture('block', 'multiblocks/chunk_loader_paper');
// o metal derretido que o forno a arco derrama no caldeirão
for (const t of ['fluid/hot_metal_still', 'fluid/hot_metal_flow']) copyTexture('block', t);
// a lâmina que gira na serraria (material blade da malha)
copyTexture('item', 'sawblade_blade');
// sons (só os que o porte usa)
const SOUNDS = { preheater: 'preheater', dire_switch: 'dire_switch', mill_creaking: 'mill_creaking', crusher: 'crusher',
    metal_press_piston: 'metal_press_piston', metal_press_smash: 'metal_press_smash', saw_empty: 'saw_empty', saw_full: 'saw_full',
    saw_shutdown: 'saw_shutdown', process_1: 'process_1', process_1_lift: 'process_1_lift', process_2: 'process_2',
    process_2_lift: 'process_2_lift', ethanol_fermenter: 'fermenter', refinery: 'refinery',
    diesel_generator: 'diesel_generator', mixer: 'mixer', bottling: 'bottling', arc_furnace: 'arc_furnace',
    assembler: 'assembler', ore_conveyor: 'ore_conveyor', ore_dump: 'ore_dump', note_block_resonanz: 'note_block_resonanz',
    alert: 'alert', chute: ['chute0', 'chute1', 'chute2', 'chute3'], electromagnet: 'electromagnet',
    siren: 'siren', klaxon: 'klaxon', buzzer: 'buzzer', tesla: 'tesla' };
/** Sons cuja legenda é a do próprio jogo, como no IE. */
const VANILLA_SUBTITLES = { note_block_resonanz: 'subtitles.block.note_block.note' };
fs.mkdirSync(path.join(A, 'sounds/steelworks'), { recursive: true });
const soundsJson = {};
for (const [event, files] of Object.entries(SOUNDS)) {
    const list = Array.isArray(files) ? files : [files];
    for (const file of list) fs.copyFileSync(path.join(IEA, 'sounds', `${file}.ogg`), path.join(A, 'sounds/steelworks', `${file}.ogg`));
    soundsJson[event] = { category: 'block', sounds: list.map(file => `${NS}:steelworks/${file}`), subtitle: VANILLA_SUBTITLES[event] ?? `subtitle.${NS}.${event}` };
}
// fatia 8c: o motor da furadeira, com as distâncias e as categorias do IE
const DRILL_SOUNDS = { drill_idle: ['neutral', 22, 'drill_motor'], drill_busy: ['neutral', 24, 'drill_motor'],
    drill_fade: ['neutral', 24, 'drill_motor'], drill_attack: ['neutral', 24, 'drill_attack'], drill_harvest: ['block', 28, 'drill_harvest'],
    // fatia 8e: a serra circular
    buzzsaw_idle: ['neutral', 22, 'buzzsaw_motor'], buzzsaw_busy: ['neutral', 24, 'buzzsaw_motor'], buzzsaw_fade: ['neutral', 24, 'buzzsaw_motor'],
    buzzsaw_attack: ['neutral', 24, 'buzzsaw_attack'], buzzsaw_harvest_saw: ['block', 28, 'buzzsaw_harvest_sawing'],
    buzzsaw_harvest_grind: ['block', 28, 'buzzsaw_harvest_grinding'],
    // fatia 8f: o disparo, com a distância de sempre
    revolver_fire: ['neutral', null, 'revolver_fire'],
    // fatia 8g: o baque do explosivo e dos fogos (com a legenda do tiro, como no IE) e a recarga do carregador rápido
    revolver_fire_thump: ['neutral', null, 'revolver_fire'], revolver_reload: ['neutral', null, 'revolver_reload'] };
for (const [event, [category, distance, subtitle]] of Object.entries(DRILL_SOUNDS)) {
    fs.copyFileSync(path.join(IEA, 'sounds', `${event}.ogg`), path.join(A, 'sounds/steelworks', `${event}.ogg`));
    soundsJson[event] = { category, sounds: [distance === null ? `${NS}:steelworks/${event}` : { name: `${NS}:steelworks/${event}`, attenuation_distance: distance }],
        subtitle: `subtitle.${NS}.${subtitle}` };
}
// fatia 8h: o canhão elétrico (o zumbido da carga, as faíscas e o disparo), na categoria do IE
for (const [event, files] of Object.entries({ charge_fast: ['charge_fast'], charge_slow: ['charge_slow'], spark: ['spark0', 'spark1', 'spark2'],
        railgun_fire: ['railgun_fire'] })) {
    for (const file of files) fs.copyFileSync(path.join(IEA, 'sounds', `${file}.ogg`), path.join(A, 'sounds/steelworks', `${file}.ogg`));
    soundsJson[event] = { category: 'neutral', sounds: files.map(file => `${NS}:steelworks/${file}`), subtitle: `subtitle.${NS}.${event}` };
}
// fatia 8i: o jato do lança-químicos, com e sem chama
for (const event of ['spray', 'spray_fire']) {
    fs.copyFileSync(path.join(IEA, 'sounds', `${event}.ogg`), path.join(A, 'sounds/steelworks', `${event}.ogg`));
    soundsJson[event] = { category: 'player', sounds: [`${NS}:steelworks/${event}`], subtitle: `subtitle.${NS}.${event}` };
}
// fatia 8j: o gancho correndo no fio
fs.copyFileSync(path.join(IEA, 'sounds', 'skyhook.ogg'), path.join(A, 'sounds/steelworks', 'skyhook.ogg'));
soundsJson.skyhook = { category: 'neutral', sounds: [`${NS}:steelworks/skyhook`], subtitle: `subtitle.${NS}.skyhook` };
// fatia 8m: o rangido do planador rápido demais
for (const file of ['glider_speed0', 'glider_speed1', 'glider_speed2']) {
    fs.copyFileSync(path.join(IEA, 'sounds', `${file}.ogg`), path.join(A, 'sounds/steelworks', `${file}.ogg`));
}
soundsJson.glider = { category: 'player', sounds: ['glider_speed0', 'glider_speed1', 'glider_speed2'].map(file => `${NS}:steelworks/${file}`),
    subtitle: `subtitle.${NS}.glider` };
writeJson(path.join(A, 'sounds.json'), soundsJson);
// as malhas que os renderizadores desenham vão como estão (o carregador de modelos só lê .json)
rmrf(path.join(A, 'models/steelworks'));
fs.mkdirSync(path.join(A, 'models/steelworks'), { recursive: true });
for (const [src, name] of Object.entries(RENDERED_OBJ)) {
    const file = src.endsWith('.obj.ie') ? src : `${src}.obj`;
    fs.copyFileSync(path.join(IEA, 'models/block', file), path.join(A, 'models/steelworks', `${name}.obj`));
}
// a malha da furadeira (item do IE, não bloco)
fs.copyFileSync(path.join(IEA, 'models/item/drill/drill_diesel.obj.ie'), path.join(A, 'models/steelworks', 'mining_drill.obj'));
fs.copyFileSync(path.join(IEA, 'models/item/buzzsaw_diesel.obj.ie'), path.join(A, 'models/steelworks', 'buzzsaw.obj'));
fs.copyFileSync(path.join(IEA, 'models/item/revolver.obj.ie'), path.join(A, 'models/steelworks', 'revolver.obj'));
fs.copyFileSync(path.join(IEA, 'models/item/railgun.obj.ie'), path.join(A, 'models/steelworks', 'railgun.obj'));
fs.copyFileSync(path.join(IEA, 'models/item/fluorescent_tube.obj.ie'), path.join(A, 'models/steelworks', 'fluorescent_tube.obj'));
fs.copyFileSync(path.join(IEA, 'models/item/chemthrower.obj.ie'), path.join(A, 'models/steelworks', 'chemthrower.obj'));
fs.copyFileSync(path.join(IEA, 'models/item/shield.obj.ie'), path.join(A, 'models/steelworks', 'shield.obj'));
fs.copyFileSync(path.join(IEA, 'models/item/powerpack.obj'), path.join(A, 'models/steelworks', 'powerpack.obj'));
// fatia 8o: o item da torreta é a malha de inventário do IE (o canhão já em cima da base)
fs.copyFileSync(path.join(IEA, 'models/block/metal_device/gun_turret_inv.obj'), path.join(A, 'models/steelworks', 'turret_gun_item.obj'));
fs.copyFileSync(path.join(IEA, 'models/block/metal_device/chem_turret_inv.obj'), path.join(A, 'models/steelworks', 'turret_chem_item.obj'));
// fatia 8i: os ícones dos efeitos do lança-químicos
for (const effect of ['flammable', 'conductive', 'sticky']) {
    fs.copyFileSync(path.join(IEA, 'textures/mob_effect', `${effect}.png`), path.join(A, 'textures/mob_effect', `${effect}.png`));
}
// fatia 8k: o ícone do ofuscado
fs.copyFileSync(path.join(IEA, 'textures/mob_effect/flashed.png'), path.join(A, 'textures/mob_effect/flashed.png'));
// a bala em voo ({@code textures/models/bullet.png} do IE)
fs.mkdirSync(path.join(A, 'textures/entity/steelworks'), { recursive: true });
fs.copyFileSync(path.join(IEA, 'textures/models/bullet.png'), path.join(A, 'textures/entity/steelworks/bullet.png'));
// fatia 8m: o protetor de ouvido e o planador no corpo
for (const name of ['earmuffs', 'earmuffs_overlay', 'glider']) {
    fs.copyFileSync(path.join(IEA, 'textures/models', `${name}.png`), path.join(A, 'textures/entity/steelworks', `${name}.png`));
}

/**
 * Modelos das casas de uma estrutura formada, cortados da malha {@code cube_three.obj} do IE: a caixa inteira com a
 * frente em +z, cada face com a textura de 48×48 esticada sobre ela. Aqui cada casa leva o pedaço de 16×16 que lhe
 * cabe, só nas faces de fora; o estado gira o modelo para a frente certa. Em cima a malha do IE vira a textura de
 * ponta-cabeça (de sul para norte), daí a rotação de 180.
 */
const FACING_Y = { south: 0, west: 90, north: 180, east: 270 };
function multiblockModels(id, mb) {
    const [w, h, d] = mb.size;
    const side = mb.side ?? mb.tex, top = mb.top ?? side, bottom = mb.bottom ?? side;
    for (const t of new Set([side, top, bottom, `${mb.tex}_off`, `${mb.tex}_on`])) copyTexture('block', `multiblocks/${t}`);
    const tex = t => `${NS}:block/steelworks/multiblocks/${t}`;
    const round = v => Math.round(v * 10000) / 10000;
    const tile = (col, row, cols, rows) => [col * 16 / cols, row * 16 / rows, (col + 1) * 16 / cols, (row + 1) * 16 / rows].map(round);
    const variants = {};
    for (let i = 0; i < w * h * d; i++) {
        const x = i % w, y = Math.floor(i / (w * d)), z = Math.floor(i / w) % d;
        const faces = {};
        if (z === d - 1) faces.south = { texture: '#front', uv: tile(x, h - 1 - y, w, h), cullface: 'south' };
        if (z === 0) faces.north = { texture: '#side', uv: tile(w - 1 - x, h - 1 - y, w, h), cullface: 'north' };
        if (x === w - 1) faces.east = { texture: '#side', uv: tile(d - 1 - z, h - 1 - y, d, h), cullface: 'east' };
        if (x === 0) faces.west = { texture: '#side', uv: tile(z, h - 1 - y, d, h), cullface: 'west' };
        if (y === h - 1) faces.up = { texture: '#top', uv: tile(w - 1 - x, d - 1 - z, w, d), rotation: 180, cullface: 'up' };
        if (y === 0) faces.down = { texture: '#bottom', uv: tile(x, d - 1 - z, w, d), cullface: 'down' };
        const elements = Object.keys(faces).length ? [{ from: [0, 0, 0], to: [16, 16, 16], faces }] : [];
        const front = z === d - 1;
        for (const active of [false, true]) {
            const name = front ? `${id}/part${i}_${active ? 'on' : 'off'}` : `${id}/part${i}`;
            const textures = { particle: BLOCKS[mb.brick].tex, side: tex(side), top: tex(top), bottom: tex(bottom) };
            if (front) textures.front = tex(`${mb.tex}_${active ? 'on' : 'off'}`);
            if (active || front) model(name, { parent: 'minecraft:block/block', textures, elements });
            for (const [facing, rot] of Object.entries(FACING_Y)) {
                variants[`active=${active},facing=${facing},part=${i}`] = { model: `${NS}:block/${name}`, ...(rot ? { y: rot } : {}) };
            }
        }
    }
    blockstate(id, { variants });
}

// ── malhas .obj do IE ────────────────────────────────────────────────────────────────────────
/** Faces de um .obj, com o v já virado (flip_v do IE). */
function readObj(file) {
    const v = [], vt = [], faces = [];
    let mtl = null, obj = null;
    for (const line of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
        const p = line.trim().split(/\s+/);
        if (p[0] === 'v') v.push(p.slice(1, 4).map(Number));
        else if (p[0] === 'vt') vt.push([Number(p[1]), 1 - Number(p[2])]);
        else if (p[0] === 'usemtl') mtl = p[1];
        else if (p[0] === 'o' || p[0] === 'g') obj = p[1];
        else if (p[0] === 'f') {
            const face = p.slice(1).map(t => { const [a, b] = t.split('/').map(Number); return { p: v[a - 1], uv: vt[b - 1] }; });
            face.mtl = mtl;
            face.obj = obj;
            faces.push(face);
        }
    }
    return faces;
}
function objNormal(face) {
    const [p0, p1, p2] = face.map(c => c.p);
    const e1 = p1.map((x, i) => x - p0[i]), e2 = p2.map((x, i) => x - p0[i]);
    return [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]];
}
/** A face não está num plano de eixo (a 26.4 só desenha faces retas num modelo de bloco). */
function objSloped(face) {
    const [p0, p1, p2] = face.map(c => c.p);
    const e1 = p1.map((x, i) => x - p0[i]), e2 = p2.map((x, i) => x - p0[i]);
    const n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]];
    const k = [0, 1, 2].reduce((best, i) => Math.abs(n[i]) > Math.abs(n[best]) ? i : best, 0);
    return [0, 1, 2].some(i => i !== k && Math.abs(n[i]) > OBJ_EPS * Math.abs(n[k]));
}
const OBJ_EPS = 1e-4;
/** Face reta com as arestas fora dos eixos (o lado de uma caixa girada em volta da normal da face). */
function objSkewed(face) {
    return face.some((c, i) => {
        const d = c.p.map((x, j) => face[(i + 1) % face.length].p[j] - x);
        return d.filter(x => Math.abs(x) > OBJ_EPS).length > 1;
    });
}
/**
 * Face inclinada em volta de um eixo só (a normal tem um componente zero): girada em volta do próprio centro até ficar
 * reta, e o elemento leva o giro de volta ({@code rotation} com ângulo livre, que a 26.4 aceita). Giro de mão direita,
 * como o {@code Matrix4f.rotation} da 26.4.
 */
function objUnslope(face, scale, offset) {
    const [p0, p1, p2] = face.map(c => c.p);
    const e1 = p1.map((x, i) => x - p0[i]), e2 = p2.map((x, i) => x - p0[i]);
    const n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]];
    const len = Math.hypot(...n);
    const zero = [0, 1, 2].filter(i => Math.abs(n[i]) <= OBJ_EPS * len);
    let a, phi;
    if (zero.length === 2) {
        // normal reta, arestas tortas: o lado de uma caixa girada em volta da normal
        a = [0, 1, 2].find(i => !zero.includes(i));
        const u = (a + 1) % 3, w = (a + 2) % 3;
        const theta = Math.atan2(p1[w] - p0[w], p1[u] - p0[u]);
        phi = Math.round(theta / (Math.PI / 2)) * (Math.PI / 2) - theta;
    } else if (zero.length === 1) {
        a = zero[0];
        const u = (a + 1) % 3, w = (a + 2) % 3;
        const k = Math.abs(n[u]) >= Math.abs(n[w]) ? u : w;
        const target = k === u ? (n[u] > 0 ? 0 : Math.PI) : (n[w] > 0 ? Math.PI / 2 : -Math.PI / 2);
        phi = target - Math.atan2(n[w], n[u]);
    } else return objUnslopeFree(face, n, scale, offset);
    const u = (a + 1) % 3, w = (a + 2) % 3;
    while (phi > Math.PI) phi -= 2 * Math.PI;
    while (phi <= -Math.PI) phi += 2 * Math.PI;
    const center = [0, 1, 2].map(i => face.reduce((s, c) => s + c.p[i], 0) / face.length);
    const cos = Math.cos(phi), sin = Math.sin(phi);
    const turned = face.map(c => {
        const p = c.p.slice();
        const du = c.p[u] - center[u], dw = c.p[w] - center[w];
        p[u] = center[u] + du * cos - dw * sin;
        p[w] = center[w] + du * sin + dw * cos;
        return { p, uv: c.uv };
    });
    turned.mtl = face.mtl;
    turned.obj = face.obj;
    const origin = center.map((x, i) => Math.round((x * 16 * scale + offset[i]) * 10000) / 10000);
    return { face: turned, rotation: { origin, axis: 'xyz'[a], angle: Math.round(-phi * 180 / Math.PI * 10000) / 10000 } };
}
/**
 * Face inclinada em mais de um eixo: o giro que leva a normal e a primeira aresta aos eixos mais próximos, e o
 * elemento leva o giro de volta como ângulos de Euler ({@code x}, {@code y}, {@code z}: a 26.4 monta
 * {@code rotationZYX}, R = Rz·Ry·Rx).
 */
function objUnslopeFree(face, n, scale, offset) {
    const len = Math.hypot(...n);
    const nn = n.map(x => x / len);
    const e = face[1].p.map((x, i) => x - face[0].p[i]);
    const d = e[0] * nn[0] + e[1] * nn[1] + e[2] * nn[2];
    let t = e.map((x, i) => x - d * nn[i]);
    const tl = Math.hypot(...t);
    t = t.map(x => x / tl);
    const cross = (p, q) => [p[1] * q[2] - p[2] * q[1], p[2] * q[0] - p[0] * q[2], p[0] * q[1] - p[1] * q[0]];
    const b = cross(nn, t);
    const unit = (i, s) => [0, 1, 2].map(j => j === i ? s : 0);
    const k = [0, 1, 2].reduce((best, i) => Math.abs(nn[i]) > Math.abs(nn[best]) ? i : best, 0);
    const N = unit(k, Math.sign(nn[k]));
    const j = [0, 1, 2].filter(i => i !== k).reduce((best, i) => Math.abs(t[i]) > Math.abs(t[best]) ? i : best);
    const T = unit(j, Math.sign(t[j]));
    const B = cross(N, T);
    // R leva (T, N, B) a (t, n, b)
    const R = [0, 1, 2].map(r => [0, 1, 2].map(c => t[r] * T[c] + nn[r] * N[c] + b[r] * B[c]));
    const center = [0, 1, 2].map(i => face.reduce((s, c) => s + c.p[i], 0) / face.length);
    const turned = face.map(c => {
        const v = c.p.map((x, i) => x - center[i]);
        return { p: [0, 1, 2].map(col => center[col] + R[0][col] * v[0] + R[1][col] * v[1] + R[2][col] * v[2]), uv: c.uv };
    });
    turned.mtl = face.mtl;
    turned.obj = face.obj;
    const beta = Math.asin(Math.max(-1, Math.min(1, -R[2][0])));
    let alpha, gamma;
    if (Math.abs(Math.cos(beta)) > 1e-6) {
        alpha = Math.atan2(R[2][1], R[2][2]);
        gamma = Math.atan2(R[1][0], R[0][0]);
    } else {
        alpha = 0;
        gamma = Math.atan2(-R[0][1], R[1][1]);
    }
    const deg = x => Math.round(x * 180 / Math.PI * 10000) / 10000;
    const origin = center.map((x, i) => Math.round((x * 16 * scale + offset[i]) * 10000) / 10000);
    return { face: turned, rotation: { origin, x: deg(alpha), y: deg(beta), z: deg(gamma) } };
}
// cantos de cada face na ordem do FaceInfo da 26.4 (0 = mínimo, 1 = máximo, por eixo x, y, z)
const FACE_CORNERS = {
    down: [[0, 0, 1], [0, 0, 0], [1, 0, 0], [1, 0, 1]], up: [[0, 1, 0], [0, 1, 1], [1, 1, 1], [1, 1, 0]],
    north: [[1, 1, 0], [1, 0, 0], [0, 0, 0], [0, 1, 0]], south: [[0, 1, 1], [0, 0, 1], [1, 0, 1], [1, 1, 1]],
    west: [[0, 1, 0], [0, 0, 0], [0, 0, 1], [0, 1, 1]], east: [[1, 1, 1], [1, 0, 1], [1, 0, 0], [1, 1, 0]],
};
/**
 * Faces retas de um .obj como elementos achatados de modelo de bloco. {@code cell}: só o pedaço entre y = cell e
 * cell + 1, com y contado a partir dali; nulo para a malha inteira. {@code scale}/{@code offset} em pixels (item).
 */
/**
 * {@code loose}: para o item de uma malha grande vista de longe — polígono de mais cantos vira leque de quadriláteros,
 * toda face torta gira de volta pelo giro livre, e o que não for retângulo vira o retângulo que o cobre (conta em
 * {@code loose.count}).
 */
function objElements(faces, cell, scale = 1, offset = [0, 0, 0], byMaterial = false, unslope = false, loose = null) {
    const elements = [];
    for (const face of faces) {
        if (!loose || face.length === 4) { objElement(elements, face, cell, scale, offset, byMaterial, unslope, loose); continue; }
        for (let i = 1; i + 1 < face.length; i += 2) {
            const quad = [0, i, i + 1, Math.min(i + 2, face.length - 1)].map(c => face[c]);
            quad.mtl = face.mtl;
            quad.obj = face.obj;
            objElement(elements, quad, cell, scale, offset, byMaterial, unslope, loose);
        }
    }
    return elements;
}
function objElement(elements, face, cell, scale, offset, byMaterial, unslope, loose) {
    {
        if (face.length !== 4) throw new Error('face do .obj sem quatro cantos');
        if (loose) {
            // triângulo (canto repetido): o canto que sobra fecha o retângulo pelo outro lado
            const same = (a, b) => a.p.every((x, i) => Math.abs(x - b.p[i]) < 1e-6);
            if (same(face[2], face[3]) || same(face[3], face[0])) {
                const [a, b, c] = face;
                const d = { p: a.p.map((x, i) => x + c.p[i] - b.p[i]), uv: a.uv.map((x, i) => x + c.uv[i] - b.uv[i]) };
                const fixed = [a, b, c, d];
                fixed.mtl = face.mtl;
                fixed.obj = face.obj;
                face = fixed;
                loose.count++;
            }
        }
        let rotation = null;
        if (unslope && (objSloped(face) || objSkewed(face))) {
            if (cell != null) throw new Error('face inclinada num bloco de vários andares');
            ({ face, rotation } = loose ? objUnslopeFree(face, objNormal(face), scale, offset) : objUnslope(face, scale, offset));
        }
        const [p0, p1, p2] = face.map(c => c.p);
        const e1 = p1.map((x, i) => x - p0[i]), e2 = p2.map((x, i) => x - p0[i]);
        const n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]];
        const k = [0, 1, 2].reduce((best, i) => Math.abs(n[i]) > Math.abs(n[best]) ? i : best, 0);
        if ([0, 1, 2].some(i => i !== k && Math.abs(n[i]) > OBJ_EPS * Math.abs(n[k]))) throw new Error('face inclinada no .obj');
        const dir = [['west', 'east'], ['down', 'up'], ['north', 'south']][k][n[k] > 0 ? 1 : 0];
        const [a, b] = [0, 1, 2].filter(i => i !== k);
        // u e v como função afim das duas coordenadas do plano
        const solve = sel => {
            const d1 = [face[1].p[a] - face[0].p[a], face[1].p[b] - face[0].p[b], sel(face[1]) - sel(face[0])];
            const d2 = [face[2].p[a] - face[0].p[a], face[2].p[b] - face[0].p[b], sel(face[2]) - sel(face[0])];
            const det = d1[0] * d2[1] - d1[1] * d2[0];
            const ca = (d1[2] * d2[1] - d1[1] * d2[2]) / det, cb = (d1[0] * d2[2] - d1[2] * d2[0]) / det;
            return pt => sel(face[0]) + ca * (pt[a] - face[0].p[a]) + cb * (pt[b] - face[0].p[b]);
        };
        const U = solve(c => c.uv[0]), V = solve(c => c.uv[1]);
        const lo = [0, 0, 0], hi = [0, 0, 0];
        for (const i of [0, 1, 2]) { lo[i] = Math.min(...face.map(c => c.p[i])); hi[i] = Math.max(...face.map(c => c.p[i])); }
        if (rotation) lo[k] = hi[k] = (lo[k] + hi[k]) / 2; // o giro deixa resto de ponto flutuante na espessura
        let base = 0;
        if (cell != null) {
            if (k === 1) {
                const owner = n[1] > 0 ? Math.ceil(lo[1] - OBJ_EPS) - 1 : Math.floor(lo[1] + OBJ_EPS);
                if (owner !== cell) return;
            } else {
                lo[1] = Math.max(lo[1], cell);
                hi[1] = Math.min(hi[1], cell + 1);
                if (hi[1] - lo[1] < OBJ_EPS) return;
            }
            base = cell;
        }
        const px = (pt, i) => Math.round(((pt - (i === 1 ? base : 0)) * 16 * scale + offset[i]) * 10000) / 10000;
        const from = [0, 1, 2].map(i => px(lo[i], i)), to = [0, 1, 2].map(i => px(hi[i], i));
        const corners = FACE_CORNERS[dir].map(c => c.map((m, i) => m ? hi[i] : lo[i]));
        const uv = corners.map(pt => [U(pt) * 16, V(pt) * 16]);
        const near = (x, y) => Math.abs(x - y) < 1e-3;
        let found = null;
        for (let shift = 0; shift < 4 && !found; shift++) {
            const at = j => uv[(j - shift + 4) % 4];
            if (near(at(0)[0], at(1)[0]) && near(at(2)[0], at(3)[0]) && near(at(0)[1], at(3)[1]) && near(at(1)[1], at(2)[1])) {
                found = { uv: [at(0)[0], at(0)[1], at(2)[0], at(2)[1]].map(x => Math.round(x * 10000) / 10000), rotation: shift * 90 };
            }
        }
        if (!found && loose) {
            // trapézio: o retângulo que o cobre, com a orientação de UV que menos torce
            let best = null;
            for (let shift = 0; shift < 4; shift++) {
                const at = j => uv[(j - shift + 4) % 4];
                const err = Math.abs(at(0)[0] - at(1)[0]) + Math.abs(at(2)[0] - at(3)[0]) + Math.abs(at(0)[1] - at(3)[1]) + Math.abs(at(1)[1] - at(2)[1]);
                if (!best || err < best.err) best = { err, uv: [at(0)[0], at(0)[1], at(2)[0], at(2)[1]].map(x => Math.round(x * 10000) / 10000), rotation: shift * 90 };
            }
            found = best;
            loose.count++;
        }
        // o retângulo que cobre um trapézio estica a textura um pouco além da imagem: a 26.4 recusa o modelo inteiro
        if (found && loose) found.uv = found.uv.map(x => Math.max(0, Math.min(16, x)));
        if (!found) throw new Error('UV que não cabe num retângulo no .obj: ' + JSON.stringify(face.map(c => [c.p.map(x => +x.toFixed(4)), c.uv])) + ' ' + JSON.stringify(uv));
        elements.push({ from, to, ...(rotation ? { rotation } : {}),
            faces: { [dir]: { texture: byMaterial ? `#${face.mtl}` : '#texture', uv: found.uv, ...(found.rotation ? { rotation: found.rotation } : {}) } } });
    }
}
/** Bloco de três de altura com a malha do IE: um modelo por andar, o item com a malha inteira pela metade. */
/**
 * Esteiras: a base com a frente para o norte (z 0), girada pelo estado; as paredes à parte, ligadas pelo estado
 * (somem do lado em que outra esteira entra); a rampa de subida e a de descida com as duas paredes; na de redstone, o
 * painel da malha conveyor_redstone.obj.ie e a lâmpada acesa quando anda. O item é a esteira com as duas paredes.
 */
const CONVEYOR_Y = { north: 0, east: 90, south: 180, west: 270 };
const RAMP = 16 * Math.SQRT2;
/** As peças das esteiras: a correia de 2 px, os cantos e as paredes de 1 px. */
function conveyorKit() {
    const t = rel => `${NS}:block/steelworks/${rel}`;
    const textures = (belt, dyed) => ({ belt: t(belt), side: t('conveyor/casing_side'), casing: t('conveyor/casing_full'),
        ...(dyed ? { colour: t('conveyor/colour') } : {}), particle: t('conveyor/casing_full') });
    const box = (from, to, faces, rotation) => ({ from, to, faces, ...(rotation ? { rotation } : {}) });
    const casing = (uv, extra = {}) => ({ texture: '#casing', uv, ...extra });
    const belt = (from, to, rotation) => box(from, to, {
        up: { texture: '#belt', uv: [0, 16, 16, 0] }, down: { texture: '#belt', uv: [0, 0, 16, 16] },
        north: { texture: '#belt', uv: [0, 0, 16, 2] }, south: { texture: '#belt', uv: [0, 14, 16, 16] },
        west: { texture: '#side', uv: [0, 0, 2, 16], rotation: 90 }, east: { texture: '#side', uv: [0, 0, 2, 16], rotation: 90 } }, rotation);
    // tingida ({@code getBaseConveyor} com a cor): o topo de cantos e trilhos vira a coluna das faixas da colour.png, com tinta
    const stripe = x => ({ texture: '#colour', uv: [x, 0, x + 1, 16], tintindex: 0 });
    const post = (x, z, dyed) => box([x, 2, z], [x + 1, 3, z + 1], Object.fromEntries(['up', 'north', 'south', 'west', 'east']
        .map(f => [f, f === 'up' && dyed ? stripe(x) : casing([0, 0, 1, 1])])));
    const rail = (x, z0, z1, rotation, dyed) => box([x, 2, z0], [x + 1, 3, z1], { up: dyed ? stripe(x) : casing([0, 0, 1, 16]), west: casing([0, 0, 16, 1]),
        east: casing([0, 0, 16, 1]), north: casing([0, 0, 1, 1]), south: casing([0, 0, 1, 1]) }, rotation);
    const DYED = [['', false], ['_dyed', true]];
    return { t, textures, box, casing, belt, post, rail, DYED };
}
function conveyorModels(id, def) {
    for (const tex of [def.belt, def.off, 'conveyor/casing_side', 'conveyor/casing_full', 'conveyor/colour', def.panel && 'conveyor/redstone'].filter(Boolean)) copyTexture('block', tex);
    const { t, textures, belt, post, rail, DYED } = conveyorKit();
    const flat = dyed => [belt([0, 0, 0], [16, 2, 16]), post(0, 0, dyed), post(15, 0, dyed), post(0, 15, dyed), post(15, 15, dyed)];
    const walls = dyed => ({ left: rail(0, 1, 15, null, dyed), right: rail(15, 1, 15, null, dyed) });
    const parent = 'minecraft:block/block';
    for (const [suffix, dyed] of DYED) {
        model(`${id}${suffix}`, { parent, textures: textures(def.belt, dyed), elements: flat(dyed) });
        if (def.off) model(`${id}_off${suffix}`, { parent, textures: textures(def.off, dyed), elements: flat(dyed) });
        for (const side of ['left', 'right']) model(`conveyor_wall_${side}${suffix}`, { parent, textures: textures(def.belt, dyed), elements: [walls(dyed)[side]] });
    }
    model(`${id}_inventory`, { parent, textures: textures(def.belt), elements: [...flat(false), walls(false).left, walls(false).right] });
    // rampas: a de subida pivota na ponta de trás (z 16) e sobe para a frente; a de descida pivota na frente
    const up = { origin: [8, 0, 16], axis: 'x', angle: 45 };
    const down = { origin: [8, 0, 0], axis: 'x', angle: -45 };
    if (!def.panel) {
        for (const [suffix, dyed] of DYED) {
            model(`${id}_up${suffix}`, { parent, textures: textures(def.belt, dyed), elements: [belt([0, 0, 16 - RAMP], [16, 2, 16], up),
                rail(0, 16 - RAMP, 16, up, dyed), rail(15, 16 - RAMP, 16, up, dyed)] });
            model(`${id}_down${suffix}`, { parent, textures: textures(def.belt, dyed), elements: [belt([0, 0, 0], [16, 2, RAMP], down),
                rail(0, 0, RAMP, down, dyed), rail(15, 0, RAMP, down, dyed)] });
        }
    }
    const multipart = [];
    for (const [facing, y] of Object.entries(CONVEYOR_Y)) {
        const rot = y ? { y } : {};
        for (const [suffix, dyed] of DYED) {
            const d = String(dyed);
            if (def.off) {
                for (const powered of [false, true]) multipart.push({ when: { facing, powered: String(powered), dyed: d },
                    apply: { model: `${NS}:block/${id}${powered ? '_off' : ''}${suffix}`, ...rot } });
            } else {
                multipart.push({ when: { facing, slope: 'horizontal', dyed: d }, apply: { model: `${NS}:block/${id}${suffix}`, ...rot } });
                for (const slope of ['up', 'down']) multipart.push({ when: { facing, slope, dyed: d }, apply: { model: `${NS}:block/${id}_${slope}${suffix}`, ...rot } });
            }
            for (const side of ['left', 'right']) multipart.push({ when: def.off ? { facing, [`wall_${side}`]: 'true', dyed: d }
                : { facing, slope: 'horizontal', [`wall_${side}`]: 'true', dyed: d }, apply: { model: `${NS}:block/conveyor_wall_${side}${suffix}`, ...rot } });
        }
        if (def.panel) {
            // o painel da malha fica à direita (x 13–16) com a frente para o norte; do outro lado, meia-volta
            for (const right of [true, false]) {
                const py = (y + (right ? 0 : 180)) % 360;
                const prot = py ? { y: py } : {};
                multipart.push({ when: { facing, panel_right: String(right) }, apply: { model: `${NS}:block/${id}_panel`, ...prot } });
                multipart.push({ when: { facing, panel_right: String(right), powered: 'false' }, apply: { model: `${NS}:block/${id}_lamp`, ...prot } });
            }
        }
    }
    if (def.panel) {
        const faces = readObj(path.join(IEA, 'models/block', 'conveyor_redstone.obj.ie'));
        for (const part of ['panel', 'lamp']) {
            model(`${id}_${part}`, { parent, textures: { panel: t('conveyor/redstone'), particle: t('conveyor/redstone') },
                elements: objElements(faces.filter(f => f.obj === part), null, 1, [0, 0, 0], true) });
        }
    }
    blockstate(id, { multipart });
    if (def.panel) itemDef(id, `${NS}:block/${id}_inventory`);
    else coverItemDef(id, `${NS}:block/${id}_inventory`, false);
}
/**
 * Gira um elemento como o x: 270 do estado — (x, y, z) → (x, 16 − z, y) — com as faces junto: a de cima vira a do sul,
 * a de baixo a do norte (meia-volta), a do norte a de cima (meia-volta), a do sul a de baixo; leste e oeste giram um
 * quarto. A correia deitada fica de pé na face norte, andando para cima.
 */
function standUp(el) {
    const FACE = { up: ['south', 0], south: ['down', 0], down: ['north', 180], north: ['up', 180], east: ['east', 270], west: ['west', 90] };
    const faces = {};
    for (const [dir, f] of Object.entries(el.faces)) {
        const [to, turn] = FACE[dir];
        const { rotation: old, ...rest } = f;
        const rotation = ((old ?? 0) + turn) % 360;
        faces[to] = { ...rest, ...(rotation ? { rotation } : {}) };
    }
    return { from: [el.from[0], 16 - el.to[2], el.from[1]], to: [el.to[0], 16 - el.from[2], el.to[1]], faces };
}
/**
 * Esteira vertical ({@code VerticalConveyorRender}): a esteira comum com as duas paredes, de pé na face da frente; com
 * o pedaço de baixo, a esteira comum de 14 px (z 2–16) com só os cantos de trás ({@code getBaseConveyor(.., 0.875, ..,
 * {true, false})}) e as paredes dela pelo estado.
 */
function conveyorVerticalModels(id, def) {
    for (const tex of [def.belt, 'conveyor/conveyor', 'conveyor/casing_side', 'conveyor/casing_full', 'conveyor/colour']) copyTexture('block', tex);
    const { textures, belt, post, rail, DYED } = conveyorKit();
    const parent = 'minecraft:block/block';
    for (const [suffix, dyed] of DYED) {
        const standing = [belt([0, 0, 0], [16, 2, 16]), post(0, 0, dyed), post(15, 0, dyed), post(0, 15, dyed), post(15, 15, dyed),
            rail(0, 1, 15, null, dyed), rail(15, 1, 15, null, dyed)];
        model(`${id}${suffix}`, { parent, textures: textures(def.belt, dyed), elements: standing.map(standUp) });
        const bottom = belt([0, 0, 2], [16, 2, 16]);
        bottom.faces.up.uv = [0, 14, 16, 0];
        bottom.faces.down.uv = [0, 0, 16, 14];
        for (const side of ['west', 'east']) bottom.faces[side].uv = [0, 0, 2, 14];
        model(`${id}_bottom${suffix}`, { parent, textures: textures('conveyor/conveyor', dyed), elements: [bottom, post(0, 15, dyed), post(15, 15, dyed)] });
        for (const side of ['left', 'right']) {
            model(`${id}_wall_${side}${suffix}`, { parent, textures: textures('conveyor/conveyor', dyed), elements: [rail(side === 'left' ? 0 : 15, 3, 15, null, dyed)] });
        }
    }
    const multipart = [];
    for (const [facing, y] of Object.entries(CONVEYOR_Y)) {
        const rot = y ? { y } : {};
        for (const [suffix, dyed] of DYED) {
            const d = String(dyed);
            multipart.push({ when: { facing, dyed: d }, apply: { model: `${NS}:block/${id}${suffix}`, ...rot } });
            multipart.push({ when: { facing, bottom: 'true', dyed: d }, apply: { model: `${NS}:block/${id}_bottom${suffix}`, ...rot } });
            for (const side of ['left', 'right']) multipart.push({ when: { facing, bottom: 'true', [`wall_${side}`]: 'true', dyed: d },
                apply: { model: `${NS}:block/${id}_wall_${side}${suffix}`, ...rot } });
        }
    }
    blockstate(id, { multipart });
    coverItemDef(id, `${NS}:block/${id}`, true);
}
/**
 * Esteira divisora ({@code SplitConveyorRender}): a esteira comum sem paredes e, 1 px acima da correia, a cunha que
 * o IE desenha recortando a split_wall — aqui, as fileiras opacas dela, com a base na frente e a ponta no meio.
 */
function conveyorSplitterModels(id, def) {
    for (const tex of [def.belt, 'conveyor/split_wall', 'conveyor/casing_side', 'conveyor/casing_full', 'conveyor/colour']) copyTexture('block', tex);
    const { t, textures, box, belt, post, DYED } = conveyorKit();
    const wall = (uv) => ({ texture: '#wall', uv });
    const wedge = [[1, 15, 0, 1], [3, 13, 1, 2], [5, 11, 2, 3], [6, 10, 3, 5], [7, 9, 5, 8]].map(([x1, x2, z1, z2]) => box([x1, 2, z1], [x2, 3, z2], {
        up: wall([x1, 16 - z1, x2, 16 - z2]), north: wall([x1, 15, x2, 16]), south: wall([x1, 15, x2, 16]),
        west: wall([0, 15, z2 - z1, 16]), east: wall([0, 15, z2 - z1, 16]) }));
    for (const [suffix, dyed] of DYED) model(`${id}${suffix}`, { parent: 'minecraft:block/block', textures: { ...textures(def.belt, dyed), wall: t('conveyor/split_wall') },
        elements: [belt([0, 0, 0], [16, 2, 16]), post(0, 0, dyed), post(15, 0, dyed), post(0, 15, dyed), post(15, 15, dyed), ...wedge] });
    blockstate(id, { multipart: Object.entries(CONVEYOR_Y).flatMap(([facing, y]) => DYED.map(([suffix, dyed]) =>
        ({ when: { facing, dyed: String(dyed) }, apply: { model: `${NS}:block/${id}${suffix}`, ...(y ? { y } : {}) } }))) });
    coverItemDef(id, `${NS}:block/${id}`, false);
}
/**
 * Gira um elemento meia-volta em y — (x, z) → (16 − x, 16 − z) —: norte e sul trocam, leste e oeste trocam, e as faces
 * de cima e de baixo giram meia-volta.
 */
function turnAround(el) {
    const SWAP = { north: 'south', south: 'north', east: 'west', west: 'east', up: 'up', down: 'down' };
    const faces = {};
    for (const [dir, f] of Object.entries(el.faces)) {
        if (dir === 'up' || dir === 'down') {
            const { rotation: old, ...rest } = f;
            const rotation = ((old ?? 0) + 180) % 360;
            faces[dir] = { ...rest, ...(rotation ? { rotation } : {}) };
        } else faces[SWAP[dir]] = f;
    }
    return { from: [16 - el.to[0], el.from[1], 16 - el.to[2]], to: [16 - el.from[0], el.to[1], 16 - el.from[2]], faces };
}
/**
 * Esteira extratora ({@code ExtractConveyorRender}): a esteira comum (sem a parede do lado do braço) e o braço, desenhado
 * com o lado de onde puxa para o norte e girado pelo estado: dois pilares e a barra de cima (aço nas faces de frente e de
 * trás, a base da mesa giratória nas outras), o painel tirado da textura da montadora e as cinco tiras da cortina; com
 * o braço entrando no vizinho ({@code extension}, 1 a 4 px), o pedaço de correia que vai junto.
 */
function conveyorExtractModels(id, def) {
    for (const tex of [def.belt, 'conveyor/casing_side', 'conveyor/casing_full', 'conveyor/colour']) copyTexture('block', tex);
    const { t, textures, box, belt, post, rail, DYED } = conveyorKit();
    const parent = 'minecraft:block/block';
    const flatOf = dyed => [belt([0, 0, 0], [16, 2, 16]), post(0, 0, dyed), post(15, 0, dyed), post(0, 15, dyed), post(15, 15, dyed)];
    const flat = flatOf(false);
    for (const [suffix, dyed] of DYED) model(`${id}${suffix}`, { parent, textures: textures(def.belt, dyed), elements: flatOf(dyed) });
    const armTextures = { ...textures(def.belt), steel: t('metal/storage_steel'), turntable: t('wooden_device/turntable_bottom'),
        assembler: t('multiblocks/assembler'), curtain: t('stripcurtain'), particle: t('conveyor/casing_full') };
    // um bloco com o lado de puxar para o norte; z cresce para dentro da esteira, e o braço recua e px para dentro do vizinho
    const arm = e => {
        const casing = ([x1, y1, z1], [x2, y2, z2]) => {
            const za = z1 + e, zb = z2 + e; // as coordenadas antes do recuo, para o UV não sair da textura
            return box([x1, y1, z1 - e], [x2, y2, z2 - e], {
                north: { texture: '#steel', uv: [16 - x2, 16 - y2, 16 - x1, 16 - y1] }, south: { texture: '#steel', uv: [x1, 16 - y2, x2, 16 - y1] },
                west: { texture: '#turntable', uv: [za, 16 - y2, zb, 16 - y1] }, east: { texture: '#turntable', uv: [16 - zb, 16 - y2, 16 - za, 16 - y1] },
                up: { texture: '#turntable', uv: [x1, za, x2, zb] }, down: { texture: '#turntable', uv: [x1, 16 - zb, x2, 16 - za] } });
        };
        const parts = [casing([1, 2, 0], [3, 12, 6]), casing([13, 2, 0], [15, 12, 6]), casing([3, 10, 0], [13, 12, 6]),
            box([3, 2, 0.5 - e], [13, 10, 1 - e], { north: { texture: '#assembler', uv: [15.25, 13.25, 12.75, 15.25] },
                south: { texture: '#assembler', uv: [12.75, 13.25, 15.25, 15.25] } })];
        for (let i = 0; i < 5; i++) {
            const x1 = 3.25 + 2 * i, x2 = 4.75 + 2 * i;
            const curtain = uv => ({ texture: '#curtain', uv });
            parts.push(box([x1, 3, 1.5 - e], [x2, 10, 2 - e], { north: curtain([16 - x2, 6, 16 - x1, 13]), south: curtain([x1, 6, x2, 13]),
                west: curtain([1.5, 6, 2, 13]), east: curtain([14, 6, 14.5, 13]), up: curtain([x1, 1.5, x2, 2]), down: curtain([x1, 14, x2, 14.5]) }));
        }
        if (e > 0) {
            parts.push(box([1, 0, -e], [15, 2, 0], { up: { texture: '#belt', uv: [15, 16 - e, 1, 16] }, down: { texture: '#belt', uv: [15, e, 1, 0] },
                north: { texture: '#steel', uv: [1, 14, 15, 16] }, west: { texture: '#turntable', uv: [0, 14, e, 16] },
                east: { texture: '#turntable', uv: [16 - e, 14, 16, 16] } }));
        }
        return parts;
    };
    for (let e = 0; e <= 4; e++) model(`${id}_arm_${e}`, { parent, textures: armTextures, elements: arm(e) });
    model(`${id}_inventory`, { parent, textures: armTextures, elements: [...flat, rail(0, 1, 15), rail(15, 1, 15), ...arm(0).map(turnAround)] });
    const multipart = [];
    const DIRS = ['north', 'east', 'south', 'west'];
    const EXTRACT = { clockwise_90: 1, 180: 2, counterclockwise_90: 3 };
    for (const [facing, y] of Object.entries(CONVEYOR_Y)) {
        const rot = y ? { y } : {};
        for (const [suffix, dyed] of DYED) {
            multipart.push({ when: { facing, dyed: String(dyed) }, apply: { model: `${NS}:block/${id}${suffix}`, ...rot } });
            for (const side of ['left', 'right']) multipart.push({ when: { facing, [`wall_${side}`]: 'true', dyed: String(dyed) },
                apply: { model: `${NS}:block/conveyor_wall_${side}${suffix}`, ...rot } });
        }
        for (const [extract, quarter] of Object.entries(EXTRACT)) {
            const towards = DIRS[(DIRS.indexOf(facing) + quarter) % 4];
            const ay = CONVEYOR_Y[towards];
            for (let e = 0; e <= 4; e++) multipart.push({ when: { facing, extract, extension: String(e) },
                apply: { model: `${NS}:block/${id}_arm_${e}`, ...(ay ? { y: ay } : {}) } });
        }
    }
    blockstate(id, { multipart });
    coverItemDef(id, `${NS}:block/${id}_inventory`, false);
}
/**
 * Redoma de cultivo: os três andares não têm malha no bloco (a block entity desenha tudo: a terra muda com o solo e o
 * vidro é translúcido); o item leva a malha inteira, com o vidro numa textura forçada a translúcida e a terra na
 * madeira tratada da malha do IE.
 */
function clocheModels(id) {
    const faces = readObj(path.join(IEA, 'models/block/metal_device/cloche.obj.ie'));
    copyTexture('block', 'metal_device/cloche');
    const texture = `${NS}:block/steelworks/metal_device/cloche`;
    model(id, { textures: { particle: texture } });
    const variants = {};
    for (let part = 0; part < 3; part++) for (const facing of ['north', 'east', 'south', 'west']) {
        variants[`facing=${facing},part=${part}`] = { model: `${NS}:block/${id}` };
    }
    blockstate(id, { variants });
    for (const face of faces) if (face.obj === 'glass') face.mtl = 'glass';
    model(`${id}/inventory`, { parent: 'minecraft:block/block', textures: { particle: texture, cloche: texture,
        glass: { force_translucent: true, sprite: texture }, farmland: `${NS}:block/steelworks/wooden_decoration/treated_wood_vertical` },
        elements: objElements(faces, null, 0.5, [4, -4, 4], true, true, { count: 0 }) });
    itemDef(id, `${NS}:block/${id}/inventory`);
}
function objTallModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', `${def.obj}.obj`));
    copyTexture('block', def.tex);
    const texture = `${NS}:block/steelworks/${def.tex}`;
    const variants = {};
    for (let part = 0; part < 3; part++) {
        model(`${id}/part${part}`, { textures: { particle: texture, texture }, elements: objElements(faces, part) });
        for (const [facing, rot] of Object.entries(IE_FACING_Y)) for (const active of [false, true]) {
            variants[`active=${active},facing=${facing},part=${part}`] = { model: `${NS}:block/${id}/part${part}`, ...(rot ? { y: rot } : {}) };
        }
    }
    blockstate(id, { variants });
    model(`${id}/inventory`, { parent: 'minecraft:block/block', textures: { particle: texture, texture },
        elements: objElements(faces, null, 0.5, [4, -4, 4]) });
    itemDef(id, `${NS}:block/${id}/inventory`);
}
/**
 * Transformador de fios: três andares com a malha do IE, e outros três com ela espelhada em x (o {@code mirror} do IE),
 * para quando o fio da tensão maior entra pelo outro lado. Giro de cada estado como no IE (a base olha para o sul).
 */
/**
 * Transformador de corrente: a malha do IE vai de y -1 a 0,8125 (o {@code basic_split} a reparte entre o bloco de cima,
 * onde está a origem, e o de baixo); aqui uma metade por modelo, giradas pelo estado como as do IE.
 */
function currentTransformerModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', `${def.obj}.obj`));
    copyTexture('block', def.tex);
    const texture = `${NS}:block/steelworks/${def.tex}`;
    const ieStates = readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants;
    const variants = {};
    for (const dummy of [false, true]) {
        const name = `${id}/${dummy ? 'upper' : 'lower'}`;
        model(name, { textures: { particle: texture, texture }, elements: objElements(faces, dummy ? 0 : -1) });
        for (const facing of ['north', 'east', 'south', 'west']) {
            const y = ieStates[`facing=${facing}`].y;
            variants[`dummy=${dummy},facing=${facing}`] = { model: `${NS}:block/${name}`, ...(y ? { y } : {}) };
        }
    }
    blockstate(id, { variants });
    model(`${id}/inventory`, { parent: 'minecraft:block/block', textures: { particle: texture, texture },
        elements: objElements(faces, null, 0.5, [4, 8, 4]) });
    itemDef(id, `${NS}:block/${id}/inventory`);
}

/** Transformador de poste: a malha do IE num modelo, girado pelo estado como o do IE; o saque é o transformador. */
function postTransformerModels(id, def) {
    copyTexture('block', def.tex);
    const texture = `${NS}:block/steelworks/${def.tex}`;
    model(id, { textures: { particle: texture, texture }, elements: objElements(readObj(path.join(IEA, 'models/block', `${def.obj}.obj`)), null) });
    const variants = {};
    for (const [key, v] of Object.entries(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) {
        variants[key] = { model: `${NS}:block/${id}`, ...(v.y ? { y: v.y } : {}) };
    }
    blockstate(id, { variants });
    loot(id, [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item', name: `${NS}:transformer` }], rolls: 1 }]);
}

function transformerModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', `${def.obj}.obj`));
    // espelhar inverte a ordem dos cantos, senão a face apontaria para dentro
    const mirroredFaces = faces.map(f => {
        const m = f.map(c => ({ p: [1 - c.p[0], c.p[1], c.p[2]], uv: c.uv })).reverse();
        m.mtl = f.mtl;
        m.obj = f.obj;
        return m;
    });
    copyTexture('block', def.tex);
    const texture = `${NS}:block/steelworks/${def.tex}`;
    const ieStates = readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants;
    const variants = {};
    for (let part = 0; part < 3; part++) for (const mirrored of [false, true]) {
        const name = `${id}/part${part}${mirrored ? '_mirrored' : ''}`;
        model(name, { textures: { particle: texture, texture }, elements: objElements(mirrored ? mirroredFaces : faces, part) });
        for (const facing of ['north', 'east', 'south', 'west']) {
            const y = ieStates[`facing=${facing},mirrored=${mirrored}`].y;
            variants[`facing=${facing},mirrored=${mirrored},part=${part}`] = { model: `${NS}:block/${name}`, ...(y ? { y } : {}) };
        }
    }
    blockstate(id, { variants });
    model(`${id}/inventory`, { parent: 'minecraft:block/block', textures: { particle: texture, texture },
        elements: objElements(faces, null, 0.5, [4, -4, 4]) });
    itemDef(id, `${NS}:block/${id}/inventory`);
}

/**
 * Disjuntores: a malha do IE num modelo por giro (o {@code rotation} do IE gira a malha em volta da normal da parede,
 * antes do estado) e por estado da alavanca. Os estados giram como os do IE; o item é a malha desligada.
 */
function breakerModels(id, def) {
    copyTexture('block', def.tex);
    const sprite = `${NS}:block/steelworks/${def.tex}`;
    const textures = { particle: sprite, texture: sprite };
    const ieStates = readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants;
    const variants = {};
    const names = {};
    for (const [active, obj] of Object.entries(def.objs)) {
        const faces = readObj(path.join(IEA, 'models/block', `${obj}.obj.ie`));
        for (let r = 0; r < 4; r++) {
            const name = `${id}/${obj.split('/').pop()}_${r}`;
            if (!names[name]) {
                names[name] = true;
                // giro de mão direita em y de r quartos de volta, em volta do centro ({@code rotateXYZ(0, π/2·r, 0)})
                const turned = faces.map(f => {
                    const m = f.map(c => {
                        let dx = c.p[0] - 0.5, dz = c.p[2] - 0.5;
                        for (let i = 0; i < r; i++) [dx, dz] = [dz, -dx];
                        return { p: [0.5 + dx, c.p[1], 0.5 + dz], uv: c.uv };
                    });
                    m.mtl = f.mtl;
                    m.obj = f.obj;
                    return m;
                });
                model(name, { parent: 'minecraft:block/block', textures, elements: objElements(turned, null, 1, [0, 0, 0], false, true) });
            }
            for (const facing of ['down', 'up', 'north', 'south', 'west', 'east']) {
                const v = ieStates[`active=${active},facing=${facing}`] ?? ieStates[`facing=${facing}`];
                variants[`active=${active},facing=${facing},rotation=${r}`] = { model: `${NS}:block/${name}`, ...(v.x ? { x: v.x } : {}), ...(v.y ? { y: v.y } : {}) };
            }
        }
    }
    blockstate(id, { variants });
    const item = readObj(path.join(IEA, 'models/block', `${def.objs.false}.obj.ie`));
    model(`${id}_inventory`, { parent: 'minecraft:block/block', textures, elements: objElements(item, null, 1, [0, 0, 0], false, true),
        display: ieDisplay(def.ieItem) });
    itemDef(id, `${NS}:block/${id}_inventory`);
}

/**
 * Capacitores: cada face com a textura da sua configuração (o {@code conf_sides} do IE, tipo {@code side_top_bottom}),
 * num estado multipart com uma propriedade por face. O item é a configuração de fábrica (entrada em cima). O saque
 * guarda a energia e as configurações das faces.
 */
function capacitorModels(id, def) {
    const FACES = ['north', 'south', 'east', 'west', 'up', 'down'];
    const CONFIGS = ['none', 'in', 'out'];
    const tex = (face, config) => {
        const rel = `${def.base}_${face === 'up' ? 'up' : face === 'down' ? 'down' : 'side'}_${config}`;
        copyTexture('block', rel);
        return `${NS}:block/steelworks/${rel}`;
    };
    const multipart = [];
    for (const face of FACES) for (const config of CONFIGS) {
        const t = tex(face, config);
        model(`${id}/${face}_${config}`, { textures: { particle: tex('north', 'none'), texture: t },
            elements: [{ from: [0, 0, 0], to: [16, 16, 16], faces: { [face]: { texture: '#texture', cullface: face } } }] });
        multipart.push({ when: { [face]: config }, apply: { model: `${NS}:block/${id}/${face}_${config}` } });
    }
    blockstate(id, { multipart });
    const side = tex('north', 'none');
    const out = def.allOut ? tex('north', 'out') : side;
    model(`${id}_inventory`, { parent: 'minecraft:block/cube', textures: { particle: side, up: tex('up', def.allOut ? 'out' : 'in'),
        down: tex('down', def.allOut ? 'out' : 'none'), north: out, south: out, east: out, west: out } });
    itemDef(id, `${NS}:block/${id}_inventory`);
    loot(id, [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item', name: `${NS}:${id}`, modifier: [
        { type: 'minecraft:copy_components', source: 'block_entity', include: [`${NS}:stored_energy`] },
        { type: 'minecraft:copy_state', block: `${NS}:${id}`, properties: FACES }] }], rolls: 1 }]);
}

/**
 * Barril ({@code conf_sides} "vertical" do IE): os lados com {@code _side}; em cima e embaixo a textura {@code _up_} da
 * configuração daquele lado (nada, entrada, saída). O item é o barril novo: entrada em cima, saída embaixo.
 */
function barrelModels(id, def) {
    const t = rel => { copyTexture('block', `${def.base}_${rel}`); return `${NS}:block/steelworks/${def.base}_${rel}`; };
    const side = t('side');
    const CONFIGS = ['none', 'in', 'out'];
    model(`${id}/body`, { textures: { particle: side, side }, elements: [{ from: [0, 0, 0], to: [16, 16, 16], faces: {
        north: { texture: '#side', cullface: 'north' }, south: { texture: '#side', cullface: 'south' },
        east: { texture: '#side', cullface: 'east' }, west: { texture: '#side', cullface: 'west' } } }] });
    const multipart = [{ apply: { model: `${NS}:block/${id}/body` } }];
    for (const face of ['up', 'down']) for (const config of CONFIGS) {
        model(`${id}/${face}_${config}`, { textures: { particle: side, texture: t(`up_${config}`) },
            elements: [{ from: [0, 0, 0], to: [16, 16, 16], faces: { [face]: { texture: '#texture', cullface: face } } }] });
        multipart.push({ when: { [face]: config }, apply: { model: `${NS}:block/${id}/${face}_${config}` } });
    }
    blockstate(id, { multipart });
    model(`${id}_inventory`, { parent: 'minecraft:block/cube', textures: { particle: side, up: t('up_in'), down: t('up_out'),
        north: side, south: side, east: side, west: side } });
    itemDef(id, `${NS}:block/${id}_inventory`);
    loot(id, [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item', name: `${NS}:${id}`, modifier: [
        { type: 'minecraft:copy_components', source: 'block_entity', include: [`${NS}:stored_fluid`] }] }], rolls: 1 }]);
}

/**
 * Bomba de fluido ({@code conf_sides} "side_vertical" do IE): a parte de baixo é um cubo em que cada face mostra a
 * configuração dela ({@code _side_} nos lados, {@code _up_} embaixo); em cima, sempre nada, que não se configura. A
 * parte de cima é a malha {@code fluid_pump.obj}; o item, a malha {@code fluid_pump_inv.obj} pela metade.
 */
function fluidPumpModels(id) {
    const t = rel => { copyTexture('block', `metal_device/fluid_pump_${rel}`); return `${NS}:block/steelworks/metal_device/fluid_pump_${rel}`; };
    const top = t('top'), side = t('side_none');
    const face = (name, dir, texture) => model(`${id}/${name}`, { textures: { particle: side, texture },
        elements: [{ from: [0, 0, 0], to: [16, 16, 16], faces: { [dir]: { texture: '#texture', cullface: dir } } }] });
    face('up_none', 'up', t('up_none'));
    const multipart = [{ when: { dummy: 'true' }, apply: { model: `${NS}:block/${id}/top` } },
        { when: { dummy: 'false' }, apply: { model: `${NS}:block/${id}/up_none` } }];
    for (const dir of ['down', 'north', 'south', 'west', 'east']) for (const config of ['none', 'in', 'out']) {
        face(`${dir}_${config}`, dir, t(`${dir === 'down' ? 'up' : 'side'}_${config}`));
        multipart.push({ when: { dummy: 'false', [dir]: config }, apply: { model: `${NS}:block/${id}/${dir}_${config}` } });
    }
    const faces = readObj(path.join(IEA, 'models/block/metal_device/fluid_pump.obj'));
    model(`${id}/top`, { textures: { particle: top, texture: top }, elements: objElements(faces, null, 1, [0, 0, 0], false, true) });
    blockstate(id, { multipart });
    const inventory = readObj(path.join(IEA, 'models/block/metal_device/fluid_pump_inv.obj'));
    model(`${id}/inventory`, { parent: 'minecraft:block/block', textures: { particle: side, top, side, bottom: t('up_none') },
        elements: objElements(inventory, null, 0.5, [4, 0, 4], true, true) });
    itemDef(id, `${NS}:block/${id}/inventory`);
}
/**
 * Saída de fluido ({@code conf_sides} "all_same_texture" do IE): as seis faces com a textura da configuração de cada
 * uma. O item é a de fábrica: entrada em cima, saída nas outras.
 */
function fluidPlacerModels(id) {
    const t = config => { copyTexture('block', `metal_device/fluid_placer_side_${config}`);
        return `${NS}:block/steelworks/metal_device/fluid_placer_side_${config}`; };
    const multipart = [];
    for (const dir of ['down', 'up', 'north', 'south', 'west', 'east']) for (const config of ['none', 'in', 'out']) {
        model(`${id}/${dir}_${config}`, { textures: { particle: t('none'), texture: t(config) },
            elements: [{ from: [0, 0, 0], to: [16, 16, 16], faces: { [dir]: { texture: '#texture', cullface: dir } } }] });
        multipart.push({ when: { [dir]: config }, apply: { model: `${NS}:block/${id}/${dir}_${config}` } });
    }
    blockstate(id, { multipart });
    model(`${id}_inventory`, { parent: 'minecraft:block/cube', textures: { particle: t('none'), up: t('in'), down: t('out'),
        north: t('out'), south: t('out'), east: t('out'), west: t('out') } });
    itemDef(id, `${NS}:block/${id}_inventory`);
}

/**
 * Cano de fluido ({@code PipeCallbacks} do IE): cada lado é nada, liso (cano reto que segue noutro cano igual) ou com
 * flange. As peças da malha e o giro saem das ligações exatamente como no IE; como os giros são de 90°, as faces
 * continuam alinhadas aos eixos e cada combinação vira um modelo comum. O item é o cano ligado nos seis lados.
 */
const PIPE_SIDES = ['down', 'up', 'north', 'south', 'west', 'east'];
function pipeKeyParts(key) {
    const active = d => key[d] !== 'none', coupling = d => key[d] === 'flange';
    const all = (...ds) => ds.every(active), any = (...ds) => ds.some(active);
    const parts = [];
    const ops = [];
    const rot = (angle, x, y, z) => ops.push([angle, x, y, z]);
    const PI = Math.PI;
    const total = PIPE_SIDES.filter(active).length;
    const straightY = all('up', 'down'), straightZ = all('north', 'south'), straightX = all('east', 'west');
    switch (total) {
        case 0: parts.push('center'); break;
        case 1:
            parts.push('stopper');
            if (active('up')) rot(PI, 0, 0, 1);
            else if (active('north')) rot(PI / 2, 1, 0, 0);
            else if (active('south')) rot(-PI / 2, 1, 0, 0);
            else if (active('west')) rot(-PI / 2, 0, 0, 1);
            else if (active('east')) rot(PI / 2, 0, 0, 1);
            parts.push('con_yMin');
            break;
        case 2:
            if (straightY) {
                parts.push('pipe_y');
                if (coupling('down')) parts.push('con_yMin');
                if (coupling('up')) parts.push('con_yMax');
            } else if (straightZ) {
                parts.push('pipe_z');
                if (coupling('north')) parts.push('con_zMin');
                if (coupling('south')) parts.push('con_zMax');
            } else if (straightX) {
                parts.push('pipe_x');
                if (coupling('west')) parts.push('con_xMin');
                if (coupling('east')) parts.push('con_xMax');
            } else {
                parts.push('curve', 'con_yMin', 'con_zMin');
                if (any('up', 'down')) {
                    if (active('west')) rot(PI / 2, 0, 1, 0);
                    else if (active('east')) rot(-PI / 2, 0, 1, 0);
                    else if (active('south')) rot(PI, 0, 1, 0);
                    if (active('up')) rot(PI, 0, 0, 1);
                } else {
                    rot(-PI / 2, 0, 0, 1);
                    if (all('south', 'east')) rot(PI, 1, 0, 0);
                    else if (all('south', 'west')) rot(-PI / 2, 1, 0, 0);
                    else if (all('north', 'east')) rot(PI / 2, 1, 0, 0);
                }
            }
            break;
        case 3:
            if (!straightX && !straightZ && !straightY) {
                parts.push('tcurve', 'con_yMin', 'con_zMin', 'con_xMax');
                if (active('south')) {
                    if (active('west')) rot(PI, 0, 1, 0);
                    else rot(-PI / 2, 0, 1, 0);
                } else if (active('west')) rot(PI / 2, 0, 1, 0);
                if (active('up')) rot(PI / 2, 0, 0, 1);
            } else {
                parts.push('tcross', 'con_yMin', 'con_zMin', 'con_zMax');
                if (straightX) {
                    rot(PI / 2, 0, 1, 0);
                    if (active('north')) rot(PI / 2, 0, 0, 1);
                    else if (active('south')) rot(-PI / 2, 0, 0, 1);
                    else if (active('up')) rot(PI, 0, 0, 1);
                } else if (straightY) {
                    rot(PI / 2, 1, 0, 0);
                    if (active('west')) rot(-PI / 2, 0, 0, 1);
                    else if (active('east')) rot(PI / 2, 0, 0, 1);
                    else if (active('south')) rot(PI, 0, 0, 1);
                } else if (active('west')) rot(-PI / 2, 0, 0, 1);
                else if (active('east')) rot(PI / 2, 0, 0, 1);
                else if (active('up')) rot(PI, 0, 0, 1);
            }
            break;
        case 4: {
            const cross = straightX && straightZ || straightX && straightY || straightZ && straightY;
            if (cross) {
                parts.push('cross', 'con_yMin', 'con_yMax', 'con_zMin', 'con_zMax');
                if (!straightY) rot(PI / 2, 0, 0, 1);
                else if (straightX) rot(PI / 2, 0, 1, 0);
            } else {
                parts.push('tcross2', 'con_yMin', 'con_zMin', 'con_zMax', 'con_xMax');
                if (straightZ) {
                    if (active('west')) rot(PI, 0, 1, 0);
                    if (active('up')) rot(PI / 2, 0, 0, 1);
                } else if (straightY) {
                    rot(PI / 2, 1, 0, 0);
                    if (active('south')) {
                        rot(PI / 2, 0, 0, 1);
                        if (active('west')) rot(PI / 2, 0, 0, 1);
                    } else if (active('west')) rot(-PI / 2, 0, 0, 1);
                } else {
                    rot(PI / 2, 0, 1, 0);
                    if (active('south')) rot(PI, 0, 1, 0);
                    if (active('up')) rot(PI / 2, 0, 0, 1);
                }
            }
            break;
        }
        case 5:
            parts.push('tcross3', 'con_yMin', 'con_yMax', 'con_zMin', 'con_zMax', 'con_xMax');
            if (straightZ) {
                if (straightY) {
                    if (active('west')) rot(PI, 0, 1, 0);
                } else if (straightX) rot(active('up') ? PI / 2 : -PI / 2, 0, 0, 1);
            } else if (straightX) {
                rot(PI / 2, 0, 1, 0);
                if (active('south')) rot(PI, 0, 1, 0);
            }
            break;
        case 6: parts.push('con_yMin', 'con_yMax', 'con_zMin', 'con_zMax', 'con_xMin', 'con_xMax'); break;
    }
    // Matrix4 do IE: M = T(0.5) · R1 · R2 · … · T(-0.5); o vértice vai como M · v
    let m = [[1, 0, 0], [0, 1, 0], [0, 0, 1]];
    for (const [angle, x, y, z] of ops) {
        const c = Math.round(Math.cos(angle)), s = Math.round(Math.sin(angle)), mc = 1 - c;
        const f = [[x * x * mc + c, x * y * mc - z * s, x * z * mc + y * s],
            [x * y * mc + z * s, y * y * mc + c, y * z * mc - x * s],
            [x * z * mc - y * s, y * z * mc + x * s, z * z * mc + c]];
        m = m.map(row => [0, 1, 2].map(j => row[0] * f[0][j] + row[1] * f[1][j] + row[2] * f[2][j]));
    }
    return { parts, m };
}
function pipeModels(id) {
    copyTexture('block', 'metal_device/fluid_pipe');
    const texture = `${NS}:block/steelworks/metal_device/fluid_pipe`;
    const faces = readObj(path.join(IEA, 'models/block/metal_device/fluid_pipe.obj.ie'));
    const made = new Map();
    const build = (parts, m) => {
        const name = parts.join('+') + '@' + m.flat().join(',');
        if (made.has(name)) return made.get(name);
        const turn = p => { const q = p.map(x => x - 0.5); return [0, 1, 2].map(i => m[i][0] * q[0] + m[i][1] * q[1] + m[i][2] * q[2] + 0.5); };
        const chosen = faces.filter(f => parts.includes(f.obj)).map(f => { const g = f.map(c => ({ p: turn(c.p), uv: c.uv })); g.mtl = f.mtl; g.obj = f.obj; return g; });
        const modelId = `${id}/${made.size}`;
        model(modelId, { textures: { particle: texture, texture }, elements: objElements(chosen, null) });
        made.set(name, `${NS}:block/${modelId}`);
        return made.get(name);
    };
    const variants = {};
    const VALUES = ['none', 'plain', 'flange'];
    for (let n = 0; n < 729; n++) {
        const key = {};
        let rest = n;
        for (const side of PIPE_SIDES) { key[side] = VALUES[rest % 3]; rest = Math.floor(rest / 3); }
        const { parts, m } = pipeKeyParts(key);
        variants[PIPE_SIDES.map(s => `${s}=${key[s]}`).join(',')] = { model: build(parts, m) };
    }
    blockstate(id, { variants });
    // o item: o cano ligado nos seis lados, com os ângulos de inventário de um bloco comum
    const all = Object.fromEntries(PIPE_SIDES.map(s => [s, 'flange']));
    const six = pipeKeyParts(all);
    const sixFaces = faces.filter(f => six.parts.includes(f.obj));
    model(`${id}_inventory`, { parent: 'minecraft:block/block', textures: { particle: texture, texture }, elements: objElements(sixFaces, null) });
    itemDef(id, `${NS}:block/${id}_inventory`);
    console.log(`cano de fluido: ${made.size} modelos para 729 estados`);
}

/** Dínamo: cubo com a frente ao norte, girado para onde olha ({@code kinetic_dynamo} do IE). */
function dynamoModels(id) {
    const t = name => { copyTexture('block', `metal_device/dynamo_${name}`); return `${NS}:block/steelworks/metal_device/dynamo_${name}`; };
    model(id, { parent: 'minecraft:block/cube', textures: { particle: t('side'), north: t('front'), south: t('top'), east: t('side'),
        west: t('side'), up: t('top'), down: t('top') } });
    const variants = {};
    for (const [facing, rot] of Object.entries(IE_FACING_Y)) variants[`facing=${facing}`] = { model: `${NS}:block/${id}`, ...(rot ? { y: rot } : {}) };
    blockstate(id, { variants });
    itemDef(id, `${NS}:block/${id}`);
}
/**
 * Roda d'água e moinho: o bloco não desenha nada (o renderizador gira a malha do IE); o item é a malha inteira
 * encolhida para caber num bloco ({@code fit} casas de largura), com as faces tortas giradas de volta; os trapézios do
 * aro viram o retângulo que os cobre (de longe, no inventário, não se vê a diferença).
 */
const MESH_NOTES = [];
function millModels(id, def) {
    copyTexture('block', def.base);
    const texture = `${NS}:block/steelworks/${def.base}`;
    model(id, { textures: { particle: texture } });
    blockstate(id, { variants: { '': { model: `${NS}:block/${id}` } } });
    const faces = readObj(path.join(IEA, 'models/block', `${def.obj}${def.ext ?? '.obj'}`));
    const scale = 1 / def.fit;
    const offset = [0, 1, 2].map(() => 8 - 0.5 * 16 * scale);
    const loose = { count: 0 };
    // o display do IE vale para a malha em tamanho real; encolhida {@code fit} vezes em volta do centro do bloco, a
    // mesma pose sai com a escala {@code fit} vezes maior
    const display = ieDisplay(def.ie);
    for (const t of Object.values(display)) if (t.scale) t.scale = t.scale.map(x => Math.round(x * def.fit * 10000) / 10000);
    model(`${id}_inventory`, { parent: 'minecraft:block/block', textures: { particle: texture, texture },
        elements: objElements(faces, null, scale, offset, false, true, loose), display });
    if (loose.count) MESH_NOTES.push(`item ${id}: ${loose.count} de ${faces.length} faces da malha aproximadas por retângulo`);
    itemDef(id, `${NS}:block/${id}_inventory`);
}

/**
 * Aquecedor externo: o {@code ie_six_sides_overlay_all_but_one} do IE posto direto no modelo — um cubo com a base e
 * outro, no mesmo lugar, com a sobreposição; a frente (norte) é a tomada nas duas camadas. Os estados giram como no IE.
 */
function heaterModels(id, def) {
    const t = name => { copyTexture('block', `metal_device/${name}`); return `${NS}:block/steelworks/metal_device/${name}`; };
    const SIDES = ['down', 'up', 'north', 'south', 'west', 'east'];
    const layer = (side, front) => ({ from: [0, 0, 0], to: [16, 16, 16],
        faces: Object.fromEntries(SIDES.map(s => [s, { uv: [0, 0, 16, 16], texture: s === 'north' ? front : side, cullface: s }])) });
    for (const [state, base] of [['off', 'furnace_heater'], ['on', 'furnace_heater_active']]) {
        const overlay = state === 'off' ? 'furnace_heater_overlay' : 'furnace_heater_active_overlay';
        model(`${id}_${state}`, { parent: 'minecraft:block/block',
            textures: { particle: t(base), base: t(base), overlay: t(overlay), socket: t('furnace_heater_socket') },
            elements: [layer('#base', '#socket'), layer('#overlay', '#socket')] });
    }
    const variants = {};
    for (const [key, v] of Object.entries(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) {
        variants[key] = { model: `${NS}:block/${id}_${v.model.endsWith('_on') ? 'on' : 'off'}`, ...(v.x ? { x: v.x } : {}), ...(v.y ? { y: v.y } : {}) };
    }
    blockstate(id, { variants });
    itemDef(id, `${NS}:block/${id}_off`);
}

/**
 * Decoração que no IE já é JSON comum: o estado de bloco, os modelos (com os pais que são do IE) e as texturas vêm
 * copiados, com o espaço de nomes trocado. Os modelos vão para {@code models/block/steelworks/} e {@code
 * models/item/steelworks/}, para não pisar nos do Nexus (o "generator" do Core, por exemplo). O {@code render_type} sai:
 * a 26.4 escolhe a camada pela textura. Giros negativos do IE ({@code x: -90}) viram positivos.
 */
const IE_COPIED = new Set();
function ieModelRef(m) {
    if (!m.includes(':')) m = `minecraft:${m}`;
    if (!m.startsWith('immersiveengineering:')) return m;
    const rel = m.slice('immersiveengineering:'.length);
    ieCopyModel(rel);
    return `${NS}:${rel.replace(/^(block|item)\//, '$1/steelworks/')}`;
}
function ieTextureRef(t) {
    if (typeof t !== 'string' || t.startsWith('#')) return t;
    if (!t.includes(':')) t = `minecraft:${t}`;
    if (!t.startsWith('immersiveengineering:')) return t;
    const [kind, ...rest] = t.slice('immersiveengineering:'.length).split('/');
    copyTexture(kind, rest.join('/'));
    return `${NS}:${kind}/steelworks/${rest.join('/')}`;
}
function ieCopyModel(rel) {
    if (IE_COPIED.has(rel)) return;
    IE_COPIED.add(rel);
    const json = readJson(path.join(IEA, 'models', `${rel}.json`));
    if (json.loader) throw new Error(`modelo do IE com carregador próprio: ${rel}`);
    delete json.render_type;
    if (json.parent) json.parent = ieModelRef(json.parent);
    for (const key of Object.keys(json.textures ?? {})) json.textures[key] = ieTextureRef(json.textures[key]);
    writeJson(path.join(A, 'models', `${rel.replace(/^(block|item)\//, '$1/steelworks/')}.json`), json);
}
function ieCopyModels(id, def) {
    ieCopyBlockstate(id, def.ie);
    itemDef(id, ieModelRef(`immersiveengineering:item/${def.ie}`));
}
/** Passarela: o estado copiado; o item da escada é o do IE, o da passarela é a base com uma grade num modelo só. */
function catwalkModels(id, def) {
    ieCopyBlockstate(id, def.ie);
    if (def.ie.endsWith('_stairs')) { itemDef(id, ieModelRef(`immersiveengineering:item/${def.ie}`)); return; }
    const own = readJson(path.join(IEA, 'models/block', `${def.ie}_base.json`));
    const base = readJson(path.join(IEA, 'models/block', 'catwalk_base.json'));
    const railing = readJson(path.join(IEA, 'models/block', 'catwalk_railing.json'));
    const textures = {};
    for (const [key, value] of Object.entries(own.textures)) textures[key] = ieTextureRef(value);
    textures.particle = textures.top;
    // a pose é a do block/block, pai do modelo composto do IE (a de catwalk_base não vale para o item)
    writeJson(path.join(A, 'models/item/steelworks', `${def.ie}.json`), { parent: 'minecraft:block/block', textures,
        elements: [...base.elements, ...railing.elements] });
    itemDef(id, `${NS}:item/steelworks/${def.ie}`);
}
function ieCopyBlockstate(id, ie) {
    const state = readJson(path.join(IEA, 'blockstates', `${ie}.json`));
    const quarter = a => ((a % 360) + 360) % 360;
    const variant = v => Array.isArray(v) ? v.map(variant) : { ...v, model: ieModelRef(v.model),
        ...(v.x !== undefined ? { x: quarter(v.x) } : {}), ...(v.y !== undefined ? { y: quarter(v.y) } : {}) };
    for (const key of Object.keys(state.variants ?? {})) state.variants[key] = variant(state.variants[key]);
    for (const part of state.multipart ?? []) part.apply = variant(part.apply);
    blockstate(id, state);
}

/**
 * Calha ({@code ChuteCallbacks}): a malha do IE em partes — o fundo (os cantos), as quatro paredes, que somem do lado em
 * que entra uma esteira, e o canto, girado para a saída. As partes são de todas as calhas; cada uma só troca a textura.
 */
let chuteShared = false;
function chuteModels(id, def) {
    const SHARED = `${NS}:block/steelworks/chute`;
    const WALLS = ['north', 'south', 'west', 'east'];
    if (!chuteShared) {
        chuteShared = true;
        const faces = readObj(path.join(IEA, 'models/block', 'metal_device/chute.obj.ie'));
        const loose = { count: 0 };
        for (const part of ['base', 'diagonal', ...WALLS]) {
            writeJson(path.join(A, 'models/block/steelworks/chute', `${part}.json`), { parent: 'minecraft:block/block',
                elements: objElements(faces.filter(f => f.obj === part), null, 1, [0, 0, 0], false, true, loose) });
        }
        writeJson(path.join(A, 'models/block/steelworks/chute', 'inventory.json'), { parent: 'minecraft:block/block',
            elements: objElements(readObj(path.join(IEA, 'models/block', 'metal_device/chute_inv.obj')), null, 1, [0, 0, 0], false, true, loose),
            display: ieDisplay('chute_iron') });
        if (loose.count) MESH_NOTES.push(`chute: ${loose.count} faces da malha aproximadas por retângulo`);
    }
    copyTexture('block', def.tex);
    const texture = `${NS}:block/steelworks/${def.tex}`;
    for (const part of ['base', 'diagonal', 'inventory', ...WALLS]) {
        model(`${id}_${part}`, { parent: `${SHARED}/${part}`, textures: { particle: texture, texture } });
    }
    const ref = part => `${NS}:block/${id}_${part}`;
    // o canto do IE é o da calha virada para o sul (Matrix4(facing.getOpposite()) dá a identidade para o sul)
    const DIAGONAL_Y = { south: 0, west: 90, north: 180, east: 270 };
    blockstate(id, { multipart: [
        { when: { diagonal: 'false' }, apply: { model: ref('base') } },
        ...WALLS.map(wall => ({ when: { diagonal: 'false', [wall]: 'true' }, apply: { model: ref(wall) } })),
        ...Object.entries(DIAGONAL_Y).map(([facing, y]) => ({ when: { diagonal: 'true', facing }, apply: { model: ref('diagonal'), ...(y ? { y } : {}) } })),
    ] });
    itemDef(id, ref('inventory'));
}

/** Lanterna ({@code LanternCallbacks}): a mesma malha, com a base e só a haste da face onde foi posta. */
function lanternModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', 'lantern.obj.ie'));
    copyTexture('block', 'metal_decoration/lantern');
    const texture = `${NS}:block/steelworks/metal_decoration/lantern`;
    const ATTACH = { down: 'attach_t', up: 'attach_b', north: 'attach_n', south: 'attach_s', west: 'attach_w', east: 'attach_e' };
    const variants = {};
    const loose = { count: 0 };
    for (const [facing, attach] of Object.entries(ATTACH)) {
        model(`${id}_${facing}`, { parent: 'minecraft:block/block', textures: { particle: texture, texture },
            elements: objElements(faces.filter(f => f.obj === 'base' || f.obj === attach), null, 1, [0, 0, 0], false, true, loose) });
        variants[`facing=${facing}`] = { model: `${NS}:block/${id}_${facing}` };
    }
    blockstate(id, { variants });
    model(`${id}_inventory`, { parent: 'minecraft:block/block', textures: { particle: texture, texture },
        elements: objElements(readObj(path.join(IEA, 'models/block', 'lantern_inventory.obj')), null, 1, [0, 0, 0], false, true, loose),
        display: ieDisplay(def.ie) });
    itemDef(id, `${NS}:block/${id}_inventory`);
    if (loose.count) MESH_NOTES.push(`${id}: ${loose.count} faces da malha aproximadas por retângulo`);
}

/**
 * Luminária de gaiola: a malha do IE com a textura apagada ou acesa; as faces do material {@code emissive} não levam
 * sombra ({@code CagelampCallbacks.shadeQuads}) e, acesas, brilham no escuro.
 */
function cagelampModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', 'cagelamp.obj'));
    const variants = {};
    for (const [active, name] of [[false, 'off'], [true, 'on']]) {
        const tex = `metal_decoration/cagelamp${active ? '_on' : ''}`;
        copyTexture('block', tex);
        const texture = `${NS}:block/steelworks/${tex}`;
        const loose = { count: 0 };
        const elements = objElements(faces, null, 1, [0, 0, 0], true, true, loose);
        if (loose.count && active) MESH_NOTES.push(`${id}: ${loose.count} de ${faces.length} faces da malha aproximadas por retângulo`);
        for (const element of elements) {
            if (!Object.values(element.faces).some(face => face.texture === '#emissive')) continue;
            element.shade = false;
            if (active) element.light_emission = 15;
        }
        model(`${id}_${name}`, { parent: 'minecraft:block/block', textures: { particle: texture, cagelamp: texture, emissive: texture }, elements,
            ...(active ? {} : { display: ieDisplay(def.ie) }) });
    }
    for (const [key, v] of Object.entries(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) {
        variants[key] = { model: `${NS}:block/${id}_${v.model.endsWith('_on') ? 'on' : 'off'}`,
            ...(v.x ? { x: ((v.x % 360) + 360) % 360 } : {}), ...(v.y ? { y: ((v.y % 360) + 360) % 360 } : {}) };
    }
    blockstate(id, { variants });
    itemDef(id, `${NS}:block/${id}_off`);
}

/** Display do modelo de item do IE, sem o right_rotation (zerado em todos). */
function ieDisplay(ieItem) {
    const display = readJson(path.join(IEA, 'models/item', `${ieItem}.json`)).display;
    const out = {};
    for (const [ctx, t] of Object.entries(display)) {
        out[ctx] = {};
        for (const key of ['rotation', 'translation', 'scale']) if (t[key]) out[ctx][key] = t[key].map(x => Math.round(x * 10000) / 10000);
    }
    return out;
}
const IE_FACING_Y = { north: 0, east: 90, south: 180, west: 270 };
/** Bloco de um só com a malha do IE (só faces retas), girado para onde o jogador olhava. */
/**
 * Malha do IE com uma parte de vidro ({@code neoforge:composite} com {@code solid} e {@code translucent}): as duas malhas
 * num modelo só, o vidro com a textura translúcida; girado como os estados do IE. As faces inclinadas (o topo da estação
 * de carga) ficam para o renderizador, que lê a mesma malha.
 */
function objGlassModels(id, def) {
    const solid = readObj(path.join(IEA, 'models/block', `${def.obj}.obj`));
    const glass = readObj(path.join(IEA, 'models/block', `${def.obj}_glass.obj`));
    const flat = solid.filter(f => !objSloped(f));
    for (const f of flat) f.mtl = 'texture';
    for (const f of glass) f.mtl = 'glass';
    copyTexture('block', def.tex);
    const sprite = `${NS}:block/steelworks/${def.tex}`;
    model(id, { parent: 'minecraft:block/block', textures: { particle: sprite, texture: sprite, glass: { force_translucent: true, sprite } },
        elements: objElements([...flat, ...glass], null, 1, [0, 0, 0], true),
        // o item do IE herda a pose do block/block quando não traz a dele
        ...(readJson(path.join(IEA, 'models/item', `${def.ie}.json`)).display ? { display: ieDisplay(def.ie) } : {}) });
    const variants = {};
    for (const [key, v] of Object.entries(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) {
        variants[key] = { model: `${NS}:block/${id}`, ...(v.y ? { y: v.y } : {}) };
    }
    blockstate(id, { variants });
    slopedItemDef(id, `${NS}:block/${id}`, id, { '*': `${NS}:textures/block/steelworks/${def.tex}.png` });
}
/** A face reta é um retângulo alinhado aos eixos (a escora do suporte da sirene é reta, mas torta no plano). */
function objAxisRect(face) {
    if (face.length !== 4) return false;
    const n = objNormal(face).map(Math.abs);
    const k = n.indexOf(Math.max(...n));
    return [0, 1, 2].filter(i => i !== k).every(i => new Set(face.map(c => Math.round(c.p[i] * 1e4))).size <= 2);
}
/**
 * Sirene ({@code SirenCallbacks}): de pé, a malha do IE mostra o corpo, a base e a corneta de cima; na parede, o corpo e
 * o suporte. Cada jeito vira um modelo com as faces retas; as inclinadas (as bocas das cornetas e as abas do suporte)
 * ficam para o renderizador, que lê a mesma malha. O item é a sirene de pé, com as faces inclinadas por cima.
 */
/**
 * Lanterna elétrica: a malha do IE com a textura apagada ou acesa, de cabeça para baixo quando virada para cima (x 180,
 * como os estados do IE). As faces inclinadas e as tortas no plano ficam para o renderizador; o item é a apagada, com
 * elas por cima.
 */
/**
 * Arame farpado: os postes e as voltas da beirada dependem dos vizinhos ({@code RazorWireCallbacks}), então o bloco vem
 * todo do renderizador e o modelo só dá a partícula e a pose do item. O item é a malha inteira, como o do IE.
 */
/**
 * Bobina de Tesla ({@code basic_split} do IE, partes [0,0,0] e [0,0,-1]): a ponta tem faces em trapézio, que o modelo
 * de bloco não aceita, então a malha inteira vem do renderizador da base e o modelo só dá a partícula e a pose do item
 * (o {@code tesla_coil} do IE). O id {@code tesla_coil} já é a bobina do IC2.
 */
function teslaCoilModels(id) {
    copyTexture('block', 'metal_device/teslacoil');
    model(id, { textures: { particle: `${NS}:block/steelworks/metal_device/teslacoil` }, display: ieDisplay('tesla_coil') });
    const variants = {};
    for (const facing of ['down', 'up', 'north', 'south', 'west', 'east']) for (const dummy of [false, true]) {
        variants[`dummy=${dummy},facing=${facing}`] = { model: `${NS}:block/${id}` };
    }
    blockstate(id, { variants });
    writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:special', base: `${NS}:block/${id}`,
        model: { type: `${NS}:obj_sloped`, mesh: `${NS}:models/steelworks/${id}.obj`,
            parts: { '*': `${NS}:textures/block/steelworks/metal_device/teslacoil.png` }, all: true } } });
}
/**
 * Torretas ({@code TurretCallbacks} do IE): o modelo de bloco é só o grupo {@code base} da malha; o canhão e o ferrolho
 * vêm do renderizador, girando para o alvo. A parte de cima ({@code turret_gun_top} do IE) só dá a partícula. O item é
 * a malha de inventário do IE inteira.
 */
function turretModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', `${def.obj}.obj.ie`)).filter(face => face.obj === 'base');
    copyTexture('block', def.tex);
    const texture = `${NS}:block/steelworks/${def.tex}`;
    model(id, { parent: 'minecraft:block/block', textures: { particle: texture, texture }, elements: objElements(faces, null),
        display: ieDisplay(def.ie) });
    model(`${id}_top`, { textures: { particle: texture } });
    const variants = {};
    for (const [facing, rot] of Object.entries(IE_FACING_Y)) for (const dummy of [false, true]) {
        variants[`dummy=${dummy},facing=${facing}`] = { model: `${NS}:block/${id}${dummy ? '_top' : ''}`, ...(rot ? { y: rot } : {}) };
    }
    blockstate(id, { variants });
    writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:special', base: `${NS}:block/${id}`,
        model: { type: `${NS}:obj_sloped`, mesh: `${NS}:models/steelworks/${id}_item.obj`,
            parts: { '*': `${NS}:textures/block/steelworks/${def.tex}.png` }, all: true } } });
}
/**
 * Braço estrutural: a rampa vem do renderizador (a forma depende do lugar na rampa), então o modelo só dá a partícula
 * e a pose de bloco do item; o item é a malha {@code slope.obj} do IE, uma rampa de um bloco.
 */
function slopeModels(id, def) {
    copyTexture('block', def.tex);
    model(id, { parent: 'minecraft:block/block', textures: { particle: `${NS}:block/steelworks/${def.tex}` } });
    blockstate(id, { variants: { '': { model: `${NS}:block/${id}` } } });
    writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:special', base: `${NS}:block/${id}`,
        model: { type: `${NS}:obj_sloped`, mesh: `${NS}:models/steelworks/slope.obj`,
            parts: { '*': `${NS}:textures/block/steelworks/${def.tex}.png` }, all: true } } });
}
/** Balão: só a partícula no modelo de bloco (o renderizador desenha a malha tingida); o item é a malha, branca. */
function balloonModels(id, def) {
    copyTexture('block', def.tex);
    model(id, { textures: { particle: `${NS}:block/steelworks/${def.tex}` }, display: ieDisplay(def.ie) });
    blockstate(id, { variants: { '': { model: `${NS}:block/${id}` } } });
    writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:special', base: `${NS}:block/${id}`,
        model: { type: `${NS}:obj_sloped`, mesh: `${NS}:models/steelworks/balloon.obj`,
            parts: { '*': `${NS}:textures/block/steelworks/${def.tex}.png` }, all: true } } });
}
/**
 * Malha que não cabe em caixas (o concreto projetado, só triângulos): as faces vão no próprio modelo, em leque de
 * quadriláteros como o ObjMesh (o triângulo repete o último canto), e o ObjBlockModel as assa. O item usa o mesmo
 * modelo, com as poses do item do IE.
 */
function objBlockModels(id, def) {
    copyTexture('block', def.tex);
    const texture = `${NS}:block/steelworks/${def.tex}`;
    const round = x => Math.round(x * 1e6) / 1e6;
    const quads = readObj(path.join(IEA, 'models/block', `${def.obj}.obj`)).flatMap(face => {
        const out = [];
        for (let i = 1; i + 1 < face.length; i += 2) {
            const corners = [0, i, i + 1, Math.min(i + 2, face.length - 1)];
            out.push(corners.flatMap(c => [...face[c].p, ...face[c].uv].map(round)));
        }
        return out;
    });
    model(id, { 'fabric:type': `${NS}:obj`, parent: 'minecraft:block/block', textures: { particle: texture, obj: texture },
        display: ieDisplay(def.ie), quads });
    blockstate(id, { variants: { '': { model: `${NS}:block/${id}` } } });
    itemDef(id, `${NS}:block/${id}`);
}
function razorWireModels(id, def) {
    copyTexture('block', 'metal_decoration/razor_wire');
    model(id, { textures: { particle: `${NS}:block/steelworks/metal_decoration/razor_wire` }, display: ieDisplay(def.ie) });
    const variants = {};
    for (const key of Object.keys(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) variants[key] = { model: `${NS}:block/${id}` };
    blockstate(id, { variants });
    writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:special', base: `${NS}:block/${id}`,
        model: { type: `${NS}:obj_sloped`, mesh: `${NS}:models/steelworks/${id}.obj`,
            parts: { '*': `${NS}:textures/block/steelworks/metal_decoration/razor_wire.png` }, all: true } } });
}
/**
 * Holofote: a cabeça gira com o martelo, então o bloco inteiro vem do renderizador e o modelo só dá a partícula e a
 * pose do item. O item é a malha inteira (centrada na origem, como o item do IE), com o vidro translúcido.
 */
function floodlightModels(id, def) {
    copyTexture('block', 'metal_device/floodlight');
    copyTexture('block', 'metal_device/floodlight_on');
    const texture = `${NS}:block/steelworks/metal_device/floodlight`;
    model(id, { textures: { particle: texture }, display: ieDisplay(def.ie) });
    const variants = {};
    for (const key of Object.keys(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) variants[key] = { model: `${NS}:block/${id}` };
    blockstate(id, { variants });
    const tex = `${NS}:textures/block/steelworks/metal_device/floodlight.png`;
    const parts = Object.fromEntries(['light', 'axis', 'off', 'glass', 'base'].map(group => [`${group}/floodlight`, tex]));
    writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:special', base: `${NS}:block/${id}`,
        model: { type: `${NS}:obj_sloped`, mesh: `${NS}:models/steelworks/${id}.obj`, parts, all: true, translucent: ['glass/floodlight'] } } });
}
function electricLanternModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', 'metal_device/e_lantern.obj'));
    const flat = faces.filter(f => !objSloped(f) && objAxisRect(f));
    for (const active of [false, true]) {
        const tex = `metal_device/electric_lantern${active ? '_on' : ''}`;
        copyTexture('block', tex);
        const texture = `${NS}:block/steelworks/${tex}`;
        model(`${id}_${active ? 'on' : 'off'}`, { parent: 'minecraft:block/block', textures: { particle: texture, texture },
            elements: objElements(flat, null), ...(active ? {} : { display: ieDisplay(def.ie) }) });
    }
    const variants = {};
    for (const [key, v] of Object.entries(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) {
        variants[key] = { model: `${NS}:block/${id}_${key.includes('active=true') ? 'on' : 'off'}`, ...(v.x ? { x: v.x } : {}) };
    }
    blockstate(id, { variants });
    slopedItemDef(id, `${NS}:block/${id}_off`, id, { '*': `${NS}:textures/block/steelworks/metal_device/electric_lantern.png` });
}
function sirenModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', 'connector/siren.obj.ie'));
    copyTexture('block', 'connector/siren');
    copyTexture('block', 'metal_decoration/steel_wallmount');
    const textures = { particle: `${NS}:block/steelworks/connector/siren`, siren: `${NS}:block/steelworks/connector/siren`,
        wallmount: `${NS}:block/steelworks/metal_decoration/steel_wallmount` };
    for (const [name, groups] of [['vertical', ['main', 'base', 'extra_horn']], ['horizontal', ['main', 'wallmount']]]) {
        const flat = faces.filter(f => groups.includes(f.obj) && !objSloped(f) && objAxisRect(f));
        model(`${id}_${name}`, { parent: 'minecraft:block/block', textures, elements: objElements(flat, null, 1, [0, 0, 0], true),
            ...(name === 'vertical' ? { display: ieDisplay(def.ie) } : {}) });
    }
    const variants = {};
    for (const [key, v] of Object.entries(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) {
        const vertical = key === 'facing=up' || key === 'facing=down';
        variants[key] = { model: `${NS}:block/${id}_${vertical ? 'vertical' : 'horizontal'}`, ...(v.y ? { y: ((v.y % 360) + 360) % 360 } : {}) };
    }
    blockstate(id, { variants });
    const horn = `${NS}:textures/block/steelworks/connector/siren.png`;
    slopedItemDef(id, `${NS}:block/${id}_vertical`, 'siren', { 'main/siren': horn, 'base/siren': horn, 'extra_horn/siren': horn });
}
/**
 * Suportes de parede ({@code WallmountBlock}): uma malha do IE por orientação (de lado em cima, de lado embaixo, de pé
 * embaixo, de pé em cima), cada uma num modelo, e os estados do IE com o giro. O {@code uvlock} dos estados do IE fica
 * de fora: o carregador .obj do NeoForge não o aplica, e no modelo comum ele torceria a textura das peças.
 */
function wallmountModels(id, def) {
    copyTexture('block', def.tex);
    const sprite = `${NS}:block/steelworks/${def.tex}`;
    for (const suffix of ['', '_inverted', '_sideways', '_sideways_inverted']) {
        const faces = readObj(path.join(IEA, 'models/block/wooden_device', `wallmount${suffix}.obj`));
        model(`${id}${suffix}`, { parent: 'minecraft:block/block', textures: { particle: sprite, texture: sprite }, elements: objElements(faces, null, 1, [0, 0, 0], false, true),
            ...(suffix ? {} : { display: ieDisplay(def.ieItem) }) });
    }
    const variants = {};
    for (const [key, v] of Object.entries(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) {
        const suffix = v.model.slice(`immersiveengineering:block/${def.ie}`.length);
        variants[key] = { model: `${NS}:block/${id}${suffix}`, ...(v.x ? { x: v.x } : {}), ...(v.y ? { y: v.y } : {}) };
    }
    blockstate(id, { variants });
    itemDef(id, `${NS}:block/${id}`);
}
/**
 * Display de item para um modelo reduzido a {@code 1/k} da malha do IE (alto demais para o modelo comum, que vai de -16
 * a 32 px): a escala volta a ser a do IE e a translação ganha o giro do deslocamento do centro ({@code lift} blocos).
 */
function shrunkDisplay(display, k, lift) {
    const out = {};
    const rad = d => d * Math.PI / 180;
    for (const [ctx, t] of Object.entries(display)) {
        const s = t.scale ?? [1, 1, 1], r = (t.rotation ?? [0, 0, 0]).map(rad), tr = t.translation ?? [0, 0, 0];
        // R = Rx·Ry·Rz (Quaternionf.rotationXYZ), aplicado a (0, lift·sy, 0)
        let v = [0, lift * s[1], 0];
        v = [v[0] * Math.cos(r[2]) - v[1] * Math.sin(r[2]), v[0] * Math.sin(r[2]) + v[1] * Math.cos(r[2]), v[2]];
        v = [v[0] * Math.cos(r[1]) + v[2] * Math.sin(r[1]), v[1], -v[0] * Math.sin(r[1]) + v[2] * Math.cos(r[1])];
        v = [v[0], v[1] * Math.cos(r[0]) - v[2] * Math.sin(r[0]), v[1] * Math.sin(r[0]) + v[2] * Math.cos(r[0])];
        const round = x => Math.round(x * 10000) / 10000;
        out[ctx] = { ...(t.rotation ? { rotation: t.rotation } : {}), translation: tr.map((x, i) => round(x + v[i] * 16)), scale: s.map(x => round(x * k)) };
    }
    return out;
}
/**
 * Postes ({@code PostBlock}): a malha do IE tem os quatro andares e os braços. Cada andar da base vira um modelo; as
 * ligações dos andares 1 e 2 e os braços (para cima e para baixo) viram peças à parte, escolhidas pelo estado, como
 * o {@code PostCallbacks} do IE escolhe os grupos (o grupo do IE leva o nome do lado oposto ao da ligação). O braço
 * inteiro, que passa para a casa do lado, vai no modelo do bloco de cima do poste; a casa do braço só tem a partícula.
 * O item é a malha de inventário do IE em 1/4 do tamanho, com o display do IE corrigido.
 */
function signModels(id, def) {
    const full = `${NS}:block/${id}`, kind = def.hanging ? 'hanging_sign' : 'sign';
    const name = `${def.wood}${def.hanging ? '_hanging' : ''}`;
    // a textura de bloco (32x32) sai da de entidade do IE (64x32); a da tela de edição sai da de bloco, no caminho que o
    // nome do tipo de madeira dá (industrialnexus:steelworks/<material>)
    const block = signBlockTexture(readPng(path.join(IEA, 'textures/entity/signs', def.hanging ? 'hanging' : '', `${def.wood}.png`)), def.hanging);
    for (const [file, img] of [[path.join(A, 'textures/block/steelworks/sign', `${name}.png`), block],
        [path.join(A, 'textures/gui', def.hanging ? 'hanging_signs' : 'signs', 'steelworks', `${def.wood}.png`), signGuiTexture(block, def.hanging)]]) {
        fs.mkdirSync(path.dirname(file), { recursive: true });
        writePng(file, img);
    }
    const own = readJson(path.join(IEA, 'models/block', `${def.wood}_${def.hanging ? 'hanging_' : ''}sign.json`));
    const textures = { all: `${NS}:block/steelworks/sign/${name}`, particle: ieTextureRef(own.textures.particle) };
    if (def.wall) {
        model(id, { parent: `minecraft:block/template_wall_${kind}`, textures });
        blockstate(id, { variants: Object.fromEntries([['south', 0], ['west', 90], ['north', 180], ['east', 270]]
            .map(([facing, y]) => [`facing=${facing}`, y ? { model: full, y } : { model: full }])) });
        return;
    }
    // dezesseis giros com quatro modelos, como no jogo; a pendurada tem a versão presa (attached), com a corrente em V
    for (let r = 0; r < 4; r++) {
        model(`${id}_rot_${r}`, { parent: `minecraft:block/template_${kind}_rot_${r}`, textures });
        if (def.hanging) model(`${id}_attached_rot_${r}`, { parent: `minecraft:block/template_attached_hanging_sign_rot_${r}`, textures });
    }
    const variants = {};
    for (const attached of def.hanging ? [false, true] : [null]) {
        for (let r = 0; r < 16; r++) {
            const m = `${full}${attached ? '_attached' : ''}_rot_${r % 4}`, y = 90 * Math.floor(r / 4);
            variants[`${attached === null ? '' : `attached=${attached},`}rotation=${r}`] = y ? { model: m, y } : { model: m };
        }
    }
    blockstate(id, { variants });
    itemDef(id, ieModelRef(`immersiveengineering:item/${def.ie}`));
}

function postModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block/wooden_device/wooden_post.obj.ie'));
    copyTexture('block', def.tex);
    const sprite = `${NS}:block/steelworks/${def.tex}`;
    const textures = { particle: sprite, texture: sprite };
    const group = name => faces.filter(f => f.obj === name);
    const lowered = (list, dy) => list.map(f => {
        const m = f.map(c => ({ p: [c.p[0], c.p[1] - dy, c.p[2]], uv: c.uv }));
        m.mtl = f.mtl;
        m.obj = f.obj;
        return m;
    });
    const OPPOSITE = { north: 'south', south: 'north', east: 'west', west: 'east' };
    const multipart = [];
    for (let h = 0; h < 4; h++) {
        model(`${id}/base${h}`, { parent: 'minecraft:block/block', textures, elements: objElements(group('base'), h) });
        multipart.push({ when: { post_slave: String(h), horizontal_offset: 'none' }, apply: { model: `${NS}:block/${id}/base${h}` } });
    }
    for (const dir of ['north', 'south', 'east', 'west']) {
        for (const h of [1, 2]) {
            model(`${id}/con${h}_${dir}`, { parent: 'minecraft:block/block', textures,
                elements: objElements(lowered(group(`con_${h - 1}_${OPPOSITE[dir]}`), h), null, 1, [0, 0, 0], false, true) });
            multipart.push({ when: { post_slave: String(h), horizontal_offset: 'none', [dir]: 'up' }, apply: { model: `${NS}:block/${id}/con${h}_${dir}` } });
        }
        for (const way of ['up', 'down']) {
            model(`${id}/arm_${dir}_${way}`, { parent: 'minecraft:block/block', textures,
                elements: objElements(lowered(group(`arm_${OPPOSITE[dir]}_${way}`), 3), null, 1, [0, 0, 0], false, true) });
            multipart.push({ when: { post_slave: '3', horizontal_offset: 'none', [dir]: way }, apply: { model: `${NS}:block/${id}/arm_${dir}_${way}` } });
        }
    }
    model(`${id}/arm`, { textures: { particle: sprite } });
    multipart.push({ when: { horizontal_offset: 'north|south|east|west' }, apply: { model: `${NS}:block/${id}/arm` } });
    blockstate(id, { multipart });
    const inventory = readObj(path.join(IEA, 'models/block/wooden_device/wooden_post_inv.obj'));
    model(`${id}/inventory`, { parent: 'minecraft:block/block', textures,
        elements: objElements(inventory, null, 0.25, [6, 0, 6], false, true), display: shrunkDisplay(ieDisplay(def.ie), 4, 1.5) });
    itemDef(id, `${NS}:block/${id}/inventory`);
}
function objFacingModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', `${def.obj}.obj`));
    const textures = {};
    for (const [mtl, tex] of Object.entries(def.mtl)) { copyTexture('block', tex); textures[mtl] = `${NS}:block/steelworks/${tex}`; }
    textures.particle = textures[Object.keys(def.mtl)[0]];
    const loose = def.loose ? { count: 0 } : null;
    model(id, { parent: 'minecraft:block/block', textures, elements: objElements(faces, null, 1, [0, 0, 0], true, !!def.unslope, loose), ...(def.ieItem ? { display: ieDisplay(def.ieItem) } : {}) });
    if (loose?.count) MESH_NOTES.push(`bloco ${id}: ${loose.count} de ${faces.length} faces da malha aproximadas por retângulo`);
    const variants = {};
    for (const [facing, rot] of Object.entries(IE_FACING_Y)) variants[`facing=${facing}`] = { model: `${NS}:block/${id}`, ...(rot ? { y: rot } : {}) };
    blockstate(id, { variants });
    if (!def.noItem) itemDef(id, `${NS}:block/${id}`);
}
/**
 * Conectores e relés: a malha do IE (faces retas) num modelo só, girado como os estados de bloco do IE (a base é a
 * do conector preso no bloco de baixo). O item usa o mesmo modelo, com o display do IE.
 */
function objDirectionalModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', `${def.obj}${def.ext ?? '.obj'}`));
    copyTexture('block', def.tex);
    copyTexture('block', 'wire'); // a textura do fio, tingida com a cor de cada tipo
    const sprite = `${NS}:block/steelworks/${def.tex}`;
    const texture = def.glass ? { force_translucent: true, sprite } : sprite;
    model(id, { parent: 'minecraft:block/block', textures: { particle: sprite, texture }, elements: objElements(faces, null),
        display: ieDisplay(def.ieItem) });
    const variants = {};
    for (const [key, v] of Object.entries(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) {
        variants[key] = { model: `${NS}:block/${id}`, ...(v.x ? { x: v.x } : {}), ...(v.y ? { y: v.y } : {}) };
    }
    blockstate(id, { variants });
    itemDef(id, `${NS}:block/${id}`);
}
/**
 * Conectores de redstone ({@code RSConnectorCallbacks} e {@code ProbeConnectorCallbacks}): a faixa {@code coloured} (na
 * sonda, {@code colour_in} e {@code colour_out}) vai tingida pela cor do canal, que fica no estado; o conector tem uma
 * malha para a entrada ({@code io_in}) e outra para a saída ({@code io_out}); o vidro da sonda é translúcido.
 */
function rsConnectorModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', `${def.obj}${def.ext ?? '.obj.ie'}`));
    copyTexture('block', def.tex);
    copyTexture('block', 'wire');
    const sprite = `${NS}:block/steelworks/${def.tex}`;
    const TINT = { coloured: 0, colour_in: 0, colour_out: 1 };
    // o temporizador tem a base de madeira tratada empacotada (o material {@code base} da malha)
    if (def.base) copyTexture('block', def.base);
    const textures = { particle: sprite, texture: sprite, ...(faces.some(f => f.obj === 'glass') ? { glass: { force_translucent: true, sprite } } : {}),
        ...(def.base ? { base: `${NS}:block/steelworks/${def.base}` } : {}) };
    const elements = keep => {
        const chosen = faces.filter(f => keep(f.obj));
        for (const f of chosen) f.mtl = f.obj === 'glass' ? 'glass' : f.obj in TINT ? `tint${TINT[f.obj]}` : def.base && f.mtl === 'base' ? 'base' : 'texture';
        // o cristal do temporizador é uma caixa girada 45 graus: as faces tortas giram de volta, e o losango de UV do
        // topo dele vira o retângulo que o cobre (a 26.4 só gira a UV de 90 em 90)
        const out = objElements(chosen, null, 1, [0, 0, 0], true, !!def.unslope, def.unslope ? { count: 0 } : null);
        for (const e of out) for (const face of Object.values(e.faces)) {
            const m = /^#tint(\d)$/.exec(face.texture);
            if (m) { face.texture = '#texture'; face.tintindex = Number(m[1]); }
        }
        return out;
    };
    const io = faces.some(f => f.obj === 'io_in');
    model(id, { parent: 'minecraft:block/block', textures, elements: elements(o => o !== 'io_out'), display: ieDisplay(def.ieItem) });
    if (io) model(`${id}_output`, { parent: 'minecraft:block/block', textures, elements: elements(o => o !== 'io_in') });
    const variants = {};
    for (const [key, v] of Object.entries(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) {
        const rot = { ...(v.x ? { x: v.x } : {}), ...(v.y ? { y: v.y } : {}) };
        if (!io) { variants[key] = { model: `${NS}:block/${id}`, ...rot }; continue; }
        for (const output of [false, true]) variants[`${key},output=${output}`] = { model: `${NS}:block/${id}${output ? '_output' : ''}`, ...rot };
    }
    blockstate(id, { variants });
    itemDef(id, `${NS}:block/${id}`);
}
/**
 * Unidade lógica ({@code logic_unit.obj.ie} com {@code LogicUnitCallbacks}): a caixa e as válvulas (translúcidas) sempre,
 * e cada uma das dez placas só com um circuito na casa dela. Aqui uma propriedade por casa e um estado multipart.
 */
function logicUnitModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', `${def.obj}.obj.ie`));
    copyTexture('block', def.tex);
    const sprite = `${NS}:block/steelworks/${def.tex}`;
    const textures = { particle: sprite, texture: sprite, glass: { force_translucent: true, sprite } };
    const elements = keep => {
        const chosen = faces.filter(f => keep(f.obj));
        for (const f of chosen) f.mtl = f.obj === 'tubes' ? 'glass' : 'texture';
        return objElements(chosen, null, 1, [0, 0, 0], true);
    };
    model(id, { parent: 'minecraft:block/block', textures, elements: elements(o => o === 'base' || o === 'tubes'), display: ieDisplay(def.ieItem) });
    for (let i = 0; i < 10; i++) model(`${id}_board_${i}`, { parent: 'minecraft:block/block', textures, elements: elements(o => o === `board_${i}`) });
    const multipart = [];
    for (const [key, v] of Object.entries(readJson(path.join(IEA, 'blockstates', `${def.ie}.json`)).variants)) {
        const facing = key.replace('facing=', '');
        const rot = v.y ? { y: v.y } : {};
        multipart.push({ when: { facing }, apply: { model: `${NS}:block/${id}`, ...rot } });
        for (let i = 0; i < 10; i++) multipart.push({ when: { facing, [`board_${i}`]: 'true' }, apply: { model: `${NS}:block/${id}_board_${i}`, ...rot } });
    }
    blockstate(id, { multipart });
    itemDef(id, `${NS}:block/${id}`);
}
/**
 * Prancheta: dois blocos, desenhados pelo renderizador do mestre (a malha tem rampas e passa da casa). O item leva só
 * as faces retas da mesa ({@code cube0}); as três inclinadas são o quebra-luz da luminária.
 */
function deskModels(id, def) {
    const faces = readObj(path.join(IEA, 'models/block', `${def.obj}${def.ext ?? '.obj'}`));
    copyTexture('block', def.tex);
    copyTexture('block', 'multiblocks/autoworkbench_blueprint');
    copyTexture('item', 'white'); // o branco das linhas do desenho da planta
    const texture = `${NS}:block/steelworks/${def.tex}`;
    model(id, { textures: { particle: texture } });
    const variants = {};
    for (const facing of Object.keys(IE_FACING_Y)) for (const dummy of [false, true]) variants[`dummy=${dummy},facing=${facing}`] = { model: `${NS}:block/${id}` };
    blockstate(id, { variants });
    // a luminária da bancada de circuitos tem também faces retas com as arestas tortas (lados de uma caixa girada)
    const table = faces.filter(f => f.obj === (def.group ?? 'cube0') && !objSloped(f) && !(def.group && objSkewed(f)));
    model(`${id}_inventory`, { parent: 'minecraft:block/block', textures: { particle: texture, texture },
        elements: objElements(table, null), display: ieDisplay(def.ieItem) });
    itemDef(id, `${NS}:block/${id}_inventory`);
}

// ── estados, modelos, itens, saques ─────────────────────────────────────────────────────────
const model = (id, obj) => writeJson(path.join(A, 'models/block', `${id}.json`), obj);
const blockstate = (id, obj) => writeJson(path.join(A, 'blockstates', `${id}.json`), obj);
const itemDef = (id, modelId) => writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:model', model: modelId } });
/** O item com as faces inclinadas da malha por cima do modelo de bloco, na mesma pose ({@code ObjSlopedItemRenderer}). */
/**
 * A esteira que aceita tampa: com o componente da tampa, o modelo e por cima as caixas da tampa com as figuras do bloco
 * ({@code ConveyorCoverItemRenderer}); sem ele, só o modelo.
 */
const coverItemDef = (id, modelId, vertical) => writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:condition',
    property: 'minecraft:has_component', component: `${NS}:conveyor_cover`,
    on_true: { type: 'minecraft:composite', models: [{ type: 'minecraft:model', model: modelId },
        { type: 'minecraft:special', base: modelId, model: { type: `${NS}:conveyor_cover`, vertical } }] },
    on_false: { type: 'minecraft:model', model: modelId } } });
const slopedItemDef = (id, modelId, mesh, parts) => writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:composite', models: [
    { type: 'minecraft:model', model: modelId },
    { type: 'minecraft:special', base: modelId, model: { type: `${NS}:obj_sloped`, mesh: `${NS}:models/steelworks/${mesh}.obj`, parts } }] } });
const loot = (id, pools, extra = {}) => writeJson(path.join(D, 'loot_table/blocks', `${id}.json`),
    { type: 'minecraft:block', ...extra, pools, random_sequence: `${NS}:blocks/${id}` });
const selfPool = id => ({ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item', name: `${NS}:${id}` }], rolls: 1 });

for (const [id, def] of Object.entries(BLOCKS)) {
    const full = `${NS}:block/${id}`;
    // a textura de um bloco do próprio Nexus (ownTex) já está no lugar; não vem do IE
    if (def.tex && !def.ownTex) copyTexture('block', texRel(def.tex));
    switch (def.model) {
        case 'cube_all':
            // vidro: a 26.4 decide a camada pela textura; o vidro vanilla força a translúcida assim
            model(id, { parent: 'minecraft:block/cube_all', textures: { all: def.glass ? { force_translucent: true, sprite: def.tex } : def.tex } });
            blockstate(id, { variants: { '': { model: full } } });
            itemDef(id, full);
            break;
        case 'slab': {
            const tex = def.glass ? { force_translucent: true, sprite: def.tex } : def.tex;
            model(id, { parent: 'minecraft:block/slab', textures: { bottom: tex, top: tex, side: tex } });
            model(`${id}_top`, { parent: 'minecraft:block/slab_top', textures: { bottom: tex, top: tex, side: tex } });
            blockstate(id, { variants: { 'type=bottom': { model: full }, 'type=top': { model: `${full}_top` },
                'type=double': { model: `${NS}:block/${def.of}` } } });
            itemDef(id, full);
            break;
        }
        case 'stairs': {
            const textures = { bottom: def.tex, top: def.tex, side: def.tex };
            model(id, { parent: 'minecraft:block/stairs', textures });
            model(`${id}_inner`, { parent: 'minecraft:block/inner_stairs', textures });
            model(`${id}_outer`, { parent: 'minecraft:block/outer_stairs', textures });
            blockstate(id, stairsState(full));
            itemDef(id, full);
            break;
        }
        case 'fence': {
            model(`${id}_post`, { parent: 'minecraft:block/fence_post', textures: { texture: def.tex } });
            model(`${id}_side`, { parent: 'minecraft:block/fence_side', textures: { texture: def.tex } });
            model(`${id}_inventory`, { parent: 'minecraft:block/fence_inventory', textures: { texture: def.tex } });
            blockstate(id, { multipart: [
                { apply: { model: `${full}_post` } },
                ...[['north', 0], ['east', 90], ['south', 180], ['west', 270]].map(([side, y]) =>
                    ({ when: { [side]: 'true' }, apply: { model: `${full}_side`, uvlock: true, ...(y ? { y } : {}) } })),
            ] });
            itemDef(id, `${full}_inventory`);
            break;
        }
        case 'hemp': {
            const variants = {};
            for (let age = 0; age <= 4; age++) {
                copyTexture('block', `hemp/bottom${age}`);
                model(`hemp/bottom${age}`, { parent: 'minecraft:block/crop', textures: { crop: `${NS}:block/steelworks/hemp/bottom${age}` } });
                variants[`age=${age},half=lower`] = { model: `${NS}:block/hemp/bottom${age}` };
            }
            copyTexture('block', 'hemp/top0');
            model('hemp/top', { parent: 'minecraft:block/crop', textures: { crop: `${NS}:block/steelworks/hemp/top0` } });
            for (let age = 0; age <= 4; age++) variants[`age=${age},half=upper`] = { model: `${NS}:block/hemp/top` };
            blockstate(id, { variants });
            break;
        }
        case 'multiblock':
            multiblockModels(id, def.multiblock);
            break;
        case 'drawn': {
            copyTexture('block', def.tex);
            for (const extra of def.extraTex ?? []) copyTexture('block', extra);
            model(id, { textures: { particle: `${NS}:block/steelworks/${def.tex}` } });
            const variants = {};
            for (let i = 0; i < def.parts; i++) for (const facing of Object.keys(FACING_Y)) for (const active of [false, true]) {
                variants[`active=${active},facing=${facing},part=${i}`] = { model: full };
            }
            blockstate(id, { variants });
            break;
        }
        case 'feedthrough': {
            model(id, { textures: { particle: `${NS}:block/steelworks/${def.tex}` } });
            const variants = {};
            for (const facing of ['down', 'up', 'north', 'south', 'west', 'east']) for (const waterlogged of [false, true]) {
                variants[`facing=${facing},waterlogged=${waterlogged}`] = { model: full };
            }
            blockstate(id, { variants });
            break;
        }
        case 'conveyor':
            conveyorModels(id, def);
            break;
        case 'conveyor_vertical':
            conveyorVerticalModels(id, def);
            break;
        case 'conveyor_splitter':
            conveyorSplitterModels(id, def);
            break;
        case 'conveyor_extract':
            conveyorExtractModels(id, def);
            break;
        case 'obj_tall':
            objTallModels(id, def);
            break;
        case 'cloche':
            clocheModels(id);
            break;
        case 'transformer':
            transformerModels(id, def);
            break;
        case 'balloon':
            balloonModels(id, def);
            break;
        case 'current_transformer':
            currentTransformerModels(id, def);
            break;
        case 'post_transformer':
            postTransformerModels(id, def);
            break;
        case 'breaker':
            breakerModels(id, def);
            break;
        case 'capacitor':
            capacitorModels(id, def);
            break;
        case 'barrel':
            barrelModels(id, def);
            break;
        case 'pipe':
            pipeModels(id);
            break;
        case 'fluid_pump':
            fluidPumpModels(id);
            break;
        case 'fluid_placer':
            fluidPlacerModels(id);
            break;
        case 'dynamo':
            dynamoModels(id);
            break;
        case 'mill':
            millModels(id, def);
            break;
        case 'heater':
            heaterModels(id, def);
            break;
        case 'ie_copy':
            ieCopyModels(id, def);
            break;
        case 'ie_state':
            ieCopyBlockstate(id, def.ie);
            break;
        case 'catwalk':
            catwalkModels(id, def);
            break;
        case 'large_tesla_coil':
            teslaCoilModels(id);
            break;
        case 'turret':
            turretModels(id, def);
            break;
        case 'razor_wire':
            razorWireModels(id, def);
            break;
        case 'slope':
            slopeModels(id, def);
            break;
        case 'floodlight':
            floodlightModels(id, def);
            break;
        case 'fake_light':
            model(id, { textures: { particle: `${NS}:block/steelworks/metal_device/floodlight` } });
            blockstate(id, { variants: { '': { model: `${NS}:block/${id}` } } });
            break;
        case 'electric_lantern':
            electricLanternModels(id, def);
            break;
        case 'siren':
            sirenModels(id, def);
            break;
        case 'obj_glass':
            objGlassModels(id, def);
            break;
        case 'obj_block':
            objBlockModels(id, def);
            break;
        case 'curtain': {
            // a cortina: o estado do IE; o item é tingido na faixa 1 (as tiras), como a armadura de couro
            ieCopyBlockstate(id, def.ie);
            writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:model', model: ieModelRef(`immersiveengineering:item/${def.ie}`),
                tints: [{ type: 'minecraft:constant', value: -1 }, { type: 'minecraft:dye', default: -1 }] } });
            break;
        }
        case 'chute':
            chuteModels(id, def);
            break;
        case 'lantern':
            lanternModels(id, def);
            break;
        case 'cagelamp':
            cagelampModels(id, def);
            break;
        case 'cube_bottom_top':
            copyTexture('block', texRel(def.top));
            copyTexture('block', texRel(def.side));
            if (def.bottom) copyTexture('block', texRel(def.bottom));
            model(id, { parent: 'minecraft:block/cube_bottom_top', textures: { bottom: def.bottom ?? def.top, top: def.top, side: def.side } });
            blockstate(id, { variants: { '': { model: full } } });
            itemDef(id, full);
            break;
        case 'obj_facing':
            objFacingModels(id, def);
            break;
        case 'wallmount':
            wallmountModels(id, def);
            break;
        case 'post':
            postModels(id, def);
            break;
        case 'sign':
            signModels(id, def);
            break;
        case 'drawn_facing': {
            // desenhado todo pelo renderizador (a malha do IE tem faces tortas); o modelo só dá a partícula
            model(id, { textures: { particle: `${NS}:block/steelworks/${def.tex}` } });
            const variants = {};
            for (const facing of Object.keys(IE_FACING_Y)) variants[`facing=${facing}`] = { model: full };
            blockstate(id, { variants });
            break;
        }
        case 'obj_directional':
            objDirectionalModels(id, def);
            break;
        case 'logic_unit':
            logicUnitModels(id, def);
            break;
        case 'rs_connector':
            rsConnectorModels(id, def);
            break;
        case 'desk':
            deskModels(id, def);
            break;
        default: throw new Error(`modelo desconhecido ${def.model}`);
    }
    if (def.loot === 'self') loot(id, [selfPool(id)]);
    // {@code tile_drop} do IE (o caixote com nome, encantamentos e, se lacrado, o conteúdo) ou, se a explosão o desfez, {@code drop_inv}
    else if (def.loot === 'crate') loot(id, [{ entries: [{ type: 'minecraft:alternatives', children: [
        { type: 'minecraft:item', name: `${NS}:${id}`, condition: { type: 'minecraft:survives_explosion' }, modifier: [{ type: 'minecraft:copy_components',
            source: 'block_entity', include: ['minecraft:custom_name', 'minecraft:container', 'minecraft:enchantments'] }] },
        { type: 'minecraft:dynamic', name: 'minecraft:contents' }] }], rolls: 1 }]);
    else if (def.loot?.special) loot(id, [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:alternatives', children: [
        ...Object.entries(def.loot.special).map(([part, item]) => ({ ...(item === null ? { type: 'minecraft:empty' } : { type: 'minecraft:item', name: item }),
            condition: { type: 'minecraft:match_block', blocks: `${NS}:${id}`, state: { part } } })),
        { type: 'minecraft:item', name: `${NS}:${def.loot.drop}` }] }], rolls: 1 }]);
    else if (def.loot?.drop) loot(id, [selfPool(def.loot.drop)]);
    // o testemunho posto devolve o item com os dados do veio
    else if (def.loot === 'coresample') loot(id, [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item',
        name: `${NS}:coresample`, modifier: { type: 'minecraft:copy_components', source: 'block_entity', include: [`${NS}:coresample`] } }], rolls: 1 }]);
    else if (def.loot === 'door') loot(id, [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item',
        name: `${NS}:${id}`, condition: { type: 'minecraft:match_block', blocks: `${NS}:${id}`, state: { half: 'lower' } } }], rolls: 1 }]);
    else if (def.loot === 'slab') loot(id, [{ entries: [{ type: 'minecraft:item', name: `${NS}:${id}`, modifier: [
        { type: 'minecraft:set_count', condition: { type: 'minecraft:match_block', blocks: `${NS}:${id}`, state: { type: 'double' } }, count: 2 },
        { type: 'minecraft:explosion_decay' }] }], rolls: 1 }]);
    else if (def.loot?.ore) loot(id, [{ entries: [{ type: 'minecraft:alternatives', children: [
        { type: 'minecraft:item', condition: 'minecraft:tool/can_silk_touch', name: `${NS}:${id}` },
        { type: 'minecraft:item', modifier: [{ type: 'minecraft:apply_bonus', enchantment: 'minecraft:fortune', formula: 'minecraft:ore_drops' },
            { type: 'minecraft:explosion_decay' }], name: def.loot.ore }] }], rolls: 1 }]);
    else if (def.loot?.copy) loot(id, [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item',
        name: `${NS}:${def.loot.as ?? id}`, modifier: [{ type: 'minecraft:copy_components', source: 'block_entity', include: def.loot.copy }] }], rolls: 1 }]);
    else if (id === 'windmill') loot(id, [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item',
        name: `${NS}:${id}`, modifier: [{ type: 'minecraft:copy_components', source: 'block_entity', include: [`${NS}:windmill_sails`] }] }], rolls: 1 }]);
    // uma por camada ({@code property_count} do IE), como a neve
    else if (def.loot === 'layers') loot(id, [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item',
        name: `${NS}:${id}`, modifier: Array.from({ length: 8 }, (_, i) => ({ type: 'minecraft:set_count',
            condition: { type: 'minecraft:match_block', blocks: `${NS}:${id}`, state: { layers: String(i + 2) } }, count: i + 2 })) }], rolls: 1 }]);
    // o braço não dá nada; qualquer parte do poste dá um poste (as outras somem sem cair)
    else if (def.loot === 'post') loot(id, [{ condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item',
        name: `${NS}:${id}`, condition: { type: 'minecraft:match_block', blocks: `${NS}:${id}`, state: { horizontal_offset: 'none' } } }], rolls: 1 }]);
    else if (def.loot === 'code') loot(id, []);
    else if (def.loot === 'hemp') loot(id, [
        { condition: { type: 'minecraft:survives_explosion' }, entries: [{ type: 'minecraft:item', name: `${NS}:hemp_seeds` }], rolls: 1 },
        hempFiber({ age: '4', half: 'lower' }, 0.5),
        hempFiber({ half: 'upper' }, 0.625),
    ]);
}
function hempFiber(state, probability) {
    return {
        condition: { type: 'minecraft:all_of', terms: [{ type: 'minecraft:survives_explosion' },
            { type: 'minecraft:match_block', blocks: `${NS}:hemp`, state }] },
        entries: [{ type: 'minecraft:item', name: `${NS}:hemp_fiber`, modifier: { type: 'minecraft:apply_bonus',
            enchantment: 'minecraft:fortune', formula: 'minecraft:binomial_with_bonus_count', parameters: { extra: 3, probability } } }],
        rolls: 1,
    };
}
function stairsState(full) {
    const variants = {};
    const facingY = { east: 0, south: 90, west: 180, north: 270 };
    for (const facing of ['east', 'north', 'south', 'west']) for (const half of ['bottom', 'top']) {
        for (const shape of ['straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right']) {
            const m = shape === 'straight' ? full : shape.startsWith('inner') ? `${full}_inner` : `${full}_outer`;
            let y = facingY[facing];
            if (half === 'bottom' && shape.endsWith('_left')) y -= 90;
            if (half === 'top' && shape.endsWith('_right')) y += 90;
            y = ((y % 360) + 360) % 360;
            const v = { model: m };
            if (half === 'top') v.x = 180;
            if (y) v.y = y;
            if (half === 'top' || y) v.uvlock = true;
            variants[`facing=${facing},half=${half},shape=${shape}`] = v;
        }
    }
    return { variants };
}
for (const [id, def] of Object.entries(ITEMS)) {
    if (def.itemModel || def.itemSpecial) {
        // modelo de item próprio (a furadeira) ou só o desenho próprio (o lança-químicos): o de base só dá a partícula e
        // as poses do IE
        for (const tex of def.textures) copyTexture('item', tex);
        writeJson(path.join(A, 'models/item', `${id}.json`), { textures: { particle: `${NS}:item/steelworks/${def.textures[0]}` },
            display: ieDisplay(def.display) });
        writeJson(path.join(A, 'items', `${id}.json`), { model: def.itemSpecial
            ? { type: 'minecraft:special', base: `${NS}:item/${id}`, model: { type: `${NS}:${def.itemSpecial}` } }
            : { type: `${NS}:${def.itemModel}`, base: `${NS}:item/${id}` } });
        continue;
    }
    if (def.obj) {
        // a malha do item do IE (faces retas) em elementos, com a textura de item e as poses do IE
        for (const tex of def.textures) copyTexture('item', tex);
        const textures = Object.fromEntries(def.textures.map(t => [t, `${NS}:item/steelworks/${t}`]));
        textures.particle = textures[def.textures[0]];
        const faces = readObj(path.join(IEA, 'models/item', `${def.obj}.obj`)), loose = { count: 0 };
        writeJson(path.join(A, 'models/item', `${id}.json`), { textures,
            elements: objElements(faces, null, 1, [0, 0, 0], true, true, loose), display: ieDisplay(def.display) });
        if (loose.count) MESH_NOTES.push(`item ${id}: ${loose.count} de ${faces.length} faces da malha aproximadas por retângulo`);
        writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:model', model: `${NS}:item/${id}` } });
        continue;
    }
    if (def.special) {
        // desenhado por um renderizador próprio; o modelo de base só dá a partícula e a luz de frente na tela
        // (o IE não gira o testemunho e o desenha sem luz de bloco)
        writeJson(path.join(A, 'models/item', `${id}.json`), { gui_light: 'front', textures: { particle: 'minecraft:block/stone' } });
        writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:special', base: `${NS}:item/${id}`,
            model: { type: `${NS}:${def.special}` } } });
        continue;
    }
    const src = path.join(IEA, 'textures/item', `${def.tex}.png`);
    if (!exists(src)) throw new Error(`textura de item que falta: ${def.tex}`);
    copyTexture('item', def.tex);
    const textures = { layer0: `${NS}:item/steelworks/${def.tex}` };
    if (def.layer1) {
        copyTexture('item', def.layer1);
        textures.layer1 = `${NS}:item/steelworks/${def.layer1}`;
    }
    writeJson(path.join(A, 'models/item', `${id}.json`), { parent: def.handheld ? 'minecraft:item/handheld' : 'minecraft:item/generated', textures,
        ...(def.modelDisplay ? { display: def.modelDisplay } : {}) });
    if (def.tint) {
        // a primeira camada fica branca; a segunda leva a cor ({@code getColourForIEItem}); no protetor de ouvido, o contrário
        const white = { type: 'minecraft:constant', value: -1 };
        writeJson(path.join(A, 'items', `${id}.json`), { model: { type: 'minecraft:model', model: `${NS}:item/${id}`,
            tints: def.tintFirst ? [def.tint, white] : [white, def.tint] } });
    } else itemDef(id, `${NS}:item/${id}`);
}

// o desenho das armaduras no corpo: a camada 1 do IE é o corpo, a 2 as calças
for (const asset of ['steel', 'faraday']) {
    for (const [layer, n] of [['humanoid', 1], ['humanoid_leggings', 2]]) {
        const src = path.join(IEA, 'textures/models/armor', `${asset}_layer_${n}.png`);
        if (!exists(src)) throw new Error(`textura de armadura que falta: ${asset}_layer_${n}`);
        const dst = path.join(A, 'textures/entity/equipment', layer, `${asset}.png`);
        fs.mkdirSync(path.dirname(dst), { recursive: true });
        fs.copyFileSync(src, dst);
    }
    writeJson(path.join(A, 'equipment', `${asset}.json`), { layers: { humanoid: [{ texture: `${NS}:${asset}` }],
        humanoid_leggings: [{ texture: `${NS}:${asset}` }] } });
}

// combustíveis (tempo em tiques, como o coque do Core)
const fuel = (name, ticks) => writeJson(path.join(D, 'context_int_provider/cooking', `${name}.json`), { type: 'minecraft:div', left: ticks,
    right: { type: 'minecraft:conditional', condition: 'minecraft:block/fast_cooking',
        on_false: 'minecraft:cooking/normal_burn_time_reduction_factor', on_true: 'minecraft:cooking/fast_burn_time_reduction_factor' } });
fuel('time_coke_block', 32000);
fuel('time_dust_wood', 100);

// ── geração dos minérios ({@code IEServerConfig.Ores.VeinType}) ─────────────────────────────
const VEINS = {
    bauxite: { ore: 'aluminum', trapezoid: true, air: 0.0, size: 6, minY: 32, maxY: 112, count: 16 },
    silver: { ore: 'silver', trapezoid: true, air: 0.25, size: 9, minY: -48, maxY: 32, count: 10 },
    nickel: { ore: 'nickel', trapezoid: false, air: 0.0, size: 5, minY: -64, maxY: 24, count: 7 },
    deep_nickel: { ore: 'nickel', trapezoid: true, air: 0.0, size: 6, minY: -120, maxY: -8, count: 11 },
};
rmrf(path.join(D, 'worldgen/feature/steelworks'));
rmrf(path.join(D, 'worldgen/placed_feature/steelworks'));
for (const [name, v] of Object.entries(VEINS)) {
    writeJson(path.join(D, 'worldgen/feature/steelworks', `${name}.json`), {
        type: 'minecraft:ore', size: v.size, discard_chance_on_air_exposure: v.air,
        targets: [
            { target: { predicate_type: 'minecraft:tag_match', tag: 'minecraft:stone_ore_replaceables' }, state: { id: `${NS}:${v.ore}_ore` } },
            { target: { predicate_type: 'minecraft:tag_match', tag: 'minecraft:deepslate_ore_replaceables' },
                state: { id: `${NS}:deepslate_${v.ore}_ore` } },
        ],
    });
    writeJson(path.join(D, 'worldgen/placed_feature/steelworks', `${name}.json`), {
        feature: `${NS}:steelworks/${name}`,
        placement: [
            { type: 'minecraft:count', count: v.count },
            { type: 'minecraft:in_square' },
            { type: 'minecraft:height_range', height: { type: v.trapezoid ? 'minecraft:trapezoid' : 'minecraft:uniform',
                min_inclusive: { absolute: v.minY }, max_inclusive: { absolute: v.maxY } } },
            { type: 'minecraft:biome' },
        ],
    });
}

// o que uma versão anterior deste gerador escreveu e não vale mais (o disco de desbaste levava #c:storage_blocks inteiro)
const RETIRED_TAG_VALUES = { [`block:${NS}:mineable/grinding_disk`]: ['#c:storage_blocks'] };
// ── etiquetas: une com o que o Nexus tem ────────────────────────────────────────────────────
let tagFiles = 0;
for (const kind of ['item', 'block']) {
    for (const [id, values] of Object.entries(newTags[kind])) {
        if (!values || !values.size) continue;
        // etiqueta de item: só valores de item; de bloco: só blocos
        const ok = [...values].filter(v => v.startsWith('#') ? true
            : kind === 'block' ? (BLOCKS[v.slice(NS.length + 1)] || nexusIds.has(v) || (id.startsWith(`${NS}:`) && vanillaBlock(v))) : itemExists(v));
        if (!ok.length) continue;
        const [ns, p] = id.split(':');
        const file = path.join(RES, 'data', ns, 'tags', kind, `${p}.json`);
        const old = (exists(file) ? readJson(file).values.map(v => typeof v === 'string' ? v : v.id) : [])
            .filter(v => !(RETIRED_TAG_VALUES[`${kind}:${id}`] ?? []).includes(v));
        const merged = [...new Set([...old, ...ok])];
        // referência a etiqueta que não existe derruba a etiqueta inteira: só fica se existe
        const final = merged.filter(v => !v.startsWith('#') || tagKnown(kind, v.slice(1)));
        writeJson(file, { replace: false, values: final });
        tagFiles++;
    }
}
// fatia 8n: as ferramentas da caixa levam as do Fabric ({@code #c:tools}: espadas, arcos, escudos...) e o livro do Nexus
// no lugar do manual do IE; as duas referências opcionais do IE ficam opcionais (a dos baldes vazios existe no Fabric;
// {@code c:tools/wrenches} não existe nem no NeoForge, que a chama de {@code c:tools/wrench})
{
    const file = path.join(D, 'tags/item/toolbox/tools.json');
    // sempre no fim e na mesma ordem: a fusão das etiquetas lê o arquivo já escrito, e sem isto a ordem mudava a cada rodada
    const extra = ['#c:tools', `${NS}:guide_book`];
    const values = readJson(file).values.filter(v => typeof v === 'string' && !extra.includes(v));
    values.push(...extra);
    writeJson(file, { replace: false, values: [...values, { id: '#c:buckets/empty', required: false }, { id: '#c:tools/wrenches', required: false }] });
}
// fatia 8m: as figuras para estandarte do IE ({@code IEBannerPatterns}): as 28 estampas e as 9 etiquetas, com o nome
// do Nexus; as texturas do estandarte e do escudo; as 9 figuras no tear; e o nome de cada estampa em cada cor
{
    const PATTERN_PT = { bevels: ['Chapeado', 'm'], hammer: ['Martelo', 'm'], ornate: ['Moldura Ornamentada', 'f'],
        screwdriver: ['Chave de Fenda', 'f'], treated_wood: ['Painel de Madeira', 'm'], warning: ['Aviso', 'm'],
        windmill: ['Moinho de Vento', 'm'], wirecutter: ['Cortador', 'm'], wolf: ['Lobo', 'm'] };
    const PART_PT = { head: 'Cabeça', grip: 'Cabo', l: 'Esq.', r: 'Dir.' };
    const COLOR_PT = { white: ['Branco', 'Branca'], orange: ['Laranja', 'Laranja'], magenta: ['Magenta', 'Magenta'],
        light_blue: ['Azul-Claro', 'Azul-Clara'], yellow: ['Amarelo', 'Amarela'], lime: ['Verde-Limão', 'Verde-Limão'],
        pink: ['Rosa', 'Rosa'], gray: ['Cinza', 'Cinza'], light_gray: ['Cinza-Claro', 'Cinza-Clara'], cyan: ['Ciano', 'Ciano'],
        purple: ['Roxo', 'Roxa'], blue: ['Azul', 'Azul'], brown: ['Marrom', 'Marrom'], green: ['Verde', 'Verde'],
        red: ['Vermelho', 'Vermelha'], black: ['Preto', 'Preta'] };
    const ieLang = readJson(path.join(IEA, 'lang/en_us.json'));
    const patternDir = path.join(IE, 'data/immersiveengineering/banner_pattern');
    let patterns = 0;
    for (const file of fs.readdirSync(patternDir).filter(f => f.endsWith('.json')).sort()) {
        const name = file.slice(0, -5);
        writeJson(path.join(D, 'banner_pattern', file), { asset_id: `${NS}:${name}`, translation_key: `block.minecraft.banner.${NS}.${name}` });
        for (const kind of ['banner', 'shield']) {
            const dst = path.join(A, 'textures/entity', kind, `${name}.png`);
            fs.mkdirSync(path.dirname(dst), { recursive: true });
            fs.copyFileSync(path.join(IEA, 'textures/entity', kind, `${name}.png`), dst);
        }
        // o nome: a figura, a cor concordando com ela e, nas partes, a parte entre parênteses (como o IE)
        const base = Object.keys(PATTERN_PT).find(p => name === p || name.startsWith(p + '_'));
        if (!base) throw new Error(`estampa do IE sem nome em pt-BR: ${name}`);
        const part = name === base ? null : name.slice(base.length + 1);
        const [pt, gender] = PATTERN_PT[base];
        const partPt = part === null ? null : base === 'warning' ? WARNING_SIGNS[part]?.[0] : PART_PT[part];
        if (part !== null && !partPt) throw new Error(`parte de estampa sem nome em pt-BR: ${name}`);
        for (const color of COLORS) {
            const key = `block.minecraft.banner.${NS}.${name}.${color}`;
            const en = ieLang[`block.minecraft.banner.immersiveengineering.${name}.${color}`];
            if (!en) throw new Error(`estampa do IE sem nome em inglês: ${name}.${color}`);
            lang.en[key] = en;
            lang.pt[key] = `${pt} ${COLOR_PT[color][gender === 'f' ? 1 : 0]}${partPt ? ` (${partPt})` : ''}`;
        }
        patterns++;
    }
    if (patterns !== 28) throw new Error(`o IE tem 28 estampas, achei ${patterns}`);
    const tagDir = path.join(IE, 'data/immersiveengineering/tags/banner_pattern');
    for (const file of fs.readdirSync(tagDir).filter(f => f.endsWith('.json'))) {
        const values = readJson(path.join(tagDir, file)).values.map(v => v.replace('immersiveengineering:', `${NS}:`));
        writeJson(path.join(D, 'tags/banner_pattern', file), { values });
    }
    writeJson(path.join(RES, 'data/minecraft/tags/item/loom_patterns.json'), { replace: false,
        values: Object.keys(BANNER_PATTERN_ITEMS).map(n => `${NS}:bannerpattern_${n}`) });
    for (const [name, [pt, en]] of Object.entries(BANNER_PATTERN_ITEMS)) {
        lang.pt[`item.${NS}.bannerpattern_${name}.desc`] = pt;
        lang.en[`item.${NS}.bannerpattern_${name}.desc`] = en;
    }
}
// o combustível da furadeira ({@code drill_fuel}): o biodiesel do Core, e o de alta potência se outro mod o tiver
writeJson(path.join(RES, 'data/c/tags/fluid/biodiesel.json'), { replace: false, values: [`${NS}:biodiesel`] });
// fatia 8i: os rótulos c: de fluido que o lança-químicos lê, com os fluidos do Nexus. O IE só põe o acetaldeído
// entre os gases; aqui vão também os gases do Industrial Core
for (const [tag, fluids] of Object.entries({ creosote: ['creosote'], ethanol: ['ethanol'], concrete: ['liquid_concrete'],
        herbicide: ['weed_ex'], redstone_acid: ['redstone_acid'], acetaldehyde: ['acetaldehyde'], phenolic_resin: ['phenolic_resin'],
        plantoil: ['plant_oil'], gaseous: ['acetaldehyde', 'air', 'biogas', 'steam', 'superheated_steam', 'oxygen', 'hydrogen', 'deuterium'] })) {
    writeJson(path.join(RES, 'data/c/tags/fluid', `${tag}.json`), { replace: false, values: fluids.map(f => `${NS}:${f}`) });
}
// o choque que o condutivo aumenta: a bobina de Tesla, os fios e o arame farpado (ElectricDamageSource e RAZOR_SHOCK do IE)
writeJson(path.join(D, 'tags/damage_type/electric.json'), { replace: false,
    values: ['tesla', 'tesla_primary', 'wire_shock', 'razor_shock'].map(t => `${NS}:${t}`) });
writeJson(path.join(D, 'tags/fluid/drill_fuel.json'), { replace: false, values: ['#c:biodiesel', { id: '#c:high_power_biodiesel', required: false }] });
// os blocos onde as ferramentas de prospecção funcionam: a lista do IE inteira (o conversor só guarda blocos do Nexus).
// O #minecraft:dirt do IE (1.21) tinha a grama e a lama; na 26.4 elas têm rótulos próprios. O musgo saía da lista.
writeJson(path.join(D, 'tags/block/survey_tool_targets.json'), { replace: false, values: [
    '#c:stones', 'minecraft:dripstone_block', 'minecraft:calcite', 'minecraft:sandstone', 'minecraft:red_sandstone',
    '#minecraft:dirt', '#minecraft:grass_blocks', '#minecraft:mud', '#c:gravels', '#c:sands', 'minecraft:clay', 'minecraft:terracotta',
    'minecraft:white_terracotta', 'minecraft:light_gray_terracotta', 'minecraft:gray_terracotta', 'minecraft:brown_terracotta',
    'minecraft:red_terracotta', 'minecraft:orange_terracotta', 'minecraft:yellow_terracotta', '#c:netherracks', 'minecraft:basalt',
    'minecraft:blackstone', '#minecraft:nylium', 'minecraft:soul_sand', 'minecraft:soul_soil', 'minecraft:end_stone'] });

// ── nomes ───────────────────────────────────────────────────────────────────────────────────
for (const [id, def] of Object.entries(BLOCKS)) {
    lang.pt[`block.${NS}.${id}`] = def.pt;
    lang.en[`block.${NS}.${id}`] = def.en;
}
for (const [id, def] of Object.entries(ITEMS)) {
    lang.pt[`item.${NS}.${id}`] = def.pt;
    lang.en[`item.${NS}.${id}`] = def.en;
}
// textos das telas e legendas de som
const GUI_TEXT = {
    'gui.industrialnexus.steelworks.fertilizer_amount': ['Quantidade de Fertilizante: %s', 'Fertilizer Amount: %s'],
    'gui.industrialnexus.steelworks.growth_modifier': ['Modificador de Crescimento: %s', 'Growth Modifier: %s'],
    'gui.industrialnexus.steelworks.preheaters': ['Aquecedores', 'Preheaters'],
    'gui.industrialnexus.steelworks.left': ['Esq.:', 'Left:'],
    'gui.industrialnexus.steelworks.right': ['Dir.:', 'Right:'],
    'subtitle.industrialnexus.preheater': ['Pré-aquecedor zumbe', 'Preheater hums'],
    'chat.industrialnexus.capacitor.none': ['Sem conexão', 'No connection'],
    'chat.industrialnexus.capacitor.in': ['Entrada de energia', 'Energy input'],
    'chat.industrialnexus.capacitor.out': ['Saída de energia', 'Energy output'],
    'chat.industrialnexus.barrel.none': ['Sem conexão', 'No Connection'],
    'gui.industrialnexus.steelworks.shelf.swap': ['Trocar para o outro lado', 'Swap to other side'],
    'chat.industrialnexus.steelworks.crate_sealed': ['O caixote está lacrado e já pode ser carregado', 'The crate is now sealed and can be picked up'],
    'chat.industrialnexus.steelworks.crate_unsealed': ['Este caixote não está lacrado', 'This crate is not sealed'],
    'desc.industrialnexus.steelworks.flavour.crate': ['Mantém o inventário quando quebrado!', 'Will keep its inventory when broken!'],
    // fatia 8d: as melhorias da furadeira
    'desc.industrialnexus.steelworks.flavour.toolupgrade_drill_capacity': ['Aumenta o tanque da furadeira, da serra circular e do lança-químicos',
        'Increases the internal tank size of the Mining Drill, Buzzsaw and Chemical Thrower'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_drill_damage': ['Aumenta o dano e a velocidade de escavação da furadeira; acumula até 3',
        'Increases the attack damage and digging speed of the Mining Drill, stacks up to 3'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_drill_fortune': ['Aumenta o que os minérios dão', 'Increases the drops from ores'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_drill_lube': ['Diminui o desgaste da ponta da furadeira e da lâmina da serra circular',
        'Reduces the damage to the Mining Drill head and Buzzsaw blade'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_drill_waterproof': ['Deixa a furadeira trabalhar debaixo d\'água',
        'Allows the Mining Drill to operate under water'],
    'chat.industrialnexus.fluid_pipe.on': ['Lado ligado', 'Side connected'],
    'chat.industrialnexus.fluid_pipe.off': ['Lado desligado', 'Side disconnected'],
    'chat.industrialnexus.barrel.in': ['Entrada de fluido', 'Fluid Input'],
    'chat.industrialnexus.barrel.out': ['Saída de fluido', 'Fluid Output'],
    'chat.industrialnexus.pump.place_cobble.true': ['Esta bomba agora troca por pedregulho os fluidos que tira.',
        'This pump will now replace fluids with cobblestone.'],
    'chat.industrialnexus.pump.place_cobble.false': ['Esta bomba não troca mais por pedregulho os fluidos que tira. §6AVISO:§f isso pode pesar no jogo e não é recomendável com muito fluido!',
        'This pump will no longer replace fluid blocks with cobblestone. §6WARNING:§f This can cause lag and is not adviseable when dealing with large amounts of fluid!'],
    'chat.industrialnexus.barrel.no_gas': ['Este recipiente não guarda gases!', "This container can't store gasses!"],
    'chat.industrialnexus.barrel.too_hot': ['Este fluido é quente demais para o recipiente!', 'This fluid is too hot for the container!'],
    'subtitle.industrialnexus.alert': ['Alerta!', 'Alert!'],
    // fatia 8c: a furadeira e as pontas
    'subtitle.industrialnexus.drill_motor': ['Motor da furadeira trabalha', 'Drill motor running'],
    'subtitle.industrialnexus.drill_attack': ['Furadeira acelera forte', 'Drill revs up high'],
    'subtitle.industrialnexus.drill_harvest': ['Furadeira cava', 'Drilling'],
    'chat.industrialnexus.drill_mode.multi': ['Cavar vários blocos', 'Dig multiple blocks'],
    'chat.industrialnexus.drill_mode.single': ['Cavar um bloco só', 'Dig single block'],
    'desc.industrialnexus.drill.empty': ['Vazio', 'Empty'],
    'desc.industrialnexus.drill.no_head': ['Sem ponta de furadeira', 'No Drill head equipped'],
    'desc.industrialnexus.drill.head_damage': ['Estado da ponta:', 'Drill head status:'],
    'desc.industrialnexus.fluid_stack': ['%1$s: %2$s/%3$s CL', '%1$s: %2$s/%3$smB'],
    'desc.industrialnexus.info.percent': ['%1$s%%', '%1$s%%'],
    'desc.industrialnexus.info.durability': ['Durabilidade:', 'Durability:'],
    'desc.industrialnexus.drillhead.size': ['Área de mineração: %1$sx%1$sx%2$s', 'Mining Area: %1$sx%1$sx%2$s'],
    'desc.industrialnexus.drillhead.level': ['Nível de mineração: %1$s', 'Mining Level: %1$s'],
    'desc.industrialnexus.drillhead.level.diamond': ['Diamante', 'Diamond'],
    'desc.industrialnexus.drillhead.level.iron': ['Ferro', 'Iron'],
    'desc.industrialnexus.drillhead.speed': ['Velocidade de mineração: %1$s', 'Mining Speed: %1$s'],
    'desc.industrialnexus.drillhead.damage': ['Dano de ataque: %1$s', 'Attack Damage: %1$s'],
    // fatia 8e: a serra circular
    'subtitle.industrialnexus.buzzsaw_motor': ['Motor da serra circular trabalha', 'Buzzsaw motor running'],
    'subtitle.industrialnexus.buzzsaw_attack': ['Serra circular acelera forte', 'Buzzsaw revs up high'],
    'subtitle.industrialnexus.buzzsaw_harvest_sawing': ['Serrando', 'Sawing'],
    'subtitle.industrialnexus.buzzsaw_harvest_grinding': ['Desbastando', 'Grinding'],
    'desc.industrialnexus.buzzsaw.no_blade': ['Sem lâmina', 'No sawblade equipped'],
    'desc.industrialnexus.buzzsaw.blade_damage': ['Estado da lâmina:', 'Sawblade status:'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_buzzsaw_spareblades': ['Leva duas lâminas a mais na serra circular',
        'Carry additional blades for the Buzzsaw'],
    'key.category.industrialnexus.steelworks': ['Steelworks', 'Steelworks'],
    'key.industrialnexus.tool_switch': ['Trocar a lâmina, a munição ou o tanque', 'Switch Blade, Ammo or Tank'],
    'subtitle.industrialnexus.chute': ['Item bate na calha', 'Item clunks through chute'],
    'subtitle.industrialnexus.dire_switch': ['Direwolf20 imitando um interruptor de faca', 'Direwolf20 imitating a knifeswitch'],
    'subtitle.industrialnexus.mill_creaking': ['Moinho range', 'Mill creaks'],
    'subtitle.industrialnexus.crusher': ['Britador mói minério', 'Crusher is decimating ore'],
    'subtitle.industrialnexus.metal_press_piston': ['Pistão da prensa de metal', 'Metal Press Piston'],
    'subtitle.industrialnexus.bottling': ['Envasadora enche um recipiente', 'Bottling Machine fills a container'],
    'subtitle.industrialnexus.arc_furnace': ['Forno a arco crepita', 'Arc Furnace crackles'],
    'gui.industrialnexus.steelworks.arc_furnace.distribute': ['Espalhar os itens pelas casas', 'Distribute items across slots'],
    'subtitle.industrialnexus.assembler': ['Montadora trabalha', 'Assembler works'],
    'subtitle.industrialnexus.ore_conveyor': ['Escavadeira leva minério', 'Excavator transports ore'],
    'subtitle.industrialnexus.ore_dump': ['Escavadeira despeja minério', 'Excavator dumps ore into hopper'],
    'gui.industrialnexus.steelworks.assembler.clear': ['Limpar receita', 'Clear Recipe'],
    'gui.industrialnexus.steelworks.assembler.recursive': ['Uso recursivo de ingredientes', 'Recursive use of ingredients'],
    'gui.industrialnexus.steelworks.assembler.non_recursive': ['Uso não recursivo de ingredientes', 'Non-Recursive use of ingredients'],
    // veios minerais: prospecção, testemunho e o comando
    'chat.industrialnexus.steelworks.survey.wrong_block': ['Este bloco não serve para prospecção mineral', "This block can't be used in a mineral survey"],
    'chat.industrialnexus.steelworks.survey.no_vein': ['Não há vestígios de minerais aqui', 'There are no mineral traces here'],
    'chat.industrialnexus.steelworks.survey.too_close': ['Este ponto está perto demais dos já prospectados', 'This point is too close to previous survey points'],
    'chat.industrialnexus.steelworks.survey.hint.1': ['Há vestígios de %1$s aqui', 'There are traces of %1$s here'],
    'chat.industrialnexus.steelworks.survey.hint.2': ['Os vestígios de %1$s aqui indicam um veio %2$s', 'Traces of %1$s here indicate a vein towards the %2$s'],
    'chat.industrialnexus.steelworks.survey.hint.3': ['Há um veio de %1$s a uns %2$s passos %3$s', 'There is a %1$s vein about %2$s steps to the %3$s'],
    'chat.industrialnexus.steelworks.survey.hint.center': ['Há um veio de %1$s bem aqui!', 'There is a %1$s vein right here!'],
    'chat.industrialnexus.steelworks.survey.direction.0': ['ao sul', 'south'],
    'chat.industrialnexus.steelworks.survey.direction.1': ['a sudoeste', 'south-west'],
    'chat.industrialnexus.steelworks.survey.direction.2': ['a oeste', 'west'],
    'chat.industrialnexus.steelworks.survey.direction.3': ['a noroeste', 'north-west'],
    'chat.industrialnexus.steelworks.survey.direction.4': ['ao norte', 'north'],
    'chat.industrialnexus.steelworks.survey.direction.5': ['a nordeste', 'north-east'],
    'chat.industrialnexus.steelworks.survey.direction.6': ['a leste', 'east'],
    'chat.industrialnexus.steelworks.survey.direction.7': ['a sudeste', 'south-east'],
    'chat.industrialnexus.steelworks.coresample.map_dimension': ['O testemunho não é da dimensão deste mapa', 'The sample is not within the same dimension as this map'],
    'chat.industrialnexus.steelworks.coresample.map_fail': ['O testemunho fica fora dos limites deste mapa', 'The sample is not within the borders of this map'],
    'desc.industrialnexus.steelworks.coresample.no_mineral': ['Nenhum mineral', 'No Mineral'],
    'desc.industrialnexus.steelworks.coresample.saturation': ['Saturação: %1$s%%', 'Saturation: %1$s%%'],
    'desc.industrialnexus.steelworks.coresample.yield': ['Rendimento esperado: %1$s minérios', 'Expected Yield: %1$s Ores'],
    'desc.industrialnexus.steelworks.coresample.infinite': ['Rendimento ilimitado', 'Unlimited Yield'],
    'desc.industrialnexus.steelworks.coresample.pos': ['Amostra tirada em %1$s, %2$s', 'Sample taken at %1$s, %2$s'],
    'desc.industrialnexus.steelworks.coresample.timestamp': ['Amostra tirada há %1$s', 'Sample taken %1$s ago'],
    'desc.industrialnexus.steelworks.coresample.future': ['De algum jeito esta amostra é do futuro... você viaja no tempo?!',
        'Somehow this sample is dated in the future...are you a time traveller?!'],
    'desc.industrialnexus.steelworks.time.day': ['%1$sd', '%1$sd'],
    'desc.industrialnexus.steelworks.time.hour': ['%1$sh', '%1$sh'],
    'desc.industrialnexus.steelworks.time.minute': ['%1$smin', '%1$sm'],
    'desc.industrialnexus.steelworks.dimension.overworld': ['Superfície', 'Overworld'],
    'desc.industrialnexus.steelworks.dimension.the_nether': ['Nether', 'Nether'],
    'desc.industrialnexus.steelworks.dimension.the_end': ['End', 'End'],
    'chat.industrialnexus.steelworks.mineral.get': ['Minerais em %1$s, %2$s', 'Minerals found at %1$s, %2$s'],
    'chat.industrialnexus.steelworks.mineral.get.none': ['Nenhum mineral em %1$s, %2$s', 'No minerals found at %1$s, %2$s'],
    'chat.industrialnexus.steelworks.mineral.get.pos': ['Centro em %1$s, %2$s, raio %3$s', 'Centered at %1$s, %2$s, radius %3$s'],
    'chat.industrialnexus.steelworks.mineral.put.success': ["Veio de '%1$s' com raio %2$s posto em %3$s, %4$s", "Mineral vein '%1$s' with radius %2$s placed at %3$s, %4$s"],
    'chat.industrialnexus.steelworks.mineral.put.invalid_mineral': ["Mineral inválido: '%1$s' não existe. Veja a lista com /steelworks mineral list.",
        "Invalid Mineral, '%1$s' is not a valid identifier. Use '/steelworks mineral list' for a list of all identifiers."],
    'chat.industrialnexus.steelworks.mineral.set_depletion.no_mineral': ['Nenhum mineral em %1$s, %2$s', 'No minerals present at %1$s, %2$s'],
    'chat.industrialnexus.steelworks.mineral.set_depletion.success': ['Esgotamento dos veios posto em %1$s', 'Mineral depletion set to %1$s'],
    'chat.industrialnexus.steelworks.bottling_machine.complete_fill': ['Segura os recipientes até encher', 'Hold containers until full'],
    'chat.industrialnexus.steelworks.bottling_machine.partial_fill': ['Deixa passar recipiente meio cheio', 'Allow partial filling'],
    'desc.industrialnexus.steelworks.electrode_integrity': ['Integridade: %1$s %%', 'Integrity %1$s %%'],
    'subtitle.industrialnexus.metal_press_smash': ['Prensa de metal golpeia', 'Metal Press Clunk'],
    'subtitle.industrialnexus.saw_empty': ['Serraria zune sem madeira', 'Sawmill whines without wood'],
    'subtitle.industrialnexus.saw_full': ['Serraria guincha cortando madeira', 'Sawmill shrieks cutting wood'],
    'subtitle.industrialnexus.saw_shutdown': ['Lâmina da serraria desacelera', 'Sawmill blade spins down'],
    'subtitle.industrialnexus.process_1': ['Prancheta automática fura', "Automated Engineer's Workbench drills"],
    'subtitle.industrialnexus.process_1_lift': ['Prancheta automática zune', "Automated Engineer's Workbench whirrs"],
    'subtitle.industrialnexus.process_2': ['Prancheta automática solda', "Automated Engineer's Workbench solders"],
    'subtitle.industrialnexus.process_2_lift': ['Prancheta automática zune', "Automated Engineer's Workbench whirrs"],
    'death.attack.industrialnexus.sawmill': ['%1$s caiu na serraria', '%1$s fell into the sawmill'],
    'death.attack.industrialnexus.sawmill.player': ['%1$s foi empurrado na serraria por %2$s', '%1$s was pushed into the sawmill by %2$s'],
    'desc.industrialnexus.blueprint.molds': ['Moldes da Prensa de Metal', 'Metal Press Molds'],
    'desc.industrialnexus.blueprint.components': ['Componentes de Fabricação', 'Crafting Components'],
    'desc.industrialnexus.blueprint.creates0': ['Itens criados: §6segure Shift§r', 'Created Items: §6Hold Shift§r'],
    'desc.industrialnexus.blueprint.creates1': ['Itens criados:', 'Created Items:'],
    // rolos de fio: os avisos na tela e as dicas (o pt-BR do próprio IE, ajustado)
    'chat.industrialnexus.wire.wrong_cable': ['Você não pode prender este fio aqui', 'You cannot attach this wire here'],
    'chat.industrialnexus.wire.wrong_dimension': ['Você está na dimensão errada', 'You are in the wrong dimension'],
    'chat.industrialnexus.wire.same_connection': ['Você não pode prender um fio no mesmo ponto', 'You cannot attach a wire to the same point'],
    'chat.industrialnexus.wire.too_far': ['Você está longe demais da primeira ponta', 'You are too far away from the previous connection'],
    'chat.industrialnexus.wire.invalid_point': ['Um dos pontos de ligação é inválido', 'One of the connection points is invalid'],
    'chat.industrialnexus.wire.connection_exists': ['Essa ligação já existe', 'The connection exists already'],
    'chat.industrialnexus.wire.cant_see': ['Há algo no caminho do fio', 'The connection is obstructed'],
    'death.attack.industrialnexus.wireShock': ['%1$s não tomou cuidado perto da fiação energizada', "%1$s wasn't careful enough around live wiring"],
    'death.attack.industrialnexus.wireShock.player': ['%1$s foi empurrado na fiação por %2$s', '%1$s was pushed into wiring by %2$s'],
    'death.attack.industrialnexus.razorWire': ['%1$s foi cortado pelo arame farpado', '%1$s was diced by razorwire'],
    'death.attack.industrialnexus.razorShock': ['%1$s foi eletrocutado pelo arame farpado', '%1$s was electrocuted by razorwire'],
    'death.attack.industrialnexus.tesla': ['%1$s foi frito por uma Bobina de Tesla', '%1$s was fried by a Tesla Coil'],
    'death.attack.industrialnexus.teslaPrimary': ['%1$s tocou o circuito primário de uma Bobina de Tesla em execução', '%1$s touched the primary circuit of a running Tesla coil'],
    // fatia 8f: o revólver
    'desc.industrialnexus.steelworks.flavour.revolver': ['Vá em frente, faça o meu dia!', 'Go ahead, make my day!'],
    'desc.industrialnexus.blueprint.bullet': ['Projéteis Comuns', 'Common Projectiles'],
    'desc.industrialnexus.revolver.perk.cooldown': ['Cadência: %1$s%%', 'Firerate: %1$s%%'],
    'desc.industrialnexus.revolver.perk.cooldown.tier-1': ['%1$s Rangente', 'Squeaky %1$s'],
    'desc.industrialnexus.revolver.perk.cooldown.tier-2': ['%1$s Engasgado', 'Stuttering %1$s'],
    'desc.industrialnexus.revolver.perk.cooldown.tier-3': ['%1$s Lento', 'Slow %1$s'],
    'desc.industrialnexus.revolver.perk.cooldown.tier1': ['%1$s Ligeiro', 'Fanned %1$s'],
    'desc.industrialnexus.revolver.perk.cooldown.tier2': ['%1$s Repetidor', 'Selfrepeating %1$s'],
    'desc.industrialnexus.revolver.perk.cooldown.tier3': ['%1$s Autoengatilhante', 'Autococking %1$s'],
    'desc.industrialnexus.revolver.perk.luck': ['Sorte: %1$s%%', 'Luck: %1$s%%'],
    'desc.industrialnexus.revolver.perk.luck.tier-1': ['%1$s Agourento', 'Inauspicious %1$s'],
    'desc.industrialnexus.revolver.perk.luck.tier-2': ['%1$s Azarado', 'Unlucky %1$s'],
    'desc.industrialnexus.revolver.perk.luck.tier-3': ['%1$s Malfadado', 'Tough %1$s'],
    'desc.industrialnexus.revolver.perk.luck.tier1': ['%1$s Afortunado', 'Fortunate %1$s'],
    'desc.industrialnexus.revolver.perk.luck.tier2': ['%1$s Sortudo', 'Lucky %1$s'],
    'desc.industrialnexus.revolver.perk.luck.tier3': ['%1$s do Apostador', 'Gamblers %1$s'],
    'desc.industrialnexus.revolver.perk.noise': ['Barulho: %1$s%%', 'Noise: %1$s%%'],
    'desc.industrialnexus.revolver.perk.noise.tier-1': ['%1$s Ruidoso', 'Noisy %1$s'],
    'desc.industrialnexus.revolver.perk.noise.tier-2': ['%1$s Barulhento', 'Loud %1$s'],
    'desc.industrialnexus.revolver.perk.noise.tier-3': ['%1$s Estrondoso', 'Bellowing %1$s'],
    'desc.industrialnexus.revolver.perk.noise.tier1': ['%1$s Sussurrante', 'Whisper %1$s'],
    'desc.industrialnexus.revolver.perk.noise.tier2': ['%1$s Silenciado', 'Silenced %1$s'],
    'desc.industrialnexus.revolver.perk.noise.tier3': ['%1$s Mudo', 'Muted %1$s'],
    'entity.industrialnexus.revolver_shot': ['Bala', 'Bullet'],
    'subtitle.industrialnexus.revolver_fire': ['Tiro', 'Gunshot'],
    'death.attack.industrialnexus.revolverCasull': ['%1$s foi baleado por %2$s', '%1$s was shot by %2$s'],
    'death.attack.industrialnexus.revolverCasull.item': ['%1$s foi baleado por %2$s usando %3$s', '%1$s was shot by %2$s using %3$s'],
    'death.attack.industrialnexus.revolverCasull.turret': ['%1$s foi baleado por uma torreta', '%1$s was shot by a turret'],
    // fatia 8g: a munição, o carregador rápido, as melhorias e a luneta
    'item.industrialnexus.bullet_potion.splash': ['Cartucho de Frasco Arremessável', 'Splash Phial Cartridge'],
    'item.industrialnexus.bullet_potion.linger': ['Cartucho de Frasco Prolongado', 'Lingering Phial Cartridge'],
    'desc.industrialnexus.bullet.flare_colour': ['Cor do Sinalizador: ', 'Flare Colour: '],
    'desc.industrialnexus.blueprint.specialBullet': ['Projéteis Especiais', 'Specialized Projectiles'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_railgun_scope': ['Deixa as armas de longo alcance mirar de perto',
        'Allows ranged weapons to zoom in'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_revolver_bayonet': ['Dá dano corpo a corpo ao revólver', 'Adds melee damage to the Revolver'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_revolver_electro': ['Os tiros do revólver dão choque', 'Revolver shots inflict shock damage'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_revolver_magazine': ['Aumenta o tambor do revólver', "Increases the Revolver's magazine size"],
    'key.industrialnexus.zoom': ['Zoom com a Luneta', 'Zoom with the Railgun'],
    'subtitle.industrialnexus.revolver_reload': ['Recarga', 'Reload'],
    'entity.industrialnexus.revolver_shot_flare': ['Sinalizador', 'Flare'],
    'entity.industrialnexus.revolver_shot_homing': ['Bala Teleguiada', 'Homing Bullet'],
    'entity.industrialnexus.revolver_shot_wolfpack': ['Bala da Matilha', 'Wolfpack Round'],
    'death.attack.industrialnexus.revolverArmorPiercing': ['%1$s foi baleado por %2$s', '%1$s was shot by %2$s'],
    'death.attack.industrialnexus.revolverArmorPiercing.item': ['%1$s foi baleado por %2$s usando %3$s', '%1$s was shot by %2$s using %3$s'],
    'death.attack.industrialnexus.revolverArmorPiercing.turret': ['%1$s foi baleado por uma torreta', '%1$s was shot by a turret'],
    'death.attack.industrialnexus.revolverBuckshot': ['%1$s foi crivado de chumbo por %2$s', '%1$s was shotgunned by %2$s'],
    'death.attack.industrialnexus.revolverBuckshot.item': ['%1$s foi crivado de chumbo por %2$s usando %3$s', '%1$s was shotgunned by %2$s using %3$s'],
    'death.attack.industrialnexus.revolverBuckshot.turret': ['%1$s foi crivado de chumbo por uma torreta', '%1$s was shotgunned by a turret'],
    'death.attack.industrialnexus.revolverDragonsbreath': ['%1$s foi incinerado por %2$s', '%1$s was incinerated by %2$s'],
    'death.attack.industrialnexus.revolverDragonsbreath.item': ['%1$s foi incinerado por %2$s usando %3$s', '%1$s was incinerated by %2$s using %3$s'],
    'death.attack.industrialnexus.revolverDragonsbreath.turret': ['%1$s foi incinerado por uma torreta', '%1$s was incinerated by a turret'],
    'death.attack.industrialnexus.revolverHoming': ['%1$s foi atingido pela bala teleguiada de %2$s', "%1$s was shot by %2$s's homing bullet"],
    'death.attack.industrialnexus.revolverHoming.item': ['%1$s foi atingido pela bala teleguiada de %2$s, disparada com %3$s',
        "%1$s was shot by %2$s's homing bullet fired from %3$s"],
    'death.attack.industrialnexus.revolverHoming.turret': ['%1$s foi atingido pela bala teleguiada de uma torreta', "%1$s was shot by a turret's homing bullet"],
    'death.attack.industrialnexus.revolverPotion': ['%1$s foi encharcado pelo frasco de %2$s', "%1$s was doused by %2$s's phial shot"],
    'death.attack.industrialnexus.revolverPotion.item': ['%1$s foi encharcado pelo frasco de %2$s, disparado com %3$s',
        "%1$s was doused by %2$s's phial shot fired from %3$s"],
    'death.attack.industrialnexus.revolverPotion.turret': ['%1$s foi encharcado pelo frasco de uma torreta', "%1$s was doused by a turret's phial shot"],
    'death.attack.industrialnexus.revolverSilver': ['%1$s foi purificado pela bala de prata de %2$s', "%1$s was purified by %2$s's silver bullet"],
    'death.attack.industrialnexus.revolverSilver.item': ['%1$s foi purificado pela bala de prata de %2$s, disparada com %3$s',
        "%1$s was purified by %2$s's silver bullet fired from %3$s"],
    'death.attack.industrialnexus.revolverSilver.turret': ['%1$s foi purificado pela bala de prata de uma torreta',
        "%1$s was purified by a turret's silver bullet"],
    'death.attack.industrialnexus.revolverWolfpack': ['%1$s foi estraçalhado pela munição Matilha de %2$s', "%1$s was shredded by %2$s's Wolfpack Rounds"],
    'death.attack.industrialnexus.revolverWolfpack.item': ['%1$s foi estraçalhado pela munição Matilha de %2$s, disparada com %3$s',
        "%1$s was shredded by %2$s's Wolfpack Rounds fired from %3$s"],
    'death.attack.industrialnexus.revolverWolfpack.turret': ['%1$s foi estraçalhado pela munição Matilha de uma torreta',
        "%1$s was shredded by a turret's Wolfpack Rounds"],
    // fatia 8h: o canhão elétrico e o disco de serra disparado. O IE não tem texto para a legenda da carga nem para as
    // mortes pelo disco e pelo canhão sem atirador: estes são do Nexus
    'desc.industrialnexus.info.energyStored': ['Energia guardada: %1$s Flux', 'Energy stored: %1$s Flux'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_railgun_capacitors': ['Reduz o tempo de carga do Canhão Elétrico',
        'Reduces charge time of the Railgun'],
    'subtitle.industrialnexus.charge_fast': ['Canhão Elétrico carregando', 'Railgun charges'],
    'subtitle.industrialnexus.charge_slow': ['Canhão Elétrico carregando', 'Railgun charges'],
    'subtitle.industrialnexus.spark': ['Faíscas elétricas', 'Electrical sparks'],
    'subtitle.industrialnexus.railgun_fire': ['Canhão Elétrico dispara', 'Railgun fire'],
    'entity.industrialnexus.railgun_shot': ['Vareta do Canhão Elétrico', 'Railgun Rod'],
    'entity.industrialnexus.sawblade': ['Lâmina de Serra', 'Sawblade'],
    'entity.industrialnexus.fluorescent_tube': ['Lâmpada Fluorescente', 'Fluorescent Tube'],
    'desc.industrialnexus.info.toolbox.food': ['Comida', 'Food'],
    'desc.industrialnexus.info.toolbox.tool': ['Ferramentas', 'Tools'],
    'desc.industrialnexus.info.toolbox.wire': ['Fiação', 'Wiring'],
    'desc.industrialnexus.info.toolbox.any': ['Qualquer coisa', 'Anything'],
    // fatia 8o: a tela das torretas e o aviso de dono
    'gui.industrialnexus.steelworks.turret.add': ['Pôr', 'Add'],
    'gui.industrialnexus.steelworks.turret.animals': ['Animais', 'Animals'],
    'gui.industrialnexus.steelworks.turret.blacklist': ['Poupados', 'Blacklist'],
    'gui.industrialnexus.steelworks.turret.players': ['Pessoas', 'Players'],
    'gui.industrialnexus.steelworks.turret.neutrals': ['Neutros', 'Neutrals'],
    'gui.industrialnexus.steelworks.turret.expel_casings_off': ['Guardar cápsulas', 'Keep Casings'],
    'gui.industrialnexus.steelworks.turret.expel_casings_on': ['Ejetar cápsulas', 'Expel Casings'],
    'gui.industrialnexus.steelworks.turret.ignite_fluid': ['Acender o fluido', 'Ignite Fluid'],
    'chat.industrialnexus.steelworks.not_owner': ["Só o dono '%1$s' pode mexer neste bloco", "Only the owner '%1$s' may access this block"],
    'gui.industrialnexus.steelworks.colour.red': ['Vermelho', 'Red'],
    'gui.industrialnexus.steelworks.colour.green': ['Verde', 'Green'],
    'gui.industrialnexus.steelworks.colour.blue': ['Azul', 'Blue'],
    'desc.industrialnexus.blueprint.bannerpatterns': ['Figuras para Estandarte', 'Banner Patterns'],
    'desc.industrialnexus.blueprint.automatons': ['Autômatos', 'Automatons'],
    'death.attack.industrialnexus.railgun': ['%1$s foi trespassado pelo Canhão Elétrico de %2$s', "%1$s was pierced by %2$s's Railgun"],
    'death.attack.industrialnexus.railgun.turret': ['%1$s foi trespassado por um Canhão Elétrico', '%1$s was pierced by a Railgun'],
    'death.attack.industrialnexus.sawblade': ['%1$s foi serrado pela lâmina de %2$s', "%1$s was sawn apart by %2$s's sawblade"],
    'death.attack.industrialnexus.sawblade.turret': ['%1$s foi serrado por uma lâmina de serra', '%1$s was sawn apart by a sawblade'],
    // fatia 8i: o lança-químicos e os efeitos dos fluidos
    'desc.industrialnexus.steelworks.flavour.toolupgrade_chemthrower_focus': ['Diminui o espalhamento e aumenta o alcance do Lança-Químicos',
        'Decreases spread and increases range of the Chemical Thrower'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_chemthrower_multitank': ['Permite vários fluidos no Lança-Químicos',
        'Allows multiple Fluids in the Chemical Thrower'],
    'subtitle.industrialnexus.spray': ['Jato de fluido', 'Fluid spray'],
    'subtitle.industrialnexus.spray_fire': ['Jato de fluido em chamas', 'Flaming fluid spray'],
    'entity.industrialnexus.chemthrower_shot': ['Gota do Lança-Químicos', 'Chemthrower Droplet'],
    'effect.industrialnexus.flammable': ['Inflamável', 'Flammable'],
    'effect.industrialnexus.conductive': ['Condutivo', 'Conductive'],
    'effect.industrialnexus.sticky': ['Pegajoso', 'Sticky'],
    // fatia 8j: o gancho
    'desc.industrialnexus.steelworks.flavour.skyhook': ['Uma nova forma de viajar', 'A new form of travel'],
    'desc.industrialnexus.steelworks.flavour.skyhook.noLimit': ['Velocidade sem limite', 'Unlimited speed'],
    'desc.industrialnexus.steelworks.flavour.skyhook.speedLimit': ['Velocidade limitada', 'Limited speed'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_skyhook_insulation': ['Evita o choque de quem anda de gancho por fios energizados',
        'Prevent electrocution from riding the Skyhook along live wires'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_skyhook_mace': ['Fere muito mais quem cai golpeando um inimigo',
        'Deal greatly increased damage when falling towards an enemy'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_skyhook_slope': ['O gancho sobe mais depressa pelos fios inclinados',
        'Move faster up slopes with the Skyhook'],
    'chat.industrialnexus.steelworks.skyhook_limited': ['O gancho vai limitar a velocidade sozinho', 'The skyhook will automatically limit its speed'],
    'chat.industrialnexus.steelworks.skyhook_unlimited': ['A velocidade do gancho não tem limite', 'The speed of the skyhook is unlimited'],
    'subtitle.industrialnexus.skyhook': ['Gancho desliza pelo fio', 'Skyhook slides along a wire'],
    // fatia 8k: o escudo de placas pesadas
    'desc.industrialnexus.steelworks.flavour.toolupgrade_shield_flash': ['Solta um clarão que ofusca', 'Produces a blinding flash'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_shield_shock': ['Dá choque em quem ataca e desmancha projéteis',
        'Shocks attackers and vapourizes projectiles'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_shield_magnet': ['Põe o escudo na mão com um toque de tecla',
        'Equips the shield at the press of a button'],
    'effect.industrialnexus.flashed': ['Ofuscado', 'Flashed'],
    'key.industrialnexus.magnet_equip': ['Luva Magnética do Escudo (dois toques)', 'Magnetic Shield Glove (doubletap)'],
    // fatia 8l: a mochila acumuladora
    'desc.industrialnexus.steelworks.flavour.toolupgrade_powerpack_antenna': ['Carrega a mochila acumuladora pelos fios',
        'Charge the Accumulator Backpack from wires'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_powerpack_induction': ['Carrega o inventário inteiro', 'Charge your entire inventory'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_powerpack_magnet': ['Atrai os itens por perto', 'Attract nearby items'],
    'desc.industrialnexus.steelworks.flavour.toolupgrade_powerpack_tesla': ['Dá choque em quem ataca você', 'Electrocute your attackers'],
    'desc.industrialnexus.info.noChargeOnArmor': ['Presa à armadura, não pode ser carregada', 'Can not be charged while attached to armor'],
    // fatia 8m: o protetor de ouvido e o planador
    'desc.industrialnexus.steelworks.colour': ['Cor: ', 'Colour: '],
    'gui.industrialnexus.steelworks.earmuffs.noisegate': ['Limiar de ruído', 'Noisegate'],
    'gui.industrialnexus.steelworks.earmuffs.soundcategory.ambient': ['Ambiente', 'Ambient'],
    'gui.industrialnexus.steelworks.earmuffs.soundcategory.block': ['Blocos', 'Blocks'],
    'gui.industrialnexus.steelworks.earmuffs.soundcategory.hostile': ['Monstros', 'Monsters'],
    'gui.industrialnexus.steelworks.earmuffs.soundcategory.neutral': ['Amigáveis', 'Friendlies'],
    'gui.industrialnexus.steelworks.earmuffs.soundcategory.player': ['Jogadores', 'Players'],
    'gui.industrialnexus.steelworks.earmuffs.soundcategory.record': ['Discos', 'Records'],
    'gui.industrialnexus.steelworks.earmuffs.soundcategory.weather': ['Clima', 'Weather'],
    'chat.industrialnexus.steelworks.glider.too_fast': ['Velocidade alta demais: o planador vai se estragar',
        'This speed is too fast and will damage the glider'],
    'subtitle.industrialnexus.glider': ['Planador se desgastando', 'Glider taking damage'],
    'entity.industrialnexus.skyline_hook': ['Gancho', 'Skyhook'],
    'stat.industrialnexus.skyhook_distance': ['Distância de gancho', 'Distance by Skyhook'],
    'desc.industrialnexus.wire.construction0': ['Só para decoração', 'For decoration purposes only'],
    'desc.industrialnexus.wire.construction1': ['Não leva energia', 'Will not transmit power'],
    'desc.industrialnexus.wire.redstone': ['Leva sinais de redstone', 'Transmits redstone signals'],
    'gui.industrialnexus.steelworks.redstone_iomode': ['Modo de E/S da Redstone:', 'Redstone IO Mode:'],
    'gui.industrialnexus.steelworks.redstone_color': ['Cor do Sinal de Redstone:', 'Redstone Signal Color:'],
    'gui.industrialnexus.steelworks.redstone_color_sending': ['Cor do Sinal Enviado:', 'Sending Signal Color:'],
    'gui.industrialnexus.steelworks.redstone_color_receiving': ['Cor do Sinal Recebido:', 'Receiving Signal Color:'],
    'gui.industrialnexus.steelworks.output_threshold': ['Limiar do sinal: ', 'Signal threshold: '],
    'gui.industrialnexus.steelworks.redstone_color_input': ['Cor da Entrada:', 'Input Signal Color:'],
    'chat.industrialnexus.info.rsSignal.invertedOn': ['Sinal de redstone: invertido', 'Redstone signal: Inverted'],
    'chat.industrialnexus.info.rsSignal.invertedOff': ['Sinal de redstone: não invertido', 'Redstone signal: Not inverted'],
    'gui.industrialnexus.steelworks.redstone_color_set': ['Cor do Sinal de Gravar:', 'Setting Signal Color:'],
    'gui.industrialnexus.steelworks.redstone_color_reset': ['Cor do Sinal de Apagar:', 'Resetting Signal Color:'],
    'gui.industrialnexus.steelworks.redstone_color_output': ['Cor da Saída:', 'Output Signal Color:'],
    'gui.industrialnexus.steelworks.redstone_color_control': ['Cor do Controle:', 'Control Signal Color:'],
    'gui.industrialnexus.steelworks.redstone_require_control_signal': ['Exigir sinal de controle', 'Require control signal'],
    'desc.industrialnexus.info.ticks': ['%1$s tiques', '%1$s Ticks'],
    'desc.industrialnexus.info.seconds': ['%1$s segundos', '%1$s Seconds'],
    'gui.industrialnexus.steelworks.io.input': ['Entrada', 'Input'],
    'gui.industrialnexus.steelworks.io.output': ['Saída', 'Output'],
    'desc.industrialnexus.info.circuit_table.btn.input_num': ['Entrada %1$s', 'Input %1$s'],
    'desc.industrialnexus.info.circuit_table.btn.output': ['Saída', 'Output'],
    'desc.industrialnexus.info.circuit_table.copy': ['Clique para copiar a instrução', 'Click to copy instruction'],
    'desc.industrialnexus.info.circuit_table.field.name': ['Nome do Circuito', 'Circuit Name'],
    'desc.industrialnexus.info.circuit_table.slot.backplane': ['Placa de circuito', 'Backplane'],
    'desc.industrialnexus.info.circuit_table.slot.logic': ['Componentes lógicos', 'Logic Components'],
    'desc.industrialnexus.info.circuit_table.slot.solder': ['Solda', 'Solder'],
    'desc.industrialnexus.info.circuit_table.slot.edit': ['Ponha aqui um circuito lógico para editar', 'Place logic circuit here to edit'],
    'gui.industrialnexus.steelworks.circuit_table.operator': ['Operador:', 'Operator:'],
    'gui.industrialnexus.steelworks.circuit_table.inputs': ['Entradas:', 'Inputs:'],
    'gui.industrialnexus.steelworks.circuit_table.outputs': ['Saídas:', 'Outputs:'],
    'desc.industrialnexus.info.register': ['Registrador %1$s', 'Register %1$s'],
    'desc.industrialnexus.info.operator.set': ['COPIA', 'SET'],
    'desc.industrialnexus.info.operator.not': ['NÃO', 'NOT'],
    'desc.industrialnexus.info.operator.or': ['OU', 'OR'],
    'desc.industrialnexus.info.operator.and': ['E', 'AND'],
    'desc.industrialnexus.info.operator.xor': ['OUX', 'XOR'],
    'desc.industrialnexus.info.operator.nor': ['NÃO-OU', 'NOR'],
    'desc.industrialnexus.info.operator.nand': ['NÃO-E', 'NAND'],
    'desc.industrialnexus.info.operator.xnor': ['NÃO-OUX', 'XNOR'],
    'desc.industrialnexus.info.operator.imply': ['IMPLICA', 'IMPLY'],
    'desc.industrialnexus.info.operator.nimply': ['NÃO-IMPLICA', 'NIMPLY'],
    'gui.industrialnexus.steelworks.machine_interface.add': ["Adicionar", "Add Condition"],
    'gui.industrialnexus.steelworks.machine_interface.remove': ["Remover Condição", "Remove Condition"],
    'gui.industrialnexus.steelworks.machine_interface.input_color': ["Entrada de Controle:", "Control Signal Input:"],
    'gui.industrialnexus.steelworks.machine_interface.not_connected': ["A interface de máquina não está presa a uma máquina válida.\nConfira se ela foi posta encostada na porta de controle de redstone de uma máquina de várias peças do Steelworks.", "The Machine Interface is not attached to a valid machine.\nPlease ensure that the interface was placed against the redstone control port of a Steelworks multiblock."],
    'gui.industrialnexus.steelworks.machine_interface.check.basic.active': ["Máquina Ativa", "Machine Active"],
    'gui.industrialnexus.steelworks.machine_interface.check.basic.energy_storage': ["Energia Armazenada", "Energy Storage"],
    'gui.industrialnexus.steelworks.machine_interface.check.basic.fluid_input': ["Entrada de Fluido", "Fluid Input"],
    'gui.industrialnexus.steelworks.machine_interface.check.basic.fluid_output': ["Saída de Fluido", "Fluid Output"],
    'gui.industrialnexus.steelworks.machine_interface.check.basic.item_input': ["Entrada de Itens", "Item Input"],
    'gui.industrialnexus.steelworks.machine_interface.check.basic.item_output': ["Saída de Itens", "Item Output"],
    'gui.industrialnexus.steelworks.machine_interface.check.arc_furnace.additives': ["Entrada de Aditivos", "Additive Input"],
    'gui.industrialnexus.steelworks.machine_interface.check.arc_furnace.electrodes': ["Integridade dos Eletrodos", "Electrode Integrity"],
    'gui.industrialnexus.steelworks.machine_interface.check.arc_furnace.slag': ["Saída de Escória", "Slag Output"],
    'gui.industrialnexus.steelworks.machine_interface.check.assembler.tank_0': ["Primeiro Tanque de Entrada", "First Input Tank"],
    'gui.industrialnexus.steelworks.machine_interface.check.assembler.tank_1': ["Segundo Tanque de Entrada", "Second Input Tank"],
    'gui.industrialnexus.steelworks.machine_interface.check.assembler.tank_2': ["Terceiro Tanque de Entrada", "Third Input Tank"],
    'gui.industrialnexus.steelworks.machine_interface.check.mixer.tank': ["Fluido Armazenado", "Fluid Stored"],
    'gui.industrialnexus.steelworks.machine_interface.check.refinery.tank_left': ["Tanque de Entrada Esquerdo", "Left Input Tank"],
    'gui.industrialnexus.steelworks.machine_interface.check.refinery.tank_right': ["Tanque de Entrada Direito", "Right Input Tank"],
    'gui.industrialnexus.steelworks.machine_interface.check.sawmill.blade': ["Integridade da Lâmina", "Sawblade Integrity"],
    'gui.industrialnexus.steelworks.machine_interface.option.comparator': ["Saída de Comparador", "Comparator Output"],
    'gui.industrialnexus.steelworks.machine_interface.option.empty': ["Vazio", "Empty"],
    'gui.industrialnexus.steelworks.machine_interface.option.quarter': ["25% Cheio", "25% Filled"],
    'gui.industrialnexus.steelworks.machine_interface.option.half': ["50% Cheio", "50% Filled"],
    'gui.industrialnexus.steelworks.machine_interface.option.three_quarter': ["75% Cheio", "75% Filled"],
    'gui.industrialnexus.steelworks.machine_interface.option.full': ["100% Cheio", "100% Filled"],
    'gui.industrialnexus.steelworks.machine_interface.option.yes': ["Sim", "Yes"],
    'gui.industrialnexus.steelworks.machine_interface.option.no': ["Não", "No"],
    'gui.industrialnexus.steelworks.radio_tower.frequency': ['Frequência', 'Frequency'],
    'gui.industrialnexus.steelworks.radio_tower.khz': ['%1$s kHz', '%1$s kHz'],
    'gui.industrialnexus.steelworks.radio_tower.load': ['Shift + clique para carregar', 'Shift + click to load'],
    'gui.industrialnexus.steelworks.radio_tower.range': ['Alcance', 'Range'],
    'gui.industrialnexus.steelworks.radio_tower.range_m': ['%1$s m', '%1$s m'],
    'gui.industrialnexus.steelworks.radio_tower.save': ['Clique para salvar', 'Click to save'],
    'gui.industrialnexus.steelworks.radio_tower.saved_frequencies': ['Frequências Salvas:', 'Saved Frequencies:'],
    'desc.industrialnexus.wire.attached_to': ['Ligando de %1$s, %2$s, %3$s na dimensão %4$s', 'Linking from %1$s, %2$s, %3$s in Dimension %4$s'],
};
for (const [key, [pt, en]] of Object.entries(GUI_TEXT)) { lang.pt[key] = pt; lang.en[key] = en; }
// nomes dos veios minerais (o tungstênio não existe no Nexus: sem volframita)
const MINERAL_NAMES = {
    alluvial_sift: ['Depósito Aluvial', 'Alluvial Sift'], amethyst_crevasse: ['Fenda de Ametista', 'Amethyst Crevasse'],
    ancient_debris: ['Escavação Arcaica', 'Archaic Digsite'], ancient_seabed: ['Leito Marinho Antigo', 'Ancient Seabed'],
    auricupride: ['Auricuprida', 'Auricupride'], banded_iron: ['Ferro Bandado', 'Banded Iron'], beryl: ['Berilo', 'Beryl'],
    bituminous_coal: ['Carvão Betuminoso', 'Bituminous Coal'], chalcopyrite: ['Calcopirita', 'Chalcopyrite'], cinnabar: ['Cinábrio', 'Cinnabar'],
    cooled_lava_tube: ['Tubo de Lava Resfriado', 'Cooled Lava Tube'], galena: ['Galena', 'Galena'],
    hardened_clay_pan: ['Crosta de Argila', 'Hardened Claypan'], igneous_rock: ['Rocha Ígnea', 'Igneous Rock'], laterite: ['Laterita', 'Laterite'],
    lazulitic_intrusion: ['Intrusão Lazulítica', 'Lazulitic Intrusion'], mephitic_quarzite: ['Quartzito Mefítico', 'Mephitic Quarzite'],
    nether_silt: ['Lodo das Almas', 'Soul Silt'], pentlandite: ['Pentlandita', 'Pentlandite'], rich_auricupride: ['Auricuprida Rica', 'Rich Auricupride'],
    silt: ['Lodo', 'Silt'], uraninite: ['Uraninita', 'Uraninite'],
};
for (const [name, [pt, en]] of Object.entries(MINERAL_NAMES)) { lang.pt[`mineral.${NS}.${name}`] = pt; lang.en[`mineral.${NS}.${name}`] = en; }
// ── fatia 8q: os aldeões do IE ({@code Villages}) ─────────────────────────────────────────────
// quatro profissões (o alfaiate espera os shaders): a roupa no aldeão e no aldeão-zumbi, o nome, o bloco de trabalho que
// eles procuram, o presente ao herói da aldeia, o baú das casas e as casas das cinco aldeias
const VILLAGER_PROFESSIONS = {
    engineer: ['Engenheiro Estrutural', 'Structural Engineer'], machinist: ['Mecânico', 'Machinist'],
    electrician: ['Eletricista', 'Electrician'], gunsmith: ['Espingardeiro', 'Gunsmith'],
};
for (const kind of ['villager', 'zombie_villager']) {
    const dir = path.join(A, 'textures/entity', kind, 'profession');
    rmrf(path.join(A, 'textures/entity', kind));
    fs.mkdirSync(dir, { recursive: true });
    for (const prof of Object.keys(VILLAGER_PROFESSIONS))
        fs.copyFileSync(path.join(IEA, 'textures/entity', kind, 'profession', `${prof}.png`), path.join(dir, `${prof}.png`));
}
for (const [prof, [pt, en]] of Object.entries(VILLAGER_PROFESSIONS)) {
    lang.pt[`entity.${NS}.villager.${prof}`] = pt;
    lang.en[`entity.${NS}.villager.${prof}`] = en;
}
for (const [key, [pt, en]] of Object.entries({
    [`item.${NS}.map_orevein`]: ['Mapa de Depósito Mineral', 'Mineral Deposit Map'],
    [`desc.${NS}.bluprintz`]: ['PlantaZ Superespeciais', 'Super Special BluPrintz'],
    [`desc.${NS}.bluprintz.congratulations`]: ['Parabéns!', 'Congratulations!'],
    [`desc.${NS}.bluprintz.easter_egg`]: ['Você achou um easter egg!', 'You have found an easter egg!'],
})) { lang.pt[key] = pt; lang.en[key] = en; }
// o bloco de trabalho entra na lista dos que um aldeão sem profissão procura
writeJson(path.join(RES, 'data/minecraft/tags/point_of_interest_type/acquirable_job_site.json'), {
    replace: false, values: ['engineers_crafting_table', 'turntable', 'circuit_table', 'engineers_workbench'].map(p => `${NS}:${p}`) });

/** Uma tabela de saque do IE com os itens do Nexus (as funções que a 26.4 não precisa — os componentes padrão que o
 * NeoForge escreve em todo item — ficam de fora; a planta leva a categoria). */
/** Condição de saque do IE (lista com {@code condition}) no formato da 26.4 (uma só, com {@code type}). */
function convertLootConditions(list) {
    const one = ({ condition, ...rest }) => ({ type: condition, ...rest });
    if (!list?.length) return undefined;
    return list.length === 1 ? one(list[0]) : { type: 'minecraft:all_of', terms: list.map(one) };
}
function convertIeLoot(rel, type) {
    const src = readJson(path.join(IED, 'loot_table', `${rel}.json`));
    const pools = src.pools.map(p => ({
        ...(convertLootConditions(p.conditions) ? { condition: convertLootConditions(p.conditions) } : {}),
        entries: p.entries.map(e => {
            // fatia 8t: os shaders ficaram de fora; a entrada do saco vira vazia, e as chances do resto não mudam
            if (/^immersiveengineering:shader_bag/.test(e.name)) return { type: 'minecraft:empty' };
            const name = mapItem(e.name);
            if (!name) throw new Error(`item sem porte no saque ${rel}: ${e.name}`);
            const out = { type: 'minecraft:item', name };
            const mods = [];
            for (const f of e.functions ?? []) {
                if (f.function === 'minecraft:set_components') {
                    const category = f.components['immersiveengineering:blueprint'];
                    if (category) mods.push({ type: 'minecraft:set_components', components: { [`${NS}:blueprint`]: category } });
                } else if (f.function === 'minecraft:set_count') {
                    mods.push({ type: 'minecraft:set_count', count: f.count, ...(f.add ? { add: true } : {}) });
                } else if (f.function === 'immersiveengineering:revolverperk') {
                    // fatia 8t: as qualidades da peça de revólver do Comando
                    mods.push({ type: `${NS}:revolverperk` });
                } else if (f.function === 'minecraft:enchanted_count_increase') {
                    // fatia 8s: a pilhagem nos illagers
                    mods.push({ type: 'minecraft:enchanted_count_increase', count: f.count, enchantment: f.enchantment,
                        ...(f.limit ? { limit: f.limit } : {}) });
                } else if (f.function === 'immersiveengineering:secret_bluprintz') {
                    const [c] = f.conditions;
                    if (c.condition !== 'minecraft:random_chance') throw new Error(`condição inesperada: ${c.condition}`);
                    mods.push({ type: `${NS}:secret_bluprintz`, condition: { type: 'minecraft:random_chance', chance: c.chance } });
                } else throw new Error(`função de saque sem porte em ${rel}: ${f.function}`);
            }
            if (mods.length) out.modifier = mods.length === 1 ? mods[0] : mods;
            const condition = convertLootConditions(e.conditions);
            if (condition) out.condition = condition;
            if (e.weight) out.weight = e.weight;
            return out;
        }),
        rolls: p.rolls,
        ...(p.bonus_rolls ? { bonus_rolls: p.bonus_rolls } : {}),
    }));
    writeJson(path.join(D, 'loot_table', `${rel}.json`), { type, pools, random_sequence: `${NS}:${rel}` });
}
rmrf(path.join(D, 'loot_table/chests'));
rmrf(path.join(D, 'loot_table/gameplay'));
convertIeLoot('chests/engineers_house', 'minecraft:chest');
for (const prof of Object.keys(VILLAGER_PROFESSIONS)) convertIeLoot(`gameplay/hero_of_the_village/${prof}`, 'minecraft:gift');

// as casas: os blocos do IE viram os do Nexus (o «multiblockslave» é o «dummy»; o que o bloco daqui não tem sai), as
// bancadas vazias perdem os dados (o bloco cria os seus), o caixote leva o baú daqui. O DataVersion fica o da 1.21.1:
// o jogo atualiza sozinho o que é dele.
const HOUSE_PROPS = {
    [`${NS}:engineers_crafting_table`]: ['facing'], [`${NS}:engineers_workbench`]: ['dummy', 'facing'],
    [`${NS}:circuit_table`]: ['dummy', 'facing'], [`${NS}:turntable`]: ['facing'],
    [`${NS}:lantern`]: ['facing', 'waterlogged', 'int_16'], [`${NS}:treated_wood_horizontal_slab`]: ['type', 'waterlogged'],
    [`${NS}:treated_wood_horizontal_stairs`]: ['facing', 'half', 'shape', 'waterlogged'],
};
const HOUSE_EMPTY_BES = new Set(['immersiveengineering:craftingtable', 'immersiveengineering:modworkbench', 'immersiveengineering:circuittable']);
const nbtString = v => ({ t: 8, v });
const houseDir = path.join(D, 'structure/village/houses');
rmrf(path.join(D, 'structure/village'));
fs.mkdirSync(houseDir, { recursive: true });
let houses = 0;
for (const biome of ['plains', 'snowy', 'savanna', 'desert', 'taiga']) {
    for (const prof of Object.keys(VILLAGER_PROFESSIONS)) {
        const file = `${biome}_${prof}.nbt`;
        const doc = loadNbt(path.join(IED, 'structure/village/houses', file));
        const root = doc.root.v;
        for (const entry of root.palette.v) {
            const name = entry.v.Name.v;
            if (!name.startsWith('immersiveengineering:')) continue;
            const id = mapBlock(name);
            if (!id) throw new Error(`bloco sem porte na casa ${file}: ${name}`);
            entry.v.Name = nbtString(id);
            const props = entry.v.Properties?.v ?? {};
            if (props.multiblockslave) { props.dummy = props.multiblockslave; delete props.multiblockslave; }
            const allowed = HOUSE_PROPS[id] ?? [];
            for (const key of Object.keys(props)) if (!allowed.includes(key)) delete props[key];
            if (Object.keys(props).length) entry.v.Properties = { t: 10, v: props };
            else delete entry.v.Properties;
        }
        for (const block of root.blocks.v) {
            const be = block.v.nbt?.v;
            if (!be || !be.id.v.startsWith('immersiveengineering:')) continue;
            if (HOUSE_EMPTY_BES.has(be.id.v)) delete block.v.nbt;
            else if (be.id.v === 'immersiveengineering:woodencrate') {
                be.id = nbtString(`${NS}:crate`);
                be.LootTable = nbtString(`${NS}:chests/engineers_house`);
            } else if (be.id.v === 'immersiveengineering:turntable') be.id = nbtString(`${NS}:turntable`);
            else throw new Error(`entidade de bloco sem porte na casa ${file}: ${be.id.v}`);
        }
        const left = JSON.stringify(doc, (k, v) => typeof v === 'bigint' ? '' : v);
        if (left.includes('immersiveengineering')) throw new Error(`a casa ${file} ainda cita o IE`);
        saveNbt(path.join(houseDir, file), doc);
        houses++;
    }
}
MESH_NOTES.push(`casas de aldeia: ${houses}`);

// ── fatia 8r: o lobo autômato ({@code RobotWolfItem}) ─────────────────────────────────────────────
// as três peles do IE e a variante de lobo no formato da 26.4. O IE não tem desenho de filhote, e o lobo autômato não
// come (logo não cria): o filhote, que só nasce por comando, usa as peles do filhote comum. Sem condições de nascimento,
// a variante nunca é sorteada para um lobo da natureza (no IE, a lista de biomas vazia).
{
    const dir = path.join(A, 'textures/entity/wolf');
    rmrf(dir);
    fs.mkdirSync(dir, { recursive: true });
    for (const t of ['robot', 'robot_tame', 'robot_angry']) fs.copyFileSync(path.join(IEA, 'textures/entity/wolf', `${t}.png`), path.join(dir, `${t}.png`));
    const src = readJson(path.join(IED, 'wolf_variant/robot.json'));
    const ours = t => t.replace('immersiveengineering:', `${NS}:`);
    writeJson(path.join(RES, 'data', NS, 'wolf_variant/robot.json'), {
        assets: { angry: ours(src.angry_texture), tame: ours(src.tame_texture), wild: ours(src.wild_texture) },
        baby_assets: { angry: 'minecraft:entity/wolf/wolf_angry_baby', tame: 'minecraft:entity/wolf/wolf_tame_baby', wild: 'minecraft:entity/wolf/wolf_baby' },
        spawn_conditions: [],
    });
}
// ── fatias 8s–8u: os illagers do IE ({@code EngineerIllager}) ──────────────────────────────────────
// as peles do IE, o saque (o do Fuzileiro sorteia entre esmeralda e varetas de aço), a etiqueta dos invasores e os ovos.
// Os ovos da 26.4 são desenhos por bicho, sem o molde de duas cores que o IE tingia: cada ovo parte do de um illager da
// Mojang (o do saqueador para o Fuzileiro), e o azul-petróleo dele ganha a cor de destaque do ovo do IE, com o mesmo claro
// e escuro de cada pixel.
{
    const ILLAGERS = {
        fusilier: { pt: 'Fuzileiro', en: 'Fusilier', egg: 'pillager', color: 0xAF6866 },
        // o Comando e o Baluarte seguem as duas cores do ovo do IE (corpo e pintas) sobre o ovo do vingador, cujas cores
        // antigas eram 959B9B e 275E61: cada pixel vai à cor do IE com o claro na mesma proporção
        commando: { pt: 'Comando', en: 'Commando', egg: 'vindicator', refs: [0x959B9B, 0x275E61], base: 0x293A1E, spots: 0x959B9B },
        bulwark: { pt: 'Baluarte', en: 'Bulwark', egg: 'vindicator', refs: [0x959B9B, 0x275E61], base: 0x959B9B, spots: 0xC75538 },
    };
    const dir = path.join(A, 'textures/entity/illager');
    rmrf(dir);
    fs.mkdirSync(dir, { recursive: true });
    // a pasta é partilhada (o slime rosa das Following Machines): só os do IE são reescritos
    const hsl = (r, g, b) => {
        r /= 255; g /= 255; b /= 255;
        const max = Math.max(r, g, b), min = Math.min(r, g, b), l = (max + min) / 2, d = max - min;
        if (!d) return [0, 0, l];
        const s = d / (1 - Math.abs(2 * l - 1));
        const h = max === r ? ((g - b) / d + 6) % 6 : max === g ? (b - r) / d + 2 : (r - g) / d + 4;
        return [h * 60, s, l];
    };
    const rgb = (h, s, l) => {
        const c = (1 - Math.abs(2 * l - 1)) * s, x = c * (1 - Math.abs((h / 60) % 2 - 1)), m = l - c / 2;
        const [r, g, b] = h < 60 ? [c, x, 0] : h < 120 ? [x, c, 0] : h < 180 ? [0, c, x] : h < 240 ? [0, x, c] : h < 300 ? [x, 0, c] : [c, 0, x];
        return [r, g, b].map(v => Math.round((v + m) * 255));
    };
    for (const [id, def] of Object.entries(ILLAGERS)) {
        fs.copyFileSync(path.join(IEA, 'textures/entity/illager', `${id}.png`), path.join(dir, `${id}.png`));
        convertIeLoot(`entities/${id}`, 'minecraft:entity');
        lang.pt[`entity.${NS}.${id}`] = def.pt;
        lang.en[`entity.${NS}.${id}`] = def.en;
        const egg = `${id}_spawn_egg`;
        const img = readPng(path.join(VANILLA, 'assets/minecraft/textures/item', `${def.egg}_spawn_egg.png`));
        const hslOf = c => hsl(c >> 16 & 255, c >> 8 & 255, c & 255);
        let tinted = 0;
        for (let i = 0; i < img.data.length; i += 4) {
            if (!img.data[i + 3]) continue;
            const [h, s, l] = hsl(img.data[i], img.data[i + 1], img.data[i + 2]);
            const spot = h >= 160 && h <= 200 && s >= 0.05;
            if (def.color !== undefined) {
                // o Fuzileiro: só as pintas azul-petróleo, no tom do IE e com o mesmo claro
                if (!spot) continue;
                const [th, ts] = hslOf(def.color);
                [img.data[i], img.data[i + 1], img.data[i + 2]] = rgb(th, ts, l);
            } else {
                const [ref, target] = spot ? [def.refs[1], def.spots] : [def.refs[0], def.base];
                if (ref === target) continue;
                const [th, ts, tl] = hslOf(target);
                [img.data[i], img.data[i + 1], img.data[i + 2]] = rgb(th, ts, Math.min(1, l * tl / hslOf(ref)[2]));
            }
            if (spot) tinted++;
        }
        if (!tinted) throw new Error(`ovo sem azul-petróleo para tingir: ${def.egg}`);
        const out = path.join(A, 'textures/item/steelworks', `${egg}.png`);
        writePng(out, img);
        writeJson(path.join(A, 'models/item', `${egg}.json`), { parent: 'minecraft:item/generated', textures: { layer0: `${NS}:item/steelworks/${egg}` } });
        itemDef(egg, `${NS}:item/${egg}`);
        lang.pt[`item.${NS}.${egg}`] = `Ovo Gerador de ${def.pt}`;
        lang.en[`item.${NS}.${egg}`] = `${def.en} Spawn Egg`;
    }
    writeJson(path.join(RES, 'data/minecraft/tags/entity_type/raiders.json'), { replace: false,
        values: Object.keys(ILLAGERS).map(id => `${NS}:${id}`) });
    // fatia 8u: a conquista «Armas superiores» (main/kill_illager) que abre os ataques dos engenheiros, com os mesmos três
    // jeitos; sem aba nem prêmio (o Steelworks não tem a árvore de conquistas do IE, e o prêmio era um shader)
    const raider = { type: 'minecraft:entity_properties', entity: 'this', predicate: { 'minecraft:entity_type': '#minecraft:raiders' } };
    const holding = item => ({ 'minecraft:equipment': { mainhand: { items: `${NS}:${item}` } } });
    const projectile = [{ expected: true, id: '#minecraft:is_projectile' }];
    writeJson(path.join(D, 'advancement/steelworks/kill_illager.json'), {
        criteria: {
            chemthrower_kill: { trigger: 'minecraft:player_killed_entity',
                conditions: { entity: raider, killing_blow: { source_entity: holding('chemthrower') } } },
            railgun_kill: { trigger: 'minecraft:player_killed_entity',
                conditions: { entity: raider, killing_blow: { source_entity: holding('railgun'), tags: projectile } } },
            revolver_kill: { trigger: 'minecraft:player_killed_entity',
                conditions: { entity: raider, killing_blow: { source_entity: holding('revolver'), tags: projectile } } },
        },
        requirements: [['revolver_kill', 'railgun_kill', 'chemthrower_kill']],
    });
}
// fatia 8w: a poção líquida e o biodiesel de alto cetano
{
    // as texturas do fluido de poção (brancas, tingidas pela cor da poção)
    for (const t of ['fluid/potion_still', 'fluid/potion_flow']) copyTexture('block', t);
    // o balde de poção: o balde do jogo e, por cima, o líquido do balde de água em tons de cinza, tingido pela poção
    // (no IE, o modelo de recipiente de fluido do NeoForge com a textura da poção)
    const bucket = readPng(path.join(VANILLA, 'assets/minecraft/textures/item/bucket.png'));
    const water = readPng(path.join(VANILLA, 'assets/minecraft/textures/item/water_bucket.png'));
    if (bucket.w !== water.w || bucket.h !== water.h) throw new Error('baldes do jogo de tamanhos diferentes');
    const mask = { w: water.w, h: water.h, data: Buffer.alloc(water.data.length) };
    const lum = i => 0.299 * water.data[i] + 0.587 * water.data[i + 1] + 0.114 * water.data[i + 2];
    const differs = i => water.data[i + 3] && (water.data[i] !== bucket.data[i] || water.data[i + 1] !== bucket.data[i + 1]
        || water.data[i + 2] !== bucket.data[i + 2] || water.data[i + 3] !== bucket.data[i + 3]);
    let brightest = 0, pixels = 0;
    for (let i = 0; i < water.data.length; i += 4) if (differs(i)) { brightest = Math.max(brightest, lum(i)); pixels++; }
    if (!pixels) throw new Error('o balde de água não difere do balde vazio');
    for (let i = 0; i < water.data.length; i += 4) {
        if (!differs(i)) continue;
        const g = Math.round(255 * lum(i) / brightest);
        mask.data[i] = mask.data[i + 1] = mask.data[i + 2] = g;
        mask.data[i + 3] = 255;
    }
    fs.mkdirSync(path.join(A, 'textures/item/steelworks'), { recursive: true });
    writePng(path.join(A, 'textures/item/steelworks/potion_bucket_fluid.png'), mask);
    writeJson(path.join(A, 'models/item/potion_bucket.json'), { parent: 'minecraft:item/generated',
        textures: { layer0: 'minecraft:item/bucket', layer1: `${NS}:item/steelworks/potion_bucket_fluid` } });
    writeJson(path.join(A, 'items/potion_bucket.json'), { model: { type: 'minecraft:model', model: `${NS}:item/potion_bucket`,
        tints: [{ type: 'minecraft:constant', value: -1 }, { type: 'minecraft:potion', default: -13083194 }] } });
    lang.pt[`item.${NS}.potion_bucket`] = 'Balde de %1$s';
    lang.en[`item.${NS}.potion_bucket`] = 'Bucket of %1$s';
    lang.pt[`fluid.${NS}.potion`] = 'Poção';
    lang.en[`fluid.${NS}.potion`] = 'Potion';
    lang.pt[`desc.${NS}.steelworks.potion_mod`] = 'Poção adicionada por %1$s';
    lang.en[`desc.${NS}.steelworks.potion_mod`] = 'Potion added by %1$s';
    // o biodiesel de alto cetano: um fluido do Industrial Core como o biodiesel, com as texturas dele (como no IE)
    const hpb = 'high_power_biodiesel';
    writeJson(path.join(A, 'blockstates', `${hpb}.json`), { variants: { '': { model: `${NS}:block/fluid/${hpb}` } } });
    writeJson(path.join(A, 'models/block/fluid', `${hpb}.json`), { textures: { particle: `${NS}:block/fluid/biodiesel_still` } });
    fs.copyFileSync(path.join(A, 'textures/item/biodiesel_bucket.png'), path.join(A, 'textures/item', `${hpb}_bucket.png`));
    writeJson(path.join(A, 'models/item', `${hpb}_bucket.json`), { parent: 'minecraft:item/generated',
        textures: { layer0: `${NS}:item/${hpb}_bucket` } });
    itemDef(`${hpb}_bucket`, `${NS}:item/${hpb}_bucket`);
    lang.pt[`block.${NS}.${hpb}`] = 'Biodiesel de Alto Cetano';
    lang.en[`block.${NS}.${hpb}`] = 'High-Cetane Biodiesel';
    lang.pt[`item.${NS}.${hpb}_bucket`] = 'Balde de Biodiesel de Alto Cetano';
    lang.en[`item.${NS}.${hpb}_bucket`] = 'Bucket of High-Cetane Biodiesel';
    // os rótulos c: que o lança-químicos, a furadeira e o gerador a diesel leem
    writeJson(path.join(RES, 'data/c/tags/fluid/potion.json'), { replace: false, values: [`${NS}:potion`] });
    writeJson(path.join(RES, 'data/c/tags/fluid', `${hpb}.json`), { replace: false, values: [`${NS}:${hpb}`] });
}
lang.pt[`itemGroup.${NS}.steelworks`] = 'Steelworks';
lang.en[`itemGroup.${NS}.steelworks`] = 'Steelworks';
for (const [code, file] of [['pt', 'pt_br'], ['en', 'en_us']]) {
    const sorted = Object.fromEntries(Object.keys(lang[code]).sort().map(k => [k, lang[code][k]]));
    writeJson(path.join(A, 'lang', `${file}.json`), sorted);
}

// ── relatório ───────────────────────────────────────────────────────────────────────────────
const report = [
    `blocos novos: ${Object.keys(BLOCKS).length}, itens novos: ${Object.keys(ITEMS).length}`,
    `receitas escritas: ${written}, de máquina escritas: ${machineWritten}, de fora: ${skipped.length}, de máquina (para depois): ${pending.length}`,
    `listas feitas no código: ${inCode.length} (${inCode.join(', ')})`,
    `arquivos de etiqueta: ${tagFiles}`,
    ...MESH_NOTES,
    '',
    ...skipped.filter(s => !s.startsWith('falta item')),
];
// os blocos do IE que ainda não têm id no Nexus: o que falta portar
const ieMissing = fs.readdirSync(path.join(IEA, 'blockstates')).map(f => f.replace(/\.json$/, '')).filter(b => !MAP[b]);
report.push(`blocos do IE sem porte: ${ieMissing.length} (lista em build/steelworks-relatorio.txt)`);
fs.mkdirSync(path.join(ROOT, 'build'), { recursive: true });
fs.writeFileSync(path.join(ROOT, 'build/steelworks-relatorio.txt'), [...report, '', ...skipped.filter(s => s.startsWith('falta item')),
    '', ...pending, '', ...ieMissing.map(b => `bloco do IE sem porte: ${b}`)].join('\n') + '\n');
console.log(report.join('\n'));
