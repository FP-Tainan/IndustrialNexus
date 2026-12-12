package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.MixerBlockEntity;
import net.industrialnexus.steelworks.menu.MixerMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/**
 * Tela do misturador ({@code MixerScreen} do IE): ao lado de cada casa presa, a barrinha do que falta do processo; o
 * tanque com os fluidos em camadas, o de baixo embaixo; o botão de saída e a barra de energia.
 */
public class MixerScreen extends SWScreen<MixerMenu> {
    private static final Identifier PROGRESS = Steelworks.id("textures/gui/steelworks/sprites/mixer/progress.png");
    private static final Identifier OUTPUT_BOTTOM = Steelworks.id("textures/gui/steelworks/sprites/mixer/output_bottom.png");
    private static final Identifier OUTPUT_ALL = Steelworks.id("textures/gui/steelworks/sprites/mixer/output_all.png");
    private static final int TANK_X = 76, TANK_Y = 11, TANK_W = 58, TANK_H = 47;
    private static final int BUTTON_X = 106, BUTTON_Y = 61, BUTTON_W = 30, BUTTON_H = 16;
    private static final int ENERGY_X = 158, ENERGY_Y = 22, ENERGY_W = 7, ENERGY_H = 46;
    private static final int CAPACITY = (int) (MixerBlockEntity.CAPACITY / Voltages.energy(1));
    private static final int TANK_MB = (int) (MixerBlockEntity.TANK * 1000 / FluidConstants.BUCKET);

    public MixerScreen(MixerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "mixer", 176, 167);
        this.inventoryLabelY = this.imageHeight - 91;
    }

    /**
     * O fluido {@code index}: o número vem pela tela; os componentes (qual poção é), do tanque que o misturador manda ao
     * cliente, quando ele bate com a tela.
     */
    private FluidVariant fluid(int index) {
        Fluid fluid = BuiltInRegistries.FLUID.byId(this.menu.fluid(index));
        if (fluid == null) return FluidVariant.blank();
        if (Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getBlockEntity(this.menu.pos()) instanceof MixerBlockEntity mixer) {
            List<net.industrialnexus.steelworks.fluid.MultiFluidTank.Entry> entries = mixer.tank().fluids();
            if (index < entries.size() && entries.get(index).variant().isOf(fluid)) return entries.get(index).variant();
        }
        return FluidVariant.of(fluid);
    }

    /** {@code drawContainerBackgroundPre}, que no IE vem logo depois do fundo: a barrinha do que falta ao lado de cada casa presa. */
    private void drawProgress(GuiGraphicsExtractor graphics) {
        for (int slot = 0; slot < MixerBlockEntity.SLOTS; slot++) {
            int progress = this.menu.progress(slot);
            if (progress < 0) continue;
            int h = (int) Math.max(1.0F, progress / 1000.0F * 16.0F);
            blit(graphics, PROGRESS, 24 + slot % 2 * 21, 7 + slot / 2 * 18 + (16 - h), 0, 16 - h, 2, h, 3, 16);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        drawProgress(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        // MultitankArea: do último (embaixo) para o primeiro, cada um da altura da sua parte
        int types = this.menu.types(), upToNow = 0, lastY = 0;
        Component hovered = null;
        FluidVariant hoveredFluid = FluidVariant.blank();
        int hoveredAmount = 0;
        int relative = this.topPos + TANK_Y + TANK_H - mouseY;
        for (int i = types - 1; i >= 0; i--) {
            int amount = this.menu.amount(i);
            if (amount <= 0) continue;
            upToNow += amount;
            int newY = (int) ((float) TANK_H * upToNow / TANK_MB);
            FluidVariant fluid = fluid(i);
            if (newY > lastY) drawFluid(graphics, fluid, TANK_X, TANK_Y + TANK_H - newY, TANK_W, newY - lastY, 1.0);
            if (relative >= lastY && relative < newY) {
                hovered = fluid.isBlank() ? null : FluidVariantAttributes.getName(fluid);
                hoveredFluid = fluid;
                hoveredAmount = amount;
            }
            lastY = newY;
        }
        if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            List<Component> tooltip = new java.util.ArrayList<>();
            if (types == 0) {
                tooltip.add(Component.translatable("gui.industrialnexus.steelworks.empty"));
            } else if (hovered != null) {
                // FluidInfoArea.fillTooltip: o nome, os efeitos da poção e a quantidade
                tooltip.add(hovered);
                net.industrialnexus.steelworks.fluid.PotionFluid.addInformation(hoveredFluid, tooltip::add);
                tooltip.add(Component.translatable("gui.industrialnexus.steelworks.fluid_amount", hoveredAmount, TANK_MB));
            }
            if (!tooltip.isEmpty()) graphics.setComponentTooltipForNextFrame(this.font, tooltip, mouseX, mouseY);
        }
        blit(graphics, this.menu.outputAll() ? OUTPUT_ALL : OUTPUT_BOTTOM, BUTTON_X, BUTTON_Y, 0, 0, BUTTON_W, BUTTON_H, BUTTON_W, BUTTON_H);
        if (isHovering(BUTTON_X, BUTTON_Y, BUTTON_W, BUTTON_H, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(Component.translatable(
                    "gui.industrialnexus.steelworks.mixer.output_" + (this.menu.outputAll() ? "all" : "single"))), mouseX, mouseY);
        }
        int stored = (int) (ENERGY_H * Math.clamp((float) this.menu.energy() / CAPACITY, 0.0F, 1.0F));
        graphics.fillGradient(this.leftPos + ENERGY_X, this.topPos + ENERGY_Y + ENERGY_H - stored, this.leftPos + ENERGY_X + ENERGY_W,
                this.topPos + ENERGY_Y + ENERGY_H, 0xFFB51500, 0xFF600B00);
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.translatable("gui.industrialnexus.steelworks.flux", this.menu.energy(), CAPACITY)), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && isHovering(BUTTON_X, BUTTON_Y, BUTTON_W, BUTTON_H, event.x(), event.y())) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, MixerBlockEntity.BUTTON_OUTPUT_ALL);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
}
