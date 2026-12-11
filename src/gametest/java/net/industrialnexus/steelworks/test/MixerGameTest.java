package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.entity.BarrelBlockEntity;
import net.industrialnexus.steelworks.block.entity.MixerBlockEntity;
import net.industrialnexus.steelworks.fluid.MultiFluidTank;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

/**
 * Misturador: forma pela planta do livro e volta como era; água com duas areias, cascalho e argila vira concreto
 * líquido, com as casas presas enquanto mistura; com sinal de redstone nada anda; o cano da frente despeja o fluido de
 * baixo e, com o botão, todos a partir do de cima; o cano da esquerda enche por fora e o do meio não aceita nada.
 */
public class MixerGameTest {
    private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);
    private static final long BUCKET = FluidConstants.BUCKET;

    private static BlockPos at(BlockPos local) {
        return ORIGIN.offset(local);
    }

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    private static long mb(long millibuckets) {
        return millibuckets * BUCKET / 1000;
    }

    /** A planta do livro, camada a camada. */
    private static void build(GameTestHelper helper) {
        String[][] layers = {{"SSS", "PPS", "LPS"}, {".MM", "LMM", "L.R"}, {"...", "FL.", "..."}};
        for (int y = 0; y < layers.length; y++) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 3; x++) {
                    Block block = switch (layers[y][z].charAt(x)) {
                        case 'S' -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
                        case 'L' -> SWBlocks.LIGHT_ENGINEERING.get();
                        case 'R' -> SWBlocks.RS_ENGINEERING.get();
                        case 'P' -> SWBlocks.FLUID_PIPE.get();
                        case 'M' -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get();
                        case 'F' -> SWBlocks.STEEL_FENCE.get();
                        default -> null;
                    };
                    if (block != null) helper.setBlock(at(new BlockPos(x, y, z)), block);
                }
            }
        }
    }

    private static MixerBlockEntity form(GameTestHelper helper) {
        build(helper);
        if (!SWMultiblocks.MIXER.tryForm(helper.getLevel(), helper.absolutePos(at(MixerBlockEntity.MASTER)), front(helper))) {
            helper.fail("a planta do livro deveria formar o misturador com o martelo na chapa do meio");
        }
        MixerBlockEntity mixer = helper.getBlockEntity(at(MixerBlockEntity.MASTER), MixerBlockEntity.class);
        mixer.setStoredEnergy(MixerBlockEntity.CAPACITY);
        return mixer;
    }

    /** Energia oferecida a cada tique, para o misturador andar os oito tiques de uma vez. */
    private static void feed(GameTestHelper helper, MixerBlockEntity mixer) {
        helper.onEachTick(() -> mixer.energy().receivePower(Voltages.energy(1_000), Voltages.LOW));
    }

    private static long amount(MixerBlockEntity mixer, Fluid fluid) {
        long total = 0;
        for (MultiFluidTank.Entry entry : mixer.tank().fluids()) if (entry.variant().getFluid() == fluid) total += entry.amount();
        return total;
    }

    @GameTest(maxTicks = 20)
    public void mixerFormsAndComesBackApart(GameTestHelper helper) {
        form(helper);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.MIXER, helper.absolutePos(at(MixerBlockEntity.MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(new BlockPos(2, 1, 2))), false);
        helper.assertBlockPresent(SWBlocks.SHEETMETAL.get("sheetmetal_iron").get(), at(MixerBlockEntity.MASTER));
        helper.assertBlockPresent(SWBlocks.STEEL_FENCE.get(), at(new BlockPos(0, 2, 1)));
        helper.assertBlockPresent(SWBlocks.FLUID_PIPE.get(), at(new BlockPos(1, 0, 2)));
        helper.assertBlockPresent(SWBlocks.LIGHT_ENGINEERING.get(), at(new BlockPos(1, 2, 1)));
        helper.succeed();
    }

    /** 500 mB de água com duas areias, um cascalho e uma argila: 500 mB de concreto líquido, e as casas se esvaziam. */
    @GameTest(maxTicks = 200)
    public void waterSandGravelAndClayBecomeConcrete(GameTestHelper helper) {
        MixerBlockEntity mixer = form(helper);
        feed(helper, mixer);
        mixer.addFluid(Fluids.WATER, mb(500));
        mixer.inventory().setItem(0, new ItemStack(Items.SAND, 2));
        mixer.inventory().setItem(1, new ItemStack(Items.GRAVEL));
        mixer.inventory().setItem(2, new ItemStack(Items.CLAY_BALL));
        mixer.inventory().setItem(3, new ItemStack(Items.STICK));
        helper.runAfterDelay(5, () -> {
            boolean[] locked = mixer.lockedSlots();
            helper.assertTrue(locked[0] && locked[1] && locked[2], "as três casas da receita deveriam estar presas");
            try (Transaction transaction = Transaction.openOuter()) {
                helper.assertValueEqual(0L, mixer.items().extract(ItemVariant.of(Items.SAND), 1, transaction), "a casa presa não deveria soltar a areia");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertValueEqual(mb(500), amount(mixer, IC2Fluids.LIQUID_CONCRETE.fluid()), "concreto líquido no tanque");
            helper.assertValueEqual(0L, amount(mixer, Fluids.WATER), "a água deveria ter acabado");
            for (int slot = 0; slot < 3; slot++) helper.assertTrue(mixer.inventory().getItem(slot).isEmpty(), "a casa " + slot + " deveria se esvaziar");
            helper.assertValueEqual(1, mixer.inventory().getItem(3).getCount(), "o graveto não entra em receita nenhuma");
            helper.assertValueEqual(0, mixer.queueSize(), "a fila deveria ter acabado");
        });
    }

    /** 250 mB de água com pó de redstone: 250 mB de ácido de redstone. */
    @GameTest(maxTicks = 200)
    public void waterAndRedstoneBecomeAcid(GameTestHelper helper) {
        MixerBlockEntity mixer = form(helper);
        feed(helper, mixer);
        mixer.addFluid(Fluids.WATER, mb(250));
        mixer.inventory().setItem(5, new ItemStack(Items.REDSTONE, 3));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(mb(250), amount(mixer, IC2Fluids.REDSTONE_ACID.fluid()), "ácido de redstone no tanque");
            helper.assertValueEqual(2, mixer.inventory().getItem(5).getCount(), "só uma redstone gasta");
        });
    }

    /** Com sinal na engenharia de redstone nada anda. */
    @GameTest(maxTicks = 40)
    public void redstoneStopsTheMixer(GameTestHelper helper) {
        MixerBlockEntity mixer = form(helper);
        feed(helper, mixer);
        helper.setBlock(at(new BlockPos(2, 1, 3)), Blocks.REDSTONE_BLOCK);
        mixer.addFluid(Fluids.WATER, mb(250));
        mixer.inventory().setItem(0, new ItemStack(Items.REDSTONE));
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(0L, amount(mixer, IC2Fluids.REDSTONE_ACID.fluid()), "com sinal de redstone nada deveria se misturar");
            helper.assertValueEqual(mb(250), amount(mixer, Fluids.WATER), "a água deveria ficar");
            helper.succeed();
        });
    }

    /** Um cano na frente do cano da frente, descendo num barril. */
    private static BarrelBlockEntity outlet(GameTestHelper helper) {
        helper.setBlock(at(new BlockPos(1, -1, 3)), SWBlocks.WOODEN_BARREL.get());
        helper.setBlock(at(MixerBlockEntity.OUTPUT_TARGET), SWBlocks.FLUID_PIPE.get());
        return helper.getBlockEntity(at(new BlockPos(1, -1, 3)), BarrelBlockEntity.class);
    }

    /** Sem o botão, sai o fluido de baixo (o último que entrou fica em cima); o de cima, sozinho e sem receita, também sai depois — mas o barril já tem o outro. */
    @GameTest(maxTicks = 60)
    public void theBottomFluidLeavesFirst(GameTestHelper helper) {
        MixerBlockEntity mixer = form(helper);
        BarrelBlockEntity barrel = outlet(helper);
        mixer.addFluid(IC2Fluids.ETHANOL.fluid(), BUCKET);
        mixer.addFluid(Fluids.WATER, BUCKET);
        helper.succeedWhen(() -> {
            helper.assertTrue(barrel.fluid().getFluid() == IC2Fluids.ETHANOL.fluid(), "o etanol, embaixo, deveria sair primeiro: " + barrel.fluid());
            helper.assertValueEqual(BUCKET, barrel.amount(), "o balde de etanol inteiro no barril");
            helper.assertValueEqual(BUCKET, amount(mixer, Fluids.WATER), "a água deveria ficar no misturador");
        });
    }

    /** Com o botão de todos, a saída começa pelo de cima. */
    @GameTest(maxTicks = 60)
    public void outputAllStartsFromTheTop(GameTestHelper helper) {
        MixerBlockEntity mixer = form(helper);
        BarrelBlockEntity barrel = outlet(helper);
        mixer.setOutputAll(true);
        mixer.addFluid(IC2Fluids.ETHANOL.fluid(), BUCKET);
        mixer.addFluid(Fluids.WATER, BUCKET);
        helper.succeedWhen(() -> {
            helper.assertTrue(barrel.fluid().getFluid() == Fluids.WATER, "a água, em cima, deveria sair primeiro: " + barrel.fluid());
            helper.assertValueEqual(BUCKET, barrel.amount(), "o balde de água inteiro no barril");
            helper.assertValueEqual(BUCKET, amount(mixer, IC2Fluids.ETHANOL.fluid()), "o etanol deveria ficar no misturador");
        });
    }

    /** O cano da esquerda aceita fluido por fora, de qualquer tipo, em camadas; o do meio e o da frente não recebem nada. */
    @GameTest(maxTicks = 20)
    public void theLeftPipeFillsTheTank(GameTestHelper helper) {
        MixerBlockEntity mixer = form(helper);
        Storage<FluidVariant> inlet = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(MixerBlockEntity.FLUID_INPUT)),
                front(helper).getClockWise());
        helper.assertTrue(inlet != null, "o cano da esquerda deveria aceitar fluido por fora");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(BUCKET, inlet.insert(FluidVariant.of(Fluids.WATER), BUCKET, transaction), "um balde de água");
            helper.assertValueEqual(BUCKET, inlet.insert(FluidVariant.of(IC2Fluids.ETHANOL.fluid()), BUCKET, transaction), "um balde de etanol");
            transaction.commit();
        }
        List<MultiFluidTank.Entry> fluids = mixer.tank().fluids();
        helper.assertValueEqual(2, fluids.size(), "dois fluidos em camadas");
        helper.assertTrue(fluids.getLast().variant().getFluid() == Fluids.WATER, "a água, que entrou primeiro, deveria ficar embaixo");
        helper.assertTrue(FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 0, 1))), front(helper)) == null,
                "o cano do meio não deveria aceitar nada");
        Storage<FluidVariant> outlet = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(MixerBlockEntity.FLUID_OUTPUT)), front(helper));
        helper.assertTrue(outlet != null && !outlet.supportsInsertion(), "o cano da frente só deixa tirar");
        helper.succeed();
    }
}
