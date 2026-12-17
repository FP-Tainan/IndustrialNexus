package net.industrialnexus.machines.client.screen;

import net.industrialnexus.energy.api.EnergyUnits;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.menu.MachineMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela genérica das máquinas, desenhada por código (sem as texturas da TeslaCoreLib): painel, slots tingidos com a
 * cor do inventário, tanques 18×54, barra de energia e de trabalho à esquerda e a aba de addons à direita.
 */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int TEXT = 0xFF404040;
    private static final int BAR_X = 8;
    private static final int BAR_Y = 25;
    private static final int BAR_WIDTH = 10;
    private static final int BAR_HEIGHT = 54;
    private static final int WORK_X = 20;
    private static final int TANK_WIDTH = 18;
    private static final int TANK_HEIGHT = 54;

    private final List<Button> buttons = new ArrayList<>();

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, MachineMenu.WIDTH + (menu.machine().addons().getContainerSize() > 0 ? 30 : 0),
                menu.machine().gui().background() != null ? menu.machine().gui().background().height()
                        : MachineMenu.HEIGHT + menu.machine().gui().extraHeight());
    }

    private MachineBlockEntity machine() {
        return this.menu.machine();
    }

    @Override
    protected void init() {
        super.init();
        this.buttons.clear();
        for (MachineGui.Button definition : machine().gui().buttons()) {
            Button button = Button.builder(definition.label().apply(this.menu),
                            pressed -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, definition.id()))
                    .bounds(this.leftPos + definition.x(), this.topPos + definition.y(), definition.width(), definition.height())
                    .build();
            this.buttons.add(button);
            addRenderableWidget(button);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float partialTick = graphics.partialTicks();
        List<MachineGui.Button> definitions = machine().gui().buttons();
        for (int i = 0; i < this.buttons.size() && i < definitions.size(); i++) {
            this.buttons.get(i).setMessage(definitions.get(i).label().apply(this.menu));
        }
        super.extractRenderState(graphics);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float partialTick = graphics.partialTicks();
        super.extractBackground(graphics);
        int x = this.leftPos;
        int y = this.topPos;
        MachineBlockEntity machine = machine();

        int extra = machine.gui().extraHeight();
        MachineGui.Background background = machine.gui().background();
        if (background != null) {
            net.minecraft.resources.Identifier sheet = net.minecraft.resources.Identifier.parse(background.texture());
            graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, sheet, x, y, 0, 0, background.width(), background.height(), 256, 256);
            MachineGui.Sprite sprite = machine.gui().progressSprite();
            if (sprite != null) {
                int filled = (int) Math.round(sprite.height() * Math.clamp(this.menu.value(MachineBlockEntity.DATA_WORK) / 1000.0, 0.0, 1.0));
                if (filled > 0) {
                    graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, sheet, x + sprite.x(), y + sprite.y() + sprite.height() - filled,
                            sprite.u(), sprite.v() + sprite.height() - filled, sprite.width(), filled, 256, 256);
                }
            }
        } else {
            panel(graphics, x, y, MachineMenu.WIDTH, MachineMenu.HEIGHT + extra);
        }
        for (MachineGui.Rect rect : machine.gui().rects()) {
            graphics.fill(x + rect.x(), y + rect.y(), x + rect.x() + rect.width(), y + rect.y() + rect.height(), rect.color());
        }
        MachineGui.Rect progress = machine.gui().progress();
        if (progress != null) {
            bar(graphics, x + progress.x(), y + progress.y(), progress.width(), progress.height(),
                    this.menu.value(MachineBlockEntity.DATA_WORK) / 1000.0, 0xFF30C030);
        }
        int addons = machine.addons().getContainerSize();
        if (addons > 0) {
            panel(graphics, x + MachineMenu.WIDTH - 3, y + MachineMenu.ADDON_Y - 5, 33, addons * 18 + 10);
            for (int slot = 0; slot < addons; slot++) {
                slot(graphics, x + MachineMenu.ADDON_X - 1, y + MachineMenu.ADDON_Y - 1 + slot * 18, 0);
            }
        }

        for (MachineInventory inventory : background != null ? machine.inventories().stream().filter(MachineInventory::framed).toList() : machine.inventories()) {
            int tint = net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(inventory.color());
            for (int slot = 0; slot < inventory.size(); slot++) {
                slot(graphics, x + inventory.slotX(slot) - 1, y + inventory.slotY(slot) - 1, tint);
            }
        }
        for (int row = 0; row < 3 && background == null; row++) {
            for (int col = 0; col < 9; col++) slot(graphics, x + 7 + col * 18, y + MachineMenu.INVENTORY_Y + extra - 1 + row * 18, 0);
        }
        for (int col = 0; col < 9 && background == null; col++) slot(graphics, x + 7 + col * 18, y + MachineMenu.INVENTORY_Y + extra + 57, 0);

        if (machine.hasEnergy() && machine.gui().bars()) {
            int capacity = this.menu.value(MachineBlockEntity.DATA_CAPACITY);
            double ratio = capacity <= 0 ? 0 : (double) this.menu.value(MachineBlockEntity.DATA_ENERGY) / capacity;
            bar(graphics, x + BAR_X, y + BAR_Y, BAR_WIDTH, BAR_HEIGHT, ratio, 0xFFD02020);
            if (machine instanceof ElectricMachineBlockEntity) {
                bar(graphics, x + WORK_X, y + BAR_Y, 4, BAR_HEIGHT, this.menu.value(MachineBlockEntity.DATA_WORK) / 1000.0, 0xFF30C030);
            }
        }

        List<MachineTank> tanks = machine.tanks();
        for (int index = 0; index < tanks.size() && index < MachineBlockEntity.MAX_TANKS; index++) {
            MachineTank tank = tanks.get(index);
            int left = x + tank.x();
            int top = y + tank.y();
            frame(graphics, left, top, TANK_WIDTH, TANK_HEIGHT, net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(tank.color()));
            Fluid fluid = tankFluid(index);
            int capacity = this.menu.value(MachineBlockEntity.DATA_TANKS + index * 3 + 2);
            if (fluid != null && capacity > 0) {
                double ratio = (double) this.menu.value(MachineBlockEntity.DATA_TANKS + index * 3 + 1) / capacity;
                drawFluid(graphics, FluidVariant.of(fluid), left + 1, top + 1, TANK_WIDTH - 2, TANK_HEIGHT - 2, ratio);
            }
            for (int mark = 1; mark < 4; mark++) {
                graphics.fill(left + 1, top + 1 + mark * (TANK_HEIGHT - 2) / 4, left + 6, top + 2 + mark * (TANK_HEIGHT - 2) / 4, 0xAA000000);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        graphics.text(this.font, this.title, 8, 6, TEXT, false);
        graphics.text(this.font, this.playerInventoryTitle, 8, MachineMenu.INVENTORY_Y + machine().gui().extraHeight() - 11, TEXT, false);
        for (MachineGui.Text text : machine().gui().texts()) {
            graphics.text(this.font, text.text().apply(this.menu), text.x(), text.y(), 0xFF000000 | text.color(), false);
        }

        MachineBlockEntity machine = machine();
        if (machine.hasEnergy() && machine.gui().bars() && isHovering(BAR_X, BAR_Y, WORK_X + 4 - BAR_X, BAR_HEIGHT, mouseX, mouseY)) {
            long energy = this.menu.value(MachineBlockEntity.DATA_ENERGY) * (long) EnergyUnits.TICKS_PER_HOUR;
            long capacity = this.menu.value(MachineBlockEntity.DATA_CAPACITY) * (long) EnergyUnits.TICKS_PER_HOUR;
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.literal(EnergyUnits.formatEnergy(energy) + " / " + EnergyUnits.formatEnergy(capacity)),
                    Component.literal(EnergyUnits.formatPower(this.menu.value(MachineBlockEntity.DATA_POWER)))), mouseX, mouseY);
        }
        List<MachineTank> tanks = machine.tanks();
        for (int index = 0; index < tanks.size() && index < MachineBlockEntity.MAX_TANKS; index++) {
            MachineTank tank = tanks.get(index);
            if (!isHovering(tank.x(), tank.y(), TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) continue;
            Fluid fluid = tankFluid(index);
            Component name = fluid == null ? Component.translatable("gui.industrialnexus.empty")
                    : FluidVariantAttributes.getName(FluidVariant.of(fluid));
            int amount = this.menu.value(MachineBlockEntity.DATA_TANKS + index * 3 + 1);
            int capacity = this.menu.value(MachineBlockEntity.DATA_TANKS + index * 3 + 2);
            graphics.setComponentTooltipForNextFrame(this.font, List.of(name, Component.literal(amount + " / " + capacity + " CL")), mouseX, mouseY);
        }
    }

    private Fluid tankFluid(int index) {
        int id = this.menu.value(MachineBlockEntity.DATA_TANKS + index * 3);
        return id <= 0 ? null : BuiltInRegistries.FLUID.byId(id - 1);
    }

    /** Painel no estilo das telas do Minecraft: borda preta, luz em cima e à esquerda, sombra embaixo e à direita. */
    private static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + width - 3, y + 3, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 3, y + height - 3, 0xFFFFFFFF);
        graphics.fill(x + 3, y + height - 3, x + width - 1, y + height - 1, 0xFF555555);
        graphics.fill(x + width - 3, y + 3, x + width - 1, y + height - 1, 0xFF555555);
    }

    /** Moldura de slot 18×18; {@code tint} (cor do inventário) tinge o fundo. */
    private static void slot(GuiGraphicsExtractor graphics, int x, int y, int tint) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
        if (tint != 0) graphics.fill(x + 1, y + 1, x + 17, y + 17, (tint & 0xFFFFFF) | 0x50000000);
    }

    private static void frame(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int tint) {
        graphics.fill(x, y, x + width, y + height, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + width, y + height, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF2B2B2B);
        graphics.fill(x, y, x + width, y + 1, 0xFF000000 | (tint & 0xFFFFFF));
    }

    private static void bar(GuiGraphicsExtractor graphics, int x, int y, int width, int height, double ratio, int color) {
        frame(graphics, x, y, width, height, 0x373737);
        int filled = (int) Math.round((height - 2) * Math.clamp(ratio, 0.0, 1.0));
        if (filled > 0) graphics.fill(x + 1, y + height - 1 - filled, x + width - 1, y + height - 1, color);
    }

    /** Fluido subindo de baixo para cima, com a textura parada repetida e a cor do fluido. */
    private void drawFluid(GuiGraphicsExtractor graphics, FluidVariant variant, int left, int top, int width, int height, double ratio) {
        int fluidHeight = (int) Math.round(height * Math.clamp(ratio, 0.0, 1.0));
        if (variant.isBlank() || fluidHeight <= 0) return;
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                .get(variant.getFluid().defaultFluidState()).stillMaterial().sprite();
        IMFluids.Entry entry = IMFluids.of(variant.getFluid());
        int color = 0xFF000000 | (entry != null ? entry.kind().color : FluidVariantRendering.getColor(variant));
        int bottom = top + height;
        int fluidTop = bottom - fluidHeight;
        graphics.enableScissor(left, fluidTop, left + width, bottom);
        for (int tileY = bottom - width; tileY > fluidTop - width; tileY -= width) {
            graphics.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, sprite, left, tileY, width, width, color);
        }
        graphics.disableScissor();
    }
}
