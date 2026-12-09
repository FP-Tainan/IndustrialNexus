package net.industrialnexus.machines.machine.agriculture;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.util.IMFakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Semeador ({@code CropSowerTile}): planta sementes e mudas dois blocos acima da máquina (a terra fica logo acima
 * dela). Os 9 slots correspondem às 9 zonas coloridas do topo do bloco; com a opção de arar, terra e grama viram
 * terra arada antes de plantar sementes. 400 FE por operação a 40 FE/t.
 */
public class CropSowerBlockEntity extends WorkingAreaMachineBlockEntity {
    public static final TagKey<Item> PLANTABLES = TagKey.create(Registries.ITEM, IndustrialMachines.id("sower_plantables"));
    public static final int BUTTON_HOE = 0;

    private final MachineInventory seeds;
    private boolean hoeGround = true;

    public CropSowerBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.CROP_SOWER.get(), pos, state, 400, 40, RangeType.UP, 11, 0, true);
        this.seeds = addInventory("seeds", 9, DyeColor.GREEN, 54, 25, 3, stack -> stack.is(PLANTABLES), false).setSlotLimit(16);
    }

    @Override
    protected AABB adjustArea(AABB area) {
        return area.move(0, 1, 0);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        List<BlockPos> positions = areaPositions();
        this.pointer++;
        if (this.pointer >= positions.size()) this.pointer = 0;
        BlockPos pos = positions.get(this.pointer);
        BlockPos soil = pos.below();
        if (!serverLevel.getBlockState(pos).isAir() || serverLevel.getBlockState(soil).isAir()) return 0.1F;

        ItemStack stack = stackFor(pos);
        if (stack.isEmpty()) return 0.1F;
        boolean tree = stack.is(ItemTags.SAPLINGS) || stack.is(Items.CHORUS_FLOWER);
        BlockState soilState = serverLevel.getBlockState(soil);
        if (this.hoeGround && !tree && (soilState.is(Blocks.DIRT) || soilState.is(Blocks.GRASS_BLOCK))) {
            serverLevel.setBlockAndUpdate(soil, Blocks.FARMLAND.defaultBlockState());
        }
        FakePlayer player = IMFakePlayer.get(serverLevel, pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false);
        InteractionResult result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        this.seeds.container().setChanged();
        return result.consumesAction() ? 1 : 0;
    }

    /** Slot da zona da posição: centro = slot 4, x para a coluna, z para a linha; sem alcance, o primeiro com item. */
    private ItemStack stackFor(BlockPos pos) {
        int radius = radius();
        if (radius == 0) {
            for (int slot = 0; slot < this.seeds.size(); slot++) {
                if (!this.seeds.getItem(slot).isEmpty()) return this.seeds.getItem(slot);
            }
            return ItemStack.EMPTY;
        }
        int column = Math.round(1.49F * (pos.getX() - this.worldPosition.getX()) / radius);
        int row = Math.round(1.49F * (pos.getZ() - this.worldPosition.getZ()) / radius);
        int slot = Math.clamp(4 + column + 3 * row, 0, this.seeds.size() - 1);
        return this.seeds.getItem(slot);
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.button(BUTTON_HOE, 118, 81, 52, 12, menu -> Component.translatable(
                menu.extra(0) != 0 ? "gui.industrialnexus.sower.hoe_on" : "gui.industrialnexus.sower.hoe_off"));
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id != BUTTON_HOE) return false;
        this.hoeGround = !this.hoeGround;
        setChanged();
        return true;
    }

    @Override
    protected int extraData(int index) {
        return index == 0 && this.hoeGround ? 1 : 0;
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putBoolean("Hoe", this.hoeGround);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.hoeGround = input.getBooleanOr("Hoe", true);
    }

    public MachineInventory seeds() {
        return this.seeds;
    }
}
