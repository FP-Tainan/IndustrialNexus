package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.util.IMFakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/**
 * Coletor de plantas ({@code CropRecolectorTile}): colhe plantações maduras e corta árvores na área atrás da máquina,
 * fazendo 20 CL de lodo por pilha de drop. Botão escolhe árvores, plantas ou tudo; o addon de tosquia faz as folhas
 * saírem como bloco. 400 FE por operação a 40 FE/t.
 */
public class CropRecolectorBlockEntity extends WorkingAreaMachineBlockEntity {
    public static final int SLUDGE_PER_DROP = 20;
    public static final int BUTTON_TYPE = 0;

    private final MachineTank sludge;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;
    private final MachineInventory output;
    private PlantHarvesters.Type filter = PlantHarvesters.Type.ANY;

    public CropRecolectorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.CROP_RECOLECTOR.get(), pos, state, 400, 40, RangeType.FRONT, 11, 0, true);
        this.sludge = addTank("sludge", 8_000, DyeColor.BLACK, 50, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.SLUDGE)), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 72, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 72, 61, 1, stack -> false, true);
        this.output = addInventory("output", 12, DyeColor.ORANGE, 93, 25, 4, stack -> false, true);
    }

    @Override
    public boolean acceptsAddon(AddonItem.Type type) {
        return type == AddonItem.Type.LEAF_SHEARING || super.acceptsAddon(type);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.sludge);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel) || isOutputFull()) return 0;
        List<BlockPos> positions = areaPositions();
        boolean advance = true;
        boolean harvested = false;
        if (this.pointer < positions.size()) {
            BlockPos pos = positions.get(this.pointer);
            BlockState state = serverLevel.getBlockState(pos);
            if (IMFakePlayer.canBreak(serverLevel, pos)) {
                for (PlantHarvesters.Harvester harvester : PlantHarvesters.ALL) {
                    if (this.filter != PlantHarvesters.Type.ANY && harvester.type() != this.filter) continue;
                    if (!harvester.canHarvest(serverLevel, pos, state)) continue;
                    List<ItemStack> drops = harvester.harvest(serverLevel, pos, state, addonTier(AddonItem.Type.LEAF_SHEARING) > 0);
                    for (ItemStack drop : drops) this.output.insert(drop, false);
                    this.sludge.fill(IMFluids.fluid(IMFluids.Kind.SLUDGE), SLUDGE_PER_DROP * drops.size() * MachineTank.MB);
                    if (!harvester.moveOn(serverLevel, pos)) advance = false;
                    harvested = true;
                    break;
                }
            }
        }
        if (advance) {
            this.pointer++;
            if (this.pointer >= positions.size()) this.pointer = 0;
        }
        return harvested ? 1 : 0.1F;
    }

    private boolean isOutputFull() {
        for (int slot = 0; slot < this.output.size(); slot++) {
            if (this.output.getItem(slot).isEmpty()) return false;
        }
        return true;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.button(BUTTON_TYPE, 118, 81, 52, 12, menu -> Component.translatable(
                "gui.industrialnexus.gather." + PlantHarvesters.Type.values()[Math.floorMod(menu.extra(0), 3)].name().toLowerCase()));
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id != BUTTON_TYPE) return false;
        this.filter = PlantHarvesters.Type.values()[(this.filter.ordinal() + 1) % PlantHarvesters.Type.values().length];
        setChanged();
        return true;
    }

    @Override
    protected int extraData(int index) {
        return index == 0 ? this.filter.ordinal() : 0;
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putString("Filter", this.filter.name());
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        try {
            this.filter = PlantHarvesters.Type.valueOf(input.getStringOr("Filter", "ANY"));
        } catch (IllegalArgumentException e) {
            this.filter = PlantHarvesters.Type.ANY;
        }
    }

    public MachineTank sludge() {
        return this.sludge;
    }

    public MachineInventory output() {
        return this.output;
    }
}
