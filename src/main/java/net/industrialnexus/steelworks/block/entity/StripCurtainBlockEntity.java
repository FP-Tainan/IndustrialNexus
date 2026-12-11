package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.block.StripCurtainBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A cor e o sinal da cortina de tiras ({@code StripCurtainBlockEntity} do IE). A cada 4 tiques (com a fase pela posição)
 * olha quem está nas tiras: presa na parede, alguém ali liga o sinal; ninguém, desliga. Presa no teto o sinal liga no
 * encontro ({@code onEntityCollision}) e desliga no tique.
 */
public class StripCurtainBlockEntity extends BlockEntity {
    /** {@code Color4.WHITE}: a cor sem tinta. */
    public static final int WHITE = 0xFFFFFF;
    private int colour = WHITE;
    private boolean strong;
    /** {@code redstoneSignal}: não se guarda, como no IE. */
    private int signal;

    public StripCurtainBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.STRIP_CURTAIN.get(), pos, state);
    }

    public int colour() {
        return this.colour;
    }

    public boolean strong() {
        return this.strong;
    }

    public int signal() {
        return this.signal;
    }

    private boolean ceiling() {
        return getBlockState().getValue(StripCurtainBlock.CEILING_ATTACHED);
    }

    /** {@code tickServer}. */
    public void serverTick() {
        if (this.level == null) return;
        BlockPos pos = getBlockPos();
        if (this.level.getGameTime() % 4L != ((pos.getX() ^ pos.getZ()) & 3)) return;
        boolean empty = this.level.getEntitiesOfClass(Entity.class, StripCurtainBlock.collectionBox(getBlockState(), pos)).isEmpty();
        if (!ceiling() && !empty && this.signal == 0) {
            this.signal = 15;
            sendUpdates();
        }
        if (empty && this.signal != 0) {
            this.signal = 0;
            sendUpdates();
        }
    }

    /** {@code onEntityCollision}: só a presa no teto; quem está vivo e encosta nas tiras liga o sinal. */
    public void touched(Entity entity) {
        if (ceiling() && entity.isAlive() && this.signal == 0
                && entity.getBoundingBox().intersects(StripCurtainBlock.collectionBox(getBlockState(), getBlockPos()))) {
            this.signal = 15;
            sendUpdates();
        }
    }

    /** {@code getStrongSignalSide}: o teto ou a parede onde a barra está presa. */
    private Direction strongSide() {
        return ceiling() ? Direction.UP : getBlockState().getValue(StripCurtainBlock.FACING);
    }

    /** {@code getWeakRSOutput}: em todas as direções menos para baixo. */
    public int weakSignal(Direction side) {
        return side == Direction.DOWN ? 0 : this.signal;
    }

    /** {@code getStrongRSOutput}: com o sinal forte ligado, só para o bloco onde a barra está presa. */
    public int strongSignal(Direction side) {
        return this.strong && side == strongSide().getOpposite() ? weakSignal(side) : 0;
    }

    /** {@code screwdriverUseSide}: troca o sinal forte; devolve como ficou. */
    public boolean toggleStrong() {
        this.strong = !this.strong;
        sendUpdates();
        return this.strong;
    }

    /** {@code sendRSUpdates}: avisa os vizinhos e os do bloco onde a barra está presa. */
    private void sendUpdates() {
        setChanged();
        if (this.level == null) return;
        Block block = getBlockState().getBlock();
        this.level.updateNeighborsAt(getBlockPos(), block);
        this.level.updateNeighborsAt(getBlockPos().relative(strongSide()), block);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.colour != WHITE) components.set(DataComponents.DYED_COLOR, new DyedItemColor(this.colour));
    }

    /** {@code onBEPlaced}: a cor vem do item. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        DyedItemColor dyed = components.get(DataComponents.DYED_COLOR);
        this.colour = dyed != null ? dyed.rgb() & 0xFFFFFF : WHITE;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("colour", this.colour);
        output.putBoolean("strongSignal", this.strong);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int before = this.colour;
        this.colour = input.getIntOr("colour", WHITE);
        this.strong = input.getBooleanOr("strongSignal", false);
        // a cor chegou ao cliente: a malha do bloco é refeita com o tom novo
        if (before != this.colour && this.level != null && this.level.isClientSide()) {
            this.level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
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
