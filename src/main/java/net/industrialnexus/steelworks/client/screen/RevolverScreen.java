package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.RevolverItem;
import net.industrialnexus.steelworks.menu.RevolverMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * O tambor aberto ({@code RevolverScreen}): a roda (com o carregador estendido ou o segundo tambor) desenhada atrás das
 * casas, e só a metade de baixo do fundo do IE, com o inventário.
 */
public class RevolverScreen extends SWScreen<RevolverMenu> {
    public static final Identifier DRUM_MAIN = Steelworks.id("textures/gui/steelworks/sprites/revolver/drum_single.png");
    public static final Identifier EXTENDED_MAG = Steelworks.id("textures/gui/steelworks/sprites/revolver/drum_extend.png");
    public static final Identifier SECOND_DRUM = Steelworks.id("textures/gui/steelworks/sprites/revolver/drum_second.png");

    private final int[] bullets = new int[2];
    private final boolean otherRevolver;
    private final int offset;

    public RevolverScreen(RevolverMenu menu, Inventory inventory, Component title) {
        // com dois revólveres mais largos que o inventário, a tela cresce para os dois lados
        super(menu, inventory, title, "revolver", 176 + (!menu.secondRevolver().isEmpty() && menu.offset() > 0 ? menu.offset() * 2 : 0));
        ItemStack revolver = inventory.player.getItemBySlot(menu.equipmentSlot());
        if (revolver.getItem() instanceof RevolverItem) this.bullets[0] = RevolverItem.bulletCount(revolver);
        this.otherRevolver = !menu.secondRevolver().isEmpty();
        if (this.otherRevolver) this.bullets[1] = RevolverItem.bulletCount(menu.secondRevolver());
        this.offset = menu.offset();
        this.inventoryLabelY = 75;
    }

    @Override
    protected void extractBehindBackground(GuiGraphicsExtractor graphics) {
        int off = this.offset < 0 ? -this.offset : 0;
        boolean rightHanded = Minecraft.getInstance().player == null || Minecraft.getInstance().player.getMainArm() == HumanoidArm.RIGHT;
        for (int hand = 0; hand < (this.otherRevolver ? 2 : 1); hand++) {
            int side = !this.otherRevolver ? 0 : (hand == 0) == rightHanded ? 1 : 0;
            drawDrum(graphics, this.leftPos + off, this.topPos, this.bullets[side]);
            off += RevolverMenu.panelWidth(this.bullets[side]) + 4;
        }
    }

    /** A metade de baixo do fundo ({@code drawBackgroundTexture}), sob o inventário. */
    @Override
    protected void extractTexture(GuiGraphicsExtractor graphics) {
        graphics.blit(GuiPipeline.TEXTURED, this.texture, this.leftPos + Math.max(this.offset, 0), this.topPos + 77, 0, 125, 176, 89, 256, 256);
    }

    private static void drawDrum(GuiGraphicsExtractor graphics, int x, int y, int bullets) {
        graphics.blit(GuiPipeline.TEXTURED, DRUM_MAIN, x, y + 1, 0, 0, 74, 74, 74, 74);
        if (bullets >= 18) graphics.blit(GuiPipeline.TEXTURED, SECOND_DRUM, x + 47, y + 1, 0, 0, 74, 103, 74, 103);
        else if (bullets > 8) graphics.blit(GuiPipeline.TEXTURED, EXTENDED_MAG, x + 57, y + 1, 0, 0, 79, 39, 79, 39);
    }

    /** {@code drawExternalGUI}: o tambor e os cartuchos a partir de (0, 0), para a dica e o mostrador. */
    public static void drawExternalGUI(NonNullList<ItemStack> bullets, int bulletAmount, GuiGraphicsExtractor graphics, int x, int y) {
        drawDrum(graphics, x, y, bulletAmount);
        int[][] slots = RevolverMenu.SLOT_POSITIONS[bulletAmount >= 18 ? 2 : bulletAmount > 8 ? 1 : 0];
        for (int i = 0; i < bulletAmount && i < bullets.size(); i++) {
            ItemStack bullet = bullets.get(i);
            if (bullet.isEmpty()) continue;
            int bx;
            int by;
            if (i == 0) {
                bx = 29;
                by = 3;
            } else if (i - 1 < slots.length) {
                bx = slots[i - 1][0];
                by = slots[i - 1][1];
            } else {
                int[] ring = RevolverMenu.RING[i - (slots.length + 1)];
                bx = ring[0];
                by = ring[1];
            }
            graphics.item(bullet, x + bx, y + by);
        }
    }
}
