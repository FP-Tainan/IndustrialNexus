package net.industrialnexus.steelworks.block.conveyor;

import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A memória da esteira divisora ({@code SplitConveyor.nextOutputLeft}): para que lado vai o próximo que chegar. Como no
 * IE, cada lado (cliente e servidor) alterna o seu; só o do servidor vai para o disco.
 */
public class SplitterConveyorBlockEntity extends ConveyorBlockEntity {
    private boolean nextOutputLeft = true;

    public SplitterConveyorBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CONVEYOR_SPLITTER.get(), pos, state);
    }

    public boolean nextOutputLeft() {
        return this.nextOutputLeft;
    }

    public void toggle() {
        this.nextOutputLeft = !this.nextOutputLeft;
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("nextLeft", this.nextOutputLeft);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.nextOutputLeft = in.getBooleanOr("nextLeft", true);
    }
}
