package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity;
import net.industrialnexus.steelworks.menu.AssemblerMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/**
 * Tela da montadora ({@code AssemblerScreen} do IE), de 230×218: debaixo de cada molde, o botão que o limpa e, com a
 * casa de saída vazia, o que ele faz, apagado; ao lado, a energia, os três tanques e o botão do uso recursivo dos
 * ingredientes. Desvio: no IE a sombra por cima do resultado apagado tem a largura errada (some na primeira casa e passa
 * da terceira); aqui cobre a casa.
 */
public class AssemblerScreen extends SWScreen<AssemblerMenu> {
    private static final Identifier TANK_OVERLAY = Steelworks.id("textures/gui/steelworks/sprites/assembler/tank_overlay.png");
    private static final Identifier CLEAR = Steelworks.id("textures/gui/steelworks/sprites/assembler/clear.png");
    private static final Identifier CLEAR_HOVERED = Steelworks.id("textures/gui/steelworks/sprites/assembler/clear_hovered.png");
    private static final Identifier RECURSIVE = Steelworks.id("textures/gui/steelworks/sprites/assembler/recursive.png");
    private static final Identifier NO_RECURSIVE = Steelworks.id("textures/gui/steelworks/sprites/assembler/no_recursive.png");
    private static final int WIDTH = 230, HEIGHT = 218, FULL_WIDTH = 176;
    private static final int[][] TANKS = {{204, 13}, {182, 70}, {204, 70}};
    private static final int TANK_W = 16, TANK_H = 46;
    private static final int ENERGY_X = 187, ENERGY_Y = 13, ENERGY_W = 7, ENERGY_H = 46;
    private static final int RECURSIVE_X = 162, RECURSIVE_Y = 69, RECURSIVE_SIZE = 16;
    private static final int CLEAR_Y = 67, CLEAR_SIZE = 10;
    private static final int OUTPUT_Y = 64;
    private static final int CAPACITY = (int) (AssemblerBlockEntity.CAPACITY / Voltages.energy(1));
    private static final int TANK_MB = (int) (AssemblerBlockEntity.TANK * 1000 / FluidConstants.BUCKET);

    public AssemblerScreen(AssemblerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "assembler", WIDTH, HEIGHT);
        this.inventoryLabelY = 127;
    }

    private static int clearX(int pattern) {
        return 11 + pattern * 59;
    }

    private static int outputX(int pattern) {
        return 27 + pattern * 58;
    }

    private FluidVariant fluid(int tank) {
        int id = this.menu.fluid(tank);
        if (id < 0) return FluidVariant.blank();
        Fluid fluid = BuiltInRegistries.FLUID.byId(id);
        return fluid == null ? FluidVariant.blank() : FluidVariant.of(fluid);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        // a base desenha só os 176 da esquerda; o painel dos tanques fica além
        blit(graphics, this.texture, FULL_WIDTH, 0, FULL_WIDTH, 0, WIDTH - FULL_WIDTH, HEIGHT, 256, 256);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        for (int tank = 0; tank < 3; tank++) {
            int x = TANKS[tank][0], y = TANKS[tank][1];
            FluidVariant fluid = fluid(tank);
            drawFluid(graphics, fluid, x, y, TANK_W, TANK_H, (double) this.menu.amount(tank) / TANK_MB);
            blit(graphics, TANK_OVERLAY, x - 2, y - 2, 0, 0, 20, 50, 20, 50);
            if (isHovering(x, y, TANK_W, TANK_H, mouseX, mouseY)) {
                Component name = fluid.isBlank() ? Component.translatable("gui.industrialnexus.steelworks.empty") : FluidVariantAttributes.getName(fluid);
                graphics.setComponentTooltipForNextFrame(this.font, List.of(name,
                        Component.translatable("gui.industrialnexus.steelworks.fluid_amount", this.menu.amount(tank), TANK_MB)), mouseX, mouseY);
            }
        }
        int stored = (int) (ENERGY_H * Math.clamp((float) this.menu.energy() / CAPACITY, 0.0F, 1.0F));
        graphics.fillGradient(this.leftPos + ENERGY_X, this.topPos + ENERGY_Y + ENERGY_H - stored, this.leftPos + ENERGY_X + ENERGY_W,
                this.topPos + ENERGY_Y + ENERGY_H, 0xFFB51500, 0xFF600B00);
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.translatable("gui.industrialnexus.steelworks.flux", this.menu.energy(), CAPACITY)), mouseX, mouseY);
        }
        boolean recursive = this.menu.recursive();
        blit(graphics, recursive ? RECURSIVE : NO_RECURSIVE, RECURSIVE_X, RECURSIVE_Y, 0, 0, RECURSIVE_SIZE, RECURSIVE_SIZE, RECURSIVE_SIZE, RECURSIVE_SIZE);
        if (isHovering(RECURSIVE_X, RECURSIVE_Y, RECURSIVE_SIZE, RECURSIVE_SIZE, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(Component.translatable(
                    "gui.industrialnexus.steelworks.assembler." + (recursive ? "recursive" : "non_recursive"))), mouseX, mouseY);
        }
        boolean ghosts = false;
        for (int pattern = 0; pattern < AssemblerBlockEntity.PATTERNS; pattern++) {
            boolean hover = isHovering(clearX(pattern), CLEAR_Y, CLEAR_SIZE, CLEAR_SIZE, mouseX, mouseY);
            blit(graphics, hover ? CLEAR_HOVERED : CLEAR, clearX(pattern), CLEAR_Y, 0, 0, CLEAR_SIZE, CLEAR_SIZE, CLEAR_SIZE, CLEAR_SIZE);
            if (hover) {
                graphics.setComponentTooltipForNextFrame(this.font,
                        List.of(Component.translatable("gui.industrialnexus.steelworks.assembler.clear")), mouseX, mouseY);
            }
            ItemStack preview = this.menu.preview(pattern);
            if (this.menu.output(pattern).isEmpty() && !preview.isEmpty()) {
                // o resultado do molde, apagado, onde ele vai sair ({@code drawContainerBackgroundPre})
                graphics.item(preview, this.leftPos + outputX(pattern), this.topPos + OUTPUT_Y);
                graphics.itemDecorations(this.font, preview, this.leftPos + outputX(pattern), this.topPos + OUTPUT_Y,
                        net.minecraft.ChatFormatting.GRAY.toString() + preview.getCount());
                ghosts = true;
                if (isHovering(outputX(pattern), OUTPUT_Y, 16, 16, mouseX, mouseY)) graphics.setTooltipForNextFrame(this.font, preview, mouseX, mouseY);
            }
        }
        if (ghosts) {
            graphics.nextStratum();
            for (int pattern = 0; pattern < AssemblerBlockEntity.PATTERNS; pattern++) {
                if (!this.menu.output(pattern).isEmpty() || this.menu.preview(pattern).isEmpty()) continue;
                int x = this.leftPos + outputX(pattern), y = this.topPos + OUTPUT_Y;
                graphics.fill(x, y, x + 16, y + 16, 0x77444444);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (int pattern = 0; pattern < AssemblerBlockEntity.PATTERNS; pattern++) {
                if (isHovering(clearX(pattern), CLEAR_Y, CLEAR_SIZE, CLEAR_SIZE, event.x(), event.y())) return press(pattern);
            }
            if (isHovering(RECURSIVE_X, RECURSIVE_Y, RECURSIVE_SIZE, RECURSIVE_SIZE, event.x(), event.y())) return press(AssemblerMenu.BUTTON_RECURSIVE);
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean press(int button) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
        if (this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
        return true;
    }
}
