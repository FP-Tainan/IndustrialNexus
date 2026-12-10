package net.industrialnexus.machines.machine.storage;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Estado da etiqueta: só o jeito de contar; o conteúdo vem do armazenamento em que ela está grudada. */
public class BlackHoleLabelBlockEntity extends BlockEntity {
    /** Contagem em pilhas ("2 x64 +2") ou abreviada ("1,2K"). */
    public enum Format { STACKS, SHORT }

    private Format format = Format.STACKS;

    public BlackHoleLabelBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.BLACK_HOLE_LABEL.get(), pos, state);
    }

    private @Nullable BlockEntity target() {
        if (this.level == null) return null;
        return this.level.getBlockEntity(this.worldPosition.relative(getBlockState().getValue(BlackHoleLabelBlock.FACING)));
    }

    public @Nullable BlackHoleUnitBlockEntity unit() {
        return target() instanceof BlackHoleUnitBlockEntity unit ? unit : null;
    }

    public @Nullable BlackHoleTankBlockEntity tank() {
        return target() instanceof BlackHoleTankBlockEntity tank ? tank : null;
    }

    /** O item que a etiqueta desenha: o item guardado ou o balde do fluido. */
    public ItemStack displayItem() {
        BlackHoleUnitBlockEntity unit = unit();
        if (unit != null) return unit.type().isBlank() ? ItemStack.EMPTY : unit.type().toStack(1);
        BlackHoleTankBlockEntity tank = tank();
        if (tank == null || tank.tank().isResourceBlank()) return ItemStack.EMPTY;
        return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(tank.tank().variant.getFluid().getBucket()));
    }

    public long amount() {
        BlackHoleUnitBlockEntity unit = unit();
        if (unit != null) return unit.total();
        BlackHoleTankBlockEntity tank = tank();
        return tank == null ? 0 : tank.tank().amount / MachineTank.MB;
    }

    public boolean fluid() {
        return unit() == null && tank() != null;
    }

    public Format format() {
        return this.format;
    }

    /** Texto da etiqueta: pilhas ("2 x64 +2"), abreviado ("1.5K") ou baldes, quando é fluido. */
    public static String format(long amount, Format format, boolean fluid) {
        if (fluid) return shorten(amount / 1000) + " B";
        if (format == Format.SHORT) return shorten(amount);
        if (amount < 64) return String.valueOf(amount);
        long stacks = amount / 64;
        long rest = amount % 64;
        return shorten(stacks) + " x64" + (rest > 0 ? " +" + rest : "");
    }

    private static String shorten(long value) {
        if (value >= 1_000_000_000L) return String.format(Locale.ROOT, "%.1fB", value / 1_000_000_000.0);
        if (value >= 1_000_000L) return String.format(Locale.ROOT, "%.1fM", value / 1_000_000.0);
        if (value >= 1_000L) return String.format(Locale.ROOT, "%.1fK", value / 1_000.0);
        return String.valueOf(value);
    }

    public void toggleFormat() {
        this.format = this.format == Format.STACKS ? Format.SHORT : Format.STACKS;
        sync();
    }

    /** Guarda o que o jogador está segurando, se a unidade aceitar. */
    public void insert(ItemStack stack) {
        BlackHoleUnitBlockEntity unit = unit();
        if (unit == null || stack.isEmpty()) return;
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = unit.itemStorage(null).insert(ItemVariant.of(stack), stack.getCount(), transaction);
            if (inserted <= 0) return;
            transaction.commit();
            stack.shrink((int) inserted);
        }
    }

    /** Tira {@code stacks} pilhas (1 no clique simples) e entrega ao jogador. */
    public void take(Player player, int stacks) {
        BlackHoleUnitBlockEntity unit = unit();
        if (unit == null) return;
        ItemVariant type = unit.type();
        if (type.isBlank()) return;
        int wanted = type.toStack().getMaxStackSize() * Math.max(1, stacks);
        try (Transaction transaction = Transaction.openOuter()) {
            long taken = unit.itemStorage(null).extract(type, wanted, transaction);
            if (taken <= 0) return;
            transaction.commit();
            ItemStack stack = type.toStack((int) taken);
            if (!player.getInventory().add(stack)) player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }

    private void sync() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("format", this.format.ordinal());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int index = input.getIntOr("format", 0);
        this.format = index == 1 ? Format.SHORT : Format.STACKS;
    }
}
