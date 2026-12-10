package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.CokeOvenBlockEntity;
import net.industrialnexus.steelworks.menu.CokeOvenMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/** Tela da coqueria ({@code CokeOvenScreen}): chama que diminui com o lote e o tanque de creosoto. */
public class CokeOvenScreen extends SWScreen<CokeOvenMenu> {
    private static final Identifier FLAME = Steelworks.id("textures/gui/steelworks/sprites/coke_oven/flame.png");
    private static final Identifier TANK_OVERLAY = Steelworks.id("textures/gui/steelworks/sprites/coke_oven/tank_overlay.png");
    private static final int TANK_X = 129;
    private static final int TANK_Y = 20;
    private static final int TANK_W = 16;
    private static final int TANK_H = 47;

    public CokeOvenScreen(CokeOvenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "coke_oven");
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int processMax = this.menu.processMax();
        int process = this.menu.process();
        if (processMax > 0 && process > 0) {
            int h = (int) (12.0F * process / processMax);
            blit(graphics, FLAME, 59, 37 + 12 - h, 0, 12 - h, 9, h, 9, 12);
        }
        int creosote = this.menu.creosote();
        drawFluid(graphics, FluidVariant.of(IC2Fluids.CREOSOTE.fluid()), TANK_X, TANK_Y, TANK_W, TANK_H,
                (double) creosote / CokeOvenBlockEntity.TANK_MB);
        blit(graphics, TANK_OVERLAY, TANK_X - 2, TANK_Y - 2, 0, 0, 20, 51, 20, 51);

        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            Component content = creosote <= 0 ? Component.translatable("gui.industrialnexus.tank.empty")
                    : FluidVariantAttributes.getName(FluidVariant.of(IC2Fluids.CREOSOTE.fluid())).copy()
                    .append(": " + creosote + " / " + CokeOvenBlockEntity.TANK_MB + " CL");
            graphics.setComponentTooltipForNextFrame(this.font, List.of(content), mouseX, mouseY);
        }
    }
}
