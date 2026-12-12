package net.industrialnexus.steelworks.item.tool;

import java.util.List;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Ferramenta que se monta na prancheta ({@code IUpgradeableTool} e {@code UpgradeableToolItem} do IE): com ela no
 * espaço da esquerda, as entradas da planta somem e aparecem as casas da ferramenta, cujo conteúdo fica guardado no
 * próprio item ({@link ToolContents}). As melhorias postas nelas viram um {@link ToolUpgrades} no item.
 */
public interface UpgradeableTool {
    /**
     * Uma casa da ferramenta na tela da prancheta ({@code getWorkbenchSlots}), na posição do IE. Com
     * {@code upgradeType}, é casa de melhoria ({@code IESlot.Upgrades}: aceita só melhorias desse tipo, uma de cada, e
     * refaz a soma ao mudar); sem, aceita o que o filtro deixar ({@code IESlot.WithPredicate}).
     */
    record Spec(int x, int y, Predicate<ItemStack> filter, @Nullable String upgradeType) {}

    /** O tipo de melhoria que serve na ferramenta ({@code DRILL}...). */
    String upgradeType();

    /** Quantas coisas o item guarda dentro ({@code InternalStorageItem}). */
    int toolSlots();

    /** As casas na prancheta; o índice de cada uma é a posição dela no que o item guarda. */
    List<Spec> workbenchSlots(ItemStack tool);

    default boolean canModify(ItemStack tool) {
        return true;
    }

    /** O que a ferramenta tem antes das melhorias ({@code getUpgradeBase}). */
    default ToolUpgrades upgradeBase(ItemStack tool) {
        return ToolUpgrades.EMPTY;
    }

    /** Depois de refazer a soma ({@code finishUpgradeRecalculation}): o que depende das melhorias. */
    default void finishUpgradeRecalculation(ItemStack tool, RegistryAccess registries) {}

    /** Ao tirar a ferramenta da prancheta ({@code removeFromWorkbench}). */
    default void removeFromWorkbench(Player player, ItemStack tool) {}

    static ToolUpgrades upgrades(ItemStack tool) {
        return tool.getOrDefault(SWComponents.TOOL_UPGRADES.get(), ToolUpgrades.EMPTY);
    }

    /** {@code recalculateUpgrades}: soma de novo as melhorias guardadas no item, só no servidor. */
    default void recalculateUpgrades(ItemStack tool, Level level) {
        if (level.isClientSide()) return;
        ToolUpgrades upgrades = upgradeBase(tool);
        for (ItemStack upgrade : ToolContents.items(tool)) {
            if (!upgrade.isEmpty() && upgrade.getItem() instanceof ToolUpgrade item && item.upgradeTypes(upgrade).contains(upgradeType())
                    && item.canApplyUpgrades(upgrades, upgrade)) {
                upgrades = item.applyUpgrades(upgrades, upgrade);
            }
        }
        if (upgrades.isEmpty()) tool.remove(SWComponents.TOOL_UPGRADES.get());
        else tool.set(SWComponents.TOOL_UPGRADES.get(), upgrades);
        finishUpgradeRecalculation(tool, level.registryAccess());
    }

    /** As casas que a prancheta mostra para este item, ou nenhuma se não for ferramenta que se monta. */
    static List<Spec> slotsOf(ItemStack tool) {
        return tool.getItem() instanceof UpgradeableTool upgradeable ? upgradeable.workbenchSlots(tool) : List.of();
    }
}
