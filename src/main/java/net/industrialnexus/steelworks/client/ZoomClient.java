package net.industrialnexus.steelworks.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.tool.ZoomTool;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A luneta ({@code ZoomHandler} e os ganchos do {@code ClientEventHandler} do IE): com uma ferramenta que mira na mão,
 * a tecla do zoom (de fábrica, o botão do meio do mouse, como no IE) liga e desliga; ligada, o campo de visão vira o
 * degrau escolhido, o mouse fica mais lento na mesma conta, a rodinha passa pelos degraus e a cruz da mira dá lugar à
 * luneta, com a régua dos degraus à direita.
 */
public final class ZoomClient {
    private static final Identifier SCOPE = sprite("scope");
    private static final Identifier GAUGE = sprite("gauge_vertical");
    private static final Identifier STEP = sprite("gauge_vertical_step");
    private static final Identifier POINTER = sprite("gauge_vertical_pointer");

    private static KeyMapping zoomKey;
    /** {@code isZooming} e {@code fovZoom}. */
    private static boolean zooming;
    private static float fovZoom = 1.0F;

    private ZoomClient() {}

    private static Identifier sprite(String name) {
        return Steelworks.id("textures/gui/steelworks/sprites/hud/" + name + ".png");
    }

    public static void register(KeyMapping.Category category) {
        zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.industrialnexus.zoom", InputConstants.Type.MOUSE, 2, category));
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            // um clique por tique, como no IE
            if (minecraft.player != null && zoomKey.consumeClick()) toggle(minecraft.player);
        });
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> new HudElement() {
            @Override
            public void update(DeltaTracker tracker) {
                original.update(tracker);
            }

            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics) {
                Player player = Minecraft.getInstance().player;
                float[] steps = zooming && player != null ? heldSteps(player) : null;
                if (steps != null && steps.length > 1) drawScope(graphics, steps);
                else original.extractRenderState(graphics);
            }
        });
    }

    public static boolean zooming() {
        return zooming;
    }

    public static float fovZoom() {
        return fovZoom;
    }

    /** A tecla: a primeira mão com ferramenta que mira liga ou desliga, e ao ligar o zoom pula para o degrau mais perto. */
    public static void toggle(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof ZoomTool tool && tool.canZoom(held, player)) {
                zooming = !zooming;
                if (zooming) {
                    float[] steps = tool.zoomSteps(held, player);
                    if (steps != null && steps.length > 0) fovZoom = steps[currentStep(steps)];
                }
                return;
            }
        }
    }

    /** Os degraus da primeira mão com ferramenta que mira; {@code null} sem nenhuma. */
    public static float @Nullable [] heldSteps(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof ZoomTool tool && tool.canZoom(held, player)) return tool.zoomSteps(held, player);
        }
        return null;
    }

    /** {@code getCurrentZoomStep}: o degrau mais perto do zoom de agora. */
    public static int currentStep(float[] steps) {
        int step = -1;
        float dist = 0.0F;
        for (int i = 0; i < steps.length; i++) {
            if (step == -1 || Math.abs(steps[i] - fovZoom) < dist) {
                step = i;
                dist = Math.abs(steps[i] - fovZoom);
            }
        }
        return step;
    }

    /** {@code onFOVUpdate}: ligado, o campo de visão é o degrau; sem a ferramenta na mão, desliga. */
    public static float fovModifier(Player player, float original) {
        if (!zooming) return original;
        if (heldSteps(player) != null) return fovZoom;
        zooming = false;
        return original;
    }

    /** {@code onPlayerTurn}: fora da câmera cinematográfica, a sensibilidade cai com o zoom, na conta do IE. */
    public static double sensitivity(double original) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.smoothCamera || !zooming || minecraft.player == null || heldSteps(minecraft.player) == null) return original;
        double mod = 0.5 - 1.0 / (6.0 * original);
        double fovMod = 0.1 / fovZoom;
        return mod * original / fovMod;
    }

    /** {@code onMouseEvent}: ligado, a rodinha anda nos degraus (para cima aproxima) em vez de trocar de casa na barra. */
    public static boolean onScroll(double delta) {
        Minecraft minecraft = Minecraft.getInstance();
        // o gancho fica no ramo do jogo, sem tela aberta
        if (delta == 0.0 || minecraft.player == null || !zooming) return false;
        float[] steps = heldSteps(minecraft.player);
        if (steps == null || steps.length == 0) return false;
        int next = currentStep(steps) + (delta > 0.0 ? -1 : 1);
        if (next >= 0 && next < steps.length) fovZoom = steps[next];
        return true;
    }

    /**
     * {@code onRenderOverlayPre}: a luneta num quadrado do lado menor da tela, com preto nas sobras, e a régua dos degraus
     * com o ponteiro e o aumento escrito ao lado.
     */
    private static void drawScope(GuiGraphicsExtractor graphics, float[] steps) {
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        int resMin = Math.min(width, height);
        float offsetX = Math.round((width - resMin) / 2.0F);
        float offsetY = Math.round((height - resMin) / 2.0F);
        if (resMin == width) {
            graphics.fill(0, 0, width, (int) offsetY + 1, 0xFF000000);
            graphics.fill(0, (int) offsetY + resMin, width, (int) (offsetY + resMin + offsetY + 1.0F), 0xFF000000);
        } else {
            graphics.fill(0, 0, (int) offsetX + 1, height, 0xFF000000);
            graphics.fill((int) offsetX + resMin, 0, (int) (offsetX + resMin + offsetX + 1.0F), height, 0xFF000000);
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(offsetX, offsetY);
        stretch(graphics, SCOPE, resMin, resMin, 256, 256);
        graphics.pose().translate(0.8515625F * resMin, 0.25F * resMin);
        stretch(graphics, GAUGE, Math.round(0.09375F * resMin), Math.round(0.5F * resMin), 24, 128);
        float stepLength = 118.0F / steps.length;
        float stepOffset = (stepLength - 7.0F) / 2.0F;
        graphics.pose().translate(0.01953125F * resMin, (5.0F + stepOffset) / 256.0F * resMin);
        int innerWidth = Math.round(0.0546875F * resMin);
        int innerHeight = Math.round(0.02734375F * resMin);
        for (int i = 0; i < steps.length; i++) {
            stretch(graphics, STEP, innerWidth, innerHeight, 14, 7);
            graphics.pose().translate(0.0F, stepLength / 256.0F * resMin);
        }
        int current = currentStep(steps);
        graphics.pose().translate(0.0F, -0.4609375F * resMin);
        graphics.pose().translate(0.0F, current * stepLength / 256.0F * resMin);
        stretch(graphics, POINTER, innerWidth, innerHeight, 14, 7);
        graphics.pose().translate(0.0625F * resMin, 0.00390625F * resMin);
        graphics.text(Minecraft.getInstance().font, 1.0F / steps[current] + "x", 0, 0, 0xFFFFFFFF, false);
        graphics.pose().popMatrix();
    }

    /** {@code blitSprite} esticado: a figura inteira no tamanho pedido. */
    private static void stretch(GuiGraphicsExtractor graphics, Identifier texture, int w, int h, int texW, int texH) {
        graphics.blit(GuiPipeline.TEXTURED, texture, 0, 0, 0.0F, 0.0F, w, h, texW, texH, texW, texH);
    }
}
