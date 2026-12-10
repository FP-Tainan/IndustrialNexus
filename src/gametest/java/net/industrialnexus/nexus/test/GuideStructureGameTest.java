package net.industrialnexus.nexus.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.machines.machine.world.LaserDrillBlockEntity;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.nexus.GuideStructures.Structure;
import net.industrialnexus.steelworks.multiblock.StoneMultiblock;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * As estruturas que o livro-guia desenha em 3D, montadas no mundo letra por letra da planta: cada uma tem de
 * funcionar do jeito que o capítulo diz. Se alguém mudar a regra de uma máquina, a planta do livro cai aqui.
 */
public class GuideStructureGameTest {
    private static final int GENERATOR_FUEL_SLOT = 1;

    /** Monta a estrutura a partir da casa de origem e devolve onde ficou cada letra. */
    private static List<BlockPos> build(GameTestHelper helper, String key, BlockPos origin, char letter) {
        Structure structure = GuideStructures.ALL.get(key);
        List<BlockPos> found = new ArrayList<>();
        for (int y = 0; y < structure.sizeY(); y++) {
            for (int z = 0; z < structure.sizeZ(); z++) {
                for (int x = 0; x < structure.sizeX(); x++) {
                    String state = structure.at(x, y, z);
                    if (state == null) continue;
                    BlockPos pos = origin.offset(x, y, z);
                    try {
                        helper.setBlock(pos, BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState());
                    } catch (CommandSyntaxException error) {
                        helper.fail("estado de bloco que não se lê na planta " + key + ": " + state);
                        continue;
                    }
                    if (structure.layers().get(y)[z].charAt(x) == letter) found.add(pos);
                }
            }
        }
        return found;
    }

    private static int data(MachineBlockEntity machine, int field) {
        var data = machine.getContainerData();
        return (data.get(field * 2) & 0xFFFF) | ((data.get(field * 2 + 1) & 0xFFFF) << 16);
    }

    /** "Reator com seis câmaras": uma câmara em cada face dá a grade de nove colunas. */
    @GameTest(maxTicks = 60)
    public void guideReactorHasNineColumns(GameTestHelper helper) {
        BlockPos reactorPos = build(helper, "reactor", new BlockPos(1, 1, 1), 'R').getFirst();
        MachineBlockEntity reactor = helper.getBlockEntity(reactorPos, MachineBlockEntity.class);
        helper.succeedWhen(() -> {
            int columns = data(reactor, MachineBlockEntity.DATA_MODE) & 15;
            if (columns != 9) helper.fail("as seis câmaras da planta deveriam dar 9 colunas, deram " + columns);
        });
    }

    /** "Reator a fluido": a casca de vasos com escotilha e portas fecha, e o reator passa a ser a fluido. */
    @GameTest(maxTicks = 60)
    public void guideFluidReactorForms(GameTestHelper helper) {
        BlockPos reactorPos = build(helper, "fluid_reactor", new BlockPos(1, 1, 1), 'R').getFirst();
        MachineBlockEntity reactor = helper.getBlockEntity(reactorPos, MachineBlockEntity.class);
        helper.succeedWhen(() -> {
            int mode = data(reactor, MachineBlockEntity.DATA_MODE);
            if ((mode & 16) == 0) helper.fail("a casca da planta deveria fazer o reator a fluido");
            if ((mode & 15) != 9) helper.fail("as seis câmaras dentro da casca deveriam dar 9 colunas, deram " + (mode & 15));
        });
    }

    /** "Perfuração a laser": as quatro perfuratrizes da planta acham a base. */
    @GameTest(maxTicks = 20)
    public void guideLaserDrillsFindTheBase(GameTestHelper helper) {
        List<BlockPos> drills = new ArrayList<>();
        for (char letter : new char[]{'N', 'S', 'W', 'E'}) drills.addAll(build(helper, "laser_drill", new BlockPos(1, 1, 1), letter));
        helper.succeedWhen(() -> {
            for (BlockPos drill : drills) {
                LaserDrillBlockEntity entity = helper.getBlockEntity(drill, LaserDrillBlockEntity.class);
                if (entity.laserBase() == null) helper.fail("a perfuratriz em " + drill + " não acha a base");
            }
        });
    }

    /** "Primeira instalação": o gerador com carvão enche a caixa de baterias pelo cabo, e ela passa ao triturador. */
    @GameTest(maxTicks = 300)
    public void guideFirstSetupCarriesEnergy(GameTestHelper helper) {
        BlockPos origin = new BlockPos(1, 1, 1);
        BlockPos generator = build(helper, "first_setup", origin, 'G').getFirst();
        BlockPos batbox = origin.offset(2, 0, 0);
        BlockPos macerator = origin.offset(4, 0, 0);
        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        helper.succeedWhen(() -> {
            if (helper.getBlockEntity(batbox, MachineBlockEntity.class).getStoredEnergy() <= 0) helper.fail("a caixa de baterias ainda está vazia");
            if (helper.getBlockEntity(macerator, MachineBlockEntity.class).getStoredEnergy() <= 0) helper.fail("o triturador ainda não recebeu energia");
        });
    }

    /** "Coqueria": a caixa de tijolos da planta forma com o martelo no meio de uma face lateral. */
    @GameTest(maxTicks = 20)
    public void guideCokeOvenForms(GameTestHelper helper) {
        formsFromBlueprint(helper, "coke_oven", SWMultiblocks.COKE_OVEN, new BlockPos(1, 1, 1));
        helper.succeed();
    }

    /** "Alto-forno bruto": idem, com tijolos refratários. */
    @GameTest(maxTicks = 20)
    public void guideCrudeBlastFurnaceForms(GameTestHelper helper) {
        formsFromBlueprint(helper, "crude_blast_furnace", SWMultiblocks.CRUDE_BLAST_FURNACE, new BlockPos(1, 1, 1));
        helper.succeed();
    }

    /** "Forno de liga": o cubo 2×2×2 da planta forma batendo em qualquer bloco de uma face. */
    @GameTest(maxTicks = 20)
    public void guideAlloyKilnForms(GameTestHelper helper) {
        formsFromBlueprint(helper, "alloy_kiln", SWMultiblocks.ALLOY_KILN, new BlockPos(1, 1, 1));
        helper.succeed();
    }

    /** "Alto-forno aprimorado": os 27 tijolos reforçados e o funil da planta formam com o martelo. */
    @GameTest(maxTicks = 20)
    public void guideImprovedBlastFurnaceForms(GameTestHelper helper) {
        formsFromBlueprint(helper, "improved_blast_furnace", SWMultiblocks.IMPROVED_BLAST_FURNACE, new BlockPos(1, 1, 1));
        helper.succeed();
    }

    private static void formsFromBlueprint(GameTestHelper helper, String key, StoneMultiblock structure, BlockPos origin) {
        build(helper, key, origin, 'C');
        BlockPos onWestFace = helper.absolutePos(origin.offset(0, 1, 1));
        if (!structure.tryForm(helper.getLevel(), onWestFace, Direction.WEST)) helper.fail("a planta " + key + " não forma com o martelo");
        if (!helper.getLevel().getBlockState(onWestFace).is(structure.formed())) helper.fail("a planta " + key + " deveria virar o forno");
    }
}
