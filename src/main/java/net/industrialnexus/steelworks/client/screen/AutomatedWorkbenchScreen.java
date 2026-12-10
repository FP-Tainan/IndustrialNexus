package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.menu.AutomatedWorkbenchMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * Tela da prancheta automática ({@code AutoWorkbenchScreen}): as receitas da planta viram botões com o item, três por
 * linha à direita da planta; o escolhido fica afundado, os outros escurecidos. A barra vermelha é a energia.
 */
public class AutomatedWorkbenchScreen extends SWScreen<AutomatedWorkbenchMenu> {
    private static final Identifier SQUARE_IN = Steelworks.id("textures/gui/steelworks/sprites/hud/square_in.png");
    private static final Identifier SQUARE_OUT = Steelworks.id("textures/gui/steelworks/sprites/hud/square_out.png");
    private static final int ENERGY_X = 80, ENERGY_Y = 36, ENERGY_W = 7, ENERGY_H = 46;
    private static final int CAPACITY = (int) (AutomatedWorkbenchBlockEntity.CAPACITY / Voltages.energy(1));

    public AutomatedWorkbenchScreen(AutomatedWorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "auto_workbench", 176, 184);
        this.inventoryLabelY = 93;
    }

    private List<SWRecipes.Blueprint> recipes() {
        return SWRecipes.Blueprint.of(this.menu.blueprint());
    }

    /** O canto do botão {@code i} de {@code count}, no fundo ({@code AutoWorkbenchScreen.init}). */
    private static int buttonX(int i) {
        return 121 + i % 3 * 18;
    }

    private static int buttonY(int i, int count) {
        int top = count > 6 ? 59 - (count - 3) / 3 * 18 : count > 3 ? 59 : 68;
        return top + i / 3 * 18;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        int stored = (int) (ENERGY_H * Math.clamp((float) this.menu.energy() / CAPACITY, 0.0F, 1.0F));
        graphics.fillGradient(this.leftPos + ENERGY_X, this.topPos + ENERGY_Y + ENERGY_H - stored, this.leftPos + ENERGY_X + ENERGY_W,
                this.topPos + ENERGY_Y + ENERGY_H, 0xFFB51500, 0xFF600B00);
        List<SWRecipes.Blueprint> recipes = recipes();
        for (int i = 0; i < recipes.size(); i++) {
            SWRecipes.Blueprint recipe = recipes.get(i);
            if (recipe.output().isEmpty()) continue;
            int x = buttonX(i), y = buttonY(i, recipes.size());
            boolean chosen = i == this.menu.selected();
            blit(graphics, chosen ? SQUARE_IN : SQUARE_OUT, x, y, 0, 0, 18, 18, 18, 18);
            graphics.fakeItem(recipe.output(), this.leftPos + x + 1, this.topPos + y + 1);
            if (!chosen) graphics.fill(this.leftPos + x + 1, this.topPos + y + 1, this.leftPos + x + 17, this.topPos + y + 17, 0x77444444);
            if (isHovering(x, y, 18, 18, mouseX, mouseY)) {
                graphics.setComponentTooltipForNextFrame(this.font, List.of(recipe.output().getHoverName()), mouseX, mouseY);
            }
        }
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.translatable("gui.industrialnexus.steelworks.flux", this.menu.energy(), CAPACITY)), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            List<SWRecipes.Blueprint> recipes = recipes();
            for (int i = 0; i < recipes.size(); i++) {
                if (recipes.get(i).output().isEmpty() || !isHovering(buttonX(i), buttonY(i, recipes.size()), 18, 18, event.x(), event.y())) continue;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, i);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
