package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.network.NetworkBlock;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Planos: o de colocação põe no mundo, à frente, o primeiro bloco das amostras que a rede tiver; o de quebra quebra
 * o bloco à frente e guarda na rede o que ele solta (se o filtro deixar e couber tudo). Um bloco a cada
 * {@link #PLANE_INTERVAL} tiques.
 */
public class PlaneBlockEntity extends BusBlockEntity {
    public static final int PLANE_INTERVAL = 20;

    /** O plano de quebra colhe como uma picareta de diamante. */
    private static final ItemStack TOOL = new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);

    private final boolean placing;

    public PlaneBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, boolean placing) {
        super(type, pos, state, placing ? DyeColor.LIME : DyeColor.BROWN,
                placing ? "gui.industrialnexus.placement_plane.filter" : "gui.industrialnexus.breaking_plane.filter", true);
        this.placing = placing;
    }

    /** Redstone, capacidade e difuso nos dois; o inversor só no de quebra (que tem "quebrar só estes"). */
    @Override
    public boolean acceptsAddon(net.industrialnexus.machines.item.AddonItem.Type type) {
        return type == net.industrialnexus.machines.item.AddonItem.Type.REDSTONE_CONTROL || type == net.industrialnexus.machines.item.AddonItem.Type.FILTER_CAPACITY || type == net.industrialnexus.machines.item.AddonItem.Type.FUZZY_MATCH
                || (!this.placing && type == net.industrialnexus.machines.item.AddonItem.Type.FILTER_INVERTER);
    }

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel serverLevel) || (serverLevel.getGameTime() + this.worldPosition.asLong()) % PLANE_INTERVAL != 0) return;
        StorageNetwork network = StorageNetworks.find(serverLevel, this.worldPosition);
        if (network == null || !network.online() || !redstoneAllows()) return;
        BlockPos front = this.worldPosition.relative(getBlockState().getValue(BusBlock.FACING));
        if (!serverLevel.isLoaded(front)) return;
        if (this.placing) place(serverLevel, network, front);
        else breakBlock(serverLevel, network, front);
    }

    private void place(ServerLevel level, StorageNetwork network, BlockPos front) {
        if (!level.getBlockState(front).canBeReplaced() || !level.getFluidState(front).isEmpty()) return;
        for (ItemVariant sample : filters()) {
            if (!(sample.getItem() instanceof BlockItem blockItem)) continue;
            BlockState placed = blockItem.getBlock().defaultBlockState();
            if (!placed.canSurvive(level, front) || network.extract(sample, 1, true) != 1) continue;
            network.extract(sample, 1, false);
            level.setBlock(front, placed, Block.UPDATE_ALL);
            return;
        }
    }

    private void breakBlock(ServerLevel level, StorageNetwork network, BlockPos front) {
        BlockState state = level.getBlockState(front);
        // nada de ar, líquido, bloco inquebrável, ou peça da própria rede
        if (state.isAir() || !state.getFluidState().isEmpty() || state.getDestroySpeed(level, front) < 0
                || state.getBlock() instanceof NetworkBlock) return;
        if (!passes(ItemVariant.of(state.getBlock().asItem()))) return;
        List<ItemStack> drops = Block.getDrops(state, level, front, level.getBlockEntity(front), null, TOOL);
        for (ItemStack drop : drops) {
            if (network.insert(ItemVariant.of(drop), drop.getCount(), true) < drop.getCount()) return;
        }
        level.destroyBlock(front, false);
        for (ItemStack drop : drops) {
            long stored = network.insert(ItemVariant.of(drop), drop.getCount(), false);
            if (stored < drop.getCount()) Block.popResource(level, front, drop.copyWithCount((int) (drop.getCount() - stored)));
        }
    }

    @Override
    protected void step(StorageNetwork network, Storage<ItemVariant> target) {
    }
}
