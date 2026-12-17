// Texturas do mod original no Armazenamento Avançado.
//
// O dono pediu as texturas do mod em que a ideia se baseia, em vez das desenhadas por código. Este passo copia (e, onde
// o bloco daqui é um cubo e o de lá é uma peça de cabo, compõe) as imagens da pasta descompactada do mod para os nomes
// que os modelos daqui usam. As imagens são do Applied Energistics 2 (AlgorithmX2 e colaboradores), licença
// CC BY-NC-SA 3.0: crédito obrigatório, sem uso comercial, e quem redistribuir mantém a mesma licença.
//
// A pasta de origem vem de AE2_ORIGINAL ou do caminho padrão abaixo. Sem ela, nada é copiado e o gerador principal
// deixa em paz as texturas que já estão no projeto.
import fs from 'node:fs';
import path from 'node:path';
import { readPng, writePng, blank, paste } from './png_leitura.mjs';

const SOURCE = process.env.AE2_ORIGINAL
    || 'C:/Users/Tainan/Downloads/Base Extras/Armazenamento/appliedenergistics2-26.1.15-beta/assets/ae2/textures';
const NS = 'industrialnexus';
const OUT = path.join('src/main/resources/assets', NS);
const tex = name => `${NS}:block/storage/${name}`;

const DISKS = [1, 4, 16, 64, 256];
const FLUID_DISKS = [1, 4, 16, 64, 256];
const COLORS = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple', 'blue', 'brown', 'green', 'red', 'black'];

