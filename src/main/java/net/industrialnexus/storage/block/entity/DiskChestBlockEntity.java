package net.industrialnexus.storage.block.entity;

import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** O que o Baú de Disco guarda: um único Disco de Armazenamento, que a tela dele abre como um terminal. */
public class DiskChestBlockEntity extends BlockEntity {
    private ItemStack disk = ItemStack.EMPTY;

    public DiskChestBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.DISK_CHEST.get(), pos, state);
    }

    public ItemStack disk() {
        return this.disk;
    }

    public void setDisk(ItemStack disk) {
        this.disk = disk;
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("disk", ItemStack.OPTIONAL_CODEC, this.disk);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.disk = input.read("disk", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null && !this.disk.isEmpty()) Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.disk);
    }
}
