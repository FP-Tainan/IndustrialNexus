package net.industrialnexus.storage.menu;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.craft.CraftPattern;
import net.industrialnexus.storage.disk.DiskContents;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.registry.ASComponents;
import net.industrialnexus.storage.registry.ASItems;
import java.util.ArrayList;
import java.util.List;
import net.industrialnexus.storage.registry.ASMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.Optional;

/**
 * Menu do Terminal de Fabricação: a grade da rede (quatro linhas), uma bancada 3 × 3 e o resultado. A cada item
 * fabricado, as casas da bancada que esvaziaram pegam outro igual na rede, então dá para fabricar em série sem
 * recolocar nada. Fechada a tela, o que sobrou na bancada volta para a rede (ou para o jogador, se não couber).
 */
public class CraftingTerminalMenu extends TerminalMenu {
    public static final int ROWS = 4;
    // as medidas da folha da bancada: o pé tem 180 de altura, a grade fica a 158 do pé e o inventário a 84
    public static final int CRAFT_X = 26;
    public static final int CRAFT_Y = 17 + ROWS * 18 + 180 - 158;
    public static final int RESULT_X = 134;
    public static final int INVENTORY_Y = 17 + ROWS * 18 + 180 - 84;
    public static final int RESULT = PLAYER_SLOTS;
    public static final int FIRST_GRID = RESULT + 1;
    public static final int SLOTS = FIRST_GRID + 9;

    private final CraftingContainer grid = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer result = new ResultContainer();

    public CraftingTerminalMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ASMenus.CRAFTING_TERMINAL.get(), containerId, inventory, pos, ROWS, INVENTORY_Y);
        addSlot(new ResultSlot(this.player, this.grid, this.result, 0, RESULT_X, CRAFT_Y + 18) {
            @Override
            public void onTake(Player taker, ItemStack carried) {
                ItemVariant[] before = new ItemVariant[9];
                for (int slot = 0; slot < 9; slot++) before[slot] = ItemVariant.of(CraftingTerminalMenu.this.grid.getItem(slot));
                super.onTake(taker, carried);
                refill(before);
            }
        });
        for (int i = 0; i < 9; i++) addSlot(new Slot(this.grid, i, CRAFT_X + i % 3 * 18, CRAFT_Y + i / 3 * 18, Slot.Section.INPUT));
        addViewSlots();
    }

    /** O botão da tela: grava num padrão em branco a receita que está na bancada. */
    public static final int BUTTON_ENCODE = 0;
    public static final int BUTTON_PROCESS = 1;

    @Override
    public boolean clickMenuButton(Player clicker, int buttonId) {
        if ((buttonId != BUTTON_ENCODE && buttonId != BUTTON_PROCESS) || !(clicker instanceof ServerPlayer serverPlayer)) return false;
        boolean processing = buttonId == BUTTON_PROCESS;
        // de bancada, o resultado é o da receita; de processamento, é a pilha que o jogador segura no cursor
        ItemStack made = processing ? getCarried() : this.result.getItem(0);
        if (made.isEmpty()) return false;
        List<CraftPattern.Cell> cells = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = this.grid.getItem(slot);
            if (!stack.isEmpty()) cells.add(new CraftPattern.Cell(slot, ItemVariant.of(stack)));
        }
        if (cells.isEmpty() || !takeBlankPattern(serverPlayer)) return false;
        ItemStack pattern = new ItemStack(ASItems.CRAFTING_PATTERN.get());
        pattern.set(ASComponents.PATTERN.get(), new CraftPattern(cells, new DiskContents.Entry(ItemVariant.of(made), made.getCount()), processing));
        serverPlayer.getInventory().placeItemBackInInventory(pattern, net.minecraft.util.Prediction.SERVER_ONLY);
        return true;
    }

    /** Gasta um padrão em branco: do inventário do jogador, ou da rede. */
    private boolean takeBlankPattern(ServerPlayer taker) {
        Inventory inventory = taker.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(ASItems.BLANK_PATTERN.get())) {
                stack.shrink(1);
                return true;
            }
        }
        StorageNetwork network = network();
        return network != null && network.extract(ItemVariant.of(ASItems.BLANK_PATTERN.get()), 1, false) == 1;
    }

    public CraftingContainer grid() {
        return this.grid;
    }

    /** As casas que esvaziaram ao fabricar pegam na rede um item igual ao que tinham. */
    private void refill(ItemVariant[] before) {
        if (this.player.level().isClientSide()) return;
        StorageNetwork network = network();
        if (network == null) return;
        for (int slot = 0; slot < 9; slot++) {
            if (before[slot].isBlank() || !this.grid.getItem(slot).isEmpty()) continue;
            if (network.extract(before[slot], 1, false) == 1) this.grid.setItem(slot, before[slot].toStack());
        }
    }

    /** O resultado da grade, como na bancada do jogo. */
    @Override
    public void slotsChanged(Container container) {
        if (container != this.grid || !(this.player instanceof ServerPlayer serverPlayer)) return;
        ServerLevel level = serverPlayer.level();
        CraftingInput input = this.grid.asCraftInput();
        ItemStack stack = ItemStack.EMPTY;
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (recipe.isPresent() && this.result.setRecipeUsed(serverPlayer, recipe.get())) {
            ItemStack crafted = recipe.get().value().assemble(input);
            if (crafted.isItemEnabled(level.enabledFeatures())) stack = crafted;
        }
        this.result.setItem(0, stack);
        setRemoteSlot(RESULT, stack);
        serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(this.containerId, incrementStateId(), RESULT, stack));
    }

    /**
     * Shift + clique: o resultado vai para o inventário; o que está na bancada volta para a rede (ou para o
     * inventário); e o que está no inventário é guardado na rede, como no terminal comum.
     */
    @Override
    public ItemStack quickMoveStack(Player mover, int index) {
        if (index < PLAYER_SLOTS || index >= SLOTS) return super.quickMoveStack(mover, index);
        if (mover.level().isClientSide()) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == RESULT) {
            stack.getItem().onCraftedBy(stack, mover);
            if (!moveItemStackTo(stack, 0, PLAYER_SLOTS, true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else {
            StorageNetwork network = network();
            if (network != null) stack.shrink((int) network.insert(ItemVariant.of(stack), stack.getCount(), false));
            if (!stack.isEmpty()) moveItemStackTo(stack, 0, PLAYER_SLOTS, false);
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(mover, stack);
        // só o resultado repete (fabrica de novo enquanto couber); a bancada move uma vez
        return index == RESULT ? original : ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != this.result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public void removed(Player leaver) {
        super.removed(leaver);
        if (!(leaver instanceof ServerPlayer serverPlayer)) return;
        StorageNetwork network = network();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = this.grid.removeItemNoUpdate(slot);
            if (stack.isEmpty()) continue;
            if (network != null) stack.shrink((int) network.insert(ItemVariant.of(stack), stack.getCount(), false));
            if (!stack.isEmpty()) serverPlayer.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }
}
