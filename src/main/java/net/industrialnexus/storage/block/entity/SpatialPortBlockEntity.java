package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.industrialnexus.storage.registry.ASComponents;
import net.industrialnexus.storage.spatial.SpatialDiskItem;
import net.industrialnexus.storage.spatial.SpatialStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Porta Espacial: troca o cubo de blocos à frente dela pelo que o Disco Espacial guarda. Na primeira vez o disco está
 * vazio e o cubo vai embora inteiro; na segunda, o que estava no disco volta (e o que houver no lugar vai para o
 * disco). Dispara com um pulso de redstone ou pelo botão da tela, com a rede ligada. O cubo tem o lado do disco,
 * começa no bloco à frente da porta, na altura dela, e fica centrado nela. Bloco inquebrável no cubo cancela a troca.
 * Criaturas e itens soltos ficam onde estão.
 */
public class SpatialPortBlockEntity extends MachineBlockEntity {
    public static final int STATUS_IDLE = 0, STATUS_DONE = 1, STATUS_BLOCKED = 2, STATUS_OFFLINE = 3, STATUS_NO_DISK = 4, STATUS_OUTPUT_FULL = 5;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS
            | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

    private final MachineInventory input;
    private final MachineInventory output;
    private boolean powered;
    private int status;

    public SpatialPortBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.SPATIAL_PORT.get(), pos, state, 0);
        this.input = addInventory("input", 1, DyeColor.BLUE, 51, 47, 1, stack -> stack.getItem() instanceof SpatialDiskItem, false).setSlotLimit(1);
        this.output = addInventory("output", 1, DyeColor.ORANGE, 112, 47, 1, stack -> false, true);
    }

    public MachineInventory inputSlot() {
        return this.input;
    }

    public MachineInventory outputSlot() {
        return this.output;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/spatialio.png", 176, 199);
        gui.text(13, 21, menu -> Component.translatable("gui.industrialnexus.spatial_port.status." + menu.extra(0)));
        gui.text(13, 73, menu -> menu.extra(1) > 0 ? Component.translatable("gui.industrialnexus.spatial_port.size", menu.extra(1), menu.extra(1), menu.extra(1))
                : Component.empty());
        gui.button(0, 62, 86, 52, 14, menu -> Component.translatable("gui.industrialnexus.spatial_port.swap"));
    }

    @Override
    protected int extraData(int index) {
        return switch (index) {
            case 0 -> this.status;
            case 1 -> this.input.getItem(0).getItem() instanceof SpatialDiskItem disk ? disk.size() : 0;
            default -> 0;
        };
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id != 0) return false;
        trigger();
        return true;
    }

    @Override
    public void serverTick() {
        if (this.level == null) return;
        boolean signal = this.level.hasNeighborSignal(this.worldPosition);
        if (signal && !this.powered) trigger();
        this.powered = signal;
    }

    /** Tenta a troca e anota o resultado para a tela. */
    public int trigger() {
        this.status = swap();
        setChanged();
        return this.status;
    }

    /** O canto de baixo do cubo, para um disco deste lado. */
    public BlockPos corner(int size) {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        Direction right = facing.getClockWise();
        BlockPos near = this.worldPosition.relative(facing).relative(right, -(size / 2));
        BlockPos far = near.relative(right, size - 1).relative(facing, size - 1);
        return new BlockPos(Math.min(near.getX(), far.getX()), this.worldPosition.getY(), Math.min(near.getZ(), far.getZ()));
    }

    private int swap() {
        if (!(this.level instanceof ServerLevel level)) return STATUS_IDLE;
        ItemStack stack = this.input.getItem(0);
        if (!(stack.getItem() instanceof SpatialDiskItem disk)) return STATUS_NO_DISK;
        if (!this.output.getItem(0).isEmpty()) return STATUS_OUTPUT_FULL;
        StorageNetwork network = StorageNetworks.find(level, this.worldPosition);
        if (network == null || !network.online()) return STATUS_OFFLINE;
        int size = disk.size();
        BlockPos corner = corner(size);
        if (corner.getY() + size - 1 > level.getMaxY()) return STATUS_BLOCKED;

        // 1. o que está no mundo agora
        List<SpatialStore.Cell> taken = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int index = 0; index < size * size * size; index++) {
            at(cursor, corner, size, index);
            if (!level.isLoaded(cursor)) return STATUS_BLOCKED;
            BlockState state = level.getBlockState(cursor);
            if (state.isAir()) continue;
            if (state.getDestroySpeed(level, cursor) < 0) return STATUS_BLOCKED;
            BlockEntity blockEntity = level.getBlockEntity(cursor);
            Optional<CompoundTag> data = blockEntity == null ? Optional.empty() : Optional.of(blockEntity.saveWithoutMetadata(level.registryAccess()));
            taken.add(new SpatialStore.Cell(index, state, data));
        }

        // 2. tira tudo sem derrubar nada (o que os blocos guardavam já está anotado)
        SpatialStore store = SpatialStore.of(level);
        long id = SpatialDiskItem.id(stack);
        if (id == 0) id = 1 + (level.getRandom().nextLong() & Long.MAX_VALUE);
        List<SpatialStore.Cell> stored = store.cells(id);
        for (SpatialStore.Cell cell : taken) {
            at(cursor, corner, size, cell.index());
            level.removeBlockEntity(cursor);
            level.setBlock(cursor, Blocks.AIR.defaultBlockState(), FLAGS);
        }

        // 3. põe o que o disco guardava
        for (SpatialStore.Cell cell : stored) {
            at(cursor, corner, size, cell.index());
            level.setBlock(cursor, cell.state(), FLAGS);
            if (cell.data().isPresent()) {
                BlockEntity placed = level.getBlockEntity(cursor);
                if (placed != null) {
                    placed.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), cell.data().get()));
                    placed.setChanged();
                }
            }
        }
        // os vizinhos ficam sabendo só no fim, com o cubo inteiro no lugar
        for (SpatialStore.Cell cell : stored) {
            at(cursor, corner, size, cell.index());
            level.updateNeighborsAt(cursor, cell.state().getBlock());
        }
        for (SpatialStore.Cell cell : taken) {
            at(cursor, corner, size, cell.index());
            level.updateNeighborsAt(cursor, Blocks.AIR);
        }
        StorageNetworks.changed(level);

        // 4. o disco passa a guardar o que saiu do mundo, e vai para a casa de saída
        store.put(id, size, taken);
        stack.set(ASComponents.SPATIAL_ID.get(), id);
        if (taken.isEmpty()) stack.remove(ASComponents.SPATIAL_BLOCKS.get());
        else stack.set(ASComponents.SPATIAL_BLOCKS.get(), taken.size());
        this.input.container().setItem(0, ItemStack.EMPTY);
        this.output.container().setItem(0, stack);
        return STATUS_DONE;
    }

    private static void at(BlockPos.MutableBlockPos cursor, BlockPos corner, int size, int index) {
        cursor.set(corner.getX() + index % size, corner.getY() + index / size % size, corner.getZ() + index / (size * size));
    }

    /** Canos põem o disco na entrada e tiram da saída. */
    @Override
    public @Nullable Storage<ItemVariant> itemStorage(@Nullable Direction side) {
        return super.itemStorage(side);
    }
}
