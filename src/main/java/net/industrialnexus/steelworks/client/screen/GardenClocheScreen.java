package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity;
import net.industrialnexus.steelworks.menu.GardenClocheMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;

import java.text.DecimalFormat;
import java.util.List;

/**
 * Tela da redoma de cultivo ({@code ClocheScreen}): a seta do crescimento sobre o fundo ({@code drawContainerBackgroundPre},
 * que no IE vem logo depois da textura), o tanque com a régua, a barra verde do fertilizante dissolvido e a energia.
 */
public class GardenClocheScreen extends SWScreen<GardenClocheMenu> {
    private static final Identifier TANK_OVERLAY = Steelworks.id("textures/gui/steelworks/sprites/cloche/tank_overlay.png");
    private static final Identifier PROGRESS = Steelworks.id("textures/gui/steelworks/sprites/cloche/progress.png");
    private static final int TANK_X = 8, TANK_Y = 8, TANK_W = 16, TANK_H = 47;
    private static final int FERTILIZER_X = 30, FERTILIZER_Y = 22, FERTILIZER_W = 7, FERTILIZER_H = 47;
    private static final int ENERGY_X = 158, ENERGY_Y = 22, ENERGY_W = 7, ENERGY_H = 46;
    private static final int CAPACITY = (int) (GardenClocheBlockEntity.CAPACITY / Voltages.energy(1));
    private static final int TANK_MB = (int) (GardenClocheBlockEntity.TANK * 1000 / FluidConstants.BUCKET);

    public GardenClocheScreen(GardenClocheMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "cloche");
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
        float progress = this.menu.progress();
        if (progress > 0.0F) {
            int width = (int) Math.max(1.0F, progress * 12.0F);
            blit(graphics, PROGRESS, 101, 36, 0, 0, width, 12, 12, 12);
        }
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        FluidVariant fluid = fluid();
        drawFluid(graphics, fluid, TANK_X, TANK_Y, TANK_W, TANK_H, (double) this.menu.amount() / TANK_MB);
        blit(graphics, TANK_OVERLAY, TANK_X - 2, TANK_Y - 2, 0, 0, 20, 51, 20, 51);
        int stored = (int) (ENERGY_H * Math.clamp((float) this.menu.energy() / CAPACITY, 0.0F, 1.0F));
        graphics.fillGradient(this.leftPos + ENERGY_X, this.topPos + ENERGY_Y + ENERGY_H - stored, this.leftPos + ENERGY_X + ENERGY_W,
                this.topPos + ENERGY_Y + ENERGY_H, 0xFFB51500, 0xFF600B00);
        float dose = (float) this.menu.fertilizerAmount() / GardenClocheBlockEntity.FERTILIZER_TICKS;
        int fertilizer = (int) (FERTILIZER_H * dose);
        graphics.fillGradient(this.leftPos + FERTILIZER_X, this.topPos + FERTILIZER_Y + FERTILIZER_H - fertilizer,
                this.leftPos + FERTILIZER_X + FERTILIZER_W, this.topPos + FERTILIZER_Y + FERTILIZER_H, 0xFF95ED00, 0xFF8A5A00);
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            Component name = fluid.isBlank() ? Component.translatable("gui.industrialnexus.steelworks.empty") : FluidVariantAttributes.getName(fluid);
            graphics.setComponentTooltipForNextFrame(this.font, List.of(name,
                    Component.translatable("gui.industrialnexus.steelworks.fluid_amount", this.menu.amount(), TANK_MB)), mouseX, mouseY);
        }
        if (isHovering(FERTILIZER_X, FERTILIZER_Y, FERTILIZER_W, FERTILIZER_H, mouseX, mouseY)) {
            DecimalFormat format = new DecimalFormat("0.00");
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.translatable("gui.industrialnexus.steelworks.fertilizer_amount", format.format(dose)),
                    Component.translatable("gui.industrialnexus.steelworks.growth_modifier", format.format(this.menu.fertilizerMod()))),
                    mouseX, mouseY);
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.translatable("gui.industrialnexus.steelworks.flux", this.menu.energy(), CAPACITY)), mouseX, mouseY);
        }
    }
}
