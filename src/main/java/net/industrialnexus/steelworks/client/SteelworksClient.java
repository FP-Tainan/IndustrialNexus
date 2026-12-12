package net.industrialnexus.steelworks.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.nexus.client.ClientRegistries;
import net.industrialnexus.steelworks.client.render.WorkbenchRenderer;
import net.industrialnexus.steelworks.client.screen.CraftingTableScreen;
import net.industrialnexus.steelworks.client.screen.WorkbenchScreen;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.network.BlueprintRecipesPayload;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.client.Minecraft;
import net.industrialnexus.steelworks.client.screen.AlloyKilnScreen;
import net.industrialnexus.steelworks.client.screen.CokeOvenScreen;
import net.industrialnexus.steelworks.client.render.ImprovedBlastFurnaceRenderer;
import net.industrialnexus.steelworks.client.render.PreheaterRenderer;
import net.industrialnexus.steelworks.client.render.WatermillRenderer;
import net.industrialnexus.steelworks.client.render.WindmillRenderer;
import net.industrialnexus.steelworks.client.screen.CrudeBlastFurnaceScreen;
import net.industrialnexus.steelworks.client.screen.ImprovedBlastFurnaceScreen;
import net.industrialnexus.steelworks.menu.CrudeBlastFurnaceMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWMenus;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.industrialnexus.steelworks.client.wire.ClientWires;
import net.industrialnexus.steelworks.client.wire.WireRenderer;
import net.industrialnexus.steelworks.network.WiresPayload;

