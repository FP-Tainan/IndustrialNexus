package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.machines.energy.MachineEnergy;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.SampleDrillBlock;
import net.industrialnexus.steelworks.item.CoresampleItem;
import net.industrialnexus.steelworks.mineral.Minerals;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

/**
 * Sonda de testemunho ({@code SampleDrillBlockEntity} do IE): 200 batidas a 40 Flux (4.000 CW a 220 MV), parada com
 * sinal de redstone ou sem chão embaixo; no fim, um testemunho com os veios da coluna. Guarda 8.000 Flux; a energia
 * entra pelos lados da parte de baixo.
 */
public class SampleDrillBlockEntity extends BlockEntity {
    /** {@code coredrill_time}. */
    public static final int TOTAL_TIME = 200;
    /** {@code coredrill_consumption}: 40 Flux por batida. */
    public static final long CONSUMPTION = Voltages.power(40);

    private final MachineEnergy energy = new MachineEnergy(this, Voltages.forPower(CONSUMPTION), Voltages.energy(8_000), CONSUMPTION * 6);
    public int process;
    private ItemStack sample = ItemStack.EMPTY;

    public SampleDrillBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.SAMPLE_DRILL.get(), pos, state);
    }

    public MachineEnergy energy() {
        return this.energy;
    }

    public ItemStack sample() {
        return this.sample;
    }

    public boolean isRunning() {
        return getBlockState().getValue(SampleDrillBlock.ACTIVE);
    }

    /** {@code getSampleProgress}. */
    public float progress() {
        return this.process / (float) TOTAL_TIME;
    }

    /** {@code interact}: entrega o testemunho; sem ele e parada, começa (se há energia para uma batida). */
    public boolean interact(Player player) {
        if (this.level == null) return false;
        if (!this.sample.isEmpty()) {
            if (!this.level.isClientSide()) {
                player.spawnAtLocation((ServerLevel) this.level, this.sample.copy(), 0.5F);
                this.sample = ItemStack.EMPTY;
                sync();
            }
            return true;
        }
        if (this.process <= 0) {
            if (!this.level.isClientSide() && this.energy.stored() >= CONSUMPTION) {
                this.process = 1;
                sync();
            }
            return true;
        }
        return false;
    }

    /** {@code tickServer}: só roda sem testemunho na sonda ({@code canTickAny}). */
    public void serverTick() {
        if (!this.sample.isEmpty() || !(this.level instanceof ServerLevel level)) return;
        boolean canRun = this.process > 0 && this.process < TOTAL_TIME && this.energy.stored() >= CONSUMPTION
                && !level.hasNeighborSignal(this.worldPosition) && !level.isEmptyBlock(this.worldPosition.below());
        if (canRun && this.energy.use(CONSUMPTION)) {
            this.process++;
            if (this.process >= TOTAL_TIME) {
                this.sample = createSample(level);
                this.process = 0;
                canRun = false;
                sync();
            }
            setChanged();
        }
        if (canRun != isRunning()) {
            level.setBlock(this.worldPosition, getBlockState().setValue(SampleDrillBlock.ACTIVE, canRun), Block.UPDATE_CLIENTS);
            sync();
        }
    }

    /** {@code tickClient}: a broca anda sozinha no cliente e solta pedrinhas na primeira metade. */
    public void clientTick() {
        if (!this.sample.isEmpty() || this.level == null || !isRunning()) return;
        this.process++;
        if (this.process <= 0.5 * TOTAL_TIME) {
            var random = this.level.getRandom();
            this.level.addAlwaysVisibleParticle(new ItemParticleOption(ParticleTypes.ITEM, Items.COBBLESTONE),
                    this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.125, this.worldPosition.getZ() + 0.5,
                    random.nextDouble() * 0.125 - 0.0625, 0.0625, random.nextDouble() * 0.125 - 0.0625);
        }
    }

    /** {@code createCoreSample}: cada veio da coluna com a parte dele, a saturação ali e o quanto já se tirou. */
    public ItemStack createSample(ServerLevel level) {
        Minerals.WorldInfo info = Minerals.info(level, this.worldPosition);
        int total = info.totalWeight();
        List<CoresampleItem.VeinSample> veins = new ArrayList<>();
        for (Minerals.WorldInfo.Entry entry : info.veins()) {
            veins.add(new CoresampleItem.VeinSample(entry.vein().mineralId(), entry.vein().depletion(),
                    1 - entry.vein().failChance(this.worldPosition), entry.weight() / (double) total));
        }
        ItemStack stack = new ItemStack(SWItems.CORESAMPLE.get());
        stack.set(SWComponents.CORESAMPLE.get(), new CoresampleItem.Data(
                new CoresampleItem.Position(level.dimension(), this.worldPosition.getX(), this.worldPosition.getZ()),
                List.copyOf(veins), level.getGameTime()));
        return stack;
    }

    private void sync() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.energy.save(output);
        output.putInt("process", this.process);
        if (!this.sample.isEmpty()) output.store("sample", ItemStack.CODEC, this.sample);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.energy.load(input);
        this.process = input.getIntOr("process", 0);
        this.sample = input.read("sample", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
