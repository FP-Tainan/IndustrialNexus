package net.industrialnexus.machines.machine.storage;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.registry.IMComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Unidade de buraco negro ({@code BlackHoleUnitTile}): guarda até 2.147.483.647 itens de um tipo só. A saída fica
 * sempre com uma pilha cheia; canos colocam e tiram de qualquer lado. Quebrada, o item leva o conteúdo junto. A trava
 * mantém o tipo mesmo vazia. Não usa energia.
 */
public class BlackHoleUnitBlockEntity extends MachineBlockEntity {
    public static final int BUTTON_LOCK = 0;
    public static final int BUTTON_FILL = 1;
    public static final int BUTTON_DUMP = 2;

    private final SingleVariantStorage<ItemVariant> storage = new SingleVariantStorage<>() {
        @Override
        protected ItemVariant getBlankVariant() {
            return ItemVariant.blank();
        }

        @Override
        protected long getCapacity(ItemVariant variant) {
            return BlackHoleContents.CAPACITY - outputCount();
        }

        @Override
        protected boolean canInsert(ItemVariant variant) {
            return accepts(variant);
        }

        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };
    private final MachineInventory input;
    private final MachineInventory output;
    private boolean locked;
    private long shownAmount = -1;
    private ItemVariant lockedType = ItemVariant.blank();
    private @Nullable Storage<ItemVariant> exposed;

