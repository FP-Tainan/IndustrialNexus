package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.item.MobImprisonmentToolItem;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.mob.MobDetectorBlockEntity;
import net.industrialnexus.machines.machine.mob.MobDuplicatorBlockEntity;
import net.industrialnexus.machines.machine.mob.MobRelocatorBlockEntity;
import net.industrialnexus.machines.machine.mob.VillagerTradeExchangerBlockEntity;
import net.industrialnexus.machines.machine.mob.WitherBuilderBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Sessão 6: detector, duplicador, triturador, trocador de aldeão, construtor de wither e ferramenta de captura. */
public class MobGameTest {
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    /** Um porco atrás do detector dá sinal 1 na frente. */
    @GameTest(maxTicks = 60)
    public void detectorEmitsMobCount(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.MOB_DETECTOR.get());
        helper.setBlock(POS.south().below(), Blocks.STONE);
        MobDetectorBlockEntity detector = helper.getBlockEntity(POS, MobDetectorBlockEntity.class);
        detector.energy().setStored(detector.energy().capacity());
        helper.spawnWithNoFreeWill(EntityTypes.PIG, POS.south());
        helper.succeedWhen(() -> {
            if (detector.redstoneSignal() != 1) helper.fail("sinal deveria ser 1, é " + detector.redstoneSignal());
            int signal = helper.getBlockState(POS).getSignal(helper.getLevel(), helper.absolutePos(POS), Direction.SOUTH);
            if (signal != 1) helper.fail("a frente deveria receber 1, recebe " + signal);
        });
    }

    /** A ferramenta guarda o porco (ele some) e recria um igual. */
    @GameTest(maxTicks = 20)
    public void imprisonmentToolCapturesMob(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.STONE);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, POS);
        ItemStack tool = new ItemStack(IMItems.MOB_IMPRISONMENT_TOOL.get());
        if (!MobImprisonmentToolItem.capture(tool, pig)) helper.fail("deveria capturar o porco");
        if (pig.isAlive()) helper.fail("o porco deveria sair do mundo");
        if (!"minecraft:pig".equals(MobImprisonmentToolItem.entityId(tool))) helper.fail("id errado: " + MobImprisonmentToolItem.entityId(tool));
        if (!(MobImprisonmentToolItem.createEntity(tool, helper.getLevel(), true) instanceof Pig)) helper.fail("deveria recriar um porco");
        helper.succeed();
    }

    /** O triturador mata o porco: carne crua na saída e experiência virando essência. */
    @GameTest(maxTicks = 120)
    public void relocatorCrushesMobs(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.MOB_RELOCATOR.get());
        helper.setBlock(POS.south().below(), Blocks.STONE);
        MobRelocatorBlockEntity crusher = helper.getBlockEntity(POS, MobRelocatorBlockEntity.class);
        crusher.energy().setStored(crusher.energy().capacity());
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, POS.south());
        helper.succeedWhen(() -> {
            if (pig.isAlive()) helper.fail("o porco ainda está vivo");
            if (crusher.output().isEmpty()) helper.fail("sem drops na saída");
            if (crusher.essence().amountMb() <= 0) helper.fail("sem essência");
        });
    }

    /** Com essência e um porco na ferramenta, aparecem porcos novos em volta. */
    @GameTest(maxTicks = 200)
    public void duplicatorSpawnsCopies(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.MOB_DUPLICATOR.get());
        MobDuplicatorBlockEntity duplicator = helper.getBlockEntity(POS, MobDuplicatorBlockEntity.class);
        duplicator.energy().setStored(duplicator.energy().capacity());
        duplicator.addons().setItem(0, new ItemStack(IMItems.RANGE_ADDONS.get(0).get()));
        duplicator.essence().fill(IMFluids.fluid(IMFluids.Kind.ESSENCE), 2_000 * MachineTank.MB);
        ItemStack tool = new ItemStack(IMItems.MOB_IMPRISONMENT_TOOL.get());
        MobImprisonmentToolItem.capture(tool, helper.spawnWithNoFreeWill(EntityTypes.PIG, POS.east(3)));
        duplicator.tool().container().setItem(0, tool);
        AABB around = new AABB(helper.absolutePos(POS)).inflate(4);
        helper.succeedWhen(() -> {
            if (helper.getLevel().getEntitiesOfClass(Pig.class, around).isEmpty()) helper.fail("ainda sem cópias");
            if (duplicator.essence().amountMb() >= 2_000) helper.fail("deveria gastar essência");
        });
    }

    /** Sem cabeças, o construtor monta só o T de areia das almas. */
    @GameTest(maxTicks = 120)
    public void witherBuilderPlacesSoulSand(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.WITHER_BUILDER.get());
        WitherBuilderBlockEntity builder = helper.getBlockEntity(POS, WitherBuilderBlockEntity.class);
        builder.energy().setStored(builder.energy().capacity());
        builder.bottom().container().setItem(0, new ItemStack(Items.SOUL_SAND));
        for (int slot = 0; slot < 3; slot++) builder.middle().container().setItem(slot, new ItemStack(Items.SOUL_SAND));
        BlockPos base = POS.above(2);
        helper.succeedWhen(() -> {
            if (!helper.getBlockState(base).is(Blocks.SOUL_SAND)) helper.fail("sem a base do T");
            for (int i = -1; i <= 1; i++) {
                if (!helper.getBlockState(base.offset(i, 1, 0)).is(Blocks.SOUL_SAND)) helper.fail("falta o braço " + i);
            }
        });
    }

    /** Aldeão com a troca 1 esmeralda → 6 pães: a máquina faz a troca. */
    @GameTest(maxTicks = 500)
    public void tradeExchangerTrades(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.VILLAGER_TRADE_EXCHANGER.get());
        helper.setBlock(POS.south(2).below(), Blocks.STONE);
        VillagerTradeExchangerBlockEntity exchanger = helper.getBlockEntity(POS, VillagerTradeExchangerBlockEntity.class);
        exchanger.energy().setStored(exchanger.energy().capacity());
        exchanger.addons().setItem(0, new ItemStack(IMItems.SPEED_UPGRADE_2.get()));
        Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, POS.south(2));
        villager.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.BREAD, 6), 16, 1, 0.05F));
        ItemStack tool = new ItemStack(IMItems.MOB_IMPRISONMENT_TOOL.get());
        if (!MobImprisonmentToolItem.capture(tool, villager)) helper.fail("deveria capturar o aldeão");
        exchanger.villager().container().setItem(0, tool);
        exchanger.input().container().setItem(0, new ItemStack(Items.EMERALD, 4));
        helper.succeedWhen(() -> {
            if (!exchanger.output().getItem(0).is(Items.BREAD)) helper.fail("ainda sem pão");
            if (exchanger.input().getItem(0).getCount() >= 4) helper.fail("deveria gastar esmeralda");
        });
    }
}
