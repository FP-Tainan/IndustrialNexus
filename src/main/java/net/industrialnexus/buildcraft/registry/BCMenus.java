package net.industrialnexus.buildcraft.registry;

import net.industrialnexus.buildcraft.BuildCraftReborn;
import net.industrialnexus.buildcraft.core.list.ListMenu;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MenuType;

/** Tipos de menu (telas com inventário) do BuildCraft Reborn. */
public final class BCMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, BuildCraftReborn.MODID);

    /** Lista; o cliente recebe a mão que está segurando o item. */
    public static final RegistryObject<ExtendedMenuType<ListMenu, InteractionHand>> LIST = MENUS.register("list",
            () -> new ExtendedMenuType<>(ListMenu::new, ListMenu.HAND_CODEC));

    /** Motor Stirling; o cliente recebe a posição do motor. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.energy.engine.StirlingEngineMenu, net.minecraft.core.BlockPos>> STIRLING_ENGINE =
            MENUS.register("stirling_engine", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.energy.engine.StirlingEngineMenu::new,
                    net.minecraft.core.BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.factory.AutoWorkbenchMenu, net.minecraft.core.BlockPos>> AUTO_WORKBENCH =
            MENUS.register("auto_workbench", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.factory.AutoWorkbenchMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.transport.PipeFilterMenu, net.minecraft.core.BlockPos>> PIPE_FILTER =
            MENUS.register("pipe_filter", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.transport.PipeFilterMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.energy.engine.CombustionEngineMenu, net.minecraft.core.BlockPos>> COMBUSTION_ENGINE =
            MENUS.register("combustion_engine", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.energy.engine.CombustionEngineMenu::new,
                    net.minecraft.core.BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.silicon.AssemblyTableMenu, net.minecraft.core.BlockPos>> ASSEMBLY_TABLE =
            MENUS.register("assembly_table", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.silicon.AssemblyTableMenu::new,
                    net.minecraft.core.BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.silicon.AdvancedCraftingTableMenu, net.minecraft.core.BlockPos>> ADVANCED_CRAFTING_TABLE =
            MENUS.register("advanced_crafting_table", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.silicon.AdvancedCraftingTableMenu::new,
                    net.minecraft.core.BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.builders.FillerMenu, net.minecraft.core.BlockPos>> FILLER =
            MENUS.register("filler", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.builders.FillerMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.builders.ArchitectTableMenu, net.minecraft.core.BlockPos>> ARCHITECT_TABLE =
            MENUS.register("architect_table", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.builders.ArchitectTableMenu::new,
                    net.minecraft.core.BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.builders.BuilderMenu, net.minecraft.core.BlockPos>> BUILDER =
            MENUS.register("builder", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.builders.BuilderMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.builders.LibraryMenu, net.minecraft.core.BlockPos>> LIBRARY =
            MENUS.register("library", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.builders.LibraryMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.builders.ReplacerMenu, net.minecraft.core.BlockPos>> REPLACER =
            MENUS.register("replacer", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.builders.ReplacerMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.transport.DiamondWoodPipeMenu, net.minecraft.core.BlockPos>> DIAMOND_WOOD_PIPE =
            MENUS.register("diamond_wood_pipe", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.transport.DiamondWoodPipeMenu::new,
                    net.minecraft.core.BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.transport.EmzuliPipeMenu, net.minecraft.core.BlockPos>> EMZULI_PIPE =
            MENUS.register("emzuli_pipe", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.transport.EmzuliPipeMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.transport.FilteredBufferMenu, net.minecraft.core.BlockPos>> FILTERED_BUFFER =
            MENUS.register("filtered_buffer", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.transport.FilteredBufferMenu::new,
                    net.minecraft.core.BlockPos.STREAM_CODEC));

    /** Porta lógica; o cliente recebe o tubo e a face. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.buildcraft.transport.gate.GateMenu, net.industrialnexus.buildcraft.transport.gate.GateMenu.Target>> GATE =
            MENUS.register("gate", () -> new ExtendedMenuType<>(net.industrialnexus.buildcraft.transport.gate.GateMenu::new,
                    net.industrialnexus.buildcraft.transport.gate.GateMenu.Target.STREAM_CODEC));

    private BCMenus() {}
}
