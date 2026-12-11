package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.energy.content.item.EnergyItem;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.ChargingStationBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * A estação de carga ({@code ChargingStationBlockEntity} do IE): 32.000 Flux guardados, entrando por baixo ou por trás; a
 * cada tique põe no item até {@code max(média do que entra, 256 Flux)}, enquanto tiver energia. Esvaziou, para de
 * carregar até encher 95% de novo. As três válvulas da frente piscam na cor da carga (do vermelho ao verde), e o
 * comparador lê a fração de carga a cada 32 tiques. Os números passam ao Craft Energy pela conta do Nexus
 * (1 Flux = 100 CW·tique), na tensão baixa.
 */
public class ChargingStationBlockEntity extends BlockEntity {
    public static final long CAPACITY = Voltages.energy(32_000);
    /** {@code charger_consumption}: 256 Flux por tique. */
    public static final long CONSUMPTION = Voltages.energy(256);

    private final Input input = new Input();
    /** A casa do item; um só, e só o que aceita energia ({@code IEInventoryHandler}: põe e tira por qualquer lado). */
    private final SimpleContainer inventory = new SimpleContainer(1) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return chargeable(stack);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            ChargingStationBlockEntity.this.contentsChanged();
        }
    };
    private long stored;
    /** {@code AveragingEnergyStorage}: a média do que entra, com metade de peso para o tique novo. */
    private long averageInsertion;
    private long tickInsert;
    private boolean charging = true;
    private int comparatorOutput;

    public ChargingStationBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CHARGING_STATION.get(), pos, state);
    }

    /** {@code EnergyHelper.isFluxReceiver}. */
    public static boolean chargeable(ItemStack stack) {
        return stack.getItem() instanceof EnergyItem item && item.canCharge(stack);
    }

    public SimpleContainer inventory() {
        return this.inventory;
    }

    public ItemStack item() {
        return this.inventory.getItem(0);
    }

    public long storedEnergy() {
        return this.stored;
    }

    public void setStoredEnergy(long energy) {
        this.stored = Math.max(0, Math.min(CAPACITY, energy));
        setChanged();
    }

    public boolean charging() {
        return this.charging;
    }

    public int comparatorOutput() {
        return this.comparatorOutput;
    }

    private Direction facing() {
        return getBlockState().getValue(ChargingStationBlock.FACING);
    }

    /** A fração de carga do item, de 0 a 1. */
    public float charge() {
        ItemStack stack = item();
        if (!(stack.getItem() instanceof EnergyItem item)) return 0;
        long max = item.energyCapacity(stack);
        return max > 0 ? (float) EnergyItems.getStored(stack) / max : 0;
    }

    /** {@code tickServer}. */
    public void serverTick() {
        this.averageInsertion = Math.round(this.averageInsertion * 0.5 + this.tickInsert * 0.5);
        this.tickInsert = 0;
        ItemStack stack = item();
        if (stack.getItem() instanceof EnergyItem item) {
            if (this.charging) {
                if (this.stored == 0) {
                    this.charging = false;
                    sync();
                    return;
                }
                long max = item.energyCapacity(stack);
                long current = EnergyItems.getStored(stack);
                long space = max - current;
                if (space > 0) {
                    long tenthBefore = 10 * current / max;
                    long insert = Math.min(space, Math.max(this.averageInsertion, CONSUMPTION));
                    long accepted = Math.min(EnergyItems.charge(stack, insert, Voltages.LOW, true), this.stored);
                    if (accepted > 0) {
                        this.stored -= accepted;
                        current += EnergyItems.charge(stack, accepted, Voltages.LOW, false);
                        setChanged();
                    }
                    if (10 * current / max != tenthBefore) sync();
                }
            } else if (this.stored >= CAPACITY * 0.95) {
                this.charging = true;
                sync();
            }
        }
        BlockPos pos = getBlockPos();
        if (this.level.getGameTime() % 32L == ((pos.getX() ^ pos.getZ()) & 31)) {
            int output = (int) (15.0F * charge());
            if (output != this.comparatorOutput) {
                this.comparatorOutput = output;
                this.level.updateNeighbourForOutputSignal(pos, getBlockState().getBlock());
            }
        }
    }

    /** {@code tickClient}: as três válvulas piscam uma depois da outra (12 tiques a volta); com o item cheio, ficam acesas. */
    public void clientTick() {
        if (this.level == null || !this.charging || !(item().getItem() instanceof EnergyItem)) return;
        float charge = charge();
        Direction facing = facing();
        long time = this.level.getGameTime();
        int colour = ((int) ((1.0F - charge) * 255) << 16) | ((int) (charge * 255) << 8);
        for (int i = 0; i < 3; i++) {
            if (charge < 1.0F && (time % 12L < i * 4L || time % 12L > i * 4L + 2)) continue;
            int shift = i - 1;
            double x = getBlockPos().getX() + 0.5 + (facing == Direction.WEST ? -0.46875 : facing == Direction.EAST ? 0.46875
                    : facing == Direction.NORTH ? -0.1875 * shift : 0.1875 * shift);
            double y = getBlockPos().getY() + 0.25;
            double z = getBlockPos().getZ() + 0.5 + (facing == Direction.NORTH ? -0.46875 : facing == Direction.SOUTH ? 0.46875
                    : facing == Direction.EAST ? -0.1875 * shift : 0.1875 * shift);
            this.level.addParticle(new DustParticleOptions(colour, 0.5F), x, y, z, 0.25, 0.25, 0.25);
        }
    }

    /**
     * {@code interact}: com um item carregável na mão, troca pelo de dentro; senão, o de dentro sai para o jogador.
     * Devolve se fez alguma coisa.
     */
    public boolean interact(Player player, InteractionHand hand, ItemStack held) {
        if (chargeable(held)) {
            ItemStack inside = item().copy();
            this.inventory.setItem(0, held.copy());
            player.setItemInHand(hand, inside);
            return true;
        }
        if (!item().isEmpty()) {
            if (!this.level.isClientSide()) player.spawnAtLocation((net.minecraft.server.level.ServerLevel) this.level, item().copy(), 0.5F);
            this.inventory.setItem(0, ItemStack.EMPTY);
            return true;
        }
        return false;
    }

    /** {@code doGraphicalUpdates}: o item mudou; guarda e manda para o cliente. */
    private void contentsChanged() {
        setChanged();
        sync();
    }

    /** {@code markContainingBlockForUpdate}. */
    private void sync() {
        setChanged();
        if (this.level != null && !this.level.isClientSide()) this.level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** A energia entra por baixo ou por trás ({@code registerCapabilities}). */
    public @Nullable EnergyNode node(@Nullable Direction side) {
        return side == null || side == Direction.DOWN || side == facing().getOpposite() ? this.input : null;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) Containers.dropContents(this.level, pos, this.inventory);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putLong("AverageInsertion", this.averageInsertion);
        output.putBoolean("charging", this.charging);
        if (!item().isEmpty()) output.store("inventory", ItemStack.CODEC, item());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = input.getLongOr("Energy", 0L);
        this.averageInsertion = input.getLongOr("AverageInsertion", 0L);
        this.charging = input.getBooleanOr("charging", true);
        // direto na lista, sem passar pelo setChanged da casa (que mandaria ao cliente no meio do carregamento)
        this.inventory.getItems().set(0, input.read("inventory", ItemStack.CODEC).orElse(ItemStack.EMPTY));
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    private final class Input implements EnergySink {
        @Override
        public int nominalVoltage() {
            return Voltages.LOW;
        }

        /** {@code makeEnergyInput}: aceita até encher. */
        @Override
        public long powerDemand() {
            return Math.max(0, CAPACITY - stored);
        }

        @Override
        public void receivePower(long power, int voltage) {
            if (power <= 0) return;
            tickInsert += power;
            setStoredEnergy(stored + power);
        }
    }
}
