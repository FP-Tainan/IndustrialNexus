// Junta Craft Energy + IC2 Reborn + BuildCraft Reborn + Industrial Machines em src/ do Industrial Nexus.
// Refazível: apaga e reescreve C:/Projetos/IndustrialNexus/src a cada corrida.
// Uso: node juntar.mjs [--dry]
import fs from 'node:fs';
import path from 'node:path';

const P = 'C:/Projetos';
const OUT = `${P}/IndustrialNexus`;
const NS = 'industrialnexus';
const DRY = process.argv.includes('--dry');

const MODS = [
  { name: 'energy', dir: 'craft-energy', ns: 'craftenergy', pkg: 'net.craftenergy' },
  { name: 'ic2', dir: 'ic2-reborn', ns: 'ic2reborn', pkg: 'net.ic2reborn' },
  { name: 'buildcraft', dir: 'BuildCraft-Reborn', ns: 'buildcraftreborn', pkg: 'net.buildcraftreborn' },
  { name: 'machines', dir: 'IndustrialMachines', ns: 'industrialmachines', pkg: 'net.industrialmachines' },
];

const TEXT_EXT = new Set(['.java', '.json', '.mcmeta', '.md', '.txt', '.properties', '.obj', '.mtl', '.fsh', '.vsh', '.glsl']);
const isText = p => TEXT_EXT.has(path.extname(p).toLowerCase());

// ---------- leitura ----------
function walk(dir, base = dir, acc = []) {
  if (!fs.existsSync(dir)) return acc;
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, e.name);
    if (e.isDirectory()) walk(full, base, acc);
    else acc.push(path.relative(base, full).split(path.sep).join('/'));
  }
  return acc;
}

function load(mod) {
  const files = new Map(); // caminho relativo a src/ -> string | Buffer
  const src = `${P}/${mod.dir}/src`;
  for (const rel of walk(src)) {
    if (rel.endsWith('/fabric.mod.json')) continue; // escrito à parte
    const buf = fs.readFileSync(`${src}/${rel}`);
    files.set(rel, isText(rel) ? buf.toString('utf8') : buf);
  }
  return files;
}

// ---------- operações ----------
function replaceAll(files, from, to, filter = () => true) {
  let n = 0;
  for (const [p, c] of files) {
    if (typeof c !== 'string' || !filter(p)) continue;
    if (c.includes(from)) { files.set(p, c.split(from).join(to)); n++; }
  }
  return n;
}

function renamePath(files, from, to) {
  if (!files.has(from)) return false;
  files.set(to, files.get(from));
  files.delete(from);
  return true;
}

const log = [];

/** Troca um id de registro dentro de um módulo: arquivos, referências em todos os módulos e strings Java. */
function renameId(all, mod, oldId, newId, javaFiles = []) {
  const files = all.get(mod.name);
  const ns = mod.ns;
  const moved = [];
  for (const sub of ['main', 'gametest']) {
    const a = `${sub}/resources/assets/${ns}`, d = `${sub}/resources/data/${ns}`;
    for (const dir of ['blockstates', 'items', 'models/block', 'models/item']) {
      if (renamePath(files, `${a}/${dir}/${oldId}.json`, `${a}/${dir}/${newId}.json`)) moved.push(`${dir}/${oldId}.json`);
    }
    for (const dir of ['textures/block', 'textures/item']) {
      for (const ext of ['.png', '.png.mcmeta']) {
        if (renamePath(files, `${a}/${dir}/${oldId}${ext}`, `${a}/${dir}/${newId}${ext}`)) moved.push(`${dir}/${oldId}${ext}`);
      }
    }
    for (const dir of ['loot_table/blocks', 'recipe']) {
      if (renamePath(files, `${d}/${dir}/${oldId}.json`, `${d}/${dir}/${newId}.json`)) moved.push(`${dir}/${oldId}.json`);
    }
  }
  let refs = 0;
  for (const [, f] of all) {
    for (const [a, b] of [
      [`${ns}:${oldId}"`, `${ns}:${newId}"`],
      [`${ns}:block/${oldId}"`, `${ns}:block/${newId}"`],
      [`${ns}:item/${oldId}"`, `${ns}:item/${newId}"`],
      [`${ns}:blocks/${oldId}"`, `${ns}:blocks/${newId}"`],
      [`.${ns}.${oldId}"`, `.${ns}.${newId}"`],
      [`.${ns}.${oldId}.`, `.${ns}.${newId}.`],
    ]) refs += replaceAll(f, a, b);
  }
  let java = 0;
  for (const jf of javaFiles) {
    const key = [...files.keys()].find(k => k.endsWith(`/${jf}`));
    if (!key) throw new Error(`${mod.name}: não achei ${jf}`);
    const c = files.get(key);
    if (!c.includes(`"${oldId}"`)) throw new Error(`${mod.name}: "${oldId}" não aparece em ${jf}`);
    files.set(key, c.split(`"${oldId}"`).join(`"${newId}"`));
    java++;
  }
  log.push(`${mod.name}: ${oldId} -> ${newId} (${moved.length} arquivos, ${refs} com referência, ${java} java)`);
}

