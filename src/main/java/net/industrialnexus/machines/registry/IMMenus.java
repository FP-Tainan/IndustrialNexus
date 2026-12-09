package net.industrialnexus.machines.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.menu.ConveyorMenuData;
import net.industrialnexus.machines.menu.ConveyorUpgradeMenu;
import net.industrialnexus.machines.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;

/** Tipos de menu do Industrial Machines. */
public final class IMMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, IndustrialMachines.MODID);

    /** GUI genérica de todas as máquinas; o cliente recebe a posição. */
    public static final RegistryObject<ExtendedMenuType<MachineMenu, BlockPos>> MACHINE = MENUS.register("industrial_machine",
            () -> new ExtendedMenuType<>(MachineMenu::new, BlockPos.STREAM_CODEC));

    /** GUI dos upgrades de esteira; o cliente recebe a posição e o lado. */
    public static final RegistryObject<ExtendedMenuType<ConveyorUpgradeMenu, ConveyorMenuData>> CONVEYOR_UPGRADE = MENUS.register("conveyor_upgrade",
            () -> new ExtendedMenuType<>(ConveyorUpgradeMenu::new, ConveyorMenuData.STREAM_CODEC));

    private IMMenus() {}
}
