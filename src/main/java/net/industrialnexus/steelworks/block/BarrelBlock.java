package net.industrialnexus.steelworks.block;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.block.entity.BarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Barril de madeira e de metal ({@code WoodenBarrelBlockEntity}/{@code MetalBarrelBlockEntity} do IE): 12 baldes de um
 * fluido só; em cima e embaixo, entrada, saída ou nada (de fábrica, entra por cima e sai por baixo), e o martelo troca.
 * Pelos lados não passa fluido. O de madeira não aceita gás nem fluido quente; o de metal aceita tudo e para de
 * despejar com sinal de redstone. Quebrado, o fluido vai junto no item.
 */
public class BarrelBlock extends Block implements EntityBlock {
    public static final EnumProperty<SideConfig> UP = CapacitorBlock.SIDES.get(Direction.UP);
    public static final EnumProperty<SideConfig> DOWN = CapacitorBlock.SIDES.get(Direction.DOWN);
    private final boolean metal;

    public BarrelBlock(boolean metal, Properties properties) {
        super(properties);
        this.metal = metal;
        registerDefaultState(this.stateDefinition.any().setValue(UP, SideConfig.INPUT).setValue(DOWN, SideConfig.OUTPUT));
    }

    public boolean metal() {
        return this.metal;
    }

    public static SideConfig config(BlockState state, Direction side) {
        if (side == Direction.UP) return state.getValue(UP);
        if (side == Direction.DOWN) return state.getValue(DOWN);
        return SideConfig.NONE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(UP, DOWN);
    }

    /** O martelo troca a configuração de cima ou de baixo; agachado, a do lado oposto ao clicado ({@code toggleSide}). */
    public static void registerHammer() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator() || !player.getItemInHand(hand).is(CEItems.HAMMER.get())) return InteractionResult.PASS;
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (!(state.getBlock() instanceof BarrelBlock)) return InteractionResult.PASS;
            Direction side = player.isShiftKeyDown() ? hit.getDirection().getOpposite() : hit.getDirection();
            if (side.getAxis() != Direction.Axis.Y) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                EnumProperty<SideConfig> property = side == Direction.UP ? UP : DOWN;
                SideConfig next = state.getValue(property).next();
                level.setBlock(hit.getBlockPos(), state.setValue(property, next), UPDATE_ALL);
                player.sendOverlayMessage(Component.translatable("chat.industrialnexus.barrel." + next.getSerializedName()));
            }
            return InteractionResult.SUCCESS;
        });
    }

    /** Baldes e outros recipientes enchem e esvaziam o barril por qualquer lado ({@code interact}). */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return interact(barrel, player, hand, stack);
    }

    /**
     * {@code WoodenBarrelBlockEntity.interact}: o balde (ou outro recipiente) enche ou esvazia o barril; o de madeira recusa
     * gás e o que passa da temperatura de ignição. Também serve ao carrinho com barril.
     */
    public static InteractionResult interact(BarrelBlockEntity barrel, Player player, InteractionHand hand, ItemStack stack) {
        Storage<FluidVariant> held = FluidStorage.ITEM.find(stack, ContainerItemContext.forPlayerInteraction(player, hand));
        if (held == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!(barrel.getBlockState().getBlock() instanceof BarrelBlock block && block.metal)) {
            for (StorageView<FluidVariant> view : held.nonEmptyViews()) {
                String problem = BarrelBlockEntity.woodenProblem(view.getResource());
                if (problem != null) {
                    player.sendOverlayMessage(Component.translatable("chat.industrialnexus.barrel." + problem));
                    return InteractionResult.FAIL;
                }
            }
        }
        if (FluidStorageUtil.interactWithFluidStorage(barrel.storage(null), player, hand)) return InteractionResult.SUCCESS;
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel ? barrel.comparator() : 0;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BarrelBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof BarrelBlockEntity barrel) barrel.serverTick();
        };
    }
}
