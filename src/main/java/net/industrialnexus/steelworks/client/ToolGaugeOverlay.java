package net.industrialnexus.steelworks.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.steelworks.Steelworks;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.machine.storage.BlackHoleContents.StoredFluid;
import net.industrialnexus.steelworks.item.BuzzsawItem;
import net.industrialnexus.steelworks.item.ChemthrowerItem;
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
    private static final Identifier RAILGUN_BASE = sprite("railgun_base");
    private static final Identifier SHIELD_BASE = sprite("shield_upgrades_base");
    private static final Identifier SHIELD_FLASH = sprite("shield_upgrade_flash");
    private static final Identifier SHIELD_FLASH_COOLDOWN = sprite("shield_flash_cooldown");
    private static final Identifier SHIELD_SHOCK = sprite("shield_upgrade_shock");
    private static final Identifier SHIELD_SHOCK_COOLDOWN = sprite("shield_shock_cooldown");
    private static final Identifier NO_ITEM = sprite("gauge_no_item");
    private static final Identifier WITH_FLAME = sprite("with_flame");
    private static final Identifier NO_FLAME = sprite("no_flame");
    private static final Identifier TEXT_LABEL = sprite("text_label");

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
            if (stack.getItem() instanceof net.industrialnexus.steelworks.item.BulletContainer container) {
                // {@code renderRevolverOverlay}: o tambor pela metade, no canto da mão que segura (o do carregador rápido também)
                HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
                float dx = arm == HumanoidArm.LEFT ? 48.0F : graphics.guiWidth() - 32 - 48;
                graphics.pose().pushMatrix();
                graphics.pose().translate(dx, graphics.guiHeight() - 64);
                graphics.pose().scale(0.5F, 0.5F);
                net.industrialnexus.steelworks.client.screen.RevolverScreen.drawExternalGUI(container.loadedBullets(stack),
                        container.bulletSlots(stack), graphics, 0, 0);
                graphics.pose().popMatrix();
                continue;
            }
            if (stack.getItem() instanceof net.industrialnexus.steelworks.item.RailgunItem) {
                drawRailgun(graphics, mc, player, hand, stack);
                continue;
            }
            if (stack.getItem() instanceof ChemthrowerItem) {
                drawChemthrower(graphics, mc, player, hand, stack);
                continue;
            }
            if (stack.getItem() instanceof net.industrialnexus.steelworks.item.PlatedShieldItem) {
                drawShield(graphics, player, hand, stack);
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

    /**
     * {@code renderRailgunOverlay}: no canto da mão, o quadro com a munição que vai sair e, ao lado, a carga em dois
     * dígitos separados, de 00 a 99.
     */
    private static void drawRailgun(GuiGraphicsExtractor graphics, Minecraft mc, Player player, InteractionHand hand, ItemStack railgun) {
        int duration = net.industrialnexus.steelworks.item.RailgunItem.USE_DURATION
                - (player.isUsingItem() && player.getUsedItemHand() == hand ? player.getUseItemRemainingTicks() : 0);
        int chargeTime = net.industrialnexus.steelworks.item.RailgunItem.chargeTime(railgun);
        int chargeLevel = duration < net.industrialnexus.steelworks.item.RailgunItem.USE_DURATION
                ? Math.min(99, (int) ((float) duration / chargeTime * 100.0F)) : 0;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int dx = arm == HumanoidArm.LEFT ? 24 : graphics.guiWidth() - 24 - 64;
        int dy = graphics.guiHeight() - 16;
        graphics.pose().pushMatrix();
        graphics.pose().translate(dx, dy);
        graphics.blit(GuiPipeline.TEXTURED, RAILGUN_BASE, 0, -32, 0, 0, 64, 32, 64, 32);
        ItemStack ammo = net.industrialnexus.steelworks.item.RailgunItem.findAmmo(railgun, player);
        if (!ammo.isEmpty()) {
            graphics.item(ammo, 6, -22);
            graphics.itemDecorations(mc.font, ammo, 6, -22);
        }
        graphics.pose().translate(30.0F, -27.5F);
        graphics.pose().scale(1.5F, 1.5F);
        String charge = chargeLevel < 10 ? "0 " + chargeLevel : chargeLevel / 10 + " " + chargeLevel % 10;
        graphics.text(mc.font, charge, 0, 0, -557004, true);
        graphics.pose().popMatrix();
    }

    /**
     * {@code renderShieldOverlay}: com alguma melhoria, a base no canto da mão e, por cima, a lâmpada e os emissores,
     * que se apagam de cima para baixo enquanto esfriam.
     */
    private static void drawShield(GuiGraphicsExtractor graphics, Player player, InteractionHand hand, ItemStack shield) {
        net.industrialnexus.steelworks.item.tool.ToolUpgrades upgrades = net.industrialnexus.steelworks.item.tool.UpgradeableTool.upgrades(shield);
        if (upgrades.isEmpty()) return;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int dx = arm == HumanoidArm.LEFT ? 16 : graphics.guiWidth() - 16 - 64;
        int dy = graphics.guiHeight() - 16;
        graphics.pose().pushMatrix();
        graphics.pose().translate(dx, dy);
        graphics.blit(GuiPipeline.TEXTURED, SHIELD_BASE, 0, -22, 0, 0, 64, 22, 64, 22);
        if (upgrades.has(net.industrialnexus.steelworks.item.tool.ToolUpgrades.FLASH)) {
            graphics.blit(GuiPipeline.TEXTURED, SHIELD_FLASH, 11, -38, 0, 0, 16, 16, 16, 16);
            int remaining = upgrades.getInt(net.industrialnexus.steelworks.item.tool.ToolUpgrades.FLASH);
            if (remaining > 0) {
                int h = (int) (remaining / (float) net.industrialnexus.steelworks.item.PlatedShieldItem.COOLDOWN * 16.0F);
                graphics.blit(GuiPipeline.TEXTURED, SHIELD_FLASH_COOLDOWN, 11, -22 - h, 0, 16 - h, 16, h, 16, 16);
            }
        }
        if (upgrades.has(net.industrialnexus.steelworks.item.tool.ToolUpgrades.SHOCK)) {
            graphics.blit(GuiPipeline.TEXTURED, SHIELD_SHOCK, 40, -38, 0, 0, 12, 16, 12, 16);
            int remaining = upgrades.getInt(net.industrialnexus.steelworks.item.tool.ToolUpgrades.SHOCK);
            if (remaining > 0) {
                int h = (int) (remaining / (float) net.industrialnexus.steelworks.item.PlatedShieldItem.COOLDOWN * 16.0F);
                graphics.blit(GuiPipeline.TEXTURED, SHIELD_SHOCK_COOLDOWN, 40, -22 - h, 0, 16 - h, 12, h, 12, 16);
            }
        }
        graphics.pose().popMatrix();
    }

    /**
     * {@code renderChemthrowerOverlay}: o mostrador do tanque, que desce enquanto se espirra, a chama piloto (acesa ou
     * apagada) e, numa etiqueta por cima, o nome do fluido.
     */
    private static void drawChemthrower(GuiGraphicsExtractor graphics, Minecraft mc, Player player, InteractionHand hand, ItemStack chemthrower) {
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int x = arm == HumanoidArm.LEFT ? 54 : graphics.guiWidth() - 16;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, graphics.guiHeight());
        graphics.blit(GuiPipeline.TEXTURED, GAUGE, -24, -68, 0, 0, 31, 62, 31, 62);
        int capacity = ChemthrowerItem.capacity(chemthrower);
        if (capacity > 0) {
            StoredFluid fluid = ChemthrowerItem.tank(chemthrower, 0);
            int amount = (int) (fluid.amount() / MiningDrillItem.MB);
            if (player.isUsingItem() && player.getUsedItemHand() == hand) amount -= player.getTicksUsingItem() * ChemthrowerItem.CONSUMPTION;
            float angle = 83.0F - 166.0F * amount / capacity;
            graphics.pose().pushMatrix();
            graphics.pose().translate(-23.0F, -37.0F);
            graphics.pose().rotate(angle * (float) (Math.PI / 180.0));
            graphics.blit(GuiPipeline.TEXTURED, POINTER, 6, -2, 0, 0, 24, 4, 32, 7, 32, 7);
            graphics.pose().popMatrix();
            graphics.blit(GuiPipeline.TEXTURED, NO_ITEM, -41, -73, 0, 0, 53, 72, 53, 72);
            graphics.blit(GuiPipeline.TEXTURED, ChemthrowerItem.isIgniteEnabled(chemthrower) ? WITH_FLAME : NO_FLAME, -32, -43, 0, 0, 12, 12, 12, 12);
            graphics.blit(GuiPipeline.TEXTURED, TEXT_LABEL, -52, -93, 0, 0, 64, 16, 64, 16);
            if (!fluid.variant().isBlank() && fluid.amount() > 0) {
                String name = mc.font.plainSubstrByWidth(FluidVariantAttributes.getName(fluid.variant()).getString(), 50).trim();
                graphics.text(mc.font, name, -20 - mc.font.width(name) / 2, -88, 0xFF333333, false);
            }
        }
        graphics.pose().popMatrix();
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
