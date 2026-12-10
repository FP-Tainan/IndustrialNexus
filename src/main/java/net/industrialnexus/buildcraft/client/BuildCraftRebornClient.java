package net.industrialnexus.buildcraft.client;

import net.industrialnexus.buildcraft.client.render.EngineRenderer;
import net.industrialnexus.buildcraft.client.render.MarkerRenderer;
import net.industrialnexus.buildcraft.client.render.PipeItemRenderer;
import net.industrialnexus.buildcraft.client.render.QuarryRenderer;
import net.industrialnexus.buildcraft.client.render.TankRenderer;
import net.industrialnexus.buildcraft.client.screen.AutoWorkbenchScreen;
import net.industrialnexus.buildcraft.client.screen.ListScreen;
import net.industrialnexus.buildcraft.client.screen.PipeFilterScreen;
import net.industrialnexus.buildcraft.client.screen.StirlingEngineScreen;
import net.industrialnexus.buildcraft.registry.BCBlockEntities;
import net.industrialnexus.buildcraft.registry.BCMenus;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

/** Registros do lado do cliente: telas, renderizadores e cores. */
public final class BuildCraftRebornClient implements ClientModInitializer {
    @Override
    @SuppressWarnings("deprecation")
    public void onInitializeClient() {
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.LIST.get(), ListScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.STIRLING_ENGINE.get(), StirlingEngineScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.AUTO_WORKBENCH.get(), AutoWorkbenchScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.PIPE_FILTER.get(), PipeFilterScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.COMBUSTION_ENGINE.get(), net.industrialnexus.buildcraft.client.screen.CombustionEngineScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.ASSEMBLY_TABLE.get(), net.industrialnexus.buildcraft.client.screen.AssemblyTableScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.ADVANCED_CRAFTING_TABLE.get(), net.industrialnexus.buildcraft.client.screen.AdvancedCraftingTableScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.FILLER.get(), net.industrialnexus.buildcraft.client.screen.FillerScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.GATE.get(), net.industrialnexus.buildcraft.client.screen.GateScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.ARCHITECT_TABLE.get(), net.industrialnexus.buildcraft.client.screen.ArchitectTableScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.BUILDER.get(), net.industrialnexus.buildcraft.client.screen.BuilderScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.LIBRARY.get(), net.industrialnexus.buildcraft.client.screen.LibraryScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.DIAMOND_WOOD_PIPE.get(), net.industrialnexus.buildcraft.client.screen.DiamondWoodPipeScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.EMZULI_PIPE.get(), net.industrialnexus.buildcraft.client.screen.EmzuliPipeScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.FILTERED_BUFFER.get(), net.industrialnexus.buildcraft.client.screen.FilteredBufferScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(BCMenus.REPLACER.get(), net.industrialnexus.buildcraft.client.screen.ReplacerScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(BCBlockEntities.ARCHITECT_TABLE.get(), net.industrialnexus.buildcraft.client.render.AreaRenderer::new);
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(BCBlockEntities.BUILDER.get(), net.industrialnexus.buildcraft.client.render.AreaRenderer::new);
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(BCBlockEntities.MARKER.get(), MarkerRenderer::new);
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(BCBlockEntities.ENGINE.get(), EngineRenderer::new);
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(BCBlockEntities.TANK.get(), TankRenderer::new);
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(BCBlockEntities.QUARRY.get(), QuarryRenderer::new);
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(BCBlockEntities.PIPE.get(), PipeItemRenderer::new);
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(BCBlockEntities.FLUID_PIPE.get(), net.industrialnexus.buildcraft.client.render.FluidPipeRenderer::new);
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(BCBlockEntities.DISTILLER.get(), net.industrialnexus.buildcraft.client.render.DistillerRenderer::new);
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(BCBlockEntities.LASER.get(), net.industrialnexus.buildcraft.client.render.LaserBeamRenderer::new);

        // fluidos do petróleo no mundo: texturas geradas por cor (parada e escorrendo)
        for (net.industrialnexus.buildcraft.energy.fluid.BCFluids.Entry entry : net.industrialnexus.buildcraft.energy.fluid.BCFluids.all()) {
            net.minecraft.resources.Identifier still = net.industrialnexus.buildcraft.BuildCraftReborn.id("block/fluid/" + entry.name() + "_still");
            net.minecraft.resources.Identifier flow = net.industrialnexus.buildcraft.BuildCraftReborn.id("block/fluid/" + entry.name() + "_flow");
            net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry.register(entry.fluid(),
                    new net.minecraft.client.renderer.block.FluidModel.Unbaked(
                            new net.minecraft.client.resources.model.sprite.Material(still, true),
                            new net.minecraft.client.resources.model.sprite.Material(flow, true), null, null));
        }
    }
}