/** Cópias diretas: nome daqui → arquivo de lá (sem .png). */
const COPIES = {
    'item/disk_housing': 'item/item_cell_housing',
    'item/data_processor': 'item/logic_processor',
    'item/advanced_processor': 'item/engineering_processor',
    'item/resonant_quartz': 'item/certus_quartz_crystal',
    'item/charged_resonant_quartz': 'item/certus_quartz_crystal_charged',
    'item/signal_crystal': 'item/fluix_crystal',
    'item/blank_pattern': 'item/blank_pattern',
    'item/crafting_pattern': 'item/crafting_pattern',
    'item/wireless_terminal': 'item/wireless_terminal',
    'item/linked_crystal': 'item/quantum_entangled_singularity',
    ...Object.fromEntries(DISKS.map(k => [`item/storage_disk_${k}k`, `item/item_storage_cell_${k}k`])),
    ...Object.fromEntries(FLUID_DISKS.map(k => [`item/fluid_disk_${k}k`, `item/fluid_storage_cell_${k}k`])),
    'item/redstone_card': 'item/card_redstone',
    'item/capacity_card': 'item/card_capacity',
    'item/inverter_card': 'item/card_inverter',
    'item/fuzzy_card': 'item/card_fuzzy',
    'item/resonant_quartz_sword': 'item/certus_quartz_sword',
    'item/nether_quartz_sword': 'item/nether_quartz_sword',
    'item/resonant_quartz_cutting_knife': 'item/certus_quartz_cutting_knife',
    'item/nether_quartz_cutting_knife': 'item/nether_quartz_cutting_knife',
    'item/signal_crystal_sword': 'item/fluix_sword',
    'item/signal_crystal_pickaxe': 'item/fluix_pickaxe',
    'item/signal_crystal_axe': 'item/fluix_axe',
    'item/signal_crystal_shovel': 'item/fluix_shovel',
    'item/signal_crystal_hoe': 'item/fluix_hoe',
    'block/storage/tiny_tnt': 'block/tiny_tnt',
    'block/storage/crank': 'block/crank',
    'item/resonant_quartz_dust': 'item/certus_quartz_dust',
    'item/meteoric_dust': 'item/sky_dust',
    'block/storage/meteoric_chest': 'block/skychest',
    'block/storage/smooth_meteoric_chest': 'block/skyblockchest',
    'block/storage/sky_stone_tank': 'block/sky_stone_tank',
    'gui/storage/meteoric_chest': 'guis/skychest',
    'item/nether_quartz_pickaxe': 'item/nether_quartz_pickaxe',
    'item/nether_quartz_axe': 'item/nether_quartz_axe',
    'item/nether_quartz_shovel': 'item/nether_quartz_shovel',
    'item/nether_quartz_hoe': 'item/nether_quartz_hoe',
    'item/nether_quartz_wrench': 'item/nether_quartz_wrench',
    'block/storage/quartz_fixture': 'block/quartz_fixture',
    'block/storage/creative_energy_cell': 'block/creative_energy_cell',
    'block/storage/energy_acceptor': 'block/energy_acceptor',
    'item/resonant_quartz_pickaxe': 'item/certus_quartz_pickaxe',
    'item/resonant_quartz_axe': 'item/certus_quartz_axe',
    'item/resonant_quartz_shovel': 'item/certus_quartz_shovel',
    'item/resonant_quartz_hoe': 'item/certus_quartz_hoe',
    'item/resonant_quartz_wrench': 'item/certus_quartz_wrench',
    'item/portable_disk_housing': 'item/portable_cell_item_housing',
    'item/portable_disk_led': 'item/portable_cell_led',
    'item/portable_disk_screen': 'item/portable_cell_screen',
    'item/portable_fluid_disk_housing': 'item/portable_cell_fluid_housing',
    'item/portable_disk_side_1k': 'item/portable_cell_side_1k',
    'item/portable_disk_side_4k': 'item/portable_cell_side_4k',
    'item/portable_disk_side_16k': 'item/portable_cell_side_16k',
    'item/portable_disk_side_64k': 'item/portable_cell_side_64k',
    'item/portable_disk_side_256k': 'item/portable_cell_side_256k',
    'item/memory_card_base': 'item/memory_card_base',
    'item/memory_card_led': 'item/memory_card_led',
    'item/view_disk': 'item/view_cell',
    'block/storage/disk_workbench_top': 'block/cell_workbench_top',
    'block/storage/disk_workbench_side': 'block/cell_workbench_side',
    'gui/storage/cellworkbench': 'guis/cellworkbench',
    'item/spatial_disk_2': 'item/spatial_storage_cell_2',
    'item/spatial_disk_8': 'item/spatial_storage_cell_16',
    'item/spatial_disk_16': 'item/spatial_storage_cell_128',
    'block/storage/spatial_io_port_front': 'block/spatial_io_port_front',
    'block/storage/spatial_io_port_side': 'block/spatial_io_port_side',
    'block/storage/spatial_io_port_top': 'block/spatial_io_port_top',
    'gui/storage/spatialio': 'guis/spatialio',
    'gui/storage/vibchamber': 'guis/vibchamber',
    'gui/storage/condenser': 'guis/condenser',
    'item/matter_ball': 'item/matter_ball',
    'item/singularity': 'item/singularity',
    'block/storage/dense_energy_cell_front': 'block/dense_energy_cell_4',
    'block/storage/vibration_chamber_front': 'block/vibration_chamber_front',
    'block/storage/vibration_chamber_side': 'block/vibration_chamber_side',
    'block/storage/vibration_chamber_top': 'block/vibration_chamber_top',
    'block/storage/matter_condenser': 'block/condenser',
    'block/storage/resonant_quartz_block': 'block/quartz_block',
    'block/storage/cut_resonant_quartz': 'block/cut_quartz_block',
    'block/storage/smooth_resonant_quartz': 'block/smooth_quartz_block',
    'block/storage/resonant_quartz_bricks': 'block/quartz_bricks',
    'block/storage/chiseled_resonant_quartz_side': 'block/chiseled_quartz_block_side',
    'block/storage/chiseled_resonant_quartz_top': 'block/chiseled_quartz_block_top',
    'block/storage/chiseled_resonant_quartz_bottom': 'block/chiseled_quartz_block_bottom',
    'block/storage/resonant_quartz_pillar_side': 'block/quartz_pillar_side',
    'block/storage/resonant_quartz_pillar_top': 'block/quartz_pillar_top',
    'block/storage/signal_crystal_block': 'block/fluix_block',
    'block/storage/meteoric_stone': 'block/sky_stone_block',
    'block/storage/smooth_meteoric_stone': 'block/smooth_sky_stone_block',
    'block/storage/meteoric_stone_bricks': 'block/sky_stone_brick',
    'block/storage/small_meteoric_stone_bricks': 'block/sky_stone_small_brick',
    'block/storage/disk_chest_front': 'block/chest/front_item',
    'block/storage/disk_chest_top': 'block/chest/top_item',
    'block/storage/budding_resonant_quartz': 'block/flawless_budding_quartz',
    'block/storage/small_quartz_bud': 'block/small_quartz_bud',
    'block/storage/medium_quartz_bud': 'block/medium_quartz_bud',
    'block/storage/large_quartz_bud': 'block/large_quartz_bud',
    'block/storage/quartz_cluster': 'block/quartz_cluster',
    'block/storage/growth_accelerator_side': 'block/growth_accelerator_side',
    'block/storage/growth_accelerator_top': 'block/growth_accelerator_top',
    'block/storage/growth_accelerator_bottom': 'block/growth_accelerator_bottom',
    'item/entropy_manipulator': 'item/entropy_manipulator',
    'item/charged_staff': 'item/charged_staff',
    'item/tool_base': 'item/tool_base',
    'item/meteorite_compass': 'item/meteorite_compass',
    'item/color_applicator_tip_bright': 'item/color_applicator_tip_bright',
    'item/color_applicator_tip_medium': 'item/color_applicator_tip_medium',
    'item/color_applicator_tip_dark': 'item/color_applicator_tip_dark',
    'gui/storage/terminal': 'guis/terminal',
    'gui/storage/inscriber': 'guis/inscriber',
    'gui/storage/crafting': 'guis/crafting',
    'gui/storage/storagebus': 'guis/storagebus',
    'gui/storage/pattern_provider': 'guis/pattern_provider',
    'gui/storage/molecular_assembler': 'guis/molecular_assembler',
    'block/storage/inscriber': 'block/inscriber',
    'block/storage/charger': 'block/charger',
    'block/storage/wireless_access_point': 'block/wireless_access_point',
    'gui/storage/drive': 'guis/drive',
    'gui/storage/io_port': 'guis/io_port',
    'gui/storage/interface': 'guis/interface',
    'block/storage/casing': 'block/generics/side',
    'block/storage/casing_top': 'block/generics/top',
    'block/storage/controller': 'block/controller_powered',
    'block/storage/disk_bay_front': 'block/drive/drive_front',
    'block/storage/disk_io_port_front': 'block/io_port_front',
    'block/storage/disk_io_port_side': 'block/io_port_side',
    'block/storage/disk_io_port_top': 'block/io_port_top',
    'block/storage/network_energy_cell_front': 'block/energy_cell_4',
    'block/storage/network_interface_front': 'block/interface',
    'block/storage/pattern_provider_front': 'block/pattern_provider',
    'block/storage/long_range_bridge_side': 'block/quantum_ring',
    'block/storage/placement_plane_front': 'part/formation_plane',
    'block/storage/breaking_plane_front': 'part/annihilation_plane',
    'block/storage/data_cable': 'part/cable/glass/transparent',
    'block/storage/covered_data_cable': 'part/cable/covered/transparent',
    ...Object.fromEntries(COLORS.map(color => [`block/storage/covered_data_cable_${color}`, `part/cable/covered/${color}`])),
    'block/storage/dense_data_cable': 'part/cable/dense_covered/transparent',
    'block/storage/smart_data_cable': 'part/cable/smart/transparent',
    ...Object.fromEntries(COLORS.map(color => [`block/storage/smart_data_cable_${color}`, `part/cable/smart/${color}`])),
    'block/storage/dense_smart_data_cable': 'part/cable/dense_smart/transparent',
    ...Object.fromEntries(COLORS.map(color => [`block/storage/dense_smart_data_cable_${color}`, `part/cable/dense_smart/${color}`])),
    'block/storage/spatial_anchor_front': 'block/spatial_anchor_front',
    'block/storage/spatial_anchor_side': 'block/spatial_anchor_side',
    'block/storage/spatial_anchor_top': 'block/spatial_anchor_top',
    ...Object.fromEntries(COLORS.map(color => [`block/storage/dense_data_cable_${color}`, `part/cable/dense_covered/${color}`])),
    ...Object.fromEntries(COLORS.map(color => [`block/storage/data_cable_${color}`, `part/cable/glass/${color}`])),
};

