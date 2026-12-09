package net.industrialnexus.machines.machine.world;

import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.util.IMFakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Quebrador de blocos ({@code BlockDestroyerTile}): quebra o bloco logo atrás da máquina e guarda os drops, só se
 * todos couberem na saída. Respeita proteção de terreno e não quebra blocos inquebráveis. 100 FE a 20 FE/t.
 */
public class BlockDestroyerBlockEntity extends WorkingAreaMachineBlockEntity {
    private final MachineInventory output;

    public BlockDestroyerBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.BLOCK_DESTROYER.get(), pos, state, 100, 20, RangeType.FRONT, 0, 0, false);
        this.output = addInventory("output", 18, DyeColor.ORANGE, 54, 25, 6, stack -> false, true);
    }

    @Override
    public boolean acceptsAddon(AddonItem.Type type) {
        return type == AddonItem.Type.FORTUNE || super.acceptsAddon(type);
    }

    /** Picareta de diamante com a fortuna do addon (vazia sem ele). */
    private ItemStack tool(ServerLevel level) {
        int fortune = addonTier(AddonItem.Type.FORTUNE);
        if (fortune <= 0) return ItemStack.EMPTY;
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        pickaxe.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), fortune);
        return pickaxe;
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        for (BlockPos pos : areaPositions()) {
            BlockState state = serverLevel.getBlockState(pos);
            if (state.isAir() || !IMFakePlayer.canBreak(serverLevel, pos)) continue;
            List<ItemStack> drops = IMFakePlayer.drops(serverLevel, pos, state, tool(serverLevel));
            boolean fits = true;
            for (ItemStack drop : drops) fits &= this.output.fits(drop);
            if (!fits) continue;
            for (ItemStack drop : drops) this.output.insert(drop, false);
            serverLevel.destroyBlock(pos, false);
            return 1;
        }
        return 0;
    }

    public MachineInventory output() {
        return this.output;
    }
}
