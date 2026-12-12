package net.industrialnexus.steelworks.menu;

import io.netty.buffer.ByteBuf;
import net.industrialnexus.steelworks.item.BulletContainer;
import net.industrialnexus.steelworks.item.BulletItem;
import net.industrialnexus.steelworks.item.RevolverItem;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * O tambor aberto ({@code RevolverContainer}): as câmaras na roda do IE, com o carregador estendido ou o segundo tambor
 * ao lado; com um revólver (ou carregador rápido) em cada mão, os dois lado a lado (para o destro, o da outra mão à
 * esquerda). Um cartucho por câmara; o Shift-clique só tira. A casa da barra com o que está aberto fica travada.
 */
public class RevolverMenu extends AbstractContainerMenu {
    public static final StreamCodec<ByteBuf, InteractionHand> HAND_CODEC =
            ByteBufCodecs.BOOL.map(off -> off ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, hand -> hand == InteractionHand.OFF_HAND);
    /** {@code slotPositions}: as câmaras entre a da mira e as cinco fixas, para 8, 14 e 18 câmaras. */
    public static final int[][][] SLOT_POSITIONS = {
            {{48, 11}, {56, 30}},
            {{48, 11}, {68, 3}, {78, 22}, {88, 3}, {98, 22}, {108, 3}, {118, 22}, {56, 30}},
            {{48, 3}, {67, 3}, {86, 3}, {105, 3}, {124, 11}, {132, 30}, {124, 49}, {105, 57}, {86, 49}, {86, 30}, {67, 30}, {48, 30}}
    };
    /** As cinco câmaras que fecham a roda, depois das de {@link #SLOT_POSITIONS}. */
    public static final int[][] RING = {{48, 49}, {29, 57}, {10, 49}, {2, 30}, {10, 11}};

    private final Player player;
    private final EquipmentSlot equipmentSlot;
    private final ItemStack heldItem;
    /** O revólver da outra mão, ou vazio. */
    private final ItemStack secondRevolver;
    private final int offset;
    private final int internalSlots;
    private final int blockedSlot;

    public RevolverMenu(int id, Inventory inventory, InteractionHand hand) {
        super(SWMenus.REVOLVER.get(), id);
        this.player = inventory.player;
        this.equipmentSlot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        EquipmentSlot otherSlot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
        ItemStack held = this.player.getItemBySlot(this.equipmentSlot);
        this.heldItem = held.copy();
        ItemStack other = this.player.getItemBySlot(otherSlot);
        this.secondRevolver = other.getItem() instanceof BulletContainer ? other : ItemStack.EMPTY;
        int width0 = panelWidth(bulletSlots(held));
        this.offset = this.secondRevolver.isEmpty() ? (width0 - 176) / 2
                : (width0 + panelWidth(bulletSlots(this.secondRevolver)) + 4 - 176) / 2;

        int total = 0;
        int off = this.offset < 0 ? -this.offset : 0;
        boolean rightHanded = this.player.getMainArm() == HumanoidArm.RIGHT;
        for (int panel = 0; panel < (this.secondRevolver.isEmpty() ? 1 : 2); panel++) {
            // com dois, como no IE: para o destro, o da outra mão à esquerda
            boolean useSecond = !this.secondRevolver.isEmpty() && (panel == 0) == rightHanded;
            EquipmentSlot slot = useSecond ? otherSlot : this.equipmentSlot;
            ItemStack revolver = this.player.getItemBySlot(slot);
            int count = bulletSlots(revolver);
            int first = revolver.getItem() instanceof BulletContainer holder ? holder.firstBulletSlot() : 0;
            Container container = this.player.level().isClientSide() ? new SimpleContainer(RevolverItem.UPGRADE_SLOTS + RevolverItem.MAX_BULLETS)
                    : new ToolContents.Backed(() -> this.player.getItemBySlot(slot), () -> {});
            int i = 0;
            addSlot(new BulletSlot(container, first + i++, off + 29, 3));
            for (int[] pos : SLOT_POSITIONS[count >= 18 ? 2 : count > 8 ? 1 : 0]) addSlot(new BulletSlot(container, first + i++, off + pos[0], pos[1]));
            for (int[] pos : RING) addSlot(new BulletSlot(container, first + i++, off + pos[0], pos[1]));
            off += panelWidth(count) + 4;
            total += i;
        }
        this.internalSlots = total;

        int invOff = this.offset > 0 ? this.offset : 0;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, invOff + 8 + col * 18, 85 + row * 18, Slot.Section.INVENTORY));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, invOff + 8 + col * 18, 143, Slot.Section.HOTBAR));
        this.blockedSlot = inventory.getSelectedSlot() + 27 + this.internalSlots;
    }

    /** {@code getBulletCount} de quem guarda cartuchos; zero para o resto. */
    public static int bulletSlots(ItemStack stack) {
        return stack.getItem() instanceof BulletContainer container ? container.bulletSlots(stack) : 0;
    }

    /** A largura de um tambor: a roda sozinha, com o carregador estendido ou com o segundo tambor. */
    public static int panelWidth(int bullets) {
        return bullets >= 18 ? 150 : bullets > 8 ? 136 : 74;
    }

    /** O deslocamento do IE: negativo quando o tambor é mais estreito que o inventário. */
    public int offset() {
        return this.offset;
    }

    public EquipmentSlot equipmentSlot() {
        return this.equipmentSlot;
    }

    public ItemStack secondRevolver() {
        return this.secondRevolver;
    }

    public int internalSlots() {
        return this.internalSlots;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (index >= this.internalSlots || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack old = stack.copy();
        if (!moveItemStackTo(stack, this.internalSlots, this.internalSlots + 36, true)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return old;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (slotId == this.blockedSlot) return;
        if (input == ContainerInput.SWAP && button == player.getInventory().getSelectedSlot()) return;
        super.clicked(slotId, button, input, player);
        broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return ItemStack.isSameItem(player.getItemBySlot(this.equipmentSlot), this.heldItem);
    }

    /** Uma câmara ({@code IESlot.Bullet}): só cartucho, um só. No revólver, a casa interna pula as duas de melhoria. */
    public static class BulletSlot extends Slot {
        public BulletSlot(Container container, int index, int x, int y) {
            super(container, index, x, y, Slot.Section.CONTAINER);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !stack.isEmpty() && stack.getItem() instanceof BulletItem;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
