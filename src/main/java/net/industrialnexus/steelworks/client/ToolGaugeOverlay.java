package net.industrialnexus.steelworks.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.BuzzsawItem;
import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * O mostrador do tanque das ferramentas a diesel ({@code renderDrillOverlay} e {@code renderBuzzsawOverlay} do IE): no
 * canto de baixo, do lado da mão que segura, o ponteiro do combustível e, no quadro ao lado, a ponta ou a lâmina com o
 * desgaste dela.
 */
public final class ToolGaugeOverlay {
    private static final Identifier GAUGE = sprite("gauge_full_empty");
    private static final Identifier POINTER = sprite("gauge_pointer");
    private static final Identifier WITH_ITEM = sprite("gauge_with_item");

    private ToolGaugeOverlay() {}

    private static Identifier sprite(String name) {
        return Steelworks.id("textures/gui/steelworks/sprites/hud/" + name + ".png");
    }

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES, Steelworks.id("tool_gauge"), ToolGaugeOverlay::extract);
    }

    private static void extract(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            int capacity;
            ItemStack head;
            if (stack.getItem() instanceof net.industrialnexus.steelworks.item.RevolverItem) {
                // {@code renderRevolverOverlay}: o tambor pela metade, no canto da mão que segura
                HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
                float dx = arm == HumanoidArm.LEFT ? 48.0F : graphics.guiWidth() - 32 - 48;
                graphics.pose().pushMatrix();
                graphics.pose().translate(dx, graphics.guiHeight() - 64);
                graphics.pose().scale(0.5F, 0.5F);
                net.industrialnexus.steelworks.client.screen.RevolverScreen.drawExternalGUI(
                        net.industrialnexus.steelworks.item.RevolverItem.bullets(stack),
                        net.industrialnexus.steelworks.item.RevolverItem.bulletCount(stack), graphics, 0, 0);
                graphics.pose().popMatrix();
                continue;
            }
            if (stack.getItem() instanceof MiningDrillItem) {
                capacity = MiningDrillItem.capacity(stack);
                head = MiningDrillItem.head(stack);
            } else if (stack.getItem() instanceof BuzzsawItem) {
                capacity = BuzzsawItem.capacity(stack);
                head = BuzzsawItem.head(stack);
            } else {
                continue;
            }
            HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            int x = arm == HumanoidArm.LEFT ? 60 : graphics.guiWidth() - 16;
            draw(graphics, mc, x, graphics.guiHeight(), (int) (ItemFluidStorage.amount(stack) / MiningDrillItem.MB), capacity, head);
        }
    }

    /** {@code renderFluidTankOverlay}: o ponteiro vai de 83° (vazio) a −83° (cheio). */
    private static void draw(GuiGraphicsExtractor graphics, Minecraft mc, int x, int y, int amount, int capacity, ItemStack head) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.blit(GuiPipeline.TEXTURED, GAUGE, -24, -68, 0, 0, 31, 62, 31, 62);
        if (capacity > 0) {
            float angle = 83.0F - 166.0F * amount / capacity;
            graphics.pose().pushMatrix();
            graphics.pose().translate(-23.0F, -37.0F);
            graphics.pose().rotate(angle * (float) (Math.PI / 180.0));
            graphics.blit(GuiPipeline.TEXTURED, POINTER, 6, -2, 0, 0, 24, 4, 32, 7, 32, 7);
            graphics.pose().popMatrix();
            graphics.blit(GuiPipeline.TEXTURED, WITH_ITEM, -54, -73, 0, 0, 66, 72, 66, 72);
            if (!head.isEmpty()) {
                graphics.item(head, -51, -45);
                graphics.itemDecorations(mc.font, head, -51, -45);
            }
        }
        graphics.pose().popMatrix();
    }
}
