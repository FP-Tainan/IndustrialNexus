package net.industrialnexus.steelworks.block.conveyor;

import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * O que a esteira guarda além do estado ({@code ConveyorBase}): a cor das faixas ({@code dyeColour}) e a tampa
 * ({@code cover}). O estado só diz se ela está tingida ({@link ConveyorBlock#DYED}), para o modelo trocar o topo dos
 * trilhos pela textura das faixas, e se está coberta ({@link ConveyorBlock#COVERED}), para as formas; a cor e o bloco
 * da tampa vêm daqui. A divisora e a extratora estendem esta.
 */
public class ConveyorBlockEntity extends BlockEntity {
    private @Nullable DyeColor dye;
    private Block cover = Blocks.AIR;

    public ConveyorBlockEntity(BlockPos pos, BlockState state) {
        this(SWBlockEntities.CONVEYOR.get(), pos, state);
    }

    protected ConveyorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public @Nullable DyeColor dye() {
        return this.dye;
    }

    /** {@code setDyeColour}: falso se já é dessa cor. No servidor, marca o estado como tingido e avisa o cliente. */
    public boolean setDye(DyeColor dye) {
        if (dye == this.dye) return false;
        this.dye = dye;
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = getBlockState();
            if (state.hasProperty(ConveyorBlock.DYED) && !state.getValue(ConveyorBlock.DYED)) {
                this.level.setBlock(this.worldPosition, state.setValue(ConveyorBlock.DYED, true), Block.UPDATE_ALL);
            }
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
        return true;
    }

    public Block cover() {
        return this.cover;
    }

    /** {@code setCover}: troca a tampa (ar tira); no servidor, acerta o estado coberto e avisa o cliente. */
    public void setCover(Block cover) {
        this.cover = cover;
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = getBlockState();
            boolean covered = cover != Blocks.AIR;
            if (state.hasProperty(ConveyorBlock.COVERED) && state.getValue(ConveyorBlock.COVERED) != covered) {
                this.level.setBlock(this.worldPosition, state.setValue(ConveyorBlock.COVERED, covered), Block.UPDATE_ALL);
            }
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    /** O item da esteira leva a tampa ({@code ConveyorCoverLootFunction}). */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.cover != Blocks.AIR) components.set(SWComponents.CONVEYOR_COVER.get(), this.cover);
    }

    /** A esteira posta com tampa ({@code onIEBlockPlacedBy}); o estado coberto já veio da colocação. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        Block block = components.get(SWComponents.CONVEYOR_COVER.get());
        if (block != null) this.cover = block;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.dye != null) output.putString("dye", this.dye.getSerializedName());
        if (this.cover != Blocks.AIR) output.putString("cover", BuiltInRegistries.BLOCK.getKey(this.cover).toString());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        DyeColor before = this.dye;
        String name = input.getStringOr("dye", "");
        this.dye = name.isEmpty() ? null : DyeColor.byName(name, null);
        Identifier coverId = Identifier.tryParse(input.getStringOr("cover", ""));
        this.cover = coverId == null ? Blocks.AIR : BuiltInRegistries.BLOCK.getValue(coverId);
        // a cor chegou ao cliente: a malha do bloco é refeita com o tom novo
        if (before != this.dye && this.level != null && this.level.isClientSide()) {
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