// as cores do cabo sem tinta, que tingem as luzes dos terminais
const DARK = 0x2e2448, MEDIUM = 0x8b479b, BRIGHT = 0xd7bbec;
/** Composições: nome daqui → camadas de lá, de baixo para cima; uma camada pode ter cor (máscara branca tingida) ou ser só uma cor de fundo. */
const COMPOSED = {
    'block/storage/terminal_front': ['part/monitor_front', ['part/terminal_dark', DARK], ['part/terminal_medium', MEDIUM], ['part/terminal_bright', BRIGHT]],
    'block/storage/crafting_terminal_front': ['part/monitor_front', ['part/crafting_terminal_dark', DARK], ['part/crafting_terminal_medium', MEDIUM], ['part/crafting_terminal_bright', BRIGHT]],
    'block/storage/import_bus_front': ['part/monitor_back', 'part/import_bus'],
    'block/storage/storage_monitor_front': ['part/monitor_front', ['part/storage_monitor_medium', MEDIUM], ['part/storage_monitor_bright', BRIGHT]],
    'block/storage/crafting_coprocessor': ['block/crafting/unit_base', 'block/crafting/accelerator', 'block/crafting/accelerator_light'],
    'block/storage/toggle_link': ['part/monitor_back', 'part/toggle_bus'],
    'block/storage/spatial_pylon': ['block/spatial_pylon/base', 'block/spatial_pylon/dim'],
    'block/storage/pattern_access_front': ['part/monitor_front', ['part/pattern_access_terminal_dark', DARK], ['part/pattern_access_terminal_medium', MEDIUM], ['part/pattern_access_terminal_bright', BRIGHT]],
    'block/storage/crafting_unit': ['block/crafting/unit_base', 'block/crafting/unit'],
    'block/storage/crafting_storage_1k': ['block/crafting/unit_base', 'block/crafting/1k_storage', 'block/crafting/1k_storage_light'],
    'block/storage/crafting_storage_4k': ['block/crafting/unit_base', 'block/crafting/4k_storage', 'block/crafting/4k_storage_light'],
    'block/storage/crafting_storage_16k': ['block/crafting/unit_base', 'block/crafting/16k_storage', 'block/crafting/16k_storage_light'],
    'block/storage/crafting_storage_64k': ['block/crafting/unit_base', 'block/crafting/64k_storage', 'block/crafting/64k_storage_light'],
    'block/storage/crafting_storage_256k': ['block/crafting/unit_base', 'block/crafting/256k_storage', 'block/crafting/256k_storage_light'],
    'block/storage/crafting_monitor_front': ['block/crafting/unit_base', 'block/crafting/monitor', ['block/crafting/monitor_light_dark', DARK], ['block/crafting/monitor_light_medium', MEDIUM], ['block/crafting/monitor_light_bright', BRIGHT]],
    'block/storage/conversion_monitor_front': ['part/monitor_front', ['part/conversion_monitor_medium', MEDIUM], ['part/conversion_monitor_bright', BRIGHT]],
    'block/storage/quartz_glass': ['block/glass/quartz_glass_a', 'block/glass/quartz_glass_frame1111'],
    'block/storage/p2p_tunnel_front': ['part/monitor_back', 'part/p2p_tunnel_front'],
    'block/storage/export_bus_front': ['part/monitor_back', 'part/export_bus'],
    'block/storage/fluid_import_bus_front': ['part/monitor_back', 'part/import_bus'],
    'block/storage/fluid_export_bus_front': ['part/monitor_back', 'part/export_bus'],
    'block/storage/storage_bus_front': ['part/monitor_back', 'part/storage_bus'],
    'block/storage/level_emitter_front': ['part/monitor_back', 'part/level_emitter_off'],
    'block/storage/pattern_assembler_front': [0x1c1a2e, 'block/molecular_assembler'],
    'block/storage/long_range_bridge_front': [0x1c1a2e, 'block/quantum_link'],
};

