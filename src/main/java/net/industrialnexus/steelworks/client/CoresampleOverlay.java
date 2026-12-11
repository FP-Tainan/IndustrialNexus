package net.industrialnexus.steelworks.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.CoresampleBlockEntity;
import net.industrialnexus.steelworks.item.CoresampleItem;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * O que aparece na mira ({@code BlockOverlayUtils} do IE): os veios de um testemunho posto, numa caixa de dica abaixo
 * da cruz; e, mirando um mapa numa moldura, os veios da marca de testemunho mais perto do ponto mirado.
 */
public final class CoresampleOverlay {
    private CoresampleOverlay() {
    }

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, Steelworks.id("coresample_overlay"), CoresampleOverlay::extract);
    }

    private static void extract(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockEntity(block.getBlockPos()) instanceof CoresampleBlockEntity sample) {
            List<Component> lines = new ArrayList<>();
            CoresampleItem.info(sample.sample(), lines::add, ChatFormatting.WHITE, mc.level, false, false);
            drawText(graphics, mc.font, lines);
        } else if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && mc.player.getMainHandItem().is(net.industrialnexus.steelworks.registry.SWItems.SCREWDRIVER.get())
                && mc.level.getBlockEntity(block.getBlockPos()) instanceof net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity connector) {
            // conectores de redstone com a chave de fenda na mão: o canal e o modo ({@code getOverlayText})
            drawText(graphics, mc.font, connector.overlay());
        } else if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && mc.player.getMainHandItem().is(net.industrialnexus.steelworks.registry.SWItems.SCREWDRIVER.get())
                && mc.level.getBlockEntity(block.getBlockPos()) instanceof net.industrialnexus.steelworks.block.entity.SirenBlockEntity siren) {
            // sirene com a chave de fenda na mão: o canal
            drawText(graphics, mc.font, siren.overlay());
        } else if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && mc.player.getMainHandItem().is(net.industrialnexus.steelworks.registry.SWItems.SCREWDRIVER.get())
                && mc.level.getBlockEntity(block.getBlockPos()) instanceof net.industrialnexus.steelworks.block.entity.RedstoneSwitchboardBlockEntity board) {
            // quadro de interruptores: em cima, qual borne é a entrada e qual a saída
            java.util.List<net.minecraft.network.chat.Component> lines = board.overlay(block.getLocation().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(block.getBlockPos())));
            if (!lines.isEmpty()) drawText(graphics, mc.font, lines);
        } else if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockEntity(block.getBlockPos()) instanceof net.industrialnexus.steelworks.block.entity.BlueprintShelfBlockEntity shelf
                && !shelf.overlay(block.getDirection(), block.getLocation().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(block.getBlockPos()))).isEmpty()) {
            // estante de plantas: a categoria da planta olhada ({@code getOverlayText})
            drawText(graphics, mc.font, shelf.overlay(block.getDirection(), block.getLocation().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(block.getBlockPos()))));
        } else if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockEntity(block.getBlockPos()) instanceof net.industrialnexus.steelworks.block.entity.CrateBlockEntity crate
                && crate.customName() != null) {
            // caixote com nome: o nome escrito na tela ({@code getOverlayText})
            drawText(graphics, mc.font, List.of(crate.customName()));
        } else if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockState(block.getBlockPos()).getBlock() instanceof net.industrialnexus.steelworks.block.StoneMultiblockBlock shelfBlock
                && shelfBlock.master(mc.level, block.getBlockPos(), mc.level.getBlockState(block.getBlockPos()))
                        instanceof net.industrialnexus.steelworks.block.entity.ShelfBlockEntity shelf) {
            // estante: o nome do caixote da vaga olhada ({@code ShelfLogic.getOverlayText})
            drawText(graphics, mc.font, shelf.overlay(shelfBlock.local(mc.level.getBlockState(block.getBlockPos()))));
        } else if (hit instanceof EntityHitResult entity && entity.getEntity() instanceof ItemFrame frame) {
            mapOverlay(graphics, mc, frame, hit);
        }
    }

    /** {@code drawBlockOverlayText}: centrado, 16 pixels abaixo do meio, no fundo de dica do IE. */
    private static void drawText(GuiGraphicsExtractor graphics, Font font, List<Component> text) {
        if (text.isEmpty()) return;
        int maxWidth = 0;
        for (Component line : text) maxWidth = Math.max(maxWidth, font.width(line));
        int x = graphics.guiWidth() / 2 - maxWidth / 2;
        int y = graphics.guiHeight() / 2 + 16;
        int height = (text.size() == 1 ? -2 : 0) + text.size() * 10;
        background(graphics, x, y, maxWidth, height, 0xB01C1D13, 0xB01C1D13, 0x50FF5000, 0x507F2800);
        for (int i = 0; i < text.size(); i++) graphics.text(font, text.get(i), x, y + i * 10, -1, true);
    }

    /** {@code TooltipRenderUtil.renderTooltipBackground} da 1.21, com as cores que o IE passa. */
    private static void background(GuiGraphicsExtractor g, int x, int y, int width, int height, int bgFrom, int bgTo, int borderFrom, int borderTo) {
        int i = x - 3, j = y - 3, k = width + 6, l = height + 6;
        g.fill(i, j - 1, i + k, j, bgFrom);
        g.fill(i, j + l, i + k, j + l + 1, bgTo);
        g.fillGradient(i, j, i + k, j + l, bgFrom, bgTo);
        g.fillGradient(i - 1, j, i, j + l, bgFrom, bgTo);
        g.fillGradient(i + k, j, i + k + 1, j + l, bgFrom, bgTo);
        g.fillGradient(i, j + 2, i + 1, j + l - 1, borderFrom, borderTo);
        g.fillGradient(i + k - 1, j + 2, i + k, j + l - 1, borderFrom, borderTo);
        g.fill(i, j + 1, i + k, j + 2, borderFrom);
        g.fill(i, j + l - 1, i + k, j + l, borderTo);
    }

    /** {@code renderOreveinMapOverlays}. */
    private static void mapOverlay(GuiGraphicsExtractor graphics, Minecraft mc, ItemFrame frame, HitResult hit) {
        ItemStack stack = frame.getItem();
        if (!stack.is(Items.FILLED_MAP)) return;
        MapItemSavedData data = MapItem.getSavedData(stack, frame.level());
        if (data == null) return;
        int scale = 1 << data.scale;
        float rotation = (frame.getRotation() % 4) * 1.5708F;
        Vec3 hitVec = hit.getLocation().subtract(Vec3.atLowerCornerOf(frame.getPos()));
        Direction dir = frame.getDirection();
        double cursorH = 0, cursorV = 0;
        switch (dir) {
            case DOWN -> { cursorH = hitVec.x; cursorV = 1 - hitVec.z; }
            case UP -> { cursorH = hitVec.x; cursorV = hitVec.z; }
            case NORTH -> { cursorH = 1 - hitVec.x; cursorV = 1 - hitVec.y; }
            case SOUTH -> { cursorH = hitVec.x; cursorV = 1 - hitVec.y; }
            case WEST -> { cursorH = hitVec.z; cursorV = 1 - hitVec.y; }
            case EAST -> { cursorH = 1 - hitVec.z; cursorV = 1 - hitVec.y; }
        }
        cursorH *= 128;
        cursorV *= 128;
        MapDecorations decorations = stack.get(DataComponents.MAP_DECORATIONS);
        Map<String, List<Identifier>> minerals = stack.get(SWComponents.CORESAMPLE_MAP_DATA.get());
        if (decorations == null || minerals == null) return;
        List<Identifier> target = null;
        double lastDist = Double.MAX_VALUE;
        for (Map.Entry<String, MapDecorations.Entry> decoration : decorations.decorations().entrySet()) {
            if (!minerals.containsKey(decoration.getKey())) continue;
            float f = (float) (decoration.getValue().x() - data.centerX) / scale;
            float f1 = (float) (decoration.getValue().z() - data.centerZ) / scale;
            byte b0 = (byte) (int) (f * 2 + 0.5);
            byte b1 = (byte) (int) (f1 * 2 + 0.5);
            Vec3 mapPos = new Vec3(0, b1, b0).xRot(rotation);
            double dH = cursorH - (mapPos.z / 2 + 64), dV = cursorV - (mapPos.y / 2 + 64);
            double dist = dH * dH + dV * dV;
            if (dist < 10 && dist < lastDist) {
                lastDist = dist;
                target = minerals.get(decoration.getKey());
            }
        }
        if (target == null) return;
        for (int i = 0; i < target.size(); i++) {
            if (SWRecipes.mineral(target.get(i)) == null) continue;
            graphics.text(mc.font, Component.translatable(SWRecipes.MineralMix.translationKey(target.get(i))),
                    graphics.guiWidth() / 2 + 8, graphics.guiHeight() / 2 + 8 + i * 9, 0xFFFFFFFF, true);
        }
    }
}
