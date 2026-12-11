package net.industrialnexus.nexus;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * As estruturas que o livro-guia desenha em 3D, em camadas de letras.
 *
 * <p>As camadas vão de baixo para cima; em cada uma, as linhas vão do norte para o sul e as letras do oeste para
 * o leste. Ponto ou espaço é ar. A legenda diz o estado de bloco de cada letra, no formato do comando
 * {@code /setblock} ({@code industrialnexus:batbox[facing=east]}). O nome da estrutura vem da tradução
 * {@code gui.industrialnexus.guide.structure.<chave>}.
 *
 * <p>Fica fora do pacote de cliente para as provas de mundo montarem a mesma estrutura e verem que ela funciona.
 */
public final class GuideStructures {
    /** Uma estrutura: a chave, as camadas (de baixo para cima) e a legenda. */
    public record Structure(String key, List<String[]> layers, Map<Character, String> legend) {
        public int sizeX() {
            return this.layers.getFirst()[0].length();
        }

        public int sizeY() {
            return this.layers.size();
        }

        public int sizeZ() {
            return this.layers.getFirst().length;
        }

        /** O estado de bloco na casa, ou {@code null} se for ar. */
        public String at(int x, int y, int z) {
            char letter = this.layers.get(y)[z].charAt(x);
            return letter == '.' || letter == ' ' ? null : this.legend.get(letter);
        }

        /** A lista de materiais: cada estado de bloco e quantas vezes aparece, na ordem da legenda. */
        public Map<String, Integer> materials() {
            Map<Character, Integer> counts = new LinkedHashMap<>();
            for (char letter : this.legend.keySet()) counts.put(letter, 0);
            for (String[] layer : this.layers) {
                for (String row : layer) {
                    for (char letter : row.toCharArray()) counts.computeIfPresent(letter, (key, count) -> count + 1);
                }
            }
            Map<String, Integer> result = new LinkedHashMap<>();
            // a metade de cima de um bloco de dois (dummy=true, como a coluna da bomba) vem junto com a de baixo
            counts.forEach((letter, count) -> {
                String state = this.legend.get(letter);
                if (count > 0 && !state.contains("dummy=true")) result.merge(blockId(state), count, Integer::sum);
            });
            return result;
        }
    }

    /** O id do bloco de um estado escrito ({@code industrialnexus:batbox[facing=east]} dá {@code industrialnexus:batbox}). */
    public static String blockId(String state) {
        int bracket = state.indexOf('[');
        return bracket < 0 ? state : state.substring(0, bracket);
    }

    public static final Map<String, Structure> ALL = new LinkedHashMap<>();

    private static void add(String key, Map<Character, String> legend, String[]... layers) {
        Map<Character, String> full = new LinkedHashMap<>();
        legend.forEach((letter, state) -> full.put(letter, GuideContents.id(state)));
        ALL.put(key, new Structure(key, List.of(layers), full));
    }

