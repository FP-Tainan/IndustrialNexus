package net.industrialnexus.steelworks.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.BucketWheelBlockEntity;
import net.industrialnexus.steelworks.block.entity.ExcavatorBlockEntity;
import net.industrialnexus.steelworks.mineral.MineralVein;
import net.industrialnexus.steelworks.mineral.Minerals;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Fatia 7s do Steelworks: escavadeira e roda de caçambas. A arena {@code cinetica} (16×14×16) cabe a planta do livro
 * com as duas peças (3×7×8), o chão que a roda cava embaixo e a saída atrás do motor.
 */
public class ExcavatorGameTest {
    private static final String ARENA = "industrialnexus-test:cinetica";
    /** A casa (0, 0, 0) da planta {@code excavator_demo}: a casa local (x, y, z) da escavadeira fica em (x, y + 2, z + 2). */
    private static final BlockPos ORIGIN = new BlockPos(4, 3, 3);
    private static final Identifier BANDED_IRON = Steelworks.id("banded_iron");

    private static BlockPos at(BlockPos local) {
        return ORIGIN.offset(local.getX(), local.getY() + 2, local.getZ() + 2);
    }

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    /** Monta a planta do livro letra por letra e põe pedra no chão que a roda alcança (a pedra pede picareta e fica). */
    private static void build(GameTestHelper helper) {
        for (int x = 3; x <= 7; x++) {
            for (int z = 2; z <= 10; z++) helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
        }
        GuideStructures.Structure structure = GuideStructures.ALL.get("excavator_demo");
        for (int y = 0; y < structure.sizeY(); y++) {
            for (int z = 0; z < structure.sizeZ(); z++) {
                for (int x = 0; x < structure.sizeX(); x++) {
                    String state = structure.at(x, y, z);
                    if (state == null) continue;
                    try {
                        helper.setBlock(ORIGIN.offset(x, y, z), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState());
                    } catch (CommandSyntaxException error) {
                        helper.fail("estado de bloco que não se lê na planta da escavadeira: " + state);
                    }
                }
            }
        }
    }

    private static ExcavatorBlockEntity form(GameTestHelper helper) {
        build(helper);
        if (!SWMultiblocks.EXCAVATOR.tryForm(helper.getLevel(), helper.absolutePos(at(ExcavatorBlockEntity.MASTER)), front(helper))) {
            helper.fail("a planta do livro deveria formar a escavadeira com o martelo na engenharia pesada de trás");
        }
        return helper.getBlockEntity(at(ExcavatorBlockEntity.MASTER), ExcavatorBlockEntity.class);
    }

