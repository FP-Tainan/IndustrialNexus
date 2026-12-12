package net.industrialnexus.steelworks.registry;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.menu.AlloyKilnMenu;
import net.industrialnexus.steelworks.menu.CokeOvenMenu;
import net.industrialnexus.steelworks.menu.CraftingTableMenu;
import net.industrialnexus.steelworks.menu.CrudeBlastFurnaceMenu;
import net.industrialnexus.steelworks.menu.ImprovedBlastFurnaceMenu;
import net.industrialnexus.steelworks.menu.WorkbenchMenu;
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

    public static final RegistryObject<ExtendedMenuType<CraftingTableMenu, BlockPos>> ENGINEERS_CRAFTING_TABLE = MENUS.register("engineers_crafting_table",
            () -> new ExtendedMenuType<>(CraftingTableMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<WorkbenchMenu, BlockPos>> WORKBENCH = MENUS.register("engineers_workbench",
            () -> new ExtendedMenuType<>(WorkbenchMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.AutomatedWorkbenchMenu, BlockPos>> AUTOMATED_WORKBENCH =
            MENUS.register("automated_workbench", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.AutomatedWorkbenchMenu::new, BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.SqueezerMenu, BlockPos>> SQUEEZER =
            MENUS.register("squeezer", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.SqueezerMenu::new, BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.FermenterMenu, BlockPos>> FERMENTER =
            MENUS.register("ethanol_fermenter", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.FermenterMenu::new, BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.RefineryMenu, BlockPos>> REFINERY =
            MENUS.register("refinery", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.RefineryMenu::new, BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.MixerMenu, BlockPos>> MIXER =
            MENUS.register("mixer", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.MixerMenu::new, BlockPos.STREAM_CODEC));

    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.ArcFurnaceMenu, BlockPos>> ARC_FURNACE =
            MENUS.register("arc_furnace", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.ArcFurnaceMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.ResonanzObserverMenu, BlockPos>> RESONANZ_OBSERVER =
            MENUS.register("resonanz_observer", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.ResonanzObserverMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.ShelfMenu, BlockPos>> SHELF =
            MENUS.register("shelf", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.ShelfMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.CrateMenu, BlockPos>> CRATE =
            MENUS.register("crate", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.CrateMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.RadioTowerMenu, BlockPos>> RADIO_TOWER =
            MENUS.register("radio_tower", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.RadioTowerMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.GardenClocheMenu, BlockPos>> GARDEN_CLOCHE =
            MENUS.register("garden_cloche", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.GardenClocheMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.AssemblerMenu, BlockPos>> ASSEMBLER =
            MENUS.register("assembler", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.AssemblerMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.LogicUnitMenu, BlockPos>> LOGIC_UNIT =
            MENUS.register("logic_unit", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.LogicUnitMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.CircuitTableMenu, BlockPos>> CIRCUIT_TABLE =
            MENUS.register("circuit_table", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.CircuitTableMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.SorterMenu, BlockPos>> SORTER =
            MENUS.register("sorter", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.SorterMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.FluidSorterMenu, BlockPos>> FLUID_SORTER =
            MENUS.register("fluid_sorter", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.FluidSorterMenu::new, BlockPos.STREAM_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.ItemBatcherMenu, BlockPos>> ITEM_BATCHER =
            MENUS.register("item_batcher", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.ItemBatcherMenu::new, BlockPos.STREAM_CODEC));

    /** O tambor do revólver, aberto pela mão que o segura. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.RevolverMenu, net.minecraft.world.InteractionHand>> REVOLVER =
            MENUS.register("revolver", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.RevolverMenu::new,
                    net.industrialnexus.steelworks.menu.RevolverMenu.HAND_CODEC));

    /** O kit de manutenção, aberto pela mão que o segura. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.MaintenanceKitMenu, net.minecraft.world.InteractionHand>> MAINTENANCE_KIT =
            MENUS.register("maintenance_kit", () -> new ExtendedMenuType<>(net.industrialnexus.steelworks.menu.MaintenanceKitMenu::new,
                    net.industrialnexus.steelworks.menu.RevolverMenu.HAND_CODEC));
    /** Fatia 8n: a caixa de ferramentas aberta da mão e posta. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.ToolboxMenu, net.minecraft.world.InteractionHand>> TOOLBOX =
            MENUS.register("toolbox", () -> new ExtendedMenuType<net.industrialnexus.steelworks.menu.ToolboxMenu, net.minecraft.world.InteractionHand>(
                    net.industrialnexus.steelworks.menu.ToolboxMenu::new, net.industrialnexus.steelworks.menu.RevolverMenu.HAND_CODEC));
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.ToolboxMenu, BlockPos>> TOOLBOX_BLOCK =
            MENUS.register("toolbox_block", () -> new ExtendedMenuType<net.industrialnexus.steelworks.menu.ToolboxMenu, BlockPos>(
                    net.industrialnexus.steelworks.menu.ToolboxMenu::new, BlockPos.STREAM_CODEC));
    /** Fatia 8o: a tela da torreta de balas. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.TurretMenu.Gun, BlockPos>> TURRET_GUN =
            MENUS.register("turret_gun", () -> new ExtendedMenuType<net.industrialnexus.steelworks.menu.TurretMenu.Gun, BlockPos>(
                    net.industrialnexus.steelworks.menu.TurretMenu.Gun::new, BlockPos.STREAM_CODEC));
    /** Fatia 8p: a tela da torreta lança-químicos. */
    public static final RegistryObject<ExtendedMenuType<net.industrialnexus.steelworks.menu.TurretMenu.Chem, BlockPos>> TURRET_CHEM =
            MENUS.register("turret_chem", () -> new ExtendedMenuType<net.industrialnexus.steelworks.menu.TurretMenu.Chem, BlockPos>(
                    net.industrialnexus.steelworks.menu.TurretMenu.Chem::new, BlockPos.STREAM_CODEC));

    private SWMenus() {}
}
