package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.block.entity.FluidPipeBlockEntity;
import net.industrialnexus.steelworks.block.entity.FluidPlacerBlockEntity;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.jetbrains.annotations.Nullable;

/**
 * Saída de fluido ({@code FluidPlacerBlockEntity} do IE): recebe fluido pelas faces de entrada (de fábrica, a de cima) e
 * o põe no mundo pelas de saída, enchendo o espaço em volta de baixo para cima. O martelo troca cada face (agachado, a
 * oposta); a chave de fenda inverte o controle de redstone (de fábrica, o sinal desliga).
 */
public class FluidPlacerBlock extends Block implements EntityBlock {
    public FluidPlacerBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any();
        for (Direction side : Direction.values()) state = state.setValue(CapacitorBlock.SIDES.get(side), side == Direction.UP ? SideConfig.INPUT : SideConfig.OUTPUT);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        CapacitorBlock.SIDES.values().forEach(builder::add);
    }

    public static SideConfig config(BlockState state, Direction side) {
        return state.getValue(CapacitorBlock.SIDES.get(side));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPlacerBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof FluidPlacerBlockEntity placer) placer.serverTick();
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState out = state;
        for (Direction side : Direction.values()) out = out.setValue(CapacitorBlock.SIDES.get(rotation.rotate(side)), config(state, side));
        return out;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState out = state;
        for (Direction side : Direction.values()) out = out.setValue(CapacitorBlock.SIDES.get(mirror.mirror(side)), config(state, side));
        return out;
    }

    /** O martelo troca a face (agachado, a oposta) e recomeça a busca; a chave de fenda inverte o controle de redstone. */
    public static void registerTools() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            ItemStack held = player.getItemInHand(hand);
            boolean hammer = held.is(CEItems.HAMMER.get()), screwdriver = held.is(SWItems.SCREWDRIVER.get());
            if (!hammer && !screwdriver) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof FluidPlacerBlock) || !(level.getBlockEntity(pos) instanceof FluidPlacerBlockEntity placer)) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (screwdriver) {
                boolean inverted = placer.toggleRedstone();
                player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.rs_control." + (inverted ? "inverted_on" : "inverted_off")));
                return InteractionResult.SUCCESS;
            }
            Direction side = player.isShiftKeyDown() ? hit.getDirection().getOpposite() : hit.getDirection();
            SideConfig next = config(state, side).next();
            level.setBlock(pos, state.setValue(CapacitorBlock.SIDES.get(side), next), UPDATE_ALL);
            FluidPipeBlockEntity.forgetNetworks(level);
            placer.prepareAreaCheck();
            player.sendOverlayMessage(Component.translatable("chat.industrialnexus.barrel." + next.getSerializedName()));
            return InteractionResult.SUCCESS;
        });
    }
}
