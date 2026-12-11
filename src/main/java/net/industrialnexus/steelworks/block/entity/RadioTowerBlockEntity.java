package net.industrialnexus.steelworks.block.entity;

import java.util.Arrays;
import java.util.List;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.logic.RadioNetwork;
import net.industrialnexus.steelworks.menu.RadioTowerMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.RedstoneBundle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Torre de rádio ({@code RadioTowerLogic} do IE), no mestre (casa (2, 8, 2) do molde). Em cima da caixa da frente, três
 * tomadas: à esquerda a energia (128 Flux por batida para ficar ligada), no meio os sinais que vão e vêm pelo conector
 * de interface, e à direita o controle — a cor mais forte que chega ali troca a frequência pela salva naquela cor.
 * Transmite do alto (casa (2, 13, 2)); o alcance cai com o relevo mais alto que a torre em volta.
 */
public class RadioTowerBlockEntity extends StoneMultiblockBlockEntity implements RadioNetwork.Station, RedstoneBundle.PartProvider {
    public static final BlockPos MASTER = new BlockPos(2, 8, 2);
    public static final BlockPos TRIGGER = new BlockPos(2, 1, 5);
    /** As três tomadas, pela face de cima ({@code CapabilityPosition} do IE). */
    public static final BlockPos ENERGY = new BlockPos(1, 1, 5), IO = new BlockPos(2, 1, 5), CONTROL = new BlockPos(3, 1, 5);
    public static final BlockPos BROADCAST = new BlockPos(2, 13, 2);
    public static final int FREQUENCY_MIN = 128, FREQUENCY_MAX = 384, DEFAULT_FREQUENCY = 142;
    public static final long CAPACITY = Voltages.energy(64_000);
    /** {@code radio_tower_consumption}. */
    public static final int CONSUMPTION = 128;
    public static final int DATA_ENERGY = 0, DATA_FREQUENCY = 1, DATA_RANGE = 2, DATA_SAVED = 3, DATA_COUNT = DATA_SAVED + 16;
    /** Botões do menu: a frequência vai como o próprio número; salvar na cor i é {@code SAVE_BUTTON + i}. */
    public static final int SAVE_BUTTON = 1000;

    private long stored;
    private boolean powered;
    private int frequency = DEFAULT_FREQUENCY;
    private int[] savedFrequencies = filled(DEFAULT_FREQUENCY);
    /** Alcance em chunks; recalculado depois de carregar ({@code -1}) e de vez em quando. */
    private int rangeInChunks = -1;
    private byte[] receivedSignals = new byte[16];
    private byte[] sendingSignals = new byte[16];
    private boolean sendingDirty, receivingDirty;
    private final Input input = new Input();

    /** A tomada do meio: manda à rede o que ouviu e guarda o que a rede tem para transmitir. */
    private final RedstoneBundle io = new RedstoneBundle() {
        @Override
        public void onChange(byte[] externalInputs, Direction side) {
            if (!Arrays.equals(externalInputs, sendingSignals)) {
                sendingSignals = Arrays.copyOf(externalInputs, 16);
                sendingDirty = true;
            }
        }

        @Override
        public void updateInput(byte[] signals, Direction side) {
            for (int i = 0; i < signals.length && i < receivedSignals.length; i++) signals[i] = (byte) Math.max(signals[i], receivedSignals[i]);
        }
    };

