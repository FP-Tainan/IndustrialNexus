package net.industrialnexus.machines.machine;

import net.industrialnexus.machines.item.AddonItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Máquina com área de trabalho ({@code WorkingAreaElectricMachine}): raio = nível do addon de alcance (limitado a
 * {@code maxWidth + 1}; sem addon, 0). A área fica atrás da máquina (FRONT, na altura dela) ou acima (UP). Cada
 * trabalho faz {@code 1 + (raio / 4) × nível de velocidade} ações.
 */
public abstract class WorkingAreaMachineBlockEntity extends ElectricMachineBlockEntity {
    public enum RangeType { FRONT, UP }

    private final RangeType rangeType;
    private final int maxWidth;
    private final int height;
    private final boolean acceptsRange;
    /** Posição atual na lista da área (a maioria das máquinas anda um bloco por ação). */
    protected int pointer;

    protected WorkingAreaMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int energyForWorkFe,
                                            int energyRateFe, RangeType rangeType, int maxWidth, int height, boolean acceptsRange) {
        super(type, pos, state, energyForWorkFe, energyRateFe);
        this.rangeType = rangeType;
        this.maxWidth = maxWidth;
        this.height = height;
        this.acceptsRange = acceptsRange;
    }

    @Override
    public boolean acceptsAddon(AddonItem.Type type) {
        return type == AddonItem.Type.RANGE ? this.acceptsRange : super.acceptsAddon(type);
    }

    public int radius() {
        return Math.min(this.maxWidth + 1, addonTier(AddonItem.Type.RANGE));
    }

    public int areaHeight() {
        return this.height;
    }

    protected Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(IMMachineBlock.FACING) ? state.getValue(IMMachineBlock.FACING) : Direction.NORTH;
    }

    public AABB workingArea() {
        int radius = radius();
        BlockPos pos = this.worldPosition;
        AABB area = switch (this.rangeType) {
            case FRONT -> {
                Direction back = facing().getOpposite();
                AABB moved = new AABB(pos).move(back.getStepX() * (radius + 1), 0, back.getStepZ() * (radius + 1)).inflate(radius, 0, radius);
                yield new AABB(moved.minX, moved.minY, moved.minZ, moved.maxX, pos.getY() + 1 + this.height, moved.maxZ);
            }
            case UP -> new AABB(pos).move(0, 1, 0).inflate(radius, this.height, radius);
        };
        return adjustArea(area);
    }

    /** Ajuste da área por máquina (semeador sobe 1, hidratador desce 1...). */
    protected AABB adjustArea(AABB area) {
        return area;
    }

    /** Blocos da área, camada de baixo primeiro (y, depois x, depois z), como o {@code BlockUtils} original. */
    public List<BlockPos> areaPositions() {
        AABB area = workingArea();
        List<BlockPos> positions = new ArrayList<>();
        for (int y = (int) Math.floor(area.minY); y < area.maxY; y++) {
            for (int x = (int) Math.floor(area.minX); x < area.maxX; x++) {
                for (int z = (int) Math.floor(area.minZ); z < area.maxZ; z++) {
                    positions.add(new BlockPos(x, y, z));
                }
            }
        }
        return positions;
    }

    @Override
    protected float performWork() {
        int actions = 1 + (radius() / 4) * addonTier(AddonItem.Type.SPEED);
        float best = 0;
        for (int action = 0; action < actions; action++) {
            float result = work();
            if (result < 0) return 1;
            best = Math.max(best, result);
        }
        return best;
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putInt("Pointer", this.pointer);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.pointer = Math.max(0, input.getIntOr("Pointer", 0));
    }
}