/** Troca um texto exato em um arquivo Java (pelo fim do caminho); falha se não achar. */
function javaReplace(files, mod, jf, from, to) {
  const key = [...files.keys()].find(k => k.endsWith(`/${jf}`));
  if (!key) throw new Error(`${mod.name}: não achei ${jf}`);
  const c = files.get(key);
  if (!c.includes(from)) throw new Error(`${mod.name}: «${from}» não aparece em ${jf}`);
  files.set(key, c.split(from).join(to));
}

/** Põe as conquistas do módulo numa subpasta, para que as raízes não colidam. */
function moveAdvancements(files, mod, sub) {
  const pre = `main/resources/data/${mod.ns}/advancement/`;
  for (const k of [...files.keys()]) {
    if (k.startsWith(pre)) renamePath(files, k, pre + sub + '/' + k.slice(pre.length));
  }
  for (const [p, c] of files) {
    if (typeof c !== 'string' || !p.startsWith(pre)) continue;
    files.set(p, c.replace(/"parent"\s*:\s*"([a-z0-9_]+):/g, (m, n) => n === mod.ns ? `"parent": "${n}:${sub}/` : m));
  }
  replaceAll(files, `advancements.${mod.ns}.`, `advancements.${NS}.${sub}.`);
}

function deleteMatching(files, re) {
  for (const k of [...files.keys()]) if (re.test(k)) files.delete(k);
}

// ---------- corrida ----------
const all = new Map(MODS.map(m => [m.name, load(m)]));
const M = Object.fromEntries(MODS.map(m => [m.name, m]));
const F = n => all.get(n);

// Craft Energy
javaReplace(F('energy'), M.energy, 'CraftEnergyContent.java', 'TABS.register("craftenergy"', 'TABS.register("energy"');
replaceAll(F('energy'), 'itemGroup.craftenergy"', `itemGroup.${NS}.energy"`);

// IC2 Reborn: as máquinas de nome igual ao do BuildCraft ganham nome próprio
renameId(all, M.ic2, 'tank', 'basic_tank', ['IC2AutoBlocks.java', 'IC2AutoItems.java', 'MachineBlock.java', 'MachineBlockEntity.java', 'MachineGuiType.java']);
renameId(all, M.ic2, 'pump', 'electric_pump', ['IC2AutoBlocks.java', 'IC2AutoItems.java', 'MachineGuiType.java']);
renameId(all, M.ic2, 'heat_exchanger', 'basic_heat_exchanger', ['IC2AutoItems.java']);
javaReplace(F('ic2'), M.ic2, 'IC2Reborn.java', '"ic2reborn_tab"', '"ic2"');
replaceAll(F('ic2'), 'itemGroup.ic2reborn"', `itemGroup.${NS}.ic2"`);
replaceAll(F('ic2'), 'guide.ic2reborn.', `guide.${NS}.ic2.`);
replaceAll(F('ic2'), 'gui.ic2reborn.guide.title', `gui.${NS}.ic2.guide.title`);
// a dica do laser de mineração tem a mesma chave que a do bloco Laser do BuildCraft
replaceAll(F('ic2'), 'tooltip.ic2reborn.laser"', `tooltip.${NS}.mining_laser_mode"`);

// BuildCraft Reborn
renameId(all, M.buildcraft, 'mining_pipe', 'mining_well_pipe', ['BCBlocks.java']);
renameId(all, M.buildcraft, 'wrench', 'bc_wrench', ['BCItems.java']); // provisório: a chave única vem na fatia 2
javaReplace(F('buildcraft'), M.buildcraft, 'BuildCraftReborn.java', 'TABS.register(MODID,', 'TABS.register("buildcraft",');
replaceAll(F('buildcraft'), 'itemGroup.buildcraftreborn"', `itemGroup.${NS}.buildcraft"`);
replaceAll(F('buildcraft'), 'buildcraftreborn.received_guide', `${NS}.received_guide_buildcraft`);
replaceAll(F('buildcraft'), 'guide.buildcraftreborn.', `guide.${NS}.buildcraft.`);
replaceAll(F('buildcraft'), 'gui.buildcraftreborn.guide.title', `gui.${NS}.buildcraft.guide.title`);
moveAdvancements(F('buildcraft'), M.buildcraft, 'buildcraft');

// Industrial Machines
renameId(all, M.machines, 'fertilizer', 'growth_fertilizer', ['IMItems.java']);
renameId(all, M.machines, 'guide_book', 'machines_guide_book', ['IMItems.java']); // provisório: o livro único vem na fatia 2
renameId(all, M.machines, 'drill', 'infinity_drill_base');
javaReplace(F('machines'), M.machines, 'IMMenus.java', '"machine"', '"industrial_machine"');
javaReplace(F('machines'), M.machines, 'IMComponents.java', '"stored_energy"', '"machine_energy"');
javaReplace(F('machines'), M.machines, 'IndustrialMachines.java', 'TABS.register(MODID,', 'TABS.register("machines",');
replaceAll(F('machines'), 'itemGroup.industrialmachines"', `itemGroup.${NS}.machines"`);
replaceAll(F('machines'), 'industrialmachines.received_guide', `${NS}.received_guide_machines`);
replaceAll(F('machines'), 'guide.industrialmachines.', `guide.${NS}.machines.`);
replaceAll(F('machines'), 'gui.industrialmachines.guide.title', `gui.${NS}.machines.guide.title`);
moveAdvancements(F('machines'), M.machines, 'machines');
// as engrenagens do IM somem: ficam as do BuildCraft (as receitas do IM pedem #c:gears/*)
deleteMatching(F('machines'), /assets\/industrialmachines\/(items|models\/item)\/gear_(iron|gold|diamond)\.json$|textures\/item\/gear_(iron|gold|diamond)\.png$|data\/industrialmachines\/recipe\/gear_(iron|gold|diamond)\.json$|data\/c\/tags\/item\/gears\/(iron|gold|diamond)\.json$/);

// ícones antigos: o do Nexus entra depois
for (const m of MODS) deleteMatching(F(m.name), new RegExp(`assets/${m.ns}/icon\\.png$`));

// pacotes e prefixos: todos os módulos, porque se referem uns aos outros
for (const [, files] of all) {
  for (const m of MODS) replaceAll(files, m.pkg, `net.${NS}.${m.name}`);
  for (const m of MODS) replaceAll(files, m.ns, NS);
}

// caminhos
function newPath(p) {
  for (const m of MODS) {
    const slash = m.pkg.replace(/\./g, '/');
    p = p.replace(`/java/${slash}/`, `/java/net/${NS}/${m.name}/`);
    p = p.replace(`/assets/${m.ns}/`, `/assets/${NS}/`).replace(`/data/${m.ns}/`, `/data/${NS}/`);
  }
  return p;
}

// ---------- mistura ----------
const out = new Map(), owner = new Map(), conflicts = [], langConflicts = [];
const sortKeys = o => Object.fromEntries(Object.keys(o).sort().map(k => [k, o[k]]));

for (const m of MODS) {
  for (const [p0, c] of all.get(m.name)) {
    const p = newPath(p0);
    if (!out.has(p)) { out.set(p, c); owner.set(p, m.name); continue; }
    const prev = out.get(p);
    if (typeof prev === 'string' && typeof c === 'string' && prev === c) continue;
    if (Buffer.isBuffer(prev) && Buffer.isBuffer(c) && prev.equals(c)) continue;
    if (/\/lang\/[a-z_]+\.json$/.test(p)) {
      const a = JSON.parse(prev), b = JSON.parse(c);
      for (const [k, v] of Object.entries(b)) {
        if (k in a && a[k] !== v) langConflicts.push(`${p.split('/').pop()} ${k}: [${owner.get(p)}] «${a[k]}» x [${m.name}] «${v}»`);
        else a[k] = v;
      }
      out.set(p, JSON.stringify(sortKeys(a), null, 2) + '\n');
      owner.set(p, owner.get(p) + '+' + m.name);
      continue;
    }
    if (/\/tags\//.test(p) && p.endsWith('.json')) {
      const a = JSON.parse(prev), b = JSON.parse(c);
      const key = v => typeof v === 'string' ? v : JSON.stringify(v);
      const seen = new Set(a.values.map(key));
      for (const v of b.values) if (!seen.has(key(v))) { a.values.push(v); seen.add(key(v)); }
      out.set(p, JSON.stringify(a, null, 2) + '\n');
      continue;
    }
    if (p.endsWith('.json')) {
      const a = JSON.parse(prev), b = JSON.parse(c);
      if (Array.isArray(a.sources) && Array.isArray(b.sources)) { // atlas
        a.sources.push(...b.sources);
        out.set(p, JSON.stringify(a, null, 2) + '\n');
        continue;
      }
    }
    conflicts.push(`${p}  [${owner.get(p)} x ${m.name}]`);
  }
}

// ---------- fabric.mod.json ----------
out.set('main/resources/fabric.mod.json', JSON.stringify({
  schemaVersion: 1,
  id: NS,
  version: '${version}',
  name: 'Industrial Nexus',
  description: 'Um mod industrial só: o Craft Energy (energia elétrica de verdade, em CW, MV, RA e CWh), o IndustrialCraft 2, o BuildCraft e o Industrial Foregoing, no Minecraft moderno com Fabric.\n\nBaseado no IndustrialCraft 2 (com autorização do dev original), no BuildCraft de SpaceToad e BuildCraft Team (Minecraft Mod Public License) e no Industrial Foregoing de Buuz135 (MIT).\n\nCriador: Tainan Fermino Peres\nGitHub: https://github.com/FP-Tainan/IndustrialNexus',
  authors: ['Tainan Fermino Peres'],
  contributors: ['SpaceToad', 'BuildCraft Team', 'Buuz135'],
  contact: {
    homepage: 'https://github.com/FP-Tainan/IndustrialNexus',
    sources: 'https://github.com/FP-Tainan/IndustrialNexus',
    issues: 'https://github.com/FP-Tainan/IndustrialNexus/issues',
  },
  license: 'CML-FASA-1.0',
  icon: `assets/${NS}/icon.png`,
  environment: '*',
  entrypoints: {
    // a ordem importa: a energia registra os cabos e as chapas que os outros três usam
    main: MODS.map(m => ({
      energy: `net.${NS}.energy.fabric.CraftEnergyMod`,
      ic2: `net.${NS}.ic2.IC2Reborn`,
      buildcraft: `net.${NS}.buildcraft.BuildCraftReborn`,
      machines: `net.${NS}.machines.IndustrialMachines`,
    })[m.name]),
    client: MODS.map(m => ({
      energy: `net.${NS}.energy.fabric.CraftEnergyClient`,
      ic2: `net.${NS}.ic2.client.IC2ClientSetup`,
      buildcraft: `net.${NS}.buildcraft.client.BuildCraftRebornClient`,
      machines: `net.${NS}.machines.client.IndustrialMachinesClient`,
    })[m.name]),
  },
  depends: { fabricloader: '>=0.19.5', minecraft: '~26.2', java: '>=25', 'fabric-api': '*' },
}, null, 2) + '\n');

const testEntrypoints = [];
for (const m of MODS) {
  const f = `${P}/${m.dir}/src/gametest/resources/fabric.mod.json`;
  if (!fs.existsSync(f)) continue;
  let j = fs.readFileSync(f, 'utf8');
  for (const mm of MODS) j = j.split(mm.pkg).join(`net.${NS}.${mm.name}`);
  testEntrypoints.push(...JSON.parse(j).entrypoints['fabric-gametest']);
}
out.set('gametest/resources/fabric.mod.json', JSON.stringify({
  schemaVersion: 1, id: `${NS}-test`, version: '1.0.0', name: 'Industrial Nexus Game Tests', environment: '*',
  entrypoints: { 'fabric-gametest': testEntrypoints },
}, null, 2) + '\n');

out.set(`main/resources/assets/${NS}/icon.png`, fs.readFileSync(`${path.dirname(new URL(import.meta.url).pathname.slice(1))}/icon256.png`));

// ---------- relatório e escrita ----------
console.log(log.join('\n'));
console.log(`\n${out.size} arquivos; ${testEntrypoints.length} classes de prova`);
const leftovers = [];
for (const [p, c] of out) {
  if (typeof c === 'string' && /craftenergy|ic2reborn|buildcraftreborn|industrialmachines/.test(c)) leftovers.push(p);
}
if (leftovers.length) console.log('SOBRAS de nome antigo:', leftovers.slice(0, 20));
if (conflicts.length) console.log(`\nCOLISÕES (${conflicts.length}):\n` + conflicts.join('\n'));
if (langConflicts.length) console.log(`\nCHAVES DE TRADUÇÃO EM CONFLITO (${langConflicts.length}):\n` + langConflicts.join('\n'));
if (conflicts.length || langConflicts.length) process.exit(1);

if (!DRY) {
  fs.rmSync(`${OUT}/src`, { recursive: true, force: true });
  for (const [p, c] of out) {
    const full = `${OUT}/src/${p}`;
    fs.mkdirSync(path.dirname(full), { recursive: true });
    fs.writeFileSync(full, c);
  }
  console.log(`escrito em ${OUT}/src`);
}
