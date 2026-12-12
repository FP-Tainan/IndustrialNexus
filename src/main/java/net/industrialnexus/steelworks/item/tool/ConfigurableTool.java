package net.industrialnexus.steelworks.item.tool;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Ferramenta que se ajusta na prancheta ({@code IConfigurableTool}): caixinhas de marcar e barras de deslizar, cada uma
 * com o nome, o lugar na tela e o valor que a pilha guarda.
 */
public interface ConfigurableTool {
    boolean canConfigure(ItemStack stack);

    /** {@code ToolConfigBoolean}: a caixinha {@code name} em ({@code x}, {@code y}). */
    record BooleanOption(String name, int x, int y, boolean value) {
    }

    /** {@code ToolConfigFloat}: a barra {@code name} em ({@code x}, {@code y}), entre {@code min} e {@code max}. */
    record FloatOption(String name, int x, int y, float value, float min, float max) {
    }

    List<BooleanOption> booleanOptions(ItemStack stack);

    List<FloatOption> floatOptions(ItemStack stack);

    /** {@code fomatConfigName}: o texto ao lado da caixinha ou em cima da barra. */
    Component optionName(ItemStack stack, String name, boolean isFloat);

    /** {@code applyConfigOption}: o valor é um {@code Boolean} ou um {@code Float} (o valor da barra, entre min e max). */
    void applyOption(ItemStack stack, String name, Object value);
}