    private static Map<Character, String> legend(Object... pairs) {
        Map<Character, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) map.put((Character) pairs[i], (String) pairs[i + 1]);
        return map;
    }

    static {
        // gerador, cabo, caixa de baterias com a frente (a saída) para o leste, cabo e triturador
        add("first_setup", legend(
                        'G', "generator[facing=north]",
                        'c', "cable_copper_insulated[east=true,west=true]",
                        'B', "batbox[facing=east]",
                        'M', "macerator[facing=north]"),
                new String[]{"GcBcM"});

        // o reator e uma câmara em cada face: a grade chega a nove colunas
        add("reactor", legend(
                        'R', "nuclear_reactor",
                        'C', "reactor_chamber"),
                new String[]{"...", ".C.", "..."},
                new String[]{".C.", "CRC", ".C."},
                new String[]{"...", ".C.", "..."});

        // reator a fluido: o reator com as seis câmaras dentro de uma casca 5×5×5 de vasos, com a escotilha ao
        // norte, uma porta de fluidos a oeste e outra a leste e a porta de redstone ao sul
        String[] solid = {"VVVVV", "VVVVV", "VVVVV", "VVVVV", "VVVVV"};
        String[] ring = {"VVVVV", "V...V", "V.C.V", "V...V", "VVVVV"};
        add("fluid_reactor", legend(
                        'R', "nuclear_reactor",
                        'C', "reactor_chamber",
                        'V', "reactor_vessel",
                        'A', "reactor_access_hatch",
                        'F', "reactor_fluid_port",
                        'P', "reactor_redstone_port"),
                solid, ring,
                new String[]{"VVAVV", "V.C.V", "FCRCF", "V.C.V", "VVPVV"},
                ring, solid);

        // a base do laser com uma perfuratriz a duas casas de cada lado, de costas para ela
        add("laser_drill", legend(
                        'B', "laser_base",
                        'N', "laser_drill[facing=north]",
                        'S', "laser_drill[facing=south]",
                        'W', "laser_drill[facing=west]",
                        'E', "laser_drill[facing=east]"),
                new String[]{"..N..", ".....", "W.B.E", ".....", "..S.."});

        // coqueria e alto-forno bruto do Steelworks: a caixa cheia de tijolos, antes do martelo
        String[] box = {"CCC", "CCC", "CCC"};
        add("coke_oven", legend('C', "coke_brick"), box, box, box);
        add("crude_blast_furnace", legend('C', "blast_brick"), box, box, box);
        String[] small = {"KK", "KK"};
        add("alloy_kiln", legend('K', "kiln_brick"), small, small);
        // o aprimorado: tijolos reforçados e o funil em cima, no meio
        String[] reinforced = {"RRR", "RRR", "RRR"};
        add("improved_blast_furnace", legend('R', "reinforced_blast_brick", 'H', "minecraft:hopper"),
                reinforced, reinforced, reinforced, new String[]{"...", ".H.", "..."});
        // britador (molde crusher.nbt do IE): a frente, com a caixa de redstone e a cerca de bater, fica ao sul
        add("crusher", legend('S', "industrialnexus:steel_scaffolding", 'L', "industrialnexus:light_engineering",
                        'R', "industrialnexus:rs_engineering", 'H', "minecraft:hopper",
                        'a', "industrialnexus:steel_fence[east=true,south=true]",
                        'b', "industrialnexus:steel_fence[east=true,south=true,west=true]",
                        'c', "industrialnexus:steel_fence[east=true,north=true,south=true,west=true]",
                        'd', "industrialnexus:steel_fence[east=true,north=true,west=true]"),
                new String[]{"SSSSL", "SSLSL", "SSLSL"}, new String[]{".abbL", "LcLcL", "RdddL"}, new String[]{".HHH.", ".HHH.", ".HHH."});
        // tanque de chapa e silo: pernas de cerca nos cantos de baixo, chapa de ferro oca, tampa cheia
        String[] legs = {"F.F", ".S.", "F.F"}, wall = {"SSS", "S.S", "SSS"}, lid = {"SSS", "SSS", "SSS"};
        add("sheetmetal_tank", legend('S', "industrialnexus:sheetmetal_iron", 'F', "industrialnexus:treated_fence"),
                legs, wall, wall, wall, lid);
        add("silo", legend('S', "industrialnexus:sheetmetal_iron", 'F', "industrialnexus:treated_fence"),
                legs, wall, wall, wall, wall, wall, lid);
        // prancheta automática (molde auto_workbench.nbt): as esteiras de trás correm para a direita e para a frente
        add("automated_workbench", legend('S', "industrialnexus:steel_scaffolding", 'H', "industrialnexus:heavy_engineering",
                        'L', "industrialnexus:light_engineering", 'R', "industrialnexus:rs_engineering",
                        'E', "industrialnexus:conveyor_basic[facing=east]", 'F', "industrialnexus:conveyor_basic[facing=south]",
                        'B', "industrialnexus:treated_wood_horizontal_slab"),
                new String[]{"SSH", "LSS", "LRS"}, new String[]{"EFH", "LEE", "LBB"});
        // espremedora (molde squeezer.nbt): barris no meio, pistão e cercas em cima, canos embaixo
        add("squeezer", legend('S', "industrialnexus:steel_scaffolding", 'P', "industrialnexus:fluid_pipe[east=flange,up=flange]",
                        'Q', "industrialnexus:fluid_pipe[west=flange]", 'L', "industrialnexus:light_engineering",
                        'B', "industrialnexus:wooden_barrel", 'R', "industrialnexus:rs_engineering",
                        'F', "industrialnexus:steel_fence", 'K', "minecraft:piston[facing=down]"),
                new String[]{"SSS", "SPQ", "LSS"}, new String[]{"BB.", "BB.", "L.R"}, new String[]{"FF.", "FK.", "..."});
        // fermentador de etanol (molde fermenter.nbt): caldeirões no meio com chapas de ferro em cima, canos embaixo
        add("ethanol_fermenter", legend('S', "industrialnexus:steel_scaffolding", 'P', "industrialnexus:fluid_pipe[east=flange,up=flange]",
                        'Q', "industrialnexus:fluid_pipe[west=flange]", 'L', "industrialnexus:light_engineering",
                        'C', "minecraft:cauldron", 'R', "industrialnexus:rs_engineering", 'M', "industrialnexus:sheetmetal_iron"),
                new String[]{"SSS", "SPQ", "LSS"}, new String[]{"CC.", "CC.", "L.R"}, new String[]{"MM.", "MM.", "..."});
        // refinaria (molde refinery.nbt): a fileira de canos embaixo, as torres de chapa dos lados
        add("refinery", legend('S', "industrialnexus:steel_scaffolding", 'A', "industrialnexus:fluid_pipe[east=flange]",
                        'P', "industrialnexus:fluid_pipe[east=plain,west=plain]", 'B', "industrialnexus:fluid_pipe[west=flange]",
                        'L', "industrialnexus:light_engineering", 'H', "industrialnexus:heavy_engineering",
                        'R', "industrialnexus:rs_engineering", 'M', "industrialnexus:sheetmetal_iron"),
                new String[]{"SSLSS", "APPPB", "SSHSS"}, new String[]{"MMLMM", "MM.MM", "..H.R"}, new String[]{"MM.MM", "MM.MM", "....."});
        // gerador a diesel (molde diesel_generator.nbt): fileiras em z, do radiador (z 0) aos geradores (z 4)
        add("diesel_generator", legend('S', "industrialnexus:steel_scaffolding", 'A', "industrialnexus:radiator_block",
                        'G', "industrialnexus:generator_block", 'H', "industrialnexus:heavy_engineering", 'R', "industrialnexus:rs_engineering",
                        'P', "industrialnexus:fluid_pipe[north=plain,south=plain]", 'Q', "industrialnexus:fluid_pipe"),
                new String[]{"AAA", "SPS", "SPS", "SPS", "QGQ"}, new String[]{"AAA", "HHH", "HHR", "HHH", "GGG"},
                new String[]{"AAA", ".H.", "HHH", ".H.", "..."});
        // misturador (molde mixer.nbt): os canos no canto da esquerda embaixo, a cuba de chapas atrás à direita, o motor em cima
        add("mixer", legend('S', "industrialnexus:steel_scaffolding", 'A', "industrialnexus:fluid_pipe[east=flange]",
                        'B', "industrialnexus:fluid_pipe[west=flange,south=flange]", 'C', "industrialnexus:fluid_pipe[north=flange]",
                        'L', "industrialnexus:light_engineering", 'M', "industrialnexus:sheetmetal_iron", 'R', "industrialnexus:rs_engineering",
                        'F', "industrialnexus:steel_fence[east=true]"),
                new String[]{"SSS", "ABS", "LCS"}, new String[]{".MM", "LMM", "L.R"}, new String[]{"...", "FL.", "..."});
        // envasadora (molde bottling_machine.nbt): atrás, as chapas à esquerda, a bomba no meio e a engenharia leve à
        // direita; na frente, a de redstone embaixo e as esteiras correndo para a direita
        add("bottling_machine", legend('S', "industrialnexus:steel_scaffolding", 'M', "industrialnexus:sheetmetal_iron",
                        'L', "industrialnexus:light_engineering", 'R', "industrialnexus:rs_engineering",
                        'C', "industrialnexus:conveyor_basic[facing=east]", 'P', "industrialnexus:pressure_pump",
                        'Q', "industrialnexus:pressure_pump[dummy=true]"),
                new String[]{"MSL", "SRS"}, new String[]{"MPL", "CCC"}, new String[]{".Q.", "..."});
        // forno a arco (molde arcfurnace.nbt): a cuba de tijolos reforçados sobre lajes; atrás, a parede de chapa com as
        // engenharias leves e a torre dos eletrodos; na frente, o caldeirão e a engenharia de redstone no canto esquerdo
        add("arc_furnace", legend('A', "industrialnexus:sheetmetal_steel", 'B', "industrialnexus:steel_block",
                        'C', "industrialnexus:heavy_engineering", 'D', "industrialnexus:rs_engineering", 'E', "industrialnexus:light_engineering",
                        'F', "industrialnexus:reinforced_blast_brick", 'G', "industrialnexus:sheetmetal_steel_slab",
                        'H', "industrialnexus:steel_scaffolding", 'I', "minecraft:cauldron"),
                new String[]{"AACAA", "AGGGA", "BGGGB", "GGGGG", "HGIGG"}, new String[]{"CEEEC", "CFFFC", "BFFFB", ".....", "D...."},
                new String[]{"AEEEA", ".FFF.", "BFFFB", ".FFF.", ".FFF."}, new String[]{".HEH.", ".FFF.", ".FFF.", ".FFF.", "....."},
                new String[]{".HEH.", "..E..", "..E..", ".....", "....."});
        // para-raios (molde lightning_rod.nbt) com uma torre de três cercas de aço em cima
        add("lightning_rod", legend('S', "industrialnexus:steel_scaffolding", 'C', "industrialnexus:capacitor_hv",
                        'H', "industrialnexus:coil_hv", 'F', "industrialnexus:treated_fence", 'L', "industrialnexus:light_engineering",
                        'V', "industrialnexus:coil_lv", 'R', "industrialnexus:steel_fence"),
                new String[]{"SCS", "CHC", "SCS"}, new String[]{"FLF", "LHL", "FLF"}, new String[]{"VVV", "VHV", "VVV"},
                new String[]{"...", ".R.", "..."}, new String[]{"...", ".R.", "..."}, new String[]{"...", ".R.", "..."});
        // serraria (molde sawmill.nbt sem a camada de ar): a frente é a última fileira; as esteiras correm para a direita
        add("sawmill", legend('S', "industrialnexus:steel_scaffolding", 'L', "industrialnexus:light_engineering",
                        'H', "industrialnexus:heavy_engineering", 'M', "industrialnexus:sheetmetal_iron",
                        'R', "industrialnexus:rs_engineering", 'C', "industrialnexus:conveyor_basic[facing=east]"),
                new String[]{"SLLLS", "SSSHS", "SMMMS"}, new String[]{".LLL.", "CHCCC", "RM..."});
        // prensa de metal (molde metal_press.nbt): as esteiras correm para a direita de quem olha a frente
        // montadora (molde assembler.nbt): andaimes embaixo na frente e atrás, com a engenharia leve entre as de redstone;
        // as duas esteiras correndo para trás, dos lados da engenharia leve do miolo; lajes de baixo no teto
        add("assembler", legend('S', "industrialnexus:steel_scaffolding", 'R', "industrialnexus:rs_engineering",
                        'L', "industrialnexus:light_engineering", 'M', "industrialnexus:sheetmetal_iron",
                        'C', "industrialnexus:conveyor_basic[facing=north]", 'B', "industrialnexus:sheetmetal_iron_slab"),
                new String[]{"SSS", "RLR", "SSS"}, new String[]{"MCM", "MLM", "MCM"}, new String[]{"BMB", "BMB", "BMB"});
        // escavadeira: o motor com a roda de caçambas de pé entre os braços, descendo dois blocos abaixo do chão dele; e as
        // duas peças separadas, como no manual do IE
        add("excavator_demo", legend('S', "industrialnexus:steel_scaffolding", 'L', "industrialnexus:light_engineering",
                        'H', "industrialnexus:heavy_engineering", 'D', "industrialnexus:rs_engineering", 'R', "industrialnexus:radiator_block",
                        'M', "industrialnexus:sheetmetal_steel", 'B', "industrialnexus:steel_block"),
                new String[]{"...", "...", "...", ".B.", "...", "...", "...", "..."},
                new String[]{"...", ".B.", ".S.", ".S.", ".S.", ".B.", "...", "..."},
                new String[]{"...", ".S.", "SSS", "SSS", "SSS", "MSM", "M.L", "RMM"},
                new String[]{".B.", ".S.", "LSH", "LBH", "LSH", "MSM", "MBL", "DHM"},
                new String[]{"...", ".S.", "LSM", "LSM", "LSM", "RSM", "R.L", "MMM"},
                new String[]{"...", ".B.", ".S.", ".S.", ".S.", ".B.", "...", "..."},
                new String[]{"...", "...", "...", ".B.", "...", "...", "...", "..."});
        add("excavator", legend('S', "industrialnexus:steel_scaffolding", 'L', "industrialnexus:light_engineering",
                        'H', "industrialnexus:heavy_engineering", 'D', "industrialnexus:rs_engineering", 'R', "industrialnexus:radiator_block",
                        'M', "industrialnexus:sheetmetal_steel"),
                new String[]{"S.S", "S.S", "S.S", "M.M", "M.L", "RMM"},
                new String[]{"L.H", "L.H", "L.H", "M.M", "M.L", "DHM"},
                new String[]{"L.M", "L.M", "L.M", "R.M", "R.L", "MMM"});
        add("bucket_wheel", legend('S', "industrialnexus:steel_scaffolding", 'B', "industrialnexus:steel_block"),
                new String[]{"...B..."}, new String[]{".BSSSB."}, new String[]{".SSSSS."}, new String[]{"BSSBSSB"},
                new String[]{".SSSSS."}, new String[]{".BSSSB."}, new String[]{"...B..."});
        // observador ressonante: concreto, as tomadas e o painel entre cercas, a engenharia ressonante, e o sensor entre
        // as janelas, com a de cima deitada
        add("resonanz_observer", legend('C', "industrialnexus:concrete", 'L', "industrialnexus:light_engineering",
                        'R', "industrialnexus:resonanz_engineering", 'D', "industrialnexus:rs_engineering",
                        'S', "industrialnexus:steel_scaffolding", 'O', "minecraft:calibrated_sculk_sensor[facing=north]",
                        'E', "industrialnexus:steel_fence[east=true,south=true]", 'G', "industrialnexus:steel_fence[west=true,south=true]",
                        'F', "industrialnexus:steel_fence[east=true,north=true]", 'H', "industrialnexus:steel_fence[west=true,north=true]",
                        'W', "industrialnexus:steel_window[facing=south]", 'X', "industrialnexus:steel_window[facing=east]",
                        'Y', "industrialnexus:steel_window[facing=west]", 'Z', "industrialnexus:steel_window[facing=north]",
                        'V', "industrialnexus:steel_window[facing=down]"),
                new String[]{"CCC", "CCC", "CCC"},
                new String[]{"ELG", "LRL", "FDH"},
                new String[]{"SSS", "SRS", "SSS"},
                new String[]{"SWS", "XOY", "SZS"},
                new String[]{"SSS", "SVS", "SSS"});
        // torre de rádio: a coluna de concreto, a caixa da frente com as tomadas, a cabine de alumínio e o mastro
        String[] towerCore = {".....", ".CCC.", ".CCC.", ".CCC.", ".....", "....."};
        String[] towerBase = {".....", ".CCC.", ".CCC.", ".CCC.", ".RMM.", ".LDD."};
        add("radio_tower", legend('C', "industrialnexus:concrete", 'R', "industrialnexus:radiator_block", 'M', "industrialnexus:sheetmetal_steel",
                        'L', "industrialnexus:light_engineering", 'D', "industrialnexus:rs_engineering", 'A', "industrialnexus:sheetmetal_aluminum",
                        'T', "industrialnexus:sheetmetal_aluminum_slab[type=top]", 'B', "industrialnexus:sheetmetal_aluminum_slab[type=bottom]",
                        'K', "industrialnexus:aluminum_fence[south=true]", 'J', "industrialnexus:aluminum_fence[east=true]",
                        'Q', "industrialnexus:aluminum_fence[west=true]", 'P', "industrialnexus:aluminum_fence[north=true]",
                        'F', "industrialnexus:aluminum_fence"),
                towerBase, towerBase, towerCore, towerCore, towerCore, towerCore, towerCore, towerCore, towerCore, towerCore,
                new String[]{".TAT.", "TAAAT", "AAAAA", "TAAAT", ".TAT.", "....."},
                new String[]{"AAAAA", "A...A", "A.D.A", "A...A", "AAAAA", "....."},
                new String[]{"AAAAA", "A.D.A", "ADDDA", "A.D.A", "AAAAA", "....."},
                new String[]{"AAAAA", "A...A", "A.D.A", "A...A", "AAAAA", "....."},
                new String[]{".BAB.", "BAAAB", "AAAAA", "BAAAB", ".BAB.", "....."},
                new String[]{".....", "..K..", ".JAQ.", "..P..", ".....", "....."},
                new String[]{".....", ".....", "..A..", ".....", ".....", "....."},
                new String[]{".....", ".....", "..F..", ".....", ".....", "....."},
                new String[]{".....", ".....", "..F..", ".....", ".....", "....."});
        // isolador de passagem ({@code FeedthroughMultiblock.getStructure}): dois conectores de BT virados para a estante do meio
        add("feedthrough", legend('C', "industrialnexus:connector_lv[facing=east]", 'B', "minecraft:bookshelf",
                        'D', "industrialnexus:connector_lv[facing=west]"),
                new String[]{"CBD"});
        // estante de caixotes (molde shelf.nbt): as cercas das pernas ligadas duas a duas, as passarelas com grade para fora
        // nas pontas dos dois andares de baixo, e o de cima sem grade
        add("shelf", legend('A', "industrialnexus:steel_fence[south=true]", 'B', "industrialnexus:steel_fence[north=true]",
                        'W', "industrialnexus:steel_catwalk[west=true]", 'E', "industrialnexus:steel_catwalk[east=true]",
                        'C', "industrialnexus:steel_catwalk"),
                new String[]{"A..A", "B..B"}, new String[]{"WCCE", "WCCE"}, new String[]{"WCCE", "WCCE"}, new String[]{"CCCC", "CCCC"});
        add("metal_press", legend('S', "industrialnexus:steel_scaffolding", 'R', "industrialnexus:rs_engineering",
                        'C', "industrialnexus:conveyor_basic[facing=east]", 'P', "minecraft:piston[facing=down]",
                        'H', "industrialnexus:heavy_engineering"),
                new String[]{"SRS"}, new String[]{"CPC"}, new String[]{".H."});
        // esteiras: duas planas, a rampa de subida e a de cima despejando num barril
        add("conveyor_line", legend('A', "industrialnexus:conveyor_basic[facing=east]",
                        'R', "industrialnexus:conveyor_basic[facing=east,slope=up]",
                        'C', "minecraft:barrel[facing=west]"),
                new String[]{"AAR.."}, new String[]{"...AC"});
    }

    private GuideStructures() {}
}
