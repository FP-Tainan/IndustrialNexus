package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.menu.ImprovedBlastFurnaceMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Alto-forno aprimorado ({@code AdvBlastFurnaceLogic}): o mesmo trabalho do bruto, mais rápido com um pré-aquecedor
 * aceso de cada lado, e com canos. Entra por cima do funil; o aço sai por trás, a escória pela frente, e a cada 8
 * batidas os dois são empurrados para o que estiver encostado nessas saídas.
 */
public class ImprovedBlastFurnaceBlockEntity extends CrudeBlastFurnaceBlockEntity {
    /** Casas dos pré-aquecedores, coladas no meio de cada lado da camada de baixo (esquerda e direita). */
    public static final BlockPos[] HEATERS = {new BlockPos(-1, 0, 1), new BlockPos(3, 0, 1)};
    /** Casa do funil: entrada por cima. */
    public static final BlockPos INPUT = new BlockPos(1, 3, 1);
    /** Saída do aço, atrás, e a casa para onde ele é empurrado. */
    public static final BlockPos STEEL_EXIT = new BlockPos(1, 0, 0);
    private static final BlockPos STEEL_TARGET = new BlockPos(1, 0, -1);
    /** Saída da escória, na frente, e a casa para onde ela é empurrada. */
    public static final BlockPos SLAG_EXIT = new BlockPos(1, 0, 2);
    private static final BlockPos SLAG_TARGET = new BlockPos(1, 0, 3);

    public static final int DATA_LEFT_HEATER = StoneFurnaceBlockEntity.DATA_COUNT;
    public static final int DATA_RIGHT_HEATER = DATA_LEFT_HEATER + 1;
    public static final int DATA_COUNT = DATA_RIGHT_HEATER + 1;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_LEFT_HEATER -> heaterActive(0) ? 1 : 0;
                case DATA_RIGHT_HEATER -> heaterActive(1) ? 1 : 0;
                default -> ImprovedBlastFurnaceBlockEntity.super.data().get(index);
            };
        }

        @Override
        public void set(int index, int value) {
            if (index < StoneFurnaceBlockEntity.DATA_COUNT) ImprovedBlastFurnaceBlockEntity.super.data().set(index, value);
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };
    private @Nullable Storage<ItemVariant> inputStorage;
    private @Nullable Storage<ItemVariant> steelStorage;
    private @Nullable Storage<ItemVariant> slagStorage;

    public ImprovedBlastFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.IMPROVED_BLAST_FURNACE.get(), pos, state);
    }

    @Override
    public ContainerData data() {
        return this.data;
    }

    private Direction facing() {
        return getBlockState().getValue(StoneMultiblockBlock.FACING);
    }

    public BlockPos world(BlockPos local) {
        return block().structure().toWorld(this.worldPosition, facing(), local);
    }

    public @Nullable PreheaterBlockEntity heater(int index) {
        if (this.level == null) return null;
        return this.level.getBlockEntity(world(HEATERS[index])) instanceof PreheaterBlockEntity heater ? heater : null;
    }

    private boolean heaterActive(int index) {
        PreheaterBlockEntity heater = heater(index);
        return heater != null && heater.isActive();
    }

    @Override
    protected int processSpeed() {
        int speed = 1;
        for (int i = 0; i < HEATERS.length; i++) {
            PreheaterBlockEntity heater = heater(i);
            if (heater != null) speed += heater.doSpeedup();
        }
        return speed;
    }

    @Override
    protected void turnOff() {
        for (int i = 0; i < HEATERS.length; i++) {
            PreheaterBlockEntity heater = heater(i);
            if (heater != null) heater.turnOff();
        }
    }

    @Override
    public void serverTick() {
        super.serverTick();
        if (this.level != null && this.level.getGameTime() % 8 == 0) {
            push(OUTPUT_SLOT, STEEL_TARGET, facing());
            push(SLAG_SLOT, SLAG_TARGET, facing().getOpposite());
        }
    }

    /** Empurra o slot para o inventário na casa {@code local}, entrando pela face {@code side} dele. */
    private void push(int slot, BlockPos local, Direction side) {
        ItemStack stack = this.inventory.getItem(slot);
        if (stack.isEmpty() || this.level == null) return;
        Storage<ItemVariant> target = ItemStorage.SIDED.find(this.level, world(local), side);
        if (target == null) return;
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = target.insert(ItemVariant.of(stack), stack.getCount(), transaction);
            if (moved > 0) {
                transaction.commit();
                this.inventory.removeItem(slot, (int) moved);
            }
        }
    }

    /** Fumaça saindo do funil enquanto trabalha. */
    @Override
    public void clientTick() {
        if (this.level == null || !isActive()) return;
        BlockPos top = world(INPUT);
        this.level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, top.getX() + 0.5, top.getY() + 0.9, top.getZ() + 0.5,
                this.level.getRandom().nextDouble() * 0.0125 - 0.00625, 0.05, this.level.getRandom().nextDouble() * 0.0125 - 0.00625);
    }

    /** O que canos veem na casa {@code local}, pela face {@code side}: só as três bocas do IE. */
    public @Nullable Storage<ItemVariant> storageAt(BlockPos local, @Nullable Direction side) {
        if (local.equals(INPUT) && side == Direction.UP) {
            if (this.inputStorage == null) this.inputStorage = slots(INPUT_SLOT, FUEL_SLOT);
            return this.inputStorage;
        }
        if (local.equals(STEEL_EXIT) && side == facing().getOpposite()) {
            if (this.steelStorage == null) this.steelStorage = slots(OUTPUT_SLOT);
            return this.steelStorage;
        }
        if (local.equals(SLAG_EXIT) && side == facing()) {
            if (this.slagStorage == null) this.slagStorage = slots(SLAG_SLOT);
            return this.slagStorage;
        }
        return null;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ImprovedBlastFurnaceMenu(containerId, inventory, this);
    }
}
