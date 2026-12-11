package net.industrialnexus.steelworks.multiblock;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.RedstoneControlled;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.InteractionResult;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;

/** As estruturas do Steelworks e o martelo que as forma ({@code MultiblockHandler} do IE). */
public final class SWMultiblocks {
    /** Coqueria: 27 tijolos de coqueria; bate-se no meio da frente ({@code CokeOvenMultiblock}). */
    public static final StoneMultiblock COKE_OVEN = new StoneMultiblock("coke_oven", SWBlocks.COKE_BRICK, SWBlocks.COKE_OVEN,
            3, 3, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 2));
    /** Alto-forno bruto: 27 tijolos refratários ({@code BlastFurnaceMultiblock}). */
    public static final StoneMultiblock CRUDE_BLAST_FURNACE = new StoneMultiblock("crude_blast_furnace", SWBlocks.BLAST_BRICK,
            SWBlocks.CRUDE_BLAST_FURNACE, 3, 3, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 2));

    /** Forno de liga: 8 tijolos de forno de liga, 2×2×2 ({@code AlloySmelterMultiblock}); o gatilho do IE é o bloco de cima, à direita, da frente. */
    public static final StoneMultiblock ALLOY_KILN = new StoneMultiblock("alloy_kiln", SWBlocks.KILN_BRICK, SWBlocks.ALLOY_KILN,
            2, 2, 2, new BlockPos(0, 0, 1), new BlockPos(1, 1, 1));

    /**
     * Alto-forno aprimorado: 27 tijolos refratários reforçados e um funil em cima, no meio
     * ({@code ImprovedBlastfurnaceMultiblock}); o resto da camada de cima é ar.
     */
    public static final StoneMultiblock IMPROVED_BLAST_FURNACE = improved();

    /** As camadas do molde do IE, de baixo para cima; em cada uma as linhas vão de trás (z 0) para a frente. */
    static final String[][] CRUSHER_LAYOUT = {{"SSSSL", "SSLSL", "SSLSL"}, {".FFFL", "LFLFL", "RFFFL"}, {".HHH.", ".HHH.", ".HHH."}};

    /**
     * Britador ({@code CrusherMultiblock}, molde {@code crusher.nbt}): 5×3×3 de andaimes de aço, blocos de engenharia
     * leve, cercas de aço, a caixa de redstone e nove funis em cima; bate-se na cerca do meio da frente.
     */
    public static final StoneMultiblock CRUSHER = crusher();

    /**
     * Tanque de chapa: chapa de ferro de 3×5×3, oca, sobre quatro pernas de cerca de madeira tratada; o martelo vai no meio
     * da frente, na camada de cima das pernas ({@code SheetmetalTankMultiblock}).
     */
    public static final StoneMultiblock SHEETMETAL_TANK = vessel("sheetmetal_tank", SWBlocks.SHEETMETAL_TANK, 5);
    /** Silo: o mesmo, com 7 de altura ({@code SiloMultiblock}). */
    public static final StoneMultiblock SILO = vessel("silo", SWBlocks.SILO, 7);

