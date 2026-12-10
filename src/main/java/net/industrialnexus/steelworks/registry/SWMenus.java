package net.industrialnexus.steelworks.registry;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.menu.AlloyKilnMenu;
import net.industrialnexus.steelworks.menu.CokeOvenMenu;
import net.industrialnexus.steelworks.menu.CrudeBlastFurnaceMenu;
import net.industrialnexus.steelworks.menu.ImprovedBlastFurnaceMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;

/** Telas do Steelworks; o cliente recebe a posição do mestre. */
public final class SWMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Steelworks.MODID);

    public static final RegistryObject<ExtendedMenuType<CokeOvenMenu, BlockPos>> COKE_OVEN = MENUS.register("coke_oven",
            () -> new ExtendedMenuType<>(CokeOvenMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<CrudeBlastFurnaceMenu, BlockPos>> CRUDE_BLAST_FURNACE = MENUS.register("crude_blast_furnace",
            () -> new ExtendedMenuType<>(CrudeBlastFurnaceMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<AlloyKilnMenu, BlockPos>> ALLOY_KILN = MENUS.register("alloy_kiln",
            () -> new ExtendedMenuType<>(AlloyKilnMenu::new, BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<ImprovedBlastFurnaceMenu, BlockPos>> IMPROVED_BLAST_FURNACE = MENUS.register("improved_blast_furnace",
            () -> new ExtendedMenuType<>(ImprovedBlastFurnaceMenu::new, BlockPos.STREAM_CODEC));

    private SWMenus() {}
}
