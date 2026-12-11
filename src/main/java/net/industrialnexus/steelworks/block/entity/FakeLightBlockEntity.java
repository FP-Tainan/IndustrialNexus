package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * A luz falsa ({@code FakeLightBlockEntity} do IE): lembra o holofote que a pôs e, como ele, não deixa monstro nascer
 * a 32 blocos. Como no IE, carregada do disco ela volta a valer sem conferir o holofote ({@code firstTick} ainda
 * verdadeiro no {@code onLoad}).
 */
public class FakeLightBlockEntity extends BlockEntity implements SpawnInterdiction.Interdictor {
    private @Nullable BlockPos floodlight;

    public FakeLightBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.FAKE_LIGHT.get(), pos, state);
    }

    public @Nullable BlockPos floodlight() {
        return this.floodlight;
    }

    public void setFloodlight(BlockPos pos) {
        this.floodlight = pos;
        setChanged();
    }

    @Override
    public double interdictionRangeSquared() {
        return 1024.0;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (this.floodlight != null) out.store("floodlightCoords", BlockPos.CODEC, this.floodlight);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.floodlight = in.read("floodlightCoords", BlockPos.CODEC).orElse(null);
    }
}
