package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity;
import net.industrialnexus.steelworks.menu.FluidSorterMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/**
 * Tela do roteador de fluidos ({@code FluidSorterScreen} do IE): o mesmo fundo do roteador de itens, com o fluido de
 * cada filtro pintado na casa e, sobre cada lado, um botão só, o dos componentes.
 */
public class FluidSorterScreen extends SWScreen<FluidSorterMenu> {
    private static final int HEIGHT = 244, BUTTON = 18;
    private static final int SIDE_LETTER_COLOR = 0xAACCCCCC;
    private static final Identifier ON = Steelworks.id("textures/gui/steelworks/sprites/sorter/components.png");
    private static final Identifier OFF = Steelworks.id("textures/gui/steelworks/sprites/sorter/no_components.png");

    public FluidSorterScreen(FluidSorterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "sorter", 176, HEIGHT);
        this.inventoryLabelY = HEIGHT - 91;
    }

    private static int slotX(int side, int i) {
        return 4 + side / 2 * 58 + (i < 3 ? i * 18 : (i > 4 ? (i - 5) * 18 : (i == 3 ? 0 : 36)));
    }

    private static int slotY(int side, int i) {
        return 22 + side % 2 * 76 + (i < 3 ? 0 : (i > 4 ? 36 : 18));
    }

    private static int buttonX(int side) {
        return 21 + side / 2 * 58;
    }

    private static int buttonY(int side) {
        return 3 + side % 2 * 76;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        Minecraft minecraft = Minecraft.getInstance();
        for (int side = 0; side < 6; side++) {
            for (int i = 0; i < FluidSorterBlockEntity.FILTER_SLOTS_PER_SIDE; i++) {
                Fluid fluid = this.menu.filter(side * FluidSorterBlockEntity.FILTER_SLOTS_PER_SIDE + i);
                if (fluid == null) continue;
                FluidVariant variant = synced(side * FluidSorterBlockEntity.FILTER_SLOTS_PER_SIDE + i, fluid);
                TextureAtlasSprite sprite = minecraft.getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState()).stillMaterial().sprite();
                graphics.blitSprite(GuiPipeline.TEXTURED, sprite, this.leftPos + slotX(side, i), this.topPos + slotY(side, i), 16, 16,
                        0xFF000000 | FluidVariantRendering.getColor(variant));
                if (isHovering(slotX(side, i), slotY(side, i), 16, 16, mouseX, mouseY)) {
                    graphics.setComponentTooltipForNextFrame(this.font, List.of(FluidVariantAttributes.getName(variant)), mouseX, mouseY);
                }
            }
        }
        for (Direction direction : Direction.values()) {
            int side = direction.get3DDataValue();
            String letter = Component.translatable("gui.industrialnexus.steelworks.side." + direction.getName()).getString().substring(0, 1);
            graphics.text(this.font, letter, this.leftPos + 30 + side / 2 * 58 - this.font.width(letter) / 2, this.topPos + 44 + side % 2 * 76,
                    SIDE_LETTER_COLOR, true);
            blit(graphics, this.menu.sortWithComponents(direction) ? ON : OFF, buttonX(side), buttonY(side), 0, 0, BUTTON, BUTTON, BUTTON, BUTTON);
            if (isHovering(buttonX(side), buttonY(side), BUTTON, BUTTON, mouseX, mouseY)) {
                graphics.setComponentTooltipForNextFrame(this.font, List.of(
                        Component.translatable("gui.industrialnexus.steelworks.sorter.filter.components"),
                        Component.translatable("gui.industrialnexus.steelworks.fluid_sorter.components.desc").withStyle(ChatFormatting.GRAY)),
                        mouseX, mouseY);
            }
        }
    }

    /** O filtro com os componentes, do roteador que o cliente recebeu; sem ele, só o fluido. */
    private FluidVariant synced(int slot, Fluid fluid) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getBlockEntity(this.menu.pos()) instanceof FluidSorterBlockEntity sorter) {
            FluidVariant variant = sorter.filter(slot);
            if (variant.isOf(fluid)) return variant;
        }
        return FluidVariant.of(fluid);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (int side = 0; side < 6; side++) {
                if (isHovering(buttonX(side), buttonY(side), BUTTON, BUTTON, event.x(), event.y())) {
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
                    return press(FluidSorterMenu.BUTTON_COMPONENTS + side);
                }
            }
        }
        // a casa de filtro pega o fluido do que se segura, com qualquer botão ({@code mouseClicked} do IE)
        for (int side = 0; side < 6; side++) {
            for (int i = 0; i < FluidSorterBlockEntity.FILTER_SLOTS_PER_SIDE; i++) {
                if (isHovering(slotX(side, i), slotY(side, i), 16, 16, event.x(), event.y())) {
                    return press(side * FluidSorterBlockEntity.FILTER_SLOTS_PER_SIDE + i);
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean press(int button) {
        if (this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
        return true;
    }
}
