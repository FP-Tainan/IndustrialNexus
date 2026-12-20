package net.industrialnexus.storage.block;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.storage.block.entity.DiskChestBlockEntity;
import net.industrialnexus.storage.disk.DiskItem;
import net.industrialnexus.storage.menu.DiskChestMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Baú de Disco: guarda um Disco de Armazenamento e abre o conteúdo dele numa tela de terminal, sem rede nem energia.
 * Clicar com um disco na mão põe o disco; agachado e de mão vazia, tira.
 */
public class DiskChestBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    public DiskChestBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DiskChestBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DiskItem) || !(level.getBlockEntity(pos) instanceof DiskChestBlockEntity chest) || !chest.disk().isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) chest.setDisk(stack.split(1));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer) || !(level.getBlockEntity(pos) instanceof DiskChestBlockEntity chest)) {
            return InteractionResult.SUCCESS;
        }
        if (chest.disk().isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.industrialnexus.disk_chest.empty"));
        } else if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, chest.disk());
            chest.setDisk(ItemStack.EMPTY);
        } else {
            open(serverPlayer, chest);
        }
        return InteractionResult.SUCCESS;
    }

    /** Abre a tela de terminal em cima do disco do baú. */
    public void open(ServerPlayer player, DiskChestBlockEntity chest) {
        player.openMenu(new ExtendedMenuProvider<BlockPos>() {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer opener) {
                return chest.getBlockPos();
            }

            @Override
            public Component getDisplayName() {
                return getName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                return new DiskChestMenu(containerId, inventory, chest);
            }
        });
    }
}
