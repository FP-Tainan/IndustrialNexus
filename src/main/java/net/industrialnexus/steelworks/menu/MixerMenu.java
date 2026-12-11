package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.MixerBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Tela do misturador ({@code MixerMenu} do IE): as oito casas em duas colunas, o inventário do jogador, o tanque, a
 * energia e o botão de saída. A casa que um processo prende não recebe nem solta nada.
 */
public class MixerMenu extends SWMenu {
    private final ContainerData data;
    private final @Nullable MixerBlockEntity mixer;

    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public MixerMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(MixerBlockEntity.SLOTS), new SimpleContainerData(MixerBlockEntity.DATA_COUNT), pos, null);
    }

    public MixerMenu(int containerId, Inventory inventory, MixerBlockEntity mixer) {
        this(containerId, inventory, mixer.inventory(), mixer.data(), mixer.getBlockPos(), mixer);
    }

    private MixerMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos, @Nullable MixerBlockEntity mixer) {
        super(SWMenus.MIXER.get(), containerId, pos);
        this.data = data;
        this.mixer = mixer;
        for (int i = 0; i < MixerBlockEntity.SLOTS; i++) {
            int slot = i;
            addSlot(new Slot(machine, slot, 7 + slot % 2 * 21, 7 + slot / 2 * 18, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !locked(slot);
                }

                @Override
                public boolean mayPickup(Player player) {
                    return !locked(slot);
                }
            });
        }
        addPlayerInventory(inventory, 8, 86);
        addDataSlots(data);
    }

    /** Se algum processo da fila prende a casa. */
    public boolean locked(int slot) {
        return progress(slot) >= 0;
    }

    /** Quanto falta do processo que prende a casa, em milésimos, ou -1 livre. */
    public int progress(int slot) {
        return this.data.get(MixerBlockEntity.DATA_PROGRESS + slot);
    }

    public int energy() {
        return this.data.get(MixerBlockEntity.DATA_ENERGY);
    }

    public boolean outputAll() {
        return this.data.get(MixerBlockEntity.DATA_OUTPUT_ALL) != 0;
    }

    /** Quantos fluidos há no tanque (até {@link MixerBlockEntity#SHOWN_FLUIDS}). */
    public int types() {
        return this.data.get(MixerBlockEntity.DATA_TYPES);
    }

    /** O id do fluido {@code index}, do primeiro (o de cima) ao último (o de baixo). */
    public int fluid(int index) {
        return this.data.get(MixerBlockEntity.DATA_FLUIDS + index * 2);
    }

    public int amount(int index) {
        return this.data.get(MixerBlockEntity.DATA_FLUIDS + index * 2 + 1);
    }

    /** O botão de saída troca entre despejar só o fluido de baixo e todos. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.mixer == null || id != MixerBlockEntity.BUTTON_OUTPUT_ALL) return false;
        this.mixer.setOutputAll(!this.mixer.outputAll());
        return true;
    }
}
