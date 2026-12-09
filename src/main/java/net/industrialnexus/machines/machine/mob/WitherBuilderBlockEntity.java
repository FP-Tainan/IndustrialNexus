package net.industrialnexus.machines.machine.mob;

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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Construtor de wither ({@code WitherBuilderTile}): monta o T de areia das almas dois blocos acima da máquina (ao longo
 * do eixo X) e põe as 3 cabeças de esqueleto wither, invocando o Wither. Cada bloco colocado é 1/7 da operação.
 * 20.000 FE a 500 FE/t.
 */
public class WitherBuilderBlockEntity extends WorkingAreaMachineBlockEntity {
    private static final float STEP = 1.0F / 7.0F;

    private final MachineInventory skulls;
    private final MachineInventory middle;
    private final MachineInventory bottom;

    public WitherBuilderBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.WITHER_BUILDER.get(), pos, state, 20_000, 500, RangeType.UP, 1, 1, false);
        this.skulls = addInventory("wither_skulls", 3, DyeColor.BLACK, 75, 25, 3, stack -> stack.is(Items.WITHER_SKELETON_SKULL), false).setSlotLimit(1);
        this.middle = addInventory("soul_sand_middle", 3, DyeColor.BROWN, 75, 43, 3, stack -> stack.is(Items.SOUL_SAND), false).setSlotLimit(1);
        this.bottom = addInventory("soul_sand_bottom", 1, DyeColor.BROWN, 93, 61, 1, stack -> stack.is(Items.SOUL_SAND), false).setSlotLimit(1);
    }

    /** O T: 3 de largura em X, de 2 a 4 blocos acima da máquina. */
    @Override
    public AABB workingArea() {
        return new AABB(this.worldPosition).inflate(1, 1, 0).move(0, 3, 0);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        float progress = 0;
        BlockPos base = this.worldPosition.above(2);
        if (serverLevel.getBlockState(base).isAir()) progress += placeSoulSand(serverLevel, base, 0, this.bottom);
        if (!serverLevel.getBlockState(base).is(Blocks.SOUL_SAND)) return progress;

        boolean arms = true;
        for (int i = 0; i < 3; i++) {
            BlockPos arm = base.offset(i - 1, 1, 0);
            if (serverLevel.getBlockState(arm).isAir()) progress += placeSoulSand(serverLevel, arm, i, this.middle);
            arms &= serverLevel.getBlockState(arm).is(Blocks.SOUL_SAND);
        }
        if (!arms) return progress;

        for (int i = 0; i < 3; i++) {
            BlockPos head = base.offset(i - 1, 2, 0);
            if (!serverLevel.getBlockState(head).isAir() || !serverLevel.getBlockState(head.below()).is(Blocks.SOUL_SAND)) continue;
            ItemStack skull = find(i, this.skulls, Items.WITHER_SKELETON_SKULL);
            if (skull.isEmpty()) continue;
            // a cabeça é posta pelo jogador falso: a última dispara a invocação do Wither
            FakePlayer player = IMFakePlayer.get(serverLevel, this.worldPosition);
            player.setItemInHand(InteractionHand.MAIN_HAND, skull);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(head.below()).add(0, 0.5, 0), Direction.UP, head.below(), false);
            boolean placed = skull.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            if (placed) progress += STEP;
        }
        if (progress > 0) setChanged();
        return progress;
    }

    private float placeSoulSand(ServerLevel level, BlockPos pos, int slot, MachineInventory preferred) {
        ItemStack sand = find(slot, preferred, Items.SOUL_SAND);
        if (sand.isEmpty()) return 0;
        level.setBlockAndUpdate(pos, Blocks.SOUL_SAND.defaultBlockState());
        sand.shrink(1);
        return STEP;
    }

    /** O item do slot certo ou, se faltar, de qualquer slot das três fileiras. */
    private ItemStack find(int slot, MachineInventory preferred, Item item) {
        if (preferred.getItem(slot).is(item)) return preferred.getItem(slot);
        for (MachineInventory inventory : List.of(this.skulls, this.middle, this.bottom)) {
            for (int index = 0; index < inventory.size(); index++) {
                if (inventory.getItem(index).is(item)) return inventory.getItem(index);
            }
        }
        return ItemStack.EMPTY;
    }

    public MachineInventory skulls() {
        return this.skulls;
    }

    public MachineInventory middle() {
        return this.middle;
    }

    public MachineInventory bottom() {
        return this.bottom;
    }
}
