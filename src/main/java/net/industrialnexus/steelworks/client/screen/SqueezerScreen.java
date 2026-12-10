package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity;
import net.industrialnexus.steelworks.menu.SqueezerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/** Tela da espremedora ({@code SqueezerScreen}): o tanque com a régua por cima e a barra vermelha da energia. */
public class SqueezerScreen extends SWScreen<SqueezerMenu> {
    private static final Identifier TANK_OVERLAY = Steelworks.id("textures/gui/steelworks/sprites/squeezer/tank_overlay.png");
    private static final int TANK_X = 112, TANK_Y = 21, TANK_W = 16, TANK_H = 47;
    private static final int ENERGY_X = 158, ENERGY_Y = 22, ENERGY_W = 7, ENERGY_H = 46;
    private static final int CAPACITY = (int) (SqueezerBlockEntity.CAPACITY / Voltages.energy(1));
    private static final int TANK_MB = (int) (SqueezerBlockEntity.TANK * 1000 / net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET);

    public SqueezerScreen(SqueezerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "squeezer");
    }

    private FluidVariant fluid() {
        int id = this.menu.fluid();
        if (id < 0) return FluidVariant.blank();
        Fluid fluid = BuiltInRegistries.FLUID.byId(id);
        return fluid == null ? FluidVariant.blank() : FluidVariant.of(fluid);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        FluidVariant fluid = fluid();
        drawFluid(graphics, fluid, TANK_X, TANK_Y, TANK_W, TANK_H, (double) this.menu.amount() / TANK_MB);
        blit(graphics, TANK_OVERLAY, TANK_X - 2, TANK_Y - 2, 0, 0, 20, 51, 20, 51);
        int stored = (int) (ENERGY_H * Math.clamp((float) this.menu.energy() / CAPACITY, 0.0F, 1.0F));
        graphics.fillGradient(this.leftPos + ENERGY_X, this.topPos + ENERGY_Y + ENERGY_H - stored, this.leftPos + ENERGY_X + ENERGY_W,
                this.topPos + ENERGY_Y + ENERGY_H, 0xFFB51500, 0xFF600B00);
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            Component name = fluid.isBlank() ? Component.translatable("gui.industrialnexus.steelworks.empty") : FluidVariantAttributes.getName(fluid);
            graphics.setComponentTooltipForNextFrame(this.font, List.of(name,
                    Component.translatable("gui.industrialnexus.steelworks.fluid_amount", this.menu.amount(), TANK_MB)), mouseX, mouseY);
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.translatable("gui.industrialnexus.steelworks.flux", this.menu.energy(), CAPACITY)), mouseX, mouseY);
        }
    }
}