    public BlackHoleUnitBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.BLACK_HOLE_UNIT.get(), pos, state, 0);
        this.input = addInventory("input", 1, DyeColor.BLUE, 16, 25, 1, stack -> accepts(ItemVariant.of(stack)), false);
        this.output = addInventory("output", 1, DyeColor.ORANGE, 16, 61, 1, stack -> false, true);
    }

    /** Tipo guardado: o travado, o do armazenamento ou o que sobrou na saída. */
    public ItemVariant type() {
        if (this.locked && !this.lockedType.isBlank()) return this.lockedType;
        if (!this.storage.isResourceBlank()) return this.storage.variant;
        ItemStack out = this.output == null ? ItemStack.EMPTY : this.output.getItem(0);
        return out.isEmpty() ? ItemVariant.blank() : ItemVariant.of(out);
    }

    /** Total guardado, contando a pilha da saída. */
    public long total() {
        return this.storage.amount + outputCount();
    }

    private int outputCount() {
        return this.output == null ? 0 : this.output.getItem(0).getCount();
    }

    private boolean accepts(ItemVariant variant) {
        if (variant.isBlank()) return false;
        ItemVariant type = type();
        return type.isBlank() || type.equals(variant);
    }

    @Override
    public void serverTick() {
        ItemStack in = this.input.getItem(0);
        if (!in.isEmpty() && accepts(ItemVariant.of(in))) {
            int move = (int) Math.min(BlackHoleContents.CAPACITY - total(), in.getCount());
            if (move > 0) {
                if (this.storage.isResourceBlank()) this.storage.variant = ItemVariant.of(in);
                this.storage.amount += move;
                in.shrink(move);
                this.input.container().setChanged();
            }
        }
        if (this.storage.amount > 0) {
            ItemStack out = this.output.getItem(0);
            int move = (int) Math.min(this.storage.variant.toStack().getMaxStackSize() - out.getCount(), this.storage.amount);
            if (move > 0) {
                this.output.container().setItem(0, this.storage.variant.toStack(out.getCount() + move));
                this.storage.amount -= move;
            }
        }
        if (this.storage.amount == 0 && !this.storage.isResourceBlank()) {
            this.storage.variant = ItemVariant.blank();
            setChanged();
        }
        // as etiquetas leem o conteúdo do cliente: manda atualização quando muda, no máximo a cada 5 ticks
        if (this.level != null && this.level.getGameTime() % 5 == 0 && this.shownAmount != total()) {
            this.shownAmount = total();
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }


    /** Canos: colocam no armazenamento e tiram dele e da saída. */
    @Override
    public Storage<ItemVariant> itemStorage(@Nullable Direction side) {
        if (this.exposed == null) {
            Storage<ItemVariant> outputSlot = new FilteringStorage<>(ContainerStorage.of(this.output.container(), null)) {
                @Override
                protected boolean canInsert(ItemVariant resource) {
                    return false;
                }
            };
            this.exposed = new CombinedStorage<>(List.<Storage<ItemVariant>>of(this.storage, outputSlot));
        }
        return this.exposed;
    }

    @Override
    public boolean handleButton(int id, @Nullable Player player) {
        switch (id) {
            case BUTTON_LOCK -> {
                ItemVariant current = type();
                this.locked = !this.locked;
                this.lockedType = this.locked ? current : ItemVariant.blank();
            }
            case BUTTON_FILL -> fillPlayer(player);
            case BUTTON_DUMP -> dumpPlayer(player);
            default -> {
                return false;
            }
        }
        setChanged();
        return true;
    }

    /** Enche o inventário do jogador com o que está guardado. */
    private void fillPlayer(@Nullable Player player) {
        if (player == null) return;
        while (true) {
            ItemVariant type = type();
            long total = total();
            if (type.isBlank() || total <= 0) return;
            ItemStack give = type.toStack((int) Math.min(type.toStack().getMaxStackSize(), total));
            int before = give.getCount();
            player.getInventory().add(give);
            int added = before - give.getCount();
            if (added <= 0) return;
            take(added);
        }
    }

    private void take(long count) {
        long fromStorage = Math.min(count, this.storage.amount);
        this.storage.amount -= fromStorage;
        if (count > fromStorage) this.output.getItem(0).shrink((int) (count - fromStorage));
        this.output.container().setChanged();
    }

    /** Guarda tudo do inventário do jogador que for do mesmo tipo. */
    private void dumpPlayer(@Nullable Player player) {
        if (player == null) return;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.isEmpty() || !accepts(ItemVariant.of(stack)) || total() + stack.getCount() > BlackHoleContents.CAPACITY) continue;
            if (this.storage.isResourceBlank()) this.storage.variant = ItemVariant.of(stack);
            this.storage.amount += stack.getCount();
            stack.setCount(0);
        }
        player.getInventory().setChanged();
    }

    public boolean locked() {
        return this.locked;
    }

    @Override
    protected int extraData(int index) {
        return switch (index) {
            case 0 -> {
                ItemVariant type = type();
                yield type.isBlank() ? 0 : BuiltInRegistries.ITEM.getId(type.getItem()) + 1;
            }
            case 1 -> (int) Math.min(Integer.MAX_VALUE, total());
            case 2 -> this.locked ? 1 : 0;
            default -> 0;
        };
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(44, 28, menu -> menu.extra(0) == 0 ? Component.translatable("gui.industrialnexus.black_hole.empty")
                : new ItemStack(BuiltInRegistries.ITEM.byId(menu.extra(0) - 1)).getHoverName());
        gui.text(44, 40, menu -> Component.translatable("gui.industrialnexus.black_hole.amount", String.format(Locale.ROOT, "%,d", menu.extra(1))));
        gui.button(BUTTON_LOCK, 40, 64, 42, 12, menu -> Component.translatable(menu.extra(2) != 0 ? "gui.industrialnexus.black_hole.unlock" : "gui.industrialnexus.black_hole.lock"));
        gui.button(BUTTON_FILL, 86, 64, 42, 12, menu -> Component.translatable("gui.industrialnexus.black_hole.fill"));
        gui.button(BUTTON_DUMP, 132, 64, 42, 12, menu -> Component.translatable("gui.industrialnexus.black_hole.dump"));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        // a pilha da saída cai como item normal; o item da unidade leva só o armazenamento
        if (this.storage.amount > 0 && !this.storage.isResourceBlank()) {
            components.set(IMComponents.BLACK_HOLE_UNIT.get(), new BlackHoleContents.StoredItems(this.storage.variant, this.storage.amount));
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        BlackHoleContents.StoredItems stored = components.get(IMComponents.BLACK_HOLE_UNIT.get());
        if (stored != null && !stored.variant().isBlank()) {
            this.storage.variant = stored.variant();
            this.storage.amount = Math.min(stored.amount(), BlackHoleContents.CAPACITY);
        }
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        if (!this.storage.isResourceBlank()) output.store("contents", BlackHoleContents.StoredItems.CODEC, new BlackHoleContents.StoredItems(this.storage.variant, this.storage.amount));
        output.putBoolean("locked", this.locked);
        if (!this.lockedType.isBlank()) output.store("locked_type", ItemVariant.CODEC, this.lockedType);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        input.read("contents", BlackHoleContents.StoredItems.CODEC).ifPresent(stored -> {
            this.storage.variant = stored.variant();
            this.storage.amount = stored.amount();
        });
        this.locked = input.getBooleanOr("locked", false);
        this.lockedType = input.read("locked_type", ItemVariant.CODEC).orElse(ItemVariant.blank());
    }

    public MachineInventory input() {
        return this.input;
    }

    public MachineInventory output() {
        return this.output;
    }
}