/** Os nomes que este passo cuida; o gerador principal não redesenha os que já existem. */
export const TARGETS = new Set([...Object.keys(COPIES), ...Object.keys(COMPOSED)]);

const target = name => path.join(OUT, 'textures', name + '.png');
const source = name => path.join(SOURCE, name + '.png');
const writeJson = (file, value) => { fs.mkdirSync(path.dirname(file), { recursive: true }); fs.writeFileSync(file, JSON.stringify(value, null, 2) + '\n'); };

function tinted(image, color) {
    const out = { width: image.width, height: image.height, px: new Uint8Array(image.px) };
    for (let i = 0; i < out.px.length; i += 4) {
        out.px[i] = Math.round(out.px[i] * ((color >> 16) & 255) / 255);
        out.px[i + 1] = Math.round(out.px[i + 1] * ((color >> 8) & 255) / 255);
        out.px[i + 2] = Math.round(out.px[i + 2] * (color & 255) / 255);
    }
    return out;
}

export function applyOriginals() {
    if (!fs.existsSync(SOURCE)) {
        console.log('Texturas originais: pasta de origem não achada, nada copiado (' + SOURCE + ').');
        return false;
    }
    for (const [name, from] of Object.entries(COPIES)) {
        fs.mkdirSync(path.dirname(target(name)), { recursive: true });
        fs.copyFileSync(source(from), target(name));
        // as animadas trazem o arquivo de quadros junto
        if (fs.existsSync(source(from) + '.mcmeta')) fs.copyFileSync(source(from) + '.mcmeta', target(name) + '.mcmeta');
        else if (fs.existsSync(target(name) + '.mcmeta')) fs.rmSync(target(name) + '.mcmeta');
    }
    for (const [name, layers] of Object.entries(COMPOSED)) {
        const image = blank(16, 16);
        for (const layer of layers) {
            if (typeof layer === 'number') {
                for (let i = 0; i < image.px.length; i += 4) { image.px[i] = (layer >> 16) & 255; image.px[i + 1] = (layer >> 8) & 255; image.px[i + 2] = layer & 255; image.px[i + 3] = 255; }
            } else if (Array.isArray(layer)) {
                paste(image, tinted(readPng(source(layer[0])), layer[1]), 0, 0, 0, 0, 16, 16);
            } else {
                paste(image, readPng(source(layer)), 0, 0, 0, 0, 16, 16);
            }
        }
        writePng(target(name), image);
    }

    // modelos: o topo das máquinas usa a chapa de cima de lá, e os blocos que lá são iguais por todos os lados viram cubos
    const models = path.join(OUT, 'models', 'block');
    for (const file of fs.readdirSync(models)) {
        if (!file.endsWith('.json')) continue;
        const full = path.join(models, file);
        const json = JSON.parse(fs.readFileSync(full, 'utf8'));
        if (json.parent === 'minecraft:block/orientable' && json.textures?.top === tex('casing')) {
            json.textures.top = tex('casing_top');
            writeJson(full, json);
        }
    }
    // os que lá são modelos 3D: o modelo vem junto, apontando para a textura copiada
    const MODELS = path.join(SOURCE, '..', 'models', 'block');
    const model3d = (from, to, texture) => {
        const json = JSON.parse(fs.readFileSync(path.join(MODELS, from + '.json'), 'utf8').split(`ae2:block/${texture}`).join(tex(texture)));
        delete json.render_type;
        writeJson(path.join(models, to + '.json'), json);
    };
    model3d('inscriber', 'circuit_press', 'inscriber');
    model3d('charger', 'quartz_charger', 'charger');
    // os itens que lá são modelos 3D: o modelo vem junto, com as texturas copiadas
    const item3d = (from, to) => {
        const json = JSON.parse(fs.readFileSync(path.join(SOURCE, '..', 'models', 'item', from + '.json'), 'utf8').split('ae2:item/').join(`${NS}:item/`));
        delete json.render_type;
        writeJson(path.join(OUT, 'models', 'item', to + '.json'), json);
    };
    item3d('matter_cannon', 'matter_cannon');
    item3d('meteorite_compass_base', 'meteorite_compass_base');
    item3d('meteorite_compass_pointer', 'meteorite_compass_pointer');
    // a luminária: os dois modelos de bloco e o do item, com a textura copiada
    const fixture = (folder, from, to) => writeJson(path.join(OUT, 'models', folder, to + '.json'), (json => { delete json.render_type; return json; })(
        JSON.parse(fs.readFileSync(path.join(SOURCE, '..', 'models', folder, from + '.json'), 'utf8').split('ae2:block/').join(`${NS}:block/storage/`))));
    fixture('block', 'quartz_fixture_standing', 'quartz_fixture_standing');
    fixture('block', 'quartz_fixture_wall', 'quartz_fixture_wall');
    fixture('item', 'quartz_fixture', 'quartz_fixture');
    fixture('block', 'quartz_fixture_standing_odd', 'light_detector_standing');
    fixture('block', 'quartz_fixture_wall_odd', 'light_detector_wall');
    fixture('block', 'tiny_tnt', 'tiny_tnt');
    fixture('block', 'crank_base', 'crank_base');
    fixture('block', 'crank_handle', 'crank_handle');
    fixture('block', 'sky_stone_tank', 'meteoric_tank');
    item3d('color_applicator_colored', 'color_applicator');
    model3d('wireless_access_point_chassis', 'wireless_access_point', 'wireless_access_point');
    model3d('wireless_access_point_on', 'wireless_access_point_antenna', 'wireless_access_point');
    writeJson(path.join(OUT, 'blockstates', 'wireless_access_point.json'), { multipart: [
        { apply: { model: `${NS}:block/wireless_access_point` } }, { apply: { model: `${NS}:block/wireless_access_point_antenna` } }] });
    const cube = (name, texture) => writeJson(path.join(models, name + '.json'), { parent: 'minecraft:block/cube_all', textures: { all: tex(texture) } });
    cube('network_energy_cell', 'network_energy_cell_front');
    cube('network_interface', 'network_interface_front');
    cube('pattern_provider', 'pattern_provider_front');
    cube('pattern_assembler', 'pattern_assembler_front');
    writeJson(path.join(models, 'disk_io_port.json'), { parent: 'minecraft:block/orientable',
        textures: { top: tex('disk_io_port_top'), front: tex('disk_io_port_front'), side: tex('disk_io_port_side') } });
    writeJson(path.join(models, 'long_range_bridge.json'), { parent: 'minecraft:block/orientable',
        textures: { top: tex('long_range_bridge_side'), front: tex('long_range_bridge_front'), side: tex('long_range_bridge_side') } });

    fs.writeFileSync(path.join(OUT, 'textures', 'block', 'storage', 'CREDITOS.txt'),
        'As texturas desta pasta e as dos itens do Armazenamento Avançado vêm do Applied Energistics 2\n'
        + '(AlgorithmX2 e colaboradores, https://github.com/AppliedEnergistics/Applied-Energistics-2),\n'
        + 'licença Creative Commons BY-NC-SA 3.0: crédito aos autores, sem uso comercial, mesma licença ao redistribuir.\n'
        + 'A lista do que veio de onde está em docs/ferramentas/armazenamento_originais.mjs.\n');
    console.log(`Texturas originais: ${Object.keys(COPIES).length} copiadas e ${Object.keys(COMPOSED).length} compostas.`);
    return true;
}
