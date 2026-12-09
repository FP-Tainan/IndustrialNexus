package net.industrialnexus.ic2.registry;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;

import net.minecraft.core.registries.Registries;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.industrialnexus.ic2.IC2Reborn;
import net.industrialnexus.ic2.menu.MachineGuiType;
import net.industrialnexus.ic2.menu.MachineMenu;
import net.minecraft.world.inventory.MenuType;

/** Menu registrations for IC2 Reborn GUIs. */
public class IC2Menus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, IC2Reborn.MODID);

    /** Um único menu para todas as máquinas; o layout vem do MachineGuiType enviado ao cliente. */
    public static final RegistryObject<ExtendedMenuType<MachineMenu, MachineGuiType>> MACHINE =
            MENUS.register("machine", () -> new ExtendedMenuType<MachineMenu, MachineGuiType>(
                    MachineMenu::new, MachineGuiType.STREAM_CODEC));

    /** Cropnalyzer na mão; o cliente recebe qual mão abriu a tela. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.ic2.menu.CropnalyzerMenu, net.minecraft.world.InteractionHand>> CROPNALYZER =
            MENUS.register("cropnalyzer", () -> new ExtendedMenuType<net.industrialnexus.ic2.menu.CropnalyzerMenu, net.minecraft.world.InteractionHand>(
                    net.industrialnexus.ic2.menu.CropnalyzerMenu::new, net.industrialnexus.ic2.menu.CropnalyzerMenu.HAND_CODEC));

    /** Medidor de energia; o cliente recebe a posição do bloco medido. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.ic2.menu.MeterMenu, net.minecraft.core.BlockPos>> METER =
            MENUS.register("meter", () -> new ExtendedMenuType<net.industrialnexus.ic2.menu.MeterMenu, net.minecraft.core.BlockPos>(
                    net.industrialnexus.ic2.menu.MeterMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));

    /** Bancada industrial: grade, estoque e as combinações de martelo e alicate. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.ic2.menu.IndustrialWorkbenchMenu, net.minecraft.core.BlockPos>> INDUSTRIAL_WORKBENCH =
            MENUS.register("industrial_workbench", () -> new ExtendedMenuType<net.industrialnexus.ic2.menu.IndustrialWorkbenchMenu, net.minecraft.core.BlockPos>(
                    net.industrialnexus.ic2.menu.IndustrialWorkbenchMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));
    /** Caixa de ferramentas e caixa de contenção. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.ic2.menu.BoxMenu, net.industrialnexus.ic2.menu.BoxMenu.OpenData>> BOX =
            MENUS.register("box", () -> new ExtendedMenuType<net.industrialnexus.ic2.menu.BoxMenu, net.industrialnexus.ic2.menu.BoxMenu.OpenData>(
                    net.industrialnexus.ic2.menu.BoxMenu::new, net.industrialnexus.ic2.menu.BoxMenu.OpenData.STREAM_CODEC));
}
