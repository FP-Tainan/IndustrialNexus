package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/**
 * Roda de caçambas ({@code BucketWheelLogic}): gira {@link #SPEED} grau por tique enquanto a escavadeira manda, dos
 * dois lados (o servidor sincroniza a cada vinte tiques), e leva em cada uma das oito caçambas o que a escavadeira
 * cavou embaixo, até despejar em cima. Quem decide tudo é a escavadeira; a roda só guarda o giro e as caçambas.
 */
public class BucketWheelBlockEntity extends StoneMultiblockBlockEntity {
    /** Graus por tique ({@code excavator_speed} do IE, 1 por padrão). */
    public static final float SPEED = 1.0F;
    public static final int BUCKETS = 8;

    public float rotation;
    private final NonNullList<ItemStack> digStacks = NonNullList.withSize(BUCKETS, ItemStack.EMPTY);
    private boolean active;
    private boolean reverseRotation;

    public BucketWheelBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.BUCKET_WHEEL.get(), pos, state, 0);
    }

    @Override
    public void serverTick() {
        turn();
        if (this.active && this.level != null && this.level.getGameTime() % 20 == 0) sync();
    }

    @Override
    public void clientTick() {
        turn();
    }

    private void turn() {
        if (!this.active) return;
        this.rotation += SPEED;
        this.rotation %= 360.0F;
    }

    public boolean active() {
        return this.active;
    }

    void setActive(boolean active, boolean sync) {
        this.active = active;
        if (sync) sync();
    }

    public boolean reverseRotation() {
        return this.reverseRotation;
    }

    void setReverseRotation(boolean reverse) {
        this.reverseRotation = reverse;
    }

    public ItemStack dig(int bucket) {
        return this.digStacks.get(bucket);
    }

    void setDig(int bucket, ItemStack stack) {
        this.digStacks.set(bucket, stack);
    }

    /** O que está nas oito caçambas, para o desenho. */
    public List<ItemStack> buckets() {
        return this.digStacks;
    }

    public Direction facing() {
        return getBlockState().getValue(StoneMultiblockBlock.FACING);
    }

    void sync() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public boolean hasMenu() {
        return false;
    }

    @Override
    public @org.jetbrains.annotations.Nullable net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id,
            net.minecraft.world.entity.player.Inventory inventory, net.minecraft.world.entity.player.Player player) {
        return null;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected boolean canExtract(int slot) {
        return false;
    }

    // --- salvar ---

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putFloat("rotation", this.rotation);
        output.store("stacks", ItemStack.OPTIONAL_CODEC.listOf(), List.copyOf(this.digStacks));
        output.putBoolean("active", this.active);
        output.putBoolean("renderReverse", this.reverseRotation);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.rotation = input.getFloatOr("rotation", 0.0F);
        List<ItemStack> stacks = input.read("stacks", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        for (int i = 0; i < BUCKETS; i++) this.digStacks.set(i, i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY);
        this.active = input.getBooleanOr("active", false);
        this.reverseRotation = input.getBooleanOr("renderReverse", false);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
