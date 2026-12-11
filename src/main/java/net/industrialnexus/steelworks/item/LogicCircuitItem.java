package net.industrialnexus.steelworks.item;

import java.util.function.Consumer;
import net.industrialnexus.steelworks.logic.LogicCircuit;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Circuito lógico ({@code LogicCircuitBoardItem}): um por pilha, com a instrução gravada na dica. */
public class LogicCircuitItem extends Item {
    public LogicCircuitItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        LogicCircuit.Instruction instruction = stack.get(SWComponents.CIRCUIT_INSTRUCTION.get());
        if (instruction != null) tooltip.accept(instruction.formatted());
    }

    /** {@code buildCircuitBoard}. */
    public static ItemStack build(LogicCircuit.Instruction instruction) {
        ItemStack stack = new ItemStack(SWItems.LOGIC_CIRCUIT.get());
        stack.set(SWComponents.CIRCUIT_INSTRUCTION.get(), instruction);
        return stack;
    }
}