    /** Tira os veios que cobrem o centro da roda e, se {@code mineral} vier, põe um só ali. */
    private static @Nullable MineralVein vein(GameTestHelper helper, @Nullable Identifier mineral, int radius) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(at(ExcavatorBlockEntity.WHEEL_CENTER));
        Minerals minerals = Minerals.get(level);
        for (MineralVein vein : minerals.veins()) {
            long dx = vein.pos().x() - center.getX(), dz = vein.pos().z() - center.getZ();
            long reach = vein.radius() + 8L;
            if (dx * dx + dz * dz < reach * reach) minerals.removeVein(vein);
        }
        if (mineral == null) return null;
        MineralVein vein = new MineralVein(new ColumnPos(center.getX(), center.getZ()), mineral, radius);
        minerals.addVein(vein);
        return vein;
    }

    /**
     * O martelo na engenharia pesada de trás forma o motor e, junto, a roda de lado entre os braços; as três tomadas
     * recebem só pela face de fora. Formada pela escavadeira, a roda se desenha espelhada (o IE compara a frente dela
     * girada com a do motor). Quebrando o motor, a roda fica formada.
     */
    @GameTest(structure = ARENA, maxTicks = 5)
    public void excavatorFormsWithItsWheel(GameTestHelper helper) {
        ExcavatorBlockEntity excavator = form(helper);
        Direction front = front(helper);
        helper.assertTrue(helper.getBlockState(at(ExcavatorBlockEntity.WHEEL_CENTER)).is(SWBlocks.BUCKET_WHEEL.get()), "a roda forma junto");
        BucketWheelBlockEntity wheel = excavator.wheel();
        helper.assertTrue(wheel != null, "a escavadeira devia achar a roda");
        helper.assertValueEqual(wheel.facing(), front.getCounterClockWise(), "a roda fica de lado");
        helper.assertTrue(helper.getBlockState(at(new BlockPos(1, -2, 1))).is(SWBlocks.BUCKET_WHEEL.get()), "a ponta de baixo da roda");
        ServerLevel level = helper.getLevel();
        for (BlockPos plug : ExcavatorBlockEntity.ENERGY) {
            helper.assertTrue(CraftEnergyApi.NODE.find(level, helper.absolutePos(at(plug)), front.getCounterClockWise()) != null,
                    "energia pela face de fora de " + plug);
            helper.assertTrue(CraftEnergyApi.NODE.find(level, helper.absolutePos(at(plug)), front) == null, "energia por trás de " + plug);
        }
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(wheel.reverseRotation(), "formada pela escavadeira, a roda gira espelhada");
            level.destroyBlock(helper.absolutePos(at(new BlockPos(0, 0, 0))), false);
            helper.assertTrue(helper.getBlockState(at(new BlockPos(2, 0, 0))).is(SWBlocks.SCAFFOLDING.get("steel_scaffolding").get()),
                    "o motor desmonta");
            helper.assertTrue(helper.getBlockState(at(ExcavatorBlockEntity.WHEEL_CENTER)).is(SWBlocks.BUCKET_WHEEL.get()),
                    "a roda continua formada");
            helper.succeed();
        });
    }

    /** A roda formada antes, com o martelo do outro lado, fica na frente certa: o motor a gira sem espelhar. */
    @GameTest(structure = ARENA, maxTicks = 5)
    public void wheelFormedFromTheOtherSide(GameTestHelper helper) {
        build(helper);
        Direction front = front(helper);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(SWMultiblocks.BUCKET_WHEEL.tryForm(level, helper.absolutePos(at(ExcavatorBlockEntity.WHEEL_CENTER)), front.getClockWise()),
                "a roda forma sozinha no bloco de aço do centro");
        helper.assertTrue(SWMultiblocks.EXCAVATOR.tryForm(level, helper.absolutePos(at(ExcavatorBlockEntity.MASTER)), front),
                "o motor forma com a roda já pronta");
        ExcavatorBlockEntity excavator = helper.getBlockEntity(at(ExcavatorBlockEntity.MASTER), ExcavatorBlockEntity.class);
        BucketWheelBlockEntity wheel = excavator.wheel();
        helper.assertTrue(wheel != null, "a escavadeira devia achar a roda");
        helper.assertValueEqual(wheel.facing(), front.getClockWise(), "a roda fica como foi formada");
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(!wheel.reverseRotation(), "a roda do outro lado gira sem espelhar");
            helper.succeed();
        });
    }

    /**
     * Com energia e um veio de ferro bandado sob o centro da roda, cada caçamba que passa embaixo tira um minério (ou
     * rejeito) da mistura e gasta o veio; meia volta depois ela despeja no baú atrás do motor.
     */
    @GameTest(structure = ARENA, maxTicks = 320)
    public void excavatorDigsTheVein(GameTestHelper helper) {
        ExcavatorBlockEntity excavator = form(helper);
        MineralVein vein = vein(helper, BANDED_IRON, 12);
        SWRecipes.MineralMix mix = vein.mineral();
        helper.assertTrue(mix != null, "a mistura de ferro bandado");
        Set<Item> allowed = new HashSet<>();
        for (SWRecipes.MineralChance chance : mix.ores()) if (chance.item() != null) allowed.add(chance.item());
        for (SWRecipes.MineralChance chance : mix.spoils()) if (chance.item() != null) allowed.add(chance.item());
        helper.setBlock(at(ExcavatorBlockEntity.OUTPUT), Blocks.CHEST);
        helper.onEachTick(() -> excavator.setStoredEnergy(ExcavatorBlockEntity.CAPACITY));
        helper.succeedWhen(() -> {
            ChestBlockEntity chest = helper.getBlockEntity(at(ExcavatorBlockEntity.OUTPUT), ChestBlockEntity.class);
            ItemStack first = ItemStack.EMPTY;
            for (int slot = 0; slot < chest.getContainerSize() && first.isEmpty(); slot++) first = chest.getItem(slot);
            helper.assertTrue(!first.isEmpty(), "nada saiu da roda ainda");
            helper.assertTrue(allowed.contains(first.getItem()), "saiu o que não é da mistura: " + first);
            helper.assertTrue(vein.depletion() > 0, "o veio devia se gastar");
            helper.assertTrue(helper.getBlockState(at(new BlockPos(1, -3, 1))).is(Blocks.STONE), "a pedra embaixo fica");
        });
    }

    /**
     * Sem veio, a caçamba de baixo cava o que sai sem ferramenta, inteiro como com toque suave (a grama vem grama), e
     * deixa a pedra, que pede picareta.
     */
    @GameTest(structure = ARENA, maxTicks = 100)
    public void excavatorDigsWhatIsInTheWay(GameTestHelper helper) {
        ExcavatorBlockEntity excavator = form(helper);
        vein(helper, null, 0);
        BlockPos grass = at(new BlockPos(1, -3, 1));
        helper.setBlock(grass, Blocks.GRASS_BLOCK);
        helper.onEachTick(() -> excavator.setStoredEnergy(ExcavatorBlockEntity.CAPACITY));
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.AIR, grass);
            BucketWheelBlockEntity wheel = excavator.wheel();
            boolean carried = false;
            for (ItemStack bucket : wheel.buckets()) carried |= bucket.is(Items.GRASS_BLOCK);
            helper.assertTrue(carried, "a grama devia ir inteira numa caçamba");
            helper.assertTrue(helper.getBlockState(at(new BlockPos(1, -3, 2))).is(Blocks.STONE), "a pedra pede picareta e fica");
        });
    }

    /** Sem energia a roda não gira; com sinal na caixa de redstone de trás, nem com energia; tirando o sinal, volta. */
    @GameTest(structure = ARENA, maxTicks = 20)
    public void excavatorNeedsPowerAndObeysRedstone(GameTestHelper helper) {
        ExcavatorBlockEntity excavator = form(helper);
        BlockPos signal = at(new BlockPos(-1, 1, 5));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(!excavator.working(), "sem energia a escavadeira não liga");
            helper.assertValueEqual(excavator.wheel().rotation, 0.0F, "sem energia a roda não gira");
            excavator.setStoredEnergy(ExcavatorBlockEntity.CAPACITY);
            helper.setBlock(signal, Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!excavator.working(), "com sinal a escavadeira para");
            helper.assertValueEqual(excavator.storedEnergy(), ExcavatorBlockEntity.CAPACITY, "parada, não gasta");
            helper.setBlock(signal, Blocks.AIR);
        });
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(excavator.working(), "sem o sinal ela volta");
            helper.assertTrue(excavator.storedEnergy() < ExcavatorBlockEntity.CAPACITY, "trabalhando, gasta");
            helper.succeed();
        });
    }
}
