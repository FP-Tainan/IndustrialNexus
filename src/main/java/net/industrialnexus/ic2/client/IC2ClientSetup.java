package net.industrialnexus.ic2.client;

import net.fabricmc.api.ClientModInitializer;
import net.industrialnexus.ic2.client.screen.MachineScreen;
import net.industrialnexus.ic2.registry.IC2Menus;
import net.minecraft.client.gui.screens.MenuScreens;

public class IC2ClientSetup implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        net.industrialnexus.nexus.client.ClientRegistries.menu(IC2Menus.MACHINE.get(), MachineScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(IC2Menus.CROPNALYZER.get(), net.industrialnexus.ic2.client.screen.CropnalyzerScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(IC2Menus.METER.get(), net.industrialnexus.ic2.client.screen.MeterScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(IC2Menus.BOX.get(), net.industrialnexus.ic2.client.screen.BoxScreen::new);
        net.industrialnexus.nexus.client.ClientRegistries.menu(IC2Menus.INDUSTRIAL_WORKBENCH.get(), net.industrialnexus.ic2.client.screen.IndustrialWorkbenchScreen::new);
        ArmorClient.init();
        MagnetizerClient.init();
        net.industrialnexus.ic2.item.GuideBookItem.opener = () -> {
            net.minecraft.client.gui.screens.Screen guide = new net.industrialnexus.nexus.client.GuideBookScreen();
            net.minecraft.client.Minecraft.getInstance().setScreenAndShow(guide);
        };
        // as estruturas em 3D do livro-guia, desenhadas numa textura à parte como o boneco do inventário
        net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry.register(
                context -> new net.industrialnexus.nexus.client.guide.StructureRenderer(context.minecraft()));
        net.industrialnexus.nexus.client.ClientRegistries.blockEntity(
                net.industrialnexus.ic2.registry.IC2BlockEntities.MACHINE.get(), RotorRenderer::new);
        // estrutura do forno de coque (IC2: addInformation)
        // tanque quebrado: fluido guardado no item
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            net.industrialnexus.ic2.fluid.StoredFluid stored = stack.get(net.industrialnexus.ic2.registry.IC2Components.STORED_FLUID.get());
            if (stored != null && !stored.variant().isBlank()) {
                lines.add(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes.getName(stored.variant()).copy()
                        .append(": " + stored.amount() * 1000 / net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET + " CL")
                        .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (stack.is(net.industrialnexus.ic2.registry.IC2AutoItems.COKE_KILN.get())) {
                for (int line = 1; line <= 3; line++) {
                    lines.add(net.minecraft.network.chat.Component.translatable("tooltip.industrialnexus.coke_kiln." + line)
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            }
        });

        // armazenamentos desmontados mostram a energia guardada no item
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            Long stored = stack.get(net.industrialnexus.energy.content.CEComponents.STORED_ENERGY.get());
            if (stored != null && !(stack.getItem() instanceof net.industrialnexus.energy.content.item.EnergyItem)) {
                lines.add(net.minecraft.network.chat.Component.translatableWithFallback("tooltip.industrialnexus.stored_energy",
                                "Stored energy: %s", net.industrialnexus.energy.api.EnergyUnits.formatEnergy(stored))
                        .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });

        // fluidos do IC2 no mundo: textura parada e escorrendo, translúcidas
        for (net.industrialnexus.ic2.fluid.IC2Fluids.Entry entry : net.industrialnexus.ic2.fluid.IC2Fluids.all()) {
            // o biodiesel de alto cetano usa as texturas do biodiesel, como no IE
            String texture = entry == net.industrialnexus.ic2.fluid.IC2Fluids.HIGH_POWER_BIODIESEL ? "biodiesel" : entry.name();
            net.minecraft.resources.Identifier still = net.minecraft.resources.Identifier.fromNamespaceAndPath(
                    net.industrialnexus.ic2.IC2Reborn.MODID, "block/fluid/" + texture + "_still");
            net.minecraft.resources.Identifier flow = net.minecraft.resources.Identifier.fromNamespaceAndPath(
                    net.industrialnexus.ic2.IC2Reborn.MODID, "block/fluid/" + texture + "_flow");
            net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry.register(entry.fluid(),
                    new net.minecraft.client.renderer.block.FluidModel.Unbaked(
                            new net.minecraft.client.resources.model.sprite.Material(still, true),
                            new net.minecraft.client.resources.model.sprite.Material(flow, true), null, null));
        }
    }
}