/**
     * Prensa de metal ({@code MetalPressMultiblock}, molde {@code metal_press.nbt}): 3×3×1 — andaimes de aço e a
     * engenharia de redstone embaixo, o pistão para baixo entre duas esteiras que correm para a direita, a engenharia
     * pesada em cima. As esteiras dizem o lado da frente: com elas ao contrário, a estrutura forma pelo outro lado.
     */
    public static final StoneMultiblock METAL_PRESS = metalPress();

    /**
     * Serraria ({@code SawmillMultiblock}, molde {@code sawmill.nbt}, 5×2×3; a terceira camada do molde é só ar):
     * andaimes de aço nos cantos e embaixo do meio, engenharia leve atrás (e a pesada embaixo dela, à direita), chapa
     * de ferro na frente; em cima, a fila de esteiras do meio com a engenharia pesada na segunda casa, a engenharia de
     * redstone e uma chapa na frente à esquerda. O martelo vai na chapa do meio da frente, embaixo. As esteiras correm
     * para a direita de quem olha a frente.
     */
    public static final StoneMultiblock SAWMILL = sawmill();

    /**
     * Para-raios ({@code LightningRodMultiblock}, molde {@code lightning_rod.nbt}, 3×3×3): andaimes de aço nos cantos de
     * baixo e capacitores de alta tensão entre eles; cercas tratadas nos cantos do meio e engenharia leve entre elas;
     * bobinas de cobre em cima; a coluna do meio é de bobinas de alta tensão. O martelo vai na engenharia leve da frente.
     */
    public static final StoneMultiblock LIGHTNING_ROD = lightningRod();

    /**
     * Prancheta automática ({@code AutoWorkbenchMultiblock}, molde {@code auto_workbench.nbt}, 3×2×3): andaimes de aço
     * embaixo, engenharia pesada atrás à direita nas duas camadas, engenharia leve à esquerda da frente e do meio nas duas,
     * engenharia de redstone no meio da frente embaixo. Em cima, as esteiras de trás à esquerda (para a direita), de trás
     * no meio (para a frente) e do meio (para a direita), e as lajes de madeira tratada na frente. O martelo vai na laje
     * do meio.
     */
    public static final StoneMultiblock AUTOMATED_WORKBENCH = automatedWorkbench();
    public static final StoneMultiblock SQUEEZER = squeezer();
    public static final StoneMultiblock FERMENTER = fermenter();
    public static final StoneMultiblock REFINERY = refinery();
    public static final StoneMultiblock DIESEL_GENERATOR = dieselGenerator();
    public static final StoneMultiblock MIXER = mixer();
    public static final StoneMultiblock BOTTLING_MACHINE = bottlingMachine();
    public static final StoneMultiblock ARC_FURNACE = arcFurnace();
    public static final StoneMultiblock ASSEMBLER = assembler();
    public static final StoneMultiblock BUCKET_WHEEL = bucketWheel();
    public static final StoneMultiblock EXCAVATOR = excavator();
    public static final StoneMultiblock RESONANZ_OBSERVER = resonanzObserver();
    public static final StoneMultiblock RADIO_TOWER = radioTower();
    public static final StoneMultiblock SHELF = shelf();

    public static final List<StoneMultiblock> ALL = List.of(COKE_OVEN, CRUDE_BLAST_FURNACE, ALLOY_KILN, IMPROVED_BLAST_FURNACE, CRUSHER,
            SHEETMETAL_TANK, SILO, METAL_PRESS, SAWMILL, LIGHTNING_ROD, AUTOMATED_WORKBENCH, SQUEEZER, FERMENTER, REFINERY, DIESEL_GENERATOR,
            MIXER, BOTTLING_MACHINE, ARC_FURNACE, ASSEMBLER, EXCAVATOR, BUCKET_WHEEL, RESONANZ_OBSERVER, RADIO_TOWER, SHELF);

    /**
     * Envasadora ({@code BottlingMachineMultiblock}, molde {@code bottling_machine.nbt}, 3×3×2): atrás, a chapa de ferro
     * à esquerda e a engenharia leve à direita nas duas camadas, com andaime e a bomba de pressão no meio (a coluna dela
     * em cima); na frente, andaimes dos lados da engenharia de redstone embaixo e as três esteiras correndo para a
     * direita. O martelo vai na esteira do meio. Ao desmontar, a bomba volta inteira, com a configuração de fábrica.
     */
    private static StoneMultiblock bottlingMachine() {
        StoneMultiblock structure = new StoneMultiblock("bottling_machine", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.BOTTLING_MACHINE, 3, 3, 2, new BlockPos(1, 1, 0), new BlockPos(1, 1, 1));
        Supplier<Block> sheetmetal = () -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get();
        structure.with(new BlockPos(0, 0, 0), sheetmetal).with(new BlockPos(0, 1, 0), sheetmetal);
        structure.with(new BlockPos(2, 0, 0), SWBlocks.LIGHT_ENGINEERING).with(new BlockPos(2, 1, 0), SWBlocks.LIGHT_ENGINEERING);
        structure.with(new BlockPos(1, 0, 1), SWBlocks.RS_ENGINEERING);
        for (int x = 0; x < 3; x++) {
            BlockPos local = new BlockPos(x, 1, 1);
            structure.with(local, SWBlocks.CONVEYOR_BASIC);
            conveyorRule(structure, local);
        }
        var dummy = net.industrialnexus.steelworks.block.FluidPumpBlock.DUMMY;
        structure.with(new BlockPos(1, 1, 0), SWBlocks.PRESSURE_PUMP);
        structure.rule(new BlockPos(1, 1, 0), (state, facing) -> !state.getValue(dummy),
                facing -> SWBlocks.PRESSURE_PUMP.get().defaultBlockState());
        structure.with(new BlockPos(1, 2, 0), SWBlocks.PRESSURE_PUMP);
        structure.rule(new BlockPos(1, 2, 0), (state, facing) -> state.getValue(dummy),
                facing -> SWBlocks.PRESSURE_PUMP.get().defaultBlockState().setValue(dummy, true));
        for (BlockPos air : new BlockPos[]{new BlockPos(0, 2, 0), new BlockPos(2, 2, 0), new BlockPos(0, 2, 1), new BlockPos(1, 2, 1),
                new BlockPos(2, 2, 1)}) structure.air(air);
        return structure;
    }

    /**
     * Forno a arco ({@code ArcFurnaceMultiblock}, molde {@code arcfurnace.nbt}, 5×5×5, martelo no caldeirão da frente): a
     * cuba de tijolos de alto-forno reforçados no meio, sobre lajes de chapa de aço; atrás, a parede de chapa com as três
     * engenharias leves da energia e a torre dos eletrodos; dos lados, as pernas de chapa, bloco de aço e engenharia
     * pesada; na frente, o caldeirão, a engenharia de redstone sobre um andaime à esquerda e o vão debaixo da bica. As
     * casas de ar do molde ficam fora da estrutura.
     */
    private static StoneMultiblock arcFurnace() {
        StoneMultiblock structure = new StoneMultiblock("arc_furnace", SWBlocks.REINFORCED_BLAST_BRICK, SWBlocks.ARC_FURNACE, 5, 5, 5,
                new BlockPos(2, 1, 2), new BlockPos(2, 0, 4));
        Supplier<Block> sheetmetal = () -> SWBlocks.SHEETMETAL.get("sheetmetal_steel").get();
        Supplier<Block> slab = () -> SWBlocks.SHEETMETAL_SLAB.get("sheetmetal_steel").get();
        Supplier<Block> scaffolding = () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
        Supplier<Block> storage = () -> net.industrialnexus.ic2.registry.IC2AutoBlocks.STEEL_BLOCK.get();
        int[][] parts = {
                // x, y, z, bloco: 0 chapa, 1 bloco de aço, 2 engenharia pesada, 3 de redstone, 4 leve, 5 laje, 6 andaime, 7 caldeirão
                {0, 0, 0, 0}, {1, 0, 0, 0}, {3, 0, 0, 0}, {4, 0, 0, 0}, {0, 0, 1, 0}, {4, 0, 1, 0}, {0, 2, 0, 0}, {4, 2, 0, 0},
                {0, 0, 2, 1}, {4, 0, 2, 1}, {0, 1, 2, 1}, {4, 1, 2, 1}, {0, 2, 2, 1}, {4, 2, 2, 1},
                {2, 0, 0, 2}, {0, 1, 0, 2}, {4, 1, 0, 2}, {0, 1, 1, 2}, {4, 1, 1, 2},
                {0, 1, 4, 3},
                {1, 1, 0, 4}, {2, 1, 0, 4}, {3, 1, 0, 4}, {1, 2, 0, 4}, {2, 2, 0, 4}, {3, 2, 0, 4}, {2, 3, 0, 4}, {2, 4, 0, 4},
                {2, 4, 1, 4}, {2, 4, 2, 4},
                {1, 0, 1, 5}, {2, 0, 1, 5}, {3, 0, 1, 5}, {1, 0, 2, 5}, {2, 0, 2, 5}, {3, 0, 2, 5}, {0, 0, 3, 5}, {1, 0, 3, 5},
                {2, 0, 3, 5}, {3, 0, 3, 5}, {4, 0, 3, 5}, {1, 0, 4, 5}, {3, 0, 4, 5}, {4, 0, 4, 5},
                {0, 0, 4, 6}, {1, 3, 0, 6}, {3, 3, 0, 6}, {1, 4, 0, 6}, {3, 4, 0, 6},
                {2, 0, 4, 7}};
        List<Supplier<? extends Block>> blocks = List.of(sheetmetal, storage, SWBlocks.HEAVY_ENGINEERING, SWBlocks.RS_ENGINEERING,
                SWBlocks.LIGHT_ENGINEERING, slab, scaffolding, () -> Blocks.CAULDRON);
        for (int[] part : parts) {
            BlockPos local = new BlockPos(part[0], part[1], part[2]);
            structure.with(local, blocks.get(part[3]));
            if (part[3] == 5) {
                // o IE compara o estado inteiro: só a laje de baixo serve
                structure.rule(local, (state, facing) -> state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE)
                                == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM,
                        facing -> slab.get().defaultBlockState());
            }
        }
        int[][] air = {{0, 1, 3}, {1, 1, 3}, {1, 1, 4}, {2, 1, 3}, {2, 1, 4}, {3, 1, 3}, {3, 1, 4}, {4, 1, 3}, {4, 1, 4},
                {0, 2, 1}, {0, 2, 3}, {0, 2, 4}, {4, 2, 1}, {4, 2, 3}, {4, 2, 4},
                {0, 3, 0}, {0, 3, 1}, {0, 3, 2}, {0, 3, 3}, {0, 3, 4}, {1, 3, 4}, {2, 3, 4}, {3, 3, 4}, {4, 3, 0}, {4, 3, 1},
                {4, 3, 2}, {4, 3, 3}, {4, 3, 4},
                {0, 4, 0}, {0, 4, 1}, {0, 4, 2}, {0, 4, 3}, {0, 4, 4}, {1, 4, 1}, {1, 4, 2}, {1, 4, 3}, {1, 4, 4}, {2, 4, 3},
                {2, 4, 4}, {3, 4, 1}, {3, 4, 2}, {3, 4, 3}, {3, 4, 4}, {4, 4, 0}, {4, 4, 1}, {4, 4, 2}, {4, 4, 3}, {4, 4, 4}};
        for (int[] pos : air) structure.air(new BlockPos(pos[0], pos[1], pos[2]));
        return structure;
    }

    private static StoneMultiblock lightningRod() {
        StoneMultiblock structure = new StoneMultiblock("lightning_rod", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.LIGHTNING_ROD, 3, 3, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 2));
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                boolean center = x == 1 && z == 1, side = (x + z) % 2 == 1;
                if (center) {
                    for (int y = 0; y < 3; y++) structure.with(new BlockPos(x, y, z), SWBlocks.COIL_HV);
                    continue;
                }
                if (side) structure.with(new BlockPos(x, 0, z), SWBlocks.CAPACITOR_HV);
                structure.with(new BlockPos(x, 1, z), side ? SWBlocks.LIGHT_ENGINEERING : SWBlocks.TREATED_FENCE);
                structure.with(new BlockPos(x, 2, z), SWBlocks.COIL_LV);
            }
        }
        return structure;
    }

    /**
     * Espremedora ({@code SqueezerMultiblock}, molde {@code squeezer.nbt}): andaimes embaixo com dois canos de fluido no
     * meio e a engenharia leve na frente à esquerda; quatro barris de madeira no meio, a engenharia leve e a de redstone
     * na frente; três cercas de aço e o pistão em cima. O martelo vai no barril do meio.
     */
    private static StoneMultiblock squeezer() {
        StoneMultiblock structure = new StoneMultiblock("squeezer", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.SQUEEZER, 3, 3, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 1));
        structure.with(new BlockPos(1, 0, 1), SWBlocks.FLUID_PIPE).with(new BlockPos(2, 0, 1), SWBlocks.FLUID_PIPE);
        structure.with(new BlockPos(0, 0, 2), SWBlocks.LIGHT_ENGINEERING).with(new BlockPos(0, 1, 2), SWBlocks.LIGHT_ENGINEERING);
        for (BlockPos barrel : new BlockPos[]{new BlockPos(0, 1, 0), new BlockPos(1, 1, 0), new BlockPos(0, 1, 1), new BlockPos(1, 1, 1)}) {
            structure.with(barrel, SWBlocks.WOODEN_BARREL);
        }
        structure.with(new BlockPos(2, 1, 2), SWBlocks.RS_ENGINEERING);
        for (BlockPos fence : new BlockPos[]{new BlockPos(0, 2, 0), new BlockPos(1, 2, 0), new BlockPos(0, 2, 1)}) {
            structure.with(fence, SWBlocks.STEEL_FENCE);
        }
        structure.with(new BlockPos(1, 2, 1), () -> Blocks.PISTON);
        for (BlockPos air : new BlockPos[]{new BlockPos(2, 1, 0), new BlockPos(2, 1, 1), new BlockPos(1, 1, 2), new BlockPos(2, 2, 0),
                new BlockPos(2, 2, 1), new BlockPos(0, 2, 2), new BlockPos(1, 2, 2), new BlockPos(2, 2, 2)}) structure.air(air);
        return structure;
    }

    /**
     * Fermentador de etanol ({@code FermenterMultiblock}, molde {@code fermenter.nbt}): o corpo da espremedora com quatro
     * caldeirões no lugar dos barris e quatro chapas de ferro em cima deles. O martelo vai no caldeirão do meio.
     */
    private static StoneMultiblock fermenter() {
        StoneMultiblock structure = new StoneMultiblock("ethanol_fermenter", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.FERMENTER, 3, 3, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 1));
        structure.with(new BlockPos(1, 0, 1), SWBlocks.FLUID_PIPE).with(new BlockPos(2, 0, 1), SWBlocks.FLUID_PIPE);
        structure.with(new BlockPos(0, 0, 2), SWBlocks.LIGHT_ENGINEERING).with(new BlockPos(0, 1, 2), SWBlocks.LIGHT_ENGINEERING);
        Supplier<Block> sheetmetal = () -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get();
        for (int x = 0; x <= 1; x++) {
            for (int z = 0; z <= 1; z++) {
                structure.with(new BlockPos(x, 1, z), () -> Blocks.CAULDRON);
                structure.with(new BlockPos(x, 2, z), sheetmetal);
            }
        }
        structure.with(new BlockPos(2, 1, 2), SWBlocks.RS_ENGINEERING);
        for (BlockPos air : new BlockPos[]{new BlockPos(2, 1, 0), new BlockPos(2, 1, 1), new BlockPos(1, 1, 2), new BlockPos(2, 2, 0),
                new BlockPos(2, 2, 1), new BlockPos(0, 2, 2), new BlockPos(1, 2, 2), new BlockPos(2, 2, 2)}) structure.air(air);
        return structure;
    }

    /**
     * Refinaria ({@code RefineryMultiblock}, molde {@code refinery.nbt}, 5×3×3): andaimes embaixo com uma fileira de cinco
     * canos no meio; engenharia leve no meio de trás (duas camadas) e pesada no meio da frente (duas camadas); duas torres
     * de 2×2×2 chapas de ferro dos lados; a engenharia de redstone na frente à direita. O martelo vai na pesada de cima.
     */
    private static StoneMultiblock refinery() {
        StoneMultiblock structure = new StoneMultiblock("refinery", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.REFINERY, 5, 3, 3, new BlockPos(2, 1, 2), new BlockPos(2, 1, 2));
        for (int x = 0; x <= 4; x++) structure.with(new BlockPos(x, 0, 1), SWBlocks.FLUID_PIPE);
        structure.with(new BlockPos(2, 0, 0), SWBlocks.LIGHT_ENGINEERING).with(new BlockPos(2, 1, 0), SWBlocks.LIGHT_ENGINEERING);
        structure.with(new BlockPos(2, 0, 2), SWBlocks.HEAVY_ENGINEERING).with(new BlockPos(2, 1, 2), SWBlocks.HEAVY_ENGINEERING);
        structure.with(new BlockPos(4, 1, 2), SWBlocks.RS_ENGINEERING);
        Supplier<Block> sheetmetal = () -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get();
        for (int x : new int[]{0, 1, 3, 4}) {
            for (int y = 1; y <= 2; y++) {
                for (int z = 0; z <= 1; z++) structure.with(new BlockPos(x, y, z), sheetmetal);
            }
        }
        structure.air(new BlockPos(2, 1, 1)).air(new BlockPos(2, 2, 0)).air(new BlockPos(2, 2, 1));
        for (int x : new int[]{0, 1, 3}) structure.air(new BlockPos(x, 1, 2));
        for (int x = 0; x <= 4; x++) structure.air(new BlockPos(x, 2, 2));
        return structure;
    }

    /**
     * Gerador a diesel ({@code DieselGeneratorMultiblock}, molde {@code diesel_generator.nbt}, 3×3×5): a parede de nove
     * radiadores numa ponta (z 0); andaimes embaixo com um cano no meio; o corpo de engenharia pesada, com a de redstone
     * no lado do meio; na outra ponta (z 4) um bloco gerador embaixo entre dois canos e três geradores em cima. O martelo
     * vai no gerador de cima do meio.
     */
    private static StoneMultiblock dieselGenerator() {
        StoneMultiblock structure = new StoneMultiblock("diesel_generator", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.DIESEL_GENERATOR, 3, 3, 5, new BlockPos(1, 1, 2), new BlockPos(1, 1, 4));
        for (int x = 0; x <= 2; x++) {
            for (int y = 0; y <= 2; y++) structure.with(new BlockPos(x, y, 0), SWBlocks.RADIATOR_BLOCK);
            structure.with(new BlockPos(x, 1, 4), SWBlocks.GENERATOR_BLOCK).air(new BlockPos(x, 2, 4));
            for (int z = 1; z <= 3; z++) structure.with(new BlockPos(x, 1, z), SWBlocks.HEAVY_ENGINEERING);
            structure.with(new BlockPos(x, 2, 2), SWBlocks.HEAVY_ENGINEERING);
        }
        for (int z = 1; z <= 3; z++) structure.with(new BlockPos(1, 0, z), SWBlocks.FLUID_PIPE);
        structure.with(new BlockPos(0, 0, 4), SWBlocks.FLUID_PIPE).with(new BlockPos(2, 0, 4), SWBlocks.FLUID_PIPE);
        structure.with(new BlockPos(1, 0, 4), SWBlocks.GENERATOR_BLOCK);
        structure.with(new BlockPos(2, 1, 2), SWBlocks.RS_ENGINEERING);
        structure.with(new BlockPos(1, 2, 1), SWBlocks.HEAVY_ENGINEERING).with(new BlockPos(1, 2, 3), SWBlocks.HEAVY_ENGINEERING);
        for (BlockPos air : new BlockPos[]{new BlockPos(0, 2, 1), new BlockPos(2, 2, 1), new BlockPos(0, 2, 3), new BlockPos(2, 2, 3)}) structure.air(air);
        return structure;
    }

    /**
     * Misturador ({@code MixerMultiblock}, molde {@code mixer.nbt}, 3×3×3): andaimes atrás embaixo, canos no canto da
     * frente embaixo com engenharia leve; a cuba de 2×2 chapas de ferro no meio; engenharia leve à esquerda, a de
     * redstone na frente à direita; em cima, uma grade de aço e a engenharia leve do motor. O martelo vai na chapa do
     * meio.
     */
    private static StoneMultiblock mixer() {
        StoneMultiblock structure = new StoneMultiblock("mixer", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.MIXER, 3, 3, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 1));
        structure.with(new BlockPos(0, 0, 1), SWBlocks.FLUID_PIPE).with(new BlockPos(1, 0, 1), SWBlocks.FLUID_PIPE)
                .with(new BlockPos(1, 0, 2), SWBlocks.FLUID_PIPE);
        structure.with(new BlockPos(0, 0, 2), SWBlocks.LIGHT_ENGINEERING).with(new BlockPos(0, 1, 1), SWBlocks.LIGHT_ENGINEERING)
                .with(new BlockPos(0, 1, 2), SWBlocks.LIGHT_ENGINEERING).with(new BlockPos(1, 2, 1), SWBlocks.LIGHT_ENGINEERING);
        Supplier<Block> sheetmetal = () -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get();
        for (int x = 1; x <= 2; x++) {
            for (int z = 0; z <= 1; z++) structure.with(new BlockPos(x, 1, z), sheetmetal);
        }
        structure.with(new BlockPos(2, 1, 2), SWBlocks.RS_ENGINEERING);
        structure.with(new BlockPos(0, 2, 1), SWBlocks.STEEL_FENCE);
        for (BlockPos air : new BlockPos[]{new BlockPos(0, 1, 0), new BlockPos(1, 1, 2), new BlockPos(0, 2, 0), new BlockPos(1, 2, 0),
                new BlockPos(2, 2, 0), new BlockPos(2, 2, 1), new BlockPos(0, 2, 2), new BlockPos(1, 2, 2), new BlockPos(2, 2, 2)}) {
            structure.air(air);
        }
        return structure;
    }

    private static StoneMultiblock sawmill() {
        StoneMultiblock structure = new StoneMultiblock("sawmill", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.SAWMILL, 5, 2, 3, new BlockPos(2, 1, 1), new BlockPos(2, 0, 2));
        Supplier<Block> sheetmetal = () -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get();
        for (int x = 1; x <= 3; x++) {
            structure.with(new BlockPos(x, 0, 0), SWBlocks.LIGHT_ENGINEERING);
            structure.with(new BlockPos(x, 1, 0), SWBlocks.LIGHT_ENGINEERING);
            structure.with(new BlockPos(x, 0, 2), sheetmetal);
        }
        structure.with(new BlockPos(3, 0, 1), SWBlocks.HEAVY_ENGINEERING);
        structure.with(new BlockPos(1, 1, 1), SWBlocks.HEAVY_ENGINEERING);
        structure.with(new BlockPos(0, 1, 2), SWBlocks.RS_ENGINEERING);
        structure.with(new BlockPos(1, 1, 2), sheetmetal);
        for (int x : new int[]{0, 2, 3, 4}) {
            BlockPos local = new BlockPos(x, 1, 1);
            structure.with(local, SWBlocks.CONVEYOR_BASIC);
            conveyorRule(structure, local);
        }
        for (BlockPos air : new BlockPos[]{new BlockPos(0, 1, 0), new BlockPos(4, 1, 0), new BlockPos(2, 1, 2), new BlockPos(3, 1, 2),
                new BlockPos(4, 1, 2)}) structure.air(air);
        return structure;
    }

    /**
     * Escavadeira ({@code ExcavatorMultiblock}, molde {@code excavator.nbt}, 3×3×6, martelo na engenharia pesada do meio
     * de trás), em camadas de baixo para cima, linhas da ponta dos braços (z 0) até a traseira (z 5). A coluna do meio
     * dos braços é ar: ali entra a roda de caçambas, que a escavadeira forma junto, de lado, com o centro na casa
     * (1, 1, 1) — como o {@code createStructure} do IE.
     */
    private static StoneMultiblock excavator() {
        // dentro do método: os campos da classe ainda não existem quando EXCAVATOR é montado
        String[][] layout = {
                {"S.S", "S.S", "S.S", "M.M", "M.L", "RMM"},
                {"L.H", "L.H", "L.H", "M.M", "M.L", "DHM"},
                {"L.M", "L.M", "L.M", "R.M", "R.L", "MMM"}};
        StoneMultiblock structure = new StoneMultiblock("excavator", () -> SWBlocks.SHEETMETAL.get("sheetmetal_steel").get(),
                SWBlocks.EXCAVATOR, 3, 3, 6, new BlockPos(1, 1, 5), new BlockPos(1, 1, 5));
        for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 6; z++) {
                for (int x = 0; x < 3; x++) {
                    BlockPos local = new BlockPos(x, y, z);
                    switch (layout[y][z].charAt(x)) {
                        case '.' -> structure.air(local);
                        case 'S' -> structure.with(local, () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get());
                        case 'L' -> structure.with(local, SWBlocks.LIGHT_ENGINEERING);
                        case 'H' -> structure.with(local, SWBlocks.HEAVY_ENGINEERING);
                        case 'D' -> structure.with(local, SWBlocks.RS_ENGINEERING);
                        case 'R' -> structure.with(local, SWBlocks.RADIATOR_BLOCK);
                        default -> {}
                    }
                }
            }
        }
        structure.afterForming((level, master, facing) -> SWMultiblocks.BUCKET_WHEEL.tryForm(level,
                SWMultiblocks.EXCAVATOR.toWorld(master, facing, net.industrialnexus.steelworks.block.entity.ExcavatorBlockEntity.WHEEL_CENTER),
                facing.getCounterClockWise()));
        return structure;
    }

    /**
     * Observador ressonante ({@code ChunkLoaderMultiblock}, molde {@code chunk_loader.nbt}, 3×5×3, martelo no painel de
     * redstone da frente), em camadas de baixo para cima, linhas de trás (z 0) para a frente: nove de concreto; cercas de
     * aço nos cantos, engenharia leve no meio de três lados, o painel na frente e a engenharia ressonante no centro;
     * andaimes de aço com a outra engenharia ressonante no meio (o mestre); o sensor de sculk calibrado entre quatro
     * janelas de aço voltadas para ele; e, no alto, a janela deitada sobre ele. Ao desmontar, janelas, cercas e sensor
     * voltam virados como no molde.
     */
    private static StoneMultiblock resonanzObserver() {
        String[][] layout = {
                {"CCC", "CCC", "CCC"},
                {"FLF", "LRL", "FDF"},
                {"SSS", "SRS", "SSS"},
                {"SWS", "WOW", "SWS"},
                {"SSS", "SWS", "SSS"}};
        StoneMultiblock structure = new StoneMultiblock("resonanz_observer", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.RESONANZ_OBSERVER, 3, 5, 3, new BlockPos(1, 2, 1), new BlockPos(1, 1, 2));
        // a frente de cada janela no molde: a de trás olha para a frente, as dos lados para o meio, a de cima para baixo
        java.util.Map<BlockPos, net.minecraft.core.Direction> windows = java.util.Map.of(new BlockPos(1, 3, 0), net.minecraft.core.Direction.SOUTH,
                new BlockPos(0, 3, 1), net.minecraft.core.Direction.EAST, new BlockPos(2, 3, 1), net.minecraft.core.Direction.WEST,
                new BlockPos(1, 3, 2), net.minecraft.core.Direction.NORTH, new BlockPos(1, 4, 1), net.minecraft.core.Direction.DOWN);
        for (int y = 0; y < 5; y++) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 3; x++) {
                    BlockPos local = new BlockPos(x, y, z);
                    switch (layout[y][z].charAt(x)) {
                        case 'C' -> structure.with(local, SWBlocks.CONCRETE);
                        case 'L' -> structure.with(local, SWBlocks.LIGHT_ENGINEERING);
                        case 'R' -> structure.with(local, SWBlocks.RESONANZ_ENGINEERING);
                        case 'D' -> structure.with(local, SWBlocks.RS_ENGINEERING);
                        case 'F' -> {
                            // cada canto liga nas duas engenharias vizinhas: para o meio em x e para o meio em z
                            net.minecraft.core.Direction alongX = x == 0 ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.WEST;
                            net.minecraft.core.Direction alongZ = z == 0 ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.NORTH;
                            structure.with(local, SWBlocks.STEEL_FENCE);
                            structure.rule(local, (state, facing) -> true, facing -> SWBlocks.STEEL_FENCE.get().defaultBlockState()
                                    .setValue(net.minecraft.world.level.block.CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(templateToWorld(alongX, facing)), true)
                                    .setValue(net.minecraft.world.level.block.CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(templateToWorld(alongZ, facing)), true));
                        }
                        case 'W' -> {
                            net.minecraft.core.Direction front = windows.get(local);
                            structure.with(local, SWBlocks.STEEL_WINDOW);
                            structure.rule(local, (state, facing) -> true, facing -> SWBlocks.STEEL_WINDOW.get().defaultBlockState()
                                    .setValue(net.industrialnexus.steelworks.block.deco.WindowBlock.FACING, templateToWorld(front, facing)));
                        }
                        case 'O' -> {
                            Supplier<Block> sensor = () -> net.minecraft.world.level.block.Blocks.CALIBRATED_SCULK_SENSOR;
                            structure.with(local, sensor);
                            structure.rule(local, (state, facing) -> true, facing -> sensor.get().defaultBlockState()
                                    .setValue(net.minecraft.world.level.block.CalibratedSculkSensorBlock.FACING,
                                            templateToWorld(net.minecraft.core.Direction.NORTH, facing)));
                        }
                        default -> {}
                    }
                }
            }
        }
        return structure;
    }

    /**
     * Torre de rádio ({@code RadioTowerMultiblock}, molde {@code radio_tower.nbt}, 5×19×6, mestre em (2, 8, 2), o martelo
     * na engenharia de redstone do meio da frente): coluna de concreto 3×3 com dez andares; na frente embaixo, o radiador
     * e as chapas de aço, e em cima delas a engenharia leve e as duas de redstone (as tomadas). No alto, a cabine de chapa
     * de alumínio com lajes nas bordas, o miolo de engenharia de redstone em cruz, e o mastro com cercas.
     */
    private static StoneMultiblock radioTower() {
        String[] core = {".....", ".CCC.", ".CCC.", ".CCC.", ".....", "....."};
        String[] base = {".....", ".CCC.", ".CCC.", ".CCC.", ".RMM.", ".LDD."};
        String[][] layout = {base, base, core, core, core, core, core, core, core, core,
                {".TAT.", "TAAAT", "AAAAA", "TAAAT", ".TAT.", "....."},
                {"AAAAA", "A...A", "A.D.A", "A...A", "AAAAA", "....."},
                {"AAAAA", "A.D.A", "ADDDA", "A.D.A", "AAAAA", "....."},
                {"AAAAA", "A...A", "A.D.A", "A...A", "AAAAA", "....."},
                {".BAB.", "BAAAB", "AAAAA", "BAAAB", ".BAB.", "....."},
                {".....", "..F..", ".FAF.", "..F..", ".....", "....."},
                {".....", ".....", "..A..", ".....", ".....", "....."},
                {".....", ".....", "..F..", ".....", ".....", "....."},
                {".....", ".....", "..F..", ".....", ".....", "....."}};
        StoneMultiblock structure = new StoneMultiblock("radio_tower", SWBlocks.CONCRETE, SWBlocks.RADIO_TOWER, 5, 19, 6,
                net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.MASTER, net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.TRIGGER);
        Supplier<Block> aluminum = () -> SWBlocks.SHEETMETAL.get("sheetmetal_aluminum").get();
        Supplier<Block> slab = () -> SWBlocks.SHEETMETAL_SLAB.get("sheetmetal_aluminum").get();
        // as quatro cercas do pé do mastro ligam no bloco do meio; as duas de cima, em nada
        java.util.Map<BlockPos, net.minecraft.core.Direction> fences = java.util.Map.of(
                new BlockPos(2, 15, 1), net.minecraft.core.Direction.SOUTH, new BlockPos(1, 15, 2), net.minecraft.core.Direction.EAST,
                new BlockPos(3, 15, 2), net.minecraft.core.Direction.WEST, new BlockPos(2, 15, 3), net.minecraft.core.Direction.NORTH);
        for (int y = 0; y < 19; y++) {
            for (int z = 0; z < 6; z++) {
                for (int x = 0; x < 5; x++) {
                    BlockPos local = new BlockPos(x, y, z);
                    switch (layout[y][z].charAt(x)) {
                        case '.' -> structure.air(local);
                        case 'R' -> structure.with(local, SWBlocks.RADIATOR_BLOCK);
                        case 'M' -> structure.with(local, () -> SWBlocks.SHEETMETAL.get("sheetmetal_steel").get());
                        case 'L' -> structure.with(local, SWBlocks.LIGHT_ENGINEERING);
                        case 'D' -> structure.with(local, SWBlocks.RS_ENGINEERING);
                        case 'A' -> structure.with(local, aluminum);
                        case 'T', 'B' -> {
                            // o IE compara o estado inteiro: a laje tem de estar na metade do molde
                            net.minecraft.world.level.block.state.properties.SlabType type = layout[y][z].charAt(x) == 'T'
                                    ? net.minecraft.world.level.block.state.properties.SlabType.TOP : net.minecraft.world.level.block.state.properties.SlabType.BOTTOM;
                            structure.with(local, slab);
                            structure.rule(local, (state, facing) -> state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE) == type,
                                    facing -> slab.get().defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, type));
                        }
                        case 'F' -> {
                            net.minecraft.core.Direction toward = fences.get(local);
                            structure.with(local, SWBlocks.ALUMINUM_FENCE);
                            structure.rule(local, (state, facing) -> true, facing -> toward == null ? SWBlocks.ALUMINUM_FENCE.get().defaultBlockState()
                                    : SWBlocks.ALUMINUM_FENCE.get().defaultBlockState()
                                    .setValue(net.minecraft.world.level.block.CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(templateToWorld(toward, facing)), true));
                        }
                        default -> {}
                    }
                }
            }
        }
        return structure;
    }

    /**
     * Estante de caixotes ({@code ShelfMultiblock}, molde {@code shelf.nbt}, 4×4×2, mestre na perna (0, 0, 0), martelo na
     * passarela (1, 1, 1)): no chão, quatro cercas de aço ligadas duas a duas; nos dois andares de baixo, passarelas de aço
     * com grade só para fora nas pontas; no de cima, passarelas sem grade. O IE compara o estado inteiro: grade a mais, a
     * menos ou tinta na passarela não servem.
     */
    private static StoneMultiblock shelf() {
        StoneMultiblock structure = new StoneMultiblock("shelf", SWBlocks.STEEL_CATWALK, SWBlocks.SHELF, 4, 4, 2,
                net.industrialnexus.steelworks.block.entity.ShelfBlockEntity.MASTER, net.industrialnexus.steelworks.block.entity.ShelfBlockEntity.TRIGGER);
        for (int y = 0; y < 4; y++) {
            for (int z = 0; z < 2; z++) {
                for (int x = 0; x < 4; x++) {
                    BlockPos local = new BlockPos(x, y, z);
                    if (y == 0) {
                        if (x == 1 || x == 2) {
                            structure.air(local);
                            continue;
                        }
                        net.minecraft.core.Direction toward = z == 0 ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.NORTH;
                        structure.with(local, SWBlocks.STEEL_FENCE);
                        structure.rule(local, (state, facing) -> state.getValue(
                                        net.minecraft.world.level.block.CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(templateToWorld(toward, facing))),
                                facing -> SWBlocks.STEEL_FENCE.get().defaultBlockState().setValue(
                                        net.minecraft.world.level.block.CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(templateToWorld(toward, facing)), true));
                    } else {
                        net.minecraft.core.Direction railing = y == 3 ? null : x == 0 ? net.minecraft.core.Direction.WEST
                                : x == 3 ? net.minecraft.core.Direction.EAST : null;
                        structure.rule(local, (state, facing) -> state.equals(shelfCatwalk(railing, facing)
                                        .setValue(net.industrialnexus.steelworks.block.deco.CatwalkBlock.WATERLOGGED,
                                                state.getValue(net.industrialnexus.steelworks.block.deco.CatwalkBlock.WATERLOGGED))),
                                facing -> shelfCatwalk(railing, facing));
                    }
                }
            }
        }
        return structure;
    }

    /** A passarela de aço sem tinta, com grade só em {@code railing} (do molde), girada para a frente {@code facing}. */
    private static BlockState shelfCatwalk(@org.jetbrains.annotations.Nullable net.minecraft.core.Direction railing, net.minecraft.core.Direction facing) {
        BlockState state = SWBlocks.STEEL_CATWALK.get().defaultBlockState();
        return railing == null ? state : state.setValue(net.industrialnexus.steelworks.block.deco.CatwalkBlock.RAILINGS.get(templateToWorld(railing, facing)), true);
    }

    /** Uma direção do molde no mundo, com a frente da estrutura em {@code facing} (no molde, o sul). */
    private static net.minecraft.core.Direction templateToWorld(net.minecraft.core.Direction template, net.minecraft.core.Direction facing) {
        if (template.getAxis().isVertical()) return template;
        net.minecraft.core.Direction result = template;
        for (net.minecraft.core.Direction step = net.minecraft.core.Direction.SOUTH; step != facing; step = step.getClockWise()) {
            result = result.getClockWise();
        }
        return result;
    }

    /**
     * Roda de caçambas ({@code BucketWheelMultiblock}, molde {@code bucket_wheel.nbt}, 7×7×1, martelo no bloco de aço do
     * centro): um anel de andaimes de aço com blocos de aço no centro, nas quatro pontas e nos quatro cantos de dentro.
     * Forma sozinha ou junto com a escavadeira.
     */
    private static StoneMultiblock bucketWheel() {
        String[] layout = {"...B...", ".BSSSB.", ".SSSSS.", "BSSBSSB", ".SSSSS.", ".BSSSB.", "...B..."};
        StoneMultiblock structure = new StoneMultiblock("bucket_wheel", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.BUCKET_WHEEL, 7, 7, 1, new BlockPos(3, 3, 0), new BlockPos(3, 3, 0));
        Supplier<Block> steel = () -> net.industrialnexus.ic2.registry.IC2AutoBlocks.STEEL_BLOCK.get();
        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < 7; x++) {
                BlockPos local = new BlockPos(x, y, 0);
                switch (layout[y].charAt(x)) {
                    case '.' -> structure.air(local);
                    case 'B' -> structure.with(local, steel);
                    default -> {}
                }
            }
        }
        return structure;
    }

    private static StoneMultiblock assembler() {
        StoneMultiblock structure = new StoneMultiblock("assembler", () -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get(),
                SWBlocks.ASSEMBLER, 3, 3, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 2));
        Supplier<Block> scaffolding = () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
        Supplier<Block> slab = () -> SWBlocks.SHEETMETAL_SLAB.get("sheetmetal_iron").get();
        for (int x = 0; x < 3; x++) structure.with(new BlockPos(x, 0, 0), scaffolding).with(new BlockPos(x, 0, 2), scaffolding);
        structure.with(new BlockPos(0, 0, 1), SWBlocks.RS_ENGINEERING).with(new BlockPos(2, 0, 1), SWBlocks.RS_ENGINEERING);
        structure.with(new BlockPos(1, 0, 1), SWBlocks.LIGHT_ENGINEERING).with(new BlockPos(1, 1, 1), SWBlocks.LIGHT_ENGINEERING);
        for (int z : new int[]{0, 2}) {
            BlockPos local = new BlockPos(1, 1, z);
            structure.with(local, SWBlocks.CONVEYOR_BASIC);
            // no molde as duas correm para o norte (−z), que aqui é para trás
            conveyorRule(structure, local, net.minecraft.core.Direction::getOpposite);
        }
        for (int z = 0; z < 3; z++) {
            for (int x : new int[]{0, 2}) {
                BlockPos local = new BlockPos(x, 2, z);
                structure.with(local, slab);
                structure.rule(local, (state, facing) -> state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE)
                                == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM,
                        facing -> slab.get().defaultBlockState());
            }
        }
        return structure;
    }

    /** A esteira da casa {@code local} tem de correr para a direita de quem olha a frente, e volta assim ao desmontar. */
    private static void conveyorRule(StoneMultiblock structure, BlockPos local) {
        conveyorRule(structure, local, net.minecraft.core.Direction::getCounterClockWise);
    }

    /** A esteira da casa {@code local} tem de correr para {@code toward} da frente, e volta assim ao desmontar. */
    private static void conveyorRule(StoneMultiblock structure, BlockPos local,
                                     java.util.function.UnaryOperator<net.minecraft.core.Direction> toward) {
        structure.rule(local, (state, facing) -> state.getValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING) == toward.apply(facing)
                        && state.getValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.SLOPE) == net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.Slope.HORIZONTAL,
                facing -> SWBlocks.CONVEYOR_BASIC.get().defaultBlockState().setValue(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.FACING, toward.apply(facing)));
    }

    private static StoneMultiblock automatedWorkbench() {
        StoneMultiblock structure = new StoneMultiblock("automated_workbench", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.AUTOMATED_WORKBENCH, 3, 2, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 2));
        structure.with(new BlockPos(2, 0, 0), SWBlocks.HEAVY_ENGINEERING);
        structure.with(new BlockPos(2, 1, 0), SWBlocks.HEAVY_ENGINEERING);
        for (int y = 0; y < 2; y++) {
            structure.with(new BlockPos(0, y, 1), SWBlocks.LIGHT_ENGINEERING);
            structure.with(new BlockPos(0, y, 2), SWBlocks.LIGHT_ENGINEERING);
        }
        structure.with(new BlockPos(1, 0, 2), SWBlocks.RS_ENGINEERING);
        for (BlockPos local : new BlockPos[]{new BlockPos(0, 1, 0), new BlockPos(1, 1, 1), new BlockPos(2, 1, 1)}) {
            structure.with(local, SWBlocks.CONVEYOR_BASIC);
            conveyorRule(structure, local);
        }
        structure.with(new BlockPos(1, 1, 0), SWBlocks.CONVEYOR_BASIC);
        conveyorRule(structure, new BlockPos(1, 1, 0), facing -> facing);
        Supplier<Block> slab = () -> SWBlocks.TREATED_WOOD_SLAB.get("horizontal").get();
        for (BlockPos local : new BlockPos[]{new BlockPos(1, 1, 2), new BlockPos(2, 1, 2)}) {
            structure.with(local, slab);
            structure.rule(local, (state, facing) -> state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE) == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM,
                    facing -> slab.get().defaultBlockState());
        }
        return structure;
    }

    private static StoneMultiblock metalPress() {
        StoneMultiblock structure = new StoneMultiblock("metal_press", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.METAL_PRESS, 3, 3, 1, new BlockPos(1, 1, 0), new BlockPos(1, 1, 0));
        structure.with(new BlockPos(1, 0, 0), SWBlocks.RS_ENGINEERING);
        structure.with(new BlockPos(1, 1, 0), () -> Blocks.PISTON);
        structure.rule(new BlockPos(1, 1, 0), (state, facing) -> true,
                facing -> Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, net.minecraft.core.Direction.DOWN));
        for (int x : new int[]{0, 2}) {
            BlockPos local = new BlockPos(x, 1, 0);
            structure.with(local, SWBlocks.CONVEYOR_BASIC);
            conveyorRule(structure, local);
        }
        structure.air(new BlockPos(0, 2, 0));
        structure.air(new BlockPos(2, 2, 0));
        structure.with(new BlockPos(1, 2, 0), SWBlocks.HEAVY_ENGINEERING);
        return structure;
    }

    /** Pernas nos quatro cantos de baixo e ar entre elas; por dentro, ar do segundo ao penúltimo nível; o resto, chapa. */
    private static StoneMultiblock vessel(String name, java.util.function.Supplier<? extends StoneMultiblockBlock> formed, int height) {
        StoneMultiblock structure = new StoneMultiblock(name, () -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get(), formed,
                3, height, 3, new BlockPos(1, 0, 1), new BlockPos(1, 1, 2));
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                boolean center = x == 1 && z == 1;
                if (x != 1 && z != 1) structure.with(new BlockPos(x, 0, z), SWBlocks.TREATED_FENCE);
                else if (!center) structure.air(new BlockPos(x, 0, z));
                if (center) for (int y = 1; y < height - 1; y++) structure.air(new BlockPos(x, y, z));
            }
        }
        return structure;
    }


    private static StoneMultiblock crusher() {
        StoneMultiblock structure = new StoneMultiblock("crusher", () -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get(),
                SWBlocks.CRUSHER, 5, 3, 3, new BlockPos(2, 1, 1), new BlockPos(2, 1, 2));
        for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 5; x++) {
                    BlockPos local = new BlockPos(x, y, z);
                    switch (CRUSHER_LAYOUT[y][z].charAt(x)) {
                        case '.' -> structure.air(local);
                        case 'L' -> structure.with(local, SWBlocks.LIGHT_ENGINEERING);
                        case 'R' -> structure.with(local, SWBlocks.RS_ENGINEERING);
                        case 'F' -> structure.with(local, SWBlocks.STEEL_FENCE);
                        case 'H' -> structure.with(local, () -> Blocks.HOPPER);
                        default -> {}
                    }
                }
            }
        }
        return structure;
    }

    private static StoneMultiblock improved() {
        StoneMultiblock structure = new StoneMultiblock("improved_blast_furnace", SWBlocks.REINFORCED_BLAST_BRICK,
                SWBlocks.IMPROVED_BLAST_FURNACE, 3, 4, 3, new BlockPos(1, 1, 1), new BlockPos(1, 1, 2));
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 1 && z == 1) structure.with(new BlockPos(x, 3, z), () -> Blocks.HOPPER);
                else structure.air(new BlockPos(x, 3, z));
            }
        }
        return structure;
    }

    private SWMultiblocks() {}

    /** Martelo do Craft Energy num tijolo: forma a estrutura que tiver ali, se estiver completa. */
    public static void init() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            for (StoneMultiblock structure : ALL) {
                if (structure.tryForm(level, hit.getBlockPos(), hit.getDirection())) return InteractionResult.SUCCESS;
            }
            // isolador de passagem: o martelo num dos dois conectores ({@code FeedthroughMultiblock})
            if (net.industrialnexus.steelworks.wire.Feedthroughs.tryForm(level, hit.getBlockPos())) return InteractionResult.SUCCESS;
            return InteractionResult.PASS;
        });
        // a chave de fenda na casa de redstone (a caixa do britador, o bloco de baixo do tanque e do silo) inverte o
        // controle ({@code RedstoneControl.click})
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(SWItems.SCREWDRIVER.get())) return InteractionResult.PASS;
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (!(state.getBlock() instanceof StoneMultiblockBlock block)
                    || !(block.master(level, hit.getBlockPos(), state) instanceof RedstoneControlled machine)
                    || !machine.isRedstonePart(block.local(state))) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                machine.toggleRedstone();
                player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.rs_control."
                        + (machine.redstoneEnables() ? "inverted_on" : "inverted_off")));
            }
            return InteractionResult.SUCCESS;
        });
    }
}
