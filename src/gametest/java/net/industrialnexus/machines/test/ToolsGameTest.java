package net.industrialnexus.machines.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.machines.item.MeatFeederItem;
import net.industrialnexus.machines.item.TransferAddonItem;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.world.BlockDestroyerBlockEntity;
import net.industrialnexus.machines.registry.IMBlocks;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** Sessão 13a: alimentador de carne, addons de transferência e de fortuna. */
public class ToolsGameTest {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** O alimentador com carne mata a fome de quem está com ele. */
    @GameTest(maxTicks = 40)
    public void meatFeederFeedsPlayer(GameTestHelper helper) {
        ItemStack feeder = new ItemStack(IMItems.MEAT_FEEDER.get());
        ItemFluidStorage.set(feeder, FluidVariant.of(IMFluids.fluid(IMFluids.Kind.MEAT)), 2_000 * MachineTank.MB);
        net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getFoodData().eat(-8, 0.0F);
        if (!MeatFeederItem.feed(player, feeder)) helper.fail("deveria alimentar o jogador");
        if (ItemFluidStorage.amount(feeder) != 2_000 * MachineTank.MB - MeatFeederItem.PER_MEAL) helper.fail("deveria gastar 400 CL");
        helper.succeed();
    }

    /** Addon de transferência empurrando: a saída do quebrador vai para o baú do lado. */
    @GameTest(maxTicks = 80)
    public void transferAddonPushesItems(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.BLOCK_DESTROYER.get());
        helper.setBlock(POS.east(), Blocks.CHEST);
        BlockDestroyerBlockEntity destroyer = helper.getBlockEntity(POS, BlockDestroyerBlockEntity.class);
        destroyer.output().container().setItem(0, new ItemStack(Items.COBBLESTONE, 16));
        ItemStack addon = new ItemStack(IMItems.ITEMSTACK_TRANSFER_ADDON_PUSH.get());
        TransferAddonItem.setSide(addon, Direction.EAST);
        if (!destroyer.canInstallAddon(addon)) helper.fail("a máquina deveria aceitar o addon de transferência");
        destroyer.addons().setItem(0, addon);
        helper.succeedWhen(() -> {
            if (helper.getBlockEntity(POS.east(), ChestBlockEntity.class).getItem(0).isEmpty()) helper.fail("o baú ainda vazio");
        });
    }

    /** O quebrador com fortuna tira de algum minério mais do que os 5 no máximo do minério comum. */
    @GameTest(maxTicks = 200)
    public void fortuneAddonIncreasesDrops(GameTestHelper helper) {
        helper.setBlock(POS, IMBlocks.BLOCK_DESTROYER.get());
        helper.setBlock(POS.south(), Blocks.REDSTONE_ORE);
        BlockDestroyerBlockEntity destroyer = helper.getBlockEntity(POS, BlockDestroyerBlockEntity.class);
        ItemStack fortune = new ItemStack(IMItems.FORTUNE_ADDON.get());
        fortune.enchant(helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FORTUNE), 3);
        if (!(fortune.getItem() instanceof AddonItem addon) || addon.type() != AddonItem.Type.FORTUNE) helper.fail("o item deveria ser o addon de fortuna");
        destroyer.addons().setItem(0, fortune);
        int[] last = {0};
        helper.succeedWhen(() -> {
            destroyer.energy().setStored(destroyer.energy().capacity());
            int redstone = 0;
            for (int slot = 0; slot < destroyer.output().size(); slot++) {
                ItemStack stack = destroyer.output().getItem(slot);
                if (stack.is(Items.REDSTONE)) redstone += stack.getCount();
            }
            int drop = redstone - last[0];
            last[0] = redstone;
            // um minério quebrado sem fortuna dá no máximo 5 de redstone
            if (helper.getBlockState(POS.south()).isAir()) helper.setBlock(POS.south(), Blocks.REDSTONE_ORE);
            if (drop <= 5) helper.fail("nenhum minério passou dos 5 de redstone, a fortuna não entrou");
        });
    }
}
