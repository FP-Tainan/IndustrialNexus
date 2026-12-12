package net.industrialnexus.steelworks.block.conveyor;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A extração da {@link ExtractConveyorBlock} ({@code ExtractConveyor.tickServer}): sem sinal e sem espera, tira do
 * primeiro espaço com algo do inventário ao lado do braço até {@code EXTRACTION_SIZE} itens, põe parados no meio da
 * correia e espera 20 tiques.
 */
public class ExtractConveyorBlockEntity extends ConveyorBlockEntity {
    private static final int[] EXTRACTION_SIZE = {1, 2, 4, 8, 16};
    private int transferCooldown = -1;
    private int extractionSizeIndex = 0;

    public ExtractConveyorBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CONVEYOR_EXTRACT.get(), pos, state);
    }

    public int extractionSize() {
        return EXTRACTION_SIZE[this.extractionSizeIndex];
    }

    /** A chave de fenda: o próximo tamanho, voltando ao 1 depois do 16. */
    public int cycleSize() {
        this.extractionSizeIndex = (this.extractionSizeIndex + 1) % EXTRACTION_SIZE.length;
        setChanged();
        return extractionSize();
    }

    void serverTick(BlockState state) {
        Level level = this.level;
        if (level == null) return;
        if (this.transferCooldown > 0) this.transferCooldown--;
        if (state.getValue(ConveyorBlock.POWERED) || this.transferCooldown > 0) return;
        Direction side = ExtractConveyorBlock.extractDirection(state);
        BlockPos neighbor = this.worldPosition.relative(side);
        if (level.isEmptyBlock(neighbor)) return;
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, neighbor, side.getOpposite());
        if (storage == null) return;
        int size = extractionSize();
        for (StorageView<ItemVariant> view : storage.nonEmptyViews()) {
            ItemVariant resource = view.getResource();
            long extracted;
            try (Transaction transaction = Transaction.openOuter()) {
                extracted = view.extract(resource, size, transaction);
                if (extracted <= 0) continue;
                transaction.commit();
            }
            ItemStack stack = resource.toStack((int) extracted);
            ItemEntity item = new ItemEntity(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.1875, this.worldPosition.getZ() + 0.5, stack);
            item.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(item);
            this.transferCooldown = 20;
            setChanged();
            return;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("transferCooldown", this.transferCooldown);
        out.putInt("extractionSizeIndex", this.extractionSizeIndex);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.transferCooldown = in.getIntOr("transferCooldown", -1);
        this.extractionSizeIndex = Math.floorMod(in.getIntOr("extractionSizeIndex", 0), EXTRACTION_SIZE.length);
    }
}
