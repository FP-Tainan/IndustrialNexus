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
import net.industrialnexus.steelworks.recipe.SWRecipes;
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

    /** O item numa caixa de uma casa, para encher e esvaziar como numa máquina. */
    private static net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext slot(ItemStack stack) {
        net.minecraft.world.SimpleContainer box = new net.minecraft.world.SimpleContainer(1);
        box.setItem(0, stack);
        return net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.ofSingleSlot(
                net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage.of(box, null).getSlot(0));
    }

    private static long amountOf(MixerBlockEntity mixer, FluidVariant variant) {
        long total = 0;
        for (MultiFluidTank.Entry entry : mixer.tank().fluids()) if (entry.variant().equals(variant)) total += entry.amount();
        return total;
    }

    /**
     * Fatia 8w: as receitas de poção saem das do suporte de poções, nos três frascos; a comum com pólvora vira de
     * arremesso e a de arremesso com bafo do dragão vira persistente; nada sai mundano nem espesso. 6.400 Flux, 1.000 tiques.
     */
    @GameTest(maxTicks = 5)
    public void potionRecipesComeFromTheBrewingStand(GameTestHelper helper) {
        int count = net.industrialnexus.steelworks.recipe.PotionRecipes.mixer().size();
        helper.assertTrue(count > 100, "receitas de poção do misturador: " + count);
        List<ItemStack> sugar = List.of(new ItemStack(Items.SUGAR));
        for (net.industrialnexus.steelworks.fluid.PotionFluid.BottleType bottle : net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.values()) {
            SWRecipes.Mixer recipe = SWRecipes.mixer(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.AWKWARD), bottle), mb(1000), sugar);
            helper.assertTrue(recipe != null && recipe.result().equals(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS), bottle)),
                    "estranha com açúcar, frasco " + bottle + ": " + recipe);
            helper.assertTrue(recipe.energy() == 6400 && recipe.time() == 1000 && recipe.fluidAmount() == 1000, "energia e tempo: " + recipe);
        }
        List<ItemStack> wart = List.of(new ItemStack(Items.NETHER_WART));
        SWRecipes.Mixer awkward = SWRecipes.mixer(FluidVariant.of(Fluids.WATER), mb(1000), wart);
        helper.assertTrue(awkward != null && awkward.result().equals(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.AWKWARD), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.REGULAR)), "água com fungo do Nether: " + awkward);
        helper.assertTrue(SWRecipes.mixer(FluidVariant.of(Fluids.WATER), mb(999), wart) == null, "com menos de 1.000 CL não mistura");
        SWRecipes.Mixer splash = SWRecipes.mixer(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.REGULAR), mb(1000), List.of(new ItemStack(Items.GUNPOWDER)));
        helper.assertTrue(splash != null && splash.result().equals(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.SPLASH)), "comum com pólvora: " + splash);
        SWRecipes.Mixer lingering = SWRecipes.mixer(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.SPLASH), mb(1000), List.of(new ItemStack(Items.DRAGON_BREATH)));
        helper.assertTrue(lingering != null && lingering.result().equals(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.LINGERING)), "de arremesso com bafo do dragão: " + lingering);
        helper.assertTrue(SWRecipes.mixer(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.SPLASH), mb(1000), List.of(new ItemStack(Items.GUNPOWDER))) == null,
                "a de arremesso não leva pólvora de novo");
        helper.assertTrue(SWRecipes.mixer(FluidVariant.of(Fluids.WATER), mb(1000), sugar) == null, "água com açúcar daria mundana, que fica de fora");
        for (SWRecipes.Mixer recipe : net.industrialnexus.steelworks.recipe.PotionRecipes.mixer()) {
            var made = net.industrialnexus.steelworks.fluid.PotionFluid.type(recipe.result());
            helper.assertTrue(!made.is(net.minecraft.world.item.alchemy.Potions.MUNDANE) && !made.is(net.minecraft.world.item.alchemy.Potions.THICK), "saída mundana ou espessa: " + recipe.id());
            helper.assertTrue(SWRecipes.mixer(recipe.id()) == recipe, "a receita se acha pelo nome: " + recipe.id());
        }
        helper.succeed();
    }

    /** A poção estranha com açúcar vira poção de rapidez, CL por CL, com o açúcar preso enquanto mistura. */
    @GameTest(maxTicks = 100)
    public void awkwardPotionAndSugarMixIntoSwiftness(GameTestHelper helper) {
        MixerBlockEntity mixer = form(helper);
        feed(helper, mixer);
        FluidVariant awkward = net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.AWKWARD), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.REGULAR);
        FluidVariant swiftness = net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.REGULAR);
        mixer.tank().fill(awkward, BUCKET);
        mixer.inventory().setItem(0, new ItemStack(Items.SUGAR, 2));
        helper.succeedWhen(() -> {
            long made = amountOf(mixer, swiftness);
            helper.assertTrue(made >= mb(20), "poção de rapidez no tanque: " + made * 1000 / BUCKET + " CL");
            helper.assertValueEqual(BUCKET, made + amountOf(mixer, awkward), "a estranha vira rapidez CL por CL");
            helper.assertTrue(mixer.lockedSlots()[0], "o açúcar fica preso enquanto mistura");
        });
    }

    /**
     * O balde de poção dá um balde de poção comum e vira balde vazio; o balde vazio num tanque de poção vira o balde
     * daquela poção (de qualquer frasco); a água é o balde de água. O roteador de fluidos lê a poção dos frascos.
     */
    @GameTest(maxTicks = 5)
    public void thePotionBucketCarriesOneBucket(GameTestHelper helper) {
        helper.assertTrue(net.industrialnexus.steelworks.item.PotionBucketItem.forPotion(net.minecraft.world.item.alchemy.Potions.WATER).is(Items.WATER_BUCKET), "o balde de água é o do jogo");
        var full = slot(net.industrialnexus.steelworks.item.PotionBucketItem.forPotion(net.minecraft.world.item.alchemy.Potions.SWIFTNESS));
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(BUCKET, full.find(net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM)
                    .extract(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.REGULAR), BUCKET, transaction), "o balde dá um balde de poção comum");
            transaction.commit();
        }
        helper.assertTrue(full.getItemVariant().isOf(Items.BUCKET), "sobra o balde vazio: " + full.getItemVariant());
        var empty = slot(new ItemStack(Items.BUCKET));
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(BUCKET, empty.find(net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM)
                    .insert(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.STRENGTH), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.SPLASH), BUCKET, transaction), "o balde vazio aceita um balde de poção");
            transaction.commit();
        }
        ItemStack filled = empty.getItemVariant().toStack();
        var contents = filled.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        helper.assertTrue(filled.is(net.industrialnexus.steelworks.registry.SWItems.POTION_BUCKET.get()) && contents != null
                && contents.is(net.minecraft.world.item.alchemy.Potions.STRENGTH), "o balde cheio: " + filled);
        ItemStack slowness = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.SPLASH_POTION, net.minecraft.world.item.alchemy.Potions.SLOWNESS);
        helper.assertTrue(net.industrialnexus.steelworks.fluid.PotionFluid.fromItem(slowness).orElseThrow().equals(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.SLOWNESS), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.SPLASH)), "o frasco de arremesso vira a poção de arremesso");
        ItemStack water = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, net.minecraft.world.item.alchemy.Potions.WATER);
        helper.assertTrue(net.industrialnexus.steelworks.fluid.PotionFluid.fromItem(water).orElseThrow().equals(FluidVariant.of(Fluids.WATER)), "o frasco de água é água");
        helper.assertTrue(net.industrialnexus.steelworks.fluid.PotionFluid.fromItem(new ItemStack(Items.STICK)).isEmpty(), "o graveto não tem poção");
        helper.succeed();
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