    /** A tomada da direita: a cor mais forte escolhe a frequência salva nela (no empate, a de número menor). */
    private final RedstoneBundle control = new RedstoneBundle() {
        @Override
        public void onChange(byte[] externalInputs, Direction side) {
            int maxSignal = 0, maxIdx = -1;
            for (int i = 0; i < externalInputs.length; i++) {
                if (externalInputs[i] > maxSignal) {
                    maxSignal = externalInputs[i];
                    maxIdx = i;
                }
            }
            if (maxIdx >= 0 && maxIdx < savedFrequencies.length) {
                frequency = savedFrequencies[maxIdx];
                receivingDirty = true;
                setChanged();
            }
        }
    };

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= DATA_SAVED && index < DATA_COUNT) return savedFrequencies[index - DATA_SAVED];
            return switch (index) {
                case DATA_ENERGY -> (int) (stored / Voltages.energy(1));
                case DATA_FREQUENCY -> frequency;
                case DATA_RANGE -> rangeInChunks;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public RadioTowerBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.RADIO_TOWER.get(), pos, state, 0);
    }

    private static int[] filled(int value) {
        int[] array = new int[16];
        Arrays.fill(array, value);
        return array;
    }

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        BlockPos broadcast = world(BROADCAST);
        if (this.rangeInChunks < 0 || server.getGameTime() % 8192L == ((broadcast.getX() ^ broadcast.getZ()) & 8191)) {
            this.rangeInChunks = maxRange(server, broadcast, 4);
        }
        RadioNetwork network = RadioNetwork.get(server);
        long cost = Voltages.energy(CONSUMPTION);
        long extracted = Math.min(this.stored, cost);
        if (extracted > 0) {
            this.stored -= extracted;
            setChanged();
        }
        boolean wasPowered = this.powered;
        this.powered = extracted >= cost;
        if (this.powered != wasPowered) markSendAndReceiveDirty();
        if (!network.isRegistered(broadcast, this)) network.register(broadcast, this);
        if (this.sendingDirty) {
            network.notifyStations(broadcast, this);
            this.sendingDirty = false;
        }
        if (this.receivingDirty) {
            this.receivedSignals = this.powered ? network.fetchSignals(broadcast, this) : new byte[16];
            this.io.markDirty();
            this.receivingDirty = false;
        }
    }

    /**
     * {@code calculateMaxRange}: conta, nos chunks até {@code chunkRadius} em volta, as colunas cuja superfície passa de
     * 5 blocos acima do ponto de transmissão (os chunks são carregados para isso, como no IE).
     */
    public static int maxRange(Level level, BlockPos from, int chunkRadius) {
        int chunkX = SectionPos.blockToSectionCoord(from.getX()), chunkZ = SectionPos.blockToSectionCoord(from.getZ());
        int higher = 0;
        for (int offsetZ = -chunkRadius; offsetZ <= chunkRadius; offsetZ++) {
            for (int offsetX = -chunkRadius; offsetX <= chunkRadius; offsetX++) {
                LevelChunk chunk = level.getChunk(chunkX + offsetX, chunkZ + offsetZ);
                ChunkPos pos = chunk.getPos();
                for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                    for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                        if (chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) > from.getY() + 5) higher++;
                    }
                }
            }
        }
        return rangeFor(higher);
    }

    /** O alcance em chunks para {@code higher} colunas mais altas: 1024 em campo aberto, até 16 no meio de serras. */
    public static int rangeFor(int higher) {
        double mod = 1.015 - 1.0 / (1.0 + Math.exp(-(higher / 256.0 - 6.0)));
        return (int) Math.clamp(1024.0 * mod, 16.0, 1024.0);
    }

    public void markSendAndReceiveDirty() {
        this.receivingDirty = true;
        this.sendingDirty = true;
    }

    // ── a rede sem fio ──────────────────────────────────────────────────────────────────

    @Override
    public boolean isActive() {
        return this.powered;
    }

    @Override
    public int chunkRangeSq() {
        return this.rangeInChunks * this.rangeInChunks;
    }

    @Override
    public int frequency() {
        return this.frequency;
    }

    @Override
    public byte[] broadcastSignal() {
        return this.sendingSignals;
    }

    @Override
    public void notifyOfUpdate() {
        markSendAndReceiveDirty();
    }

    public int rangeInChunks() {
        return this.rangeInChunks;
    }

    public int[] savedFrequencies() {
        return this.savedFrequencies.clone();
    }

    public byte[] receivedSignals() {
        return this.receivedSignals.clone();
    }

    /** O botão da tela: a régua ({@code frequency}) ou salvar a frequência atual na cor ({@code savedFrequencies}). */
    public boolean menuButton(int id) {
        if (id >= SAVE_BUTTON && id < SAVE_BUTTON + 16) {
            this.savedFrequencies[id - SAVE_BUTTON] = this.frequency;
        } else if (id >= FREQUENCY_MIN && id <= FREQUENCY_MAX) {
            this.frequency = id;
        } else {
            return false;
        }
        markSendAndReceiveDirty();
        setChanged();
        return true;
    }

    /** As outras torres que esta ouve, na escala da tela: a mais longe fica na borda ({@code NearbyComponents}). */
    public List<Vec3> nearbyForScreen() {
        if (!(this.level instanceof ServerLevel server)) return List.of();
        List<Vec3> found = RadioNetwork.get(server).relativeStationsInRange(world(BROADCAST), this);
        double farthest = found.stream().mapToDouble(Vec3::length).max().orElse(0.0);
        if (farthest <= 0.0) return found;
        return found.stream().map(vec -> vec.scale(1.0 / farthest)).toList();
    }

    @Override
    public void setRemoved() {
        // no IE a torre nunca saía da lista e seguia transmitindo depois de desmontada
        if (this.level instanceof ServerLevel server) {
            RadioNetwork network = RadioNetwork.get(server);
            BlockPos broadcast = world(BROADCAST);
            if (network.isRegistered(broadcast, this)) {
                network.unregister(broadcast, this);
                network.notifyStations(broadcast, this);
            }
        }
        super.setRemoved();
    }

    // ── as tomadas ─────────────────────────────────────────────────────────────────────

    @Override
    public @Nullable RedstoneBundle bundle(BlockPos local, Direction side) {
        if (side != Direction.UP) return null;
        if (local.equals(IO)) return this.io;
        if (local.equals(CONTROL)) return this.control;
        return null;
    }

    public EnergySink energy() {
        return this.input;
    }

    public long storedEnergy() {
        return this.stored;
    }

    public void setStoredEnergy(long energy) {
        this.stored = Math.clamp(energy, 0L, CAPACITY);
        setChanged();
    }

    private final class Input implements EnergySink {
        @Override
        public int nominalVoltage() {
            return Voltages.LOW;
        }

        @Override
        public long powerDemand() {
            return Math.max(0, CAPACITY - stored);
        }

        @Override
        public void receivePower(long power, int voltage) {
            if (power <= 0) return;
            stored += Math.min(power, CAPACITY - stored);
            setChanged();
        }
    }

    public Direction facing() {
        return getBlockState().getValue(net.industrialnexus.steelworks.block.StoneMultiblockBlock.FACING);
    }

    public ContainerData data() {
        return this.data;
    }

    // ── sem casas ───────────────────────────────────────────────────────────────────────

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected boolean canExtract(int slot) {
        return false;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadioTowerMenu(id, inventory, this);
    }

    // ── salvar ──────────────────────────────────────────────────────────────────────────

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putInt("Frequency", this.frequency);
        output.putIntArray("SavedFrequencies", this.savedFrequencies);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.frequency = input.getIntOr("Frequency", DEFAULT_FREQUENCY);
        int[] saved = input.getIntArray("SavedFrequencies").orElse(new int[0]);
        this.savedFrequencies = filled(this.frequency);
        System.arraycopy(saved, 0, this.savedFrequencies, 0, Math.min(saved.length, 16));
    }
}
