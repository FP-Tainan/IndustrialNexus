package net.industrialnexus.storage.registry;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.storage.AdvancedStorage;
import net.industrialnexus.storage.menu.CraftingTerminalMenu;
import net.industrialnexus.storage.menu.TerminalMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;

/** Tipos de menu do Armazenamento Avançado (os outros blocos usam o menu genérico das máquinas). */
public final class ASMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, AdvancedStorage.MODID);

    /** Terminal de armazenamento; o cliente recebe a posição. */
    public static final RegistryObject<ExtendedMenuType<TerminalMenu, BlockPos>> TERMINAL = MENUS.register("storage_terminal",
            () -> new ExtendedMenuType<>(TerminalMenu::new, BlockPos.STREAM_CODEC));

    /** Terminal de fabricação; o cliente recebe a posição. */
    public static final RegistryObject<ExtendedMenuType<CraftingTerminalMenu, BlockPos>> CRAFTING_TERMINAL = MENUS.register("crafting_terminal",
            () -> new ExtendedMenuType<>(CraftingTerminalMenu::new, BlockPos.STREAM_CODEC));

    /** Terminal de acesso a padrões; o cliente recebe a posição. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.storage.menu.PatternAccessMenu, BlockPos>> PATTERN_ACCESS = MENUS.register("pattern_access_terminal",
            () -> new ExtendedMenuType<>(net.industrialnexus.storage.menu.PatternAccessMenu::new, BlockPos.STREAM_CODEC));

    private ASMenus() {}
}
