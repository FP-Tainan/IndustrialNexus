package net.industrialnexus.storage.block.entity;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.craft.CraftPattern;
import net.industrialnexus.storage.craft.PatternItem;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Montador: guarda nove padrões gravados e os oferece à rede. Cada montador ligado também deixa a rede fazer uma
 * fabricação a mais por rodada. Quem faz a fila andar é o controlador.
 */
public class AssemblerBlockEntity extends MachineBlockEntity {
    public static final int SLOTS = 9;

    private final MachineInventory patterns;

    public AssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.ASSEMBLER.get(), pos, state, 0);
        this.patterns = addInventory("patterns", SLOTS, DyeColor.PURPLE, 28, 30, 3,
                stack -> PatternItem.pattern(stack) != null, false).setSlotLimit(1);
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/molecular_assembler.png", 176, 199);
    }

    @Override
    public void serverTick() {
    }

    public MachineInventory patternSlots() {
        return this.patterns;
    }

    /** Junta em {@code out} as receitas dos padrões que estão aqui. */
    public void collectPatterns(List<CraftPattern> out) {
        for (int slot = 0; slot < SLOTS; slot++) {
            CraftPattern pattern = PatternItem.pattern(this.patterns.getItem(slot));
            if (pattern != null && !pattern.processing()) out.add(pattern);
        }
    }
}
