package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Túnel Ponto a Ponto: o que um cano ou máquina empurra na frente de um túnel de entrada sai na frente dos túneis de
 * saída da mesma frequência, na mesma rede, sem passar pelos discos. Leva itens e fluidos. A frequência vem do Cartão
 * de Memória: agachado copia (e cria, se o túnel não tinha), em pé cola e faz do túnel uma saída.
 */
public class TunnelBlockEntity extends MachineBlockEntity {
    private long frequency;
    private boolean output;
    /** Na entrada, o sinal de redstone que chega pela frente; na saída, o que ela solta pela frente. */
    private int signal;
    private final Storage<ItemVariant> items = new Tunnel<>(ItemStorage.SIDED);
    private final Storage<FluidVariant> fluids = new Tunnel<>(FluidStorage.SIDED);

    public TunnelBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.P2P_TUNNEL.get(), pos, state, 0);
    }

    public long frequency() {
        return this.frequency;
    }

    public boolean output() {
        return this.output;
    }

    public void link(long frequency, boolean output) {
        this.frequency = frequency;
        this.output = output;
        this.signal = 0;
        setChanged();
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(34, 26, menu -> Component.translatable(menu.extra(0) == 1 ? "gui.industrialnexus.p2p_tunnel.output" : "gui.industrialnexus.p2p_tunnel.input"));
        gui.text(34, 40, menu -> menu.extra(1) == 0 ? Component.translatable("gui.industrialnexus.p2p_tunnel.unlinked")
                : Component.translatable("gui.industrialnexus.p2p_tunnel.frequency", String.format("%04X", menu.extra(1) - 1)));
        gui.text(34, 54, menu -> Component.translatable("gui.industrialnexus.p2p_tunnel.hint"));
        gui.button(0, 34, 70, 80, 14, menu -> Component.translatable("gui.industrialnexus.p2p_tunnel.switch"));
    }

    /** O modo, e os quatro últimos dígitos da frequência mais um (zero: sem vínculo). */
    @Override
    protected int extraData(int index) {
        return switch (index) {
            case 0 -> this.output ? 1 : 0;
            case 1 -> this.frequency == 0 ? 0 : (int) (this.frequency & 0xFFFF) + 1;
            default -> 0;
        };
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id != 0) return false;
        this.output = !this.output;
        setChanged();
        return true;
    }

    /** O sinal de redstone que este túnel solta pela frente (só a saída solta). */
    public int emitted() {
        return this.output ? this.signal : 0;
    }

    /** O sinal que a entrada está lendo. */
    public int received() {
        return this.output ? 0 : this.signal;
    }

    /**
     * A entrada lê o sinal do bloco à frente; a saída copia o mais forte das entradas da mesma frequência na rede, e
     * avisa os vizinhos quando muda. Sem vínculo ou sem rede, a saída apaga.
     */
    @Override
    public void serverTick() {
        if (this.level == null) return;
        Direction facing = getBlockState().getValue(BusBlock.FACING);
        int now = 0;
        if (!this.output) {
            now = this.level.getSignal(this.worldPosition.relative(facing), facing);
        } else if (this.frequency != 0) {
            StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
            if (network != null && network.online()) {
                for (BlockPos pos : network.tunnels()) {
                    if (this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof TunnelBlockEntity entry
                            && !entry.output && entry.frequency == this.frequency) now = Math.max(now, entry.signal);
                }
            }
        }
        carryLight(facing);
        carryPower();
        if (now == this.signal) return;
        this.signal = now;
        setChanged();
        if (this.output) {
            this.level.updateNeighborsAt(this.worldPosition, getBlockState().getBlock());
            this.level.updateNeighborsAt(this.worldPosition.relative(facing), getBlockState().getBlock());
        }
    }

    /** Energia: a entrada é uma máquina que recebe (220 MV); a saída é um gerador que entrega o que as entradas juntaram. */
    public static final long POWER_BUFFER = 44_000, POWER_RATE = 4_400;
    private final net.industrialnexus.machines.energy.MachineEnergy powerIn =
            new net.industrialnexus.machines.energy.MachineEnergy(this, net.industrialnexus.machines.energy.Voltages.LOW, POWER_BUFFER, POWER_RATE);
    private final net.industrialnexus.machines.energy.GeneratorEnergy powerOut =
            new net.industrialnexus.machines.energy.GeneratorEnergy(this, net.industrialnexus.machines.energy.Voltages.LOW, POWER_BUFFER, POWER_RATE);
    private boolean roleSeen;

    public net.industrialnexus.machines.energy.MachineEnergy powerIn() {
        return this.powerIn;
    }

    public net.industrialnexus.machines.energy.GeneratorEnergy powerOut() {
        return this.powerOut;
    }

    /** O nó elétrico da frente do túnel: recebe se é entrada, entrega se é saída. Nas outras faces não há nó. */
    public @Nullable net.industrialnexus.energy.api.EnergyNode energyTunnel(@Nullable Direction side) {
        if (side != getBlockState().getValue(BusBlock.FACING)) return null;
        return this.output ? this.powerOut : this.powerIn;
    }

    /** A saída puxa das entradas do mesmo canal; trocar de papel avisa a rede elétrica, que guarda o nó antigo. */
    private void carryPower() {
        if (this.roleSeen != this.output) {
            this.roleSeen = this.output;
            if (this.level instanceof net.minecraft.server.level.ServerLevel server) {
                net.industrialnexus.energy.fabric.EnergyNetworkManager.get(server).invalidate(this.worldPosition);
            }
        }
        if (!this.output || this.frequency == 0 || this.powerOut.room() <= 0) return;
        StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
        if (network == null || !network.online()) return;
        for (BlockPos pos : network.tunnels()) {
            if (this.powerOut.room() <= 0) break;
            if (this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof TunnelBlockEntity entry
                    && !entry.output && entry.frequency == this.frequency) {
                this.powerOut.add(entry.powerIn.extract(this.powerOut.room()));
            }
        }
    }

    private int light;

    /** A luz de bloco que esta entrada vê à frente (zero numa saída). */
    public int light() {
        return this.light;
    }

    /** A entrada mede a luz de bloco à frente; a saída brilha com a maior luz das entradas do mesmo canal. */
    private void carryLight(Direction facing) {
        if (!this.output) {
            this.light = this.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, this.worldPosition.relative(facing));
            if (getBlockState().getValue(net.industrialnexus.storage.block.TunnelBlock.LIGHT) != 0) {
                this.level.setBlock(this.worldPosition, getBlockState().setValue(net.industrialnexus.storage.block.TunnelBlock.LIGHT, 0), 3);
            }
            return;
        }
        int glow = 0;
        if (this.frequency != 0) {
            StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
            if (network != null && network.online()) {
                for (BlockPos pos : network.tunnels()) {
                    if (this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof TunnelBlockEntity entry
                            && !entry.output && entry.frequency == this.frequency) glow = Math.max(glow, entry.light);
                }
            }
        }
        if (getBlockState().getValue(net.industrialnexus.storage.block.TunnelBlock.LIGHT) != glow) {
            this.level.setBlock(this.worldPosition, getBlockState().setValue(net.industrialnexus.storage.block.TunnelBlock.LIGHT, glow), 3);
        }
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putLong("Frequency", this.frequency);
        output.putBoolean("Output", this.output);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.frequency = input.getLongOr("Frequency", 0);
        this.output = input.getBooleanOr("Output", false);
    }

    /** A boca de itens: só na frente de um túnel de entrada com vínculo. */
    @Override
    public @Nullable Storage<ItemVariant> itemStorage(@Nullable Direction side) {
        return open(side) ? this.items : null;
    }

    public @Nullable Storage<FluidVariant> fluidTunnel(@Nullable Direction side) {
        return open(side) ? this.fluids : null;
    }

    private boolean open(@Nullable Direction side) {
        return !this.output && this.frequency != 0 && side == getBlockState().getValue(BusBlock.FACING);
    }

    /** O que entra aqui é repartido, na ordem, entre os inventários à frente das saídas da mesma frequência. */
    private final class Tunnel<T> implements InsertionOnlyStorage<T> {
        private final BlockApiLookup<Storage<T>, @Nullable Direction> lookup;

        private Tunnel(BlockApiLookup<Storage<T>, @Nullable Direction> lookup) {
            this.lookup = lookup;
        }

        @Override
        public long insert(T resource, long maxAmount, TransactionContext transaction) {
            if (TunnelBlockEntity.this.level == null || maxAmount <= 0) return 0;
            StorageNetwork network = StorageNetworks.find(TunnelBlockEntity.this.level, TunnelBlockEntity.this.worldPosition);
            if (network == null || !network.online()) return 0;
            long moved = 0;
            for (BlockPos pos : network.tunnels()) {
                if (moved >= maxAmount) break;
                if (!TunnelBlockEntity.this.level.isLoaded(pos) || !(TunnelBlockEntity.this.level.getBlockEntity(pos) instanceof TunnelBlockEntity exit)
                        || !exit.output || exit.frequency != TunnelBlockEntity.this.frequency) continue;
                Direction facing = exit.getBlockState().getValue(BusBlock.FACING);
                Storage<T> target = this.lookup.find(TunnelBlockEntity.this.level, pos.relative(facing), facing.getOpposite());
                // um túnel não despeja em outro túnel: senão dois pares dariam volta sem fim
                if (target == null || target instanceof Tunnel || !target.supportsInsertion()) continue;
                moved += target.insert(resource, maxAmount - moved, transaction);
            }
            return moved;
        }
    }
}
