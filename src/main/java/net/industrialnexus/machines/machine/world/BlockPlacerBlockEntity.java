package net.industrialnexus.machines.machine.world;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.util.IMFakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Colocador de blocos ({@code BlockPlacerTile}): usa o primeiro item do inventário no espaço vazio logo atrás da
 * máquina, como um jogador clicando ali. 100 FE a 20 FE/t.
 */
public class BlockPlacerBlockEntity extends WorkingAreaMachineBlockEntity {
    private final MachineInventory input;

    public BlockPlacerBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.BLOCK_PLACER.get(), pos, state, 100, 20, RangeType.FRONT, 0, 0, false);
        this.input = addInventory("input", 18, DyeColor.BLUE, 54, 25, 6, stack -> true, true);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        for (BlockPos pos : areaPositions()) {
            if (!serverLevel.getBlockState(pos).isAir()) continue;
            ItemStack stack = ItemStack.EMPTY;
            for (int slot = 0; slot < this.input.size() && stack.isEmpty(); slot++) stack = this.input.getItem(slot);
            if (stack.isEmpty()) return 0;
            FakePlayer player = IMFakePlayer.get(serverLevel, this.worldPosition);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            boolean placed = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            this.input.container().setChanged();
            return placed ? 1 : 0;
        }
        return 0;
    }

    public MachineInventory input() {
        return this.input;
    }
}
