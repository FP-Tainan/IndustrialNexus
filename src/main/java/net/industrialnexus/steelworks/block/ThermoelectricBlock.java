package net.industrialnexus.steelworks.block;

import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.entity.ThermoelectricBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jetbrains.annotations.Nullable;

/** Gerador termoelétrico: um bloco só, sem frente; o calor é o dos vizinhos. */
public class ThermoelectricBlock extends Block implements EntityBlock {
    public ThermoelectricBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (oldState.is(this)) return;
        CraftEnergyApi.markChanged(level, pos);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ThermoelectricBlockEntity generator) generator.recalculate();
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        CraftEnergyApi.markChanged(level, pos);
    }

    /** {@code onNeighborBlockChange}. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ThermoelectricBlockEntity generator) generator.recalculate();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ThermoelectricBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != SWBlockEntities.THERMOELECTRIC.get()) return null;
        return (l, p, s, be) -> ((ThermoelectricBlockEntity) be).serverTick();
    }
}