/** Lado do cliente do Steelworks: as telas das estruturas, os renderizadores das malhas e os sons do pré-aquecedor e das rodas. */
public class SteelworksClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // fatia 8w: a poção líquida — as texturas do IE, tingidas pela cor da poção, e os efeitos na dica do fluido
        net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry.register(net.industrialnexus.steelworks.fluid.SWFluids.POTION.get(),
                new net.minecraft.client.renderer.block.FluidModel.Unbaked(
                        new net.minecraft.client.resources.model.sprite.Material(net.industrialnexus.steelworks.Steelworks.id("block/steelworks/fluid/potion_still"), true),
                        new net.minecraft.client.resources.model.sprite.Material(net.industrialnexus.steelworks.Steelworks.id("block/steelworks/fluid/potion_flow"), true),
                        null, null));
        net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering.register(net.industrialnexus.steelworks.fluid.SWFluids.POTION.get(),
                new net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRenderHandler() {
                    @Override
                    public int getColor(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant,
                                        net.minecraft.client.renderer.block.@org.jetbrains.annotations.Nullable BlockAndTintGetter view,
                                        net.minecraft.core.@org.jetbrains.annotations.Nullable BlockPos pos) {
                        net.minecraft.world.item.alchemy.PotionContents contents = variant.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
                        return contents == null ? 0xFF0000FF : 0xFF000000 | contents.getColor();
                    }

                    @Override
                    public void appendTooltip(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant, java.util.List<net.minecraft.network.chat.Component> tooltip,
                                              net.minecraft.world.item.TooltipFlag flag) {
                        net.industrialnexus.steelworks.fluid.PotionFluid.addInformation(variant, tooltip::add);
                    }
                });
        ClientRegistries.menu(SWMenus.COKE_OVEN.get(), CokeOvenScreen::new);
        ClientRegistries.menu(SWMenus.CRUDE_BLAST_FURNACE.get(), CrudeBlastFurnaceScreen<CrudeBlastFurnaceMenu>::new);
        ClientRegistries.menu(SWMenus.ALLOY_KILN.get(), AlloyKilnScreen::new);
        ClientRegistries.menu(SWMenus.IMPROVED_BLAST_FURNACE.get(), ImprovedBlastFurnaceScreen::new);
        ClientRegistries.blockEntity(SWBlockEntities.IMPROVED_BLAST_FURNACE.get(), ImprovedBlastFurnaceRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.CRUSHER.get(), net.industrialnexus.steelworks.client.render.CrusherRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.SHEETMETAL_TANK.get(), net.industrialnexus.steelworks.client.render.SheetmetalTankRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.SILO.get(), net.industrialnexus.steelworks.client.render.SiloRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.METAL_PRESS.get(), net.industrialnexus.steelworks.client.render.MetalPressRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.BOTTLING_MACHINE.get(), net.industrialnexus.steelworks.client.render.BottlingMachineRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.ARC_FURNACE.get(), net.industrialnexus.steelworks.client.render.ArcFurnaceRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.SAWMILL.get(), net.industrialnexus.steelworks.client.render.SawmillRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.LIGHTNING_ROD.get(), net.industrialnexus.steelworks.client.render.LightningRodRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.AUTOMATED_WORKBENCH.get(), net.industrialnexus.steelworks.client.render.AutomatedWorkbenchRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.SQUEEZER.get(),
                context -> new net.industrialnexus.steelworks.client.render.FluidProcessRenderer<>(context, "squeezer", "squeezer_piston"));
        ClientRegistries.blockEntity(SWBlockEntities.FERMENTER.get(),
                context -> new net.industrialnexus.steelworks.client.render.FluidProcessRenderer<>(context, "fermenter", null));
        ClientRegistries.blockEntity(SWBlockEntities.REFINERY.get(),
                context -> new net.industrialnexus.steelworks.client.render.FluidProcessRenderer<>(context, "refinery", null));
        ClientRegistries.blockEntity(SWBlockEntities.ASSEMBLER.get(),
                context -> new net.industrialnexus.steelworks.client.render.FluidProcessRenderer<>(context, "assembler", null));
        ClientRegistries.blockEntity(SWBlockEntities.DIESEL_GENERATOR.get(), net.industrialnexus.steelworks.client.render.DieselGeneratorRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.MIXER.get(), net.industrialnexus.steelworks.client.render.MixerRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.BLAST_FURNACE_PREHEATER.get(), PreheaterRenderer::new);
        ClientRegistries.menu(SWMenus.ENGINEERS_CRAFTING_TABLE.get(), CraftingTableScreen::new);
        ClientRegistries.menu(SWMenus.WORKBENCH.get(), WorkbenchScreen::new);
        ClientRegistries.menu(SWMenus.AUTOMATED_WORKBENCH.get(), net.industrialnexus.steelworks.client.screen.AutomatedWorkbenchScreen::new);
        ClientRegistries.menu(SWMenus.SQUEEZER.get(), (net.industrialnexus.steelworks.menu.SqueezerMenu menu, net.minecraft.world.entity.player.Inventory inventory,
                net.minecraft.network.chat.Component title) -> new net.industrialnexus.steelworks.client.screen.FluidProcessScreen<>(menu, inventory, title, "squeezer"));
        ClientRegistries.menu(SWMenus.REFINERY.get(), net.industrialnexus.steelworks.client.screen.RefineryScreen::new);
        ClientRegistries.menu(SWMenus.MIXER.get(), net.industrialnexus.steelworks.client.screen.MixerScreen::new);
        ClientRegistries.menu(SWMenus.ARC_FURNACE.get(), net.industrialnexus.steelworks.client.screen.ArcFurnaceScreen::new);
        ClientRegistries.menu(SWMenus.ASSEMBLER.get(), net.industrialnexus.steelworks.client.screen.AssemblerScreen::new);
        ClientRegistries.menu(SWMenus.RESONANZ_OBSERVER.get(), net.industrialnexus.steelworks.client.screen.ResonanzObserverScreen::new);
        ClientRegistries.blockEntity(SWBlockEntities.RESONANZ_OBSERVER.get(), net.industrialnexus.steelworks.client.render.ResonanzObserverRenderer::new);
        // fatia 7ao: as tiras da cortina na cor dela ({@code getRenderColour}: faixa 1)
        net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(
                (net.minecraft.client.color.block.BlockTintSource) state -> -1,
                new net.minecraft.client.color.block.BlockTintSource() {
                    @Override
                    public int color(net.minecraft.world.level.block.state.BlockState state) {
                        return -1;
                    }

                    @Override
                    public int colorInWorld(net.minecraft.world.level.block.state.BlockState state,
                                            net.minecraft.client.renderer.block.BlockAndTintGetter level, net.minecraft.core.BlockPos pos) {
                        return level.getBlockEntity(pos) instanceof net.industrialnexus.steelworks.block.entity.StripCurtainBlockEntity curtain
                                ? 0xFF000000 | curtain.colour() : -1;
                    }
                }), net.industrialnexus.steelworks.registry.SWBlocks.STRIP_CURTAIN.get());
        // fatia 7bl: as faixas tingidas das esteiras, na cor do bloco-entidade ({@code Utils.vec4fFromDye} do IE)
        for (net.minecraft.world.level.block.Block conveyor : java.util.List.of(net.industrialnexus.steelworks.registry.SWBlocks.CONVEYOR_BASIC.get(),
                net.industrialnexus.steelworks.registry.SWBlocks.CONVEYOR_REDSTONE.get(), net.industrialnexus.steelworks.registry.SWBlocks.CONVEYOR_DROPPER.get(),
                net.industrialnexus.steelworks.registry.SWBlocks.CONVEYOR_VERTICAL.get(), net.industrialnexus.steelworks.registry.SWBlocks.CONVEYOR_SPLITTER.get(),
                net.industrialnexus.steelworks.registry.SWBlocks.CONVEYOR_EXTRACT.get())) {
            net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(new net.minecraft.client.color.block.BlockTintSource() {
                @Override
                public int color(net.minecraft.world.level.block.state.BlockState state) {
                    return -1;
                }

                @Override
                public int colorInWorld(net.minecraft.world.level.block.state.BlockState state,
                                        net.minecraft.client.renderer.block.BlockAndTintGetter level, net.minecraft.core.BlockPos pos) {
                    return level.getBlockEntity(pos) instanceof net.industrialnexus.steelworks.block.conveyor.ConveyorBlockEntity belt && belt.dye() != null
                            ? 0xFF000000 | net.industrialnexus.steelworks.wire.ChannelColors.diffuse(belt.dye()) : -1;
                }
            }), conveyor);
        }
        // fatia 7ad: a faixa da grade das passarelas de metal, na cor de texto da tinta ({@code getRenderColour} do IE)
        for (net.minecraft.world.level.block.Block catwalk : java.util.List.of(net.industrialnexus.steelworks.registry.SWBlocks.STEEL_CATWALK.get(), net.industrialnexus.steelworks.registry.SWBlocks.STEEL_CATWALK_STAIRS.get(),
                net.industrialnexus.steelworks.registry.SWBlocks.ALUMINUM_CATWALK.get(), net.industrialnexus.steelworks.registry.SWBlocks.ALUMINUM_CATWALK_STAIRS.get())) {
            net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(
                    (net.minecraft.client.color.block.BlockTintSource) state -> -1, dyeTint(net.industrialnexus.steelworks.block.deco.CatwalkBlock.DYE)), catwalk);
        }
        // fatia 7ac: o caixote vestido e o disfarce
        CrateDisguiseClient.register();
        PowerpackClient.register();
        EarmuffsClient.register();
        // fatia 7ab: a tela do caixote
        ClientRegistries.menu(SWMenus.CRATE.get(), net.industrialnexus.steelworks.client.screen.CrateScreen::new);
        ClientRegistries.menu(SWMenus.SORTER.get(), net.industrialnexus.steelworks.client.screen.SorterScreen::new);
        ClientRegistries.menu(SWMenus.FLUID_SORTER.get(), net.industrialnexus.steelworks.client.screen.FluidSorterScreen::new);
        ClientRegistries.menu(SWMenus.ITEM_BATCHER.get(), net.industrialnexus.steelworks.client.screen.ItemBatcherScreen::new);
        // fatia 7aa: a torre de rádio (malha pelo mestre), a tela e a lista das torres que ela ouve
        ClientRegistries.blockEntity(SWBlockEntities.RADIO_TOWER.get(), net.industrialnexus.steelworks.client.render.RadioTowerRenderer::new);
        // fatia 7af: o isolador de passagem (as três casas, desenhadas pelo block entity)
        ClientRegistries.blockEntity(SWBlockEntities.FEEDTHROUGH.get(), net.industrialnexus.steelworks.client.render.FeedthroughRenderer::new);
        // fatia 7ag: os carrinhos com caixote e barril, desenhados como o carrinho com baú, com o bloco dentro
        for (var cart : java.util.List.of(net.industrialnexus.steelworks.registry.SWEntities.MINECART_WOODEN_CRATE.get(),
                net.industrialnexus.steelworks.registry.SWEntities.MINECART_REINFORCED_CRATE.get(),
                net.industrialnexus.steelworks.registry.SWEntities.MINECART_WOODEN_BARREL.get(),
                net.industrialnexus.steelworks.registry.SWEntities.MINECART_METAL_BARREL.get())) {
            ClientRegistries.<net.minecraft.world.entity.vehicle.minecart.AbstractMinecart>entity(cart,
                    context -> new net.minecraft.client.renderer.entity.MinecartRenderer(context, net.minecraft.client.model.geom.ModelLayers.CHEST_MINECART));
        }
        // fatia 7be: o barril de pólvora aceso, desenhado como a TNT acesa (pisca e incha), com o bloco do barril
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.EXPLOSIVE.get(), net.minecraft.client.renderer.entity.TntRenderer::new);
        // fatia 7ae: a estante de caixotes
        ClientRegistries.blockEntity(SWBlockEntities.SHELF.get(), net.industrialnexus.steelworks.client.render.ShelfRenderer::new);
        ClientRegistries.menu(SWMenus.SHELF.get(), net.industrialnexus.steelworks.client.screen.ShelfScreen::new);
        ClientRegistries.menu(SWMenus.RADIO_TOWER.get(), net.industrialnexus.steelworks.client.screen.RadioTowerScreen::new);
        ClientPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.RadioTowerNearbyPayload.TYPE, (payload, context) -> {
            if (context.player().containerMenu instanceof net.industrialnexus.steelworks.menu.RadioTowerMenu menu
                    && menu.containerId == payload.containerId()) menu.setNearby(payload.positions());
        });
        // a lista do observador ressonante chega à tela aberta
        ClientPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.ResonanzNearbyPayload.TYPE, (payload, context) -> {
            if (context.player().containerMenu instanceof net.industrialnexus.steelworks.menu.ResonanzObserverMenu menu
                    && menu.containerId == payload.containerId()) menu.setNearby(payload.entries());
        });
        ClientRegistries.menu(SWMenus.FERMENTER.get(), (net.industrialnexus.steelworks.menu.FermenterMenu menu, net.minecraft.world.entity.player.Inventory inventory,
                net.minecraft.network.chat.Component title) -> new net.industrialnexus.steelworks.client.screen.FluidProcessScreen<>(menu, inventory, title, "fermenter"));
        ClientRegistries.blockEntity(SWBlockEntities.WORKBENCH.get(), WorkbenchRenderer::new);
        // fatia 7y: a bancada de circuitos (a malha inteira pelo mestre) e as telas dela e da unidade lógica
        ClientRegistries.blockEntity(SWBlockEntities.CIRCUIT_TABLE.get(), net.industrialnexus.steelworks.client.render.CircuitTableRenderer::new);
        ClientRegistries.menu(SWMenus.CIRCUIT_TABLE.get(), net.industrialnexus.steelworks.client.screen.CircuitTableScreen::new);
        ClientRegistries.menu(SWMenus.LOGIC_UNIT.get(), net.industrialnexus.steelworks.client.screen.LogicUnitScreen::new);
        PreheaterSound.install();
        CrusherSound.install();
        FermenterSound.install();
        RefinerySound.install();
        DieselGeneratorSound.install();
        MixerSound.install();
        ArcFurnaceSound.install();
        AssemblerSound.install();
        ExcavatorSound.install();
        SawmillSound.install();
        ClientRegistries.blockEntity(SWBlockEntities.WATERMILL.get(), WatermillRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.WINDMILL.get(), WindmillRenderer::new);
        // veios minerais: a sonda, o testemunho posto, a coluna do item, a mira e as misturas do servidor
        ClientRegistries.blockEntity(SWBlockEntities.SAMPLE_DRILL.get(), net.industrialnexus.steelworks.client.render.SampleDrillRenderer::new);
        ClientRegistries.menu(SWMenus.GARDEN_CLOCHE.get(), net.industrialnexus.steelworks.client.screen.GardenClocheScreen::new);
        ClientRegistries.blockEntity(SWBlockEntities.GARDEN_CLOCHE.get(), net.industrialnexus.steelworks.client.render.GardenClocheRenderer::new);
        // fios de redstone: as faixas na cor do canal e a tela da chave de fenda
        net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(
                channelTint(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.CHANNEL)), net.industrialnexus.steelworks.registry.SWBlocks.CONNECTOR_REDSTONE.get());
        net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(
                channelTint(net.industrialnexus.steelworks.block.RedstoneProbeBlock.CHANNEL),
                channelTint(net.industrialnexus.steelworks.block.RedstoneProbeBlock.SENDING)), net.industrialnexus.steelworks.registry.SWBlocks.CONNECTOR_PROBE.get());
        net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(
                channelTint(net.industrialnexus.steelworks.block.RedstoneConnectorBlock.CHANNEL)), net.industrialnexus.steelworks.registry.SWBlocks.REDSTONE_TIMER.get());
        net.industrialnexus.steelworks.block.RedstoneConnectorBlock.configScreen = entity -> {
            net.minecraft.network.chat.Component name = entity.getBlockState().getBlock().getName();
            net.minecraft.client.Minecraft.getInstance().setScreenAndShow(switch (entity) {
                case net.industrialnexus.steelworks.block.entity.RedstoneProbeBlockEntity probe -> new net.industrialnexus.steelworks.client.screen.RedstoneProbeScreen(probe, name);
                case net.industrialnexus.steelworks.block.entity.RedstoneStateCellBlockEntity cell -> new net.industrialnexus.steelworks.client.screen.RedstoneStateCellScreen(cell, name);
                case net.industrialnexus.steelworks.block.entity.RedstoneTimerBlockEntity timer -> new net.industrialnexus.steelworks.client.screen.RedstoneTimerScreen(timer, name);
                default -> new net.industrialnexus.steelworks.client.screen.RedstoneConnectorScreen(entity, name);
            });
        };
        net.industrialnexus.steelworks.block.MachineInterfaceBlock.configScreen = entity -> net.minecraft.client.Minecraft.getInstance().setScreenAndShow(
                new net.industrialnexus.steelworks.client.screen.MachineInterfaceScreen(entity, entity.getBlockState().getBlock().getName()));
        net.industrialnexus.steelworks.block.RedstoneSwitchboardBlock.configScreen = board -> net.minecraft.client.Minecraft.getInstance().setScreenAndShow(
                new net.industrialnexus.steelworks.client.screen.RedstoneSwitchboardScreen(board, board.getBlockState().getBlock().getName()));
        // sirene: a tela da chave de fenda e as faces inclinadas das cornetas
        net.industrialnexus.steelworks.block.SirenBlock.configScreen = siren -> net.minecraft.client.Minecraft.getInstance().setScreenAndShow(
                new net.industrialnexus.steelworks.client.screen.SirenScreen(siren, siren.getBlockState().getBlock().getName()));
        ClientRegistries.blockEntity(SWBlockEntities.SIREN.get(), net.industrialnexus.steelworks.client.render.SirenRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.ELECTRIC_LANTERN.get(), net.industrialnexus.steelworks.client.render.ElectricLanternRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.FLOODLIGHT.get(), net.industrialnexus.steelworks.client.render.FloodlightRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.RAZOR_WIRE.get(), net.industrialnexus.steelworks.client.render.RazorWireRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.STRUCTURAL_ARM.get(), net.industrialnexus.steelworks.client.render.StructuralArmRenderer::new);
        // fatia 7bk: o balão, com os panos tingidos
        ClientRegistries.blockEntity(SWBlockEntities.BALLOON.get(), net.industrialnexus.steelworks.client.render.BalloonRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.TESLA_COIL.get(), net.industrialnexus.steelworks.client.render.TeslaCoilRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.TeslaZapPayload.TYPE, (payload, context) -> {
            if (context.player().level().getBlockEntity(payload.pos()) instanceof net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity coil) {
                coil.receive(payload, context.player().getRandom());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.ClocheRecipesPayload.TYPE, (payload, context) -> {
            SWRecipes.CLOCHE.accept(payload.recipes());
            SWRecipes.FERTILIZER.accept(payload.fertilizers());
        });
        ClientRegistries.blockEntity(SWBlockEntities.EXCAVATOR.get(),
                context -> new net.industrialnexus.steelworks.client.render.FluidProcessRenderer<>(context, "excavator", null));
        ClientRegistries.blockEntity(SWBlockEntities.BUCKET_WHEEL.get(), net.industrialnexus.steelworks.client.render.BucketWheelRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.CORESAMPLE.get(), net.industrialnexus.steelworks.client.render.CoresampleRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.CHARGING_STATION.get(), net.industrialnexus.steelworks.client.render.ChargingStationRenderer::new);
        // a tampa das esteiras (fatia 7bm), no bloco e no item
        ClientRegistries.blockEntity(SWBlockEntities.CONVEYOR.get(), net.industrialnexus.steelworks.client.render.ConveyorCoverRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.CONVEYOR_SPLITTER.get(), net.industrialnexus.steelworks.client.render.ConveyorCoverRenderer::new);
        ClientRegistries.blockEntity(SWBlockEntities.CONVEYOR_EXTRACT.get(), net.industrialnexus.steelworks.client.render.ConveyorCoverRenderer::new);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("conveyor_cover"), net.industrialnexus.steelworks.client.render.ConveyorCoverItemRenderer.Unbaked.CODEC);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("coresample"), net.industrialnexus.steelworks.client.render.CoresampleItemRenderer.Unbaked.CODEC);
        // itens de malha do IE (estação de carga, sirene): as faces inclinadas por cima do modelo de bloco
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("obj_sloped"), net.industrialnexus.steelworks.client.render.ObjSlopedItemRenderer.Unbaked.CODEC);
        // fatia 8c: a furadeira, que precisa saber quem a segura para girar a ponta, e o barulho do motor
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("mining_drill_parts"), net.industrialnexus.steelworks.client.render.MiningDrillRenderer.Unbaked.CODEC);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.ItemModel.Unbaked>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_MODEL_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("mining_drill"), net.industrialnexus.steelworks.client.render.MiningDrillRenderer.ItemModelUnbaked.MAP_CODEC);
        // fatia 8e: a serra circular, a rodinha que troca a lâmina e o mostrador do tanque
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("buzzsaw_parts"), net.industrialnexus.steelworks.client.render.BuzzsawRenderer.Unbaked.CODEC);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.ItemModel.Unbaked>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_MODEL_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("buzzsaw"), net.industrialnexus.steelworks.client.render.BuzzsawRenderer.ItemModelUnbaked.MAP_CODEC);
        // fatia 8f: o revólver (o modelo sabe quem segura para abrir a armação), o tiro, o tambor aberto e a dica
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("revolver_parts"), net.industrialnexus.steelworks.client.render.RevolverRenderer.Unbaked.CODEC);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.ItemModel.Unbaked>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_MODEL_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("revolver"), net.industrialnexus.steelworks.client.render.RevolverRenderer.ItemModelUnbaked.MAP_CODEC);
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.REVOLVER_SHOT.get(),
                net.industrialnexus.steelworks.client.render.RevolverShotRenderer::new);
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.REVOLVER_SHOT_FLARE.get(),
                net.industrialnexus.steelworks.client.render.RevolverShotRenderer::new);
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.REVOLVER_SHOT_HOMING.get(),
                net.industrialnexus.steelworks.client.render.RevolverShotRenderer::new);
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.WOLFPACK_SHOT.get(),
                net.industrialnexus.steelworks.client.render.RevolverShotRenderer::new);
        ClientRegistries.menu(SWMenus.REVOLVER.get(), net.industrialnexus.steelworks.client.screen.RevolverScreen::new);
        // fatia 8h: o canhão elétrico (some pela luneta), a vareta em voo e o disco de serra
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("railgun_parts"), net.industrialnexus.steelworks.client.render.RailgunRenderer.Unbaked.CODEC);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.ItemModel.Unbaked>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_MODEL_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("railgun"), net.industrialnexus.steelworks.client.render.RailgunRenderer.ItemModelUnbaked.MAP_CODEC);
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.RAILGUN_SHOT.get(),
                net.industrialnexus.steelworks.client.render.RailgunShotRenderer::new);
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.SAWBLADE.get(),
                net.industrialnexus.steelworks.client.render.SawbladeShotRenderer::new);
        // fatia 8i: o lança-químicos, a gota em voo e o modelo de malha do concreto projetado
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("chemthrower_parts"), net.industrialnexus.steelworks.client.render.ChemthrowerRenderer.Unbaked.CODEC);
        // fatia 8t: o modelo do item, que sabe quem o segura (os ajustes na mão do Baluarte)
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.ItemModel.Unbaked>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_MODEL_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("chemthrower"), net.industrialnexus.steelworks.client.render.ChemthrowerRenderer.ItemModelUnbaked.MAP_CODEC);
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.CHEMTHROWER_SHOT.get(),
                net.industrialnexus.steelworks.client.render.ChemthrowerShotRenderer::new);
        // fatia 8k: o escudo de placas pesadas, que precisa saber quem o segura para a pose de aparar
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("shield_parts"), net.industrialnexus.steelworks.client.render.ShieldRenderer.Unbaked.CODEC);
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.ItemModel.Unbaked>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_MODEL_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("shield"), net.industrialnexus.steelworks.client.render.ShieldRenderer.ItemModelUnbaked.MAP_CODEC);
        // fatia 8m: o kit de manutenção, a lâmpada fluorescente na mão e posta
        ClientRegistries.menu(SWMenus.MAINTENANCE_KIT.get(), net.industrialnexus.steelworks.client.screen.MaintenanceKitScreen::new);
        // fatia 8n: a caixa de ferramentas, da mão e posta
        ClientRegistries.menu(SWMenus.TOOLBOX.get(), net.industrialnexus.steelworks.client.screen.ToolboxScreen::new);
        ClientRegistries.menu(SWMenus.TOOLBOX_BLOCK.get(), net.industrialnexus.steelworks.client.screen.ToolboxScreen::new);
        // fatia 8o: a torreta de balas (o canhão gira no renderizador) e a lista de nomes que chega à tela aberta
        ClientRegistries.blockEntity(SWBlockEntities.TURRET_GUN.get(), net.industrialnexus.steelworks.client.render.TurretRenderer::new);
        ClientRegistries.menu(SWMenus.TURRET_GUN.get(), net.industrialnexus.steelworks.client.screen.TurretScreen.Gun::new);
        ClientRegistries.blockEntity(SWBlockEntities.TURRET_CHEM.get(), net.industrialnexus.steelworks.client.render.TurretRenderer::new);
        ClientRegistries.menu(SWMenus.TURRET_CHEM.get(), net.industrialnexus.steelworks.client.screen.TurretScreen.Chem::new);
        ClientPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.TurretTargetsPayload.TYPE, (payload, context) -> {
            if (context.player().containerMenu instanceof net.industrialnexus.steelworks.menu.TurretMenu menu
                    && menu.containerId == payload.containerId()) menu.setTargets(payload.targets());
        });
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("fluorescent_tube"), net.industrialnexus.steelworks.client.render.FluorescentTubeRenderer.Unbaked.CODEC);
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.FLUORESCENT_TUBE.get(),
                net.industrialnexus.steelworks.client.render.FluorescentTubeEntityRenderer::new);
        // fatia 8s: o Fuzileiro
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.FUSILIER.get(),
                net.industrialnexus.steelworks.client.render.FusilierRenderer::new);
        // fatia 8t: o Comando e o Baluarte (com o molde próprio, de armadura)
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(net.industrialnexus.steelworks.client.render.BulwarkRenderer.LAYER,
                net.industrialnexus.steelworks.client.render.BulwarkRenderer::createBodyLayer);
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.COMMANDO.get(),
                net.industrialnexus.steelworks.client.render.CommandoRenderer::new);
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.BULWARK.get(),
                net.industrialnexus.steelworks.client.render.BulwarkRenderer::new);
        // fatia 8l: a mochila acumuladora
        net.minecraft.core.Registry.register(
                (net.minecraft.core.WritableRegistry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<?>>>)
                        net.minecraft.client.core.registries.BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                net.industrialnexus.steelworks.Steelworks.id("powerpack"), net.industrialnexus.steelworks.client.render.PowerpackRenderer.Unbaked.CODEC);
        // fatia 8j: o gancho, invisível, com o som dele, os fios do cliente e a sincronização do servidor
        ClientRegistries.entity(net.industrialnexus.steelworks.registry.SWEntities.SKYLINE_HOOK.get(),
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        SkyhookSound.install();
        net.industrialnexus.steelworks.entity.SkylineHook.clientConnections = point -> {
            java.util.List<net.industrialnexus.steelworks.wire.Connection> out = new java.util.ArrayList<>();
            for (net.industrialnexus.steelworks.wire.Connection connection : net.industrialnexus.steelworks.client.wire.ClientWires.all()) {
                if (connection.isEnd(point)) out.add(connection);
            }
            return out;
        };
        net.industrialnexus.steelworks.entity.SkylineHook.clientLater = task -> Minecraft.getInstance().schedule(task);
        ClientPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.SkyhookSyncPayload.TYPE, (payload, context) -> {
            if (context.player().level().getEntity(payload.entity()) instanceof net.industrialnexus.steelworks.entity.SkylineHook hook) {
                hook.setConnectionAndPos(payload.connection(), payload.start(), payload.linePos(), payload.speed());
            }
        });
        net.industrialnexus.steelworks.client.render.ObjBlockModel.register();
        net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback.EVENT.register(data ->
                data instanceof net.industrialnexus.steelworks.item.RevolverItem.Cylinder cylinder
                        ? new net.industrialnexus.steelworks.client.RevolverTooltip(cylinder) : null);
        ScrollwheelClient.register();
        ToolGaugeOverlay.register();
        NoisyToolSounds.register();
        net.industrialnexus.steelworks.item.CoresampleItem.clientLevel = () -> Minecraft.getInstance().level;
        CoresampleOverlay.register();
        TurntableOverlay.register();
        ClientPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.MineralsPayload.TYPE, (payload, context) -> {
            SWRecipes.MINERAL.accept(payload.minerals());
            net.industrialnexus.steelworks.client.render.CoresampleDrawing.clear();
        });
        MillSound.install();
        // receitas de planta do servidor (no mundo local já são as mesmas)
        ClientPlayNetworking.registerGlobalReceiver(BlueprintRecipesPayload.TYPE, (payload, context) -> {
            SWRecipes.BLUEPRINT.accept(payload.recipes());
            net.industrialnexus.steelworks.client.render.BlueprintDrawing.clear();
        });
        BlueprintItem.shiftDown = () -> Minecraft.getInstance().hasShiftDown();
        // os fios do mundo: chegam do servidor e são desenhados a cada quadro
        ClientPlayNetworking.registerGlobalReceiver(WiresPayload.TYPE, (payload, context) -> ClientWires.accept(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientWires.clear());
        WireRenderer.register();
    }

    /** A cor de texto da tinta guardada em {@code property}. */
    private static net.minecraft.client.color.block.BlockTintSource dyeTint(
            net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.item.DyeColor> property) {
        return new net.minecraft.client.color.block.BlockTintSource() {
            @Override
            public int color(net.minecraft.world.level.block.state.BlockState state) {
                return 0xFF000000 | net.industrialnexus.steelworks.wire.ChannelColors.text(state.getValue(property));
            }

            @Override
            public java.util.Set<net.minecraft.world.level.block.state.properties.Property<?>> relevantProperties() {
                return java.util.Set.of(property);
            }
        };
    }

    /** A faixa tingida com a cor de tinta do canal guardado em {@code property}. */
    private static net.minecraft.client.color.block.BlockTintSource channelTint(
            net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.item.DyeColor> property) {
        return new net.minecraft.client.color.block.BlockTintSource() {
            @Override
            public int color(net.minecraft.world.level.block.state.BlockState state) {
                return 0xFF000000 | net.industrialnexus.steelworks.wire.ChannelColors.diffuse(state.getValue(property));
            }

            @Override
            public java.util.Set<net.minecraft.world.level.block.state.properties.Property<?>> relevantProperties() {
                return java.util.Set.of(property);
            }
        };
    }
}
