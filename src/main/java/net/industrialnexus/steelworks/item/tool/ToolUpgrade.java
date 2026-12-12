package net.industrialnexus.steelworks.item.tool;

import java.util.Set;

import net.minecraft.world.item.ItemStack;

/** Uma melhoria que vai numa casa de ferramenta na prancheta ({@code IUpgrade} do IE). */
public interface ToolUpgrade {
    /** As ferramentas que a aceitam ({@code DRILL}, {@code REVOLVER}...). */
    Set<String> upgradeTypes(ItemStack upgrade);

    /** Se cabe por cima do que a ferramenta já tem (as que só valem até certo número). */
    boolean canApplyUpgrades(ToolUpgrades current, ItemStack upgrade);

    ToolUpgrades applyUpgrades(ToolUpgrades current, ItemStack upgrade);
}
